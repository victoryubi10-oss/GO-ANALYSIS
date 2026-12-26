package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DemoPosition
import com.example.data.MarketAsset
import com.example.data.MarketCatalog
import com.example.data.SavedPrediction
import com.example.data.UserProfile
import com.example.data.WatchlistItem
import com.example.ui.components.AssetRowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SimulationModeBanner
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAssetPrice
import com.example.ui.components.formatUsd
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeutralGrey
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    marketAssets: List<MarketAsset>,
    liveSymbols: Set<String>,
    feedStatus: String,
    isRefreshingFeed: Boolean,
    watchlist: List<WatchlistItem>,
    positions: List<DemoPosition>,
    savedPredictions: List<SavedPrediction>,
    onShowDisclosure: () -> Unit,
    onRefreshFeed: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenMarkets: () -> Unit,
    onOpenGoAi: () -> Unit,
    onOpenIntel: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onAssetSelected: (MarketAsset) -> Unit,
    onToggleWatchlist: (MarketAsset, Boolean) -> Unit,
) {
    val openPositions = positions.filter { it.status == "OPEN" }
    val virtualCash = profile?.virtualCash ?: 100000.0
    val assetBySymbol = marketAssets.associateBy { it.symbol }
    val unrealizedPnl = openPositions.sumOf { pos ->
        val market = assetBySymbol[pos.symbol]?.price ?: pos.entryPrice
        val diff = if (pos.side == "BUY") market - pos.entryPrice else pos.entryPrice - market
        diff * pos.quantity
    }
    val totalEquity = virtualCash + unrealizedPnl
    val savedSymbols = watchlist.map { it.symbol }.toSet()
    val topMovers = marketAssets.sortedByDescending { kotlin.math.abs(it.changePercent24h) }.take(5)
    val nextEvent = MarketCatalog.economicEvents.first()
    val breakingNews = MarketCatalog.news.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SimulationModeBanner(onInfoClick = onShowDisclosure)
        }

        // Live feed bar + Compare shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !isRefreshingFeed, onClick = onRefreshFeed),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(
                            text = if (isRefreshingFeed) "SYNCING" else if (liveSymbols.isNotEmpty()) "${liveSymbols.size} LIVE" else "SNAPSHOT",
                            color = if (liveSymbols.isNotEmpty()) LemonGreen else ElectricBlue,
                        )
                        Text(
                            text = feedStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = onOpenCompare,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("dashboard_compare_button"),
                ) {
                    Text("Compare", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Hero Institutional Command Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenPortfolio),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_banner),
                    contentDescription = "Global market intelligence overview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(MidnightNavy.copy(alpha = 0.94f), MidnightNavy.copy(alpha = 0.45f)),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(text = "${profile?.planTier ?: "FREE"} TIER", color = ElectricBlue)
                        StatusPill(text = "DEMO EQUITY", color = LemonGreen)
                    }
                    Column {
                        Text(
                            text = "Simulated Portfolio Equity",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeutralGrey,
                        )
                        Text(
                            text = formatUsd(totalEquity),
                            style = MaterialTheme.typography.displaySmall,
                            color = PureWhite,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val pnlColor = if (unrealizedPnl >= 0) LemonGreen else BearishRed
                            val sign = if (unrealizedPnl >= 0) "+" else ""
                            Text(
                                text = "Open P&L: $sign${formatUsd(unrealizedPnl)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = pnlColor,
                            )
                            Text(
                                text = "${openPositions.size} Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }

        // Global Market Snapshot Carousel
        item {
            SectionHeader(
                title = "Global Pulse",
                subtitle = "Benchmark indices & reserve assets",
                actionText = "All Markets",
                onActionClick = onOpenMarkets,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val highlights = listOf("SPX", "NDX", "EUR/USD", "XAU/USD", "BTC/USD", "FTSE")
                    .mapNotNull { assetBySymbol[it] }
                items(highlights, key = { it.symbol }) { asset ->
                    val up = asset.changePercent24h >= 0
                    Surface(
                        modifier = Modifier
                            .width(152.dp)
                            .clickable { onAssetSelected(asset) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = asset.symbol,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${if (up) "+" else ""}${String.format(Locale.US, "%.2f", asset.changePercent24h)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (up) LemonGreen else BearishRed,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            SparklineChart(
                                points = asset.sparkline,
                                isPositive = up,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = formatAssetPrice(asset.price),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // GO AI Launch Callout Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenGoAi)
                    .testTag("dashboard_go_ai_card"),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        color = ElectricBlue.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = LemonGreen,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GO AI Prediction Engine",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (savedPredictions.isNotEmpty()) {
                                "Latest saved: ${savedPredictions.first().symbol} (${savedPredictions.first().bias} · ${savedPredictions.first().confidencePercent}%)"
                            } else {
                                "Generate multi-timeframe scenarios & ask GO AI anything"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    Button(
                        onClick = onOpenGoAi,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Analyze", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Next Macro Event & Breaking News Duo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenIntel),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "HIGH IMPACT",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = nextEvent.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${nextEvent.currency} · ${nextEvent.date}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenIntel),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = LemonGreen,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "BREAKING",
                                style = MaterialTheme.typography.labelSmall,
                                color = LemonGreen,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = breakingNews.headline,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${breakingNews.source} · ${breakingNews.relatedAsset}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Watchlist Preview if populated
        if (watchlist.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Your Watchlist",
                    subtitle = "${watchlist.size} saved assets synced to cloud",
                )
            }
            items(watchlist.take(3), key = { "wl_${it.id}" }) { item ->
                val asset = assetBySymbol[item.symbol]
                if (asset != null) {
                    AssetRowCard(
                        asset = asset,
                        isWatchlisted = true,
                        isLiveFeed = asset.symbol in liveSymbols,
                        onToggleWatchlist = { onToggleWatchlist(asset, true) },
                        onClick = { onAssetSelected(asset) },
                    )
                }
            }
        }

        // Market Movers
        item {
            SectionHeader(
                title = "Top Market Movers",
                subtitle = "24h live FX/crypto & reference snapshots",
                actionText = "Explore",
                onActionClick = onOpenMarkets,
            )
        }
        items(topMovers, key = { "mover_${it.symbol}" }) { asset ->
            AssetRowCard(
                asset = asset,
                isWatchlisted = asset.symbol in savedSymbols,
                isLiveFeed = asset.symbol in liveSymbols,
                onToggleWatchlist = { onToggleWatchlist(asset, asset.symbol in savedSymbols) },
                onClick = { onAssetSelected(asset) },
            )
        }
        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
