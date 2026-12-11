package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ViraXEmptyState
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
fun AdvertiserPanelScreen(
    viewModel: ViraXViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val advState by viewModel.advertiserProfile.collectAsStateWithLifecycle()
    val campaignsState by viewModel.myCampaigns.collectAsStateWithLifecycle()

    val adv = (advState as? UiState.Success)?.data
    val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()

    var businessName by remember(adv?.businessName) { mutableStateOf(adv?.businessName ?: "") }
    var websiteUrl by remember(adv?.websiteUrl) { mutableStateOf(adv?.websiteUrl ?: "https://") }
    var contactEmail by remember(adv?.contactEmail) { mutableStateOf(adv?.contactEmail ?: "") }

    var campTitle by remember { mutableStateOf("") }
    var creativeUrl by remember { mutableStateOf("https://") }
    var ctaText by remember { mutableStateOf("Shop Now") }
    var targetUrl by remember { mutableStateOf("https://") }
    var placement by remember { mutableStateOf("long_preroll") }
    var targetLang by remember { mutableStateOf("all") }
    var targetCategory by remember { mutableStateOf("all") }
    var budgetText by remember { mutableStateOf("25.00") }

    Column(modifier = Modifier.fillMaxSize().background(ViraXBlack)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("advertiser_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
            }
            Text(strings.advertiserPanel, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
            Spacer(Modifier.padding(20.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Advertiser Business Verification", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        if (adv != null) {
                            Text(
                                "Status: ${adv.verificationStatus.uppercase()} • ${adv.businessName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ViraXElectricBlue
                            )
                        }
                        OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { Text("Official HTTPS Website") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Business Contact Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { viewModel.registerAdvertiser(businessName, websiteUrl, contactEmail) },
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple),
                            modifier = Modifier.fillMaxWidth().testTag("register_advertiser_button")
                        ) {
                            Text(if (adv == null) "Register Advertiser Profile" else "Update Advertiser Profile")
                        }
                    }
                }
            }

            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Create Ad Campaign", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text(
                            "Campaigns go live on ViraX only after admin review & approval. No fake impressions or spend.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXTextSecondary
                        )
                        OutlinedTextField(value = campTitle, onValueChange = { campTitle = it }, label = { Text("Campaign Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = creativeUrl, onValueChange = { creativeUrl = it }, label = { Text("Creative Video HTTPS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ctaText, onValueChange = { ctaText = it }, label = { Text("Call To Action (e.g. Shop Now)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = targetUrl, onValueChange = { targetUrl = it }, label = { Text("Destination HTTPS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = budgetText, onValueChange = { budgetText = it }, label = { Text("Budget USD (min $10)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Text("Ad Placement", style = MaterialTheme.typography.labelMedium, color = ViraXTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("long_preroll" to "Pre-Roll", "long_end" to "End Card", "shorts_feed" to "Shorts Slot").forEach { (key, lbl) ->
                                FilterChip(selected = placement == key, onClick = { placement = key }, label = { Text(lbl) })
                            }
                        }

                        Text("Target Language", style = MaterialTheme.typography.labelMedium, color = ViraXTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all", "en", "hi", "gu").forEach { lang ->
                                FilterChip(selected = targetLang == lang, onClick = { targetLang = lang }, label = { Text(lang.uppercase()) })
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.createAdCampaign(
                                    businessName.ifBlank { adv?.businessName ?: "Advertiser" },
                                    campTitle,
                                    creativeUrl,
                                    ctaText,
                                    targetUrl,
                                    placement,
                                    targetLang,
                                    targetCategory,
                                    budgetText.toDoubleOrNull() ?: 10.0
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXElectricBlue),
                            modifier = Modifier.fillMaxWidth().testTag("create_campaign_button")
                        ) {
                            Text("Submit Campaign for Approval", color = ViraXBlack)
                        }
                    }
                }
            }

            item {
                Text("Your Campaigns (${campaigns.size})", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
            }
            if (campaigns.isEmpty()) {
                item {
                    ViraXEmptyState(
                        title = "No ad campaigns yet",
                        body = "Create an ad campaign above to submit it for ViraX review."
                    )
                }
            } else {
                items(campaigns, key = { it.id }) { c ->
                    Surface(
                        color = ViraXSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(c.title, style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                            Text(
                                "Status: ${c.approvalStatus.uppercase()} • Placement: ${c.placement}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (c.approvalStatus == "approved") ViraXSuccess else ViraXWarning
                            )
                            Text(
                                "Budget: $%.2f • Spend: $%.2f • Impressions: %d • Clicks: %d".format(c.budgetUsd, c.spendUsd, c.impressions, c.clicks),
                                style = MaterialTheme.typography.labelSmall,
                                color = ViraXTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminConsoleScreen(
    viewModel: ViraXViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val apps by viewModel.adminApplications.collectAsStateWithLifecycle()
    val campaigns by viewModel.adminCampaigns.collectAsStateWithLifecycle()
    val reports by viewModel.adminReports.collectAsStateWithLifecycle()
    val auditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Monetization, 1=Campaigns, 2=Reports, 3=Audit
    var adminNote by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(ViraXBlack)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
            }
            Text(strings.adminDashboard, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
            Spacer(Modifier.padding(20.dp))
        }

        if (!isAdmin) {
            ViraXEmptyState(
                title = "Admin Authorization Required",
                body = "Access restricted to verified ViraX administrator accounts."
            )
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Apps", 1 to "Ads", 2 to "Reports", 3 to "Audit").forEach { (idx, lbl) ->
                FilterChip(selected = selectedTab == idx, onClick = { selectedTab = idx }, label = { Text(lbl) })
            }
        }

        OutlinedTextField(
            value = adminNote,
            onValueChange = { adminNote = it },
            label = { Text("Review Reason / Resolution Note (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (apps.isEmpty()) {
                        item { Text("No monetization applications yet.", color = ViraXTextSecondary) }
                    } else {
                        items(apps, key = { it.id }) { app ->
                            Surface(
                                color = ViraXSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ViraXOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${app.payeeLegalName.ifBlank { app.channelId }} (${app.reviewStatus})", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                    Text(
                                        "Under18: ${app.under18Flag} • Guardian: ${app.guardianName ?: "N/A"} • KYC: ${app.kycProviderStatus}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ViraXTextSecondary
                                    )
                                    if (!app.appealText.isNullOrBlank()) {
                                        Text("Appeal: ${app.appealText}", style = MaterialTheme.typography.labelSmall, color = ViraXElectricBlue)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.adminReviewMonetization(app.channelId, "approved", adminNote.ifBlank { null }) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ViraXSuccess)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { viewModel.adminReviewMonetization(app.channelId, "rejected", adminNote.ifBlank { "Policy review failed" }) }
                                        ) { Text("Reject", color = ViraXError) }
                                        OutlinedButton(
                                            onClick = { viewModel.adminReviewMonetization(app.channelId, "suspended", adminNote.ifBlank { "Suspended pending audit" }) }
                                        ) { Text("Suspend", color = ViraXWarning) }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (campaigns.isEmpty()) {
                        item { Text("No ad campaigns submitted yet.", color = ViraXTextSecondary) }
                    } else {
                        items(campaigns, key = { it.id }) { c ->
                            Surface(
                                color = ViraXSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ViraXOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${c.title} • ${c.businessName}", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                    Text("Status: ${c.approvalStatus} • Budget: $%.2f • ${c.placement}".format(c.budgetUsd), style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.adminReviewCampaign(c.id, "approved") },
                                            colors = ButtonDefaults.buttonColors(containerColor = ViraXSuccess)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { viewModel.adminReviewCampaign(c.id, "rejected") }
                                        ) { Text("Reject", color = ViraXError) }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (reports.isEmpty()) {
                        item { Text("No user reports submitted yet.", color = ViraXTextSecondary) }
                    } else {
                        items(reports, key = { it.id }) { r ->
                            Surface(
                                color = ViraXSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ViraXOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${r.targetType.uppercase()} (${r.targetId.take(10)}) • ${r.status}", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                    Text("${r.reason}: ${r.details ?: ""}", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.adminResolveReport(r.id, "resolved", adminNote.ifBlank { "Action taken" }) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple)
                                        ) { Text("Resolve") }
                                        OutlinedButton(
                                            onClick = { viewModel.adminResolveReport(r.id, "dismissed", adminNote.ifBlank { "No policy violation" }) }
                                        ) { Text("Dismiss") }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (auditLogs.isEmpty()) {
                        item { Text("No admin audit logs recorded yet.", color = ViraXTextSecondary) }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Surface(
                                color = ViraXSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.action} • ${log.targetType}:${log.targetId.take(12)}", style = MaterialTheme.typography.titleMedium, color = ViraXElectricBlue)
                                    Text("${log.actorEmail} — ${log.details}", style = MaterialTheme.typography.labelSmall, color = ViraXTextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
