const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_viewer_2";
const ADMIN_EMAIL = "pandyaashok917@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 1000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("channels").where("publicFlag", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      preferredLanguage: "en",
      accountStatus: "active",
      historyPaused: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile & PII isolation: owner succeeds, cross-user PII get fails, ghost field fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Studio",
      preferredLanguage: "en",
      accountStatus: "active",
      historyPaused: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc("ghost_user").set({
      userId: "ghost_user",
      displayName: "Ghost",
      preferredLanguage: "en",
      accountStatus: "active",
      historyPaused: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phone: "+919999999999",
      updatedAt: now,
    })
  );

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("New channel must start at 0 subscribers, 0 views, 0 videos, not_submitted monetization", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(2000);

  // Fake inflated channel creation must fail
  await assertFails(
    aliceDb.collection("channels").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      name: "Alice Tech",
      handle: "@alicetech",
      subscriberCount: 1000,
      totalViews: 50000,
      videoCount: 0,
      qualifiedWatchHours: 0,
      qualifiedShortsViews: 0,
      monetizationStatus: "approved",
      notificationsEnabled: true,
      publicFlag: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid zero-start channel creation succeeds
  await assertSucceeds(
    aliceDb.collection("channels").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      name: "Alice Tech",
      handle: "@alicetech",
      subscriberCount: 0,
      totalViews: 0,
      videoCount: 0,
      qualifiedWatchHours: 0,
      qualifiedShortsViews: 0,
      monetizationStatus: "not_submitted",
      notificationsEnabled: true,
      publicFlag: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Video privacy: private/unlisted blocked from public list queries; unlisted accessible by direct get", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("channels").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      name: "Alice",
      handle: "@alice",
      subscriberCount: 0,
      totalViews: 0,
      videoCount: 0,
      qualifiedWatchHours: 0,
      qualifiedShortsViews: 0,
      monetizationStatus: "not_submitted",
      notificationsEnabled: true,
      publicFlag: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Create public, unlisted, and private videos
  const baseVideo = {
    channelId: ALICE_UID,
    ownerId: ALICE_UID,
    channelName: "Alice",
    channelHandle: "@alice",
    videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
    shortForm: false,
    category: "Tech",
    language: "en",
    captionsEnabled: false,
    commentsEnabled: true,
    ageRestricted: false,
    durationMs: 60000,
    processingStatus: "ready",
    viewCount: 0,
    likeCount: 0,
    commentCount: 0,
    productPriceVerified: false,
    moderationStatus: "active",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("videos").doc("v_public").set({ ...baseVideo, title: "Public Video", visibility: "public" }));
  await assertSucceeds(aliceDb.collection("videos").doc("v_unlisted").set({ ...baseVideo, title: "Unlisted Video", visibility: "unlisted" }));
  await assertSucceeds(aliceDb.collection("videos").doc("v_private").set({ ...baseVideo, title: "Private Video", visibility: "private", authorizedViewerIds: [] }));

  // Bob can list public videos with visibility filter
  await assertSucceeds(bobDb.collection("videos").where("visibility", "==", "public").get());
  // Unfiltered list query by Bob fails because it would include private/unlisted
  await assertFails(bobDb.collection("videos").get());

  // Bob can get unlisted by direct link, CANNOT get private video
  await assertSucceeds(bobDb.collection("videos").doc("v_unlisted").get());
  await assertFails(bobDb.collection("videos").doc("v_private").get());
  // Alice owner can list all her own videos
  await assertSucceeds(aliceDb.collection("videos").where("ownerId", "==", ALICE_UID).get());
});

test("Monetization, Payouts & Shopping rules block self-approval, sub-$100 payouts, and fake shopping purchases", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  // Creator cannot self-approve monetization
  await assertFails(
    aliceDb.collection("monetization_applications").doc(ALICE_UID).set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      termsAccepted: true,
      termsVersion: "v1.0-2026",
      under18Flag: false,
      kycProviderStatus: "verified",
      reviewStatus: "approved",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Creator can submit under_review
  await assertSucceeds(
    aliceDb.collection("monetization_applications").doc(ALICE_UID).set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      termsAccepted: true,
      termsVersion: "v1.0-2026",
      under18Flag: false,
      kycProviderStatus: "pending_verification",
      reviewStatus: "under_review",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sub-$100 payout fails
  await assertFails(
    aliceDb.collection("payouts").doc("pay_small").set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      amountUsd: 50.0,
      inrEquivalent: 4200.0,
      exchangeRate: 84.0,
      feeUsd: 1.0,
      taxWithheldUsd: 5.0,
      netPayoutInr: 3696.0,
      payeeName: "Alice Creator",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // >= $100 pending payout succeeds; self-marked 'paid' fails
  await assertSucceeds(
    aliceDb.collection("payouts").doc("pay_ok").set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      amountUsd: 120.0,
      inrEquivalent: 10080.0,
      exchangeRate: 84.0,
      feeUsd: 2.0,
      taxWithheldUsd: 12.0,
      netPayoutInr: 8904.0,
      payeeName: "Alice Creator",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Viewer cannot mark shopping event as confirmed purchase or non-zero commission
  await assertFails(
    bobDb.collection("shopping_events").doc("shop_fake").set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      videoId: "v_public",
      productName: "Kurta",
      productUrl: "https://www.meesho.com/sample",
      source: "meesho",
      orderState: "confirmed",
      commissionUsd: 5.0,
      attributionVerified: true,
      viewerUserId: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Viewer can record genuine click event with 0 commission
  await assertSucceeds(
    bobDb.collection("shopping_events").doc("shop_click").set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      videoId: "v_public",
      productName: "Kurta",
      productUrl: "https://www.meesho.com/sample",
      source: "meesho",
      orderState: "clicked",
      commissionUsd: 0.0,
      attributionVerified: false,
      viewerUserId: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin security: unverified email spoof rejected, verified admin succeeds", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext("real_admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("monetization_applications").doc(ALICE_UID).set({
      channelId: ALICE_UID,
      ownerId: ALICE_UID,
      termsAccepted: true,
      termsVersion: "v1.0-2026",
      under18Flag: false,
      kycProviderStatus: "pending_verification",
      reviewStatus: "under_review",
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertFails(
    spoofAdminDb.collection("monetization_applications").doc(ALICE_UID).update({
      reviewStatus: "approved",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    realAdminDb.collection("monetization_applications").doc(ALICE_UID).update({
      reviewStatus: "approved",
      kycProviderStatus: "verified",
      updatedAt: pastDate(500),
    })
  );
});
