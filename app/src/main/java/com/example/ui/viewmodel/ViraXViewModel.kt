package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.ViraXCommerceRepository
import com.example.data.firestore.ViraXVideoRepository
import com.example.data.model.AdCampaign
import com.example.data.model.AdvertiserProfile
import com.example.data.model.AuditLogItem
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.CommunityPost
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveStream
import com.example.data.model.MonetizationApplication
import com.example.data.model.NotificationItem
import com.example.data.model.PayoutRequest
import com.example.data.model.Playlist
import com.example.data.model.ReportItem
import com.example.data.model.RevenueLedgerEntry
import com.example.data.model.SearchHistoryItem
import com.example.data.model.ShoppingEvent
import com.example.data.model.SubscriptionItem
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchLaterItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MonetizationEligibility(
    val subscribers: Long,
    val watchHours: Double,
    val shortsViews: Long,
    val optionAMet: Boolean,
    val optionBMet: Boolean,
    val eligible: Boolean
)

class ViraXViewModel(
    private val videoRepo: ViraXVideoRepository,
    private val commerceRepo: ViraXCommerceRepository,
    val currentUserId: String,
    private val currentUserName: String,
    private val currentUserEmail: String,
    private val currentUserPhoto: String?
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _selectedVideoId = MutableStateFlow<String?>(null)
    private val _selectedStreamId = MutableStateFlow<String?>(null)

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    init {
        viewModelScope.launch {
            videoRepo.ensureUserProfile(currentUserName, currentUserEmail, currentUserPhoto)
            _isAdmin.value = commerceRepo.checkIsAdmin()
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("ViraXVM", "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        videoRepo.observeUserProfile(currentUserId).toUiStateFlow("user profile")

    val userPrivate: StateFlow<UserPrivateInfo?> =
        videoRepo.observeUserPrivate(currentUserId)
            .catch { err ->
                if (err is CancellationException) throw err
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myChannel: StateFlow<UiState<Channel?>> =
        videoRepo.observeMyChannel(currentUserId).toUiStateFlow("channel")

    val publicChannels: StateFlow<UiState<List<Channel>>> =
        videoRepo.observePublicChannels().toUiStateFlow("channels")

    val publicVideos: StateFlow<UiState<List<Video>>> =
        videoRepo.observePublicVideos().toUiStateFlow("videos")

    val myVideos: StateFlow<UiState<List<Video>>> =
        videoRepo.observeMyVideos(currentUserId).toUiStateFlow("my videos")

    val subscriptions: StateFlow<UiState<List<SubscriptionItem>>> =
        videoRepo.observeSubscriptions(currentUserId).toUiStateFlow("subscriptions")

    val watchHistory: StateFlow<UiState<List<WatchHistoryItem>>> =
        videoRepo.observeWatchHistory(currentUserId).toUiStateFlow("watch history")

    val watchLater: StateFlow<UiState<List<WatchLaterItem>>> =
        videoRepo.observeWatchLater(currentUserId).toUiStateFlow("watch later")

    val searchHistory: StateFlow<UiState<List<SearchHistoryItem>>> =
        videoRepo.observeSearchHistory(currentUserId).toUiStateFlow("search history")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        videoRepo.observeNotifications(currentUserId).toUiStateFlow("notifications")

    val myPlaylists: StateFlow<UiState<List<Playlist>>> =
        videoRepo.observeMyPlaylists(currentUserId).toUiStateFlow("playlists")

    val communityPosts: StateFlow<UiState<List<CommunityPost>>> =
        videoRepo.observeCommunityPosts().toUiStateFlow("community")

    val activeLiveStreams: StateFlow<UiState<List<LiveStream>>> =
        commerceRepo.observeActiveLiveStreams().toUiStateFlow("live streams")

    val monetizationApp: StateFlow<UiState<MonetizationApplication?>> =
        commerceRepo.observeMonetizationApplication(currentUserId).toUiStateFlow("monetization")

    val revenueLedger: StateFlow<UiState<List<RevenueLedgerEntry>>> =
        commerceRepo.observeMyRevenueLedger(currentUserId).toUiStateFlow("revenue ledger")

    val shoppingEvents: StateFlow<UiState<List<ShoppingEvent>>> =
        commerceRepo.observeMyShoppingEvents(currentUserId).toUiStateFlow("shopping events")

    val myPayouts: StateFlow<UiState<List<PayoutRequest>>> =
        commerceRepo.observeMyPayouts(currentUserId).toUiStateFlow("payouts")

    val advertiserProfile: StateFlow<UiState<AdvertiserProfile?>> =
        commerceRepo.observeMyAdvertiserProfile(currentUserId).toUiStateFlow("advertiser profile")

    val myCampaigns: StateFlow<UiState<List<AdCampaign>>> =
        commerceRepo.observeMyCampaigns(currentUserId).toUiStateFlow("my campaigns")

    val approvedCampaigns: StateFlow<List<AdCampaign>> =
        commerceRepo.observeApprovedCampaigns()
            .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedVideoComments: StateFlow<List<Comment>> = _selectedVideoId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else videoRepo.observeComments(id) }
        .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedVideoLiked: StateFlow<Boolean> = _selectedVideoId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(false) else videoRepo.observeLikeStatus(id) }
        .catch { err -> if (err is CancellationException) throw err; emit(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeLiveChat: StateFlow<List<LiveChatMessage>> = _selectedStreamId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else commerceRepo.observeLiveChat(id) }
        .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin streams (active only when isAdmin is true)
    @OptIn(ExperimentalCoroutinesApi::class)
    val adminApplications: StateFlow<List<MonetizationApplication>> = isAdmin
        .flatMapLatest { admin -> if (admin) commerceRepo.observeAdminApplications() else flowOf(emptyList()) }
        .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminCampaigns: StateFlow<List<AdCampaign>> = isAdmin
        .flatMapLatest { admin -> if (admin) commerceRepo.observeAdminCampaigns() else flowOf(emptyList()) }
        .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminReports: StateFlow<List<ReportItem>> = isAdmin
        .flatMapLatest { admin -> if (admin) commerceRepo.observeAdminReports() else flowOf(emptyList()) }
        .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminAuditLogs: StateFlow<List<AuditLogItem>> = isAdmin
        .flatMapLatest { admin -> if (admin) commerceRepo.observeAdminAuditLogs() else flowOf(emptyList()) }
        .catch { err -> if (err is CancellationException) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectVideoForWatch(videoId: String?) {
        _selectedVideoId.value = videoId
    }

    fun selectLiveStream(streamId: String?) {
        _selectedStreamId.value = streamId
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun calculateEligibility(channel: Channel?): MonetizationEligibility {
        val subs = channel?.subscriberCount ?: 0L
        val hours = channel?.qualifiedWatchHours ?: 0.0
        val shorts = channel?.qualifiedShortsViews ?: 0L
        val optA = subs >= 500L && hours >= 1000.0
        val optB = shorts >= 50_000L
        return MonetizationEligibility(subs, hours, shorts, optA, optB, optA || optB)
    }

    private fun handleResult(res: Result<*>, successMsg: String) {
        res.fold(
            onSuccess = { _toastMessage.value = successMsg },
            onFailure = { err -> _toastMessage.value = err.localizedMessage ?: "Action failed" }
        )
    }

    fun setLanguage(code: String) = viewModelScope.launch {
        handleResult(videoRepo.updateUserSettings(preferredLanguage = code), "Language updated")
    }

    fun toggleHistoryPaused(paused: Boolean) = viewModelScope.launch {
        handleResult(videoRepo.updateUserSettings(historyPaused = paused), if (paused) "History paused" else "History resumed")
    }

    fun updateProfile(displayName: String, phone: String?) = viewModelScope.launch {
        handleResult(videoRepo.updateUserSettings(displayName = displayName, phone = phone), "Profile saved")
    }

    fun saveChannel(
        name: String,
        handle: String,
        description: String,
        avatarUrl: String?,
        bannerUrl: String?,
        notificationsEnabled: Boolean,
        publicFlag: Boolean
    ) = viewModelScope.launch {
        handleResult(
            videoRepo.createOrUpdateChannel(name, handle, description, avatarUrl, bannerUrl, notificationsEnabled, publicFlag),
            "Channel saved"
        )
    }

    fun publishVideo(
        channel: Channel,
        title: String,
        description: String,
        videoUrl: String,
        thumbnailUrl: String?,
        shortForm: Boolean,
        category: String,
        language: String,
        visibility: String,
        authorizedViewerIds: List<String>,
        tags: List<String>,
        hashtags: List<String>,
        captionsText: String,
        captionsEnabled: Boolean,
        commentsEnabled: Boolean,
        ageRestricted: Boolean,
        soundTitle: String?,
        durationMs: Long,
        processingStatus: String,
        scheduledPublishAt: String?,
        productUrl: String?,
        productName: String?,
        productPriceText: String?,
        productImageUrl: String?,
        productDescription: String?,
        onPublished: (String) -> Unit = {}
    ) = viewModelScope.launch {
        val res = videoRepo.publishVideo(
            channel, title, description, videoUrl, thumbnailUrl, shortForm,
            category, language, visibility, authorizedViewerIds, tags, hashtags,
            captionsText, captionsEnabled, commentsEnabled, ageRestricted, soundTitle,
            durationMs, processingStatus, scheduledPublishAt, productUrl, productName,
            productPriceText, productImageUrl, productDescription
        )
        res.fold(
            onSuccess = { id ->
                _toastMessage.value = "Published to ViraX"
                onPublished(id)
            },
            onFailure = { _toastMessage.value = it.localizedMessage ?: "Upload failed" }
        )
    }

    fun updateVideoMetadata(
        videoId: String,
        title: String,
        description: String,
        visibility: String,
        productUrl: String?,
        productName: String?,
        productPriceText: String?
    ) = viewModelScope.launch {
        handleResult(
            videoRepo.updateVideoMetadata(videoId, title, description, visibility, productUrl, productName, productPriceText),
            "Video updated"
        )
    }

    fun deleteVideo(videoId: String, channelId: String) = viewModelScope.launch {
        handleResult(videoRepo.deleteVideo(videoId, channelId), "Video deleted")
    }

    fun recordViewAndHistory(video: Video, watchedSeconds: Long) = viewModelScope.launch {
        videoRepo.recordGenuineView(video, watchedSeconds)
        videoRepo.upsertWatchHistory(video, watchedSeconds * 1000L)
    }

    fun toggleLike(videoId: String) = viewModelScope.launch {
        videoRepo.toggleVideoLike(videoId)
    }

    fun addComment(videoId: String, text: String, parentCommentId: String? = null) = viewModelScope.launch {
        val name = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserName
        handleResult(videoRepo.addComment(videoId, name, currentUserPhoto, text, parentCommentId), "Comment posted")
    }

    fun deleteComment(videoId: String, commentId: String) = viewModelScope.launch {
        handleResult(videoRepo.deleteComment(videoId, commentId), "Comment removed")
    }

    fun togglePinComment(videoId: String, commentId: String, pinned: Boolean) = viewModelScope.launch {
        handleResult(videoRepo.togglePinComment(videoId, commentId, pinned), if (pinned) "Comment pinned" else "Comment unpinned")
    }

    fun toggleSubscribe(channel: Channel) = viewModelScope.launch {
        val res = videoRepo.toggleSubscription(channel)
        res.fold(
            onSuccess = { subbed -> _toastMessage.value = if (subbed) "Subscribed to ${channel.name}" else "Unsubscribed" },
            onFailure = { _toastMessage.value = it.localizedMessage ?: "Subscription failed" }
        )
    }

    fun toggleWatchLater(videoId: String) = viewModelScope.launch {
        val res = videoRepo.toggleWatchLater(videoId)
        res.fold(
            onSuccess = { saved -> _toastMessage.value = if (saved) "Saved to Watch Later" else "Removed from Watch Later" },
            onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed" }
        )
    }

    fun clearWatchHistory() = viewModelScope.launch {
        handleResult(videoRepo.clearWatchHistory(), "Watch history cleared")
    }

    fun saveSearch(query: String) = viewModelScope.launch {
        videoRepo.saveSearchQuery(query)
    }

    fun markNotificationRead(notifId: String) = viewModelScope.launch {
        videoRepo.markNotificationRead(notifId)
    }

    fun createPlaylist(title: String, desc: String, publicFlag: Boolean) = viewModelScope.launch {
        handleResult(videoRepo.createPlaylist(title, desc, publicFlag), "Playlist created")
    }

    fun addVideoToPlaylist(playlist: Playlist, videoId: String) = viewModelScope.launch {
        if (videoId in playlist.videoIds) {
            _toastMessage.value = "Already in ${playlist.title}"
            return@launch
        }
        handleResult(videoRepo.updatePlaylistVideos(playlist.id, playlist.videoIds + videoId), "Added to ${playlist.title}")
    }

    fun reorderPlaylistVideo(playlist: Playlist, fromIndex: Int, toIndex: Int) = viewModelScope.launch {
        if (fromIndex !in playlist.videoIds.indices || toIndex !in playlist.videoIds.indices) return@launch
        val mutable = playlist.videoIds.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        videoRepo.updatePlaylistVideos(playlist.id, mutable)
    }

    fun deletePlaylist(playlistId: String) = viewModelScope.launch {
        handleResult(videoRepo.deletePlaylist(playlistId), "Playlist deleted")
    }

    fun createCommunityPost(channel: Channel, type: String, text: String, imageUrl: String?, pollOptions: List<String>) =
        viewModelScope.launch {
            handleResult(videoRepo.createCommunityPost(channel, type, text, imageUrl, pollOptions), "Community post published")
        }

    fun votePoll(post: CommunityPost, index: Int) = viewModelScope.launch {
        videoRepo.votePoll(post, index)
    }

    fun startLiveStream(channel: Channel, title: String, playbackUrl: String?, onStarted: (String) -> Unit) =
        viewModelScope.launch {
            val res = commerceRepo.startLiveStream(channel.id.ifEmpty { currentUserId }, channel.name, title, playbackUrl)
            res.fold(
                onSuccess = { id ->
                    _selectedStreamId.value = id
                    _toastMessage.value = "Live stream started"
                    onStarted(id)
                },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to start live" }
            )
        }

    fun endLiveStream(streamId: String) = viewModelScope.launch {
        handleResult(commerceRepo.endLiveStream(streamId), "Live stream ended")
        _selectedStreamId.value = null
    }

    fun sendLiveChat(streamId: String, message: String) = viewModelScope.launch {
        val name = (userProfile.value as? UiState.Success)?.data?.displayName ?: currentUserName
        commerceRepo.sendLiveChat(streamId, name, message)
    }

    fun acceptMonetizationTerms() = viewModelScope.launch {
        handleResult(commerceRepo.acceptMonetizationTerms(currentUserId), "Monetization terms accepted")
    }

    fun submitPaymentAndReview(
        payeeLegalName: String,
        country: String,
        address: String,
        birthDateIso: String,
        under18Flag: Boolean,
        guardianName: String?,
        guardianRelationship: String?,
        bankAccountLast4: String,
        ifscOrRouting: String,
        panOrTaxIdMasked: String
    ) = viewModelScope.launch {
        handleResult(
            commerceRepo.submitPaymentAndReview(
                currentUserId, payeeLegalName, country, address, birthDateIso,
                under18Flag, guardianName, guardianRelationship, bankAccountLast4, ifscOrRouting, panOrTaxIdMasked
            ),
            "Application submitted for review"
        )
    }

    fun submitAppeal(appealText: String) = viewModelScope.launch {
        handleResult(commerceRepo.submitMonetizationAppeal(currentUserId, appealText), "Appeal submitted")
    }

    fun recordMeeshoClick(video: Video) = viewModelScope.launch {
        val url = video.productUrl ?: return@launch
        val name = video.productName ?: "Meesho Product"
        commerceRepo.recordMeeshoClick(video.channelId, video.ownerId, video.id, name, url)
    }

    fun requestPayout(payeeName: String, amountUsd: Double) = viewModelScope.launch {
        handleResult(commerceRepo.requestPayout(currentUserId, payeeName, amountUsd, 84.5), "Payout request submitted")
    }

    fun registerAdvertiser(businessName: String, websiteUrl: String, contactEmail: String) = viewModelScope.launch {
        handleResult(commerceRepo.registerAdvertiser(businessName, websiteUrl, contactEmail), "Advertiser submitted for verification")
    }

    fun createAdCampaign(
        businessName: String,
        title: String,
        creativeVideoUrl: String,
        ctaText: String,
        targetUrl: String,
        placement: String,
        targetLanguage: String,
        targetCategory: String,
        budgetUsd: Double
    ) = viewModelScope.launch {
        handleResult(
            commerceRepo.createAdCampaign(
                businessName, title, creativeVideoUrl, ctaText, targetUrl,
                placement, targetLanguage, targetCategory, budgetUsd
            ),
            "Campaign submitted for admin approval"
        )
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) = viewModelScope.launch {
        handleResult(commerceRepo.submitReport(targetType, targetId, reason, details), "Report submitted")
    }

    fun adminReviewMonetization(channelId: String, status: String, reason: String?) = viewModelScope.launch {
        handleResult(commerceRepo.adminReviewMonetization(channelId, status, reason), "Application $status")
    }

    fun adminReviewCampaign(campaignId: String, status: String) = viewModelScope.launch {
        handleResult(commerceRepo.adminReviewCampaign(campaignId, status), "Campaign $status")
    }

    fun adminResolveReport(reportId: String, status: String, note: String) = viewModelScope.launch {
        handleResult(commerceRepo.adminResolveReport(reportId, status, note), "Report updated")
    }

    fun exportUserData() = viewModelScope.launch {
        commerceRepo.exportUserDataJson().fold(
            onSuccess = { _exportedJson.value = it },
            onFailure = { _toastMessage.value = it.localizedMessage ?: "Export failed" }
        )
    }

    fun deleteAccount(onDeleted: () -> Unit) = viewModelScope.launch {
        commerceRepo.deleteAccountAndData().fold(
            onSuccess = {
                _toastMessage.value = "Account deleted"
                onDeleted()
            },
            onFailure = { _toastMessage.value = it.localizedMessage ?: "Re-authenticate before deleting account" }
        )
    }
}
