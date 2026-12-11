package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.ViraXBrandLogo
import com.example.ui.components.ViraXEmptyState
import com.example.ui.components.ViraXErrorView
import com.example.ui.components.ViraXLoadingView
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXLiveRed
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ViraXViewModel,
    onVideoClick: (Video) -> Unit,
    onChannelClick: (String) -> Unit,
    onLiveStreamClick: (LiveStream) -> Unit,
    onCreateClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val channelsState by viewModel.publicChannels.collectAsStateWithLifecycle()
    val liveState by viewModel.activeLiveStreams.collectAsStateWithLifecycle()
    val searchHistoryState by viewModel.searchHistory.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var filterType by remember { mutableStateOf("All") } // All, Long, Shorts, Shopping
    var filterLanguage by remember { mutableStateOf("all") } // all, en, hi, gu
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val categories = listOf("All", "Shopping", "Tech", "Gaming", "Music", "Education", "Vlog", "Comedy")

    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.readFlag }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViraXBlack)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ViraXBrandLogo()
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { searchFocused = !searchFocused },
                    modifier = Modifier.testTag("home_search_toggle")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = ViraXTextPrimary)
                }
                IconButton(
                    onClick = { showNotificationsSheet = true },
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    Box {
                        Icon(Icons.Rounded.Notifications, contentDescription = strings.notifications, tint = ViraXTextPrimary)
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .align(Alignment.TopEnd)
                                    .background(ViraXElectricBlue, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Search & Filters Panel
        if (searchFocused || searchQuery.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchHint) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )

                // Type & Language filters
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Long", "Shorts", "Shopping")) { type ->
                        FilterChip(
                            selected = filterType == type,
                            onClick = { filterType = type },
                            label = { Text(type) }
                        )
                    }
                    items(listOf("all" to "Any Lang", "en" to "EN", "hi" to "HI", "gu" to "GU")) { (code, label) ->
                        FilterChip(
                            selected = filterLanguage == code,
                            onClick = { filterLanguage = code },
                            label = { Text(label) }
                        )
                    }
                }

                // Search History suggestions (genuine recorded searches)
                val history = (searchHistoryState as? UiState.Success)?.data.orEmpty()
                if (searchQuery.isBlank() && history.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history) { item ->
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { searchQuery = item.query }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp), tint = ViraXTextSecondary)
                                    Text(item.query, style = MaterialTheme.typography.labelSmall, color = ViraXTextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Explore Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    leadingIcon = if (cat == "Shopping") {
                        { Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ViraXPurple.copy(alpha = 0.3f),
                        selectedLabelColor = ViraXElectricBlue
                    )
                )
            }
        }

        when (val state = videosState) {
            is UiState.Loading -> ViraXLoadingView()
            is UiState.Error -> ViraXErrorView(state.message)
            is UiState.Success -> {
                val liveStreams = (liveState as? UiState.Success)?.data.orEmpty()
                val channels = (channelsState as? UiState.Success)?.data.orEmpty()
                val q = searchQuery.trim().lowercase()

                val filteredVideos = state.data.filter { v ->
                    val matchesCategory = when (selectedCategory) {
                        "All" -> true
                        "Shopping" -> !v.productUrl.isNullOrBlank()
                        else -> v.category.equals(selectedCategory, ignoreCase = true)
                    }
                    val matchesType = when (filterType) {
                        "Long" -> !v.shortForm
                        "Shorts" -> v.shortForm
                        "Shopping" -> !v.productUrl.isNullOrBlank()
                        else -> true
                    }
                    val matchesLang = filterLanguage == "all" || v.language == filterLanguage
                    val matchesQuery = q.isEmpty() ||
                        v.title.lowercase().contains(q) ||
                        v.channelName.lowercase().contains(q) ||
                        v.channelHandle.lowercase().contains(q) ||
                        (v.productName?.lowercase()?.contains(q) == true) ||
                        v.hashtags.any { it.lowercase().contains(q) }
                    matchesCategory && matchesType && matchesLang && matchesQuery
                }

                // Genuine trending derived from top real public views (> 0 views)
                val genuineTrending = state.data.filter { it.viewCount > 0L }.sortedByDescending { it.viewCount }.take(5)

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (liveStreams.isNotEmpty()) {
                        item {
                            Text(
                                text = "Live on ViraX",
                                style = MaterialTheme.typography.titleMedium,
                                color = ViraXTextPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(liveStreams, key = { it.id }) { stream ->
                                    Surface(
                                        color = ViraXSurface,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, ViraXLiveRed.copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { onLiveStreamClick(stream) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null, tint = ViraXLiveRed)
                                            Column {
                                                Text(stream.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                                Text(
                                                    "${stream.channelName} • ${stream.viewerCount} watching",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = ViraXTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Matching channels during search
                    if (q.isNotEmpty()) {
                        val matchingChannels = channels.filter {
                            it.name.lowercase().contains(q) || it.handle.lowercase().contains(q)
                        }
                        if (matchingChannels.isNotEmpty()) {
                            item {
                                Text("Channels", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    matchingChannels.forEach { ch ->
                                        Surface(
                                            color = ViraXSurface,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, ViraXOutline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onChannelClick(ch.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(ch.name, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                                    Text("${ch.handle} • ${ch.subscriberCount} subscribers", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (genuineTrending.isNotEmpty() && q.isEmpty() && selectedCategory == "All") {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = ViraXElectricBlue, modifier = Modifier.size(18.dp))
                                Text("Trending (Verified Views)", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                            }
                        }
                    }

                    if (filteredVideos.isEmpty()) {
                        item {
                            ViraXEmptyState(
                                title = strings.emptyVideosTitle,
                                body = strings.emptyVideosBody,
                                actionLabel = strings.uploadVideo,
                                onAction = onCreateClick
                            )
                        }
                    } else {
                        items(filteredVideos, key = { it.id }) { video ->
                            VideoFeedCard(
                                video = video,
                                onClick = {
                                    if (q.isNotEmpty()) viewModel.saveSearch(q)
                                    onVideoClick(video)
                                },
                                onChannelClick = { onChannelClick(video.channelId) },
                                onWatchLaterClick = { viewModel.toggleWatchLater(video.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = ViraXSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.notifications, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
                if (notifications.isEmpty()) {
                    Text(
                        "No notifications yet. Subscribe to channels or publish videos to receive real alerts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ViraXTextSecondary,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    notifications.forEach { n ->
                        Surface(
                            color = if (n.readFlag) ViraXSurfaceElevated else ViraXPurple.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.markNotificationRead(n.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                Text(n.body, style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
