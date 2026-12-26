package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CalendarAlert
import com.example.data.EconomicEvent
import com.example.data.FinancialNewsArticle
import com.example.data.MarketCatalog
import com.example.data.UiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun NewsAndCalendarScreen(
    alerts: List<CalendarAlert>,
    newsSummaries: Map<String, UiState<String>>,
    onSummarizeNews: (FinancialNewsArticle) -> Unit,
    onToggleAlert: (EconomicEvent, CalendarAlert?) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            listOf("Global News", "Economic Calendar").forEachIndexed { idx, title ->
                SegmentedButton(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 2),
                ) {
                    Text(title)
                }
            }
        }

        if (activeTab == 0) {
            NewsCentrePane(
                newsSummaries = newsSummaries,
                onSummarizeNews = onSummarizeNews,
            )
        } else {
            EconomicCalendarPane(
                alerts = alerts,
                onToggleAlert = onToggleAlert,
            )
        }
    }
}

@Composable
private fun NewsCentrePane(
    newsSummaries: Map<String, UiState<String>>,
    onSummarizeNews: (FinancialNewsArticle) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember {
        listOf("All") + MarketCatalog.news.map { it.category }.distinct()
    }
    val filtered = remember(query, selectedCategory) {
        MarketCatalog.news.filter { article ->
            val catOk = selectedCategory == "All" || article.category == selectedCategory
            val q = query.trim().lowercase(Locale.ROOT)
            val qOk = q.isEmpty() ||
                article.headline.lowercase(Locale.ROOT).contains(q) ||
                article.source.lowercase(Locale.ROOT).contains(q) ||
                article.relatedAsset.lowercase(Locale.ROOT).contains(q)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search sources, tickers, central banks...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                        ),
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { article ->
            val summaryState = newsSummaries[article.id]
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (article.isBreaking) {
                                StatusPill(text = "BREAKING", color = BearishRed)
                            }
                            StatusPill(text = article.relatedAsset, color = ElectricBlue)
                            StatusPill(
                                text = article.impactLevel,
                                color = when (article.impactLevel) {
                                    "HIGH" -> WarningAmber
                                    "MEDIUM" -> LemonGreen
                                    else -> ElectricBlue
                                },
                            )
                        }
                    }

                    Text(
                        text = article.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${article.source} · ${article.date} · ${article.timeUtc}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (summaryState != null) {
                        Surface(
                            color = ElectricBlue.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            when (summaryState) {
                                is UiState.Loading -> Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Generating GO AI impact summary...", style = MaterialTheme.typography.bodySmall)
                                }
                                is UiState.Error -> Text(
                                    text = summaryState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                                is UiState.Success -> Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "GO AI IMPACT ANALYSIS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LemonGreen,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = summaryState.data,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSummarizeNews(article) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("summarize_news_${article.id}"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Summary", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.url))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Source", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun EconomicCalendarPane(
    alerts: List<CalendarAlert>,
    onToggleAlert: (EconomicEvent, CalendarAlert?) -> Unit,
) {
    val alertMap = remember(alerts) { alerts.associateBy { it.eventId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(MarketCatalog.economicEvents, key = { it.id }) { event ->
            val savedAlert = alertMap[event.id]
            val isActive = savedAlert?.active == true
            val importanceColor = when (event.importance) {
                "HIGH" -> BearishRed
                "MEDIUM" -> WarningAmber
                else -> ElectricBlue
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = event.currency, color = ElectricBlue)
                                StatusPill(text = event.importance, color = importanceColor)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${event.country} · ${event.date} · ${event.timeUtc}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onToggleAlert(event, savedAlert) },
                            modifier = Modifier.testTag("alert_toggle_${event.id}"),
                        ) {
                            Icon(
                                imageVector = if (isActive) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                                contentDescription = if (isActive) "Disable alert for ${event.title}" else "Enable alert for ${event.title}",
                                tint = if (isActive) LemonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EventMetricPill("Previous", event.previous, Modifier.weight(1f))
                        EventMetricPill("Forecast", event.forecast, Modifier.weight(1f))
                        EventMetricPill("Actual", event.actual, Modifier.weight(1f))
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun EventMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
