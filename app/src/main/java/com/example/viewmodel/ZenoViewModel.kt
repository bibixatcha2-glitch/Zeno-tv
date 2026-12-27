package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.ZenoRepository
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
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryItem
import com.example.data.xtream.XtreamApiAdapter
import com.example.data.xtream.XtreamTestResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ZenoViewModel(
    private val repository: ZenoRepository,
    private val xtreamAdapter: XtreamApiAdapter,
    val currentUserId: String,
    val displayName: String,
    val email: String?,
    val emailVerified: Boolean,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(emailVerified && email == "bibixatcha2@gmail.com")
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _xtreamTesting = MutableStateFlow(false)
    val xtreamTesting: StateFlow<Boolean> = _xtreamTesting.asStateFlow()

    private val _xtreamResult = MutableStateFlow<XtreamTestResult?>(null)
    val xtreamResult: StateFlow<XtreamTestResult?> = _xtreamResult.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _promoLoading = MutableStateFlow(false)
    val promoLoading: StateFlow<Boolean> = _promoLoading.asStateFlow()

    private val _promoFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val promoFeedback: StateFlow<Pair<Boolean, String>?> = _promoFeedback.asStateFlow()

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Ma’lumotni yuklashda xatolik"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profile: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val subscription: StateFlow<UiState<SubscriptionInfo?>> =
        repository.observeSubscription(currentUserId).toUiState("subscription")

    val devices: StateFlow<UiState<List<DeviceItem>>> =
        repository.observeDevices(currentUserId).toUiState("devices")

    val favorites: StateFlow<UiState<List<FavoriteItem>>> =
        repository.observeFavorites(currentUserId).toUiState("favorites")

    val history: StateFlow<UiState<List<WatchHistoryItem>>> =
        repository.observeWatchHistory(currentUserId).toUiState("history")

    val continueWatching: StateFlow<UiState<List<ContinueWatchingItem>>> =
        repository.observeContinueWatching(currentUserId).toUiState("continue_watching")

    val payments: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observePayments(currentUserId).toUiState("payments")

    val plans: StateFlow<UiState<List<PlanItem>>> =
        repository.observePlans(currentUserId, includeInactive = _isAdmin.value).toUiState("plans")

    val channels: StateFlow<UiState<List<ChannelItem>>> =
        repository.observeChannels(currentUserId, includeUnpublished = _isAdmin.value).toUiState("channels")

    val movies: StateFlow<UiState<List<MovieItem>>> =
        repository.observeMovies(currentUserId, includeUnpublished = _isAdmin.value).toUiState("movies")

    val series: StateFlow<UiState<List<SeriesItem>>> =
        repository.observeSeries(currentUserId, includeUnpublished = _isAdmin.value).toUiState("series")

    val auditLogs: StateFlow<UiState<List<AuditLogItem>>> =
        if (_isAdmin.value) {
            repository.observeAuditLogs(currentUserId).toUiState("audit_logs")
        } else {
            MutableStateFlow<UiState<List<AuditLogItem>>>(UiState.Success(emptyList())).asStateFlow()
        }

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(displayName)
            val verifiedAdmin = repository.checkIsAdmin(currentUserId, email, emailVerified)
            _isAdmin.value = verifiedAdmin
        }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun toggleFavorite(
        contentId: String,
        contentType: ContentType,
        title: String,
        subtitle: String,
        posterKey: String,
        currentlyFavorite: Boolean,
    ) {
        viewModelScope.launch {
            repository.toggleFavorite(
                contentId, contentType, title, subtitle, posterKey, currentlyFavorite
            ).onSuccess {
                emitMessage(
                    if (currentlyFavorite) "Sevimlilardan olib tashlandi"
                    else "Sevimlilarga qo‘shildi"
                )
            }.onFailure {
                emitMessage("Saqlashda xatolik: ${it.localizedMessage ?: ""}")
            }
        }
    }

    fun savePlaybackProgress(
        contentId: String,
        contentType: ContentType,
        title: String,
        episodeLabel: String,
        streamUrl: String,
        posterKey: String,
        positionSeconds: Long,
        durationSeconds: Long,
    ) {
        viewModelScope.launch {
            repository.savePlaybackProgress(
                contentId = contentId,
                contentType = contentType,
                title = title,
                episodeLabel = episodeLabel,
                streamUrl = streamUrl,
                posterKey = posterKey,
                positionSeconds = positionSeconds,
                durationSeconds = durationSeconds,
            )
        }
    }

    fun removeDevice(deviceId: String) {
        viewModelScope.launch {
            repository.removeDevice(deviceId)
                .onSuccess { emitMessage("Qurilma ro‘yxatdan olib tashlandi") }
                .onFailure { emitMessage("Xatolik: ${it.localizedMessage ?: ""}") }
        }
    }

    fun clearHistory(items: List<WatchHistoryItem>) {
        viewModelScope.launch {
            repository.clearWatchHistory(items)
                .onSuccess { emitMessage("Tomosha tarixi tozalandi") }
                .onFailure { emitMessage("Xatolik: ${it.localizedMessage ?: ""}") }
        }
    }

    fun updatePreferences(quality: String, autoReconnect: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(quality, autoReconnect)
                .onSuccess { emitMessage("Sozlamalar saqlandi") }
                .onFailure { emitMessage("Saqlashda xatolik") }
        }
    }

    fun requestPlanCheckout(plan: PlanItem) {
        viewModelScope.launch {
            repository.createCheckoutRequest(plan)
                .onSuccess {
                    emitMessage("${plan.name} tarifi bo‘yicha to‘lov so‘rovi yaratildi (Kutilmoqda)")
                }
                .onFailure { emitMessage("So‘rov yuborishda xatolik") }
        }
    }

    fun clearPromoFeedback() {
        _promoFeedback.value = null
    }

    fun redeemPromoCode(rawCode: String) {
        viewModelScope.launch {
            _promoLoading.value = true
            _promoFeedback.value = null
            val result = repository.redeemPromoCode(
                rawCode = rawCode,
                isAdmin = _isAdmin.value,
                actorLabel = actorLabel
            )
            result.onSuccess { msg ->
                _promoFeedback.value = true to msg
                emitMessage(msg)
            }.onFailure { err ->
                val msg = err.message ?: "Promokodni faollashtirishda xatolik"
                _promoFeedback.value = false to msg
                emitMessage(msg)
            }
            _promoLoading.value = false
        }
    }

    // ---- Admin Actions ----

    private val actorLabel: String
        get() = email ?: displayName

    fun seedSampleCatalog() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            repository.seedInitialCatalog(actorLabel)
                .onSuccess { emitMessage("Namuna katalog Firestore bazasiga yuklandi!") }
                .onFailure { emitMessage("Katalog yuklashda xatolik: ${it.localizedMessage ?: ""}") }
            _isSeeding.value = false
        }
    }

    fun saveChannel(channel: ChannelItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.saveChannel(channel, actorLabel)
                .onSuccess { emitMessage("Kanal saqlandi") }
                .onFailure { emitMessage("Kanal saqlashda xatolik") }
        }
    }

    fun deleteChannel(channel: ChannelItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.deleteChannel(channel, actorLabel)
                .onSuccess { emitMessage("Kanal o‘chirildi") }
                .onFailure { emitMessage("O‘chirishda xatolik") }
        }
    }

    fun saveMovie(movie: MovieItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.saveMovie(movie, actorLabel)
                .onSuccess { emitMessage("Film saqlandi") }
                .onFailure { emitMessage("Film saqlashda xatolik") }
        }
    }

    fun deleteMovie(movie: MovieItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.deleteMovie(movie, actorLabel)
                .onSuccess { emitMessage("Film o‘chirildi") }
                .onFailure { emitMessage("O‘chirishda xatolik") }
        }
    }

    fun savePlan(plan: PlanItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.savePlan(plan, actorLabel)
                .onSuccess { emitMessage("Tarif saqlandi") }
                .onFailure { emitMessage("Tarif saqlashda xatolik") }
        }
    }

    fun deletePlan(plan: PlanItem) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.deletePlan(plan, actorLabel)
                .onSuccess { emitMessage("Tarif o‘chirildi") }
                .onFailure { emitMessage("O‘chirishda xatolik") }
        }
    }

    fun testXtreamConnection(serverUrl: String, username: String, password: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _xtreamTesting.value = true
            _xtreamResult.value = null
            _xtreamResult.value = xtreamAdapter.testConnection(serverUrl, username, password)
            _xtreamTesting.value = false
        }
    }

    private companion object {
        const val TAG = "ZenoViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
