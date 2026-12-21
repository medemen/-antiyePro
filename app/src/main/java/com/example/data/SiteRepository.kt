package com.example.data

import com.example.data.model.Site
import com.example.data.model.SiteStatus
import com.example.data.model.UserProfile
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
import java.security.SecureRandom

class SiteRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth
    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Saha Yöneticisi" }.take(80)
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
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

    suspend fun saveActiveSiteId(siteId: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "activeSiteId" to siteId.take(128),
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

    fun observeSites(): Flow<List<Site>> = flow {
        val uid = requireUserId()
        val path = "sites"
        emitAll(
            db.collection("sites")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Site::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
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

    suspend fun createSite(
        name: String,
        location: String,
        clientName: String,
        totalBudget: Double,
        status: SiteStatus = SiteStatus.ACTIVE
    ): Result<String> {
        var docPath = "sites"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..100) { "Şantiye adı 2-100 karakter arasında olmalıdır." }
            require(totalBudget >= 0.0) { "Bütçe negatif olamaz." }

            val siteRef = db.collection("sites").document()
            val inviteCode = generateInviteCode()
            val inviteRef = db.collection("site_invites").document(inviteCode)
            docPath = siteRef.path

            val batch = db.batch()
            batch.set(
                siteRef,
                mapOf(
                    "name" to cleanName,
                    "location" to location.trim().take(160),
                    "clientName" to clientName.trim().take(100),
                    "status" to status.name,
                    "totalBudget" to totalBudget,
                    "progressPercent" to 0L,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "inviteCode" to inviteCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                inviteRef,
                mapOf(
                    "siteId" to siteRef.id,
                    "ownerId" to uid,
                    "siteName" to cleanName,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            saveActiveSiteId(siteRef.id)
            Result.success(siteRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSite(
        siteId: String,
        name: String,
        location: String,
        clientName: String,
        totalBudget: Double,
        status: SiteStatus,
        progressPercent: Int
    ): Result<Unit> {
        val docPath = "sites/$siteId"
        return try {
            requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..100) { "Şantiye adı 2-100 karakter arasında olmalıdır." }
            require(totalBudget >= 0.0) { "Bütçe negatif olamaz." }
            db.collection("sites").document(siteId).update(
                mapOf(
                    "name" to cleanName,
                    "location" to location.trim().take(160),
                    "clientName" to clientName.trim().take(100),
                    "status" to status.name,
                    "totalBudget" to totalBudget,
                    "progressPercent" to progressPercent.coerceIn(0, 100).toLong(),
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

    suspend fun joinSiteByCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        var docPath = "site_invites/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 6..16 && code.matches(Regex("^[A-Z0-9]+$"))) {
                "Geçerli bir 6 haneli davet kodu girin."
            }
            val inviteSnap = db.collection("site_invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Davet kodu bulunamadı."))
            }
            val active = inviteSnap.getBoolean("active") ?: false
            if (!active) {
                return Result.failure(IllegalStateException("Bu davet kodu artık aktif değil."))
            }
            val siteId = inviteSnap.getString("siteId").orEmpty()
            if (siteId.isBlank()) {
                return Result.failure(IllegalStateException("Davet kodu geçersiz şantiye bilgisi içeriyor."))
            }
            docPath = "sites/$siteId"
            db.collection("sites").document(siteId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            saveActiveSiteId(siteId)
            Result.success(siteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Propagates updated site memberUids down to existing subcollection docs so newly joined
     * team members gain access to historical records without needing get() inside allow list.
     * Callable only by site owner per firestore.rules.
     */
    suspend fun syncMembersToSubcollections(site: Site): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (site.ownerId != uid || site.memberUids.size <= 1) return Result.success(0)

        val subcollections = listOf(
            "tasks", "daily_logs", "safety_issues",
            "workers", "attendance", "materials", "expenses"
        )
        var updatedCount = 0
        return try {
            val siteRef = db.collection("sites").document(site.id)
            for (sub in subcollections) {
                val snap = siteRef.collection(sub)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                val batch = db.batch()
                var batchOps = 0
                for (doc in snap.documents) {
                    val currentMembers = (doc.get("memberUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.toSet()
                        ?: emptySet()
                    if (!currentMembers.containsAll(site.memberUids)) {
                        val merged = (currentMembers + site.memberUids).distinct().take(25)
                        batch.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to merged,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        batchOps++
                        updatedCount++
                    }
                }
                if (batchOps > 0) batch.commit().await()
            }
            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sites/${site.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteSite(siteId: String): Result<Unit> {
        val docPath = "sites/$siteId"
        return try {
            requireUserId()
            db.collection("sites").document(siteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
