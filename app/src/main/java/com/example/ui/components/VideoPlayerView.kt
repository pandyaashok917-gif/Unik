package com.example.ui.components

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AdCampaign
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.theme.ViraXWarning
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun ViraXVideoPlayer(
    videoUrl: String,
    captionsText: String,
    captionsEnabledDefault: Boolean,
    initialPositionMs: Long = 0L,
    preRollAd: AdCampaign? = null,
    endAd: AdCampaign? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onGenuineViewRecorded: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPreRoll by remember(videoUrl, preRollAd?.id) { mutableStateOf(preRollAd != null) }
    var showEndAd by remember(videoUrl, endAd?.id) { mutableStateOf(false) }
    var adSkipCountdown by remember(showPreRoll) { mutableStateOf(5) }

    val activeUrl = when {
        showPreRoll && preRollAd != null -> preRollAd.creativeVideoUrl
        showEndAd && endAd != null -> endAd.creativeVideoUrl
        else -> videoUrl
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var captionsOn by remember { mutableStateOf(captionsEnabledDefault) }
    var selectedSpeed by remember { mutableStateOf(1.0f) }
    var selectedQuality by remember { mutableStateOf("Auto") }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var viewTracked by remember(videoUrl) { mutableStateOf(false) }

    LaunchedEffect(activeUrl) {
        playerError = null
        val item = MediaItem.fromUri(Uri.parse(activeUrl))
        exoPlayer.setMediaItem(item)
        exoPlayer.prepare()
        if (!showPreRoll && !showEndAd && initialPositionMs > 0L) {
            exoPlayer.seekTo(initialPositionMs)
        }
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (showPreRoll) {
                        showPreRoll = false
                    } else if (!showEndAd && endAd != null) {
                        showEndAd = true
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = error.localizedMessage ?: "Unable to stream media URI"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Track position and record genuine view after 5s of main video playback
    LaunchedEffect(exoPlayer, showPreRoll, showEndAd) {
        var mainSecondsWatched = 0L
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            if (showPreRoll && adSkipCountdown > 0 && exoPlayer.isPlaying) {
                adSkipCountdown -= 1
            }
            if (!showPreRoll && !showEndAd && exoPlayer.isPlaying) {
                mainSecondsWatched += 1L
                if (!viewTracked && mainSecondsWatched >= 5L) {
                    viewTracked = true
                    onGenuineViewRecorded(mainSecondsWatched)
                }
            }
            delay(1000L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
            .background(ViraXBlack)
            .clickable { showControls = !showControls }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (playerError != null) {
            Surface(
                color = ViraXBlack.copy(alpha = 0.88f),
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Playback note: $playerError",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ViraXTextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Captions overlay
        if (captionsOn && captionsText.isNotBlank() && !showPreRoll && !showEndAd) {
            Surface(
                color = ViraXBlack.copy(alpha = 0.78f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (showControls) 64.dp else 16.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = captionsText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ViraXTextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Ad indicator & skip control (only when a real approved campaign is playing)
        if ((showPreRoll && preRollAd != null) || (showEndAd && endAd != null)) {
            val activeAd = if (showPreRoll) preRollAd!! else endAd!!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ViraXWarning.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeAd.targetUrl)))
                        }
                    }
                ) {
                    Text(
                        text = "AD • ${activeAd.businessName} • ${activeAd.ctaText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ViraXBlack,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = ViraXBlack.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable(enabled = !showPreRoll || adSkipCountdown <= 0) {
                        showPreRoll = false
                        showEndAd = false
                    }
                ) {
                    Text(
                        text = if (showPreRoll && adSkipCountdown > 0) "Skip in ${adSkipCountdown}s" else "Skip Ad",
                        style = MaterialTheme.typography.labelMedium,
                        color = ViraXTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        } else if (showControls) {
            // Top bar: Quality, Speed, Captions, PiP
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    IconButton(onClick = { showQualityMenu = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Quality", tint = ViraXTextPrimary)
                    }
                    DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                        listOf("Auto" to Int.MAX_VALUE, "1080p" to 5_000_000, "720p" to 2_500_000, "480p" to 1_000_000, "360p" to 600_000).forEach { (label, bitrate) ->
                            DropdownMenuItem(
                                text = { Text(if (selectedQuality == label) "$label ✓" else label) },
                                onClick = {
                                    selectedQuality = label
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setMaxVideoBitrate(bitrate)
                                        .build()
                                    showQualityMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { showSpeedMenu = true }) {
                        Icon(Icons.Rounded.Speed, contentDescription = "Speed", tint = ViraXTextPrimary)
                    }
                    DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                        listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            DropdownMenuItem(
                                text = { Text(if (selectedSpeed == speed) "${speed}x ✓" else "${speed}x") },
                                onClick = {
                                    selectedSpeed = speed
                                    exoPlayer.setPlaybackSpeed(speed)
                                    showSpeedMenu = false
                                }
                            )
                        }
                    }
                }

                IconButton(onClick = { captionsOn = !captionsOn }) {
                    Icon(
                        Icons.Rounded.ClosedCaption,
                        contentDescription = "Captions",
                        tint = if (captionsOn) ViraXElectricBlue else ViraXTextPrimary
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    IconButton(onClick = {
                        val activity = context as? Activity
                        activity?.enterPictureInPictureMode(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(16, 9))
                                .build()
                        )
                    }) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = ViraXTextPrimary)
                    }
                }
            }

            // Center Play/Pause
            IconButton(
                onClick = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .background(ViraXBlack.copy(alpha = 0.65f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = ViraXTextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            // Bottom seek bar + fullscreen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(ViraXBlack.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ViraXTextPrimary
                )
                Slider(
                    value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                    onValueChange = { frac ->
                        if (durationMs > 0L) {
                            exoPlayer.seekTo((frac * durationMs).toLong())
                        }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = ViraXElectricBlue,
                        activeTrackColor = ViraXPurple,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    )
                )
                if (onToggleFullscreen != null) {
                    IconButton(onClick = onToggleFullscreen) {
                        Icon(
                            if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen",
                            tint = ViraXTextPrimary
                        )
                    }
                }
            }
        }
    }
}
