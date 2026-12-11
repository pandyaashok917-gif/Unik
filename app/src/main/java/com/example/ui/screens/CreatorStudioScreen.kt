package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.Video
import com.example.i18n.LocalAppStrings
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
import com.example.ui.theme.ViraXWarning
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@Composable
fun CreatorStudioScreen(
    viewModel: ViraXViewModel,
    onBack: () -> Unit,
    onVideoClick: (Video) -> Unit,
    onOpenMonetization: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val channelState by viewModel.myChannel.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideos.collectAsStateWithLifecycle()
    val ledgerState by viewModel.revenueLedger.collectAsStateWithLifecycle()
    val shoppingState by viewModel.shoppingEvents.collectAsStateWithLifecycle()

    val channel = (channelState as? UiState.Success)?.data
    val myVideos = (myVideosState as? UiState.Success)?.data.orEmpty()
    val ledger = (ledgerState as? UiState.Success)?.data.orEmpty()
    val shoppingEvents = (shoppingState as? UiState.Success)?.data.orEmpty()

    var editingVideo by remember { mutableStateOf<Video?>(null) }

    val categories = listOf(
        "video_ads" to "Video Ads",
        "shorts_ads" to "Shorts Ads",
        "shopping_commission" to "Shopping Commissions",
        "direct_campaign" to "Direct Campaigns"
    )

    val totalFinalizedUsd = ledger.sumOf { it.finalizedUsd }
    val totalEstimatedUsd = ledger.sumOf { it.estimatedUsd }
    val verifiedShoppingCommissionUsd = shoppingEvents.filter { it.attributionVerified }.sumOf { it.commissionUsd }
    val clickedCount = shoppingEvents.count { it.orderState == "clicked" }
    val confirmedOrders = shoppingEvents.count { it.orderState == "confirmed" || it.orderState == "paid" }
    val returnedOrCancelled = shoppingEvents.count { it.orderState == "returned" || it.orderState == "cancelled" }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
            }
            Text(strings.creatorStudio, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
            IconButton(onClick = onOpenMonetization) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = strings.monetization, tint = ViraXSuccess)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Genuine Channel KPI Grid
            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = channel?.name ?: "No Channel Created Yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = ViraXTextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StudioStatTile("Subscribers", formatCount(channel?.subscriberCount ?: 0L), Modifier.weight(1f))
                            StudioStatTile("Total Views", formatCount(channel?.totalViews ?: 0L), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StudioStatTile("Watch Hours", "%.1f".format(channel?.qualifiedWatchHours ?: 0.0), Modifier.weight(1f))
                            StudioStatTile("Shorts Views", formatCount(channel?.qualifiedShortsViews ?: 0L), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StudioStatTile("Videos", "${channel?.videoCount ?: 0L}", Modifier.weight(1f))
                            StudioStatTile(
                                "Finalized",
                                "₹%.2f".format((totalFinalizedUsd + verifiedShoppingCommissionUsd) * 84.5),
                                Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = onOpenMonetization,
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_monetization_button")
                        ) {
                            Text("${strings.monetization} & ${strings.payouts}")
                        }
                    }
                }
            }

            // 4-Category Accounting Ledger
            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4-Category Revenue Accounting", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text(
                            "Estimated USD: $%.2f • Finalized USD: $%.2f".format(totalEstimatedUsd, totalFinalizedUsd),
                            style = MaterialTheme.typography.labelMedium,
                            color = ViraXElectricBlue
                        )
                        categories.forEach { (catKey, label) ->
                            val entries = ledger.filter { it.category == catKey }
                            val est = entries.sumOf { it.estimatedUsd }
                            val fin = entries.sumOf { it.finalizedUsd }
                            val inv = entries.sumOf { it.invalidatedUsd }
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(label, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                        Text(
                                            "Est: $%.2f • Invalidated: $%.2f".format(est, inv),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ViraXTextSecondary
                                        )
                                    }
                                    Text(
                                        "$%.2f".format(fin),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ViraXSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Meesho Shopping Earnings Dashboard
            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXPurple.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = ViraXPurple)
                            Text(strings.shoppingDashboard, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        }
                        Text(
                            "Meesho link clicks do NOT count as purchases or revenue until confirmed by verified Meesho partner attribution.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXWarning
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StudioStatTile("Link Clicks", "$clickedCount", Modifier.weight(1f))
                            StudioStatTile("Confirmed", "$confirmedOrders", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StudioStatTile("Cancelled/Ret.", "$returnedOrCancelled", Modifier.weight(1f))
                            StudioStatTile("Verified Comm.", "$%.2f".format(verifiedShoppingCommissionUsd), Modifier.weight(1f))
                        }
                        if (shoppingEvents.isNotEmpty()) {
                            shoppingEvents.take(5).forEach { ev ->
                                Surface(
                                    color = ViraXSurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ev.productName, style = MaterialTheme.typography.bodyMedium, color = ViraXTextPrimary)
                                            Text(
                                                "State: ${ev.orderState} • Verified: ${ev.attributionVerified}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ViraXTextSecondary
                                            )
                                        }
                                        Text("$%.2f".format(ev.commissionUsd), color = ViraXElectricBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Uploaded Videos Content Manager
            item {
                Text("Your Videos (${myVideos.size})", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            }

            if (myVideos.isEmpty()) {
                item {
                    ViraXEmptyState(
                        title = "No uploaded videos",
                        body = "Videos you publish (Public, Private, or Unlisted) appear here for analytics and editing."
                    )
                }
            } else {
                items(myVideos, key = { it.id }) { vid ->
                    Surface(
                        color = ViraXSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ViraXOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVideoClick(vid) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(vid.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                Text(
                                    "${vid.visibility.uppercase()} • ${if (vid.shortForm) "Short" else "Video"} • ${vid.viewCount} views • ${vid.likeCount} likes",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ViraXTextSecondary
                                )
                                Text(
                                    "Processing: ${vid.processingStatus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ViraXTextMuted
                                )
                            }
                            IconButton(onClick = { editingVideo = vid }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit video", tint = ViraXElectricBlue)
                            }
                            IconButton(onClick = { viewModel.deleteVideo(vid.id, vid.channelId) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete video", tint = ViraXError)
                            }
                        }
                    }
                }
            }
        }
    }

    editingVideo?.let { vid ->
        EditVideoMetadataDialog(
            video = vid,
            onDismiss = { editingVideo = null },
            onSave = { title, desc, visibility, pUrl, pName, pPrice ->
                viewModel.updateVideoMetadata(vid.id, title, desc, visibility, pUrl, pName, pPrice)
                editingVideo = null
            }
        )
    }
}

@Composable
private fun StudioStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = ViraXSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ViraXTextSecondary)
            Text(value, style = MaterialTheme.typography.titleLarge, color = ViraXElectricBlue)
        }
    }
}

