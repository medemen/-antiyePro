package com.example.data

import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.MaterialItem
import com.example.data.model.Site
import com.example.data.model.Worker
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

class ResourcesRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")

    private fun safeMembers(site: Site, uid: String): List<String> =
        (site.memberUids + uid).distinct().take(25)

    // --- WORKERS ---

    fun observeWorkers(siteId: String): Flow<List<Worker>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/workers"
        emitAll(
            db.collection("sites").document(siteId).collection("workers")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Worker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Worker> { it.active }.thenBy { it.fullName.lowercase() })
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

    suspend fun addWorker(
        site: Site,
        fullName: String,
        role: String,
        trade: String,
        dailyRate: Double,
        phone: String
    ): Result<Unit> {
        val docPath = "sites/${site.id}/workers"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..100) { "Personel adı 2-100 karakter olmalıdır." }
            require(dailyRate >= 0.0) { "Günlük yevmiye negatif olamaz." }
            val ref = db.collection("sites").document(site.id).collection("workers").document()
            ref.set(
                mapOf(
                    "siteId" to site.id,
                    "ownerId" to site.ownerId,
                    "memberUids" to safeMembers(site, uid),
                    "fullName" to cleanName,
                    "role" to role.trim().take(60),
                    "trade" to trade.trim().take(60),
                    "dailyRate" to dailyRate,
                    "phone" to phone.trim().take(30),
                    "active" to true,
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

    suspend fun updateWorker(
        siteId: String,
        workerId: String,
        fullName: String,
        role: String,
        trade: String,
        dailyRate: Double,
        phone: String,
        active: Boolean
    ): Result<Unit> {
        val docPath = "sites/$siteId/workers/$workerId"
        return try {
            requireUserId()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..100) { "Personel adı 2-100 karakter olmalıdır." }
            db.collection("sites").document(siteId).collection("workers").document(workerId).update(
                mapOf(
                    "fullName" to cleanName,
                    "role" to role.trim().take(60),
                    "trade" to trade.trim().take(60),
                    "dailyRate" to dailyRate.coerceAtLeast(0.0),
                    "phone" to phone.trim().take(30),
                    "active" to active,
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

    suspend fun deleteWorker(siteId: String, workerId: String): Result<Unit> {
        val docPath = "sites/$siteId/workers/$workerId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("workers").document(workerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ATTENDANCE ---

    fun observeAttendance(siteId: String): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/attendance"
        emitAll(
            db.collection("sites").document(siteId).collection("attendance")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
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

    suspend fun markAttendance(
        site: Site,
        worker: Worker,
        dateKey: String,
        status: AttendanceStatus,
        note: String = ""
    ): Result<Unit> {
        val docId = "${worker.id}_$dateKey".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val docPath = "sites/${site.id}/attendance/$docId"
        return try {
            val uid = requireUserId()
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Geçersiz tarih formatı." }
            val ref = db.collection("sites").document(site.id).collection("attendance").document(docId)
            val snap = ref.get().await()
            val computedWage = worker.dailyRate * status.multiplier
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "status" to status.name,
                        "dailyWage" to computedWage,
                        "note" to note.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "siteId" to site.id,
                        "ownerId" to site.ownerId,
                        "memberUids" to safeMembers(site, uid),
                        "workerId" to worker.id,
                        "workerName" to worker.fullName.take(100),
                        "dateKey" to dateKey,
                        "status" to status.name,
                        "dailyWage" to computedWage,
                        "note" to note.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- MATERIALS ---

    fun observeMaterials(siteId: String): Flow<List<MaterialItem>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/materials"
        emitAll(
            db.collection("sites").document(siteId).collection("materials")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MaterialItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<MaterialItem> { it.isLowStock }
                                .thenBy { it.name.lowercase() }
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

    suspend fun addMaterial(
        site: Site,
        name: String,
        category: String,
        unit: String,
        quantity: Double,
        minThreshold: Double,
        unitCost: Double,
        note: String
    ): Result<Unit> {
        val docPath = "sites/${site.id}/materials"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanUnit = unit.trim().ifBlank { "Adet" }
            require(cleanName.length in 2..100) { "Malzeme adı 2-100 karakter olmalıdır." }
            val ref = db.collection("sites").document(site.id).collection("materials").document()
            ref.set(
                mapOf(
                    "siteId" to site.id,
                    "ownerId" to site.ownerId,
                    "memberUids" to safeMembers(site, uid),
                    "name" to cleanName,
                    "category" to category.trim().take(60),
                    "unit" to cleanUnit.take(24),
                    "quantity" to quantity.coerceAtLeast(0.0),
                    "minThreshold" to minThreshold.coerceAtLeast(0.0),
                    "unitCost" to unitCost.coerceAtLeast(0.0),
                    "lastMovementNote" to note.trim().take(200),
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

    suspend fun adjustMaterialQuantity(
        siteId: String,
        materialId: String,
        newQuantity: Double,
        movementNote: String
    ): Result<Unit> {
        val docPath = "sites/$siteId/materials/$materialId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("materials").document(materialId).update(
                mapOf(
                    "quantity" to newQuantity.coerceAtLeast(0.0),
                    "lastMovementNote" to movementNote.trim().take(200),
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

    suspend fun updateMaterial(
        siteId: String,
        materialId: String,
        name: String,
        category: String,
        unit: String,
        quantity: Double,
        minThreshold: Double,
        unitCost: Double,
        note: String
    ): Result<Unit> {
        val docPath = "sites/$siteId/materials/$materialId"
        return try {
            requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..100) { "Malzeme adı 2-100 karakter olmalıdır." }
            db.collection("sites").document(siteId).collection("materials").document(materialId).update(
                mapOf(
                    "name" to cleanName,
                    "category" to category.trim().take(60),
                    "unit" to unit.trim().ifBlank { "Adet" }.take(24),
                    "quantity" to quantity.coerceAtLeast(0.0),
                    "minThreshold" to minThreshold.coerceAtLeast(0.0),
                    "unitCost" to unitCost.coerceAtLeast(0.0),
                    "lastMovementNote" to note.trim().take(200),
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

    suspend fun deleteMaterial(siteId: String, materialId: String): Result<Unit> {
        val docPath = "sites/$siteId/materials/$materialId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("materials").document(materialId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- EXPENSES ---

    fun observeExpenses(siteId: String): Flow<List<ExpenseRecord>> = flow {
        val uid = requireUserId()
        val path = "sites/$siteId/expenses"
        emitAll(
            db.collection("sites").document(siteId).collection("expenses")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ExpenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ExpenseRecord> { it.dateKey }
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

    suspend fun addExpense(
        site: Site,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        dateKey: String,
        vendor: String,
        note: String,
        recordedByName: String
    ): Result<Unit> {
        val docPath = "sites/${site.id}/expenses"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..140) { "Gider başlığı 2-140 karakter olmalıdır." }
            require(amount > 0.0) { "Tutar sıfırdan büyük olmalıdır." }
            val ref = db.collection("sites").document(site.id).collection("expenses").document()
            ref.set(
                mapOf(
                    "siteId" to site.id,
                    "ownerId" to site.ownerId,
                    "memberUids" to safeMembers(site, uid),
                    "title" to cleanTitle,
                    "category" to category.name,
                    "amount" to amount,
                    "dateKey" to dateKey,
                    "vendor" to vendor.trim().take(100),
                    "note" to note.trim().take(500),
                    "recordedByName" to recordedByName.trim().ifBlank { "Saha Sorumlusu" }.take(80),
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

    suspend fun updateExpense(
        siteId: String,
        expenseId: String,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        dateKey: String,
        vendor: String,
        note: String
    ): Result<Unit> {
        val docPath = "sites/$siteId/expenses/$expenseId"
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..140) { "Gider başlığı 2-140 karakter olmalıdır." }
            require(amount > 0.0) { "Tutar sıfırdan büyük olmalıdır." }
            db.collection("sites").document(siteId).collection("expenses").document(expenseId).update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "amount" to amount,
                    "dateKey" to dateKey,
                    "vendor" to vendor.trim().take(100),
                    "note" to note.trim().take(500),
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

    suspend fun deleteExpense(siteId: String, expenseId: String): Result<Unit> {
        val docPath = "sites/$siteId/expenses/$expenseId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
