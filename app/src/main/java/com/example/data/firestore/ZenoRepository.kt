package com.example.data.firestore

import android.os.Build
import com.example.data.model.AuditLogItem
import com.example.data.model.ChannelItem
import com.example.data.model.ContentType
import com.example.data.model.ContinueWatchingItem
import com.example.data.model.DeviceItem
import com.example.data.model.FavoriteItem
import com.example.data.model.MovieItem
import com.example.data.model.PaymentRecord
import com.example.data.model.PlanItem
import com.example.data.model.SeriesItem
import com.example.data.model.SubscriptionInfo
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryItem
import com.example.data.seed.SeedCatalog
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class ZenoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Iltimos, avval Google orqali tizimga kiring.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operation, path)
        }
        throw error
    }

    // ---- Realtime Streams ----

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(userId, OperationType.GET, "users/$userId")

    fun observeSubscription(userId: String): Flow<SubscriptionInfo?> =
        db.collection("users").document(userId).collection("subscription").document("current")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(SubscriptionInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(userId, OperationType.GET, "users/$userId/subscription/current")

    fun observeDevices(userId: String): Flow<List<DeviceItem>> =
        db.collection("users").document(userId).collection("devices")
            .snapshots()
            .map { snap ->
                snap.toObjects(DeviceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastActiveAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "users/$userId/devices")

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> =
        db.collection("users").document(userId).collection("favorites")
            .snapshots()
            .map { snap ->
                snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "users/$userId/favorites")

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryItem>> =
        db.collection("users").document(userId).collection("watch_history")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.watchedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "users/$userId/watch_history")

    fun observeContinueWatching(userId: String): Flow<List<ContinueWatchingItem>> =
        db.collection("users").document(userId).collection("continue_watching")
            .snapshots()
            .map { snap ->
                snap.toObjects(ContinueWatchingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "users/$userId/continue_watching")

    fun observePayments(userId: String): Flow<List<PaymentRecord>> =
        db.collection("users").document(userId).collection("payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "users/$userId/payments")

    fun observePlans(userId: String, includeInactive: Boolean): Flow<List<PlanItem>> {
        val query = if (includeInactive) {
            db.collection("plans")
        } else {
            db.collection("plans").whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(PlanItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "plans")
    }

    fun observeChannels(userId: String, includeUnpublished: Boolean): Flow<List<ChannelItem>> {
        val query = if (includeUnpublished) {
            db.collection("channels")
        } else {
            db.collection("channels").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ChannelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.channelNumber }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "channels")
    }

    fun observeMovies(userId: String, includeUnpublished: Boolean): Flow<List<MovieItem>> {
        val query = if (includeUnpublished) {
            db.collection("movies")
        } else {
            db.collection("movies").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(MovieItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.year }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "movies")
    }

    fun observeSeries(userId: String, includeUnpublished: Boolean): Flow<List<SeriesItem>> {
        val query = if (includeUnpublished) {
            db.collection("series")
        } else {
            db.collection("series").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(SeriesItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rating }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "series")
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLogItem>> =
        db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(userId, OperationType.LIST, "audit_logs")

    // ---- Session Bootstrap ----

    suspend fun ensureUserInitialized(displayName: String): Result<Unit> = runCatchingMutation(
        OperationType.WRITE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    ) {
        val uid = requireUserId()
        val safeName = displayName.trim().ifBlank { "ZENO Foydalanuvchi" }.take(100)
        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "preferredLanguage" to "uz",
                "preferredQuality" to "auto",
                "autoReconnect" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRef.set(payload).await()
        }

        // Initial trial subscription
        val subRef = userRef.collection("subscription").document("current")
        val subSnap = subRef.get().await()
        if (!subSnap.exists()) {
            val expires = Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000L)
            subRef.set(
                mapOf(
                    "userId" to uid,
                    "planId" to "trial",
                    "planName" to "Boshlang‘ich sinov (7 kun)",
                    "status" to "TRIAL",
                    "maxDevices" to 2L,
                    "expiresAt" to Timestamp(expires),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

        // Register current Android device
        val deviceId = safeDocId("${Build.MANUFACTURER}_${Build.MODEL}".lowercase())
        val devRef = userRef.collection("devices").document(deviceId)
        val devName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Qurilma" }.take(100)
        val osVer = "Android ${Build.VERSION.RELEASE ?: "14"}".take(40)
        val devSnap = devRef.get().await()
        if (!devSnap.exists()) {
            devRef.set(
                mapOf(
                    "userId" to uid,
                    "deviceName" to devName,
                    "platform" to "Android",
                    "osVersion" to osVer,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            devRef.update(
                mapOf(
                    "deviceName" to devName,
                    "osVersion" to osVer,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun updateUserPreferences(
        preferredQuality: String,
        autoReconnect: Boolean
    ): Result<Unit> = runCatchingMutation(
        OperationType.UPDATE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    ) {
        val uid = requireUserId()
        require(preferredQuality in listOf("auto", "1080p", "720p", "480p"))
        db.collection("users").document(uid).update(
            mapOf(
                "preferredQuality" to preferredQuality,
                "autoReconnect" to autoReconnect,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // ---- Favorites, Devices, History, Continue Watching ----

    suspend fun toggleFavorite(
        contentId: String,
        contentType: ContentType,
        title: String,
        subtitle: String,
        posterKey: String,
        currentlyFavorite: Boolean,
    ): Result<Unit> = runCatchingMutation(
        if (currentlyFavorite) OperationType.DELETE else OperationType.CREATE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/$contentId"
    ) {
        val uid = requireUserId()
        val favId = safeDocId("${contentType.name}_${contentId}")
        val favRef = db.collection("users").document(uid).collection("favorites").document(favId)
        if (currentlyFavorite) {
            favRef.delete().await()
        } else {
            favRef.set(
                mapOf(
                    "userId" to uid,
                    "contentId" to contentId.take(128),
                    "contentType" to contentType.name,
                    "title" to title.trim().ifBlank { "Kontent" }.take(140),
                    "subtitle" to subtitle.trim().take(140),
                    "posterKey" to posterKey.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun removeDevice(deviceId: String): Result<Unit> = runCatchingMutation(
        OperationType.DELETE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
    ) {
        val uid = requireUserId()
        require(deviceId.isNotBlank())
        db.collection("users").document(uid).collection("devices").document(deviceId).delete().await()
    }

    suspend fun savePlaybackProgress(
        contentId: String,
        contentType: ContentType,
        title: String,
        episodeLabel: String,
        streamUrl: String,
        posterKey: String,
        positionSeconds: Long,
        durationSeconds: Long,
    ): Result<Unit> = runCatchingMutation(
        OperationType.WRITE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}/continue_watching/$contentId"
    ) {
        val uid = requireUserId()
        val docId = safeDocId("${contentType.name}_${contentId}")
        val safePos = positionSeconds.coerceIn(0L, 100000L)
        val safeDur = durationSeconds.coerceIn(0L, 100000L)
        val safeTitle = title.trim().ifBlank { "Kontent" }.take(140)
        val safeUrl = streamUrl.trim().take(600)
        if (safeUrl.isEmpty()) return@runCatchingMutation

        val userRef = db.collection("users").document(uid)

        // Update history entry
        val histRef = userRef.collection("watch_history").document(docId)
        val histPayload = mapOf(
            "userId" to uid,
            "contentId" to contentId.take(128),
            "contentType" to contentType.name,
            "title" to safeTitle,
            "episodeLabel" to episodeLabel.take(80),
            "posterKey" to posterKey.take(300),
            "watchedSeconds" to safePos,
            "durationSeconds" to safeDur,
            "watchedAt" to FieldValue.serverTimestamp(),
        )
        histRef.set(histPayload).await()

        // Update continue watching for VOD / Series (not Live)
        if (contentType != ContentType.LIVE) {
            val cwRef = userRef.collection("continue_watching").document(docId)
            val cwSnap = cwRef.get().await()
            if (safeDur > 0L && safePos >= (safeDur * 0.95).toLong()) {
                if (cwSnap.exists()) cwRef.delete().await()
            } else {
                val cwPayload = mapOf(
                    "userId" to uid,
                    "contentId" to contentId.take(128),
                    "contentType" to contentType.name,
                    "title" to safeTitle,
                    "episodeLabel" to episodeLabel.take(80),
                    "streamUrl" to safeUrl,
                    "posterKey" to posterKey.take(300),
                    "positionSeconds" to safePos,
                    "durationSeconds" to safeDur,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                cwRef.set(cwPayload).await()
            }
        }
    }

    suspend fun clearWatchHistory(items: List<WatchHistoryItem>): Result<Unit> = runCatchingMutation(
        OperationType.DELETE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}/watch_history"
    ) {
        val uid = requireUserId()
        val batch = db.batch()
        val col = db.collection("users").document(uid).collection("watch_history")
        items.take(50).forEach { item ->
            if (item.id.isNotBlank()) {
                batch.delete(col.document(item.id))
            }
        }
        batch.commit().await()
    }

    suspend fun createCheckoutRequest(plan: PlanItem): Result<Unit> = runCatchingMutation(
        OperationType.CREATE,
        "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments"
    ) {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("payments").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "planId" to plan.id.ifBlank { "custom_plan" }.take(128),
                "planName" to plan.name.trim().ifBlank { "Tarif" }.take(80),
                "amountUzs" to plan.priceUzs.coerceIn(0L, 100_000_000L),
                "status" to "PENDING",
                "provider" to "checkout_request",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun redeemPromoCode(
        rawCode: String,
        isAdmin: Boolean,
        actorLabel: String,
    ): Result<String> {
        val code = rawCode.trim().lowercase()
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Iltimos, avval Google orqali tizimga kiring."))

        if (code.isBlank()) {
            return Result.failure(IllegalArgumentException("Promokodni kiriting."))
        }

        val userRef = db.collection("users").document(uid)
        val subRef = userRef.collection("subscription").document("current")

        return try {
            when (code) {
                OWNER_PROMO_CODE -> {
                    if (!isAdmin) {
                        return Result.failure(
                            SecurityException("Bu promokod faqat loyiha egasi uchun ruxsat etilgan.")
                        )
                    }
                    val batch = db.batch()
                    val redemptionRef = userRef.collection("promo_redemptions").document(OWNER_PROMO_CODE)
                    batch.set(
                        redemptionRef,
                        mapOf(
                            "userId" to uid,
                            "code" to OWNER_PROMO_CODE,
                            "planId" to "plan_premium",
                            "durationDays" to 0L,
                            "redeemedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.set(
                        subRef,
                        mapOf(
                            "userId" to uid,
                            "planId" to "plan_premium",
                            "planName" to "Premium (Cheksiz)",
                            "status" to "ACTIVE",
                            "maxDevices" to 5L,
                            "unlimited" to true,
                            "promoCode" to OWNER_PROMO_CODE,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.commit().await()
                    writeAuditLog(uid, actorLabel, "REDEEM_PROMO", "SUBSCRIPTION", "nukusweb1 → Premium (Cheksiz)")
                    Result.success("Tabriklaymiz! Premium (Cheksiz) obunangiz faollashtirildi.")
                }

                PUBLIC_PROMO_CODE -> {
                    val redemptionRef = userRef.collection("promo_redemptions").document(PUBLIC_PROMO_CODE)
                    val existingSnap = redemptionRef.get().await()
                    if (existingSnap.exists()) {
                        return Result.failure(
                            IllegalStateException("Siz bu promokoddan allaqachon foydalangansiz.")
                        )
                    }
                    // 30 days from now (slightly below 31d rules ceiling to absorb clock skew)
                    val expiresAt = Date(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000L)
                    val batch = db.batch()
                    batch.set(
                        redemptionRef,
                        mapOf(
                            "userId" to uid,
                            "code" to PUBLIC_PROMO_CODE,
                            "planId" to "plan_standard",
                            "durationDays" to 30L,
                            "redeemedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.set(
                        subRef,
                        mapOf(
                            "userId" to uid,
                            "planId" to "plan_standard",
                            "planName" to "Standard",
                            "status" to "ACTIVE",
                            "maxDevices" to 3L,
                            "unlimited" to false,
                            "promoCode" to PUBLIC_PROMO_CODE,
                            "expiresAt" to Timestamp(expiresAt),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    batch.commit().await()
                    Result.success("Tabriklaymiz! Standard tarifi 1 oyga (30 kun) bepul faollashtirildi.")
                }

                else -> Result.failure(IllegalArgumentException("Bunday promokod topilmadi."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/subscription/current")
            val msg = if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                "Bu promokodni faollashtirishga ruxsat yo‘q yoki allaqachon ishlatilgan."
            } else {
                e.localizedMessage ?: "Promokodni tekshirishda xatolik yuz berdi."
            }
            Result.failure(IllegalStateException(msg, e))
        }
    }

    // ---- Admin Operations (enforced by Firestore rules) ----

    companion object {
        const val OWNER_PROMO_CODE = "nukusweb1"
        const val PUBLIC_PROMO_CODE = "zenofree30"
    }

    suspend fun checkIsAdmin(userId: String, email: String?, emailVerified: Boolean): Boolean {
        if (emailVerified && email == "bibixatcha2@gmail.com") return true
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun seedInitialCatalog(actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.WRITE,
        "catalog_seed"
    ) {
        val uid = requireUserId()
        val batch = db.batch()

        SeedCatalog.defaultPlans.forEach { p ->
            batch.set(
                db.collection("plans").document(p.id),
                mapOf(
                    "name" to p.name,
                    "durationDays" to p.durationDays,
                    "priceUzs" to p.priceUzs,
                    "maxDevices" to p.maxDevices,
                    "features" to p.features,
                    "active" to p.active,
                    "sortOrder" to p.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        SeedCatalog.defaultChannels.forEach { c ->
            batch.set(
                db.collection("channels").document(c.id),
                mapOf(
                    "providerStreamId" to c.providerStreamId,
                    "name" to c.name,
                    "category" to c.category,
                    "channelNumber" to c.channelNumber,
                    "badgeCode" to c.badgeCode,
                    "streamUrl" to c.streamUrl,
                    "qualityLabel" to c.qualityLabel,
                    "catchupSupported" to c.catchupSupported,
                    "catchupDays" to c.catchupDays,
                    "nowTitle" to c.nowTitle,
                    "nextTitle" to c.nextTitle,
                    "published" to c.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        SeedCatalog.defaultMovies.forEach { m ->
            batch.set(
                db.collection("movies").document(m.id),
                mapOf(
                    "providerStreamId" to m.providerStreamId,
                    "title" to m.title,
                    "description" to m.description,
                    "genre" to m.genre,
                    "year" to m.year,
                    "durationMinutes" to m.durationMinutes,
                    "rating" to m.rating,
                    "qualityLabel" to m.qualityLabel,
                    "posterKey" to m.posterKey,
                    "streamUrl" to m.streamUrl,
                    "trailerUrl" to m.trailerUrl,
                    "audioTracks" to m.audioTracks,
                    "subtitleTracks" to m.subtitleTracks,
                    "published" to m.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        SeedCatalog.defaultSeries.forEach { s ->
            batch.set(
                db.collection("series").document(s.id),
                mapOf(
                    "providerSeriesId" to s.providerSeriesId,
                    "title" to s.title,
                    "description" to s.description,
                    "genre" to s.genre,
                    "year" to s.year,
                    "seasonsCount" to s.seasonsCount,
                    "rating" to s.rating,
                    "posterKey" to s.posterKey,
                    "streamUrl" to s.streamUrl,
                    "published" to s.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        val logRef = db.collection("audit_logs").document()
        batch.set(
            logRef,
            mapOf(
                "actorUid" to uid,
                "actorLabel" to actorLabel.ifBlank { "Admin" }.take(120),
                "action" to "SEED_CATALOG",
                "entityType" to "SYSTEM",
                "entityTitle" to "Namuna katalog yuklandi",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )

        batch.commit().await()
    }

    suspend fun saveChannel(channel: ChannelItem, actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.WRITE,
        "channels"
    ) {
        val uid = requireUserId()
        val isNew = channel.id.isBlank()
        val ref = if (isNew) db.collection("channels").document() else db.collection("channels").document(channel.id)
        val name = channel.name.trim().ifBlank { "Yangi kanal" }.take(120)
        val payload = mapOf(
            "providerStreamId" to channel.providerStreamId.ifBlank { "xt_${System.currentTimeMillis() % 100000}" }.take(100),
            "name" to name,
            "category" to channel.category.ifBlank { "Umumiy" }.take(60),
            "channelNumber" to channel.channelNumber.coerceIn(1L, 9999L),
            "badgeCode" to channel.badgeCode.ifBlank { name.take(3).uppercase() }.take(16),
            "streamUrl" to channel.streamUrl.ifBlank { SeedCatalog.STREAM_HLS_MUX }.take(600),
            "qualityLabel" to channel.qualityLabel.ifBlank { "HD" }.take(20),
            "catchupSupported" to channel.catchupSupported,
            "catchupDays" to if (channel.catchupSupported) channel.catchupDays.coerceIn(1L, 30L) else 0L,
            "nowTitle" to channel.nowTitle.take(160),
            "nextTitle" to channel.nextTitle.take(160),
            "published" to channel.published,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (isNew) {
            ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
        } else {
            ref.update(payload).await()
        }
        writeAuditLog(uid, actorLabel, if (isNew) "CREATE" else "UPDATE", "CHANNEL", name)
    }

    suspend fun deleteChannel(channel: ChannelItem, actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.DELETE,
        "channels/${channel.id}"
    ) {
        val uid = requireUserId()
        db.collection("channels").document(channel.id).delete().await()
        writeAuditLog(uid, actorLabel, "DELETE", "CHANNEL", channel.name)
    }

    suspend fun saveMovie(movie: MovieItem, actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.WRITE,
        "movies"
    ) {
        val uid = requireUserId()
        val isNew = movie.id.isBlank()
        val ref = if (isNew) db.collection("movies").document() else db.collection("movies").document(movie.id)
        val title = movie.title.trim().ifBlank { "Yangi film" }.take(140)
        val payload = mapOf(
            "providerStreamId" to movie.providerStreamId.ifBlank { "vod_${System.currentTimeMillis() % 100000}" }.take(100),
            "title" to title,
            "description" to movie.description.ifBlank { "Tavsif qo‘shilmagan." }.take(1000),
            "genre" to movie.genre.ifBlank { "Drama" }.take(60),
            "year" to movie.year.coerceIn(1900L, 2100L),
            "durationMinutes" to movie.durationMinutes.coerceIn(1L, 600L),
            "rating" to movie.rating.coerceIn(0.0, 10.0),
            "qualityLabel" to movie.qualityLabel.ifBlank { "FHD" }.take(20),
            "posterKey" to movie.posterKey.ifBlank { "hero" }.take(300),
            "streamUrl" to movie.streamUrl.ifBlank { SeedCatalog.STREAM_MP4_TEARS }.take(600),
            "trailerUrl" to movie.trailerUrl.take(600),
            "audioTracks" to movie.audioTracks.take(200),
            "subtitleTracks" to movie.subtitleTracks.take(200),
            "published" to movie.published,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (isNew) {
            ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
        } else {
            ref.update(payload).await()
        }
        writeAuditLog(uid, actorLabel, if (isNew) "CREATE" else "UPDATE", "MOVIE", title)
    }

    suspend fun deleteMovie(movie: MovieItem, actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.DELETE,
        "movies/${movie.id}"
    ) {
        val uid = requireUserId()
        db.collection("movies").document(movie.id).delete().await()
        writeAuditLog(uid, actorLabel, "DELETE", "MOVIE", movie.title)
    }

    suspend fun savePlan(plan: PlanItem, actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.WRITE,
        "plans"
    ) {
        val uid = requireUserId()
        val isNew = plan.id.isBlank()
        val ref = if (isNew) db.collection("plans").document() else db.collection("plans").document(plan.id)
        val name = plan.name.trim().ifBlank { "Tarif" }.take(80)
        val payload = mapOf(
            "name" to name,
            "durationDays" to plan.durationDays.coerceIn(1L, 3650L),
            "priceUzs" to plan.priceUzs.coerceIn(0L, 100_000_000L),
            "maxDevices" to plan.maxDevices.coerceIn(1L, 10L),
            "features" to plan.features.ifBlank { "Asosiy kirish" }.take(400),
            "active" to plan.active,
            "sortOrder" to plan.sortOrder.coerceIn(0L, 1000L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (isNew) {
            ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
        } else {
            ref.update(payload).await()
        }
        writeAuditLog(uid, actorLabel, if (isNew) "CREATE" else "UPDATE", "PLAN", name)
    }

    suspend fun deletePlan(plan: PlanItem, actorLabel: String): Result<Unit> = runCatchingMutation(
        OperationType.DELETE,
        "plans/${plan.id}"
    ) {
        val uid = requireUserId()
        db.collection("plans").document(plan.id).delete().await()
        writeAuditLog(uid, actorLabel, "DELETE", "PLAN", plan.name)
    }

    private suspend fun writeAuditLog(
        actorUid: String,
        actorLabel: String,
        action: String,
        entityType: String,
        entityTitle: String,
    ) {
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to actorUid,
                "actorLabel" to actorLabel.ifBlank { "Admin" }.take(120),
                "action" to action.take(60),
                "entityType" to entityType.take(40),
                "entityTitle" to entityTitle.take(160),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    private inline fun runCatchingMutation(
        operationType: OperationType,
        path: String,
        block: () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, operationType, path)
        Result.failure(e)
    }

    private fun safeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim('_')
        return cleaned.ifBlank { "item" }.take(96)
    }
}
