import "dotenv/config";
import crypto from "node:crypto";
import express from "express";
import cors from "cors";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import admin from "firebase-admin";
import { getFirestore, FieldValue, Timestamp } from "firebase-admin/firestore";
import { GoogleAuth } from "google-auth-library";

// ---- Environment & Constants ----
const PORT = Number(process.env.PORT || 8080);
const PACKAGE_NAME = process.env.GOOGLE_PLAY_PACKAGE_NAME || "com.aistudio.zenotv.qrxmvd";
const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-zenotv-166b60d2-5cdd-49ec-9f9c-583eb68455dc";
const RTDN_VERIFICATION_TOKEN = (process.env.RTDN_VERIFICATION_TOKEN || "").trim();
const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);

// Canonical subscription SKU catalog (never trust prices/devices from the client)
const PLAN_BY_SKU = Object.freeze({
  zeno_basic_monthly: {
    planId: "plan_basic",
    planName: "Basic",
    maxDevices: 1,
    monthlyPriceUzs: 29000,
    yearlyPriceUzs: 290000,
  },
  zeno_standard_monthly: {
    planId: "plan_standard",
    planName: "Standard",
    maxDevices: 3,
    monthlyPriceUzs: 45000,
    yearlyPriceUzs: 450000,
  },
  zeno_premium_monthly: {
    planId: "plan_premium",
    planName: "Premium",
    maxDevices: 5,
    monthlyPriceUzs: 69000,
    yearlyPriceUzs: 690000,
  },
});

const ACTIVE_SUB_STATES = new Set([
  "SUBSCRIPTION_STATE_ACTIVE",
  "SUBSCRIPTION_STATE_IN_GRACE_PERIOD",
]);

function parseServiceAccount(envName) {
  const raw = (process.env[envName] || "").trim();
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    throw new Error(`Invalid JSON in environment variable ${envName}`);
  }
}

// ---- Firebase Admin Initialization ----
const firebaseCredJson = parseServiceAccount("FIREBASE_SERVICE_ACCOUNT_JSON");
if (!admin.apps.length) {
  if (firebaseCredJson) {
    admin.initializeApp({
      credential: admin.credential.cert(firebaseCredJson),
    });
  } else {
    // Supports Cloud Run / GCP Application Default Credentials
    admin.initializeApp();
  }
}
const db = getFirestore(FIRESTORE_DATABASE_ID);

// ---- Google Play Developer API Auth ----
const playCredJson = parseServiceAccount("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON");
const playAuth = new GoogleAuth({
  ...(playCredJson ? { credentials: playCredJson } : {}),
  scopes: ["https://www.googleapis.com/auth/androidpublisher"],
});

// ---- Express Security Middleware ----
const app = express();
app.disable("x-powered-by");
app.use(helmet());
app.use(express.json({ limit: "100kb" }));

if (ALLOWED_ORIGINS.length > 0) {
  app.use(
    cors({
      origin(origin, callback) {
        if (!origin || ALLOWED_ORIGINS.includes(origin)) {
          callback(null, true);
        } else {
          callback(new Error("CORS origin not allowed"));
        }
      },
      credentials: true,
    })
  );
}

const billingLimiter = rateLimit({
  windowMs: 60 * 1000,
  max: 30,
  standardHeaders: true,
  legacyHeaders: false,
  message: { ok: false, error: "Juda ko‘p so‘rov yuborildi. Birozdan so‘ng qayta urinib ko‘ring." },
});

// ---- Helpers ----
function sha256(value) {
  return crypto.createHash("sha256").update(value, "utf8").digest("hex");
}

function safeEqual(a, b) {
  const bufA = Buffer.from(String(a), "utf8");
  const bufB = Buffer.from(String(b), "utf8");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function isValidTokenString(value) {
  return typeof value === "string" && value.length >= 10 && value.length <= 2048;
}

async function requireFirebaseAuth(req, res, next) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    return res.status(401).json({ ok: false, error: "Avtorizatsiya tokeni topilmadi." });
  }
  const idToken = authHeader.slice(7).trim();
  if (!idToken) {
    return res.status(401).json({ ok: false, error: "Avtorizatsiya tokeni bo‘sh." });
  }
  try {
    const decoded = await admin.auth().verifyIdToken(idToken);
    req.user = decoded;
    return next();
  } catch {
    return res.status(401).json({ ok: false, error: "Sessiya yaroqsiz yoki muddati tugagan." });
  }
}

async function fetchPlaySubscriptionV2(packageName, purchaseToken) {
  const client = await playAuth.getClient();
  const encodedPkg = encodeURIComponent(packageName);
  const encodedToken = encodeURIComponent(purchaseToken);
  const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/subscriptionsv2/tokens/${encodedToken}`;
  const response = await client.request({ url, method: "GET" });
  return response.data;
}

async function acknowledgePlaySubscription(packageName, productId, purchaseToken) {
  const client = await playAuth.getClient();
  const encodedPkg = encodeURIComponent(packageName);
  const encodedSku = encodeURIComponent(productId);
  const encodedToken = encodeURIComponent(purchaseToken);
  const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/subscriptions/${encodedSku}/tokens/${encodedToken}:acknowledge`;
  await client.request({
    url,
    method: "POST",
    data: { developerPayload: "zeno-tv-verified" },
  });
}

