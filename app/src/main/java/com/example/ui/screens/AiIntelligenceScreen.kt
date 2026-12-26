package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MarketAsset
import com.example.data.MarketCatalog
import com.example.data.MarketPredictionResult
import com.example.data.SavedPrediction
import com.example.data.UiState
import com.example.ui.ChatMessage
import com.example.ui.components.ConfidenceGauge
import com.example.ui.components.StatusPill
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber

@Composable
fun AiIntelligenceScreen(
    selectedSymbol: String,
    selectedTimeframe: String,
    predictionState: UiState<MarketPredictionResult>?,
    savedPredictions: List<SavedPrediction>,
    chatMessages: List<ChatMessage>,
    isChatStreaming: Boolean,
    initialTab: Int = 0,
    onSelectSymbol: (String) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onRunPrediction: (MarketAsset, String) -> Unit,
    onSavePrediction: (MarketPredictionResult) -> Unit,
    onSendChat: (String) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            listOf("Prediction Engine", "GO AI Assistant").forEachIndexed { idx, label ->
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
            PredictionEnginePane(
                selectedSymbol = selectedSymbol,
                selectedTimeframe = selectedTimeframe,
                predictionState = predictionState,
                savedPredictions = savedPredictions,
                onSelectSymbol = onSelectSymbol,
                onSelectTimeframe = onSelectTimeframe,
                onRunPrediction = onRunPrediction,
                onSavePrediction = onSavePrediction,
            )
        } else {
            GoAiChatPane(
                messages = chatMessages,
                isStreaming = isChatStreaming,
                onSend = onSendChat,
            )
        }
    }
}

@Composable
private fun PredictionEnginePane(
    selectedSymbol: String,
    selectedTimeframe: String,
    predictionState: UiState<MarketPredictionResult>?,
    savedPredictions: List<SavedPrediction>,
    onSelectSymbol: (String) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onRunPrediction: (MarketAsset, String) -> Unit,
    onSavePrediction: (MarketPredictionResult) -> Unit,
) {
    val activeAsset = MarketCatalog.findBySymbol(selectedSymbol) ?: MarketCatalog.assets.first()
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_go_ai_banner) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.2f)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_go_ai_banner,
                    contentDescription = "GO AI Prediction Engine visualization",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(MidnightNavy.copy(alpha = 0.92f), Color.Transparent),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp),
                ) {
                    StatusPill(text = "POWERED BY GO AI", color = LemonGreen)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Probability Market Engine",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                    )
                    Text(
                        text = "Multi-timeframe technical & macro scenarios",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.8f),
                    )
                }
            }
        }

        // Asset Picker
        item {
            Text("Instrument", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MarketCatalog.assets, key = { it.symbol }) { asset ->
                    FilterChip(
                        selected = asset.symbol == activeAsset.symbol,
                        onClick = { onSelectSymbol(asset.symbol) },
                        label = { Text(asset.symbol, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                        ),
                    )
                }
            }
        }

        // Timeframe Picker (all 9 requested timeframes)
        item {
            Text("Timeframe Horizon", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MarketCatalog.timeframes) { tf ->
                    FilterChip(
                        selected = tf == selectedTimeframe,
                        onClick = { onSelectTimeframe(tf) },
                        label = { Text(tf, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }

        item {
            Button(
                onClick = { onRunPrediction(activeAsset, selectedTimeframe) },
                enabled = predictionState !is UiState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("run_ai_prediction_button"),
            ) {
                if (predictionState is UiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PureWhite,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating Outlook...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate ${activeAsset.symbol} · $selectedTimeframe Outlook")
                }
            }
        }

        // Live Result
        when (predictionState) {
            is UiState.Error -> item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = predictionState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            is UiState.Success -> item {
                PredictionResultCard(
                    result = predictionState.data,
                    onSave = { onSavePrediction(predictionState.data) },
                )
            }

            else -> Unit
        }

        // Saved Prediction History from Firestore
        if (savedPredictions.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Saved Cloud Reports (${savedPredictions.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(savedPredictions, key = { it.id }) { report ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${report.symbol} · ${report.timeframe}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            val color = when (report.bias) {
                                "BULLISH" -> LemonGreen
                                "BEARISH" -> BearishRed
                                else -> ElectricBlue
                            }
                            StatusPill(text = "${report.bias} ${report.confidencePercent}%", color = color)
                        }
                        Text(
                            text = "Entry: ${report.entryScenario} | SL: ${report.stopLossScenario} | TP: ${report.takeProfitScenario}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = report.summary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PredictionResultCard(
    result: MarketPredictionResult,
    onSave: () -> Unit,
) {
    val biasColor = when (result.bias) {
        "BULLISH" -> LemonGreen
        "BEARISH" -> BearishRed
        else -> ElectricBlue
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, biasColor.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ConfidenceGauge(percent = result.confidencePercent, bias = result.bias)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = result.bias, color = biasColor)
                        StatusPill(text = result.timeframe, color = ElectricBlue)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = result.symbol,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = result.timestampUtc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Bull vs Bear probability bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Bullish ${result.bullishProbability}%", style = MaterialTheme.typography.labelSmall, color = LemonGreen)
                    Text("Bearish ${result.bearishProbability}%", style = MaterialTheme.typography.labelSmall, color = BearishRed)
                }
                LinearProgressIndicator(
                    progress = { (result.bullishProbability / 100f).coerceIn(0f, 1f) },
                    color = LemonGreen,
                    trackColor = BearishRed.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                )
            }

            ScenarioLine("Trend Identification", result.trendSummary)
            ScenarioLine("Support / Resistance", "S: ${result.supportLevels}  |  R: ${result.resistanceLevels}")
            ScenarioLine("Illustrative Entry", result.entryScenario)
            ScenarioLine("Stop-Loss / Invalidation", result.stopLossScenario)
            ScenarioLine("Take-Profit / Target", "${result.takeProfitScenario} (R:R ${result.riskRewardRatio})")
            ScenarioLine("Short-Term Forecast", result.shortTermOutlook)
            ScenarioLine("Long-Term Structural", result.longTermOutlook)
            ScenarioLine("Supporting Factors", result.supportingData)

            Surface(
                color = WarningAmber.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = "Reversal Watch: ${result.reversalWarning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Limitations: ${result.limitations}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onSave,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_ai_prediction_button"),
            ) {
                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Report to Cloud")
            }
        }
    }
}

@Composable
private fun ScenarioLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ElectricBlue,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun GoAiChatPane(
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    onSend: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val suggestions = listOf(
        "Analyse EUR/USD",
        "Why is gold increasing?",
        "Compare NVDA vs AAPL",
        "Real estate risks?",
        "Analyse my portfolio",
    )

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(suggestions) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onSend(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Surface(
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.isUser -> ElectricBlue
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(0.88f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (!msg.isUser) {
                                Text(
                                    text = "GO AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isError) MaterialTheme.colorScheme.error else LemonGreen,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                    msg.isUser -> PureWhite
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask GO AI about any market...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("go_ai_chat_input"),
            )
            Surface(
                color = ElectricBlue,
                shape = RoundedCornerShape(14.dp),
            ) {
                IconButton(
                    onClick = {
                        if (input.isNotBlank() && !isStreaming) {
                            onSend(input)
                            input = ""
                        }
                    },
                    enabled = !isStreaming,
                    modifier = Modifier.testTag("go_ai_send_button"),
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message to GO AI",
                            tint = PureWhite,
                        )
                    }
                }
            }
        }
    }
}
