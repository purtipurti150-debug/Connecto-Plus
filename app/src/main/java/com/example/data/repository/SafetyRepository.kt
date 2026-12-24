package com.example.data.repository

import com.example.core.firestore.OperationType
import com.example.core.firestore.handleFirestoreError
import com.example.domain.model.AppNotification
import com.example.domain.model.ModerationAction
import com.example.domain.model.SafetyReport
import com.example.domain.model.mapWithoutNulls
import com.example.domain.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SafetyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: error("User must be signed in with Google before accessing Firestore.")

    fun observeNotifications(userId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<AppNotification>> = flow {
        val path = "notifications"
        db.collection(path)
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeReports(isAdmin: Boolean, userId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<SafetyReport>> = flow {
        val path = "reports"
        val base = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("reporterId", userId)
        }
        base.orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeModerationActions(isAdmin: Boolean, userId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<ModerationAction>> = flow {
        val path = "moderation_actions"
        val base = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("moderatorId", userId)
        }
        base.orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ModerationAction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun createWelcomeNotificationIfNeeded(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docRef = db.collection("notifications").document("welcome_$uid")
        return try {
            if (docRef.get().await().exists()) return Result.success(Unit)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "category" to "community",
                    "titleHi" to "कनेक्टो प्लस में आपका स्वागत है",
                    "titleEn" to "Welcome to Connecto Plus",
                    "bodyHi" to "समुदाय एक्सप्लोर करें, लाइव वॉइस रूम्स से जुड़ें और सुरक्षा केंद्र देखें।",
                    "bodyEn" to "Explore communities, join live voice rooms, and review the Safety Center.",
                    "read" to false,
                    "targetType" to "safety_center",
                    "targetId" to "safety",
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true, "updatedAt" to serverTs()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> {
        if (notificationIds.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            notificationIds.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    val ref = db.collection("notifications").document(id)
                    batch.update(ref, mapOf("read" to true, "updatedAt" to serverTs()))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        communityId: String?,
        reason: String,
        details: String
    ): Result<Unit> {
        val ref = db.collection("reports").document()
        val notifRef = db.collection("notifications").document()
        return try {
            val uid = requireUserId()
            require(details.trim().length in 3..600) { "Details must be 3-600 chars" }
            val reportPayload = mapWithoutNulls(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "communityId" to communityId?.takeIf { it.isNotBlank() },
                    "reason" to reason,
                    "details" to details.trim(),
                    "status" to "pending",
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            )
            val notifPayload = mapOf(
                "userId" to uid,
                "category" to "moderation",
                "titleHi" to "रिपोर्ट प्राप्त हुई",
                "titleEn" to "Report Received",
                "bodyHi" to "आपकी सुरक्षा रिपोर्ट सफलतापूर्वक दर्ज कर ली गई है।",
                "bodyEn" to "Your safety report has been logged for moderator review.",
                "read" to false,
                "targetType" to "safety_center",
                "targetId" to ref.id,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            db.batch().apply {
                set(ref, reportPayload)
                set(notifRef, notifPayload)
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun recordModerationAction(
        moderatorName: String,
        targetType: String,
        targetId: String,
        communityId: String?,
        actionType: String,
        reason: String,
        reportId: String? = null,
        newReportStatus: String? = null
    ): Result<Unit> {
        val actionRef = db.collection("moderation_actions").document()
        return try {
            val uid = requireUserId()
            val payload = mapWithoutNulls(
                mapOf(
                    "moderatorId" to uid,
                    "moderatorName" to moderatorName.ifBlank { "Moderator" },
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "communityId" to communityId?.takeIf { it.isNotBlank() },
                    "actionType" to actionType,
                    "reason" to reason.trim().ifBlank { "Policy enforcement" },
                    "reportId" to reportId?.takeIf { it.isNotBlank() },
                    "createdAt" to serverTs()
                )
            )
            val batch = db.batch()
            batch.set(actionRef, payload)
            if (!reportId.isNullOrBlank() && !newReportStatus.isNullOrBlank()) {
                val reportRef = db.collection("reports").document(reportId)
                batch.update(
                    reportRef,
                    mapOf(
                        "status" to newReportStatus,
                        "reviewedBy" to uid,
                        "updatedAt" to serverTs()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, actionRef.path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 30L
    }
}