function extractSubscriptionDetails(subV2, fallbackSku) {
  const lineItem = Array.isArray(subV2.lineItems) && subV2.lineItems.length > 0
    ? subV2.lineItems[0]
    : null;
  const productId = lineItem?.productId || fallbackSku;
  const expiryIso = lineItem?.expiryTime || null;
  const expiryDate = expiryIso ? new Date(expiryIso) : null;
  const latestOrderId = (subV2.latestOrderId || "").replace(/[^a-zA-Z0-9_.\-]/g, "_").slice(0, 100);
  const isAcknowledged = subV2.acknowledgementState === "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED";
  const subscriptionState = subV2.subscriptionState || "SUBSCRIPTION_STATE_UNSPECIFIED";
  const autoRenewing = Boolean(lineItem?.autoRenewingPlan?.autoRenewEnabled);
  return {
    productId,
    expiryDate: expiryDate && !Number.isNaN(expiryDate.getTime()) ? expiryDate : null,
    latestOrderId,
    isAcknowledged,
    subscriptionState,
    autoRenewing,
  };
}

// ---- Routes ----
app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    service: "zeno-tv-billing-server",
    packageName: PACKAGE_NAME,
    playCredentialsConfigured: Boolean(playCredJson),
    timestamp: new Date().toISOString(),
  });
});

app.get("/api/billing/plans", (_req, res) => {
  const plans = Object.entries(PLAN_BY_SKU).map(([productId, info]) => ({
    productId,
    ...info,
  }));
  res.json({ ok: true, plans });
});

