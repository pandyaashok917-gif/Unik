package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.VideoFeedCard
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
fun ChannelDetailScreen(
    channelId: String,
    viewModel: ViraXViewModel,
    onBack: () -> Unit,
    onVideoClick: (Video) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val channelsState by viewModel.publicChannels.collectAsStateWithLifecycle()
    val myChannelState by viewModel.myChannel.collectAsStateWithLifecycle()
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val postsState by viewModel.communityPosts.collectAsStateWithLifecycle()
    val subsState by viewModel.subscriptions.collectAsStateWithLifecycle()

    val channel = (channelsState as? UiState.Success)?.data.orEmpty().find { it.id == channelId }
        ?: (myChannelState as? UiState.Success)?.data?.takeIf { it.id == channelId }

    val isSubscribed = (subsState as? UiState.Success)?.data.orEmpty().any { it.channelId == channelId }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Videos, 1=Shorts, 2=Community, 3=About
    var showReport by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(ViraXBlack)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
            }
            Text(channel?.name ?: "Channel", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            IconButton(onClick = { showReport = true }) {
                Icon(Icons.Rounded.Flag, contentDescription = strings.reportContent, tint = ViraXTextSecondary)
            }
        }

        if (channel == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Channel not found or private.", color = ViraXTextSecondary)
            }
            return
        }

        val allChannelVideos = (videosState as? UiState.Success)?.data.orEmpty().filter { it.channelId == channelId }
        val longVideos = allChannelVideos.filter { !it.shortForm }
        val shorts = allChannelVideos.filter { it.shortForm }
        val communityPosts = (postsState as? UiState.Success)?.data.orEmpty().filter { it.channelId == channelId }

        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                if (!channel.bannerUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = channel.bannerUrl,
                        contentDescription = "Channel banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_virax_channel_default_1796968157965),
                        contentDescription = "Channel banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp)
                    )
                }

                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(Brush.linearGradient(listOf(ViraXPurple, ViraXElectricBlue)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(channel.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = ViraXBlack, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(channel.name, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
                            Text(
                                "${channel.handle} • ${formatCount(channel.subscriberCount)} subscribers • ${channel.videoCount} videos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ViraXTextSecondary
                            )
                        }
                        Button(
                            onClick = { viewModel.toggleSubscribe(channel) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isSubscribed) ViraXSurfaceElevated else ViraXPurple)
                        ) {
                            Text(if (isSubscribed) strings.subscribed else strings.subscribe)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Videos", 1 to "Shorts", 2 to "Community", 3 to "About").forEach { (idx, lbl) ->
                            FilterChip(selected = selectedTab == idx, onClick = { selectedTab = idx }, label = { Text(lbl) })
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (longVideos.isEmpty()) {
                        item { Text("No public videos yet.", color = ViraXTextSecondary, modifier = Modifier.padding(horizontal = 16.dp)) }
                    } else {
                        items(longVideos, key = { it.id }) { v ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                VideoFeedCard(
                                    video = v,
                                    onClick = { onVideoClick(v) },
                                    onChannelClick = {},
                                    onWatchLaterClick = { viewModel.toggleWatchLater(v.id) }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    if (shorts.isEmpty()) {
                        item { Text("No Shorts yet.", color = ViraXTextSecondary, modifier = Modifier.padding(horizontal = 16.dp)) }
                    } else {
                        items(shorts, key = { it.id }) { s ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                VideoFeedCard(
                                    video = s,
                                    onClick = { onVideoClick(s) },
                                    onChannelClick = {},
                                    onWatchLaterClick = { viewModel.toggleWatchLater(s.id) }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    if (communityPosts.isEmpty()) {
                        item { Text("No community posts yet.", color = ViraXTextSecondary, modifier = Modifier.padding(horizontal = 16.dp)) }
                    } else {
                        items(communityPosts, key = { it.id }) { post ->
                            Surface(
                                color = ViraXSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ViraXOutline),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(post.text, style = MaterialTheme.typography.bodyLarge, color = ViraXTextPrimary)
                                    if (post.postType == "poll" && post.pollOptions.isNotEmpty()) {
                                        post.pollOptions.forEachIndexed { idx, opt ->
                                            val votes = post.pollCounts.getOrElse(idx) { 0L }
                                            Surface(
                                                color = ViraXSurfaceElevated,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().clickable { viewModel.votePoll(post, idx) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(opt, color = ViraXTextPrimary)
                                                    Text("$votes votes", color = ViraXElectricBlue)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        Surface(
                            color = ViraXSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("About ${channel.name}", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                Text(channel.description.ifBlank { "No description added." }, style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                                Text("Public URL: https://virax.app/${channel.handle}", style = MaterialTheme.typography.labelMedium, color = ViraXElectricBlue)
                                Text("Total Public Views: ${channel.totalViews}", style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary)
                                Text("Monetization Status: ${channel.monetizationStatus}", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReport) {
        ReportContentDialog(
            targetLabel = "Channel",
            onDismiss = { showReport = false },
            onSubmit = { reason, details -> viewModel.submitReport("channel", channelId, reason, details) }
        )
    }
}
