package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.components.MeeshoProductCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.ViraXVideoPlayer
import com.example.ui.components.formatCount
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@Composable
fun VideoWatchScreen(
    video: Video,
    viewModel: ViraXViewModel,
    onBack: () -> Unit,
    onSelectVideo: (Video) -> Unit,
    onChannelClick: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val comments by viewModel.selectedVideoComments.collectAsStateWithLifecycle()
    val isLiked by viewModel.selectedVideoLiked.collectAsStateWithLifecycle()
    val channelsState by viewModel.publicChannels.collectAsStateWithLifecycle()
    val subsState by viewModel.subscriptions.collectAsStateWithLifecycle()
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val playlistsState by viewModel.myPlaylists.collectAsStateWithLifecycle()
    val historyState by viewModel.watchHistory.collectAsStateWithLifecycle()
    val approvedAds by viewModel.approvedCampaigns.collectAsStateWithLifecycle()

    LaunchedEffect(video.id) {
        viewModel.selectVideoForWatch(video.id)
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var replyToId by remember { mutableStateOf<String?>(null) }
    var sortTopFirst by remember { mutableStateOf(true) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val channel = (channelsState as? UiState.Success)?.data.orEmpty().find { it.id == video.channelId }
    val isSubscribed = (subsState as? UiState.Success)?.data.orEmpty().any { it.channelId == video.channelId }
    val resumePosMs = (historyState as? UiState.Success)?.data.orEmpty().find { it.videoId == video.id }?.progressMs ?: 0L
    val relatedVideos = (videosState as? UiState.Success)?.data.orEmpty().filter { it.id != video.id && !it.shortForm }

    // Ad policy: only approved channel + approved real campaign; default ViraX rule: pre-roll + end only, NO mid-roll
    val channelMonetized = channel?.monetizationStatus == "approved"
    val preRollAd = if (channelMonetized) approvedAds.firstOrNull { it.placement == "long_preroll" } else null
    val endAd = if (channelMonetized) approvedAds.firstOrNull { it.placement == "long_end" } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViraXBlack)
    ) {
        if (!isFullscreen) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
                }
                Text(video.channelName, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary, modifier = Modifier.weight(1f))
                if (relatedVideos.isNotEmpty()) {
                    IconButton(onClick = { onSelectVideo(relatedVideos.first()) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next Video", tint = ViraXElectricBlue)
                    }
                }
            }
        }

        ViraXVideoPlayer(
            videoUrl = video.videoUrl,
            captionsText = video.captionsText,
            captionsEnabledDefault = video.captionsEnabled,
            initialPositionMs = resumePosMs,
            preRollAd = preRollAd,
            endAd = endAd,
            isFullscreen = isFullscreen,
            onToggleFullscreen = { isFullscreen = !isFullscreen },
            onGenuineViewRecorded = { watchedSec -> viewModel.recordViewAndHistory(video, watchedSec) }
        )

        if (!isFullscreen) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(video.title, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
                        Text(
                            text = "${formatCount(video.viewCount)} views • ${video.category} • ${video.visibility.uppercase()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXTextSecondary
                        )
                        if (channelMonetized) {
                            Text(
                                text = if (preRollAd != null || endAd != null) "Ads: Pre-roll / End placement active (No mid-roll)"
                                else "Monetized channel • No eligible ad inventory delivered",
                                style = MaterialTheme.typography.labelSmall,
                                color = ViraXElectricBlue
                            )
                        }
                    }
                }

                // Action Pills
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Surface(
                                color = if (isLiked) ViraXPurple.copy(alpha = 0.25f) else ViraXSurfaceElevated,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.clickable { viewModel.toggleLike(video.id) }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt, contentDescription = "Like", tint = ViraXTextPrimary, modifier = Modifier.size(18.dp))
                                    Text("${video.likeCount}", color = ViraXTextPrimary)
                                }
                            }
                        }
                        item {
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.clickable {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Watch ${video.title} on ViraX: https://virax.app/watch/${video.id}")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Video"))
                                }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = ViraXTextPrimary, modifier = Modifier.size(18.dp))
                                    Text("Share", color = ViraXTextPrimary)
                                }
                            }
                        }
                        item {
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.clickable { viewModel.toggleWatchLater(video.id) }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.BookmarkBorder, contentDescription = "Watch Later", tint = ViraXTextPrimary, modifier = Modifier.size(18.dp))
                                    Text(strings.watchLater, color = ViraXTextPrimary)
                                }
                            }
                        }
                        item {
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.clickable { showPlaylistDialog = true }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Save to Playlist", tint = ViraXTextPrimary, modifier = Modifier.size(18.dp))
                                    Text("Playlist", color = ViraXTextPrimary)
                                }
                            }
                        }
                        item {
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.clickable { showReportDialog = true }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Flag, contentDescription = strings.reportContent, tint = ViraXTextSecondary, modifier = Modifier.size(18.dp))
                                    Text(strings.reportContent, color = ViraXTextSecondary)
                                }
                            }
                        }
                    }
                }

                // Channel Card
                item {
                    Surface(
                        color = ViraXSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ViraXOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onChannelClick(video.channelId) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.channelName, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                Text(
                                    "${video.channelHandle} • ${channel?.subscriberCount ?: 0} subscribers",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ViraXTextSecondary
                                )
                            }
                            Button(
                                onClick = { channel?.let { viewModel.toggleSubscribe(it) } },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSubscribed) ViraXSurfaceElevated else ViraXPurple
                                )
                            ) {
                                Text(if (isSubscribed) strings.subscribed else strings.subscribe)
                            }
                        }
                    }
                }

                // Description
                if (video.description.isNotBlank()) {
                    item {
                        Surface(color = ViraXSurface, shape = RoundedCornerShape(14.dp)) {
                            Text(
                                text = video.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ViraXTextSecondary,
                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                            )
                        }
                    }
                }

                // Meesho Product Card
                if (!video.productUrl.isNullOrBlank()) {
                    item {
                        MeeshoProductCard(video = video, onShopClick = { viewModel.recordMeeshoClick(video) })
                    }
                }

                // Comments Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${strings.commentsTitle} (${comments.size})", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        TextButton(onClick = { sortTopFirst = !sortTopFirst }) {
                            Text(if (sortTopFirst) "Pinned/Top" else "Newest")
                        }
                    }

                    if (video.commentsEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { commentText = it },
                                placeholder = {
                                    Text(if (replyToId != null) "Write a reply..." else strings.addCommentHint)
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(onClick = {
                                if (commentText.isNotBlank()) {
                                    viewModel.addComment(video.id, commentText, replyToId)
                                    commentText = ""
                                    replyToId = null
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Post comment", tint = ViraXElectricBlue)
                            }
                        }
                    } else {
                        Text("Comments are disabled by creator.", color = ViraXTextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                val sortedComments = if (sortTopFirst) {
                    comments.sortedWith(compareByDescending<com.example.data.model.Comment> { it.pinned }.thenByDescending { it.likeCount })
                } else comments

                items(sortedComments, key = { it.id }) { comment ->
                    Surface(
                        color = ViraXSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (comment.pinned) "${comment.authorName} • Pinned" else comment.authorName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (comment.pinned) ViraXElectricBlue else ViraXPurple
                                )
                                Row {
                                    if (video.ownerId == viewModel.currentUserId) {
                                        IconButton(onClick = { viewModel.togglePinComment(video.id, comment.id, !comment.pinned) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.PushPin, contentDescription = "Pin", tint = ViraXTextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (comment.userId == viewModel.currentUserId || video.ownerId == viewModel.currentUserId) {
                                        IconButton(onClick = { viewModel.deleteComment(video.id, comment.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ViraXTextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Text(comment.text, style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary)
                            TextButton(onClick = { replyToId = comment.id }, contentPadding = PaddingValues(0.dp)) {
                                Text("Reply", style = MaterialTheme.typography.labelSmall, color = ViraXTextSecondary)
                            }
                        }
                    }
                }

                if (relatedVideos.isNotEmpty()) {
                    item {
                        Text("Related on ViraX", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                    }
                    items(relatedVideos.take(10), key = { it.id }) { rel ->
                        VideoFeedCard(
                            video = rel,
                            onClick = { onSelectVideo(rel) },
                            onChannelClick = { onChannelClick(rel.channelId) },
                            onWatchLaterClick = { viewModel.toggleWatchLater(rel.id) }
                        )
                    }
                }
            }
        }
    }

    if (showPlaylistDialog) {
        val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            containerColor = ViraXSurface,
            title = { Text("Save to Playlist", color = ViraXTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playlists.isEmpty()) {
                        Text("Create a playlist first in the You tab.", color = ViraXTextSecondary)
                    } else {
                        playlists.forEach { pl ->
                            OutlinedButton(
                                onClick = {
                                    viewModel.addVideoToPlaylist(pl, video.id)
                                    showPlaylistDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${pl.title} (${pl.videoIds.size} videos)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistDialog = false }) { Text("Close") }
            }
        )
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetLabel = "Video",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details -> viewModel.submitReport("video", video.id, reason, details) }
        )
    }
}
