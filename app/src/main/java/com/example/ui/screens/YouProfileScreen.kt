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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Channel
import com.example.data.model.Playlist
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.auth.signOut
import com.example.ui.components.ViraXEmptyState
import com.example.ui.components.formatCount
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXError
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSuccess
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextMuted
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@Composable
fun YouProfileScreen(
    viewModel: ViraXViewModel,
    onVideoClick: (Video) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenMonetization: () -> Unit,
    onOpenAdvertiser: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignedOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val userPrivate by viewModel.userPrivate.collectAsStateWithLifecycle()
    val channelState by viewModel.myChannel.collectAsStateWithLifecycle()
    val publicVideosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideos.collectAsStateWithLifecycle()
    val historyState by viewModel.watchHistory.collectAsStateWithLifecycle()
    val watchLaterState by viewModel.watchLater.collectAsStateWithLifecycle()
    val playlistsState by viewModel.myPlaylists.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val myChannel = (channelState as? UiState.Success)?.data
    val allAccessibleVideos = remember(publicVideosState, myVideosState) {
        val pub = (publicVideosState as? UiState.Success)?.data.orEmpty()
        val mine = (myVideosState as? UiState.Success)?.data.orEmpty()
        (mine + pub).distinctBy { it.id }
    }
    val history = (historyState as? UiState.Success)?.data.orEmpty()
    val watchLater = (watchLaterState as? UiState.Success)?.data.orEmpty()
    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=History, 1=WatchLater, 2=Playlists, 3=Settings
    var showChannelDialog by remember { mutableStateOf(false) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var selectedPlaylistForDetail by remember { mutableStateOf<Playlist?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    if (selectedPlaylistForDetail != null) {
        BackHandler { selectedPlaylistForDetail = null }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ViraXBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            Surface(
                color = ViraXSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ViraXOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = profile?.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(Brush.linearGradient(listOf(ViraXPurple, ViraXElectricBlue)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profile?.displayName ?: "V").take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = ViraXBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = profile?.displayName ?: "ViraX User",
                            style = MaterialTheme.typography.titleLarge,
                            color = ViraXTextPrimary
                        )
                        Text(
                            text = userPrivate?.email ?: "Verified Google Account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXTextSecondary
                        )
                        Text(
                            text = "UID: ${viewModel.currentUserId.take(12)}… • Status: ${profile?.accountStatus ?: "active"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ViraXTextMuted
                        )
                    }
                }
            }
        }

        // My Channel Card
        item {
            Surface(
                color = ViraXSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ViraXPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (myChannel == null) {
                        Text(strings.createChannel, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text(
                            "Every new channel starts honestly at 0 subscribers, 0 views, 0 videos, and ₹0 earnings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXTextSecondary
                        )
                        Button(
                            onClick = { showChannelDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple),
                            modifier = Modifier.testTag("you_create_channel_button")
                        ) {
                            Text(strings.createChannel)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(myChannel.name, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
                                Text(
                                    "${myChannel.handle} • ${formatCount(myChannel.subscriberCount)} subs • ${myChannel.videoCount} videos",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ViraXElectricBlue
                                )
                            }
                            IconButton(onClick = { showChannelDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Customize channel", tint = ViraXTextPrimary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onOpenChannel(myChannel.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Channel")
                            }
                            Button(
                                onClick = onOpenStudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("you_open_studio_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
                            ) {
                                Text(strings.creatorStudio)
                            }
                        }
                    }
                }
            }
        }

        // Studio, Monetization, Advertiser, Admin Hub
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HubActionCard(
                        icon = Icons.Rounded.Analytics,
                        title = strings.creatorStudio,
                        subtitle = "Analytics & videos",
                        accent = ViraXElectricBlue,
                        onClick = onOpenStudio,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_creator_studio")
                    )
                    HubActionCard(
                        icon = Icons.Rounded.MonetizationOn,
                        title = strings.monetization,
                        subtitle = "KYC, Ads & Payouts",
                        accent = ViraXSuccess,
                        onClick = onOpenMonetization,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_monetization")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HubActionCard(
                        icon = Icons.Rounded.Campaign,
                        title = strings.advertiserPanel,
                        subtitle = "Real ad campaigns",
                        accent = ViraXPurple,
                        onClick = onOpenAdvertiser,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_advertiser")
                    )
                    if (isAdmin) {
                        HubActionCard(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = strings.adminDashboard,
                            subtitle = "Approvals & Reports",
                            accent = ViraXError,
                            onClick = onOpenAdmin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_admin_console")
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Sub-navigation Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.watchHistory) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        leadingIcon = { Icon(Icons.Rounded.WatchLater, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.watchLater) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.playlists) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        leadingIcon = { Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.settings) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pause History", color = ViraXTextPrimary)
                            Switch(
                                checked = profile?.historyPaused ?: false,
                                onCheckedChange = { viewModel.toggleHistoryPaused(it) }
                            )
                        }
                        TextButton(onClick = { viewModel.clearWatchHistory() }) {
                            Text("Clear History", color = ViraXError)
                        }
                    }
                }
                if (history.isEmpty()) {
                    item {
                        ViraXEmptyState(
                            title = "No watch history",
                            body = "Videos you watch on ViraX appear here with resume progress."
                        )
                    }
                } else {
                    items(history, key = { it.id }) { item ->
                        val matched = allAccessibleVideos.find { it.id == item.videoId }
                        Surface(
                            color = ViraXSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ViraXOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = matched != null) { matched?.let(onVideoClick) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.videoTitle, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                    Text(
                                        "${item.channelName} • Resumes at ${item.progressMs / 1000L}s",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ViraXTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (watchLater.isEmpty()) {
                    item {
                        ViraXEmptyState(
                            title = "Watch Later is empty",
                            body = "Bookmark videos from Home or Watch screen to save them here."
                        )
                    }
                } else {
                    items(watchLater, key = { it.id }) { wl ->
                        val video = allAccessibleVideos.find { it.id == wl.videoId }
                        Surface(
                            color = ViraXSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ViraXOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = video != null) { video?.let(onVideoClick) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video?.title ?: "Video ${wl.videoId}", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                    Text(video?.channelName ?: "Unavailable or private", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                                }
                                IconButton(onClick = { viewModel.toggleWatchLater(wl.videoId) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = ViraXTextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Button(
                        onClick = { showNewPlaylistDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_playlist_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create New Playlist")
                    }
                }
                if (playlists.isEmpty()) {
                    item {
                        ViraXEmptyState(
                            title = "No playlists created",
                            body = "Create playlists and reorder videos or share them."
                        )
                    }
                } else {
                    items(playlists, key = { it.id }) { pl ->
                        Surface(
                            color = ViraXSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ViraXOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPlaylistForDetail = pl }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                    Text(
                                        "${pl.videoIds.size} videos • ${if (pl.publicFlag) "Public" else "Private"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ViraXTextSecondary
                                    )
                                }
                                IconButton(onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Playlist: ${pl.title} — https://virax.app/playlist/${pl.id}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share playlist"))
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share playlist", tint = ViraXElectricBlue)
                                }
                                IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = ViraXError)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    SettingsSectionCard(
                        currentLanguage = profile?.preferredLanguage ?: "en",
                        currentDisplayName = profile?.displayName ?: "",
                        currentPhone = userPrivate?.phone ?: "",
                        onLanguageSelected = { viewModel.setLanguage(it) },
                        onSaveProfile = { name, phone -> viewModel.updateProfile(name, phone) },
                        onExportData = { viewModel.exportUserData() },
                        onSignOut = {
                            signOut(credentialManager, scope) {
                                onSignedOut()
                            }
                        },
                        onDeleteAccount = { showDeleteAccountDialog = true }
                    )
                }
            }
        }
    }

    if (showChannelDialog) {
        ChannelEditorDialog(
            existing = myChannel,
            onDismiss = { showChannelDialog = false },
            onSave = { name, handle, desc, avatar, banner, notif, publicFlag ->
                viewModel.saveChannel(name, handle, desc, avatar, banner, notif, publicFlag)
                showChannelDialog = false
            }
        )
    }

    if (showNewPlaylistDialog) {
        NewPlaylistDialog(
            onDismiss = { showNewPlaylistDialog = false },
            onCreate = { title, desc, pub ->
                viewModel.createPlaylist(title, desc, pub)
                showNewPlaylistDialog = false
            }
        )
    }

    selectedPlaylistForDetail?.let { pl ->
        val freshPl = playlists.find { it.id == pl.id } ?: pl
        PlaylistDetailDialog(
            playlist = freshPl,
            allVideos = allAccessibleVideos,
            onDismiss = { selectedPlaylistForDetail = null },
            onMoveUp = { idx -> if (idx > 0) viewModel.reorderPlaylistVideo(freshPl, idx, idx - 1) },
            onMoveDown = { idx -> if (idx < freshPl.videoIds.lastIndex) viewModel.reorderPlaylistVideo(freshPl, idx, idx + 1) },
            onPlayVideo = { vid ->
                selectedPlaylistForDetail = null
                onVideoClick(vid)
            }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearExportedJson() },
            containerColor = ViraXSurface,
            title = { Text("Account Data Export", color = ViraXTextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(exportedJson ?: "", style = MaterialTheme.typography.labelSmall, color = ViraXElectricBlue)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_TEXT, exportedJson ?: "")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Export ViraX JSON"))
                }) {
                    Text("Share JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearExportedJson() }) { Text("Close") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = ViraXSurface,
            title = { Text("Delete Account?", color = ViraXError) },
            text = {
                Text(
                    "This permanently deletes your ViraX account profile and authentication credentials. Note: Firebase requires a recent Google Sign-In before account deletion.",
                    color = ViraXTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        viewModel.deleteAccount { onSignedOut() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ViraXError)
                ) {
                    Text(strings.deleteAccount)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HubActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ViraXSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ViraXOutline),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ViraXTextSecondary)
        }
    }
}

@Composable
private fun SettingsSectionCard(
    currentLanguage: String,
    currentDisplayName: String,
    currentPhone: String,
    onLanguageSelected: (String) -> Unit,
    onSaveProfile: (String, String?) -> Unit,
    onExportData: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember(currentDisplayName) { mutableStateOf(currentDisplayName) }
    var phone by remember(currentPhone) { mutableStateOf(currentPhone) }

    Surface(
        color = ViraXSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ViraXOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = ViraXElectricBlue)
                Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("en" to "English", "hi" to "हिन्दी", "gu" to "ગુજરાતી").forEach { (code, label) ->
                    FilterChip(
                        selected = currentLanguage == code,
                        onClick = { onLanguageSelected(code) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("lang_chip_$code")
                    )
                }
            }

            Text("Profile & Account Security", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            Text(
                "Protected via Google OAuth 2.0 / OIDC. ViraX never stores or asks for your Google password.",
                style = MaterialTheme.typography.bodyMedium,
                color = ViraXSuccess
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Optional Recovery / Contact Phone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSaveProfile(name, phone.takeIf { it.isNotBlank() }) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
            ) {
                Text("Save Profile Settings")
            }

            OutlinedButton(
                onClick = onExportData,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_data_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.exportData)
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }

            TextButton(
                onClick = onDeleteAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_account_button")
            ) {
                Text(strings.deleteAccount, color = ViraXError)
            }
        }
    }
}

@Composable
private fun ChannelEditorDialog(
    existing: Channel?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String?, Boolean, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var handle by remember { mutableStateOf(existing?.handle ?: "@") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var avatarUrl by remember { mutableStateOf(existing?.avatarUrl ?: "") }
    var bannerUrl by remember { mutableStateOf(existing?.bannerUrl ?: "") }
    var notif by remember { mutableStateOf(existing?.notificationsEnabled ?: true) }
    var publicFlag by remember { mutableStateOf(existing?.publicFlag ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ViraXSurface,
        title = { Text(if (existing == null) "Create Channel" else "Customize Channel", color = ViraXTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel Name") }, singleLine = true)
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Unique @handle") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / About") }, minLines = 2)
                OutlinedTextField(value = avatarUrl, onValueChange = { avatarUrl = it }, label = { Text("Profile Picture URL (optional)") }, singleLine = true)
                OutlinedTextField(value = bannerUrl, onValueChange = { bannerUrl = it }, label = { Text("Banner Image URL (optional)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Public Channel", color = ViraXTextPrimary)
                    Switch(checked = publicFlag, onCheckedChange = { publicFlag = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Channel Notifications", color = ViraXTextPrimary)
                    Switch(checked = notif, onCheckedChange = { notif = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    name,
                    handle,
                    desc,
                    avatarUrl.takeIf { it.isNotBlank() },
                    bannerUrl.takeIf { it.isNotBlank() },
                    notif,
                    publicFlag
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String, String, Boolean) -> Unit) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var publicFlag by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ViraXSurface,
        title = { Text("Create Playlist", color = ViraXTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Playlist Title") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Public Playlist", color = ViraXTextPrimary)
                    Switch(checked = publicFlag, onCheckedChange = { publicFlag = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title, desc, publicFlag) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PlaylistDetailDialog(
    playlist: Playlist,
    allVideos: List<Video>,
    onDismiss: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onPlayVideo: (Video) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ViraXSurface,
        title = { Text(playlist.title, color = ViraXTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (playlist.videoIds.isEmpty()) {
                    Text("No videos in this playlist yet. Save videos from the player screen.", color = ViraXTextSecondary)
                } else {
                    playlist.videoIds.forEachIndexed { idx, vidId ->
                        val vid = allVideos.find { it.id == vidId }
                        Surface(
                            color = ViraXSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = vid != null) { vid?.let(onPlayVideo) }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${idx + 1}. ${vid?.title ?: vidId}",
                                    color = ViraXTextPrimary,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                IconButton(onClick = { onMoveUp(idx) }, enabled = idx > 0) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = ViraXElectricBlue)
                                }
                                IconButton(onClick = { onMoveDown(idx) }, enabled = idx < playlist.videoIds.lastIndex) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = ViraXElectricBlue)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
