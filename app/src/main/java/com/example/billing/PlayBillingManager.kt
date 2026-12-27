package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object ZenoPlaySkus {
    const val BASIC_MONTHLY = "zeno_basic_monthly"
    const val STANDARD_MONTHLY = "zeno_standard_monthly"
    const val PREMIUM_MONTHLY = "zeno_premium_monthly"

    const val BASE_PLAN_MONTHLY = "monthly"
    const val BASE_PLAN_YEARLY = "yearly"

    val ALL_SUBSCRIPTION_SKUS = listOf(BASIC_MONTHLY, STANDARD_MONTHLY, PREMIUM_MONTHLY)

    fun skuForPlanId(planId: String, planName: String): String = when {
        planId.contains("premium", ignoreCase = true) || planName.contains("premium", ignoreCase = true) -> PREMIUM_MONTHLY
        planId.contains("standard", ignoreCase = true) || planName.contains("standard", ignoreCase = true) -> STANDARD_MONTHLY
        else -> BASIC_MONTHLY
    }
}

sealed interface PlayBillingUiState {
    data object Connecting : PlayBillingUiState
    data object Ready : PlayBillingUiState
    data class Launching(val sku: String) : PlayBillingUiState
    data object VerifyingOnServer : PlayBillingUiState
    data class Verified(val planName: String, val message: String) : PlayBillingUiState
    data class PendingFallback(val message: String) : PlayBillingUiState
    data class Cancelled(val message: String = "To‘lov bekor qilindi.") : PlayBillingUiState
    data class Error(val message: String) : PlayBillingUiState
}

