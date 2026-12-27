# ZENO TV — Node.js Google Play Billing Server

Android ilovadagi **Google Play Billing Purchase Sheet** xaridlari uchun xavfsiz Node.js (Express) tekshiruv va RTDN webhook serveri.

## Asosiy endpointlar
- `GET /health` — server holati
- `GET /api/billing/plans` — SKU va tariflar ro‘yxati (`zeno_basic_monthly`, `zeno_standard_monthly`, `zeno_premium_monthly`)
- `POST /api/billing/verify` — Firebase ID token (`Authorization: Bearer <token>`) bilan himoyalangan. Google Play Developer API (`subscriptionsv2`) orqali xaridni tekshiradi, takroriy tokenlarni bloklaydi, `acknowledge` qiladi va Firestore `users/{uid}/subscription/current` hujjatini `ACTIVE` holatga o‘tkazadi.
- `POST /api/billing/rtdn?token=<RTDN_VERIFICATION_TOKEN>` — Google Play Real-Time Developer Notifications (Pub/Sub Push) webhooki. Obuna yangilanishi, bekor qilinishi yoki muddati tugashini avtomatik Firestore’ga sinxronlaydi.

## Ishga tushirish
```bash
cd server
cp .env.example .env
# .env ichiga Google Play va Firebase Service Account JSON qiymatlarini kiriting
npm install
npm start
```

## Google Play Console sozlash
1. **Monetize → Subscriptions** bo‘limida quyidagi Product ID larni yarating:
   - `zeno_basic_monthly` (base plan: `monthly`, `yearly`)
   - `zeno_standard_monthly` (base plan: `monthly`, `yearly`)
   - `zeno_premium_monthly` (base plan: `monthly`, `yearly`)
2. **Users & permissions** bo‘limida Google Cloud service account’ga **View financial data** va **Manage orders and subscriptions** ruxsatlarini bering.
3. Deploy qilingan HTTPS server URL manzilini AI Studio **Secrets** paneliga `BILLING_SERVER_URL` nomi bilan kiriting.
