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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.ViraXBlack
import com.example.ui.theme.ViraXElectricBlue
import com.example.ui.theme.ViraXError
import com.example.ui.theme.ViraXOutline
import com.example.ui.theme.ViraXPurple
import com.example.ui.theme.ViraXSuccess
import com.example.ui.theme.ViraXSurface
import com.example.ui.theme.ViraXSurfaceElevated
import com.example.ui.theme.ViraXTextPrimary
import com.example.ui.theme.ViraXTextSecondary
import com.example.ui.theme.ViraXWarning
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.ViraXViewModel

@Composable
fun MonetizationScreen(
    viewModel: ViraXViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val channelState by viewModel.myChannel.collectAsStateWithLifecycle()
    val appState by viewModel.monetizationApp.collectAsStateWithLifecycle()
    val ledgerState by viewModel.revenueLedger.collectAsStateWithLifecycle()
    val shoppingState by viewModel.shoppingEvents.collectAsStateWithLifecycle()
    val payoutsState by viewModel.myPayouts.collectAsStateWithLifecycle()

    val channel = (channelState as? UiState.Success)?.data
    val app = (appState as? UiState.Success)?.data
    val ledger = (ledgerState as? UiState.Success)?.data.orEmpty()
    val shopping = (shoppingState as? UiState.Success)?.data.orEmpty()
    val payouts = (payoutsState as? UiState.Success)?.data.orEmpty()

    val elig = viewModel.calculateEligibility(channel)

    val finalizedUsd = ledger.sumOf { it.creatorShareUsd } +
        shopping.filter { it.attributionVerified }.sumOf { it.commissionUsd }
    val alreadyRequestedUsd = payouts.filter { it.status != "rejected" && it.status != "failed" }.sumOf { it.amountUsd }
    val availableUsd = (finalizedUsd - alreadyRequestedUsd).coerceAtLeast(0.0)

    var legalName by remember(app?.payeeLegalName) { mutableStateOf(app?.payeeLegalName ?: "") }
    var country by remember(app?.country) { mutableStateOf(app?.country?.ifBlank { "IN" } ?: "IN") }
    var address by remember(app?.address) { mutableStateOf(app?.address ?: "") }
    var birthDate by remember(app?.birthDateIso) { mutableStateOf(app?.birthDateIso ?: "") }
    var under18 by remember(app?.under18Flag) { mutableStateOf(app?.under18Flag ?: false) }
    var guardianName by remember(app?.guardianName) { mutableStateOf(app?.guardianName ?: "") }
    var guardianRel by remember(app?.guardianRelationship) { mutableStateOf(app?.guardianRelationship ?: "") }
    var bankLast4 by remember(app?.bankAccountLast4) { mutableStateOf(app?.bankAccountLast4 ?: "") }
    var ifsc by remember(app?.ifscOrRouting) { mutableStateOf(app?.ifscOrRouting ?: "") }
    var panMasked by remember(app?.panOrTaxIdMasked) { mutableStateOf(app?.panOrTaxIdMasked ?: "") }
    var appealText by remember { mutableStateOf("") }
    var payoutAmountText by remember { mutableStateOf("100.00") }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("monetization_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ViraXTextPrimary)
            }
            Text(strings.monetization, style = MaterialTheme.typography.titleLarge, color = ViraXTextPrimary)
            Spacer(Modifier.padding(20.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Eligibility Progress
            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (elig.eligible) ViraXSuccess else ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ViraX Partner Eligibility", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text(
                            if (elig.eligible) "Eligible to apply! Complete the 3 steps below."
                            else "Meet Option A OR Option B with genuine activity to unlock monetization.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (elig.eligible) ViraXSuccess else ViraXTextSecondary
                        )

                        Text("Option A: ${elig.subscribers} / 500 Subscribers", style = MaterialTheme.typography.labelMedium, color = ViraXTextPrimary)
                        LinearProgressIndicator(
                            progress = { (elig.subscribers / 500f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = ViraXElectricBlue
                        )

                        Text("Option A: ${"%.1f".format(elig.watchHours)} / 1,000 Watch Hours", style = MaterialTheme.typography.labelMedium, color = ViraXTextPrimary)
                        LinearProgressIndicator(
                            progress = { (elig.watchHours.toFloat() / 1000f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = ViraXPurple
                        )

                        Text("Option B: ${elig.shortsViews} / 50,000 Qualified Shorts Views", style = MaterialTheme.typography.labelMedium, color = ViraXTextPrimary)
                        LinearProgressIndicator(
                            progress = { (elig.shortsViews / 50_000f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = ViraXSuccess
                        )
                    }
                }
            }

            // Step 1: Terms & Conditions
            item {
                val termsAccepted = app?.termsAccepted == true
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (termsAccepted) ViraXSuccess else ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (termsAccepted) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (termsAccepted) ViraXSuccess else ViraXPurple
                            )
                            Text("Step 1: Monetization Terms (v1.0-2026)", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        }
                        Text(
                            "• Authentic views & engagement only (no self-clicking or bot traffic).\n" +
                                "• Default ads on monetized long videos: pre-roll & end placement (no mid-roll by default).\n" +
                                "• Shorts feed ad revenue share & verified Meesho affiliate attribution.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXTextSecondary
                        )
                        Button(
                            onClick = { viewModel.acceptMonetizationTerms() },
                            enabled = !termsAccepted,
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("monetization_accept_terms")
                        ) {
                            Text(if (termsAccepted) "Terms Accepted ✓" else "Accept Terms & Continue")
                        }
                    }
                }
            }

            // Step 2: Payment Profile, KYC & Age Rules
            item {
                val termsAccepted = app?.termsAccepted == true
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Step 2: Payment Profile & KYC", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Surface(
                            color = ViraXSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ViraXWarning.copy(alpha = 0.45f))
                        ) {
                            Text(
                                "Security Policy: NEVER enter your Google password, bank login password, bank OTP, or Aadhaar OTP. Only masked tax ID and last 4 account digits are collected.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ViraXWarning,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        OutlinedTextField(value = legalName, onValueChange = { legalName = it }, label = { Text("Legal Payee Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country (e.g. IN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Legal Address") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Creator is under 18 years old", color = ViraXTextPrimary)
                            Switch(checked = under18, onCheckedChange = { under18 = it })
                        }

                        if (under18) {
                            Surface(
                                color = ViraXPurple.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Under-18 Rule: Requires a verified legal guardian's KYC & payment details. Older siblings are NOT automatically legal guardians unless legally authorized.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ViraXElectricBlue,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("Legal Guardian Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = guardianRel, onValueChange = { guardianRel = it }, label = { Text("Relationship (Parent / Court-Appointed Guardian)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }

                        OutlinedTextField(value = bankLast4, onValueChange = { bankLast4 = it.take(4) }, label = { Text("Bank Account Last 4 Digits Only") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ifsc, onValueChange = { ifsc = it }, label = { Text("IFSC / Routing Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = panMasked, onValueChange = { panMasked = it }, label = { Text("Masked PAN / Tax ID (e.g. XXXXP1234X)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Button(
                            onClick = {
                                viewModel.submitPaymentAndReview(
                                    legalName,
                                    country,
                                    address,
                                    birthDate,
                                    under18,
                                    guardianName.takeIf { it.isNotBlank() },
                                    guardianRel.takeIf { it.isNotBlank() },
                                    bankLast4,
                                    ifsc,
                                    panMasked
                                )
                            },
                            enabled = termsAccepted,
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("monetization_submit_review")
                        ) {
                            Text("Submit for Step 3 Channel Review")
                        }
                    }
                }
            }

            // Step 3: Review Status & Appeal
            item {
                val status = app?.reviewStatus ?: "not_submitted"
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ViraXElectricBlue)
                            Text("Step 3: Channel Review Status", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        }
                        Text("Review Status: ${status.uppercase()}", style = MaterialTheme.typography.titleMedium, color = ViraXElectricBlue)
                        Text("KYC Verification: ${app?.kycProviderStatus ?: "not_started"}", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                        if (!app?.rejectionReason.isNullOrBlank()) {
                            Text("Reviewer Reason: ${app?.rejectionReason}", style = MaterialTheme.typography.bodyMedium, color = ViraXError)
                        }
                        if (status in listOf("rejected", "action_required", "suspended")) {
                            OutlinedTextField(
                                value = appealText,
                                onValueChange = { appealText = it },
                                label = { Text("Submit Review Appeal (10–1000 chars)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { viewModel.submitAppeal(appealText); appealText = "" },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Submit Appeal")
                            }
                        }
                    }
                }
            }

            // Payouts Section ($100 minimum threshold)
            item {
                Surface(
                    color = ViraXSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ViraXSuccess.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${strings.payouts} (Min Threshold: $100.00 USD)", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                        Text(
                            "Finalized Available Balance: $%.2f USD (≈ ₹%.2f INR @ ₹84.50/$)".format(availableUsd, availableUsd * 84.5),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ViraXSuccess
                        )
                        LinearProgressIndicator(
                            progress = { (availableUsd.toFloat() / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = ViraXSuccess
                        )
                        OutlinedTextField(
                            value = payoutAmountText,
                            onValueChange = { payoutAmountText = it },
                            label = { Text("Payout Amount (USD, min $100)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val reqAmt = payoutAmountText.toDoubleOrNull() ?: 0.0
                        Text(
                            "Estimate after $1.50 fee & 10% TDS: ₹%.2f".format(((reqAmt - 1.50 - reqAmt * 0.10).coerceAtLeast(0.0)) * 84.5),
                            style = MaterialTheme.typography.labelSmall,
                            color = ViraXTextSecondary
                        )
                        Button(
                            onClick = {
                                val amt = payoutAmountText.toDoubleOrNull() ?: 0.0
                                viewModel.requestPayout(legalName.ifBlank { channel?.name ?: "Creator" }, amt)
                            },
                            enabled = availableUsd >= 100.0 && app?.reviewStatus == "approved",
                            colors = ButtonDefaults.buttonColors(containerColor = ViraXSuccess),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_payout_button")
                        ) {
                            Text("Request Payout")
                        }
                    }
                }
            }

            if (payouts.isNotEmpty()) {
                item {
                    Text("Payout History", style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                }
                items(payouts, key = { it.id }) { p ->
                    Surface(
                        color = ViraXSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("$%.2f USD → Net ₹%.2f".format(p.amountUsd, p.netPayoutInr), style = MaterialTheme.typography.titleMedium, color = ViraXTextPrimary)
                                Text("Payee: ${p.payeeName} • Status: ${p.status}", style = MaterialTheme.typography.bodyMedium, color = ViraXTextSecondary)
                            }
                            if (!p.transactionRef.isNullOrBlank()) {
                                Text(p.transactionRef, style = MaterialTheme.typography.labelSmall, color = ViraXElectricBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}