class PlayBillingManager(
    context: Context,
    private val scope: CoroutineScope,
    private val onOrderFallbackNeeded: (planId: String, planName: String, amountUzs: Long) -> Unit = { _, _, _ -> },
) {
    private val appContext = context.applicationContext
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<PlayBillingUiState>(PlayBillingUiState.Connecting)
    val state: StateFlow<PlayBillingUiState> = _state.asStateFlow()

    private val _productDetails = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetails: StateFlow<Map<String, ProductDetails>> = _productDetails.asStateFlow()

    private var pendingPlanContext: Triple<String, String, Long>? = null
    private var pendingYearlyBilling: Boolean = false

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                if (list.isEmpty()) {
                    _state.value = PlayBillingUiState.Ready
                } else {
                    list.forEach { purchase ->
                        handlePurchase(purchase)
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = PlayBillingUiState.Cancelled()
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _state.value = PlayBillingUiState.Error("Sizda bu obuna allaqachon faol. Google Play orqali tiklashga harakat qilamiz.")
                restorePurchases()
            }

            else -> {
                Log.w(TAG, "Billing error ${billingResult.responseCode}: ${billingResult.debugMessage}")
                _state.value = PlayBillingUiState.Error(
                    "Google Play xatosi (${billingResult.responseCode}). Keyinroq qayta urinib ko‘ring."
                )
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    val isServerConfigured: Boolean
        get() = BuildConfig.BILLING_SERVER_URL.trim().startsWith("https://")

    fun startConnection() {
        if (billingClient.isReady) {
            querySubscriptions()
            return
        }
        _state.value = PlayBillingUiState.Connecting
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = PlayBillingUiState.Ready
                    querySubscriptions()
                    restorePurchases()
                } else {
                    Log.w(TAG, "Billing setup unavailable: ${billingResult.responseCode} ${billingResult.debugMessage}")
                    _state.value = PlayBillingUiState.Ready
                }
            }

            override fun onBillingServiceDisconnected() {
                // Automatic reconnection is enabled on BillingClient.
            }
        })
    }

    fun resetState() {
        _state.value = PlayBillingUiState.Ready
    }

    fun querySubscriptions() {
        if (!billingClient.isReady) return
        val productList = ZenoPlaySkus.ALL_SUBSCRIPTION_SKUS.map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, result ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val map = result.productDetailsList.associateBy { it.productId }
                _productDetails.value = map
                if (result.unfetchedProductList.isNotEmpty()) {
                    Log.i(TAG, "Unfetched Play Console products: ${result.unfetchedProductList.size}")
                }
            } else {
                Log.w(TAG, "Failed to query products: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }
    }

    fun formattedPriceFor(planId: String, planName: String, yearlyBilling: Boolean): String? {
        val sku = ZenoPlaySkus.skuForPlanId(planId, planName)
        val details = _productDetails.value[sku] ?: return null
        val offer = selectOffer(details, yearlyBilling) ?: return null
        return offer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice
    }

    fun launchSubscriptionPurchase(
        activity: Activity?,
        planId: String,
        planName: String,
        amountUzs: Long,
        yearlyBilling: Boolean,
    ) {
        val sku = ZenoPlaySkus.skuForPlanId(planId, planName)
        pendingPlanContext = Triple(planId, planName, amountUzs)
        pendingYearlyBilling = yearlyBilling

        val details = _productDetails.value[sku]
        val offer = details?.let { selectOffer(it, yearlyBilling) }

        if (activity == null || !billingClient.isReady || details == null || offer == null) {
            // Do not fake a successful payment — log a real PENDING checkout request in Firestore.
            onOrderFallbackNeeded(planId, planName, amountUzs)
            _state.value = PlayBillingUiState.PendingFallback(
                "Google Play mahsulotlari hali Play Console’da ulanmagan ($sku). " +
                    "Buyurtma so‘rovingiz bazada \"Kutilmoqda\" holatida saqlandi."
            )
            return
        }

        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offer.offerToken)
            .build()

        val flowParamsBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))

        if (uid.isNotBlank()) {
            flowParamsBuilder.setObfuscatedAccountId(sha256Hex(uid).take(60))
        }

        _state.value = PlayBillingUiState.Launching(sku)
        val result = billingClient.launchBillingFlow(activity, flowParamsBuilder.build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = PlayBillingUiState.Error(
                "To‘lov oynasini ochib bo‘lmadi (${result.responseCode})."
            )
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { purchase ->
                        if (!purchase.isAcknowledged) {
                            handlePurchase(purchase)
                        }
                    }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _state.value = PlayBillingUiState.PendingFallback(
                "To‘lovingiz Google Play tomonidan tasdiqlanmoqda. Tasdiqlangach obuna avtomatik faollashadi."
            )
            return
        }
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        val sku = purchase.productsList.firstOrNull()?.productId
            ?: ZenoPlaySkus.STANDARD_MONTHLY
        val serverUrl = BuildConfig.BILLING_SERVER_URL.trim().trimEnd('/')

        if (!serverUrl.startsWith("https://")) {
            _state.value = PlayBillingUiState.PendingFallback(
                "Google Play to‘lovi qabul qilindi, lekin Node.js tekshiruv serveri URL manzili (BILLING_SERVER_URL) sozlanmagan. " +
                    "Sozlangach obuna server orqali tasdiqlanadi."
            )
            return
        }

        scope.launch {
            _state.value = PlayBillingUiState.VerifyingOnServer
            val verified = verifyWithServer(
                serverUrl = serverUrl,
                productId = sku,
                purchaseToken = purchase.purchaseToken,
                billingCycle = if (pendingYearlyBilling) "yearly" else "monthly",
            )
            verified.onSuccess { message ->
                val planName = pendingPlanContext?.second ?: "Premium"
                _state.value = PlayBillingUiState.Verified(planName, message)
            }.onFailure { err ->
                _state.value = PlayBillingUiState.Error(
                    err.message ?: "Server orqali to‘lovni tasdiqlashda xatolik yuz berdi."
                )
            }
        }
    }

    private suspend fun verifyWithServer(
        serverUrl: String,
        productId: String,
        purchaseToken: String,
        billingCycle: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val user = Firebase.auth.currentUser
                ?: return@withContext Result.failure(IllegalStateException("Foydalanuvchi tizimga kirmagan."))
            val idToken = user.getIdToken(false).await().token
                ?: return@withContext Result.failure(IllegalStateException("Sessiya tokeni olinmadi."))

            val payload = JSONObject()
                .put("productId", productId)
                .put("purchaseToken", purchaseToken)
                .put("packageName", appContext.packageName)
                .put("billingCycle", billingCycle)
                .toString()

            val request = Request.Builder()
                .url("$serverUrl/api/billing/verify")
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(bodyText) }.getOrNull()
                if (response.isSuccessful && json?.optBoolean("ok", false) == true) {
                    val msg = json.optString("message", "Google Play obunangiz tasdiqlandi va faollashtirildi!")
                    Result.success(msg)
                } else {
                    val errMsg = json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "Server tekshiruv xatosi (${response.code})"
                    Result.failure(IllegalStateException(errMsg))
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Server verify failed", e)
            Result.failure(IllegalStateException("Serverga ulanib bo‘lmadi: ${e.localizedMessage ?: "Xatolik"}"))
        }
    }

    private fun selectOffer(
        details: ProductDetails,
        yearlyBilling: Boolean,
    ): ProductDetails.SubscriptionOfferDetails? {
        val offers = details.subscriptionOfferDetails.orEmpty()
        if (offers.isEmpty()) return null
        val targetTag = if (yearlyBilling) ZenoPlaySkus.BASE_PLAN_YEARLY else ZenoPlaySkus.BASE_PLAN_MONTHLY
        return offers.firstOrNull { offer ->
            offer.basePlanId.equals(targetTag, ignoreCase = true) ||
                offer.offerTags.any { it.equals(targetTag, ignoreCase = true) }
        } ?: offers.first()
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun endConnection() {
        billingClient.endConnection()
    }

    private companion object {
        const val TAG = "PlayBillingManager"
    }
}
