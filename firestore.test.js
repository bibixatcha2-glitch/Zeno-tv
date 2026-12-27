const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "bibixatcha2@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminCtx() {
  return testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("channels").where("published", "==", true).get());
  await assertFails(db.collection("movies").where("published", "==", true).get());
  await assertFails(db.collection("plans").where("active", "==", true).get());
  await assertFails(db.collection("audit_logs").get());
});

test("User profile isolation and strict schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alisher",
      preferredLanguage: "uz",
      preferredQuality: "auto",
      autoReconnect: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredQuality: "1080p",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Reject shadow role field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ role: "ADMIN" })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("User favorites, history, continue watching, and devices are owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_1").set({
      userId: ALICE_UID,
      contentId: "ch_1",
      contentType: "LIVE",
      title: "ZENO Sport HD",
      subtitle: "Sport",
      posterKey: "sport",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("continue_watching").doc("mv_1").set({
      userId: ALICE_UID,
      contentId: "mv_1",
      contentType: "MOVIE",
      title: "Ufqdan Narida",
      streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
      posterKey: "hero",
      positionSeconds: 420,
      durationSeconds: 5400,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").set({
      userId: ALICE_UID,
      deviceName: "Pixel 8",
      platform: "Android",
      osVersion: "15",
      lastActiveAt: now,
      createdAt: now,
    })
  );
});

test("Subscription escalation denied for regular users; payment checkout starts PENDING only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admDb = adminCtx().firestore();
  const now = new Date(Date.now() - 2000);

  // User can create initial TRIAL with maxDevices 2
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").set({
      userId: ALICE_UID,
      planId: "trial",
      planName: "Boshlang‘ich sinov",
      status: "TRIAL",
      maxDevices: 2,
      updatedAt: now,
    })
  );

  // User cannot upgrade themselves to ACTIVE
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").update({
      status: "ACTIVE",
      maxDevices: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can activate subscription
  await assertSucceeds(
    admDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").update({
      userId: ALICE_UID,
      status: "ACTIVE",
      planId: "premium",
      planName: "Premium",
      maxDevices: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Payment creation must be PENDING
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      userId: ALICE_UID,
      planId: "premium",
      planName: "Premium",
      amountUzs: 59000,
      status: "PENDING",
      provider: "checkout_request",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_2").set({
      userId: ALICE_UID,
      planId: "premium",
      planName: "Premium",
      amountUzs: 59000,
      status: "PAID",
      provider: "checkout_request",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Email spoofing denied; verified admin manages catalog & immutable audit logs", async () => {
  const admDb = adminCtx().firestore();
  const spoofDb = spoofedAdminCtx().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const channelPayload = {
    providerStreamId: "xt_101",
    name: "ZENO Sport HD",
    category: "Sport",
    channelNumber: 1,
    badgeCode: "ZSP",
    streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    qualityLabel: "FHD",
    catchupSupported: true,
    catchupDays: 7,
    nowTitle: "Jonli futbol",
    nextTitle: "Sharhlar",
    published: true,
    createdAt: now,
    updatedAt: now,
  };

  // Spoofed unverified admin rejected
  await assertFails(spoofDb.collection("channels").doc("ch_1").set(channelPayload));
  // Regular user rejected
  await assertFails(aliceDb.collection("channels").doc("ch_1").set(channelPayload));
  // Verified admin succeeds
  await assertSucceeds(admDb.collection("channels").doc("ch_1").set(channelPayload));

  // Regular user filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("channels").where("published", "==", true).get());
  await assertFails(aliceDb.collection("channels").get());

  // Audit log immutable
  await assertSucceeds(
    admDb.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorLabel: ADMIN_EMAIL,
      action: "CREATE",
      entityType: "CHANNEL",
      entityTitle: "ZENO Sport HD",
      createdAt: now,
    })
  );
  await assertFails(admDb.collection("audit_logs").doc("log_1").update({ action: "TAMPER" }));
  await assertFails(admDb.collection("audit_logs").doc("log_1").delete());
  await assertFails(aliceDb.collection("audit_logs").get());
});

test("Promo codes: ZENOFREE30 one-time Standard 30d; nukusweb1 owner-only unlimited Premium", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admDb = adminCtx().firestore();
  const now = new Date(Date.now() - 2000);
  const thirtyDays = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);

  // Regular user starts on TRIAL
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").set({
      userId: ALICE_UID,
      planId: "trial",
      planName: "Boshlang‘ich sinov",
      status: "TRIAL",
      maxDevices: 2,
      updatedAt: now,
    })
  );

  // Regular user cannot self-redeem nukusweb1 (unlimited Premium)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").set({
      userId: ALICE_UID,
      planId: "plan_premium",
      planName: "Premium (Cheksiz)",
      status: "ACTIVE",
      maxDevices: 5,
      unlimited: true,
      promoCode: "nukusweb1",
      updatedAt: now,
    })
  );

  // Regular user cannot forge longer expiry or higher tier with zenofree30
  const forgedBatch = aliceDb.batch();
  forgedBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("promo_redemptions").doc("zenofree30"), {
    userId: ALICE_UID,
    code: "zenofree30",
    planId: "plan_standard",
    durationDays: 30,
    redeemedAt: now,
  });
  forgedBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current"), {
    userId: ALICE_UID,
    planId: "plan_premium",
    planName: "Premium",
    status: "ACTIVE",
    maxDevices: 5,
    unlimited: false,
    promoCode: "zenofree30",
    expiresAt: thirtyDays,
    updatedAt: now,
  });
  await assertFails(forgedBatch.commit());

  // Regular user redeems ZENOFREE30 once for Standard (30 days, 3 devices)
  const validBatch = aliceDb.batch();
  validBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("promo_redemptions").doc("zenofree30"), {
    userId: ALICE_UID,
    code: "zenofree30",
    planId: "plan_standard",
    durationDays: 30,
    redeemedAt: now,
  });
  validBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current"), {
    userId: ALICE_UID,
    planId: "plan_standard",
    planName: "Standard",
    status: "ACTIVE",
    maxDevices: 3,
    unlimited: false,
    promoCode: "zenofree30",
    expiresAt: thirtyDays,
    updatedAt: now,
  });
  await assertSucceeds(validBatch.commit());

  // Second attempt by same user denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscription").doc("current").set({
      userId: ALICE_UID,
      planId: "plan_standard",
      planName: "Standard",
      status: "ACTIVE",
      maxDevices: 3,
      unlimited: false,
      promoCode: "zenofree30",
      expiresAt: thirtyDays,
      updatedAt: now,
    })
  );

  // Regular user cannot delete redemption record
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("promo_redemptions").doc("zenofree30").delete()
  );

  // Verified admin can redeem nukusweb1 for unlimited Premium
  const adminBatch = admDb.batch();
  adminBatch.set(admDb.collection("users").doc(ADMIN_UID).collection("promo_redemptions").doc("nukusweb1"), {
    userId: ADMIN_UID,
    code: "nukusweb1",
    planId: "plan_premium",
    durationDays: 0,
    redeemedAt: now,
  });
  adminBatch.set(admDb.collection("users").doc(ADMIN_UID).collection("subscription").doc("current"), {
    userId: ADMIN_UID,
    planId: "plan_premium",
    planName: "Premium (Cheksiz)",
    status: "ACTIVE",
    maxDevices: 5,
    unlimited: true,
    promoCode: "nukusweb1",
    updatedAt: now,
  });
  await assertSucceeds(adminBatch.commit());
});

