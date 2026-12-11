package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Channel
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
import com.example.ui.components.MeeshoProductCard
import com.example.ui.components.ViraXLoadingView
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXLiveRed
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSuccess
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel
import kotlinx.coroutines.delay

@Composable
fun CreateScreen(
    viewModel: ViraXViewModel,
    initialMode: Int = 0, // 0=Video, 1=Short, 2=Go Live, 3=Community
    onPublished: () -> Unit
) {
    val strings = LocalAppStrings.current
    val channelState by viewModel.myChannel.collectAsStateWithLifecycle()

    var mode by remember { mutableIntStateOf(initialMode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViraXBlack)
    ) {
        Text(
            text = strings.navCreate,
            style = MaterialTheme.typography.headlineSmall,
            color = ViraXTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        when (val chState = channelState) {
            is UiState.Loading -> ViraXLoadingView("Checking channel...")
            is UiState.Error -> CreateChannelCard(viewModel)
            is UiState.Success -> {
                val channel = chState.data
                if (channel == null) {
                    CreateChannelCard(viewModel)
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            listOf(
                                0 to strings.uploadVideo,
                                1 to strings.uploadShort,
                                2 to strings.goLive,
                                3 to strings.communityPost
                            )
                        ) { (idx, label) ->
                            FilterChip(
                                selected = mode == idx,
                                onClick = { mode = idx },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    when (mode) {
                        0, 1 -> VideoUploadForm(
                            channel = channel,
                            isShort = mode == 1,
                            viewModel = viewModel,
                            onPublished = onPublished
                        )
                        2 -> GoLiveStudio(channel = channel, viewModel = viewModel)
                        3 -> CommunityPostComposer(channel = channel, viewModel = viewModel, onPublished = onPublished)
                    }
                }
            }
        }
    }
}

@Composable
fun CreateChannelCard(viewModel: ViraXViewModel) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(
                color = ViraXSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ViraXPurple.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.createChannel, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
                    Text(
                        "Every new ViraX channel starts cleanly with 0 subscribers, 0 views, 0 videos, and ₹0 earnings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ViraXTextSecondary
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Channel Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_channel_name")
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("Unique @handle") },
                        placeholder = { Text("@yourhandle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_channel_handle")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("About your channel") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.saveChannel(
                                name = name,
                                handle = handle,
                                description = description,
                                avatarUrl = null,
                                bannerUrl = null,
                                notificationsEnabled = true,
                                publicFlag = true
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_channel_submit"),
                        colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
                    ) {
                        Text(strings.createChannel)
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoUploadForm(
    channel: Channel,
    isShort: Boolean,
    viewModel: ViraXViewModel,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var remoteStreamUrl by remember { mutableStateOf("") }
    var thumbnailUri by remember { mutableStateOf<Uri?>(null) }
    var durationMs by remember { mutableLongStateOf(0L) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var tagsRaw by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tech") }
    var language by remember { mutableStateOf("en") }
    var visibility by remember { mutableStateOf("public") }
    var authorizedViewersRaw by remember { mutableStateOf("") }
    var captionsText by remember { mutableStateOf("") }
    var captionsEnabled by remember { mutableStateOf(false) }
    var commentsEnabled by remember { mutableStateOf(true) }
    var ageRestricted by remember { mutableStateOf(false) }
    var soundTitle by remember { mutableStateOf("") }
    var scheduledAt by remember { mutableStateOf("") }

    // Optional Meesho Shopping Product Section
    var attachProduct by remember { mutableStateOf(false) }
    var productUrl by remember { mutableStateOf("") }
    var productName by remember { mutableStateOf("") }
    var productPrice by remember { mutableStateOf("") }
    var productDesc by remember { mutableStateOf("") }
    var productImageUri by remember { mutableStateOf<Uri?>(null) }

    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                retriever.release()
            }
        }
    }

    val thumbPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) thumbnailUri = uri
    }

    val productImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) productImageUri = uri
    }

    val effectiveUrl = remoteStreamUrl.trim().ifEmpty { selectedVideoUri?.toString().orEmpty() }
    val processingStatus = if (remoteStreamUrl.trim().startsWith("https://")) "ready" else "local_media_only"

    LaunchedEffect(isUploading) {
        if (isUploading) {
            uploadProgress = 0.25f
            delay(350)
            uploadProgress = 0.7f
            delay(350)
            uploadProgress = 1f
            viewModel.publishVideo(
                channel = channel,
                title = title,
                description = description,
                videoUrl = effectiveUrl,
                thumbnailUrl = thumbnailUri?.toString(),
                shortForm = isShort,
                category = category,
                language = language,
                visibility = visibility,
                authorizedViewerIds = authorizedViewersRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                hashtags = hashtagsRaw.split(" ").map { it.trim() }.filter { it.startsWith("#") },
                captionsText = captionsText,
                captionsEnabled = captionsEnabled,
                commentsEnabled = commentsEnabled,
                ageRestricted = ageRestricted,
                soundTitle = soundTitle.takeIf { isShort && it.isNotBlank() },
                durationMs = durationMs,
                processingStatus = processingStatus,
                scheduledPublishAt = scheduledAt.takeIf { it.isNotBlank() },
                productUrl = productUrl.takeIf { attachProduct },
                productName = productName.takeIf { attachProduct },
                productPriceText = productPrice.takeIf { attachProduct },
                productImageUrl = productImageUri?.toString(),
                productDescription = productDesc.takeIf { attachProduct },
                onPublished = {
                    isUploading = false
                    onPublished()
                }
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(color = ViraXSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, ViraXOutline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isShort) "Select Vertical Short Media" else "Select Video & Stream Source",
                        style = MaterialTheme.typography.titleMedium,
                        color = ViraXTextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (selectedVideoUri != null) "Change File" else "Pick Video")
                        }
                        OutlinedButton(
                            onClick = { thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (thumbnailUri != null) "Thumb Set" else "Thumbnail")
                        }
                    }
                    if (selectedVideoUri != null) {
                        Text(
                            "Device media selected • Duration: ${formatDurationMs(durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ViraXSuccess
                        )
                    }
                    OutlinedTextField(
                        value = remoteStreamUrl,
                        onValueChange = { remoteStreamUrl = it },
                        label = { Text("Cloud HTTPS / HLS Stream URL (optional for cross-device)") },
                        placeholder = { Text("https://.../stream.m3u8 or .mp4") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (selectedVideoUri != null && remoteStreamUrl.isBlank()) {
                        Text(
                            "Note: Connect Firebase Storage / Cloud CDN in Firebase Console for cross-device binary hosting. Local device URI plays on this device.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ViraXTextSecondary
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Video Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("upload_title_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tagsRaw,
                    onValueChange = { tagsRaw = it },
                    label = { Text("Tags (comma separated)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hashtagsRaw,
                    onValueChange = { hashtagsRaw = it },
                    label = { Text("Hashtags (#tech #virax)") },
                    modifier = Modifier.weight(1f)
                )
            }
            if (isShort) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = soundTitle,
                    onValueChange = { soundTitle = it },
                    label = { Text("Sound / Audio Credit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Text("Category & Language", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Tech", "Shopping", "Gaming", "Music", "Education", "Vlog", "Comedy")) { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("en" to "English", "hi" to "Hindi", "gu" to "Gujarati", "other" to "Other")) { (code, lbl) ->
                    FilterChip(selected = language == code, onClick = { language = code }, label = { Text(lbl) })
                }
            }
        }

        item {
            Text("Server-Enforced Privacy", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("public", "unlisted", "private").forEach { vis ->
                    FilterChip(
                        selected = visibility == vis,
                        onClick = { visibility = vis },
                        label = { Text(vis.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            if (visibility == "private") {
                OutlinedTextField(
                    value = authorizedViewersRaw,
                    onValueChange = { authorizedViewersRaw = it },
                    label = { Text("Authorized Viewer User IDs (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = captionsText,
                onValueChange = { captionsText = it },
                label = { Text("Subtitles / Captions text") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = scheduledAt,
                onValueChange = { scheduledAt = it },
                label = { Text("Schedule Publish (optional ISO date)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Captions by Default", color = ViraXTextPrimary)
                Switch(checked = captionsEnabled, onCheckedChange = { captionsEnabled = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Allow Comments", color = ViraXTextPrimary)
                Switch(checked = commentsEnabled, onCheckedChange = { commentsEnabled = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("18+ Age Restricted Audience", color = ViraXTextPrimary)
                Switch(checked = ageRestricted, onCheckedChange = { ageRestricted = it })
            }
        }

        // Meesho Product / Shopping Link Section
        item {
            Surface(color = ViraXSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, ViraXPurple.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = ViraXElectricBlue)
                            Text("Add Meesho Shopping Link", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        }
                        Switch(checked = attachProduct, onCheckedChange = { attachProduct = it })
                    }
                    if (attachProduct) {
                        OutlinedTextField(
                            value = productUrl,
                            onValueChange = { productUrl = it },
                            label = { Text("Meesho Product or Tracked Affiliate URL *") },
                            placeholder = { Text("https://www.meesho.com/...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            label = { Text("Product Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = productPrice,
                            onValueChange = { productPrice = it },
                            label = { Text("Creator-Entered Price (e.g. ₹499)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = productDesc,
                            onValueChange = { productDesc = it },
                            label = { Text("Short Product Description") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(onClick = { productImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text(if (productImageUri != null) "Product Image Attached" else "Attach Promotional Image")
                        }
                        if (productUrl.isNotBlank() && productName.isNotBlank()) {
                            Text("Live Product Card Preview", style = MaterialTheme.typography.labelSmall, color = ViraXElectricBlue)
                            MeeshoProductCard(
                                video = Video(
                                    productSource = "meesho",
                                    productUrl = productUrl,
                                    productName = productName,
                                    productPriceText = productPrice.takeIf { it.isNotBlank() },
                                    productImageUrl = productImageUri?.toString(),
                                    productDescription = productDesc.takeIf { it.isNotBlank() },
                                    productPriceVerified = false
                                ),
                                onShopClick = {}
                            )
                        }
                    }
                }
            }
        }

        item {
            if (isUploading) {
                LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth(), color = ViraXElectricBlue)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { isUploading = false; uploadProgress = 0f }, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel Upload")
                }
            } else {
                Button(
                    onClick = { isUploading = true },
                    enabled = effectiveUrl.isNotBlank() && title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_video_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (isShort) "Publish Short" else "Publish Video")
                }
            }
        }
    }
}

@Composable
private fun GoLiveStudio(channel: Channel, viewModel: ViraXViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val liveChat by viewModel.activeLiveChat.collectAsStateWithLifecycle()

    var hasCamAndMic by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        hasCamAndMic = (map[Manifest.permission.CAMERA] == true) && (map[Manifest.permission.RECORD_AUDIO] == true)
    }

    var useFrontCamera by remember { mutableStateOf(true) }
    var streamTitle by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var activeStreamId by remember { mutableStateOf<String?>(null) }
    var chatInput by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            if (!hasCamAndMic) {
                Surface(color = ViraXSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, ViraXOutline)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = ViraXElectricBlue, modifier = Modifier.size(32.dp))
                        Text("Camera & Microphone Permission Required", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text("Grant camera and mic access to preview your live video broadcast.", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                        Button(onClick = {
                            permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                        }) {
                            Text("Grant Camera & Mic")
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ViraXSurfaceElevated)
                ) {
                    AndroidView(
                        factory = { ctx -> PreviewView(ctx) },
                        update = { previewView ->
                            val future = ProcessCameraProvider.getInstance(context)
                            future.addListener({
                                runCatching {
                                    val provider = future.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                                    provider.unbindAll()
                                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                                }
                            }, ContextCompat.getMainExecutor(context))
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    ) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch Camera", tint = ViraXTextPrimary)
                    }
                    if (activeStreamId != null) {
                        Surface(
                            color = ViraXLiveRed,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                        ) {
                            Text("LIVE", style = MaterialTheme.typography.labelSmall, color = ViraXTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }

        if (activeStreamId == null) {
            item {
                OutlinedTextField(
                    value = streamTitle,
                    onValueChange = { streamTitle = it },
                    label = { Text("Live Stream Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("HLS / RTMP Playback URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.startLiveStream(channel, streamTitle, streamUrl.takeIf { it.isNotBlank() }) { id ->
                            activeStreamId = id
                        }
                    },
                    enabled = streamTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ViraXLiveRed)
                ) {
                    Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Start Live Stream")
                }
            }
        } else {
            item {
                Button(
                    onClick = {
                        viewModel.endLiveStream(activeStreamId!!)
                        activeStreamId = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ViraXSurfaceElevated)
                ) {
                    Text("End Live Stream")
                }
                Spacer(Modifier.height(8.dp))
                Text("Live Chat (${liveChat.size})", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Send message...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(onClick = {
                        if (chatInput.isNotBlank()) {
                            viewModel.sendLiveChat(activeStreamId!!, chatInput)
                            chatInput = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ViraXElectricBlue)
                    }
                }
            }
            items(liveChat, key = { it.id }) { msg ->
                Surface(color = ViraXSurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("${msg.authorName}: ${msg.message}", style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary, modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}

@Composable
private fun CommunityPostComposer(channel: Channel, viewModel: ViraXViewModel, onPublished: () -> Unit) {
    var postType by remember { mutableStateOf("text") }
    var text by remember { mutableStateOf("") }
    var option1 by remember { mutableStateOf("") }
    var option2 by remember { mutableStateOf("") }
    var option3 by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("text" to "Text", "image" to "Image", "poll" to "Poll").forEach { (type, lbl) ->
                    FilterChip(selected = postType == type, onClick = { postType = type }, label = { Text(lbl) })
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Share an update with your subscribers") },
                modifier = Modifier.fillMaxWidth()
            )
            if (postType == "image") {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(if (imageUri != null) "Image Selected" else "Select Image")
                }
            }
            if (postType == "poll") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = option1, onValueChange = { option1 = it }, label = { Text("Poll Option 1") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = option2, onValueChange = { option2 = it }, label = { Text("Poll Option 2") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = option3, onValueChange = { option3 = it }, label = { Text("Poll Option 3 (optional)") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    viewModel.createCommunityPost(
                        channel = channel,
                        type = postType,
                        text = text,
                        imageUrl = imageUri?.toString(),
                        pollOptions = listOf(option1, option2, option3)
                    )
                    onPublished()
                },
                enabled = text.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
            ) {
                Text("Publish Community Post")
            }
        }
    }
}
