package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.DemoPosition
import com.example.data.MarketAsset
import com.example.data.PlatformConfig
import com.example.data.UserProfile
import kotlin.math.pow
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAssetPrice
import com.example.ui.components.formatUsd
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber

@Composable
fun PortfolioAndMoreScreen(
    profile: UserProfile?,
    marketAssets: List<MarketAsset>,
    positions: List<DemoPosition>,
    platformConfig: PlatformConfig?,
    auditLogs: List<AuditLog>,
    isAdmin: Boolean,
    isDarkTheme: Boolean,
    initialTab: Int = 0,
    fallbackDisplayName: String = "GO Investor",
    fallbackEmail: String = "",
    onClosePosition: (DemoPosition) -> Unit,
    onSelectPlan: (String) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleTwoFactor: (Boolean) -> Unit,
    onUpdateAdminConfig: (Double, Double, String) -> Unit,
    onShowDisclosure: () -> Unit,
    onSignOut: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            listOf("Portfolio", "Profile & Plans").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 2),
                ) {
                    Text(label)
                }
            }
        }

        if (activeTab == 0) {
            PortfolioPane(
                profile = profile,
                marketAssets = marketAssets,
                positions = positions,
                onClosePosition = onClosePosition,
            )
        } else {
            AccountAndAdminPane(
                profile = profile,
                platformConfig = platformConfig,
                auditLogs = auditLogs,
                isAdmin = isAdmin,
                isDarkTheme = isDarkTheme,
                fallbackDisplayName = fallbackDisplayName,
                fallbackEmail = fallbackEmail,
                onSelectPlan = onSelectPlan,
                onToggleTheme = onToggleTheme,
                onToggleTwoFactor = onToggleTwoFactor,
                onUpdateAdminConfig = onUpdateAdminConfig,
                onShowDisclosure = onShowDisclosure,
                onSignOut = onSignOut,
            )
        }
    }
}

