package com.example.data.repository

import com.example.core.firestore.OperationType
import com.example.core.firestore.handleFirestoreError
import com.example.domain.model.UserPrivateSettings
import com.example.domain.model.UserProfile
import com.example.domain.model.mapWithoutNulls
import com.example.domain.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(ex, OperationType.GET, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observePrivateSettings(userId: String): Flow<UserPrivateSettings?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/private/settings"
        db.collection("users").document(userId)
            .collection("private").document("settings")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserPrivateSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val ex = fsError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(ex, OperationType.GET, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val email = auth.currentUser?.email
        val verified = auth.currentUser?.isEmailVerified == true
        if (verified && email == BOOTSTRAPPED_ADMIN_EMAIL) return true
        return try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createOrCompleteProfile(
        displayName: String,
        handle: String,
        avatarKey: String,
        bio: String,
        bioVisible: Boolean,
        ageConfirmed: Boolean,
        languageCode: String,
        interests: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            require(displayName.trim().length in 2..60) { "Display name must be 2-60 chars" }
            require(cleanHandle.length in 3..32) { "Handle must be 3-32 chars" }
            require(ageConfirmed) { "Age confirmation required" }

            val userRef = db.collection("users").document(uid)
            val settingsRef = userRef.collection("private").document("settings")
            val existingSnap = userRef.get().await()
            val settingsSnap = settingsRef.get().await()

            val batch = db.batch()
            if (!existingSnap.exists()) {
                val payload = mapWithoutNulls(
                    mapOf(
                        "userId" to uid,
                        "handle" to cleanHandle,
                        "displayName" to displayName.trim(),
                        "avatarKey" to avatarKey.ifBlank { "photo_community_culture" },
                        "bio" to bio.trim().take(240),
                        "bioVisible" to bioVisible,
                        "ageConfirmed" to ageConfirmed,
                        "language" to if (languageCode == "en") "en" else "hi",
                        "interests" to interests.take(8),
                        "profileCompleted" to true,
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                )
                batch.set(userRef, payload)
            } else {
                batch.update(
                    userRef,
                    mapWithoutNulls(
                        mapOf(
                            "handle" to cleanHandle,
                            "displayName" to displayName.trim(),
                            "avatarKey" to avatarKey.ifBlank { "photo_community_culture" },
                            "bio" to bio.trim().take(240),
                            "bioVisible" to bioVisible,
                            "ageConfirmed" to ageConfirmed,
                            "language" to if (languageCode == "en") "en" else "hi",
                            "interests" to interests.take(8),
                            "profileCompleted" to true,
                            "updatedAt" to serverTs()
                        )
                    )
                )
            }

            if (!settingsSnap.exists()) {
                val settingsPayload = mapWithoutNulls(
                    mapOf(
                        "userId" to uid,
                        "email" to (auth.currentUser?.email ?: ""),
                        "notifyCommunities" to true,
                        "notifyMessages" to true,
                        "notifyModeration" to true,
                        "allowVoiceInvites" to true,
                        "discoverableInCommunities" to true,
                        "blockedUserIds" to emptyList<String>(),
                        "updatedAt" to serverTs()
                    )
                )
                batch.set(settingsRef, settingsPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        avatarKey: String,
        bio: String,
        bioVisible: Boolean,
        interests: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            require(displayName.trim().length in 2..60) { "Display name must be 2-60 chars" }
            require(cleanHandle.length in 3..32) { "Handle must be 3-32 chars" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "handle" to cleanHandle,
                    "avatarKey" to avatarKey.ifBlank { "photo_community_culture" },
                    "bio" to bio.trim().take(240),
                    "bioVisible" to bioVisible,
                    "interests" to interests.take(8),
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

    suspend fun updateLanguage(languageCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val doc = db.collection("users").document(uid)
            if (doc.get().await().exists()) {
                doc.update(
                    mapOf(
                        "language" to if (languageCode == "en") "en" else "hi",
                        "updatedAt" to serverTs()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivateSettings(
        notifyCommunities: Boolean,
        notifyMessages: Boolean,
        notifyModeration: Boolean,
        allowVoiceInvites: Boolean,
        discoverableInCommunities: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid/private/settings"
        return try {
            db.collection("users").document(uid)
                .collection("private").document("settings")
                .update(
                    mapOf(
                        "notifyCommunities" to notifyCommunities,
                        "notifyMessages" to notifyMessages,
                        "notifyModeration" to notifyModeration,
                        "allowVoiceInvites" to allowVoiceInvites,
                        "discoverableInCommunities" to discoverableInCommunities,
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

    suspend fun blockUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid/private/settings"
        return try {
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid target user" }
            db.collection("users").document(uid)
                .collection("private").document("settings")
                .update(
                    mapOf(
                        "blockedUserIds" to FieldValue.arrayUnion(targetUserId),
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

    suspend fun unblockUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid/private/settings"
        return try {
            db.collection("users").document(uid)
                .collection("private").document("settings")
                .update(
                    mapOf(
                        "blockedUserIds" to FieldValue.arrayRemove(targetUserId),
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

    suspend fun deleteCurrentUserAccount(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        return try {
            val profileRef = db.collection("users").document(uid)
            val settingsRef = profileRef.collection("private").document("settings")
            val batch = db.batch()
            batch.delete(settingsRef)
            batch.delete(profileRef)
            batch.commit().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "purtipurti150@gmail.com"
    }
}
