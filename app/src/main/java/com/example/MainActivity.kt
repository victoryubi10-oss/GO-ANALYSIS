package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiRepository
import com.example.data.FirestoreRepository
import com.example.data.MarketAsset
import com.example.data.UiState
import com.example.data.configureAppCheck
import com.example.ui.GoAnalysisViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.GoAnalysisLogo
import com.example.ui.components.RiskDisclosureDialog
import com.example.ui.screens.AiIntelligenceScreen
import com.example.ui.screens.AssetCompareSheet
import com.example.ui.screens.AssetDetailSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MarketsScreen
import com.example.ui.screens.NewsAndCalendarScreen
import com.example.ui.screens.PortfolioAndMoreScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoAnalysisTheme
import com.example.ui.theme.LemonGreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    MARKETS("Markets", Icons.Filled.CandlestickChart, Icons.Outlined.CandlestickChart, "nav_markets"),
    GO_AI("GO AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_go_ai"),
    INTEL("Intel", Icons.Filled.Newspaper, Icons.Outlined.Newspaper, "nav_intel"),
    PORTFOLIO("Portfolio", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_portfolio"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            if (currentUser == null) {
                GoAnalysisTheme(darkTheme = true) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
            } else {
                val uid = currentUser!!.uid
                key(uid) {
                    GoAnalysisAppShell(currentUserId = uid)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoAnalysisAppShell(currentUserId: String) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val vm: GoAnalysisViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                GoAnalysisViewModel(
                    firestoreRepository = FirestoreRepository(context),
                    aiRepository = AiRepository(),
                )
            }
        },
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val watchlistState by vm.watchlistState.collectAsStateWithLifecycle()
    val positionsState by vm.positionsState.collectAsStateWithLifecycle()
    val alertsState by vm.alertsState.collectAsStateWithLifecycle()
    val predictionsState by vm.predictionsState.collectAsStateWithLifecycle()
    val platformConfigState by vm.platformConfigState.collectAsStateWithLifecycle()
    val auditLogsState by vm.auditLogsState.collectAsStateWithLifecycle()
    val selectedSymbol by vm.selectedPredictionSymbol.collectAsStateWithLifecycle()
    val selectedTimeframe by vm.selectedTimeframe.collectAsStateWithLifecycle()
    val predictionResult by vm.predictionResult.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by vm.isChatStreaming.collectAsStateWithLifecycle()
    val newsSummaries by vm.newsSummaries.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val marketAssets by vm.marketAssets.collectAsStateWithLifecycle()
    val liveSymbols by vm.liveSymbols.collectAsStateWithLifecycle()
    val feedStatus by vm.feedStatusMessage.collectAsStateWithLifecycle()
    val isRefreshingFeed by vm.isRefreshingFeed.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val watchlist = (watchlistState as? UiState.Success)?.data.orEmpty()
    val positions = (positionsState as? UiState.Success)?.data.orEmpty()
    val alerts = (alertsState as? UiState.Success)?.data.orEmpty()
    val savedPredictions = (predictionsState as? UiState.Success)?.data.orEmpty()
    val platformConfig = (platformConfigState as? UiState.Success)?.data
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val isDarkTheme = profile?.darkThemeEnabled ?: true

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    var aiInitialTab by remember { mutableIntStateOf(0) }
    var portfolioInitialTab by remember { mutableIntStateOf(0) }
    var selectedAssetDetail by remember { mutableStateOf<MarketAsset?>(null) }
    var showCompareSheet by remember { mutableStateOf(false) }
    var showDisclosure by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    if (currentDestination != AppDestination.HOME) {
        BackHandler { currentDestination = AppDestination.HOME }
    }

    GoAnalysisTheme(darkTheme = isDarkTheme) {
        var useNavRail by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    val widthDp = with(density) { size.width.toDp() }
                    val nextUseRail = widthDp >= 600.dp
                    if (nextUseRail != useNavRail) useNavRail = nextUseRail
                },
        ) {

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            GoAnalysisLogo(symbolSize = 30.dp, showWordmark = true)
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    aiInitialTab = 1
                                    currentDestination = AppDestination.GO_AI
                                },
                                modifier = Modifier.testTag("topbar_go_ai_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Open GO AI Assistant",
                                    tint = LemonGreen,
                                )
                            }
                            IconButton(
                                onClick = {
                                    portfolioInitialTab = 1
                                    currentDestination = AppDestination.PORTFOLIO
                                },
                                modifier = Modifier.testTag("topbar_profile_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Open Profile and Account",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest == AppDestination.PORTFOLIO) portfolioInitialTab = 0
                                        currentDestination = dest
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = LemonGreen,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = ElectricBlue.copy(alpha = 0.22f),
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest == AppDestination.PORTFOLIO) portfolioInitialTab = 0
                                        currentDestination = dest
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        when (currentDestination) {
                            AppDestination.HOME -> DashboardScreen(
                                profile = profile,
                                marketAssets = marketAssets,
                                liveSymbols = liveSymbols,
                                feedStatus = feedStatus,
                                isRefreshingFeed = isRefreshingFeed,
                                watchlist = watchlist,
                                positions = positions,
                                savedPredictions = savedPredictions,
                                onShowDisclosure = { showDisclosure = true },
                                onRefreshFeed = { vm.refreshLiveQuotes(silent = false) },
                                onOpenCompare = { showCompareSheet = true },
                                onOpenMarkets = { currentDestination = AppDestination.MARKETS },
                                onOpenGoAi = {
                                    aiInitialTab = 0
                                    currentDestination = AppDestination.GO_AI
                                },
                                onOpenIntel = { currentDestination = AppDestination.INTEL },
                                onOpenPortfolio = { currentDestination = AppDestination.PORTFOLIO },
                                onAssetSelected = { selectedAssetDetail = it },
                                onToggleWatchlist = { asset, saved -> vm.toggleWatchlist(asset, saved) },
                            )

                            AppDestination.MARKETS -> MarketsScreen(
                                marketAssets = marketAssets,
                                liveSymbols = liveSymbols,
                                isRefreshingFeed = isRefreshingFeed,
                                watchlist = watchlist,
                                onRefreshFeed = { vm.refreshLiveQuotes(silent = false) },
                                onOpenCompare = { showCompareSheet = true },
                                onToggleWatchlist = { asset, saved -> vm.toggleWatchlist(asset, saved) },
                                onSelectAsset = { selectedAssetDetail = it },
                            )

                            AppDestination.GO_AI -> AiIntelligenceScreen(
                                marketAssets = marketAssets,
                                selectedSymbol = selectedSymbol,
                                selectedTimeframe = selectedTimeframe,
                                predictionState = predictionResult,
                                savedPredictions = savedPredictions,
                                chatMessages = chatMessages,
                                isChatStreaming = isChatStreaming,
                                initialTab = aiInitialTab,
                                onSelectSymbol = vm::selectPredictionAsset,
                                onSelectTimeframe = vm::selectTimeframe,
                                onRunPrediction = vm::runAiPrediction,
                                onSavePrediction = vm::savePredictionReport,
                                onSendChat = vm::sendGoAiMessage,
                            )

                            AppDestination.INTEL -> NewsAndCalendarScreen(
                                alerts = alerts,
                                newsSummaries = newsSummaries,
                                onSummarizeNews = vm::summarizeNews,
                                onToggleAlert = vm::toggleCalendarAlert,
                            )

                            AppDestination.PORTFOLIO -> PortfolioAndMoreScreen(
                                profile = profile,
                                marketAssets = marketAssets,
                                positions = positions,
                                platformConfig = platformConfig,
                                auditLogs = auditLogs,
                                isAdmin = vm.isCurrentUserAdmin,
                                isDarkTheme = isDarkTheme,
                                initialTab = portfolioInitialTab,
                                fallbackDisplayName = Firebase.auth.currentUser?.displayName.orEmpty(),
                                fallbackEmail = Firebase.auth.currentUser?.email.orEmpty(),
                                onClosePosition = vm::closePosition,
                                onSelectPlan = vm::updatePlanTier,
                                onToggleTheme = vm::toggleThemePreference,
                                onToggleTwoFactor = vm::toggleTwoFactor,
                                onUpdateAdminConfig = vm::updateAdminConfig,
                                onShowDisclosure = { showDisclosure = true },
                                onSignOut = {
                                    signOutUser(CredentialManager.create(context), scope)
                                },
                            )
                        }
                    }
                }
            }

            if (showDisclosure) {
                RiskDisclosureDialog(onDismiss = { showDisclosure = false })
            }

            if (showCompareSheet) {
                AssetCompareSheet(
                    assets = marketAssets,
                    onDismiss = { showCompareSheet = false },
                    onAskGoAiCompare = { a, b ->
                        aiInitialTab = 1
                        currentDestination = AppDestination.GO_AI
                        vm.sendGoAiMessage(
                            "Compare ${a.symbol} (${a.name}, ${a.price}, 24h ${a.changePercent24h}%) vs ${b.symbol} (${b.name}, ${b.price}, 24h ${b.changePercent24h}%). Include valuation, risks, and suitability.",
                        )
                    },
                )
            }

            val detailAsset = selectedAssetDetail?.let { current ->
                marketAssets.firstOrNull { it.symbol == current.symbol } ?: current
            }
            if (detailAsset != null) {
                val isSaved = watchlist.any { it.symbol == detailAsset.symbol }
                AssetDetailSheet(
                    asset = detailAsset,
                    isWatchlisted = isSaved,
                    onDismiss = { selectedAssetDetail = null },
                    onToggleWatchlist = { vm.toggleWatchlist(detailAsset, isSaved) },
                    onAnalyzeWithAi = { tf ->
                        aiInitialTab = 0
                        currentDestination = AppDestination.GO_AI
                        vm.runAiPrediction(detailAsset, tf)
                    },
                    onSubmitDemoOrder = { side, type, qty, entry, sl, tp ->
                        vm.placeDemoOrder(detailAsset, side, type, qty, entry, sl, tp)
                    },
                )
            }
        }
    }
}
