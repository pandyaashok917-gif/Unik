package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firestore.ViraXCommerceRepository
import com.example.data.firestore.ViraXVideoRepository
import com.example.data.model.LiveStream
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsForLanguage
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AdvertiserPanelScreen
import com.example.ui.screens.ChannelDetailScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveWatchScreen
import com.example.ui.screens.MonetizationScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.VideoWatchScreen
import com.example.ui.screens.YouProfileScreen
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.theme.ViraXTheme
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private sealed interface ViraXSubRoute {
    data class WatchVideo(val video: Video) : ViraXSubRoute
    data class WatchLive(val stream: LiveStream) : ViraXSubRoute
    data class Channel(val channelId: String) : ViraXSubRoute
    data object Studio : ViraXSubRoute
    data object Monetization : ViraXSubRoute
    data object Advertiser : ViraXSubRoute
    data object Admin : ViraXSubRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ViraXTheme {
                ViraXRootApp()
            }
        }
    }
}

@Composable
private fun ViraXRootApp() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var authLang by remember { mutableStateOf("en") }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            selectedLang = authLang,
            onLanguageChange = { authLang = it },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            ViraXAuthenticatedApp(
                user = user,
                fallbackLanguage = authLang,
                onSignedOut = { currentUser = Firebase.auth.currentUser }
            )
        }
    }
}

