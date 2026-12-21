package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiResultState
import com.example.ai.DailyLogDraft
import com.example.ai.ExtractedTaskDraft
import com.example.ai.GeminiAiRepository
import com.example.ai.SafetyAnalysisResult
import com.example.ai.SafetyFindingDraft
import com.example.ai.SiteRiskAssessment
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.issueSeverityColors
import com.example.ui.components.taskPriorityColors
import com.example.ui.theme.EmeraldSuccess100
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.InfoBlue100
import com.example.ui.theme.InfoBlue700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDivider
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import kotlinx.coroutines.launch

@Composable
fun AiDailyLogTool(
    state: AiResultState<DailyLogDraft>,
    onGenerate: (String) -> Unit,
    onSaveDraft: (DailyLogDraft) -> Unit
) {
    var roughNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Günlük Rapor Taslağı", style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                    Text(
                        "Kısa saha notlarınızı yazın veya boş bırakarak aktif görev ve ekip verilerinden otomatik özet oluşturun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600
                    )
                    OutlinedTextField(
                        value = roughNotes,
                        onValueChange = { roughNotes = it },
                        label = { Text("Kaba saha notları (isteğe bağlı)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("ai_log_notes_input")
                    )
                    Button(
                        onClick = { onGenerate(roughNotes) },
                        enabled = state !is AiResultState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_generate_log_button")
                    ) {
                        if (state is AiResultState.Loading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Rapor hazırlanıyor...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Rapor Taslağı Oluştur", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (state) {
            is AiResultState.Error -> item { ErrorStateCard(state.message) }
            is AiResultState.Success -> item {
                val draft = state.data
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (draft.saved) EmeraldSuccess700 else SafetyOrange700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(draft.dateKey, SlateDivider, SlateNavy900)
                            StatusBadge(draft.weather.label, InfoBlue100, InfoBlue700)
                            StatusBadge("${draft.workerCount} kişi", SlateDivider, SlateNavy900)
                            if (draft.saved) StatusBadge("Kaydedildi", EmeraldSuccess100, EmeraldSuccess700)
                        }
                        Text(draft.summary, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                        if (draft.notes.isNotBlank()) {
                            Text(draft.notes, style = MaterialTheme.typography.bodyMedium, color = SlateGray600)
                        }
                        Button(
                            onClick = { onSaveDraft(draft) },
                            enabled = !draft.saved,
                            colors = ButtonDefaults.buttonColors(containerColor = if (draft.saved) EmeraldSuccess700 else SlateNavy900),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_save_log_button")
                        ) {
                            Icon(if (draft.saved) Icons.Default.CheckCircle else Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (draft.saved) "Şantiyeye Kaydedildi" else "Şantiyeye Kaydet")
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun AiExtractTasksTool(
    state: AiResultState<List<ExtractedTaskDraft>>,
    onExtract: (String) -> Unit,
    onSaveTask: (ExtractedTaskDraft) -> Unit,
    onSaveAll: (List<ExtractedTaskDraft>) -> Unit
) {
    var text by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Metinden Otomatik Görev Çıkar", style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                    Text(
                        "Toplantı notlarını veya mesaj metnini yapıştırın; yapay zeka aşama ve öncelikleriyle görev kartları oluştursun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Metin yapıştırın *") },
                        placeholder = { Text("Örn: Pazartesi Ahmet usta 3. kat kolon demirini bağlayacak, elektrik ekibi çarşamba borulama yapacak...") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("ai_tasks_input")
                    )
                    Button(
                        onClick = { onExtract(text) },
                        enabled = state !is AiResultState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_extract_tasks_button")
                    ) {
                        if (state is AiResultState.Loading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Görevler ayrıştırılıyor...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Görevleri Ayrıştır", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (state) {
            is AiResultState.Error -> item { ErrorStateCard(state.message) }
            is AiResultState.Success -> {
                val unsaved = state.data.filter { !it.saved }
                if (unsaved.size > 1) {
                    item {
                        Button(
                            onClick = { onSaveAll(unsaved) },
                            colors = ButtonDefaults.buttonColors(containerColor = SlateNavy900),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tümünü Kaydet (${unsaved.size})")
                        }
                    }
                }
                items(state.data, key = { it.id }) { draft ->
                    val (bg, fg) = taskPriorityColors(draft.priority)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (draft.saved) EmeraldSuccess700 else SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(draft.priority.label, bg, fg)
                                StatusBadge(draft.phase, SlateDivider, SlateNavy900)
                                if (draft.saved) StatusBadge("Kaydedildi", EmeraldSuccess100, EmeraldSuccess700)
                            }
                            Text(draft.title, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                            if (draft.description.isNotBlank()) {
                                Text(draft.description, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                            }
                            val meta = listOfNotNull(
                                draft.assigneeName.takeIf { it.isNotBlank() }?.let { "Sorumlu: $it" },
                                draft.dueDateText.takeIf { it.isNotBlank() }?.let { "Tarih: $it" }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.labelMedium, color = SafetyOrange700)
                            }
                            OutlinedButton(
                                onClick = { onSaveTask(draft) },
                                enabled = !draft.saved,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(if (draft.saved) Icons.Default.CheckCircle else Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (draft.saved) "Kaydedildi" else "Görevi Şantiyeye Ekle")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun AiPhotoSafetyTool(
    state: AiResultState<SafetyAnalysisResult>,
    onAnalyze: (Bitmap, String) -> Unit,
    onSaveFinding: (SafetyFindingDraft) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var note by remember { mutableStateOf("") }
    var pickerError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = GeminiAiRepository.decodeScaledBitmap(context, uri)
                if (decoded != null) {
                    selectedBitmap = decoded
                    pickerError = null
                } else {
                    pickerError = "Seçilen fotoğraf okunamadı. Lütfen başka bir görsel deneyin."
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fotoğraftan İSG ve Eksik Tespiti", style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                    Text(
                        "Saha fotoğrafı seçin; yapay zeka iş güvenliği risklerini, kalite eksiklerini ve düzeltici önlemleri çıkarsın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600
                    )
                    if (selectedBitmap != null) {
                        Image(
                            bitmap = selectedBitmap!!.asImageBitmap(),
                            contentDescription = "Analiz için seçilen şantiye fotoğrafı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_pick_photo_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedBitmap == null) "Fotoğraf Seç" else "Fotoğrafı Değiştir")
                    }
                    if (pickerError != null) {
                        Text(pickerError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Bölge / bağlam notu (isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { selectedBitmap?.let { onAnalyze(it, note) } },
                        enabled = selectedBitmap != null && state !is AiResultState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_analyze_photo_button")
                    ) {
                        if (state is AiResultState.Loading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Fotoğraf inceleniyor...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Riskleri Analiz Et", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (state) {
            is AiResultState.Error -> item { ErrorStateCard(state.message) }
            is AiResultState.Success -> {
                if (state.data.overallSummary.isNotBlank()) {
                    item {
                        Surface(
                            color = SafetyOrange100.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SafetyOrange700.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.data.overallSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateNavy900,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                items(state.data.findings, key = { it.id }) { finding ->
                    val (bg, fg) = issueSeverityColors(finding.severity)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (finding.saved) EmeraldSuccess700 else SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge("${finding.severity.label} · ${finding.category.label}", bg, fg)
                                if (finding.saved) StatusBadge("Kaydedildi", EmeraldSuccess100, EmeraldSuccess700)
                            }
                            Text(finding.title, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                            if (finding.zone.isNotBlank()) {
                                Text("Bölge: ${finding.zone}", style = MaterialTheme.typography.labelMedium, color = SafetyOrange700)
                            }
                            Text(finding.description, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                            OutlinedButton(
                                onClick = { onSaveFinding(finding) },
                                enabled = !finding.saved,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(if (finding.saved) Icons.Default.CheckCircle else Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (finding.saved) "Kaydedildi" else "İSG Listesine Kaydet")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun AiRiskAnalysisTool(
    state: AiResultState<SiteRiskAssessment>,
    onRunAnalysis: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bütçe, Stok ve Program Risk Analizi", style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                    Text(
                        "Aktif şantiyedeki harcamaları, kritik stokları, engellenen görevleri ve açık İSG kayıtlarını tarayarak yönetici özeti üretir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600
                    )
                    Button(
                        onClick = onRunAnalysis,
                        enabled = state !is AiResultState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = SlateNavy900),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_run_risk_button")
                    ) {
                        if (state is AiResultState.Loading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Veriler analiz ediliyor...")
                        } else {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Risk Analizini Çalıştır", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (state) {
            is AiResultState.Error -> item { ErrorStateCard(state.message) }
            is AiResultState.Success -> {
                val res = state.data
                item { RiskSectionCard("Genel Durum", res.overallStatus, SafetyOrange100, SlateNavy900) }
                if (res.budgetSummary.isNotBlank()) {
                    item { RiskSectionCard("Bütçe ve Nakit Akışı", res.budgetSummary, MaterialTheme.colorScheme.surface, SlateNavy900) }
                }
                if (res.stockSummary.isNotBlank()) {
                    item { RiskSectionCard("Malzeme ve Stok", res.stockSummary, MaterialTheme.colorScheme.surface, SlateNavy900) }
                }
                if (res.scheduleSummary.isNotBlank()) {
                    item { RiskSectionCard("İş Programı ve İSG", res.scheduleSummary, MaterialTheme.colorScheme.surface, SlateNavy900) }
                }
                if (res.priorityActions.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Öncelikli Aksiyonlar", style = MaterialTheme.typography.titleMedium, color = SafetyOrange700, fontWeight = FontWeight.Bold)
                                res.priorityActions.forEachIndexed { idx, action ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("${idx + 1}.", style = MaterialTheme.typography.labelLarge, color = SafetyOrange700, fontWeight = FontWeight.Bold)
                                        Text(action, style = MaterialTheme.typography.bodyMedium, color = SlateNavy900)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun RiskSectionCard(title: String, body: String, container: Color, ink: Color) {
    Surface(
        color = container,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = SafetyOrange700, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = ink)
        }
    }
}