@Composable
private fun EditVideoMetadataDialog(
    video: Video,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String?, String?) -> Unit
) {
    var title by remember { mutableStateOf(video.title) }
    var desc by remember { mutableStateOf(video.description) }
    var visibility by remember { mutableStateOf(video.visibility) }
    var pUrl by remember { mutableStateOf(video.productUrl ?: "") }
    var pName by remember { mutableStateOf(video.productName ?: "") }
    var pPrice by remember { mutableStateOf(video.productPriceText ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ViraXSurface,
        title = { Text("Edit Video Details", color = ViraXTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                Text("Visibility", style = MaterialTheme.typography.labelMedium, color = ViraXTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("public", "unlisted", "private").forEach { v ->
                        FilterChip(
                            selected = visibility == v,
                            onClick = { visibility = v },
                            label = { Text(v.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                OutlinedTextField(value = pUrl, onValueChange = { pUrl = it }, label = { Text("Meesho Product URL (optional)") })
                OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text("Product Name") })
                OutlinedTextField(value = pPrice, onValueChange = { pPrice = it }, label = { Text("Product Price (₹)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    title,
                    desc,
                    visibility,
                    pUrl.takeIf { it.isNotBlank() },
                    pName.takeIf { it.isNotBlank() },
                    pPrice.takeIf { it.isNotBlank() }
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
