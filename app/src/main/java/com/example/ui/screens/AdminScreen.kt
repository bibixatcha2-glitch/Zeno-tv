package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AuditLogItem
import com.example.data.model.ChannelItem
import com.example.data.model.MovieItem
import com.example.data.model.PlanItem
import com.example.data.model.SeriesItem
import com.example.data.seed.SeedCatalog
import com.example.data.xtream.XtreamTestResult
import com.example.ui.components.QualityBadge
import com.example.ui.theme.ZenoSuccess
import com.example.ui.theme.ZenoWarning
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminScreen(
    channels: List<ChannelItem>,
    movies: List<MovieItem>,
    series: List<SeriesItem>,
    plans: List<PlanItem>,
    auditLogs: List<AuditLogItem>,
    isSeeding: Boolean,
    xtreamTesting: Boolean,
    xtreamResult: XtreamTestResult?,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveChannel: (ChannelItem) -> Unit,
    onDeleteChannel: (ChannelItem) -> Unit,
    onSaveMovie: (MovieItem) -> Unit,
    onDeleteMovie: (MovieItem) -> Unit,
    onSavePlan: (PlanItem) -> Unit,
    onDeletePlan: (PlanItem) -> Unit,
    onTestXtream: (serverUrl: String, username: String, password: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddChannelDialog by remember { mutableStateOf(false) }
    var showAddMovieDialog by remember { mutableStateOf(false) }
    var showAddPlanDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(R.string.admin_tab_dashboard),
        stringResource(R.string.admin_tab_catalog),
        stringResource(R.string.admin_tab_plans),
        stringResource(R.string.admin_tab_xtream),
        stringResource(R.string.admin_tab_audit),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.admin_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            QualityBadge(label = "ADMIN")
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminDashboardTab(
                channelsCount = channels.size,
                moviesCount = movies.size,
                seriesCount = series.size,
                plansCount = plans.size,
                auditCount = auditLogs.size,
                isSeeding = isSeeding,
                onSeedCatalog = onSeedCatalog
            )
            1 -> AdminCatalogTab(
                channels = channels,
                movies = movies,
                onAddChannel = { showAddChannelDialog = true },
                onDeleteChannel = onDeleteChannel,
                onAddMovie = { showAddMovieDialog = true },
                onDeleteMovie = onDeleteMovie
            )
            2 -> AdminPlansTab(
                plans = plans,
                onAddPlan = { showAddPlanDialog = true },
                onDeletePlan = onDeletePlan
            )
            3 -> AdminXtreamTab(
                isTesting = xtreamTesting,
                result = xtreamResult,
                onTest = onTestXtream
            )
            4 -> AdminAuditTab(logs = auditLogs)
        }
    }

    if (showAddChannelDialog) {
        AddChannelDialog(
            nextNumber = (channels.maxOfOrNull { it.channelNumber } ?: 0L) + 1L,
            onDismiss = { showAddChannelDialog = false },
            onSave = {
                onSaveChannel(it)
                showAddChannelDialog = false
            }
        )
    }

    if (showAddMovieDialog) {
        AddMovieDialog(
            onDismiss = { showAddMovieDialog = false },
            onSave = {
                onSaveMovie(it)
                showAddMovieDialog = false
            }
        )
    }

    if (showAddPlanDialog) {
        AddPlanDialog(
            sortOrder = plans.size.toLong() + 1L,
            onDismiss = { showAddPlanDialog = false },
            onSave = {
                onSavePlan(it)
                showAddPlanDialog = false
            }
        )
    }
}

