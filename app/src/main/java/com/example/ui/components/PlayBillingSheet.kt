package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.billing.PlayBillingUiState
import com.example.billing.ZenoPlaySkus
import com.example.data.model.PlanItem
import com.example.ui.theme.ZenoCtaDarkInk
import com.example.ui.theme.ZenoCtaWhite
import com.example.ui.theme.ZenoGold
import com.example.ui.theme.ZenoGoldBorder
import com.example.ui.theme.ZenoSuccess
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayBillingPurchaseSheet(
    plan: PlanItem,
    yearlyBilling: Boolean,
    localizedPlayPrice: String?,
    billingState: PlayBillingUiState,
    isServerConfigured: Boolean,
    moneyFmt: NumberFormat,
    onConfirmPurchase: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sku = ZenoPlaySkus.skuForPlanId(plan.id, plan.name)
    val fallbackPrice = if (yearlyBilling) (plan.priceUzs * 10L) else plan.priceUzs
    val displayPrice = localizedPlayPrice ?: "${moneyFmt.format(fallbackPrice)} so‘m"
    val cycleLabel = if (yearlyBilling) "Yillik" else "Oylik"
    val isBusy = billingState is PlayBillingUiState.Connecting ||
        billingState is PlayBillingUiState.Launching ||
        billingState is PlayBillingUiState.VerifyingOnServer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Google Play Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shop,
                            contentDescription = "Google Play",
                            tint = ZenoSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Google Play",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Ilova ichidagi xavfsiz to‘lov",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                QualityBadge(
                    label = if (isServerConfigured) "SERVER FAOL" else "SOZLASH KUTILMOQDA",
                    accent = if (isServerConfigured) ZenoSuccess else ZenoGold
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Selected Subscription Product Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, ZenoGoldBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "ZENO TV",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ZENO TV — ${plan.name}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "$cycleLabel obuna • ${plan.maxDevices} qurilma • ID: $sku",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = displayPrice,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ZenoGold
                        )
                        Text(
                            text = if (yearlyBilling) "/yil" else "/oy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Key Benefits
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Barcha Live TV kanallar, EPG va Catch-up arxiv",
                    "4K / Full HD filmlar va seriallar katalogi",
                    "Node.js server orqali Google Play kvitansiya tekshiruvi"
                ).forEach { line ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = ZenoSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Dynamic Billing State Feedback Banner
            when (billingState) {
                is PlayBillingUiState.VerifyingOnServer -> {
                    StatusBanner(
                        icon = Icons.Rounded.Security,
                        tint = ZenoGold,
                        text = "Xarid Node.js server orqali Google Play API da tasdiqlanmoqda..."
                    )
                }

                is PlayBillingUiState.Verified -> {
                    StatusBanner(
                        icon = Icons.Rounded.CheckCircle,
                        tint = ZenoSuccess,
                        text = billingState.message
                    )
                }

                is PlayBillingUiState.PendingFallback -> {
                    StatusBanner(
                        icon = Icons.Rounded.Info,
                        tint = ZenoGold,
                        text = billingState.message
                    )
                }

                is PlayBillingUiState.Cancelled -> {
                    StatusBanner(
                        icon = Icons.Rounded.Info,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = billingState.message
                    )
                }

                is PlayBillingUiState.Error -> {
                    StatusBanner(
                        icon = Icons.Rounded.ErrorOutline,
                        tint = MaterialTheme.colorScheme.error,
                        text = billingState.message
                    )
                }

                else -> Unit
            }

            // Auto-renewal disclosure required by Google Play policy
            Text(
                text = "Obuna Google Play hisobingiz orqali rasmiylashtiriladi va joriy muddat tugashidan oldin bekor qilinmasa avtomatik yangilanadi. Obunani istalgan vaqt Google Play → To‘lovlar va obunalar bo‘limida bekor qilishingiz mumkin.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start
            )

            // Primary Checkout Action Button
            if (billingState is PlayBillingUiState.Verified) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZenoSuccess,
                        contentColor = ZenoCtaDarkInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_billing_done_button")
                ) {
                    Text(
                        text = "Tayyor — Tomoshani boshlash",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                Button(
                    onClick = onConfirmPurchase,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZenoCtaWhite,
                        contentColor = ZenoCtaDarkInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_billing_confirm_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ZenoCtaDarkInk,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (billingState is PlayBillingUiState.VerifyingOnServer) {
                                "Tasdiqlanmoqda..."
                            } else {
                                "Google Play ulanmoqda..."
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ZenoCtaDarkInk
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Shop,
                            contentDescription = null,
                            tint = ZenoCtaDarkInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Google Play orqali obuna bo‘lish • $displayPrice",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ZenoCtaDarkInk
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (billingState is PlayBillingUiState.Verified) "Yopish" else "Bekor qilish",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
