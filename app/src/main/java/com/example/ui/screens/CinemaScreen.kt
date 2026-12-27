package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EpisodeItem
import com.example.data.model.MovieItem
import com.example.data.model.SeriesItem
import com.example.data.seed.SeedCatalog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PosterCard
import com.example.ui.components.QualityBadge
import com.example.ui.components.ZenoArtworkImage
import com.example.ui.components.ZenoCenteredHeader
import com.example.ui.components.ZenoCircleIconButton
import com.example.ui.components.ZenoPillChip
import com.example.ui.theme.ZenoCtaDarkInk
import com.example.ui.theme.ZenoCtaWhite
import com.example.ui.theme.ZenoGold

@Composable
fun CinemaScreen(
    movies: List<MovieItem>,
    series: List<SeriesItem>,
    favoriteIds: Set<String>,
    onSelectMovie: (MovieItem) -> Unit,
    onSelectSeries: (SeriesItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var selectedGenre by remember { mutableStateOf("Barchasi") }

    val genres = remember(selectedTab, movies, series) {
        val list = if (selectedTab == 0) movies.map { it.genre } else series.map { it.genre }
        list.filter { it.isNotBlank() }.distinct()
    }

    val filteredMovies = remember(movies, searchQuery, selectedGenre) {
        movies.filter { m ->
            (searchQuery.isBlank() || m.title.contains(searchQuery, true) || m.genre.contains(searchQuery, true)) &&
                (selectedGenre == "Barchasi" || m.genre.equals(selectedGenre, true))
        }
    }

    val filteredSeries = remember(series, searchQuery, selectedGenre) {
        series.filter { s ->
            (searchQuery.isBlank() || s.title.contains(searchQuery, true) || s.genre.contains(searchQuery, true)) &&
                (selectedGenre == "Barchasi" || s.genre.equals(selectedGenre, true))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Centered title header matching mockup "Movies List"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_cinema),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.align(Alignment.Center)
            )
            ZenoCircleIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cinema_search_hint),
                onClick = { showSearch = !showSearch },
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.cinema_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("cinema_search_input")
            )
        }

        // Combined pill chip row: Filmlar | Seriallar | Genres (active solid crimson)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ZenoPillChip(
                    label = stringResource(R.string.cinema_tab_movies),
                    selected = selectedTab == 0 && selectedGenre == "Barchasi",
                    onClick = {
                        selectedTab = 0
                        selectedGenre = "Barchasi"
                    }
                )
            }
            item {
                ZenoPillChip(
                    label = stringResource(R.string.cinema_tab_series),
                    selected = selectedTab == 1 && selectedGenre == "Barchasi",
                    onClick = {
                        selectedTab = 1
                        selectedGenre = "Barchasi"
                    }
                )
            }
            items(genres) { genre ->
                ZenoPillChip(
                    label = genre,
                    selected = selectedGenre == genre,
                    onClick = { selectedGenre = genre }
                )
            }
        }

        if ((selectedTab == 0 && filteredMovies.isEmpty()) || (selectedTab == 1 && filteredSeries.isEmpty())) {
            EmptyStateView(
                message = stringResource(R.string.cinema_empty),
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (selectedTab == 0) {
                    items(filteredMovies, key = { it.id.ifBlank { it.providerStreamId } }) { movie ->
                        PosterCard(
                            title = movie.title,
                            subtitle = "${movie.year}",
                            posterKey = movie.posterKey,
                            rating = movie.rating,
                            badgeLabel = movie.qualityLabel,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectMovie(movie) }
                        )
                    }
                } else {
                    items(filteredSeries, key = { it.id.ifBlank { it.providerSeriesId } }) { item ->
                        PosterCard(
                            title = item.title,
                            subtitle = "${item.year} • ${item.seasonsCount} fasl",
                            posterKey = item.posterKey,
                            rating = item.rating,
                            badgeLabel = "${item.seasonsCount} FASL",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectSeries(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MovieDetailScreen(
    movie: MovieItem,
    isFavorite: Boolean,
    resumeSeconds: Long,
    onBack: () -> Unit,
    onPlay: (isTrailer: Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val durationText = formatDuration(movie.durationMinutes.toInt())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
            ) {
                ZenoArtworkImage(
                    posterKey = movie.posterKey,
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.35f to Color.Transparent,
                                    0.72f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                    1.0f to MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                ZenoCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart)
                )

                // Rating + Crisp White CTA Pill (matching reference Detail screen)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = ZenoGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${String.format("%.1f", movie.rating)} / 10",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        QualityBadge(label = movie.qualityLabel)
                    }

                    Button(
                        onClick = { onPlay(false) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZenoCtaWhite,
                            contentColor = ZenoCtaDarkInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("movie_watch_button")
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = ZenoCtaDarkInk
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (resumeSeconds > 30L) stringResource(R.string.detail_resume)
                            else stringResource(R.string.detail_watch),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ZenoCtaDarkInk
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Inline action row (+ Sevimlilar, Treyler, Audio)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailInlineAction(
                        icon = if (isFavorite) Icons.Rounded.Check else Icons.Rounded.Add,
                        label = if (isFavorite) "Saqlangan" else "Sevimlilar",
                        active = isFavorite,
                        onClick = onToggleFavorite
                    )
                    if (movie.trailerUrl.isNotBlank()) {
                        DetailInlineAction(
                            icon = Icons.Rounded.Theaters,
                            label = stringResource(R.string.detail_trailer),
                            active = false,
                            onClick = { onPlay(true) }
                        )
                    }
                    DetailInlineAction(
                        icon = Icons.Rounded.VolumeUp,
                        label = "Audio",
                        active = false,
                        onClick = { onPlay(false) }
                    )
                }

                // Inline Title | Genre · Duration (matching reference "Tron Legacy | Crime · 2h 4m")
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append(movie.title)
                        }
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                            append("  |  ")
                        }
                        withStyle(SpanStyle(color = ZenoGold, fontWeight = FontWeight.Medium)) {
                            append("${movie.genre} · $durationText")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = movie.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = ZenoGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${stringResource(R.string.detail_audio)}: ${movie.audioTracks}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = ZenoGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${stringResource(R.string.detail_subtitles)}: ${movie.subtitleTracks}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInlineAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) MaterialTheme.colorScheme.primary else Color.White,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SeriesDetailScreen(
    series: SeriesItem,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onPlayEpisode: (EpisodeItem) -> Unit,
    onToggleFavorite: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedSeason by remember { mutableIntStateOf(1) }
    val episodes = remember(series, selectedSeason) {
        SeedCatalog.buildEpisodesForSeries(series, selectedSeason)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                ZenoArtworkImage(
                    posterKey = series.posterKey,
                    contentDescription = series.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.4f to Color.Transparent,
                                    1.0f to MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                ZenoCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart)
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailInlineAction(
                        icon = if (isFavorite) Icons.Rounded.Check else Icons.Rounded.Add,
                        label = if (isFavorite) "Saqlangan" else "Sevimlilar",
                        active = isFavorite,
                        onClick = onToggleFavorite
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = ZenoGold, modifier = Modifier.size(16.dp))
                        Text("${String.format("%.1f", series.rating)} / 10", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    QualityBadge(label = "${series.seasonsCount} FASL")
                }

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append(series.title)
                        }
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                            append("  |  ")
                        }
                        withStyle(SpanStyle(color = ZenoGold, fontWeight = FontWeight.Medium)) {
                            append("${series.genre} · ${series.year}")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = series.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "${series.title} / Qismlar / $selectedSeason-fasl",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((1..series.seasonsCount.toInt().coerceAtLeast(1)).toList()) { season ->
                        ZenoPillChip(
                            label = stringResource(R.string.detail_season_label, season),
                            selected = selectedSeason == season,
                            onClick = { selectedSeason = season }
                        )
                    }
                }
            }
        }

        // Episode thumbnail rows with centered crimson circular Play button (matching reference!)
        items(episodes, key = { "${it.seasonNumber}_${it.episodeNumber}" }) { episode ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPlayEpisode(episode) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        ZenoArtworkImage(
                            posterKey = series.posterKey,
                            contentDescription = episode.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.34f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.detail_watch),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "F${episode.seasonNumber} : Q${episode.episodeNumber}  \"${episode.title}\"",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${episode.durationMinutes} daqiqa",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun formatDuration(minutes: Int): String {
    if (minutes <= 0) return "—"
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}s ${m}d" else "${m} daq"
}
