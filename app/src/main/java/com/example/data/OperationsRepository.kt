package com.example.data

import com.example.data.model.DailyLog
import com.example.data.model.IssueCategory
import com.example.data.model.IssueSeverity
import com.example.data.model.IssueStatus
import com.example.data.model.SafetyIssue
import com.example.data.model.Site
import com.example.data.model.SiteTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.WeatherType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OperationsRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")

    private fun safeMembers(site: Site, uid: String): List<String> =
        (site.memberUids + uid).distinct().take(25)

    // --- TASKS ---

    fun observeTasks(siteId: String): Flow<List<SiteTask>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/tasks"
        emitAll(
            db.collection("sites").document(siteId).collection("tasks")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SiteTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<SiteTask> { it.status == TaskStatus.DONE.name }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addTask(
        site: Site,
        title: String,
        description: String,
        phase: String,
        assigneeName: String,
        priority: TaskPriority,
        status: TaskStatus,
        progress: Int,
        dueDateText: String
    ): Result<Unit> {
        val docPath = "sites/${site.id}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..140) { "Görev başlığı 2-140 karakter olmalıdır." }
            val ref = db.collection("sites").document(site.id).collection("tasks").document()
            ref.set(
                mapOf(
                    "siteId" to site.id,
                    "ownerId" to site.ownerId,
                    "memberUids" to safeMembers(site, uid),
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "phase" to phase.trim().take(60),
                    "assigneeName" to assigneeName.trim().take(80),
                    "priority" to priority.name,
                    "status" to status.name,
                    "progress" to (if (status == TaskStatus.DONE) 100L else progress.coerceIn(0, 100).toLong()),
                    "dueDateText" to dueDateText.trim().take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        siteId: String,
        taskId: String,
        title: String,
        description: String,
        phase: String,
        assigneeName: String,
        priority: TaskPriority,
        status: TaskStatus,
        progress: Int,
        dueDateText: String
    ): Result<Unit> {
        val docPath = "sites/$siteId/tasks/$taskId"
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..140) { "Görev başlığı 2-140 karakter olmalıdır." }
            db.collection("sites").document(siteId).collection("tasks").document(taskId).update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "phase" to phase.trim().take(60),
                    "assigneeName" to assigneeName.trim().take(80),
                    "priority" to priority.name,
                    "status" to status.name,
                    "progress" to (if (status == TaskStatus.DONE) 100L else progress.coerceIn(0, 100).toLong()),
                    "dueDateText" to dueDateText.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(siteId: String, taskId: String, status: TaskStatus, progress: Int): Result<Unit> {
        val docPath = "sites/$siteId/tasks/$taskId"
        return try {
            requireUserId()
            val resolvedProgress = if (status == TaskStatus.DONE) 100L else progress.coerceIn(0, 100).toLong()
            db.collection("sites").document(siteId).collection("tasks").document(taskId).update(
                mapOf(
                    "status" to status.name,
                    "progress" to resolvedProgress,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(siteId: String, taskId: String): Result<Unit> {
        val docPath = "sites/$siteId/tasks/$taskId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- DAILY LOGS ---

    fun observeDailyLogs(siteId: String): Flow<List<DailyLog>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/daily_logs"
        emitAll(
            db.collection("sites").document(siteId).collection("daily_logs")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<DailyLog> { it.dateKey }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addDailyLog(
        site: Site,
        dateKey: String,
        weather: WeatherType,
        workerCount: Int,
        summary: String,
        notes: String,
        authorName: String
    ): Result<Unit> {
        val docPath = "sites/${site.id}/daily_logs"
        return try {
            val uid = requireUserId()
            val cleanSummary = summary.trim()
            require(cleanSummary.length in 2..300) { "Günlük özet 2-300 karakter olmalıdır." }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Tarih formatı YYYY-AA-GG olmalıdır." }
            val ref = db.collection("sites").document(site.id).collection("daily_logs").document()
            ref.set(
                mapOf(
                    "siteId" to site.id,
                    "ownerId" to site.ownerId,
                    "memberUids" to safeMembers(site, uid),
                    "dateKey" to dateKey,
                    "weather" to weather.name,
                    "workerCount" to workerCount.coerceIn(0, 5000).toLong(),
                    "summary" to cleanSummary,
                    "notes" to notes.trim().take(2000),
                    "authorName" to authorName.trim().ifBlank { "Saha Sorumlusu" }.take(80),
                    "authorId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDailyLog(
        siteId: String,
        logId: String,
        dateKey: String,
        weather: WeatherType,
        workerCount: Int,
        summary: String,
        notes: String
    ): Result<Unit> {
        val docPath = "sites/$siteId/daily_logs/$logId"
        return try {
            requireUserId()
            val cleanSummary = summary.trim()
            require(cleanSummary.length in 2..300) { "Günlük özet 2-300 karakter olmalıdır." }
            db.collection("sites").document(siteId).collection("daily_logs").document(logId).update(
                mapOf(
                    "dateKey" to dateKey,
                    "weather" to weather.name,
                    "workerCount" to workerCount.coerceIn(0, 5000).toLong(),
                    "summary" to cleanSummary,
                    "notes" to notes.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyLog(siteId: String, logId: String): Result<Unit> {
        val docPath = "sites/$siteId/daily_logs/$logId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("daily_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SAFETY ISSUES & PUNCH LIST ---

    fun observeSafetyIssues(siteId: String): Flow<List<SafetyIssue>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/safety_issues"
        emitAll(
            db.collection("sites").document(siteId).collection("safety_issues")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SafetyIssue::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<SafetyIssue> { it.status == IssueStatus.RESOLVED.name }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addSafetyIssue(
        site: Site,
        title: String,
        zone: String,
        category: IssueCategory,
        severity: IssueSeverity,
        description: String,
        reportedByName: String
    ): Result<Unit> {
        val docPath = "sites/${site.id}/safety_issues"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..140) { "Kayıt başlığı 2-140 karakter olmalıdır." }
            val ref = db.collection("sites").document(site.id).collection("safety_issues").document()
            ref.set(
                mapOf(
                    "siteId" to site.id,
                    "ownerId" to site.ownerId,
                    "memberUids" to safeMembers(site, uid),
                    "title" to cleanTitle,
                    "zone" to zone.trim().take(80),
                    "category" to category.name,
                    "severity" to severity.name,
                    "status" to IssueStatus.OPEN.name,
                    "description" to description.trim().take(1500),
                    "reportedByName" to reportedByName.trim().ifBlank { "Saha Sorumlusu" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSafetyIssueStatus(
        siteId: String,
        issueId: String,
        status: IssueStatus
    ): Result<Unit> {
        val docPath = "sites/$siteId/safety_issues/$issueId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("safety_issues").document(issueId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSafetyIssue(
        siteId: String,
        issueId: String,
        title: String,
        zone: String,
        category: IssueCategory,
        severity: IssueSeverity,
        status: IssueStatus,
        description: String
    ): Result<Unit> {
        val docPath = "sites/$siteId/safety_issues/$issueId"
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..140) { "Kayıt başlığı 2-140 karakter olmalıdır." }
            db.collection("sites").document(siteId).collection("safety_issues").document(issueId).update(
                mapOf(
                    "title" to cleanTitle,
                    "zone" to zone.trim().take(80),
                    "category" to category.name,
                    "severity" to severity.name,
                    "status" to status.name,
                    "description" to description.trim().take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSafetyIssue(siteId: String, issueId: String): Result<Unit> {
        val docPath = "sites/$siteId/safety_issues/$issueId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("safety_issues").document(issueId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
