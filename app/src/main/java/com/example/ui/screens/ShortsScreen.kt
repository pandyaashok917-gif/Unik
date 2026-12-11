package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AdCampaign
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.components.MeeshoProductCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ViraXEmptyState
import com.example.ui.components.ViraXErrorView
import com.example.ui.components.ViraXLoadingView
import com.example.ui.components.formatCount
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.theme.ViraXWarning
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

private sealed interface ShortsFeedSlot {
    data class CreatorShort(val video: Video) : ShortsFeedSlot
    data class SponsoredShortAd(val campaign: AdCampaign) : ShortsFeedSlot
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortsScreen(
    viewModel: ViraXViewModel,
    onChannelClick: (String) -> Unit,
    onCreateShortClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val channelsState by viewModel.publicChannels.collectAsStateWithLifecycle()
    val subsState by viewModel.subscriptions.collectAsStateWithLifecycle()
    val approvedCampaigns by viewModel.approvedCampaigns.collectAsStateWithLifecycle()
    val comments by viewModel.selectedVideoComments.collectAsStateWithLifecycle()
    val liked by viewModel.selectedVideoLiked.collectAsStateWithLifecycle()

    var showCommentsForVideo by remember { mutableStateOf<Video?>(null) }
    var reportTargetVideo by remember { mutableStateOf<Video?>(null) }
    var productSheetVideo by remember { mutableStateOf<Video?>(null) }

    when (val state = videosState) {
        is UiState.Loading -> ViraXLoadingView()
        is UiState.Error -> ViraXErrorView(state.message)
        is UiState.Success -> {
            val shorts = state.data.filter { it.shortForm }
            if (shorts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().background(ViraXBlack),
                    contentAlignment = Alignment.Center
                ) {
                    ViraXEmptyState(
                        title = "No Shorts published yet",
                        body = "Upload a vertical Short from Create to launch the ViraX Shorts feed.",
                        actionLabel = strings.uploadShort,
                        onAction = onCreateShortClick
                    )
                }
                return
            }

            // Insert genuine approved Shorts feed ad ONLY if an admin-approved shorts_feed campaign exists
            val shortsAds = approvedCampaigns.filter { it.placement == "shorts_feed" }
            val slots = remember(shorts, shortsAds) {
                buildList {
                    shorts.forEachIndexed { index, shortVideo ->
                        add(ShortsFeedSlot.CreatorShort(shortVideo))
                        if (shortsAds.isNotEmpty() && (index + 1) % 4 == 0) {
                            add(ShortsFeedSlot.SponsoredShortAd(shortsAds[(index / 4) % shortsAds.size]))
                        }
                    }
                }
            }

            val pagerState = rememberPagerState(pageCount = { slots.size })
            val currentSlot = slots.getOrNull(pagerState.currentPage)
            LaunchedEffect(currentSlot) {
                if (currentSlot is ShortsFeedSlot.CreatorShort) {
                    viewModel.selectVideoForWatch(currentSlot.video.id)
                }
            }

            val subs = (subsState as? UiState.Success)?.data.orEmpty().map { it.channelId }.toSet()
            val channels = (channelsState as? UiState.Success)?.data.orEmpty().associateBy { it.id }

            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().background(ViraXBlack)
            ) { page ->
                when (val slot = slots[page]) {
                    is ShortsFeedSlot.CreatorShort -> {
                        val video = slot.video
                        val isActive = pagerState.currentPage == page
                        val isSubscribed = video.channelId in subs
                        ShortVideoPage(
                            video = video,
                            isActive = isActive,
                            isLiked = isActive && liked,
                            isSubscribed = isSubscribed,
                            onToggleLike = { viewModel.toggleLike(video.id) },
                            onOpenComments = { showCommentsForVideo = video },
                            onToggleSubscribe = {
                                channels[video.channelId]?.let { viewModel.toggleSubscribe(it) }
                            },
                            onChannelClick = { onChannelClick(video.channelId) },
                            onOpenProduct = { productSheetVideo = video },
                            onReport = { reportTargetVideo = video },
                            onGenuineView = { sec -> viewModel.recordViewAndHistory(video, sec) }
                        )
                    }
                    is ShortsFeedSlot.SponsoredShortAd -> {
                        SponsoredShortAdPage(
                            campaign = slot.campaign,
                            isActive = pagerState.currentPage == page
                        )
                    }
                }
            }
        }
    }

    showCommentsForVideo?.let { video ->
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showCommentsForVideo = null }, containerColor = ViraXSurface) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${strings.commentsTitle} (${comments.size})", style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
                if (video.commentsEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            placeholder = { Text(strings.addCommentHint) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = {
                            if (commentText.isNotBlank()) {
                                viewModel.addComment(video.id, commentText)
                                commentText = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ViraXElectricBlue)
                        }
                    }
                } else {
                    Text("Comments are turned off for this Short.", color = ViraXTextSecondary)
                }

                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(comments, key = { it.id }) { c ->
                        Surface(color = ViraXBlack.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(c.authorName, style = MaterialTheme.typography.labelLarge, color = ViraXElectricBlue)
                                Text(c.text, style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    productSheetVideo?.let { video ->
        ModalBottomSheet(onDismissRequest = { productSheetVideo = null }, containerColor = ViraXSurface) {
            Box(modifier = Modifier.padding(16.dp)) {
                MeeshoProductCard(video = video, onShopClick = { viewModel.recordMeeshoClick(video) })
            }
        }
    }

    reportTargetVideo?.let { video ->
        ReportContentDialog(
            targetLabel = "Short",
            onDismiss = { reportTargetVideo = null },
            onSubmit = { reason, details -> viewModel.submitReport("short", video.id, reason, details) }
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ShortVideoPage(
    video: Video,
    isActive: Boolean,
    isLiked: Boolean,
    isSubscribed: Boolean,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onChannelClick: () -> Unit,
    onOpenProduct: () -> Unit,
    onReport: () -> Unit,
    onGenuineView: (Long) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var pausedByTap by remember { mutableStateOf(false) }
    var viewRecorded by remember(video.id) { mutableStateOf(false) }

    val exoPlayer = remember(video.id) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(Uri.parse(video.videoUrl)))
            prepare()
        }
    }

    LaunchedEffect(isActive, pausedByTap) {
        exoPlayer.playWhenReady = isActive && !pausedByTap
        if (isActive && !pausedByTap && !viewRecorded) {
            kotlinx.coroutines.delay(3000L)
            if (isActive && !viewRecorded) {
                viewRecorded = true
                onGenuineView(3L)
            }
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { pausedByTap = !pausedByTap }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Transparent, ViraXBlack.copy(alpha = 0.85f))
                    )
                )
        )

        if (pausedByTap) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.Center)
                    .background(ViraXBlack.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Paused", tint = ViraXTextPrimary, modifier = Modifier.size(36.dp))
            }
        }

        // Right Action Rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onToggleLike) {
                    Icon(
                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) ViraXPurple else ViraXTextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(formatCount(video.likeCount), style = MaterialTheme.typography.labelSmall, color = ViraXTextPrimary)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onOpenComments) {
                    Icon(Icons.Rounded.Comment, contentDescription = strings.commentsTitle, tint = ViraXTextPrimary, modifier = Modifier.size(28.dp))
                }
                Text(formatCount(video.commentCount), style = MaterialTheme.typography.labelSmall, color = ViraXTextPrimary)
            }

            IconButton(onClick = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Watch ${video.title} on ViraX: https://virax.app/s/${video.id}")
                }
                context.startActivity(Intent.createChooser(share, "Share Short"))
            }) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = ViraXTextPrimary, modifier = Modifier.size(28.dp))
            }

            if (!video.productUrl.isNullOrBlank()) {
                Surface(
                    color = ViraXPurple,
                    shape = CircleShape,
                    modifier = Modifier.clickable(onClick = onOpenProduct)
                ) {
                    Icon(
                        Icons.Rounded.ShoppingBag,
                        contentDescription = "Shop Product",
                        tint = ViraXTextPrimary,
                        modifier = Modifier.padding(10.dp).size(24.dp)
                    )
                }
            }

            IconButton(onClick = onReport) {
                Icon(Icons.Rounded.Flag, contentDescription = strings.reportContent, tint = ViraXTextSecondary, modifier = Modifier.size(22.dp))
            }
        }

        // Bottom Left Metadata
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 84.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = video.channelHandle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ViraXTextPrimary,
                    modifier = Modifier.clickable(onClick = onChannelClick)
                )
                Surface(
                    color = if (isSubscribed) ViraXSurface else ViraXElectricBlue,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.clickable(onClick = onToggleSubscribe)
                ) {
                    Text(
                        text = if (isSubscribed) strings.subscribed else strings.subscribe,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSubscribed) ViraXTextPrimary else ViraXBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Text(video.title, style = MaterialTheme.typography.bodyLarge, color = ViraXTextPrimary)
            if (video.hashtags.isNotEmpty()) {
                Text(
                    video.hashtags.joinToString(" "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ViraXElectricBlue
                )
            }
            if (!video.soundTitle.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = ViraXTextSecondary, modifier = Modifier.size(14.dp))
                    Text(video.soundTitle, style = MaterialTheme.typography.labelSmall, color = ViraXTextSecondary)
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun SponsoredShortAdPage(campaign: AdCampaign, isActive: Boolean) {
    val context = LocalContext.current
    val exoPlayer = remember(campaign.id) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(Uri.parse(campaign.creativeVideoUrl)))
            prepare()
        }
    }
    LaunchedEffect(isActive) { exoPlayer.playWhenReady = isActive }
    DisposableEffect(exoPlayer) { onDispose { exoPlayer.release() } }

    Box(modifier = Modifier.fillMaxSize().background(ViraXBlack)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Surface(
            color = ViraXWarning,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Text("Sponsored Ad • ${campaign.businessName}", style = MaterialTheme.typography.labelSmall, color = ViraXBlack, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(campaign.title, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
            Button(
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(campaign.targetUrl))) } },
                colors = ButtonDefaults.buttonColors(containerColor = ViraXElectricBlue)
            ) {
                Text(campaign.ctaText, color = ViraXBlack)
            }
        }
    }
}