@Composable
private fun ViraXAuthenticatedApp(
    user: FirebaseUser,
    fallbackLanguage: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val db = remember(context) {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }
    val viewModel: ViraXViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                ViraXViewModel(
                    videoRepo = ViraXVideoRepository(db),
                    commerceRepo = ViraXCommerceRepository(db),
                    currentUserId = user.uid,
                    currentUserName = user.displayName ?: "ViraX Creator",
                    currentUserEmail = user.email ?: "",
                    currentUserPhoto = user.photoUrl?.toString()
                )
            }
        }
    )

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val activeLang = (profileState as? UiState.Success)?.data?.preferredLanguage ?: fallbackLanguage
    val strings = stringsForLanguage(activeLang)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        val msg = toastMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Shorts, 2=Create, 3=Subscriptions, 4=You
    var createInitialMode by remember { mutableIntStateOf(0) }
    var subRoute by remember { mutableStateOf<ViraXSubRoute?>(null) }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        val navItems = listOf(
            Triple(0, strings.navHome, Icons.Rounded.Home) to "nav_home",
            Triple(1, strings.navShorts, Icons.Rounded.PlayCircle) to "nav_shorts",
            Triple(2, strings.navCreate, Icons.Rounded.AddCircle) to "nav_create",
            Triple(3, strings.navSubscriptions, Icons.Rounded.Subscriptions) to "nav_subscriptions",
            Triple(4, strings.navYou, Icons.Rounded.Person) to "nav_you"
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ViraXBlack)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = ViraXBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useRail && subRoute == null) {
                        NavigationBar(
                            containerColor = ViraXSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { (item, tag) ->
                                val (idx, label, icon) = item
                                NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = {
                                        if (idx == 2) createInitialMode = 0
                                        selectedTab = idx
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ViraXElectricBlue,
                                        selectedTextColor = ViraXElectricBlue,
                                        indicatorColor = ViraXPurple.copy(alpha = 0.25f),
                                        unselectedIconColor = ViraXTextSecondary,
                                        unselectedTextColor = ViraXTextSecondary
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(innerPadding)
                ) {
                    if (useRail && subRoute == null) {
                        NavigationRail(
                            containerColor = ViraXSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { (item, tag) ->
                                val (idx, label, icon) = item
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = {
                                        if (idx == 2) createInitialMode = 0
                                        selectedTab = idx
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ViraXElectricBlue,
                                        selectedTextColor = ViraXElectricBlue,
                                        indicatorColor = ViraXPurple.copy(alpha = 0.25f),
                                        unselectedIconColor = ViraXTextSecondary,
                                        unselectedTextColor = ViraXTextSecondary
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        when (val route = subRoute) {
                            is ViraXSubRoute.WatchVideo -> {
                                VideoWatchScreen(
                                    video = route.video,
                                    viewModel = viewModel,
                                    onBack = { subRoute = null },
                                    onSelectVideo = { next -> subRoute = ViraXSubRoute.WatchVideo(next) },
                                    onChannelClick = { chId -> subRoute = ViraXSubRoute.Channel(chId) }
                                )
                            }
                            is ViraXSubRoute.WatchLive -> {
                                LiveWatchScreen(
                                    stream = route.stream,
                                    viewModel = viewModel,
                                    onBack = { subRoute = null }
                                )
                            }
                            is ViraXSubRoute.Channel -> {
                                ChannelDetailScreen(
                                    channelId = route.channelId,
                                    viewModel = viewModel,
                                    onBack = { subRoute = null },
                                    onVideoClick = { v -> subRoute = ViraXSubRoute.WatchVideo(v) }
                                )
                            }
                            is ViraXSubRoute.Studio -> {
                                CreatorStudioScreen(
                                    viewModel = viewModel,
                                    onBack = { subRoute = null },
                                    onVideoClick = { v -> subRoute = ViraXSubRoute.WatchVideo(v) },
                                    onOpenMonetization = { subRoute = ViraXSubRoute.Monetization }
                                )
                            }
                            is ViraXSubRoute.Monetization -> {
                                MonetizationScreen(
                                    viewModel = viewModel,
                                    onBack = { subRoute = null }
                                )
                            }
                            is ViraXSubRoute.Advertiser -> {
                                AdvertiserPanelScreen(
                                    viewModel = viewModel,
                                    onBack = { subRoute = null }
                                )
                            }
                            is ViraXSubRoute.Admin -> {
                                AdminConsoleScreen(
                                    viewModel = viewModel,
                                    onBack = { subRoute = null }
                                )
                            }
                            null -> {
                                when (selectedTab) {
                                    0 -> HomeScreen(
                                        viewModel = viewModel,
                                        onVideoClick = { v -> subRoute = ViraXSubRoute.WatchVideo(v) },
                                        onChannelClick = { chId -> subRoute = ViraXSubRoute.Channel(chId) },
                                        onLiveStreamClick = { s -> subRoute = ViraXSubRoute.WatchLive(s) },
                                        onCreateClick = { createInitialMode = 0; selectedTab = 2 }
                                    )
                                    1 -> ShortsScreen(
                                        viewModel = viewModel,
                                        onChannelClick = { chId -> subRoute = ViraXSubRoute.Channel(chId) },
                                        onCreateShortClick = { createInitialMode = 1; selectedTab = 2 }
                                    )
                                    2 -> CreateScreen(
                                        viewModel = viewModel,
                                        initialMode = createInitialMode,
                                        onPublished = { selectedTab = 0 }
                                    )
                                    3 -> SubscriptionsScreen(
                                        viewModel = viewModel,
                                        onVideoClick = { v -> subRoute = ViraXSubRoute.WatchVideo(v) },
                                        onChannelClick = { chId -> subRoute = ViraXSubRoute.Channel(chId) },
                                        onExploreClick = { selectedTab = 0 }
                                    )
                                    else -> YouProfileScreen(
                                        viewModel = viewModel,
                                        onVideoClick = { v -> subRoute = ViraXSubRoute.WatchVideo(v) },
                                        onOpenChannel = { chId -> subRoute = ViraXSubRoute.Channel(chId) },
                                        onOpenStudio = { subRoute = ViraXSubRoute.Studio },
                                        onOpenMonetization = { subRoute = ViraXSubRoute.Monetization },
                                        onOpenAdvertiser = { subRoute = ViraXSubRoute.Advertiser },
                                        onOpenAdmin = { subRoute = ViraXSubRoute.Admin },
                                        onSignedOut = onSignedOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
