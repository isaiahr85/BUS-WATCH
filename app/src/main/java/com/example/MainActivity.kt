package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.HeleOnNetworkDataset
import com.example.ui.components.HawaiiBlueprintBackdrop
import com.example.ui.components.TransitTopBar
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LiveMapScreen
import com.example.ui.screens.RidersScreen
import com.example.ui.screens.StartupCommandScreen
import com.example.ui.screens.VerifyAiScreen
import com.example.ui.theme.*
import com.example.viewmodel.TransitTwinViewModel

const val ROUTE_HOME = "home"
const val ROUTE_LIVE_MAP = "live_map"
const val ROUTE_RIDERS = "riders"
const val ROUTE_VERIFY_AI = "verify_ai"
const val ROUTE_ANALYTICS = "analytics"

private data class TransitNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val HeleOnDestinations = listOf(
    TransitNavDestination(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TransitNavDestination(
        route = ROUTE_LIVE_MAP,
        labelRes = R.string.nav_live_map,
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
        testTag = "nav_live_map"
    ),
    TransitNavDestination(
        route = ROUTE_RIDERS,
        labelRes = R.string.nav_riders,
        selectedIcon = Icons.Filled.DirectionsBus,
        unselectedIcon = Icons.Outlined.DirectionsBus,
        testTag = "nav_riders"
    ),
    TransitNavDestination(
        route = ROUTE_VERIFY_AI,
        labelRes = R.string.nav_verify_ai,
        selectedIcon = Icons.Filled.Verified,
        unselectedIcon = Icons.Outlined.Verified,
        testTag = "nav_verify_ai"
    ),
    TransitNavDestination(
        route = ROUTE_ANALYTICS,
        labelRes = R.string.nav_analytics,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_analytics"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CimopTheme {
                HeleOnTwinAppShell()
            }
        }
    }
}

@Composable
private fun HeleOnTwinAppShell(
    viewModel: TransitTwinViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingVerifyRouteId by remember {
        mutableStateOf(HeleOnNetworkDataset.routes.first().routeId)
    }
    var pendingVerifyStopId by remember {
        mutableStateOf(HeleOnNetworkDataset.stops.first().id)
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearSnackbar()
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    HawaiiBlueprintBackdrop(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding()
                    )
                },
                topBar = {
                    TransitTopBar(
                        uiState = uiState,
                        onToggleLiveSim = viewModel::toggleLiveSim,
                        onSyncWeather = viewModel::syncLiveNwsWeather
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = OceanDeepStart.copy(alpha = 0.78f),
                            contentColor = InkPrimary,
                            tonalElevation = 0.dp
                        ) {
                        HeleOnDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        modifier = Modifier.size(28.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SunsetGold,
                                    selectedTextColor = SunsetGold,
                                    indicatorColor = DeepOcean,
                                    unselectedIconColor = TropicalAqua.copy(alpha = 0.68f),
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = OceanDeepStart.copy(alpha = 0.78f),
                        contentColor = InkPrimary,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        HeleOnDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        modifier = Modifier.size(28.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SunsetGold,
                                    selectedTextColor = SunsetGold,
                                    indicatorColor = DeepOcean,
                                    unselectedIconColor = TropicalAqua.copy(alpha = 0.68f),
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                StartupCommandScreen(
                                    uiState = uiState,
                                    onOpenLiveMap = { navigateTo(ROUTE_LIVE_MAP) },
                                    onSelectBusOnMap = { busId ->
                                        viewModel.selectBus(busId)
                                        navigateTo(ROUTE_LIVE_MAP)
                                    },
                                    onOpenMapWithSector = { sector ->
                                        viewModel.selectSector(sector)
                                        navigateTo(ROUTE_LIVE_MAP)
                                    },
                                    onOpenMapWeatherTraffic = {
                                        viewModel.toggleOverlay {
                                            it.copy(weatherNws = true, trafficHdot = true, activeFleet = true)
                                        }
                                        navigateTo(ROUTE_LIVE_MAP)
                                    },
                                    onOpenRiders = { navigateTo(ROUTE_RIDERS) },
                                    onOpenVerifyAi = { navigateTo(ROUTE_VERIFY_AI) },
                                    onOpenAnalyticsForecast = {
                                        viewModel.runAiTransitForecast()
                                        navigateTo(ROUTE_ANALYTICS)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 760.dp)
                                )
                            }
                        }
                        composable(ROUTE_LIVE_MAP) {
                            LiveMapScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenVerifySighting = { routeId, stopId ->
                                    pendingVerifyRouteId = routeId
                                    pendingVerifyStopId = stopId
                                    navigateTo(ROUTE_VERIFY_AI)
                                },
                                onOpenRiderStop = { stopId ->
                                    viewModel.selectRiderStop(stopId)
                                    navigateTo(ROUTE_RIDERS)
                                },
                                onOpenAiAnalytics = {
                                    navigateTo(ROUTE_ANALYTICS)
                                }
                            )
                        }
                        composable(ROUTE_RIDERS) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                RidersScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onFocusStopOnMap = { stopId ->
                                        viewModel.selectStop(stopId)
                                        navigateTo(ROUTE_LIVE_MAP)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 760.dp)
                                )
                            }
                        }
                        composable(ROUTE_VERIFY_AI) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                VerifyAiScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    initialRouteId = pendingVerifyRouteId,
                                    initialStopId = pendingVerifyStopId,
                                    onViewMapAfterRecalibration = {
                                        navigateTo(ROUTE_LIVE_MAP)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 760.dp)
                                )
                            }
                        }
                        composable(ROUTE_ANALYTICS) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                AnalyticsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 760.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}
