package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelItem
import com.example.data.model.ContentType
import com.example.data.model.ContinueWatchingItem
import com.example.data.model.MovieItem
import com.example.data.model.SeriesItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.PosterCard
import com.example.ui.components.QualityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.ZenoArtworkImage
import com.example.ui.components.ZenoCircleIconButton
import com.example.ui.components.ZenoWordmark
import com.example.ui.theme.ZenoGold

@Composable
fun HomeScreen(
    movies: List<MovieItem>,
    series: List<SeriesItem>,
    channels: List<ChannelItem>,
    continueWatching: List<ContinueWatchingItem>,
    favoriteIds: Set<String>,
    isAdmin: Boolean,
    showSeedPrompt: Boolean,
    onPlayMovie: (MovieItem) -> Unit,
    onOpenMovieDetail: (MovieItem) -> Unit,
    onOpenSeriesDetail: (SeriesItem) -> Unit,
    onOpenChannel: (ChannelItem) -> Unit,
    onResumeItem: (ContinueWatchingItem) -> Unit,
    onToggleHeroFavorite: (MovieItem, Boolean) -> Unit,
    onNavigateToLive: () -> Unit,
    onNavigateToCinema: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onSeedCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroMovie = movies.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Hero Banner fading smoothly into pure OLED black
        if (heroMovie != null) {
            val isHeroFav = favoriteIds.contains("${ContentType.MOVIE.name}_${heroMovie.id}")
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(448.dp)
                ) {
                    ZenoArtworkImage(
                        posterKey = heroMovie.posterKey,
                        contentDescription = heroMovie.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                        0.30f to Color.Transparent,
                                        0.62f to MaterialTheme.colorScheme.background.copy(alpha = 0.76f),
                                        1.0f to MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )

                    // Sleek top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZenoWordmark()
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isAdmin) {
                                ZenoCircleIconButton(
                                    icon = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = stringResource(R.string.profile_admin),
                                    onClick = onNavigateToAdmin,
                                    modifier = Modifier.testTag("home_admin_button")
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable(onClick = onNavigateToLive)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LiveTv,
                                        contentDescription = stringResource(R.string.nav_live),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Live TV",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Bottom hero metadata + Crimson CTA
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QualityBadge(label = heroMovie.qualityLabel)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = ZenoGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${String.format("%.1f", heroMovie.rating)} / 10",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "•  ${heroMovie.year}  •  ${heroMovie.genre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = heroMovie.title,
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = heroMovie.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onPlayMovie(heroMovie) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("hero_watch_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.home_watch_now),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenMovieDetail(heroMovie) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Batafsil",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onToggleHeroFavorite(heroMovie, isHeroFav) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isHeroFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(R.string.detail_favorite_add),
                                        tint = if (isHeroFav) MaterialTheme.colorScheme.primary else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // One-tap Firestore seed banner for Admin on fresh DB
        if (isAdmin && showSeedPrompt) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, ZenoGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Katalog bo‘sh",
                                style = MaterialTheme.typography.titleSmall,
                                color = ZenoGold
                            )
                            Text(
                                text = "Namuna kanallar, filmlar va tariflarni bazaga yuklang",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onSeedCatalog,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("home_seed_button")
                        ) {
                            Text("Yuklash", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Continue Watching
        if (continueWatching.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = stringResource(R.string.home_continue_watching))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(continueWatching, key = { it.id.ifBlank { it.contentId } }) { item ->
                            ContinueWatchingCard(
                                item = item,
                                onClick = { onResumeItem(item) }
                            )
                        }
                    }
                }
            }
        }

        // Live Now Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.home_live_now),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onNavigateToLive
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(channels.take(6), key = { it.id.ifBlank { it.providerStreamId } }) { channel ->
                        val artwork = when (channel.category) {
                            "Sport" -> "sport"
                            "Kino" -> "hero"
                            "Hujjatli" -> "drama"
                            else -> "action"
                        }
                        Surface(
                            modifier = Modifier
                                .width(208.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenChannel(channel) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                ) {
                                    ZenoArtworkImage(
                                        posterKey = artwork,
                                        contentDescription = channel.name,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.28f))
                                    )
                                    LiveBadge(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    )
                                    QualityBadge(
                                        label = channel.qualityLabel,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .align(Alignment.Center)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = channel.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = channel.nowTitle.ifBlank { channel.category },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // New Movies
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.home_new_movies),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onNavigateToCinema
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(movies, key = { it.id.ifBlank { it.providerStreamId } }) { movie ->
                        PosterCard(
                            title = movie.title,
                            subtitle = "${movie.year} • ${movie.genre}",
                            posterKey = movie.posterKey,
                            rating = movie.rating,
                            badgeLabel = movie.qualityLabel,
                            onClick = { onOpenMovieDetail(movie) }
                        )
                    }
                }
            }
        }

        // Popular Series
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.home_popular_series),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onNavigateToCinema
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(series, key = { it.id.ifBlank { it.providerSeriesId } }) { item ->
                        PosterCard(
                            title = item.title,
                            subtitle = "${item.seasonsCount} fasl • ${item.genre}",
                            posterKey = item.posterKey,
                            rating = item.rating,
                            badgeLabel = "${item.seasonsCount} FASL",
                            onClick = { onOpenSeriesDetail(item) }
                        )
                    }
                }
            }
        }
    }
}
