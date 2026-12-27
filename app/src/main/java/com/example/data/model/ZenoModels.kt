package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ContentType(val labelUz: String) {
    LIVE("Jonli TV"),
    MOVIE("Film"),
    SERIES("Serial");

    companion object {
        fun fromRaw(raw: String): ContentType =
            entries.firstOrNull { it.name == raw } ?: MOVIE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "uz",
    val preferredQuality: String = "auto",
    val autoReconnect: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeviceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val osVersion: String = "",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val subtitle: String = "",
    val posterKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val episodeLabel: String = "",
    val posterKey: String = "",
    val watchedSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val watchedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContinueWatchingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val episodeLabel: String = "",
    val streamUrl: String = "",
    val posterKey: String = "",
    val positionSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val planName: String = "",
    val status: String = "TRIAL",
    val maxDevices: Long = 2L,
    val expiresAt: Timestamp? = null,
    val unlimited: Boolean = false,
    val promoCode: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val planName: String = "",
    val amountUzs: Long = 0L,
    val status: String = "PENDING",
    val provider: String = "checkout_request",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlanItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val durationDays: Long = 30L,
    val priceUzs: Long = 0L,
    val maxDevices: Long = 2L,
    val features: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChannelItem(
    @DocumentId val id: String = "",
    val providerStreamId: String = "",
    val name: String = "",
    val category: String = "",
    val channelNumber: Long = 1L,
    val badgeCode: String = "",
    val streamUrl: String = "",
    val qualityLabel: String = "HD",
    val catchupSupported: Boolean = false,
    val catchupDays: Long = 0L,
    val nowTitle: String = "",
    val nextTitle: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MovieItem(
    @DocumentId val id: String = "",
    val providerStreamId: String = "",
    val title: String = "",
    val description: String = "",
    val genre: String = "",
    val year: Long = 2025L,
    val durationMinutes: Long = 120L,
    val rating: Double = 8.0,
    val qualityLabel: String = "4K HDR",
    val posterKey: String = "hero",
    val streamUrl: String = "",
    val trailerUrl: String = "",
    val audioTracks: String = "O‘zbekcha, Ruscha, Inglizcha",
    val subtitleTracks: String = "O‘zbekcha, Ruscha",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SeriesItem(
    @DocumentId val id: String = "",
    val providerSeriesId: String = "",
    val title: String = "",
    val description: String = "",
    val genre: String = "",
    val year: Long = 2025L,
    val seasonsCount: Long = 1L,
    val rating: Double = 8.5,
    val posterKey: String = "drama",
    val streamUrl: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogItem(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorLabel: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class EpgProgram(
    val id: String,
    val title: String,
    val startTimeText: String,
    val endTimeText: String,
    val description: String,
    val current: Boolean = false,
    val progress: Float = 0f,
    val hasArchive: Boolean = false,
    val archiveOffsetMinutes: Int = 0,
)

data class EpisodeItem(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val durationMinutes: Int,
    val streamUrl: String,
)

data class PlayerRequest(
    val contentId: String,
    val contentType: ContentType,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val posterKey: String,
    val liveStream: Boolean = false,
    val startPositionSeconds: Long = 0L,
    val expectedDurationSeconds: Long = 5400L,
    val availableAudio: List<String> = listOf("O‘zbekcha", "Ruscha", "Inglizcha"),
    val availableSubtitles: List<String> = listOf("O‘zbekcha", "Ruscha", "O‘chirilgan"),
)
