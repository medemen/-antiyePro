package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.model.IssueCategory
import com.example.data.model.IssueSeverity
import com.example.data.model.TaskPriority
import com.example.data.model.WeatherType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private const val SYSTEM_PROMPT = """
Sen ŞantiyePro adlı inşaat şantiye yönetimi uygulamasının kıdemli yapay zeka şantiye asistanısın.
Her zaman net, profesyonel, sahada uygulanabilir ve kısa Türkçe yanıtlar ver.
Verilmeyen rakamları veya olayları uydurma; yalnızca sağlanan şantiye verilerine ve kullanıcı notlarına/fotoğraflarına dayan.
"""

class GeminiAiRepository {

    private fun sharedSystemInstruction(): Content = content {
        text(SYSTEM_PROMPT.trimIndent())
    }

    // --- Schemas (Schema.obj — never Schema.object) ---

    private val tasksSchema = Schema.obj(
        properties = mapOf(
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Kısa ve net görev başlığı"),
                        "description" to Schema.string(description = "Uygulanabilir iş açıklaması"),
                        "phase" to Schema.string(description = "İnşaat aşaması (ör. Kaba İnşaat, İnce İşler, Elektrik, Mekanik, İSG)"),
                        "assigneeName" to Schema.string(description = "Belirtilen sorumlu kişi veya ekip adı, yoksa boş string"),
                        "priority" to Schema.enumeration(listOf("LOW", "MEDIUM", "HIGH", "CRITICAL")),
                        "dueDateText" to Schema.string(description = "Hedef tarih YYYY-AA-GG formatında veya boş string")
                    )
                ),
                description = "Ayrıştırılan görev listesi"
            )
        )
    )

    private val dailyLogSchema = Schema.obj(
        properties = mapOf(
            "dateKey" to Schema.string(description = "YYYY-AA-GG formatında rapor tarihi"),
            "weather" to Schema.enumeration(listOf("SUNNY", "CLOUDY", "RAINY", "WINDY")),
            "workerCount" to Schema.integer(description = "Sahadaki tahmini/belirtilen kişi sayısı"),
            "summary" to Schema.string(description = "Kısa profesyonel günlük imalat özeti (2-280 karakter)"),
            "notes" to Schema.string(description = "Detaylı saha notları, kontroller ve engeller")
        )
    )

    private val safetyAnalysisSchema = Schema.obj(
        properties = mapOf(
            "overallSummary" to Schema.string(description = "Fotoğrafın genel İSG ve kalite değerlendirmesi"),
            "findings" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Tespit edilen risk veya eksik başlığı"),
                        "zone" to Schema.string(description = "Görselde görülen bölge veya alan"),
                        "category" to Schema.enumeration(listOf("SAFETY", "DEFECT", "QUALITY")),
                        "severity" to Schema.enumeration(listOf("LOW", "MEDIUM", "HIGH", "CRITICAL")),
                        "description" to Schema.string(description = "Riskin nedeni ve önerilen düzeltici önlem")
                    )
                ),
                description = "Fotoğrafta tespit edilen İSG riskleri ve eksikler"
            )
        )
    )

    private val riskAssessmentSchema = Schema.obj(
        properties = mapOf(
            "overallStatus" to Schema.string(description = "Tek cümlelik genel şantiye risk durumu"),
            "budgetSummary" to Schema.string(description = "Bütçe ve harcama analizi"),
            "stockSummary" to Schema.string(description = "Kritik malzeme ve stok değerlendirmesi"),
            "scheduleSummary" to Schema.string(description = "İş programı, gecikme ve İSG değerlendirmesi"),
            "priorityActions" to Schema.array(
                items = Schema.string(),
                description = "Öncelik sırasına göre 3-6 somut aksiyon önerisi"
            )
        )
    )

    private fun buildTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction(),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = sharedSystemInstruction(),
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    // Lazy models — never evaluated eagerly during class construction
    private val primaryChatModel by lazy { buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryTasksModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, tasksSchema, 8192) }
    private val fallbackTasksModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, tasksSchema, 8192) }

    private val primaryLogModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, dailyLogSchema, 4096) }
    private val fallbackLogModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, dailyLogSchema, 4096) }

    private val primarySafetyModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, safetyAnalysisSchema, 6144) }
    private val fallbackSafetyModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, safetyAnalysisSchema, 6144) }

    private val primaryRiskModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, riskAssessmentSchema, 4096) }
    private val fallbackRiskModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, riskAssessmentSchema, 4096) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendChatTurnStream(
        siteContext: String,
        history: List<AiChatMessage>,
        userMessage: String,
        onDelta: (String) -> Unit
    ): String {
        val chatHistory = buildList {
            add(content("user") { text("Aşağıdaki güncel şantiye verilerini konuşma boyunca bağlam olarak kullan:\n$siteContext") })
            add(content("model") { text("Anlaşıldı, bu şantiye verilerine göre sorularınızı net şekilde yanıtlamaya hazırım.") })
            history.takeLast(12).forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun extractTasksFromText(
        siteContext: String,
        freeformText: String
    ): List<ExtractedTaskDraft> {
        val prompt = """
            $siteContext

            Aşağıdaki serbest metinden şantiye görevlerini ayrıştır ve her biri için uygulanabilir başlık, aşama, açıklama, sorumlu (belirtilmişse), öncelik ve hedef tarih üret.
            Kullanıcı Metni:
            $freeformText
        """.trimIndent()

        val jsonText = runWithFallback(primaryTasksModel, fallbackTasksModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("tasks") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val title = obj.optString("title").trim()
            if (title.length < 2) return@mapNotNull null
            ExtractedTaskDraft(
                title = title.take(140),
                description = obj.optString("description").trim().take(1000),
                phase = obj.optString("phase").trim().ifBlank { "Genel" }.take(60),
                assigneeName = obj.optString("assigneeName").trim().take(80),
                priority = TaskPriority.fromRaw(obj.optString("priority")),
                dueDateText = obj.optString("dueDateText").trim().take(20)
            )
        }
    }

    suspend fun draftDailyLog(
        siteContext: String,
        roughNotes: String,
        todayDateKey: String
    ): DailyLogDraft {
        val prompt = """
            $siteContext

            Yukarıdaki şantiye durumunu ve aşağıdaki kaba saha notlarını kullanarak profesyonel bir günlük saha raporu taslağı oluştur.
            Tarih verilmediyse "$todayDateKey" kullan.
            Kaba Notlar:
            $roughNotes
        """.trimIndent()

        val jsonText = runWithFallback(primaryLogModel, fallbackLogModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val rawDate = root.optString("dateKey").trim()
        val safeDate = if (rawDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) rawDate else todayDateKey
        return DailyLogDraft(
            dateKey = safeDate,
            weather = WeatherType.fromRaw(root.optString("weather")),
            workerCount = root.optInt("workerCount", 0).coerceIn(0, 5000),
            summary = root.optString("summary").trim().ifBlank { "Günlük saha özeti" }.take(300),
            notes = root.optString("notes").trim().take(2000)
        )
    }

    suspend fun analyzeSafetyPhoto(
        siteContext: String,
        bitmap: Bitmap,
        userNote: String
    ): SafetyAnalysisResult {
        val prompt = content {
            image(bitmap)
            text(
                buildString {
                    appendLine(siteContext)
                    appendLine("Bu şantiye fotoğrafını iş sağlığı ve güvenliği (İSG), kalite ve eksik imalat açısından detaylı incele.")
                    appendLine("Yalnızca görselde net görülebilen riskleri veya eksikleri listele; her biri için pratik düzeltici önlem yaz.")
                    if (userNote.isNotBlank()) {
                        appendLine("Kullanıcı notu: $userNote")
                    }
                }
            )
        }

        val jsonText = runWithFallback(primarySafetyModel, fallbackSafetyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val summary = root.optString("overallSummary").trim()
        val arr = root.optJSONArray("findings")
        val findings = if (arr == null) emptyList() else {
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                if (title.length < 2) return@mapNotNull null
                SafetyFindingDraft(
                    title = title.take(140),
                    zone = obj.optString("zone").trim().take(80),
                    category = IssueCategory.fromRaw(obj.optString("category")),
                    severity = IssueSeverity.fromRaw(obj.optString("severity")),
                    description = obj.optString("description").trim().take(1500)
                )
            }
        }
        return SafetyAnalysisResult(overallSummary = summary, findings = findings)
    }

    suspend fun analyzeSiteRisks(siteContext: String): SiteRiskAssessment {
        val prompt = """
            $siteContext

            Bu şantiye verilerini inceleyerek bütçe/nakit sapma riski, kritik stok eksiklikleri, iş programı darboğazları ve açık İSG riskleri için yönetici özeti ve öncelikli aksiyon maddeleri üret.
        """.trimIndent()

        val jsonText = runWithFallback(primaryRiskModel, fallbackRiskModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val actionsArr = root.optJSONArray("priorityActions")
        val actions = if (actionsArr == null) emptyList() else {
            (0 until actionsArr.length()).mapNotNull { idx ->
                actionsArr.optString(idx).trim().takeIf { it.isNotBlank() }
            }
        }
        return SiteRiskAssessment(
            overallStatus = root.optString("overallStatus").trim(),
            budgetSummary = root.optString("budgetSummary").trim(),
            stockSummary = root.optString("stockSummary").trim(),
            scheduleSummary = root.optString("scheduleSummary").trim(),
            priorityActions = actions
        )
    }

    companion object {
        suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxDimPx: Int = 1280): Bitmap? =
            withContext(Dispatchers.IO) {
                try {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    val largest = max(bounds.outWidth, bounds.outHeight)
                    var sampleSize = 1
                    while (largest / sampleSize > maxDimPx * 2) {
                        sampleSize *= 2
                    }
                    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, options)
                    } ?: return@withContext null

                    val curMax = max(raw.width, raw.height)
                    if (curMax > maxDimPx) {
                        val scale = maxDimPx.toFloat() / curMax.toFloat()
                        val w = (raw.width * scale).toInt().coerceAtLeast(1)
                        val h = (raw.height * scale).toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(raw, w, h, true).also {
                            if (it !== raw) raw.recycle()
                        }
                    } else {
                        raw
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to decode bitmap from picker URI", e)
                    null
                }
            }

        fun friendlyAiError(error: Throwable): String {
            val msg = error.message.orEmpty()
            return when {
                error is TimeoutCancellationException ->
                    "Yapay zeka yanıtı zaman aşımına uğradı. Lütfen tekrar deneyin."
                "app check" in msg.lowercase() || "403" in msg ->
                    "Güvenlik doğrulaması (App Check) başarısız oldu. Uygulamayı güncelleyip tekrar deneyin."
                "429" in msg || "quota" in msg.lowercase() ->
                    "Yapay zeka kullanım kotasına ulaşıldı. Lütfen kısa süre sonra tekrar deneyin."
                else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Yapay zeka işlemi sırasında bir hata oluştu."
            }
        }
    }
}