app.post("/api/billing/verify", billingLimiter, requireFirebaseAuth, async (req, res) => {
  try {
    const uid = req.user.uid;
    const { productId, purchaseToken, packageName, billingCycle } = req.body || {};

    if (!isValidTokenString(purchaseToken)) {
      return res.status(400).json({ ok: false, error: "Xarid tokeni noto‘g‘ri." });
    }
    if (typeof productId !== "string" || !Object.hasOwn(PLAN_BY_SKU, productId)) {
      return res.status(400).json({ ok: false, error: "Noma’lum tarif SKU identifikatori." });
    }
    if (packageName && packageName !== PACKAGE_NAME) {
      return res.status(400).json({ ok: false, error: "Ilova package nomi mos kelmadi." });
    }

    const cycle = billingCycle === "yearly" ? "yearly" : "monthly";
    const subV2 = await fetchPlaySubscriptionV2(PACKAGE_NAME, purchaseToken);
    const details = extractSubscriptionDetails(subV2, productId);

    if (!Object.hasOwn(PLAN_BY_SKU, details.productId)) {
      return res.status(403).json({ ok: false, error: "Google Play mahsuloti ruxsat etilmagan." });
    }

    const plan = PLAN_BY_SKU[details.productId];
    const isActive =
      ACTIVE_SUB_STATES.has(details.subscriptionState) &&
      details.expiryDate &&
      details.expiryDate.getTime() > Date.now();

    if (!isActive) {
      return res.status(402).json({
        ok: false,
        error: "Google Play obunasi faol holatda emas yoki muddati tugagan.",
        subscriptionState: details.subscriptionState,
      });
    }

    // Prevent purchase token replay across different accounts
    const tokenHash = sha256(purchaseToken);
    const tokenRef = db.collection("processed_purchases").doc(tokenHash);
    const subRef = db.collection("users").doc(uid).collection("subscription").doc("current");
    const orderDocId = details.latestOrderId || `gp_${tokenHash.slice(0, 24)}`;
    const paymentRef = db.collection("users").doc(uid).collection("payments").doc(orderDocId);
    const amountUzs = cycle === "yearly" ? plan.yearlyPriceUzs : plan.monthlyPriceUzs;

    const txResult = await db.runTransaction(async (tx) => {
      const existingTokenSnap = await tx.get(tokenRef);
      if (existingTokenSnap.exists && existingTokenSnap.data()?.userId !== uid) {
        return { conflict: true };
      }

      tx.set(
        tokenRef,
        {
          userId: uid,
          productId: details.productId,
          planId: plan.planId,
          orderId: orderDocId,
          subscriptionState: details.subscriptionState,
          expiresAt: Timestamp.fromDate(details.expiryDate),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      tx.set(subRef, {
        userId: uid,
        planId: plan.planId,
        planName: plan.planName,
        status: "ACTIVE",
        maxDevices: plan.maxDevices,
        unlimited: false,
        promoCode: "",
        expiresAt: Timestamp.fromDate(details.expiryDate),
        updatedAt: FieldValue.serverTimestamp(),
      });

      tx.set(
        paymentRef,
        {
          userId: uid,
          planId: plan.planId,
          planName: plan.planName,
          amountUzs,
          status: "PAID",
          provider: "google_play_billing",
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      return { conflict: false };
    });

    if (txResult.conflict) {
      return res.status(409).json({
        ok: false,
        error: "Ushbu Google Play xaridi boshqa foydalanuvchi hisobiga biriktirilgan.",
      });
    }

    // Acknowledge purchase on Google Play (required within 3 days so Google does not auto-refund)
    if (!details.isAcknowledged) {
      await acknowledgePlaySubscription(PACKAGE_NAME, details.productId, purchaseToken);
    }

    await db.collection("audit_logs").doc().set({
      actorUid: uid,
      actorLabel: req.user.email || uid,
      action: "PLAY_BILLING_VERIFIED",
      entityType: "SUBSCRIPTION",
      entityTitle: `${plan.planName} (${details.productId})`,
      createdAt: FieldValue.serverTimestamp(),
    });

    return res.json({
      ok: true,
      planId: plan.planId,
      planName: plan.planName,
      maxDevices: plan.maxDevices,
      expiresAt: details.expiryDate.toISOString(),
      message: `${plan.planName} tarifi Google Play orqali tasdiqlandi va faollashtirildi!`,
    });
  } catch (err) {
    console.error("[billing/verify] error:", err?.message || "unknown");
    return res.status(502).json({
      ok: false,
      error: "Google Play Developer API bilan tasdiqlashda xatolik yuz berdi.",
    });
  }
});

// Real-Time Developer Notifications (Pub/Sub Push Webhook)
app.post("/api/billing/rtdn", billingLimiter, async (req, res) => {
  try {
    if (!RTDN_VERIFICATION_TOKEN) {
      return res.status(503).json({ ok: false, error: "RTDN token not configured" });
    }
    const providedToken = String(req.query.token || "");
    if (!safeEqual(providedToken, RTDN_VERIFICATION_TOKEN)) {
      return res.status(403).json({ ok: false, error: "Forbidden" });
    }

    const encodedData = req.body?.message?.data;
    if (typeof encodedData !== "string" || !encodedData) {
      return res.status(204).end();
    }

    const notification = JSON.parse(Buffer.from(encodedData, "base64").toString("utf8"));
    const subNote = notification?.subscriptionNotification;
    if (!subNote || !isValidTokenString(subNote.purchaseToken)) {
      return res.status(200).json({ ok: true, ignored: true });
    }

    const purchaseToken = subNote.purchaseToken;
    const tokenHash = sha256(purchaseToken);
    const tokenSnap = await db.collection("processed_purchases").doc(tokenHash).get();
    if (!tokenSnap.exists) {
      return res.status(200).json({ ok: true, unknownToken: true });
    }

    const ownerUid = tokenSnap.data().userId;
    const subV2 = await fetchPlaySubscriptionV2(PACKAGE_NAME, purchaseToken);
    const details = extractSubscriptionDetails(subV2, subNote.subscriptionId || tokenSnap.data().productId);
    const plan = PLAN_BY_SKU[details.productId];
    if (!plan) {
      return res.status(200).json({ ok: true, ignoredSku: true });
    }

    const isActive =
      ACTIVE_SUB_STATES.has(details.subscriptionState) &&
      details.expiryDate &&
      details.expiryDate.getTime() > Date.now();

    const subRef = db.collection("users").doc(ownerUid).collection("subscription").doc("current");
    await subRef.set(
      {
        userId: ownerUid,
        planId: plan.planId,
        planName: plan.planName,
        status: isActive ? "ACTIVE" : "EXPIRED",
        maxDevices: plan.maxDevices,
        unlimited: false,
        promoCode: "",
        ...(details.expiryDate ? { expiresAt: Timestamp.fromDate(details.expiryDate) } : {}),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    await db.collection("processed_purchases").doc(tokenHash).set(
      {
        subscriptionState: details.subscriptionState,
        ...(details.expiryDate ? { expiresAt: Timestamp.fromDate(details.expiryDate) } : {}),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    return res.status(200).json({ ok: true, updated: true, active: isActive });
  } catch (err) {
    console.error("[billing/rtdn] error:", err?.message || "unknown");
    return res.status(500).json({ ok: false, error: "RTDN processing error" });
  }
});

app.use((err, _req, res, _next) => {
  if (err?.message === "CORS origin not allowed") {
    return res.status(403).json({ ok: false, error: "Origin ruxsat etilmagan." });
  }
  return res.status(500).json({ ok: false, error: "Server ichki xatosi." });
});

app.listen(PORT, () => {
  console.log(`ZENO TV billing server running on port ${PORT} (${PACKAGE_NAME})`);
});