@Composable
private fun AdminDashboardTab(
    channelsCount: Int,
    moviesCount: Int,
    seriesCount: Int,
    plansCount: Int,
    auditCount: Int,
    isSeeding: Boolean,
    onSeedCatalog: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Kanallar", channelsCount.toString(), Modifier.weight(1f))
                StatCard("Filmlar", moviesCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Seriallar", seriesCount.toString(), Modifier.weight(1f))
                StatCard("Tariflar", plansCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            StatCard("Audit yozuvlari", auditCount.toString(), Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = onSeedCatalog,
                enabled = !isSeeding,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_seed_button")
            ) {
                if (isSeeding) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.admin_seed_catalog))
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminCatalogTab(
    channels: List<ChannelItem>,
    movies: List<MovieItem>,
    onAddChannel: () -> Unit,
    onDeleteChannel: (ChannelItem) -> Unit,
    onAddMovie: () -> Unit,
    onDeleteMovie: (MovieItem) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onAddChannel, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kanal")
                }
                Button(onClick = onAddMovie, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Film")
                }
            }
        }
        item {
            Text("Live TV kanallari (${channels.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(channels, key = { it.id.ifBlank { it.providerStreamId } }) { ch ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.titleSmall)
                        Text("${ch.category} • ${ch.qualityLabel} • ID: ${ch.providerStreamId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (ch.id.isNotBlank()) {
                        IconButton(onClick = { onDeleteChannel(ch) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text("Filmlar (${movies.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(movies, key = { it.id.ifBlank { it.providerStreamId } }) { mv ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mv.title, style = MaterialTheme.typography.titleSmall)
                        Text("${mv.genre} • ${mv.year} • ${mv.qualityLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (mv.id.isNotBlank()) {
                        IconButton(onClick = { onDeleteMovie(mv) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPlansTab(
    plans: List<PlanItem>,
    onAddPlan: () -> Unit,
    onDeletePlan: (PlanItem) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(onClick = onAddPlan, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.admin_add_plan))
            }
        }
        items(plans, key = { it.id.ifBlank { it.name } }) { plan ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${plan.name} — ${plan.priceUzs} so‘m", style = MaterialTheme.typography.titleSmall)
                        Text("${plan.durationDays} kun • ${plan.maxDevices} qurilma", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(plan.features, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (plan.id.isNotBlank()) {
                        IconButton(onClick = { onDeletePlan(plan) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminXtreamTab(
    isTesting: Boolean,
    result: XtreamTestResult?,
    onTest: (String, String, String) -> Unit,
) {
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ZenoWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ZenoWarning.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = ZenoWarning)
                    Text(
                        stringResource(R.string.admin_xtream_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Xtream Server (https://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Login (username)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Parol") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(
                onClick = { onTest(serverUrl, username, password) },
                enabled = !isTesting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("xtream_test_button")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.admin_xtream_test))
                }
            }
        }
        if (result != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (result.success) ZenoSuccess else MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = result.message,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (result.success) ZenoSuccess else MaterialTheme.colorScheme.error
                        )
                        if (result.success) {
                            Text("Live: ${result.liveStreamsCount} kanal (${result.liveCategoriesCount} kat.)", style = MaterialTheme.typography.bodySmall)
                            Text("VOD: ${result.vodStreamsCount} film (${result.vodCategoriesCount} kat.)", style = MaterialTheme.typography.bodySmall)
                            Text("Seriallar: ${result.seriesCount} (${result.seriesCategoriesCount} kat.)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAuditTab(logs: List<AuditLogItem>) {
    val fmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (logs.isEmpty()) {
            item {
                Text(
                    "Audit jurnali hali bo‘sh.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(logs, key = { it.id.ifBlank { "${it.entityTitle}_${it.action}" } }) { log ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        QualityBadge(label = "${log.action} • ${log.entityType}")
                        val date = log.createdAt?.toDate()
                        if (date != null) {
                            Text(fmt.format(date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(log.entityTitle, style = MaterialTheme.typography.titleSmall)
                    Text("Kim tomonidan: ${log.actorLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AddChannelDialog(nextNumber: Long, onDismiss: () -> Unit, onSave: (ChannelItem) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Sport") }
    var streamUrl by remember { mutableStateOf(SeedCatalog.STREAM_HLS_MUX) }
    var nowTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_add_channel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Kanal nomi") }, singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("Kategoriya") }, singleLine = true)
                OutlinedTextField(nowTitle, { nowTitle = it }, label = { Text("Hozirgi ko‘rsatuv") }, singleLine = true)
                OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("Stream URL (https)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ChannelItem(
                            name = name.ifBlank { "Yangi Kanal" },
                            category = category.ifBlank { "Umumiy" },
                            channelNumber = nextNumber,
                            badgeCode = name.take(3).uppercase().ifBlank { "TV" },
                            streamUrl = streamUrl.ifBlank { SeedCatalog.STREAM_HLS_MUX },
                            qualityLabel = "FHD",
                            catchupSupported = true,
                            catchupDays = 3,
                            nowTitle = nowTitle.ifBlank { "Jonli efir" },
                            nextTitle = "Keyingi dastur",
                            published = true
                        )
                    )
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun AddMovieDialog(onDismiss: () -> Unit, onSave: (MovieItem) -> Unit) {
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Drama") }
    var desc by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf(SeedCatalog.STREAM_MP4_TEARS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_add_movie)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Film nomi") }, singleLine = true)
                OutlinedTextField(genre, { genre = it }, label = { Text("Janr") }, singleLine = true)
                OutlinedTextField(desc, { desc = it }, label = { Text("Tavsif") }, maxLines = 3)
                OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("Stream URL (https)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MovieItem(
                            title = title.ifBlank { "Yangi Film" },
                            genre = genre.ifBlank { "Drama" },
                            description = desc.ifBlank { "ZENO TV premyerasi." },
                            posterKey = "hero",
                            streamUrl = streamUrl.ifBlank { SeedCatalog.STREAM_MP4_TEARS },
                            published = true
                        )
                    )
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun AddPlanDialog(sortOrder: Long, onDismiss: () -> Unit, onSave: (PlanItem) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("49000") }
    var devices by remember { mutableStateOf("3") }
    var features by remember { mutableStateOf("Barcha Live TV + VOD • Full HD") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_add_plan)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Tarif nomi") }, singleLine = true)
                OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Narxi (so‘m)") }, singleLine = true)
                OutlinedTextField(devices, { devices = it.filter(Char::isDigit) }, label = { Text("Qurilmalar limiti") }, singleLine = true)
                OutlinedTextField(features, { features = it }, label = { Text("Imkoniyatlar") }, maxLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        PlanItem(
                            name = name.ifBlank { "Yangi tarif" },
                            durationDays = 30L,
                            priceUzs = price.toLongOrNull() ?: 39000L,
                            maxDevices = (devices.toLongOrNull() ?: 2L).coerceIn(1L, 10L),
                            features = features.ifBlank { "Asosiy kirish" },
                            active = true,
                            sortOrder = sortOrder
                        )
                    )
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
