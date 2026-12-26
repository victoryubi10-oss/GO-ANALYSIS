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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssetCategory
import com.example.data.MarketAsset
import com.example.data.MarketCatalog
import com.example.data.WatchlistItem
import com.example.ui.components.AssetRowCard
import com.example.ui.components.CandlestickChart
import com.example.ui.components.MarketDetailChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAssetPrice
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun MarketsScreen(
    marketAssets: List<MarketAsset>,
    liveSymbols: Set<String>,
    isRefreshingFeed: Boolean,
    watchlist: List<WatchlistItem>,
    onRefreshFeed: () -> Unit,
    onOpenCompare: () -> Unit,
    onToggleWatchlist: (MarketAsset, Boolean) -> Unit,
    onSelectAsset: (MarketAsset) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AssetCategory?>(null) }
    val savedSymbols = watchlist.map { it.symbol }.toSet()

    val filtered = remember(marketAssets, searchQuery, selectedCategory) {
        marketAssets.filter { asset ->
            val matchesCat = selectedCategory == null || asset.category == selectedCategory
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val matchesQuery = q.isEmpty() ||
                asset.symbol.lowercase(Locale.ROOT).contains(q) ||
                asset.name.lowercase(Locale.ROOT).contains(q) ||
                asset.exchangeOrRegion.lowercase(Locale.ROOT).contains(q)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onRefreshFeed,
                    enabled = !isRefreshingFeed,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("markets_refresh_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRefreshingFeed) "Syncing..." else "Refresh (${liveSymbols.size} Live)")
                }
                Button(
                    onClick = onOpenCompare,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("markets_compare_button"),
                ) {
                    Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compare 2")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Forex, Stocks, Gold, Property, Assets...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("markets_search_input"),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${marketAssets.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                        ),
                    )
                }
                items(AssetCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                        ),
                    )
                }
            }
        }

        // Physical Asset Valuation Banners when viewing Real Estate or Equipment
        if (selectedCategory == AssetCategory.REAL_ESTATE) {
            item {
                PhysicalAssetHeroCard(
                    imageRes = R.drawable.img_real_estate,
                    badge = "VALUATION & YIELD INTELLIGENCE",
                    title = "Global Real Estate Research",
                    subtitle = "Residential, commercial & industrial benchmarks — non-exchange tracked assets.",
                )
            }
        } else if (selectedCategory == AssetCategory.EQUIPMENT) {
            item {
                PhysicalAssetHeroCard(
                    imageRes = R.drawable.img_heavy_equipment,
                    badge = "RESALE & LEASE PRICING",
                    title = "Equipment & Physical Assets",
                    subtitle = "Construction, agricultural & industrial machinery valuation comparisons.",
                )
            }
        } else if (selectedCategory == AssetCategory.CRYPTO) {
            item {
                Surface(
                    color = ElectricBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Digital Asset Intelligence Only — GO-ANALYSIS provides informational pricing, volume & sentiment analytics with no wallet or live exchange services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        items(filtered, key = { it.symbol }) { asset ->
            AssetRowCard(
                asset = asset,
                isWatchlisted = asset.symbol in savedSymbols,
                isLiveFeed = asset.symbol in liveSymbols,
                onToggleWatchlist = { onToggleWatchlist(asset, asset.symbol in savedSymbols) },
                onClick = { onSelectAsset(asset) },
            )
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("No matching assets found", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Try searching EUR/USD, NVDA, Gold, or Excavator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhysicalAssetHeroCard(
    imageRes: Int,
    badge: String,
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, MidnightNavy.copy(alpha = 0.90f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            StatusPill(text = badge, color = LemonGreen)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.8f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailSheet(
    asset: MarketAsset,
    isWatchlisted: Boolean,
    onDismiss: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onAnalyzeWithAi: (String) -> Unit,
    onSubmitDemoOrder: (side: String, orderType: String, quantity: Double, entry: Double, sl: Double?, tp: Double?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTimeframe by remember { mutableStateOf("4H") }
    var chartMode by remember { mutableIntStateOf(0) } // 0 = Line, 1 = Candles
    var side by remember { mutableStateOf("BUY") }
    var orderType by remember { mutableStateOf("MARKET") }
    var quantityText by remember { mutableStateOf("1.0") }
    var entryText by remember(asset) { mutableStateOf(asset.price.toString()) }
    var stopLossText by remember { mutableStateOf("") }
    var takeProfitText by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val isPositive = asset.changePercent24h >= 0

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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(asset.symbol, style = MaterialTheme.typography.headlineMedium)
                        StatusPill(text = asset.category.displayName, color = ElectricBlue)
                    }
                    Text(
                        text = "${asset.name} · ${asset.exchangeOrRegion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleWatchlist) {
                    Icon(
                        imageVector = if (isWatchlisted) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle watchlist",
                        tint = if (isWatchlisted) LemonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = formatAssetPrice(asset.price),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                StatusPill(
                    text = "${if (isPositive) "+" else ""}${String.format(Locale.US, "%.2f", asset.changePercent24h)}% (24h)",
                    color = if (isPositive) LemonGreen else BearishRed,
                )
            }

            // Chart mode + Multi-timeframe pills
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Line Trend", "Candlesticks").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = chartMode == idx,
                        onClick = { chartMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                    ) {
                        Text(label)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MarketCatalog.timeframes) { tf ->
                    FilterChip(
                        selected = selectedTimeframe == tf,
                        onClick = { selectedTimeframe = tf },
                        label = { Text(tf, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            if (chartMode == 0) {
                MarketDetailChart(
                    basePoints = asset.sparkline,
                    timeframe = selectedTimeframe,
                    isPositive = isPositive,
                )
            } else {
                CandlestickChart(
                    basePoints = asset.sparkline,
                    timeframe = selectedTimeframe,
                )
            }

            // Key Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricBox("Valuation / Cap", asset.marketCapOrValuation, Modifier.weight(1f))
                MetricBox("Volume / Yield", asset.volumeOrYieldLabel, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricBox("Sentiment", asset.sentimentLabel, Modifier.weight(1f))
                MetricBox("Tech Bias", asset.technicalBias, Modifier.weight(1f))
            }

            Text(
                text = asset.overview,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (asset.dividendOrRentYield != null) {
                StatusPill(text = asset.dividendOrRentYield, color = LemonGreen)
            }

            Button(
                onClick = {
                    onDismiss()
                    onAnalyzeWithAi(selectedTimeframe)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_analyze_ai_button"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run GO AI Analysis ($selectedTimeframe)")
            }

            if (asset.isPhysicalAsset) {
                Surface(
                    color = WarningAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Physical Asset Intelligence: Not traded on an exchange. Use GO AI above for valuation comparisons, depreciation analysis, and lease yield scenarios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                // Integrated Paper / Demo Order Ticket
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Paper Demo Order Ticket", style = MaterialTheme.typography.titleMedium)
                            StatusPill(text = "SIMULATION", color = WarningAmber)
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf("BUY", "SELL").forEachIndexed { idx, opt ->
                                SegmentedButton(
                                    selected = side == opt,
                                    onClick = { side = opt },
                                    shape = SegmentedButtonDefaults.itemShape(idx, 2),
                                ) {
                                    Text(opt)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("MARKET", "LIMIT", "STOP").forEach { type ->
                                FilterChip(
                                    selected = orderType == type,
                                    onClick = { orderType = type },
                                    label = { Text(type, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { quantityText = it },
                                label = { Text("Qty (${asset.unitLabel})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = entryText,
                                onValueChange = { entryText = it },
                                label = { Text("Entry Price") },
                                enabled = orderType != "MARKET",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stopLossText,
                                onValueChange = { stopLossText = it },
                                label = { Text("Stop-Loss (opt)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = takeProfitText,
                                onValueChange = { takeProfitText = it },
                                label = { Text("Take-Profit (opt)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (formError != null) {
                            Text(
                                text = formError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    val qty = quantityText.toDoubleOrNull()
                                    val entry = if (orderType == "MARKET") asset.price else entryText.toDoubleOrNull()
                                    val sl = stopLossText.toDoubleOrNull()?.takeIf { it > 0 }
                                    val tp = takeProfitText.toDoubleOrNull()?.takeIf { it > 0 }
                                    if (qty == null || qty <= 0.0) {
                                        formError = "Enter a valid positive quantity."
                                    } else if (entry == null || entry <= 0.0) {
                                        formError = "Enter a valid positive entry price."
                                    } else {
                                        formError = null
                                        onSubmitDemoOrder(side, orderType, qty, entry, sl, tp)
                                        onDismiss()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (side == "BUY") LemonGreen else BearishRed,
                                    contentColor = if (side == "BUY") MidnightNavy else PureWhite,
                                ),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .height(48.dp)
                                    .testTag("submit_demo_order_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Place Paper $side", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
