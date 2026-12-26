package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MarketAsset
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.WarningAmber
import java.util.Locale

fun formatAssetPrice(price: Double): String = when {
    price >= 10000.0 -> String.format(Locale.US, "%,.0f", price)
    price >= 100.0 -> String.format(Locale.US, "%,.2f", price)
    price >= 10.0 -> String.format(Locale.US, "%.2f", price)
    else -> String.format(Locale.US, "%.4f", price)
}

fun formatUsd(amount: Double): String =
    String.format(Locale.US, "$%,.2f", amount)

@Composable
fun SimulationModeBanner(
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onInfoClick)
            .testTag("simulation_mode_banner"),
        color = WarningAmber.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "ANALYTICAL & PAPER DEMO MODE — No live brokerage or crypto execution",
                style = MaterialTheme.typography.labelSmall,
                color = WarningAmber,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Read risk disclosure",
                tint = WarningAmber,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(99.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actionText != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricBlue,
                )
            }
        }
    }
}

@Composable
fun AssetRowCard(
    asset: MarketAsset,
    isWatchlisted: Boolean,
    onToggleWatchlist: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLiveFeed: Boolean = false,
) {
    val isPositive = asset.changePercent24h >= 0.0
    val changeColor = if (isPositive) LemonGreen else BearishRed
    val sign = if (isPositive) "+" else ""

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("asset_card_${asset.symbol.replace("/", "_")}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = asset.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    StatusPill(
                        text = asset.category.shortLabel,
                        color = ElectricBlue,
                    )
                    if (isLiveFeed) {
                        StatusPill(
                            text = "LIVE",
                            color = LemonGreen,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = asset.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            SparklineChart(
                points = asset.sparkline,
                isPositive = isPositive,
                modifier = Modifier
                    .width(62.dp)
                    .height(30.dp),
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatAssetPrice(asset.price),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$sign${String.format(Locale.US, "%.2f", asset.changePercent24h)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = changeColor,
                )
            }

            IconButton(
                onClick = onToggleWatchlist,
                modifier = Modifier.testTag("watchlist_btn_${asset.symbol.replace("/", "_")}"),
            ) {
                Icon(
                    imageVector = if (isWatchlisted) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isWatchlisted) "Remove ${asset.symbol} from watchlist" else "Add ${asset.symbol} to watchlist",
                    tint = if (isWatchlisted) LemonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun RiskDisclosureDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live vs Demo Mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LIVE NOW",
                    style = MaterialTheme.typography.labelSmall,
                    color = LemonGreen,
                )
                Text(
                    text = "• Live Forex rates (EUR/USD, GBP/USD, USD/JPY, USD/NGN, EUR/GBP) and live digital asset reference quotes (BTC, ETH, SOL).\n• Google Sign-In, cloud profile sync, watchlist, alerts, saved predictions, and GO AI analysis.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "REFERENCE SNAPSHOTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue,
                )
                Text(
                    text = "• Global stocks, indices, commodities, real estate, and equipment show benchmark reference snapshots until licensed exchange data feeds are connected.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "PAPER DEMO (SIMULATED)",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber,
                )
                Text(
                    text = "• Trade execution uses $100,000 virtual paper cash and plan upgrades are previews only. Real-money brokerage execution, deposits, crypto wallets, and exchanges are disabled for regulatory and Google Play compliance.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Understood") }
        },
    )
}
