package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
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
import com.example.ui.theme.ViraXWarning

@Composable
fun ViraXBrandLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.virax_app_icon_1796968160494),
            contentDescription = "ViraX",
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Text(
            text = "ViraX",
            style = MaterialTheme.typography.titleLarge,
            color = ViraXTextPrimary
        )
    }
}

@Composable
fun ViraXLoadingView(message: String = "Loading from ViraX...") {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = ViraXElectricBlue)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
        }
    }
}

@Composable
fun ViraXErrorView(message: String, onRetry: (() -> Unit)? = null) {
    val strings = LocalAppStrings.current
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Surface(
            color = ViraXSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ViraXError.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ViraXError, modifier = Modifier.size(36.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary)
                if (onRetry != null) {
                    Button(onClick = onRetry) { Text(strings.retry) }
                }
            }
        }
    }
}

@Composable
fun ViraXEmptyState(title: String, body: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_virax_empty_state_1796968158591),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(220.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp))
        )
        Text(title, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun VideoFeedCard(
    video: Video,
    onClick: () -> Unit,
    onChannelClick: () -> Unit,
    onWatchLaterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("video_card_${video.id}"),
        color = ViraXSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ViraXOutline.copy(alpha = 0.7f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ViraXSurfaceElevated)
            ) {
                if (!video.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_virax_channel_default_1796968157965),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.Center)
                            .background(ViraXBlack.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ViraXElectricBlue)
                    }
                }

                // Duration & Product badges
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!video.productUrl.isNullOrBlank()) {
                        Surface(
                            color = ViraXPurple.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = ViraXTextPrimary, modifier = Modifier.size(12.dp))
                                Text("Meesho", style = MaterialTheme.typography.labelSmall, color = ViraXTextPrimary)
                            }
                        }
                    }
                    Surface(
                        color = ViraXBlack.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = formatDurationMs(video.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = ViraXTextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(ViraXPurple, ViraXElectricBlue))
                        )
                        .clickable(onClick = onChannelClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = video.channelName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = ViraXBlack,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ViraXTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.channelName} • ${formatCount(video.viewCount)} views • ${video.category}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ViraXTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onWatchLaterClick) {
                    Icon(Icons.Rounded.BookmarkBorder, contentDescription = "Save to Watch Later", tint = ViraXTextSecondary)
                }
            }
        }
    }
}

@Composable
fun MeeshoProductCard(
    video: Video,
    onShopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val productUrl = video.productUrl ?: return
    val productName = video.productName ?: return
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ViraXSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ViraXPurple.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!video.productImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = video.productImageUrl,
                        contentDescription = productName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(ViraXPurple.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = ViraXPurple)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Meesho", style = MaterialTheme.typography.labelSmall, color = ViraXElectricBlue)
                        if (video.productPriceVerified) {
                            Icon(Icons.Rounded.Verified, contentDescription = "Verified feed price", tint = ViraXSuccess, modifier = Modifier.size(14.dp))
                        } else {
                            Text("• Creator-entered", style = MaterialTheme.typography.labelSmall, color = ViraXWarning)
                        }
                    }
                    Text(productName, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary, maxLines = 2)
                    if (!video.productPriceText.isNullOrBlank()) {
                        Text(video.productPriceText, style = MaterialTheme.typography.labelLarge, color = ViraXSuccess)
                    }
                    if (!video.productDescription.isNullOrBlank()) {
                        Text(video.productDescription, style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary, maxLines = 2)
                    }
                }
            }

            Text(
                text = "External Meesho link • Attribution pending official Meesho partner webhook",
                style = MaterialTheme.typography.labelSmall,
                color = ViraXTextMuted
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onShopClick()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(productUrl)))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, ViraXOutline)
                ) {
                    Text(strings.viewProduct, color = ViraXTextPrimary)
                }
                Button(
                    onClick = {
                        onShopClick()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(productUrl)))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
                ) {
                    Text(strings.shopNow)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun ReportContentDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf(
        "Spam or misleading",
        "Copyright infringement",
        "Harassment or abuse",
        "Invalid traffic / fake engagement",
        "Harmful or unsafe content"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ViraXSurface,
        title = { Text("Report $targetLabel", color = ViraXTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { r ->
                    Surface(
                        color = if (selectedReason == r) ViraXPurple.copy(alpha = 0.25f) else ViraXSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = r }
                    ) {
                        Text(r, modifier = Modifier.padding(10.dp), color = ViraXTextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Additional details") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedReason, details); onDismiss() }) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

fun formatCount(count: Long): String = when {
    count >= 1_000_000L -> "%.1fM".format(count / 1_000_000.0)
    count >= 1_000L -> "%.1fK".format(count / 1_000.0)
    else -> count.toString()
}
