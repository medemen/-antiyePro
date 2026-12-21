package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.AiResultState
import com.example.ai.DailyLogDraft
import com.example.ai.ExtractedTaskDraft
import com.example.ai.GeminiAiRepository
import com.example.ai.SafetyAnalysisResult
import com.example.ai.SiteRiskAssessment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "SantiyeAiViewModel"

class SantiyeAiViewModel(
    private val aiRepository: GeminiAiRepository = GeminiAiRepository()
) : ViewModel() {

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _tasksResult = MutableStateFlow<AiResultState<List<ExtractedTaskDraft>>>(AiResultState.Idle)
    val tasksResult: StateFlow<AiResultState<List<ExtractedTaskDraft>>> = _tasksResult.asStateFlow()

    private val _logResult = MutableStateFlow<AiResultState<DailyLogDraft>>(AiResultState.Idle)
    val logResult: StateFlow<AiResultState<DailyLogDraft>> = _logResult.asStateFlow()

    private val _safetyResult = MutableStateFlow<AiResultState<SafetyAnalysisResult>>(AiResultState.Idle)
    val safetyResult: StateFlow<AiResultState<SafetyAnalysisResult>> = _safetyResult.asStateFlow()

    private val _riskResult = MutableStateFlow<AiResultState<SiteRiskAssessment>>(AiResultState.Idle)
    val riskResult: StateFlow<AiResultState<SiteRiskAssessment>> = _riskResult.asStateFlow()

    fun sendChatMessage(siteContext: String, message: String) {
        val clean = message.trim()
        if (clean.isBlank() || _chatBusy.value) return

        val historySnapshot = _chatMessages.value.filter { !it.isStreaming }
        val userMsg = AiChatMessage(isUser = true, text = clean)
        val placeholderId = "stream_${System.currentTimeMillis()}"
        _chatError.value = null
        _chatBusy.value = true
        _chatMessages.value = historySnapshot + userMsg

        viewModelScope.launch {
            try {
                val fullReply = aiRepository.sendChatTurnStream(
                    siteContext = siteContext,
                    history = historySnapshot,
                    userMessage = clean,
                    onDelta = { accumulated ->
                        _chatMessages.update { list ->
                            val withoutPlaceholder = list.filterNot { it.id == placeholderId }
                            withoutPlaceholder + AiChatMessage(
                                id = placeholderId,
                                isUser = false,
                                text = accumulated,
                                isStreaming = true
                            )
                        }
                    }
                )
                if (fullReply.isNotBlank()) {
                    _chatMessages.update { list ->
                        list.filterNot { it.id == placeholderId } + AiChatMessage(
                            isUser = false,
                            text = fullReply,
                            isStreaming = false
                        )
                    }
                } else {
                    _chatError.value = "Yapay zeka boş bir yanıt döndürdü."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatMessages.update { list -> list.filterNot { it.id == placeholderId } }
                _chatError.value = GeminiAiRepository.friendlyAiError(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatMessages.update { list -> list.filterNot { it.id == placeholderId } }
                _chatError.value = GeminiAiRepository.friendlyAiError(e)
            } finally {
                _chatBusy.value = false
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
        _chatError.value = null
    }

    fun extractTasks(siteContext: String, freeformText: String) {
        val clean = freeformText.trim()
        if (clean.length < 5) {
            _tasksResult.value = AiResultState.Error("Lütfen görev çıkarmak için biraz daha detaylı metin girin.")
            return
        }
        _tasksResult.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val drafts = aiRepository.extractTasksFromText(siteContext, clean)
                _tasksResult.value = if (drafts.isEmpty()) {
                    AiResultState.Error("Bu metinde ayrıştırılacak görev bulunamadı.")
                } else {
                    AiResultState.Success(drafts)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Task extraction timed out", e)
                _tasksResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Task extraction failed", e)
                _tasksResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            }
        }
    }

    fun markTaskDraftSaved(draftId: String) {
        val cur = _tasksResult.value
        if (cur is AiResultState.Success) {
            _tasksResult.value = AiResultState.Success(
                cur.data.map { if (it.id == draftId) it.copy(saved = true) else it }
            )
        }
    }

    fun draftDailyLog(siteContext: String, roughNotes: String, todayDateKey: String) {
        _logResult.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val draft = aiRepository.draftDailyLog(
                    siteContext = siteContext,
                    roughNotes = roughNotes.ifBlank { "Mevcut görev ve ekip verilerine göre gün sonu özeti oluştur." },
                    todayDateKey = todayDateKey
                )
                _logResult.value = AiResultState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily log draft timed out", e)
                _logResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily log draft failed", e)
                _logResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            }
        }
    }

    fun markDailyLogDraftSaved() {
        val cur = _logResult.value
        if (cur is AiResultState.Success) {
            _logResult.value = AiResultState.Success(cur.data.copy(saved = true))
        }
    }

    fun analyzeSafetyPhoto(siteContext: String, bitmap: Bitmap, userNote: String) {
        _safetyResult.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val analysis = aiRepository.analyzeSafetyPhoto(siteContext, bitmap, userNote)
                _safetyResult.value = AiResultState.Success(analysis)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Safety photo analysis timed out", e)
                _safetyResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Safety photo analysis failed", e)
                _safetyResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            }
        }
    }

    fun markSafetyFindingSaved(findingId: String) {
        val cur = _safetyResult.value
        if (cur is AiResultState.Success) {
            _safetyResult.value = AiResultState.Success(
                cur.data.copy(
                    findings = cur.data.findings.map {
                        if (it.id == findingId) it.copy(saved = true) else it
                    }
                )
            )
        }
    }

    fun runRiskAnalysis(siteContext: String) {
        _riskResult.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val assessment = aiRepository.analyzeSiteRisks(siteContext)
                _riskResult.value = AiResultState.Success(assessment)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Risk analysis timed out", e)
                _riskResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Risk analysis failed", e)
                _riskResult.value = AiResultState.Error(GeminiAiRepository.friendlyAiError(e))
            }
        }
    }
}
