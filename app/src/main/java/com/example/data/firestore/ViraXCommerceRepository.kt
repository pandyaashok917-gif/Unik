package com.example.data.firestore

import com.example.data.model.AdCampaign
import com.example.data.model.AdvertiserProfile
import com.example.data.model.AuditLogItem
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveStream
import com.example.data.model.MonetizationApplication
import com.example.data.model.PayoutRequest
import com.example.data.model.ReportItem
import com.example.data.model.RevenueLedgerEntry
import com.example.data.model.ShoppingEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

class ViraXCommerceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Live Streaming ---
    fun observeActiveLiveStreams(): Flow<List<LiveStream>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("live_streams")
                .whereEqualTo("streamStatus", "live")
                .snapshots()
                .map { it.toObjects(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "live_streams", uid)
        )
    }

    fun observeLiveChat(streamId: String): Flow<List<LiveChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("live_streams").document(streamId).collection("chat")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(LiveChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "live_streams/$streamId/chat", uid)
        )
    }

    suspend fun startLiveStream(channelId: String, channelName: String, title: String, playbackUrl: String?): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..120) { "Stream title must be 1–120 characters" }
            val ref = db.collection("live_streams").document()
            val payload = mutableMapOf<String, Any>(
                "channelId" to channelId,
                "ownerId" to uid,
                "channelName" to channelName.take(60),
                "title" to cleanTitle,
                "streamStatus" to "live",
                "viewerCount" to 0L,
                "moderatorIds" to emptyList<String>(),
                "blockedUserIds" to emptyList<String>(),
                "recordingAvailable" to false,
                "startedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            playbackUrl?.takeIf { it.isNotBlank() }?.take(1500)?.let { payload["playbackUrl"] = it }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "live_streams")
            Result.failure(e)
        }
    }

    suspend fun endLiveStream(streamId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("live_streams").document(streamId).update(
                mapOf("streamStatus" to "ended", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_streams/$streamId")
            Result.failure(e)
        }
    }

    suspend fun sendLiveChat(streamId: String, authorName: String, message: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clean = message.trim()
            require(clean.length in 1..400) { "Message must be 1–400 characters" }
            db.collection("live_streams").document(streamId).collection("chat").document().set(
                mapOf(
                    "streamId" to streamId,
                    "userId" to uid,
                    "authorName" to authorName.trim().ifEmpty { "Viewer" }.take(80),
                    "message" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "live_streams/$streamId/chat")
            Result.failure(e)
        }
    }

    // --- Monetization 3-Step Application ---
    fun observeMonetizationApplication(channelId: String): Flow<MonetizationApplication?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("monetization_applications").document(channelId)
                .snapshots()
                .map { it.toObject(MonetizationApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "monetization_applications/$channelId", uid)
        )
    }

    suspend fun acceptMonetizationTerms(channelId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val ref = db.collection("monetization_applications").document(channelId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "channelId" to channelId,
                        "ownerId" to uid,
                        "termsAccepted" to true,
                        "termsVersion" to "v1.0-2026",
                        "termsAcceptedAt" to FieldValue.serverTimestamp(),
                        "under18Flag" to false,
                        "kycProviderStatus" to "not_started",
                        "reviewStatus" to "not_submitted",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "termsAccepted" to true,
                        "termsVersion" to "v1.0-2026",
                        "termsAcceptedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "monetization_applications/$channelId")
            Result.failure(e)
        }
    }

    suspend fun submitPaymentAndReview(
        channelId: String,
        payeeLegalName: String,
        country: String,
        address: String,
        birthDateIso: String,
        under18Flag: Boolean,
        guardianName: String?,
        guardianRelationship: String?,
        bankAccountLast4: String,
        ifscOrRouting: String,
        panOrTaxIdMasked: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(payeeLegalName.trim().length in 2..120) { "Valid legal payee name is required" }
            require(country.trim().length in 2..64) { "Country is required" }
            require(address.trim().length in 5..300) { "Full legal address is required" }
            require(birthDateIso.trim().length == 10) { "Date of birth (YYYY-MM-DD) is required" }
            require(bankAccountLast4.trim().length in 4..8) { "Provide only last 4 digits of bank account" }
            require(ifscOrRouting.trim().length in 4..24) { "Valid IFSC / routing code is required" }
            if (under18Flag) {
                require(!guardianName.isNullOrBlank()) { "Legal guardian name is required for creators under 18" }
                require(!guardianRelationship.isNullOrBlank()) { "Guardian relationship is required" }
            }
            val updates = mutableMapOf<String, Any>(
                "payeeLegalName" to payeeLegalName.trim().take(120),
                "country" to country.trim().take(64),
                "address" to address.trim().take(300),
                "birthDateIso" to birthDateIso.trim().take(20),
                "under18Flag" to under18Flag,
                "bankAccountLast4" to bankAccountLast4.trim().takeLast(4),
                "ifscOrRouting" to ifscOrRouting.trim().uppercase().take(24),
                "panOrTaxIdMasked" to panOrTaxIdMasked.trim().uppercase().take(24),
                "kycProviderStatus" to "pending_verification",
                "reviewStatus" to "under_review",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (under18Flag) {
                updates["guardianName"] = guardianName!!.trim().take(120)
                updates["guardianRelationship"] = guardianRelationship!!.trim().take(60)
                updates["guardianVerifiedStatus"] = "pending_guardian_kyc"
            }
            db.collection("monetization_applications").document(channelId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "monetization_applications/$channelId")
            Result.failure(e)
        }
    }

    suspend fun submitMonetizationAppeal(channelId: String, appealText: String): Result<Unit> {
        return try {
            requireUserId()
            require(appealText.trim().length in 10..1000) { "Appeal must be 10–1000 characters" }
            db.collection("monetization_applications").document(channelId).update(
                mapOf(
                    "appealText" to appealText.trim().take(1000),
                    "reviewStatus" to "under_review",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "monetization_applications/$channelId")
            Result.failure(e)
        }
    }

    // --- Revenue Ledger, Shopping Events, Payouts ---
    fun observeMyRevenueLedger(userId: String): Flow<List<RevenueLedgerEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("revenue_ledger")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { it.toObjects(RevenueLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "revenue_ledger", uid)
        )
    }

    fun observeMyShoppingEvents(userId: String): Flow<List<ShoppingEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("shopping_events")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { it.toObjects(ShoppingEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "shopping_events", uid)
        )
    }

    suspend fun recordMeeshoClick(
        channelId: String,
        ownerId: String,
        videoId: String,
        productName: String,
        productUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("shopping_events").document().set(
                mapOf(
                    "channelId" to channelId,
                    "ownerId" to ownerId,
                    "videoId" to videoId,
                    "productName" to productName.take(120),
                    "productUrl" to productUrl.take(1000),
                    "source" to "meesho",
                    "orderState" to "clicked",
                    "commissionUsd" to 0.0,
                    "attributionVerified" to false,
                    "viewerUserId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shopping_events")
            Result.failure(e)
        }
    }

    fun observeMyPayouts(userId: String): Flow<List<PayoutRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payouts")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { it.toObjects(PayoutRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "payouts", uid)
        )
    }

    suspend fun requestPayout(channelId: String, payeeName: String, amountUsd: Double, exchangeRate: Double): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(amountUsd >= 100.0) { "Minimum payout threshold is $100.00 USD" }
            val inrEq = amountUsd * exchangeRate
            val feeUsd = 1.50
            val taxUsd = amountUsd * 0.10 // 10% TDS display reference
            val netInr = ((amountUsd - feeUsd - taxUsd).coerceAtLeast(0.0)) * exchangeRate
            db.collection("payouts").document().set(
                mapOf(
                    "channelId" to channelId,
                    "ownerId" to uid,
                    "amountUsd" to amountUsd,
                    "inrEquivalent" to inrEq,
                    "exchangeRate" to exchangeRate,
                    "feeUsd" to feeUsd,
                    "taxWithheldUsd" to taxUsd,
                    "netPayoutInr" to netInr,
                    "payeeName" to payeeName.trim().take(120),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "payouts")
            Result.failure(e)
        }
    }

    // --- Advertiser & Campaigns ---
    fun observeMyAdvertiserProfile(userId: String): Flow<AdvertiserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("advertisers").document(userId)
                .snapshots()
                .map { it.toObject(AdvertiserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "advertisers/$userId", uid)
        )
    }

    fun observeMyCampaigns(userId: String): Flow<List<AdCampaign>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ad_campaigns")
                .whereEqualTo("advertiserId", userId)
                .snapshots()
                .map { it.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "ad_campaigns", uid)
        )
    }

    fun observeApprovedCampaigns(): Flow<List<AdCampaign>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ad_campaigns")
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { it.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "ad_campaigns", uid)
        )
    }

    suspend fun registerAdvertiser(businessName: String, websiteUrl: String, contactEmail: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(businessName.trim().length in 2..100) { "Business name must be 2–100 characters" }
            require(websiteUrl.startsWith("https://")) { "Website URL must start with https://" }
            db.collection("advertisers").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "businessName" to businessName.trim().take(100),
                    "websiteUrl" to websiteUrl.trim().take(500),
                    "contactEmail" to contactEmail.trim().take(254),
                    "verificationStatus" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "advertisers/$uid")
            Result.failure(e)
        }
    }

    suspend fun createAdCampaign(
        businessName: String,
        title: String,
        creativeVideoUrl: String,
        ctaText: String,
        targetUrl: String,
        placement: String,
        targetLanguage: String,
        targetCategory: String,
        budgetUsd: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(budgetUsd >= 10.0) { "Minimum campaign budget is $10.00" }
            require(creativeVideoUrl.startsWith("https://")) { "Creative video URL must use HTTPS" }
            require(targetUrl.startsWith("https://")) { "Landing URL must use HTTPS" }
            db.collection("ad_campaigns").document().set(
                mapOf(
                    "advertiserId" to uid,
                    "businessName" to businessName.trim().take(100),
                    "title" to title.trim().take(100),
                    "creativeVideoUrl" to creativeVideoUrl.trim().take(1000),
                    "ctaText" to ctaText.trim().take(40),
                    "targetUrl" to targetUrl.trim().take(1000),
                    "placement" to placement,
                    "targetLanguage" to targetLanguage,
                    "targetCategory" to targetCategory,
                    "budgetUsd" to budgetUsd,
                    "spendUsd" to 0.0,
                    "impressions" to 0L,
                    "clicks" to 0L,
                    "approvalStatus" to "pending_review",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "ad_campaigns")
            Result.failure(e)
        }
    }

    // --- Reports & Admin Governance ---
    suspend fun submitReport(targetType: String, targetId: String, reason: String, details: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(reason.trim().length in 2..120) { "Please select or enter a reason" }
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to reason.trim().take(120),
                    "details" to details.trim().take(1000),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == "pandyaashok917@gmail.com") return true
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeAdminApplications(): Flow<List<MonetizationApplication>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("monetization_applications")
                .snapshots()
                .map { it.toObjects(MonetizationApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "monetization_applications", uid)
        )
    }

    fun observeAdminCampaigns(): Flow<List<AdCampaign>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ad_campaigns")
                .snapshots()
                .map { it.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "ad_campaigns", uid)
        )
    }

    fun observeAdminReports(): Flow<List<ReportItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { it.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "reports", uid)
        )
    }

    fun observeAdminAuditLogs(): Flow<List<AuditLogItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AuditLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "audit_logs", uid)
        )
    }

    suspend fun adminReviewMonetization(channelId: String, newStatus: String, reason: String?): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val appUpdates = mutableMapOf<String, Any>(
                "reviewStatus" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus == "approved") appUpdates["kycProviderStatus"] = "verified"
            reason?.takeIf { it.isNotBlank() }?.let { appUpdates["rejectionReason"] = it.take(500) }
            db.collection("monetization_applications").document(channelId).update(appUpdates).await()
            db.collection("channels").document(channelId).update(
                mapOf("monetizationStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(user.uid, user.email ?: "", "monetization_$newStatus", "channel", channelId, reason ?: "Status updated")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "monetization_applications/$channelId")
            Result.failure(e)
        }
    }

    suspend fun adminReviewCampaign(campaignId: String, approvalStatus: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("ad_campaigns").document(campaignId).update(
                mapOf("approvalStatus" to approvalStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(user.uid, user.email ?: "", "campaign_$approvalStatus", "ad_campaign", campaignId, "Campaign $approvalStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "ad_campaigns/$campaignId")
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, status: String, note: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("reports").document(reportId).update(
                mapOf("status" to status, "resolutionNote" to note.take(500), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(user.uid, user.email ?: "", "report_$status", "report", reportId, note)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(actorUid: String, actorEmail: String, action: String, targetType: String, targetId: String, details: String) {
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to actorUid,
                "actorEmail" to actorEmail,
                "action" to action,
                "targetType" to targetType,
                "targetId" to targetId,
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun exportUserDataJson(): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val profile = db.collection("users").document(uid).get().await().data
            val priv = db.collection("users").document(uid).collection("private").document("account").get().await().data
            val channel = db.collection("channels").document(uid).get().await().data
            val videos = db.collection("videos").whereEqualTo("ownerId", uid).get().await().documents.map { it.data }
            val json = JSONObject().apply {
                put("userId", uid)
                put("profile", profile?.let { JSONObject(it) })
                put("privateInfo", priv?.let { JSONObject(it) })
                put("channel", channel?.let { JSONObject(it) })
                put("videoCount", videos.size)
            }
            Result.success(json.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndData(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        return try {
            db.collection("users").document(uid).collection("private").document("account").delete().await()
            db.collection("users").document(uid).delete().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
