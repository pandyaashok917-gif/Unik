package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.ViraXEmptyState
import com.example.ui.components.ViraXErrorView
import com.example.ui.components.ViraXLoadingView
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@Composable
fun SubscriptionsScreen(
    viewModel: ViraXViewModel,
    onVideoClick: (Video) -> Unit,
    onChannelClick: (String) -> Unit,
    onExploreClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val subsState by viewModel.subscriptions.collectAsStateWithLifecycle()
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    var selectedChannelId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViraXBlack)
    ) {
        Text(
            text = strings.navSubscriptions,
            style = MaterialTheme.typography.headlineSmall,
            color = ViraXTextPrimary,
            modifier = Modifier.padding(16.dp)
        )

        when (val state = subsState) {
            is UiState.Loading -> ViraXLoadingView()
            is UiState.Error -> ViraXErrorView(state.message)
            is UiState.Success -> {
                val subs = state.data
                if (subs.isEmpty()) {
                    ViraXEmptyState(
                        title = "No subscriptions yet",
                        body = "Subscribe to creators you like on Home or Shorts to follow their uploads here.",
                        actionLabel = strings.exploreTitle,
                        onAction = onExploreClick
                    )
                    return
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedChannelId == null,
                            onClick = { selectedChannelId = null },
                            label = { Text(strings.allCategory) }
                        )
                    }
                    items(subs, key = { it.channelId }) { sub ->
                        Surface(
                            color = if (selectedChannelId == sub.channelId) ViraXPurple.copy(alpha = 0.25f) else ViraXSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (selectedChannelId == sub.channelId) ViraXElectricBlue else ViraXOutline),
                            modifier = Modifier.clickable {
                                selectedChannelId = if (selectedChannelId == sub.channelId) null else sub.channelId
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(Brush.linearGradient(listOf(ViraXPurple, ViraXElectricBlue)), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(sub.channelName.take(1).uppercase(), color = ViraXBlack, fontWeight = FontWeight.Bold)
                                }
                                Text(sub.channelName, style = MaterialTheme.typography.labelLarge, color = ViraXTextPrimary)
                            }
                        }
                    }
                }

                val subIds = subs.map { it.channelId }.toSet()
                val feedVideos = (videosState as? UiState.Success)?.data.orEmpty().filter {
                    it.channelId in subIds && (selectedChannelId == null || it.channelId == selectedChannelId)
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (feedVideos.isEmpty()) {
                        item {
                            Text(
                                "Your subscribed creators haven't published new public videos yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ViraXTextSecondary
                            )
                        }
                    } else {
                        items(feedVideos, key = { it.id }) { v ->
                            VideoFeedCard(
                                video = v,
                                onClick = { onVideoClick(v) },
                                onChannelClick = { onChannelClick(v.channelId) },
                                onWatchLaterClick = { viewModel.toggleWatchLater(v.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
