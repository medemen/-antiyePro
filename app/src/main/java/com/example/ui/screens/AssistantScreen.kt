package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatMessage
import com.example.ai.AiResultState
import com.example.ai.AiTool
import com.example.ai.DailyLogDraft
import com.example.ai.ExtractedTaskDraft
import com.example.ai.SafetyAnalysisResult
import com.example.ai.SafetyFindingDraft
import com.example.ai.SiteRiskAssessment
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900

@Composable
fun AssistantScreen(
    hasSite: Boolean,
    siteName: String?,
    activeTool: AiTool,
    onToolChange: (AiTool) -> Unit,
    chatMessages: List<AiChatMessage>,
    chatBusy: Boolean,
    chatError: String?,
    tasksResult: AiResultState<List<ExtractedTaskDraft>>,
    logResult: AiResultState<DailyLogDraft>,
    safetyResult: AiResultState<SafetyAnalysisResult>,
    riskResult: AiResultState<SiteRiskAssessment>,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit,
    onExtractTasks: (String) -> Unit,
    onSaveTaskDraft: (ExtractedTaskDraft) -> Unit,
    onSaveAllTaskDrafts: (List<ExtractedTaskDraft>) -> Unit,
    onGenerateDailyLog: (String) -> Unit,
    onSaveDailyLogDraft: (DailyLogDraft) -> Unit,
    onAnalyzePhoto: (Bitmap, String) -> Unit,
    onSaveSafetyFinding: (SafetyFindingDraft) -> Unit,
    onRunRiskAnalysis: () -> Unit
) {
    if (!hasSite) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
            EmptyStateCard(
                icon = Icons.Default.AutoAwesome,
                title = "Önce Bir Şantiye Seçin",
                description = "Yapay zeka asistanının rapor, görev ve risk analizi üretebilmesi için aktif bir şantiye seçin."
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Active AI Tool Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiTool.entries.forEach { tool ->
                FilterChip(
                    selected = activeTool == tool,
                    onClick = { onToolChange(tool) },
                    label = { Text(tool.shortLabel, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SafetyOrange100,
                        selectedLabelColor = SafetyOrange700
                    ),
                    modifier = Modifier.testTag("ai_tool_${tool.name.lowercase()}")
                )
            }
        }

        when (activeTool) {
            AiTool.CHAT -> AiChatTool(
                siteName = siteName.orEmpty(),
                messages = chatMessages,
                isBusy = chatBusy,
                error = chatError,
                onSend = onSendChat,
                onClear = onClearChat
            )

            AiTool.DAILY_LOG -> AiDailyLogTool(
                state = logResult,
                onGenerate = onGenerateDailyLog,
                onSaveDraft = onSaveDailyLogDraft
            )

            AiTool.PHOTO_SAFETY -> AiPhotoSafetyTool(
                state = safetyResult,
                onAnalyze = onAnalyzePhoto,
                onSaveFinding = onSaveSafetyFinding
            )

            AiTool.EXTRACT_TASKS -> AiExtractTasksTool(
                state = tasksResult,
                onExtract = onExtractTasks,
                onSaveTask = onSaveTaskDraft,
                onSaveAll = onSaveAllTaskDrafts
            )

            AiTool.RISK_ANALYSIS -> AiRiskAnalysisTool(
                state = riskResult,
                onRunAnalysis = onRunRiskAnalysis
            )
        }
    }
}

@Composable
private fun AiChatTool(
    siteName: String,
    messages: List<AiChatMessage>,
    isBusy: Boolean,
    error: String?,
    onSend: (String) -> Unit,
    onClear: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = remember {
        listOf(
            "Bugün hangi risklere öncelik vermeliyim?",
            "Kritik stok ve bütçe durumunu özetle",
            "Yarınki ekip planı için öneri ver"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SafetyOrange700)
                                Text(
                                    text = "$siteName Asistanı",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SlateNavy900,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                "Görevler, ekip puantajı, stok, İSG ve bütçe verilerinizi bilen şantiye asistanınıza soru sorabilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateGray600
                            )
                            quickPrompts.forEach { prompt ->
                                Surface(
                                    onClick = { onSend(prompt) },
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateNavy900,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) SlateNavy900 else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = if (msg.isUser) null else BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) Color.White else SlateNavy900,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            if (isBusy && messages.lastOrNull()?.isStreaming != true) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(4.dp)
                    ) {
                        CircularProgressIndicator(color = SafetyOrange700, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text("Yanıt hazırlanıyor...", style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                    }
                }
            }

            if (error != null) {
                item { ErrorStateCard(error) }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Sohbeti temizle", tint = SlateGray600)
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Şantiye hakkında sorun...") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("ai_chat_input")
                )
                Spacer(Modifier.width(2.dp))
                Surface(
                    onClick = {
                        val trimmed = input.trim()
                        if (trimmed.isNotEmpty() && !isBusy) {
                            onSend(trimmed)
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !isBusy,
                    color = if (input.isNotBlank() && !isBusy) SafetyOrange700 else SlateBorder,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp).testTag("ai_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Gönder",
                        tint = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
