package com.example.ai

import com.example.data.model.IssueCategory
import com.example.data.model.IssueSeverity
import com.example.data.model.TaskPriority
import com.example.data.model.WeatherType
import java.util.UUID

enum class AiTool(val label: String, val shortLabel: String) {
    CHAT("Saha Sohbeti", "Sohbet"),
    DAILY_LOG("Günlük Rapor Taslağı", "Rapor"),
    PHOTO_SAFETY("Fotoğraf İSG Analizi", "İSG Foto"),
    EXTRACT_TASKS("Metinden Görev Çıkar", "Görevler"),
    RISK_ANALYSIS("Bütçe & Stok Risk Analizi", "Risk")
}

sealed interface AiResultState<out T> {
    data object Idle : AiResultState<Nothing>
    data object Loading : AiResultState<Nothing>
    data class Streaming(val text: String) : AiResultState<Nothing>
    data class Success<T>(val data: T) : AiResultState<T>
    data class Error(val message: String) : AiResultState<Nothing>
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class ExtractedTaskDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val phase: String,
    val assigneeName: String,
    val priority: TaskPriority,
    val dueDateText: String,
    val saved: Boolean = false
)

data class DailyLogDraft(
    val dateKey: String,
    val weather: WeatherType,
    val workerCount: Int,
    val summary: String,
    val notes: String,
    val saved: Boolean = false
)

data class SafetyFindingDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val zone: String,
    val category: IssueCategory,
    val severity: IssueSeverity,
    val description: String,
    val saved: Boolean = false
)

data class SafetyAnalysisResult(
    val overallSummary: String,
    val findings: List<SafetyFindingDraft>
)

data class SiteRiskAssessment(
    val overallStatus: String,
    val budgetSummary: String,
    val stockSummary: String,
    val scheduleSummary: String,
    val priorityActions: List<String>
)
