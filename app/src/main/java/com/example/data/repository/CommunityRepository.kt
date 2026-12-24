package com.example.data.repository

import com.example.core.firestore.OperationType
import com.example.core.firestore.handleFirestoreError
import com.example.domain.model.Community
import com.example.domain.model.CommunityMember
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
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: error("User must be signed in with Google before accessing Firestore.")

    fun observePublicCommunities(limit: Long = DEFAULT_PAGE_SIZE): Flow<List<Community>> = flow {
        val uid = requireUserId()
        val path = "communities"
        db.collection(path)
            .whereEqualTo("visibility", "public")
            .whereEqualTo("status", "active")
            .orderBy("memberCount", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeCommunity(communityId: String): Flow<Community?> = flow {
        val uid = requireUserId()
        val path = "communities/$communityId"
        db.collection("communities").document(communityId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeMyMemberships(userId: String, limit: Long = DEFAULT_MY_MEMBERSHIPS_LIMIT): Flow<List<CommunityMember>> = flow {
        val path = "community_members"
        db.collection(path)
            .whereEqualTo("userId", userId)
            .orderBy("joinedAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CommunityMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeCommunityMembers(communityId: String, limit: Long = DEFAULT_MEMBER_PAGE_SIZE): Flow<List<CommunityMember>> = flow {
        val uid = requireUserId()
        val path = "community_members"
        db.collection(path)
            .whereEqualTo("communityId", communityId)
            .whereEqualTo("status", "active")
            .orderBy("joinedAt", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CommunityMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createCommunity(
        nameHi: String,
        nameEn: String,
        descriptionHi: String,
        descriptionEn: String,
        category: String,
        bannerKey: String,
        creatorProfile: UserProfile
    ): Result<String> {
        var docPath = "communities"
        return try {
            val uid = requireUserId()
            require(nameHi.trim().length in 2..80) { "Name must be 2-80 chars" }
            require(descriptionHi.trim().length in 4..500) { "Description must be 4-500 chars" }

            val commRef = db.collection("communities").document()
            val communityId = commRef.id
            docPath = commRef.path
            val memberId = "${communityId}_$uid"
            val memberRef = db.collection("community_members").document(memberId)

            val commPayload = mapWithoutNulls(
                mapOf(
                    "ownerId" to uid,
                    "nameHi" to nameHi.trim(),
                    "nameEn" to nameEn.trim().ifBlank { nameHi.trim() },
                    "descriptionHi" to descriptionHi.trim(),
                    "descriptionEn" to descriptionEn.trim().ifBlank { descriptionHi.trim() },
                    "category" to category.trim().ifBlank { "general" },
                    "visibility" to "public",
                    "status" to "active",
                    "bannerKey" to bannerKey.ifBlank { "photo_creator_spotlight" },
                    "memberCount" to 1L,
                    "moderatorUids" to listOf(uid),
                    "guidelinesHi" to "सभ्य भाषा का प्रयोग करें। स्पैम, व्यक्तिगत जानकारी या दुर्व्यवहार सख्त वर्जित है।",
                    "guidelinesEn" to "Be respectful. Spam, sharing personal phone/location, or harassment is strictly prohibited.",
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
            )
            val memberPayload = mapOf(
                "communityId" to communityId,
                "userId" to uid,
                "displayName" to creatorProfile.displayName.ifBlank { "Member" },
                "handle" to creatorProfile.handle.ifBlank { "user_${uid.take(6)}" },
                "avatarKey" to creatorProfile.avatarKey.ifBlank { "photo_community_culture" },
                "role" to "owner",
                "status" to "active",
                "joinedAt" to serverTs(),
                "updatedAt" to serverTs()
            )

            db.batch().apply {
                set(commRef, commPayload)
                set(memberRef, memberPayload)
            }.commit().await()

            Result.success(communityId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinCommunity(communityId: String, profile: UserProfile): Result<Unit> {
        val memberPath = "community_members/${communityId}_${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val memberId = "${communityId}_$uid"
            val memberRef = db.collection("community_members").document(memberId)
            if (memberRef.get().await().exists()) return Result.success(Unit)

            val memberPayload = mapOf(
                "communityId" to communityId,
                "userId" to uid,
                "displayName" to profile.displayName.ifBlank { "Member" },
                "handle" to profile.handle.ifBlank { "user_${uid.take(6)}" },
                "avatarKey" to profile.avatarKey.ifBlank { "photo_community_culture" },
                "role" to "member",
                "status" to "active",
                "joinedAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            val commRef = db.collection("communities").document(communityId)
            db.batch().apply {
                set(memberRef, memberPayload)
                update(
                    commRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(1L),
                        "updatedAt" to serverTs()
                    )
                )
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, memberPath)
            Result.failure(e)
        }
    }

    suspend fun leaveCommunity(communityId: String): Result<Unit> {
        val memberPath = "community_members/${communityId}_${auth.currentUser?.uid ?: "anon"}"
        return try {
            val uid = requireUserId()
            val memberId = "${communityId}_$uid"
            val memberRef = db.collection("community_members").document(memberId)
            if (!memberRef.get().await().exists()) return Result.success(Unit)

            val commRef = db.collection("communities").document(communityId)
            db.batch().apply {
                delete(memberRef)
                update(
                    commRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(-1L),
                        "updatedAt" to serverTs()
                    )
                )
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, memberPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemberStatus(communityId: String, targetUserId: String, newStatus: String): Result<Unit> {
        val memberId = "${communityId}_$targetUserId"
        return try {
            requireUserId()
            db.collection("community_members").document(memberId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "community_members/$memberId")
            Result.failure(e)
        }
    }

    suspend fun initializeStarterSpaces(profile: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val starters = listOf(
                StarterSeed(
                    nameHi = "भारतीय संस्कृति एवं उत्सव",
                    nameEn = "Indian Culture & Festivals",
                    descHi = "त्योहार, लोक संगीत, कला और सकारात्मक कहानियों का सुरक्षित मंच।",
                    descEn = "A safe circle for festivals, folk music, art, and cultural stories.",
                    category = "culture",
                    bannerKey = "photo_community_culture",
                    roomTitleHi = "सांस्कृतिक संध्या संवाद",
                    roomTitleEn = "Evening Culture Lounge"
                ),
                StarterSeed(
                    nameHi = "क्रिएटर्स एवं टेक हब",
                    nameEn = "Creators & Tech Hub",
                    descHi = "Android, डिज़ाइन, वीडियो क्रिएशन और नए आइडियाज़ साझा करें।",
                    descEn = "Collaborate on Android, design, storytelling, and creative projects.",
                    category = "tech",
                    bannerKey = "photo_creator_spotlight",
                    roomTitleHi = "क्रिएटर स्पॉटलाइट मंच",
                    roomTitleEn = "Creator Spotlight Stage"
                ),
                StarterSeed(
                    nameHi = "सिटी स्टोरीज़ एवं लाइफस्टाइल",
                    nameEn = "City Stories & Lifestyle",
                    descHi = "किताबें, यात्रा, फ़ोटोग्राफ़ी और दैनिक प्रेरणा पर सार्थक चर्चा।",
                    descEn = "Meaningful talks on books, travel, photography, and everyday inspiration.",
                    category = "lifestyle",
                    bannerKey = "photo_city_stories",
                    roomTitleHi = "शाम की किताबें और चर्चा",
                    roomTitleEn = "Books & City Stories"
                )
            )
            val batch = db.batch()
            starters.forEachIndexed { idx, seed ->
                val commRef = db.collection("communities").document()
                val commId = commRef.id
                batch.set(
                    commRef,
                    mapWithoutNulls(
                        mapOf(
                            "ownerId" to uid,
                            "nameHi" to seed.nameHi,
                            "nameEn" to seed.nameEn,
                            "descriptionHi" to seed.descHi,
                            "descriptionEn" to seed.descEn,
                            "category" to seed.category,
                            "visibility" to "public",
                            "status" to "active",
                            "bannerKey" to seed.bannerKey,
                            "memberCount" to 1L,
                            "moderatorUids" to listOf(uid),
                            "guidelinesHi" to "सभ्य भाषा का प्रयोग करें। स्पैम, व्यक्तिगत जानकारी या दुर्व्यवहार सख्त वर्जित है।",
                            "guidelinesEn" to "Be respectful. Spam, sharing personal phone/location, or harassment is strictly prohibited.",
                            "createdAt" to serverTs(),
                            "updatedAt" to serverTs()
                        )
                    )
                )

                val memberRef = db.collection("community_members").document("${commId}_$uid")
                batch.set(
                    memberRef,
                    mapOf(
                        "communityId" to commId,
                        "userId" to uid,
                        "displayName" to profile.displayName.ifBlank { "Member" },
                        "handle" to profile.handle.ifBlank { "user_${uid.take(6)}" },
                        "avatarKey" to profile.avatarKey.ifBlank { "photo_community_culture" },
                        "role" to "owner",
                        "status" to "active",
                        "joinedAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                )

                val msgRef = db.collection("messages").document()
                batch.set(
                    msgRef,
                    mapOf(
                        "communityId" to commId,
                        "senderId" to uid,
                        "senderName" to profile.displayName.ifBlank { "Host" },
                        "senderAvatarKey" to profile.avatarKey.ifBlank { "photo_community_culture" },
                        "text" to "कनेक्टो प्लस में स्वागत है! सभ्य और सकारात्मक संवाद शुरू करें।",
                        "messageType" to "system",
                        "status" to "active",
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                )

                if (idx < 2) {
                    val roomRef = db.collection("voice_rooms").document()
                    batch.set(
                        roomRef,
                        mapOf(
                            "communityId" to commId,
                            "hostId" to uid,
                            "hostName" to profile.displayName.ifBlank { "Host" },
                            "titleHi" to seed.roomTitleHi,
                            "titleEn" to seed.roomTitleEn,
                            "topicHi" to seed.descHi,
                            "topicEn" to seed.descEn,
                            "status" to "live",
                            "locked" to false,
                            "speakerLimit" to 6L,
                            "participantCount" to 1L,
                            "moderatorUids" to listOf(uid),
                            "createdAt" to serverTs(),
                            "updatedAt" to serverTs()
                        )
                    )
                    batch.set(
                        roomRef.collection("participants").document(uid),
                        mapOf(
                            "roomId" to roomRef.id,
                            "userId" to uid,
                            "displayName" to profile.displayName.ifBlank { "Host" },
                            "avatarKey" to profile.avatarKey.ifBlank { "photo_community_culture" },
                            "role" to "host",
                            "muted" to true,
                            "handRaised" to false,
                            "speaking" to false,
                            "joinedAt" to serverTs(),
                            "updatedAt" to serverTs()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "communities")
            Result.failure(e)
        }
    }

    private data class StarterSeed(
        val nameHi: String,
        val nameEn: String,
        val descHi: String,
        val descEn: String,
        val category: String,
        val bannerKey: String,
        val roomTitleHi: String,
        val roomTitleEn: String
    )

    companion object {
        const val DEFAULT_PAGE_SIZE = 20L
        const val DEFAULT_MEMBER_PAGE_SIZE = 30L
        const val DEFAULT_MY_MEMBERSHIPS_LIMIT = 50L
    }
}
