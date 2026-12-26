package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.MarketAsset
import com.example.ui.components.ComparisonOverlayChart
import com.example.ui.components.formatAssetPrice
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.PureWhite
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetCompareSheet(
    assets: List<MarketAsset>,
    onDismiss: () -> Unit,
    onAskGoAiCompare: (MarketAsset, MarketAsset) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var symbolA by remember { mutableStateOf(assets.firstOrNull { it.symbol == "NVDA" }?.symbol ?: assets.first().symbol) }
    var symbolB by remember { mutableStateOf(assets.firstOrNull { it.symbol == "AAPL" }?.symbol ?: assets.getOrElse(1) { assets.first() }.symbol) }

    val assetA = assets.firstOrNull { it.symbol == symbolA } ?: assets.first()
    val assetB = assets.firstOrNull { it.symbol == symbolB } ?: assets.last()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = LemonGreen)
                Text("Cross-Asset Comparator", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = "Normalized relative return (%) overlay and key fundamentals side-by-side.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Asset A (Blue)", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(assets, key = { "cmpA_${it.symbol}" }) { item ->
                    FilterChip(
                        selected = item.symbol == assetA.symbol,
                        onClick = { symbolA = item.symbol },
                        label = { Text(item.symbol, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                        ),
                    )
                }
            }

            Text("Asset B (Green)", style = MaterialTheme.typography.labelSmall, color = LemonGreen)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(assets, key = { "cmpB_${it.symbol}" }) { item ->
                    FilterChip(
                        selected = item.symbol == assetB.symbol,
                        onClick = { symbolB = item.symbol },
                        label = { Text(item.symbol, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LemonGreen.copy(alpha = 0.25f),
                            selectedLabelColor = LemonGreen,
                        ),
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(ElectricBlue, assetA.symbol)
                        LegendDot(LemonGreen, assetB.symbol)
                    }
                    ComparisonOverlayChart(seriesA = assetA.sparkline, seriesB = assetB.sparkline)
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompareRow("Metric", assetA.symbol, assetB.symbol, isHeader = true)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CompareRow("Category", assetA.category.shortLabel, assetB.category.shortLabel)
                    CompareRow("Price", formatAssetPrice(assetA.price), formatAssetPrice(assetB.price))
                    CompareRow(
                        "24h Change",
                        "${if (assetA.changePercent24h >= 0) "+" else ""}${String.format(Locale.US, "%.2f", assetA.changePercent24h)}%",
                        "${if (assetB.changePercent24h >= 0) "+" else ""}${String.format(Locale.US, "%.2f", assetB.changePercent24h)}%",
                        colorA = if (assetA.changePercent24h >= 0) LemonGreen else BearishRed,
                        colorB = if (assetB.changePercent24h >= 0) LemonGreen else BearishRed,
                    )
                    CompareRow("Valuation", assetA.marketCapOrValuation, assetB.marketCapOrValuation)
                    CompareRow("Yield / Div", assetA.dividendOrRentYield ?: "—", assetB.dividendOrRentYield ?: "—")
                    CompareRow("Sentiment", assetA.sentimentLabel, assetB.sentimentLabel)
                    CompareRow("Tech Bias", assetA.technicalBias, assetB.technicalBias)
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onAskGoAiCompare(assetA, assetB)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ask_go_ai_compare_button"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ask GO AI to Compare ${assetA.symbol} vs ${assetB.symbol}")
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CompareRow(
    metric: String,
    valueA: String,
    valueB: String,
    isHeader: Boolean = false,
    colorA: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    colorB: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = metric,
            style = MaterialTheme.typography.bodySmall,
            color = if (isHeader) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(0.9f),
        )
        Text(
            text = valueA,
            style = MaterialTheme.typography.labelSmall,
            color = if (isHeader) ElectricBlue else colorA,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valueB,
            style = MaterialTheme.typography.labelSmall,
            color = if (isHeader) LemonGreen else colorB,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
