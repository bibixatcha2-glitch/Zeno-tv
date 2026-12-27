package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.firestore.ZenoRepository
import com.example.data.model.ChannelItem
import com.example.data.model.ContentType
import com.example.data.model.MovieItem
import com.example.data.model.PlayerRequest
import com.example.data.model.SeriesItem
import com.example.data.model.UiState
import com.example.data.seed.SeedCatalog
import com.example.data.xtream.XtreamApiAdapter
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CinemaScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MovieDetailScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.theme.ZenoTheme
import com.example.viewmodel.ZenoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZenoTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    val context = LocalContext.current
    val firebaseAuth = remember {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        } catch (_: Exception) {
            null
        }
    }

    if (firebaseAuth == null) {
        ZenoGuestApp()
        return
    }

    var currentUser by remember { mutableStateOf(firebaseAuth.currentUser) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            ZenoAuthenticatedApp(user = user)
        }
    }
}

@Composable
private fun ZenoGuestApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlayer by remember { mutableStateOf<PlayerRequest?>(null) }
    var selectedMovie by remember { mutableStateOf<MovieItem?>(null) }
    var selectedSeries by remember { mutableStateOf<SeriesItem?>(null) }

    val movies = SeedCatalog.defaultMovies
    val series = SeedCatalog.defaultSeries
    val channels = SeedCatalog.defaultChannels
    val navTabs = remember {
        listOf(
            NavTab(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavTab(R.string.nav_live, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
            NavTab(R.string.nav_cinema, Icons.Rounded.Movie, Icons.Outlined.Movie, "nav_cinema"),
        )
    }

    activePlayer?.let { request ->
        PlayerScreen(
            request = request,
            defaultQuality = "auto",
            autoReconnect = true,
            onSaveProgress = { _, _ -> },
            onBack = { activePlayer = null },
        )
        return
    }

    selectedMovie?.let { movie ->
        MovieDetailScreen(
            movie = movie,
            isFavorite = false,
            resumeSeconds = 0L,
            onBack = { selectedMovie = null },
            onPlay = { trailer ->
                activePlayer = PlayerRequest(
                    contentId = movie.id.ifBlank { movie.providerStreamId },
                    contentType = ContentType.MOVIE,
                    title = movie.title,
                    subtitle = if (trailer) "Treyler" else "${movie.year} • ${movie.genre}",
                    streamUrl = if (trailer && movie.trailerUrl.isNotBlank()) movie.trailerUrl else movie.streamUrl,
                    posterKey = movie.posterKey,
                    liveStream = false,
                    expectedDurationSeconds = movie.durationMinutes * 60L,
                )
            },
            onToggleFavorite = {},
        )
        return
    }

    selectedSeries?.let { item ->
        SeriesDetailScreen(
            series = item,
            isFavorite = false,
            onBack = { selectedSeries = null },
            onPlayEpisode = { episode ->
                activePlayer = PlayerRequest(
                    contentId = "${item.id}_${episode.episodeNumber}",
                    contentType = ContentType.SERIES,
                    title = item.title,
                    subtitle = episode.title,
                    streamUrl = episode.streamUrl,
                    posterKey = item.posterKey,
                    liveStream = false,
                    expectedDurationSeconds = episode.durationMinutes * 60L,
                )
            },
            onToggleFavorite = {},
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            navTabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                IconButton(
                                    onClick = { selectedTab = idx },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
        ) { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navTabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> HomeScreen(
                        movies = movies,
                        series = series,
                        channels = channels,
                        continueWatching = emptyList(),
                        favoriteIds = emptySet(),
                        isAdmin = false,
                        showSeedPrompt = false,
                        onPlayMovie = { movie ->
                            activePlayer = PlayerRequest(
                                contentId = movie.id.ifBlank { movie.providerStreamId },
                                contentType = ContentType.MOVIE,
                                title = movie.title,
                                subtitle = "${movie.year} • ${movie.genre}",
                                streamUrl = movie.streamUrl,
                                posterKey = movie.posterKey,
                                liveStream = false,
                                expectedDurationSeconds = movie.durationMinutes * 60L,
                            )
                        },
                        onOpenMovieDetail = { selectedMovie = it },
                        onOpenSeriesDetail = { selectedSeries = it },
                        onOpenChannel = { channel -> activePlayer = channelToPlayerRequest(channel, null) },
                        onResumeItem = {},
                        onToggleHeroFavorite = { _, _ -> },
                        onNavigateToLive = { selectedTab = 1 },
                        onNavigateToCinema = { selectedTab = 2 },
                        onNavigateToAdmin = {},
                        onSeedCatalog = {},
                        modifier = Modifier.weight(1f),
                    )
                    1 -> LiveTvScreen(
                        channels = channels,
                        favoriteIds = emptySet(),
                        onPlayChannel = { channel, epg -> activePlayer = channelToPlayerRequest(channel, epg?.title) },
                        onToggleFavorite = { _, _ -> },
                        modifier = Modifier.weight(1f),
                    )
                    2 -> CinemaScreen(
                        movies = movies,
                        series = series,
                        favoriteIds = emptySet(),
                        onSelectMovie = { selectedMovie = it },
                        onSelectSeries = { selectedSeries = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private data class NavTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
private fun ZenoAuthenticatedApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ZenoViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ZenoViewModel(
                    repository = ZenoRepository(db),
                    xtreamAdapter = XtreamApiAdapter(),
                    currentUserId = user.uid,
                    displayName = user.displayName ?: user.email?.substringBefore("@") ?: "ZENO Foydalanuvchi",
                    email = user.email,
                    emailVerified = user.isEmailVerified,
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profileState by viewModel.profile.collectAsStateWithLifecycle()
    val subState by viewModel.subscription.collectAsStateWithLifecycle()
    val devicesState by viewModel.devices.collectAsStateWithLifecycle()
    val favState by viewModel.favorites.collectAsStateWithLifecycle()
    val histState by viewModel.history.collectAsStateWithLifecycle()
    val cwState by viewModel.continueWatching.collectAsStateWithLifecycle()
    val payState by viewModel.payments.collectAsStateWithLifecycle()
    val plansState by viewModel.plans.collectAsStateWithLifecycle()
    val channelsState by viewModel.channels.collectAsStateWithLifecycle()
    val moviesState by viewModel.movies.collectAsStateWithLifecycle()
    val seriesState by viewModel.series.collectAsStateWithLifecycle()
    val auditState by viewModel.auditLogs.collectAsStateWithLifecycle()
    val xtreamTesting by viewModel.xtreamTesting.collectAsStateWithLifecycle()
    val xtreamResult by viewModel.xtreamResult.collectAsStateWithLifecycle()
    val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()
    val promoLoading by viewModel.promoLoading.collectAsStateWithLifecycle()
    val promoFeedback by viewModel.promoFeedback.collectAsStateWithLifecycle()

    val firestoreChannels = (channelsState as? UiState.Success)?.data.orEmpty()
    val firestoreMovies = (moviesState as? UiState.Success)?.data.orEmpty()
    val firestoreSeries = (seriesState as? UiState.Success)?.data.orEmpty()
    val firestorePlans = (plansState as? UiState.Success)?.data.orEmpty()

    // Display rich curated showcase while fresh database is awaiting admin seeding
    val channels = firestoreChannels.ifEmpty { SeedCatalog.defaultChannels }
    val movies = firestoreMovies.ifEmpty { SeedCatalog.defaultMovies }
    val series = firestoreSeries.ifEmpty { SeedCatalog.defaultSeries }
    val plans = firestorePlans.ifEmpty { SeedCatalog.defaultPlans }
    val showSeedPrompt = isAdmin && channelsState is UiState.Success && firestoreChannels.isEmpty()

    val favorites = (favState as? UiState.Success)?.data.orEmpty()
    val favoriteIds = remember(favorites) {
        favorites.map { "${it.contentType}_${it.contentId}" }.toSet()
    }
    val history = (histState as? UiState.Success)?.data.orEmpty()
    val continueWatching = (cwState as? UiState.Success)?.data.orEmpty()
    val devices = (devicesState as? UiState.Success)?.data.orEmpty()
    val payments = (payState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditState as? UiState.Success)?.data.orEmpty()
    val profile = (profileState as? UiState.Success)?.data
    val subscription = (subState as? UiState.Success)?.data

    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlayer by remember { mutableStateOf<PlayerRequest?>(null) }
    var selectedMovie by remember { mutableStateOf<MovieItem?>(null) }
    var selectedSeries by remember { mutableStateOf<SeriesItem?>(null) }
    var showAdmin by remember { mutableStateOf(false) }

    val navTabs = remember {
        listOf(
            NavTab(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavTab(R.string.nav_live, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
            NavTab(R.string.nav_cinema, Icons.Rounded.Movie, Icons.Outlined.Movie, "nav_cinema"),
            NavTab(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
        )
    }

    // Full-screen player overlay
    val playerReq = activePlayer
    if (playerReq != null) {
        PlayerScreen(
            request = playerReq,
            defaultQuality = profile?.preferredQuality ?: "auto",
            autoReconnect = profile?.autoReconnect ?: true,
            onSaveProgress = { pos, dur ->
                viewModel.savePlaybackProgress(
                    contentId = playerReq.contentId,
                    contentType = playerReq.contentType,
                    title = playerReq.title,
                    episodeLabel = playerReq.subtitle,
                    streamUrl = playerReq.streamUrl,
                    posterKey = playerReq.posterKey,
                    positionSeconds = pos,
                    durationSeconds = dur,
                )
            },
            onBack = { activePlayer = null }
        )
        return
    }

    // Sub-screens
    if (showAdmin && isAdmin) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { inner ->
            Box(Modifier.padding(inner)) {
                AdminScreen(
                    channels = firestoreChannels,
                    movies = firestoreMovies,
                    series = firestoreSeries,
                    plans = firestorePlans,
                    auditLogs = auditLogs,
                    isSeeding = isSeeding,
                    xtreamTesting = xtreamTesting,
                    xtreamResult = xtreamResult,
                    onBack = { showAdmin = false },
                    onSeedCatalog = viewModel::seedSampleCatalog,
                    onSaveChannel = viewModel::saveChannel,
                    onDeleteChannel = viewModel::deleteChannel,
                    onSaveMovie = viewModel::saveMovie,
                    onDeleteMovie = viewModel::deleteMovie,
                    onSavePlan = viewModel::savePlan,
                    onDeletePlan = viewModel::deletePlan,
                    onTestXtream = viewModel::testXtreamConnection
                )
            }
        }
        return
    }

    val movieDetail = selectedMovie
    if (movieDetail != null) {
        val resumeSec = continueWatching.firstOrNull { it.contentId == movieDetail.id }?.positionSeconds ?: 0L
        val isFav = favoriteIds.contains("${ContentType.MOVIE.name}_${movieDetail.id}")
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { inner ->
            Box(Modifier.padding(inner)) {
                MovieDetailScreen(
                    movie = movieDetail,
                    isFavorite = isFav,
                    resumeSeconds = resumeSec,
                    onBack = { selectedMovie = null },
                    onPlay = { isTrailer ->
                        activePlayer = PlayerRequest(
                            contentId = movieDetail.id.ifBlank { movieDetail.providerStreamId },
                            contentType = ContentType.MOVIE,
                            title = if (isTrailer) "${movieDetail.title} (Treyler)" else movieDetail.title,
                            subtitle = "${movieDetail.year} • ${movieDetail.genre}",
                            streamUrl = if (isTrailer && movieDetail.trailerUrl.isNotBlank()) movieDetail.trailerUrl else movieDetail.streamUrl,
                            posterKey = movieDetail.posterKey,
                            liveStream = false,
                            startPositionSeconds = if (isTrailer) 0L else resumeSec,
                            expectedDurationSeconds = movieDetail.durationMinutes * 60L
                        )
                    },
                    onToggleFavorite = {
                        viewModel.toggleFavorite(
                            contentId = movieDetail.id.ifBlank { movieDetail.providerStreamId },
                            contentType = ContentType.MOVIE,
                            title = movieDetail.title,
                            subtitle = movieDetail.genre,
                            posterKey = movieDetail.posterKey,
                            currentlyFavorite = isFav
                        )
                    }
                )
            }
        }
        return
    }

    val seriesDetail = selectedSeries
    if (seriesDetail != null) {
        val isFav = favoriteIds.contains("${ContentType.SERIES.name}_${seriesDetail.id}")
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { inner ->
            Box(Modifier.padding(inner)) {
                SeriesDetailScreen(
                    series = seriesDetail,
                    isFavorite = isFav,
                    onBack = { selectedSeries = null },
                    onPlayEpisode = { ep ->
                        activePlayer = PlayerRequest(
                            contentId = "${seriesDetail.id}_s${ep.seasonNumber}e${ep.episodeNumber}",
                            contentType = ContentType.SERIES,
                            title = seriesDetail.title,
                            subtitle = "${ep.seasonNumber}-fasl, ${ep.episodeNumber}-qism — ${ep.title}",
                            streamUrl = ep.streamUrl,
                            posterKey = seriesDetail.posterKey,
                            liveStream = false,
                            expectedDurationSeconds = ep.durationMinutes * 60L
                        )
                    },
                    onToggleFavorite = {
                        viewModel.toggleFavorite(
                            contentId = seriesDetail.id.ifBlank { seriesDetail.providerSeriesId },
                            contentType = ContentType.SERIES,
                            title = seriesDetail.title,
                            subtitle = seriesDetail.genre,
                            posterKey = seriesDetail.posterKey,
                            currentlyFavorite = isFav
                        )
                    }
                )
            }
        }
        return
    }

    // Main Adaptive Shell (NavigationRail for tablets, NavigationBar for phones)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navTabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                IconButton(
                                    onClick = { selectedTab = idx },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(tab.testTag)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0))
                    ) {
                        navTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> HomeScreen(
                        movies = movies,
                        series = series,
                        channels = channels,
                        continueWatching = continueWatching,
                        favoriteIds = favoriteIds,
                        isAdmin = isAdmin,
                        showSeedPrompt = showSeedPrompt,
                        onPlayMovie = { mv ->
                            activePlayer = PlayerRequest(
                                contentId = mv.id.ifBlank { mv.providerStreamId },
                                contentType = ContentType.MOVIE,
                                title = mv.title,
                                subtitle = "${mv.year} • ${mv.genre}",
                                streamUrl = mv.streamUrl,
                                posterKey = mv.posterKey,
                                liveStream = false,
                                expectedDurationSeconds = mv.durationMinutes * 60L
                            )
                        },
                        onOpenMovieDetail = { selectedMovie = it },
                        onOpenSeriesDetail = { selectedSeries = it },
                        onOpenChannel = { ch ->
                            activePlayer = channelToPlayerRequest(ch, null)
                        },
                        onResumeItem = { item ->
                            activePlayer = PlayerRequest(
                                contentId = item.contentId,
                                contentType = ContentType.fromRaw(item.contentType),
                                title = item.title,
                                subtitle = item.episodeLabel,
                                streamUrl = item.streamUrl,
                                posterKey = item.posterKey,
                                liveStream = false,
                                startPositionSeconds = item.positionSeconds,
                                expectedDurationSeconds = item.durationSeconds.coerceAtLeast(3600L)
                            )
                        },
                        onToggleHeroFavorite = { mv, isFav ->
                            viewModel.toggleFavorite(
                                contentId = mv.id.ifBlank { mv.providerStreamId },
                                contentType = ContentType.MOVIE,
                                title = mv.title,
                                subtitle = mv.genre,
                                posterKey = mv.posterKey,
                                currentlyFavorite = isFav
                            )
                        },
                        onNavigateToLive = { selectedTab = 1 },
                        onNavigateToCinema = { selectedTab = 2 },
                        onNavigateToAdmin = { showAdmin = true },
                        onSeedCatalog = viewModel::seedSampleCatalog,
                        modifier = Modifier.weight(1f)
                    )

                    1 -> LiveTvScreen(
                        channels = channels,
                        favoriteIds = favoriteIds,
                        onPlayChannel = { ch, epg ->
                            activePlayer = channelToPlayerRequest(ch, epg?.title)
                        },
                        onToggleFavorite = { ch, isFav ->
                            viewModel.toggleFavorite(
                                contentId = ch.id.ifBlank { ch.providerStreamId },
                                contentType = ContentType.LIVE,
                                title = ch.name,
                                subtitle = ch.category,
                                posterKey = if (ch.category == "Sport") "sport" else "hero",
                                currentlyFavorite = isFav
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    2 -> CinemaScreen(
                        movies = movies,
                        series = series,
                        favoriteIds = favoriteIds,
                        onSelectMovie = { selectedMovie = it },
                        onSelectSeries = { selectedSeries = it },
                        modifier = Modifier.weight(1f)
                    )

                    3 -> ProfileScreen(
                        displayName = viewModel.displayName,
                        email = viewModel.email,
                        profile = profile,
                        subscription = subscription,
                        plans = plans,
                        payments = payments,
                        devices = devices,
                        favorites = favorites,
                        history = history,
                        isAdmin = isAdmin,
                        onSelectPlan = viewModel::requestPlanCheckout,
                        promoLoading = promoLoading,
                        promoFeedback = promoFeedback,
                        onRedeemPromo = viewModel::redeemPromoCode,
                        onClearPromoFeedback = viewModel::clearPromoFeedback,
                        onRemoveDevice = viewModel::removeDevice,
                        onClearHistory = viewModel::clearHistory,
                        onUpdatePreferences = viewModel::updatePreferences,
                        onOpenAdmin = { showAdmin = true },
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun channelToPlayerRequest(channel: ChannelItem, archiveTitle: String?): PlayerRequest =
    PlayerRequest(
        contentId = channel.id.ifBlank { channel.providerStreamId },
        contentType = ContentType.LIVE,
        title = channel.name,
        subtitle = if (archiveTitle != null) "Arxiv: $archiveTitle" else channel.nowTitle,
        streamUrl = channel.streamUrl,
        posterKey = if (channel.category == "Sport") "sport" else "hero",
        liveStream = archiveTitle == null,
    )
