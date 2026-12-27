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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DeviceItem
import com.example.data.model.FavoriteItem
import com.example.data.model.PaymentRecord
import com.example.data.model.PlanItem
import com.example.data.model.SubscriptionInfo
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryItem
import com.example.billing.PlayBillingUiState
import com.example.ui.components.PlayBillingPurchaseSheet
import com.example.ui.components.QualityBadge
import com.example.ui.components.ZenoCenteredHeader
import com.example.ui.components.ZenoMenuRow
import com.example.ui.components.ZenoPillChip
import com.example.ui.theme.ZenoGold
import com.example.ui.theme.ZenoGoldBorder
import com.example.ui.theme.ZenoSuccess
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

private enum class ProfileSubView {
    MAIN, PLANS, DEVICES, FAVORITES, HISTORY, SETTINGS
}

@Composable
fun ProfileScreen(
    displayName: String,
    email: String?,
    profile: UserProfile?,
    subscription: SubscriptionInfo?,
    plans: List<PlanItem>,
    payments: List<PaymentRecord>,
    devices: List<DeviceItem>,
    favorites: List<FavoriteItem>,
    history: List<WatchHistoryItem>,
    isAdmin: Boolean,
    billingState: PlayBillingUiState,
    isBillingServerConfigured: Boolean,
    localizedPriceForPlan: (PlanItem, Boolean) -> String?,
    onLaunchPlayBilling: (PlanItem, Boolean) -> Unit,
    onResetBillingState: () -> Unit,
    promoLoading: Boolean,
    promoFeedback: Pair<Boolean, String>?,
    onSelectPlan: (PlanItem) -> Unit,
    onRedeemPromo: (String) -> Unit,
    onClearPromoFeedback: () -> Unit,
    onRemoveDevice: (String) -> Unit,
    onClearHistory: (List<WatchHistoryItem>) -> Unit,
    onUpdatePreferences: (quality: String, autoReconnect: Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var subView by remember { mutableStateOf(ProfileSubView.MAIN) }
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    val moneyFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val maxDevices = (subscription?.maxDevices ?: 2L).toInt()
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "Z" }

    val planLabel = when {
        subscription?.unlimited == true -> "Premium • Cheksiz"
        !subscription?.planName.isNullOrBlank() -> subscription?.planName ?: "Sinov"
        else -> "Sinov"
    }

    when (subView) {
        ProfileSubView.PLANS -> {
            BackHandler {
                onClearPromoFeedback()
                subView = ProfileSubView.MAIN
            }
            PlansSubScreen(
                plans = plans,
                subscription = subscription,
                payments = payments,
                devicesCount = devices.size,
                maxDevices = maxDevices,
                dateFmt = dateFmt,
                moneyFmt = moneyFmt,
                isAdmin = isAdmin,
                billingState = billingState,
                isBillingServerConfigured = isBillingServerConfigured,
                localizedPriceForPlan = localizedPriceForPlan,
                onLaunchPlayBilling = onLaunchPlayBilling,
                onResetBillingState = onResetBillingState,
                promoLoading = promoLoading,
                promoFeedback = promoFeedback,
                onBack = {
                    onClearPromoFeedback()
                    onResetBillingState()
                    subView = ProfileSubView.MAIN
                },
                onSelectPlan = onSelectPlan,
                onRedeemPromo = onRedeemPromo,
                modifier = modifier
            )
            return
        }

        ProfileSubView.DEVICES -> {
            BackHandler { subView = ProfileSubView.MAIN }
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ZenoCenteredHeader(
                    title = stringResource(R.string.profile_devices),
                    onBack = { subView = ProfileSubView.MAIN }
                )
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.profile_device_limit, devices.size, maxDevices),
                            style = MaterialTheme.typography.labelLarge,
                            color = ZenoGold
                        )
                    }
                    if (devices.isEmpty()) {
                        item {
                            Text(
                                "Qurilmalar hali qayd etilmagan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(devices, key = { it.id.ifBlank { it.deviceName } }) { dev ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = ZenoGold)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.deviceName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "${dev.platform} • ${dev.osVersion}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (devices.size > 1) {
                                        IconButton(onClick = { onRemoveDevice(dev.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ZenoSuccess, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        ProfileSubView.FAVORITES -> {
            BackHandler { subView = ProfileSubView.MAIN }
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ZenoCenteredHeader(
                    title = stringResource(R.string.profile_favorites),
                    onBack = { subView = ProfileSubView.MAIN }
                )
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (favorites.isEmpty()) {
                        item {
                            Text(
                                "Sevimli kanal yoki filmlarni yurakcha tugmasi bilan saqlang.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(favorites, key = { it.id.ifBlank { it.contentId } }) { fav ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fav.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(fav.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    QualityBadge(label = fav.contentType)
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        ProfileSubView.HISTORY -> {
            BackHandler { subView = ProfileSubView.MAIN }
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ZenoCenteredHeader(
                    title = stringResource(R.string.profile_history),
                    onBack = { subView = ProfileSubView.MAIN }
                )
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (history.isNotEmpty()) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onClearHistory(history) }) {
                                    Text(stringResource(R.string.profile_clear_history), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    if (history.isEmpty()) {
                        item {
                            Text(
                                "Hozircha tomosha tarixi bo‘sh.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(history, key = { it.id.ifBlank { it.contentId } }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
                                    Text(
                                        "${item.watchedSeconds / 60} daq",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZenoGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        ProfileSubView.SETTINGS -> {
            BackHandler { subView = ProfileSubView.MAIN }
            var selectedQuality by remember(profile) { mutableStateOf(profile?.preferredQuality ?: "auto") }
            var autoReconnect by remember(profile) { mutableStateOf(profile?.autoReconnect ?: true) }
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ZenoCenteredHeader(
                    title = stringResource(R.string.profile_settings),
                    onBack = { subView = ProfileSubView.MAIN }
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Video sifati", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("auto", "1080p", "720p", "480p").forEach { q ->
                                    ZenoPillChip(
                                        label = q.uppercase(),
                                        selected = selectedQuality == q,
                                        onClick = {
                                            selectedQuality = q
                                            onUpdatePreferences(q, autoReconnect)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Internet uzilganda qayta ulanish", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Switch(
                                checked = autoReconnect,
                                onCheckedChange = {
                                    autoReconnect = it
                                    onUpdatePreferences(selectedQuality, it)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = ZenoGold)
                            Column {
                                Text(stringResource(R.string.profile_language_uz), style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text(
                                    stringResource(R.string.profile_language_soon),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            return
        }

        ProfileSubView.MAIN -> Unit
    }

    // MAIN Profile screen matching luxury reference mockup
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZenoCenteredHeader(title = stringResource(R.string.nav_profile))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    if (!email.isNullOrBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isAdmin || subscription?.unlimited == true) {
                            ZenoGold.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isAdmin || subscription?.unlimited == true) {
                                ZenoGoldBorder
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            }
                        )
                    ) {
                        Text(
                            text = if (isAdmin) "● ADMIN" else "● $planLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isAdmin || subscription?.unlimited == true) ZenoGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (isAdmin) {
                item {
                    ZenoMenuRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = stringResource(R.string.profile_admin),
                        trailingBadge = "PANEL",
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("profile_admin_card")
                    )
                }
            }

            item {
                ZenoMenuRow(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = stringResource(R.string.profile_subscription),
                    trailingBadge = planLabel,
                    onClick = { subView = ProfileSubView.PLANS },
                    modifier = Modifier.testTag("profile_plans_row")
                )
            }
            item {
                ZenoMenuRow(
                    icon = Icons.Rounded.Devices,
                    title = stringResource(R.string.profile_devices),
                    trailingBadge = "${devices.size}/$maxDevices",
                    onClick = { subView = ProfileSubView.DEVICES }
                )
            }
            item {
                ZenoMenuRow(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = stringResource(R.string.profile_favorites),
                    trailingBadge = if (favorites.isNotEmpty()) "${favorites.size}" else null,
                    onClick = { subView = ProfileSubView.FAVORITES }
                )
            }
            item {
                ZenoMenuRow(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.profile_history),
                    trailingBadge = if (history.isNotEmpty()) "${history.size}" else null,
                    onClick = { subView = ProfileSubView.HISTORY }
                )
            }
            item {
                ZenoMenuRow(
                    icon = Icons.Rounded.Subtitles,
                    title = "Audio va sifat",
                    trailingBadge = (profile?.preferredQuality ?: "auto").uppercase(),
                    onClick = { subView = ProfileSubView.SETTINGS }
                )
            }
            item {
                Spacer(Modifier.height(6.dp))
                ZenoMenuRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = stringResource(R.string.profile_sign_out),
                    highlighted = true,
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PlansSubScreen(
    plans: List<PlanItem>,
    subscription: SubscriptionInfo?,
    payments: List<PaymentRecord>,
    devicesCount: Int,
    maxDevices: Int,
    dateFmt: SimpleDateFormat,
    moneyFmt: NumberFormat,
    isAdmin: Boolean,
    billingState: PlayBillingUiState,
    isBillingServerConfigured: Boolean,
    localizedPriceForPlan: (PlanItem, Boolean) -> String?,
    onLaunchPlayBilling: (PlanItem, Boolean) -> Unit,
    onResetBillingState: () -> Unit,
    promoLoading: Boolean,
    promoFeedback: Pair<Boolean, String>?,
    onBack: () -> Unit,
    onSelectPlan: (PlanItem) -> Unit,
    onRedeemPromo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var yearlyBilling by remember { mutableStateOf(false) }
    var selectedIdx by remember { mutableStateOf(1.coerceAtMost((plans.size - 1).coerceAtLeast(0))) }
    var promoInput by remember { mutableStateOf("") }
    var checkoutPlan by remember { mutableStateOf<PlanItem?>(null) }

    val displayPlans = plans.take(3)
    val activePlan = displayPlans.getOrNull(selectedIdx) ?: plans.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZenoCenteredHeader(
            title = "Tarifni tanlang",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "1 hafta bepul sinab ko‘ring",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Istalgan vaqt bekor qilish",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Promo Code Card right inside subscription screen
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, ZenoGoldBorder.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ConfirmationNumber,
                                contentDescription = null,
                                tint = ZenoGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Promokod bormi?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = promoInput,
                                onValueChange = { promoInput = it.trim() },
                                placeholder = { Text("Promokodni kiriting") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ZenoGold,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("promo_code_input")
                            )
                            Button(
                                onClick = { onRedeemPromo(promoInput) },
                                enabled = !promoLoading && promoInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("promo_apply_button")
                            ) {
                                if (promoLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Qo‘llash", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        AnimatedVisibility(visible = promoFeedback != null) {
                            val (ok, message) = promoFeedback ?: (false to "")
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ok) ZenoSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (ok) ZenoSuccess.copy(alpha = 0.55f) else MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                )
                            ) {
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) ZenoSuccess else MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Text(
                            text = if (isAdmin) {
                                "Foydalanuvchilar uchun: ZENOFREE30 (Standard • 1 oy bepul)"
                            } else {
                                "1 oy bepul Standard tarifi: ZENOFREE30"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Segmented Monthly / Yearly pill toggle
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(false to "Oylik", true to "Yillik").forEach { (isYearly, label) ->
                            val selected = yearlyBilling == isYearly
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                        else Color.Transparent
                                    )
                                    .clickable { yearlyBilling = isYearly }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (displayPlans.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        displayPlans.forEachIndexed { idx, plan ->
                            val selected = selectedIdx == idx
                            val shownPrice = if (yearlyBilling) (plan.priceUzs * 10L) else plan.priceUzs
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedIdx = idx },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp, horizontal = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = plan.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${moneyFmt.format(shownPrice)} so‘m",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                    Text(
                                        text = if (yearlyBilling) "yiliga" else "/ ${plan.durationDays} kun",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activePlan != null) {
                val summaryPrice = if (yearlyBilling) (activePlan.priceUzs * 10L) else activePlan.priceUzs
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.2.dp, ZenoGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${moneyFmt.format(summaryPrice)} so‘m",
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "${activePlan.name} • ${if (yearlyBilling) "Yillik" else "Oylik"} paket",
                                style = MaterialTheme.typography.titleSmall,
                                color = ZenoGold
                            )
                            Spacer(Modifier.height(2.dp))
                            val featureLines = listOf(
                                "Cheksiz Live TV, filmlar va seriallar",
                                "Yangi qo‘shilgan qismlar va EPG arxiv",
                                "Bir vaqtda ${activePlan.maxDevices} ta qurilmada tomosha",
                                activePlan.features.ifBlank { "4K / Full HD sifat" }
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                featureLines.forEach { feat ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = ZenoGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = feat,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onResetBillingState()
                                    checkoutPlan = activePlan
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("plan_subscribe_button")
                            ) {
                                Text(
                                    text = "Google Play orqali obuna bo‘lish",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Current active status & note
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val exp = subscription?.expiresAt?.toDate()
                    val statusLine = when {
                        subscription?.unlimited == true -> "Amal qilish muddati: Cheksiz"
                        exp != null -> "Amal qilish muddati: ${dateFmt.format(exp)}"
                        else -> null
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (subscription?.unlimited == true) ZenoGoldBorder else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Joriy holat: ${subscription?.planName?.ifBlank { "Sinov" } ?: "Sinov"} • ${stringResource(R.string.profile_device_limit, devicesCount, maxDevices)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (subscription?.unlimited == true) ZenoGold else ZenoSuccess
                            )
                            if (statusLine != null) {
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (subscription?.unlimited == true) ZenoGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!subscription?.promoCode.isNullOrBlank()) {
                                Text(
                                    text = "Faollashtirilgan promokod: ${subscription?.promoCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = stringResource(R.string.profile_payment_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (payments.isNotEmpty()) {
                        payments.take(4).forEach { pay ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(pay.planName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "${moneyFmt.format(pay.amountUzs)} so‘m",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    QualityBadge(
                                        label = when (pay.status) {
                                            "PAID" -> "TO‘LANDI"
                                            "FAILED" -> "XATO"
                                            "CANCELLED" -> "BEKOR"
                                            else -> "KUTILMOQDA"
                                        },
                                        accent = when (pay.status) {
                                            "PAID" -> ZenoSuccess
                                            "FAILED", "CANCELLED" -> MaterialTheme.colorScheme.error
                                            else -> ZenoGold
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val sheetPlan = checkoutPlan
    if (sheetPlan != null) {
        PlayBillingPurchaseSheet(
            plan = sheetPlan,
            yearlyBilling = yearlyBilling,
            localizedPlayPrice = localizedPriceForPlan(sheetPlan, yearlyBilling),
            billingState = billingState,
            isServerConfigured = isBillingServerConfigured,
            moneyFmt = moneyFmt,
            onConfirmPurchase = {
                onLaunchPlayBilling(sheetPlan, yearlyBilling)
            },
            onDismiss = {
                checkoutPlan = null
                onResetBillingState()
            }
        )
    }
}
