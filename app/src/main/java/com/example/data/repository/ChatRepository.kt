package com.example.data.repository

import com.example.core.firestore.OperationType
import com.example.core.firestore.handleFirestoreError
import com.example.domain.model.ChatMessage
import com.example.domain.model.UserProfile
import com.example.domain.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: error("User must be signed in with Google before accessing Firestore.")

    private var lastSentTimestampMs: Long = 0L
    private var lastSentText: String = ""
    private val pendingNonces = mutableSetOf<String>()

    fun observeCommunityMessages(communityId: String, limit: Long = CHAT_PAGE_SIZE): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "messages"
        db.collection(path)
            .whereEqualTo("communityId", communityId)
            .whereEqualTo("status", "active")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .asReversed()
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun fetchOlderMessages(
        communityId: String,
        beforeCreatedAt: Timestamp,
        limit: Long = CHAT_PAGE_SIZE
    ): Result<List<ChatMessage>> {
        val path = "messages"
        return try {
            requireUserId()
            val snapshot = db.collection(path)
                .whereEqualTo("communityId", communityId)
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(beforeCreatedAt)
                .limit(limit)
                .get()
                .await()
            val older = snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .asReversed()
            Result.success(older)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        communityId: String,
        text: String,
        senderProfile: UserProfile,
        clientNonce: String
    ): Result<SendMessageStatus> {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > 1000) {
            return Result.success(SendMessageStatus.EMPTY_OR_TOO_LONG)
        }
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastSentTimestampMs < 1500L) {
            return Result.success(SendMessageStatus.RATE_LIMITED)
        }
        if (trimmed == lastSentText && nowMs - lastSentTimestampMs < 10_000L) {
            return Result.success(SendMessageStatus.DUPLICATE)
        }
        if (!pendingNonces.add(clientNonce)) {
            return Result.success(SendMessageStatus.DUPLICATE)
        }

        val docRef = db.collection("messages").document(clientNonce)
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "communityId" to communityId,
                "senderId" to uid,
                "senderName" to senderProfile.displayName.ifBlank { "Member" },
                "senderAvatarKey" to senderProfile.avatarKey.ifBlank { "photo_community_culture" },
                "text" to trimmed,
                "messageType" to "text",
                "status" to "active",
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            docRef.set(payload).await()
            lastSentTimestampMs = System.currentTimeMillis()
            lastSentText = trimmed
            Result.success(SendMessageStatus.SENT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        } finally {
            pendingNonces.remove(clientNonce)
        }
    }

    suspend fun removeMessage(messageId: String): Result<Unit> {
        val path = "messages/$messageId"
        return try {
            requireUserId()
            db.collection("messages").document(messageId).update(
                mapOf(
                    "status" to "removed",
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val CHAT_PAGE_SIZE = 40L
    }
}

enum class SendMessageStatus {
    SENT,
    RATE_LIMITED,
    DUPLICATE,
    EMPTY_OR_TOO_LONG
}
