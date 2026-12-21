package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Enums with Turkish Display Labels & Safe Deserialization ---

enum class SiteStatus(val label: String) {
    PLANNING("Planlama"),
    ACTIVE("Aktif"),
    PAUSED("Durduruldu"),
    COMPLETED("Tamamlandı");

    companion object {
        fun fromRaw(raw: String?): SiteStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TaskPriority(val label: String) {
    LOW("Düşük"),
    MEDIUM("Orta"),
    HIGH("Yüksek"),
    CRITICAL("Kritik");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskStatus(val label: String) {
    TODO("Bekliyor"),
    IN_PROGRESS("Devam Ediyor"),
    BLOCKED("Engellendi"),
    DONE("Tamamlandı");

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: TODO
    }
}

enum class WeatherType(val label: String) {
    SUNNY("Güneşli"),
    CLOUDY("Bulutlu"),
    RAINY("Yağmurlu"),
    WINDY("Rüzgarlı");

    companion object {
        fun fromRaw(raw: String?): WeatherType =
            entries.firstOrNull { it.name == raw } ?: SUNNY
    }
}

enum class IssueCategory(val label: String) {
    SAFETY("İSG Riski"),
    DEFECT("Eksik / Kusur"),
    QUALITY("Kalite");

    companion object {
        fun fromRaw(raw: String?): IssueCategory =
            entries.firstOrNull { it.name == raw } ?: SAFETY
    }
}

enum class IssueSeverity(val label: String) {
    LOW("Düşük"),
    MEDIUM("Orta"),
    HIGH("Yüksek"),
    CRITICAL("Kritik");

    companion object {
        fun fromRaw(raw: String?): IssueSeverity =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class IssueStatus(val label: String) {
    OPEN("Açık"),
    IN_PROGRESS("Müdahalede"),
    RESOLVED("Çözüldü");

    companion object {
        fun fromRaw(raw: String?): IssueStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class AttendanceStatus(val label: String, val multiplier: Double) {
    PRESENT("Tam", 1.0),
    HALF_DAY("Yarım", 0.5),
    ABSENT("Yok", 0.0),
    LEAVE("İzinli", 0.0);

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class ExpenseCategory(val label: String) {
    MATERIAL("Malzeme"),
    LABOR("İşçilik"),
    EQUIPMENT("Ekipman"),
    SUBCONTRACTOR("Taşeron"),
    OTHER("Diğer");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: MATERIAL
    }
}

// --- Firestore Data Models (All defaults, @Keep, @IgnoreExtraProperties, no is-prefixed Booleans) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val activeSiteId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Site(
    @DocumentId val id: String = "",
    val name: String = "",
    val location: String = "",
    val clientName: String = "",
    val status: String = SiteStatus.ACTIVE.name,
    val totalBudget: Double = 0.0,
    val progressPercent: Long = 0L,
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): SiteStatus = SiteStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SiteInvite(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val siteName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SiteTask(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val description: String = "",
    val phase: String = "",
    val assigneeName: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val progress: Long = 0L,
    val dueDateText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): TaskPriority = TaskPriority.fromRaw(priority)
    fun statusEnum(): TaskStatus = TaskStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val dateKey: String = "",
    val weather: String = WeatherType.SUNNY.name,
    val workerCount: Long = 0L,
    val summary: String = "",
    val notes: String = "",
    val authorName: String = "",
    val authorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun weatherEnum(): WeatherType = WeatherType.fromRaw(weather)
}

@Keep
@IgnoreExtraProperties
data class SafetyIssue(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val zone: String = "",
    val category: String = IssueCategory.SAFETY.name,
    val severity: String = IssueSeverity.MEDIUM.name,
    val status: String = IssueStatus.OPEN.name,
    val description: String = "",
    val reportedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): IssueCategory = IssueCategory.fromRaw(category)
    fun severityEnum(): IssueSeverity = IssueSeverity.fromRaw(severity)
    fun statusEnum(): IssueStatus = IssueStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Worker(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val fullName: String = "",
    val role: String = "",
    val trade: String = "",
    val dailyRate: Double = 0.0,
    val phone: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val workerId: String = "",
    val workerName: String = "",
    val dateKey: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val dailyWage: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): AttendanceStatus = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class MaterialItem(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val category: String = "",
    val unit: String = "",
    val quantity: Double = 0.0,
    val minThreshold: Double = 0.0,
    val unitCost: Double = 0.0,
    val lastMovementNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isLowStock: Boolean get() = quantity <= minThreshold
}

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val siteId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = ExpenseCategory.MATERIAL.name,
    val amount: Double = 0.0,
    val dateKey: String = "",
    val vendor: String = "",
    val note: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
}

data class SiteOverviewMetrics(
    val totalTasks: Int = 0,
    val doneTasks: Int = 0,
    val blockedTasks: Int = 0,
    val openSafetyIssues: Int = 0,
    val criticalSafetyIssues: Int = 0,
    val lowStockCount: Int = 0,
    val activeWorkers: Int = 0,
    val todayPresentCount: Int = 0,
    val totalSpent: Double = 0.0,
    val recentLogDate: String? = null,
    val computedProgress: Int = 0
)