@Composable
private fun PortfolioPane(
    profile: UserProfile?,
    marketAssets: List<MarketAsset>,
    positions: List<DemoPosition>,
    onClosePosition: (DemoPosition) -> Unit,
) {
    val context = LocalContext.current
    val assetBySymbol = remember(marketAssets) { marketAssets.associateBy { it.symbol } }
    val openPositions = positions.filter { it.status == "OPEN" || it.status == "PENDING" }
    val closedPositions = positions.filter { it.status == "CLOSED" }
    val virtualCash = profile?.virtualCash ?: 100000.0
    val unrealizedPnl = openPositions.filter { it.status == "OPEN" }.sumOf { pos ->
        val market = assetBySymbol[pos.symbol]?.price ?: pos.entryPrice
        val diff = if (pos.side == "BUY") market - pos.entryPrice else pos.entryPrice - market
        diff * pos.quantity
    }
    val realizedPnl = closedPositions.sumOf { it.realizedPnl ?: 0.0 }
    val totalEquity = virtualCash + unrealizedPnl

    // Compound Return Estimator state
    var principalText by remember { mutableStateOf("10000") }
    var monthlyText by remember { mutableStateOf("500") }
    var rateText by remember { mutableStateOf("8.5") }
    var yearsText by remember { mutableStateOf("10") }

    val slices = remember(positions, virtualCash) {
        val grouped = openPositions.groupBy { it.category }.mapValues { (_, list) ->
            list.sumOf { (it.quantity * it.entryPrice * 0.1).coerceAtLeast(1.0) }.toFloat()
        }
        val list = mutableListOf<Pair<String, Float>>("Cash" to virtualCash.toFloat().coerceAtLeast(1f))
        grouped.forEach { (cat, v) -> list.add(cat to v) }
        list
    }
    val sliceColors = listOf(ElectricBlue, LemonGreen, InfoCyan, WarningAmber, BearishRed)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AllocationDonutChart(
                        slices = slices,
                        colors = sliceColors,
                        centerLabel = "${openPositions.size}",
                        centerSublabel = "Positions",
                        sizeDp = 124.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(text = "PAPER DEMO ACCOUNT", color = WarningAmber)
                        Text(
                            text = formatUsd(totalEquity),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Cash: ${formatUsd(virtualCash)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Open P&L: ${formatUsd(unrealizedPnl)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unrealizedPnl >= 0) LemonGreen else BearishRed,
                        )
                        Text(
                            text = "Realized P&L: ${formatUsd(realizedPnl)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (realizedPnl >= 0) LemonGreen else BearishRed,
                        )
                    }
                }
            }
        }

        // Allocation Legend
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                slices.take(4).forEachIndexed { idx, (label, _) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(sliceColors[idx % sliceColors.size]),
                        )
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Export / Share Report button (zero-permission ACTION_SEND)
        item {
            OutlinedButton(
                onClick = {
                    val report = buildString {
                        appendLine("GO-ANALYSIS Portfolio Report (Paper Demo Simulation)")
                        appendLine("Account Tier: ${profile?.planTier ?: "FREE"}")
                        appendLine("Total Simulated Equity: ${formatUsd(totalEquity)}")
                        appendLine("Available Virtual Cash: ${formatUsd(virtualCash)}")
                        appendLine("Unrealized Open P&L: ${formatUsd(unrealizedPnl)}")
                        appendLine("Realized Closed P&L: ${formatUsd(realizedPnl)}")
                        appendLine("Active Positions: ${openPositions.size}")
                        openPositions.take(10).forEach { pos ->
                            appendLine("- ${pos.side} ${pos.quantity} ${pos.symbol} @ ${formatAssetPrice(pos.entryPrice)}")
                        }
                        appendLine()
                        appendLine("Note: Simulated paper analytics only. Not financial advice.")
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "GO-ANALYSIS Portfolio Report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Portfolio Report")) }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_portfolio_report_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export / Share Portfolio Report")
            }
        }

        // Compound Return Estimator
        item {
            val principal = (principalText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            val monthly = (monthlyText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            val annualRate = (rateText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0) / 100.0
            val years = (yearsText.toIntOrNull() ?: 1).coerceIn(1, 50)
            val rMonthly = annualRate / 12.0
            val months = years * 12
            val futureVal = if (rMonthly > 0.0) {
                principal * (1 + rMonthly).pow(months) + monthly * (((1 + rMonthly).pow(months) - 1) / rMonthly)
            } else {
                principal + monthly * months
            }
            val totalContrib = principal + monthly * months
            val estGain = (futureVal - totalContrib).coerceAtLeast(0.0)
            val contribRatio = if (futureVal > 0.0) (totalContrib / futureVal).toFloat().coerceIn(0f, 1f) else 1f

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Return Estimator", style = MaterialTheme.typography.titleMedium)
                        StatusPill(text = "ILLUSTRATIVE", color = ElectricBlue)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = principalText,
                            onValueChange = { principalText = it },
                            label = { Text("Start $") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = monthlyText,
                            onValueChange = { monthlyText = it },
                            label = { Text("Monthly $") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it },
                            label = { Text("Est. % / yr") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = yearsText,
                            onValueChange = { yearsText = it },
                            label = { Text("Years") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { contribRatio },
                        color = ElectricBlue,
                        trackColor = LemonGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Projected Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatUsd(futureVal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = LemonGreen)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Est. Growth", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+${formatUsd(estGain)}", style = MaterialTheme.typography.labelMedium, color = LemonGreen)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Open & Pending Positions (${openPositions.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (openPositions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No open paper positions yet. Open any instrument in Markets to place a simulated order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(openPositions, key = { it.id }) { pos ->
                val market = assetBySymbol[pos.symbol]?.price ?: pos.entryPrice
                val pnl = (if (pos.side == "BUY") market - pos.entryPrice else pos.entryPrice - market) * pos.quantity
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(pos.symbol, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = "${pos.side} ${pos.orderType}",
                                    color = if (pos.side == "BUY") LemonGreen else BearishRed,
                                )
                            }
                            Text(
                                text = formatUsd(pnl),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (pnl >= 0) LemonGreen else BearishRed,
                            )
                        }
                        Text(
                            text = "Qty: ${pos.quantity} · Entry: ${formatAssetPrice(pos.entryPrice)} · Mark: ${formatAssetPrice(market)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { onClosePosition(pos) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("close_position_${pos.id}"),
                        ) {
                            Text("Close Paper Position")
                        }
                    }
                }
            }
        }

        if (closedPositions.isNotEmpty()) {
            item {
                Text(
                    text = "Closed History (${closedPositions.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(closedPositions, key = { "closed_${it.id}" }) { pos ->
                val pnl = pos.realizedPnl ?: 0.0
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("${pos.symbol} · ${pos.side}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Qty ${pos.quantity} @ ${formatAssetPrice(pos.entryPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = formatUsd(pnl),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pnl >= 0) LemonGreen else BearishRed,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun AccountAndAdminPane(
    profile: UserProfile?,
    platformConfig: PlatformConfig?,
    auditLogs: List<AuditLog>,
    isAdmin: Boolean,
    isDarkTheme: Boolean,
    fallbackDisplayName: String,
    fallbackEmail: String,
    onSelectPlan: (String) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleTwoFactor: (Boolean) -> Unit,
    onUpdateAdminConfig: (Double, Double, String) -> Unit,
    onShowDisclosure: () -> Unit,
    onSignOut: () -> Unit,
) {
    val proPrice = platformConfig?.proMonthlyUsd ?: 29.0
    val premiumPrice = platformConfig?.premiumMonthlyUsd ?: 79.0
    val currentTier = profile?.planTier ?: "FREE"
    val shownName = profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackDisplayName.ifBlank { "GO Investor" }
    val shownEmail = profile?.email?.takeIf { it.isNotBlank() } ?: fallbackEmail
    val initialChar = shownName.firstOrNull()?.uppercase() ?: "G"

    var proInput by remember(proPrice) { mutableStateOf(proPrice.toString()) }
    var premiumInput by remember(premiumPrice) { mutableStateOf(premiumPrice.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Profile Header
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_header_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initialChar,
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shownName,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = shownEmail.ifBlank { "Google Account Connected" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(text = currentTier, color = ElectricBlue)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = "KYC: ${profile?.kycStatus ?: "VERIFIED_DEMO"}",
                            color = LemonGreen,
                        )
                        StatusPill(
                            text = if (profile?.twoFactorEnabled == true) "2FA ON" else "2FA OFF",
                            color = if (profile?.twoFactorEnabled == true) LemonGreen else WarningAmber,
                        )
                        if (isAdmin) {
                            StatusPill(text = "ADMIN", color = ElectricBlue)
                        }
                    }
                }
            }
        }

        // Subscription Tiers (Preview Only — No Live Payment Gateway)
        item {
            Text("Subscription Tiers (Configurable Preview)", style = MaterialTheme.typography.titleMedium)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlanCard(
                    name = "FREE",
                    priceLabel = "$0 / mo",
                    features = "Basic market data, watchlists, limited AI insights & news.",
                    selected = currentTier == "FREE",
                    onSelect = { onSelectPlan("FREE") },
                )
                PlanCard(
                    name = "PRO",
                    priceLabel = "$${proPrice.toInt()} / mo",
                    features = "Advanced AI outlooks, expanded news impact analysis, custom alerts & analytics.",
                    selected = currentTier == "PRO",
                    onSelect = { onSelectPlan("PRO") },
                )
                PlanCard(
                    name = "PREMIUM",
                    priceLabel = "$${premiumPrice.toInt()} / mo",
                    features = "Highest AI usage limits, multi-asset research reports & priority GO AI.",
                    selected = currentTier == "PREMIUM",
                    onSelect = { onSelectPlan("PREMIUM") },
                )
            }
        }

        // Security & Theme Controls
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = ElectricBlue)
                            Text("Midnight Navy Dark Theme", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = isDarkTheme, onCheckedChange = onToggleTheme)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = LemonGreen)
                            Text("2FA Security Preference", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = profile?.twoFactorEnabled == true,
                            onCheckedChange = onToggleTwoFactor,
                        )
                    }
                    OutlinedButton(
                        onClick = onShowDisclosure,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("View Risk & Regulatory Disclosures")
                    }
                }
            }
        }

        // Admin Control Centre (only visible to verified admin email)
        if (isAdmin) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = LemonGreen)
                            Text("Admin Control Centre", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Configure live Firestore subscription pricing & AI engine status. Live trading remains locked until regulatory approvals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = proInput,
                                onValueChange = { proInput = it },
                                label = { Text("Pro $/mo") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = premiumInput,
                                onValueChange = { premiumInput = it },
                                label = { Text("Premium $/mo") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = {
                                val pro = proInput.toDoubleOrNull() ?: 29.0
                                val prem = premiumInput.toDoubleOrNull() ?: 79.0
                                onUpdateAdminConfig(pro, prem, "OPERATIONAL")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_save_config_button"),
                        ) {
                            Text("Save Platform Settings")
                        }
                    }
                }
            }
        }

        // Security & Simulation Audit Trail
        if (auditLogs.isNotEmpty()) {
            item {
                Text("Security & Audit Log", style = MaterialTheme.typography.titleMedium)
            }
            items(auditLogs.take(8), key = { it.id }) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(
                                log.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(
                            text = log.severity,
                            color = if (log.severity == "SECURITY") WarningAmber else ElectricBlue,
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BearishRed.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BearishRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PlanCard(
    name: String,
    priceLabel: String,
    features: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Surface(
        color = if (selected) ElectricBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) ElectricBlue else MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusPill(text = priceLabel, color = if (selected) LemonGreen else ElectricBlue)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    features,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected plan", tint = LemonGreen)
            } else {
                OutlinedButton(
                    onClick = onSelect,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Preview")
                }
            }
        }
    }
}
