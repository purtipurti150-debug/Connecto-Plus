package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val avatarKey: String = "photo_community_culture",
    val bio: String = "",
    val bioVisible: Boolean = true,
    val ageConfirmed: Boolean = false,
    val language: String = "hi",
    val interests: List<String> = emptyList(),
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val notifyCommunities: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyModeration: Boolean = true,
    val allowVoiceInvites: Boolean = true,
    val discoverableInCommunities: Boolean = true,
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameHi: String = "",
    val nameEn: String = "",
    val descriptionHi: String = "",
    val descriptionEn: String = "",
    val category: String = "general",
    val visibility: String = "public",
    val status: String = "active",
    val bannerKey: String = "photo_creator_spotlight",
    val memberCount: Long = 1L,
    val moderatorUids: List<String> = emptyList(),
    val guidelinesHi: String = "",
    val guidelinesEn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMember(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val avatarKey: String = "photo_community_culture",
    val role: String = "member",
    val status: String = "active",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarKey: String = "photo_community_culture",
    val text: String = "",
    val messageType: String = "text",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val topicHi: String = "",
    val topicEn: String = "",
    val status: String = "live",
    val locked: Boolean = false,
    val speakerLimit: Long = 6L,
    val participantCount: Long = 1L,
    val moderatorUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceParticipant(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarKey: String = "photo_community_culture",
    val role: String = "listener",
    val muted: Boolean = true,
    val handRaised: Boolean = false,
    val speaking: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "community",
    val titleHi: String = "",
    val titleEn: String = "",
    val bodyHi: String = "",
    val bodyEn: String = "",
    val read: Boolean = false,
    val targetType: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "user",
    val targetId: String = "",
    val communityId: String = "",
    val reason: String = "spam",
    val details: String = "",
    val status: String = "pending",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationAction(
    @DocumentId val id: String = "",
    val moderatorId: String = "",
    val moderatorName: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val communityId: String = "",
    val actionType: String = "warn",
    val reason: String = "",
    val reportId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun mapWithoutNulls(pairs: Map<String, Any?>): Map<String, Any> {
    @Suppress("UNCHECKED_CAST")
    return pairs.filterValues { it != null } as Map<String, Any>
}

fun serverTs(): FieldValue = FieldValue.serverTimestamp()
