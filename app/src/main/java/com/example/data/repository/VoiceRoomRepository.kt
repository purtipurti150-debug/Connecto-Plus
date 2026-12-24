package com.example.data.repository

import com.example.core.firestore.OperationType
import com.example.core.firestore.handleFirestoreError
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceParticipant
import com.example.domain.model.VoiceRoom
import com.example.domain.model.mapWithoutNulls
import com.example.domain.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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

class VoiceRoomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: error("User must be signed in with Google before accessing Firestore.")

    fun observeActiveVoiceRooms(limit: Long = DEFAULT_ROOMS_LIMIT): Flow<List<VoiceRoom>> = flow {
        val uid = requireUserId()
        val path = "voice_rooms"
        db.collection(path)
            .whereIn("status", listOf("live", "scheduled"))
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeVoiceRoom(roomId: String): Flow<VoiceRoom?> = flow {
        val uid = requireUserId()
        val path = "voice_rooms/$roomId"
        db.collection("voice_rooms").document(roomId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.GET, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeParticipants(roomId: String, limit: Long = DEFAULT_PARTICIPANTS_LIMIT): Flow<List<VoiceParticipant>> = flow {
        val uid = requireUserId()
        val path = "voice_rooms/$roomId/participants"
        db.collection("voice_rooms").document(roomId)
            .collection("participants")
            .orderBy("joinedAt", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VoiceParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createVoiceRoom(
        communityId: String,
        titleHi: String,
        titleEn: String,
        topicHi: String,
        topicEn: String,
        hostProfile: UserProfile
    ): Result<String> {
        val roomRef = db.collection("voice_rooms").document()
        return try {
            val uid = requireUserId()
            require(titleHi.trim().length in 2..100) { "Room title must be 2-100 chars" }
            val payload = mapWithoutNulls(
                mapOf(
                    "communityId" to communityId,
                    "hostId" to uid,
                    "hostName" to hostProfile.displayName.ifBlank { "Host" },
                    "titleHi" to titleHi.trim(),
                    "titleEn" to titleEn.trim().ifBlank { titleHi.trim() },
                    "topicHi" to topicHi.trim().take(240),
                    "topicEn" to topicEn.trim().ifBlank { topicHi.trim() }.take(240),
                    "status" to "live",
                    "locked" to false,
                    "speakerLimit" to 6L,
                    "participantCount" to 1L,
                    "moderatorUids" to listOf(uid),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            )
            val partRef = roomRef.collection("participants").document(uid)
            val hostPayload = mapOf(
                "roomId" to roomRef.id,
                "userId" to uid,
                "displayName" to hostProfile.displayName.ifBlank { "Host" },
                "avatarKey" to hostProfile.avatarKey.ifBlank { "photo_community_culture" },
                "role" to "host",
                "muted" to true,
                "handRaised" to false,
                "speaking" to false,
                "joinedAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            db.batch().apply {
                set(roomRef, payload)
                set(partRef, hostPayload)
            }.commit().await()
            Result.success(roomRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomId: String, profile: UserProfile, isHost: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val roomRef = db.collection("voice_rooms").document(roomId)
        val partRef = roomRef.collection("participants").document(uid)
        return try {
            if (partRef.get().await().exists()) return Result.success(Unit)
            val role = if (isHost) "host" else "listener"
            val participantPayload = mapOf(
                "roomId" to roomId,
                "userId" to uid,
                "displayName" to profile.displayName.ifBlank { "Listener" },
                "avatarKey" to profile.avatarKey.ifBlank { "photo_community_culture" },
                "role" to role,
                "muted" to true,
                "handRaised" to false,
                "speaking" to false,
                "joinedAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            db.batch().apply {
                set(partRef, participantPayload)
                update(
                    roomRef,
                    mapOf(
                        "participantCount" to FieldValue.increment(1L),
                        "updatedAt" to serverTs()
                    )
                )
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, partRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val roomRef = db.collection("voice_rooms").document(roomId)
        val partRef = roomRef.collection("participants").document(uid)
        return try {
            if (!partRef.get().await().exists()) return Result.success(Unit)
            val roomSnap = roomRef.get().await()
            val count = roomSnap.getLong("participantCount") ?: 1L
            db.batch().apply {
                delete(partRef)
                if (count > 0L) {
                    update(
                        roomRef,
                        mapOf(
                            "participantCount" to FieldValue.increment(-1L),
                            "updatedAt" to serverTs()
                        )
                    )
                }
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, partRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMyMicAndHand(roomId: String, muted: Boolean, handRaised: Boolean, speaking: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val partRef = db.collection("voice_rooms").document(roomId).collection("participants").document(uid)
        return try {
            partRef.update(
                mapOf(
                    "muted" to muted,
                    "handRaised" to handRaised,
                    "speaking" to speaking,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, partRef.path)
            Result.failure(e)
        }
    }

    suspend fun moderateParticipant(roomId: String, targetUserId: String, newRole: String, muted: Boolean): Result<Unit> {
        val partRef = db.collection("voice_rooms").document(roomId).collection("participants").document(targetUserId)
        return try {
            requireUserId()
            partRef.update(
                mapOf(
                    "role" to newRole,
                    "muted" to muted,
                    "handRaised" to false,
                    "speaking" to false,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, partRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoomLock(roomId: String, locked: Boolean): Result<Unit> {
        val roomRef = db.collection("voice_rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(mapOf("locked" to locked, "updatedAt" to serverTs())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun endRoom(roomId: String): Result<Unit> {
        val roomRef = db.collection("voice_rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(mapOf("status" to "ended", "updatedAt" to serverTs())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_ROOMS_LIMIT = 25L
        const val DEFAULT_PARTICIPANTS_LIMIT = 60L
    }
}
