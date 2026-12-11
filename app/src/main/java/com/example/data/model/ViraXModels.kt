package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val accountStatus: String = "active",
    val historyPaused: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String? = null,
    val birthYear: Long? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val handle: String = "",
    val description: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val subscriberCount: Long = 0L,
    val totalViews: Long = 0L,
    val videoCount: Long = 0L,
    val qualifiedWatchHours: Double = 0.0,
    val qualifiedShortsViews: Long = 0L,
    val monetizationStatus: String = "not_submitted",
    val notificationsEnabled: Boolean = true,
    val publicFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Video(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String? = null,
    val shortForm: Boolean = false,
    val category: String = "Entertainment",
    val language: String = "en",
    val visibility: String = "public",
    val authorizedViewerIds: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val hashtags: List<String> = emptyList(),
    val captionsText: String = "",
    val captionsEnabled: Boolean = false,
    val commentsEnabled: Boolean = true,
    val ageRestricted: Boolean = false,
    val soundTitle: String? = null,
    val durationMs: Long = 0L,
    val processingStatus: String = "ready",
    val scheduledPublishAt: String? = null,
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val productSource: String? = null,
    val productUrl: String? = null,
    val productName: String? = null,
    val productPriceText: String? = null,
    val productPriceVerified: Boolean = false,
    val productImageUrl: String? = null,
    val productDescription: String? = null,
    val moderationStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String? = null,
    val text: String = "",
    val parentCommentId: String? = null,
    val likeCount: Long = 0L,
    val pinned: Boolean = false,
    val moderationStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val videoTitle: String = "",
    val channelName: String = "",
    val thumbnailUrl: String? = null,
    val shortForm: Boolean = false,
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val watchedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchLaterItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    @ServerTimestamp val searchedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "system",
    val title: String = "",
    val body: String = "",
    val targetVideoId: String? = null,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val notifyAll: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val publicFlag: Boolean = true,
    val videoIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val postType: String = "text",
    val text: String = "",
    val imageUrl: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollCounts: List<Long> = emptyList(),
    val likeCount: Long = 0L,
    val moderationStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStream(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val channelName: String = "",
    val title: String = "",
    val thumbnailUrl: String? = null,
    val streamStatus: String = "live",
    val viewerCount: Long = 0L,
    val playbackUrl: String? = null,
    val moderatorIds: List<String> = emptyList(),
    val blockedUserIds: List<String> = emptyList(),
    val recordingAvailable: Boolean = false,
    @ServerTimestamp val startedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonetizationApplication(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val termsAccepted: Boolean = false,
    val termsVersion: String = "v1.0-2026",
    val termsAcceptedAt: Timestamp? = null,
    val payeeLegalName: String = "",
    val country: String = "IN",
    val address: String = "",
    val birthDateIso: String = "",
    val under18Flag: Boolean = false,
    val guardianName: String? = null,
    val guardianRelationship: String? = null,
    val guardianVerifiedStatus: String? = null,
    val bankAccountLast4: String = "",
    val ifscOrRouting: String = "",
    val panOrTaxIdMasked: String = "",
    val kycProviderStatus: String = "not_started",
    val reviewStatus: String = "not_submitted",
    val rejectionReason: String? = null,
    val appealText: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RevenueLedgerEntry(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val category: String = "video_ads",
    val videoId: String? = null,
    val estimatedUsd: Double = 0.0,
    val finalizedUsd: Double = 0.0,
    val platformShareUsd: Double = 0.0,
    val creatorShareUsd: Double = 0.0,
    val invalidatedUsd: Double = 0.0,
    val impressions: Long = 0L,
    val monetizedPlaybacks: Long = 0L,
    val status: String = "estimated",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShoppingEvent(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val videoId: String = "",
    val productName: String = "",
    val productUrl: String = "",
    val source: String = "meesho",
    val orderState: String = "clicked",
    val orderRef: String? = null,
    val commissionUsd: Double = 0.0,
    val attributionVerified: Boolean = false,
    val viewerUserId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutRequest(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val amountUsd: Double = 0.0,
    val inrEquivalent: Double = 0.0,
    val exchangeRate: Double = 84.5,
    val feeUsd: Double = 0.0,
    val taxWithheldUsd: Double = 0.0,
    val netPayoutInr: Double = 0.0,
    val payeeName: String = "",
    val status: String = "pending",
    val transactionRef: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdvertiserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val businessName: String = "",
    val websiteUrl: String = "",
    val contactEmail: String = "",
    val verificationStatus: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdCampaign(
    @DocumentId val id: String = "",
    val advertiserId: String = "",
    val businessName: String = "",
    val title: String = "",
    val creativeVideoUrl: String = "",
    val ctaText: String = "",
    val targetUrl: String = "",
    val placement: String = "long_preroll",
    val targetLanguage: String = "all",
    val targetCategory: String = "all",
    val budgetUsd: Double = 10.0,
    val spendUsd: Double = 0.0,
    val impressions: Long = 0L,
    val clicks: Long = 0L,
    val approvalStatus: String = "pending_review",
    val startDateIso: String = "",
    val endDateIso: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "video",
    val targetId: String = "",
    val reason: String = "",
    val details: String? = null,
    val status: String = "open",
    val resolutionNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogItem(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
