package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LiveStream
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ViraXVideoPlayer
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXLiveRed
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextMuted
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@Composable
fun LiveWatchScreen(
    stream: LiveStream,
    viewModel: ViraXViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val activeStreamsState by viewModel.activeLiveStreams.collectAsStateWithLifecycle()
    val liveChat by viewModel.activeLiveChat.collectAsStateWithLifecycle()
    var chatInput by remember { mutableStateOf("") }
    var showReport by remember { mutableStateOf(false) }

    val currentStream = (activeStreamsState as? UiState.Success)?.data
        ?.find { it.id == stream.id } ?: stream

    LaunchedEffect(stream.id) {
        viewModel.selectLiveStream(stream.id)
    }
    DisposableEffect(stream.id) {
        onDispose { viewModel.selectLiveStream(null) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViraXBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("live_watch_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null, tint = ViraXLiveRed, modifier = Modifier.size(16.dp))
                Text(strings.liveNow, style = MaterialTheme.typography.labelLarge, color = ViraXLiveRed)
                Text("• ${currentStream.viewerCount} watching", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
            }
            IconButton(onClick = { showReport = true }) {
                Icon(Icons.Rounded.Flag, contentDescription = strings.reportContent, tint = ViraXTextSecondary)
            }
        }

        if (!currentStream.playbackUrl.isNullOrBlank()) {
            ViraXVideoPlayer(
                videoUrl = currentStream.playbackUrl,
                captionsText = "",
                captionsEnabledDefault = false
            )
        } else {
            Surface(
                color = ViraXSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(20.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null, tint = ViraXLiveRed, modifier = Modifier.size(36.dp))
                        Text(currentStream.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text(
                            "${currentStream.channelName} is live. Real-time ingest URL has not been attached to this broadcast.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXTextSecondary
                        )
                    }
                }
            }
        }

        Surface(
            color = ViraXSurface,
            border = BorderStroke(1.dp, ViraXOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(currentStream.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                    Text(currentStream.channelName, style = MaterialTheme.typography.bodyMedium, color = ViraXElectricBlue)
                }
                if (currentStream.ownerId == viewModel.currentUserId && currentStream.streamStatus == "live") {
                    Button(
                        onClick = {
                            viewModel.endLiveStream(currentStream.id)
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ViraXLiveRed),
                        modifier = Modifier.testTag("live_end_button")
                    ) {
                        Text("End Live")
                    }
                }
            }
        }

        Text(
            text = "Live Chat",
            style = MaterialTheme.typography.titleMedium,
            color = ViraXTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (liveChat.isEmpty()) {
                item {
                    Text(
                        "No live chat messages yet. Say hello!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ViraXTextMuted
                    )
                }
            } else {
                items(liveChat, key = { it.id }) { msg ->
                    Surface(
                        color = ViraXSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(msg.authorName, style = MaterialTheme.typography.labelMedium, color = ViraXElectricBlue)
                            Text(msg.message, style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ViraXSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                placeholder = { Text("Send a live message...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("live_chat_input")
            )
            IconButton(
                onClick = {
                    val trimmed = chatInput.trim()
                    if (trimmed.isNotEmpty()) {
                        viewModel.sendLiveChat(currentStream.id, trimmed)
                        chatInput = ""
                    }
                },
                modifier = Modifier.testTag("live_chat_send")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ViraXPurple)
            }
        }
    }

    if (showReport) {
        ReportContentDialog(
            targetLabel = "Live Stream",
            onDismiss = { showReport = false },
            onSubmit = { reason, details ->
                viewModel.submitReport("live_stream", currentStream.id, reason, details)
            }
        )
    }
}
