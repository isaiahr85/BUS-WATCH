package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TransitTwinViewModel
import com.example.viewmodel.TransitUiState

@Composable
fun LiveMapScreen(
    uiState: TransitUiState,
    viewModel: TransitTwinViewModel,
    onOpenVerifySighting: (String, String) -> Unit,
    onOpenRiderStop: (String) -> Unit,
    onOpenAiAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSafetyAlertBanner by remember { mutableStateOf(false) }
    var zoomStepCommand by remember { mutableStateOf<Pair<Int, Float>?>(null) }
    var zoomCommandSeq by remember { mutableIntStateOf(0) }

    val activeBusForQuickReport = uiState.selectedBus ?: uiState.filteredBuses.firstOrNull()

    val visibleRoutes = remember(uiState.sectorFilter) {
        HeleOnNetworkDataset.routes.filter { uiState.sectorFilter == CorridorSector.ALL || it.sector == uiState.sectorFilter }
    }
    val visibleStops = remember(uiState.sectorFilter) {
        HeleOnNetworkDataset.stops.filter { uiState.sectorFilter == CorridorSector.ALL || it.sector == uiState.sectorFilter }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. 100% Native Jetpack Compose Multi-Layer Slippy Tile Map (Zero WebView / Chromium)
        NativeHawaiiTileMap(
            mapBaseMode = uiState.mapBaseMode,
            cartoApiKey = BuildConfig.CARTO_API_KEY,
            routes = visibleRoutes,
            stops = visibleStops,
            buses = uiState.filteredBuses,
            overlays = uiState.overlays,
            weather = uiState.weather,
            stopAnalytics = uiState.stopAnalytics,
            selectedBusId = uiState.selectedBusId,
            focusRequest = uiState.mapFocusRequest,
            zoomStepCommand = zoomStepCommand,
            onFocusConsumed = viewModel::clearMapFocus,
            onBusSelected = viewModel::selectBus,
            onStopSelected = viewModel::selectStop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Floating Top Controls: Map Modes + 7-Button Illustrated Hawaiian Action Dock + Sector Filter
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Map Mode Selector Bar (Street / Satellite / Terrain / Hybrid / Transit) + Sector Quick Pills
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassSurface,
                border = BorderStroke(1.3.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapBaseMode.entries.forEach { mode ->
                        val selected = uiState.mapBaseMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setMapBaseMode(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_mode_${mode.jsKey}")
                        )
                    }
                    VerticalDivider(
                        modifier = Modifier.height(24.dp),
                        color = ObsidianBorderStrong
                    )
                    CorridorSector.entries.forEach { sector ->
                        val selected = uiState.sectorFilter == sector
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectSector(sector) },
                            label = { Text(sector.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_sector_${sector.name.lowercase()}")
                        )
                    }
                }
            }

            // 7-Button Illustrated Hawaiian Map Action Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_live_bus_tracking,
                    label = "Live Buses",
                    active = uiState.overlays.activeFleet,
                    accentColor = PacificCyan,
                    testTagName = "map_btn_live_buses",
                    onClick = {
                        viewModel.toggleOverlay { it.copy(activeFleet = !it.activeFleet) }
                    }
                )
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_ai_route_prediction,
                    label = "AI Predict",
                    active = uiState.forecastTaskState is AiTaskState.Success,
                    accentColor = PacificTeal,
                    testTagName = "map_btn_ai_predict",
                    onClick = {
                        viewModel.runAiTransitForecast()
                        onOpenAiAnalytics()
                    }
                )
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_weather_layer,
                    label = "Weather",
                    active = uiState.overlays.weatherNws,
                    accentColor = PacificSky,
                    testTagName = "overlay_weather",
                    onClick = {
                        viewModel.toggleOverlay { it.copy(weatherNws = !it.weatherNws) }
                    }
                )
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_traffic_intelligence,
                    label = "Traffic",
                    active = uiState.overlays.trafficHdot,
                    accentColor = LavaAmber,
                    testTagName = "overlay_traffic",
                    onClick = {
                        viewModel.toggleOverlay { it.copy(trafficHdot = !it.trafficHdot) }
                    }
                )
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_community_sighting,
                    label = "Sighting",
                    active = false,
                    accentColor = TropicalEmerald,
                    testTagName = "map_btn_community_sighting",
                    onClick = {
                        onOpenVerifySighting(
                            activeBusForQuickReport?.routeId ?: "R-40",
                            activeBusForQuickReport?.nextStopId ?: "HLO-001"
                        )
                    }
                )
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_upload_bus_photo,
                    label = "Photo AI",
                    active = false,
                    accentColor = PacificCyan,
                    testTagName = "map_btn_upload_photo",
                    onClick = {
                        onOpenVerifySighting(
                            activeBusForQuickReport?.routeId ?: "R-40",
                            activeBusForQuickReport?.nextStopId ?: "HLO-001"
                        )
                    }
                )
                MapIllustratedActionChip(
                    iconRes = R.drawable.btn_safety_alerts,
                    label = "Safety",
                    active = showSafetyAlertBanner || uiState.weather.hasFloodWarning,
                    accentColor = if (uiState.weather.hasFloodWarning) SafetyCrimson else LavaAmber,
                    testTagName = "map_btn_safety_alerts",
                    onClick = {
                        showSafetyAlertBanner = !showSafetyAlertBanner
                        viewModel.toggleOverlay { it.copy(demandHeatmap = showSafetyAlertBanner) }
                    }
                )
            }

            // Optional Safety & Weather Advisory Ribbon toggled by Safety Alerts Button
            AnimatedVisibility(visible = showSafetyAlertBanner || uiState.weather.hasFloodWarning) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (uiState.weather.hasFloodWarning) CrimsonContainer.copy(alpha = 0.94f) else ObsidianBase.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.2.dp,
                        if (uiState.weather.hasFloodWarning) SafetyCrimson else LavaAmber
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_safety_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.btn_safety_alerts),
                            contentDescription = "Pedestrian and road safety alert",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(52.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.weather.hasFloodWarning) "ACTIVE FLOOD / ROAD ADVISORY" else "SAFETY & DEMAND OVERLAY ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.weather.hasFloodWarning) SafetyCrimson else LavaAmber
                            )
                            Text(
                                text = "${uiState.weather.alertHeadline} • Rain ${String.format(Locale.US, "%.1f", uiState.weather.rainMmHr)} mm/hr • Wind ${uiState.weather.windMph.toInt()} mph",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showSafetyAlertBanner = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss safety banner", tint = InkMuted)
                        }
                    }
                }
            }
        }

        // 2b. Floating Zoom In / Zoom Out Controls on Right Edge
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    zoomCommandSeq++
                    zoomStepCommand = zoomCommandSeq to 0.85f
                },
                containerColor = OceanElevatedGlass,
                contentColor = TropicalAqua,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_zoom_in_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Zoom in map"
                )
            }
            SmallFloatingActionButton(
                onClick = {
                    zoomCommandSeq++
                    zoomStepCommand = zoomCommandSeq to -0.85f
                },
                containerColor = OceanElevatedGlass,
                contentColor = TropicalAqua,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_zoom_out_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Zoom out map"
                )
            }
        }

        // 3. Bottom Active Bus Strip (with Illustrated Bus Status Icons) + Inspector Cards + Photo AI FAB
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.filteredBuses.forEach { bus ->
                        val isSelected = uiState.selectedBusId == bus.busId
                        val delayColor = delayAccentColor(bus.delayMinutes)
                        Box(
                            modifier = Modifier.padding(top = 18.dp, bottom = 4.dp, start = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) OceanElevatedGlass else GlassSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.2.dp,
                                    color = if (isSelected) SunsetGold else GlassBorder
                                ),
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 6.dp)
                                    .heightIn(min = 50.dp)
                                    .testTag("fleet_chip_${bus.routeId}")
                                    .clickable { viewModel.selectBus(bus.busId) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 58.dp,
                                        end = 10.dp,
                                        top = 6.dp,
                                        bottom = 6.dp
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Rt ${bus.shortCode}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(delayColor)
                                        )
                                    }
                                    Text(
                                        text = "${bus.etaNextStopMin}m • ${bus.progressPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PacificSky
                                    )
                                }
                            }
                            ExplosiveBusBadge(
                                drawableRes = busStatusDrawableRes(bus),
                                contentDescription = "Route ${bus.shortCode} status icon",
                                glowColor = if (isSelected) SunsetGold else delayColor,
                                size = 70.dp,
                                onClick = { viewModel.selectBus(bus.busId) },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(x = (-6).dp, y = (-10).dp)
                            )
                        }
                    }
                }

                SmallFloatingActionButton(
                    onClick = { viewModel.selectSector(CorridorSector.ALL) },
                    containerColor = OceanElevatedGlass,
                    contentColor = SunsetGold,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_recenter_island_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = "Recenter Hawaiʻi Island map"
                    )
                }

                FloatingActionButton(
                    onClick = {
                        onOpenVerifySighting(
                            activeBusForQuickReport?.routeId ?: "R-40",
                            activeBusForQuickReport?.nextStopId ?: "HLO-001"
                        )
                    },
                    containerColor = OceanElevatedGlass,
                    contentColor = LagoonBlue,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("map_report_sighting_fab")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.btn_upload_bus_photo),
                        contentDescription = "Report bus sighting or verify photo with AI",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }

            // Selected Bus Digital Twin Inspector Card
            AnimatedVisibility(visible = uiState.selectedBus != null) {
                uiState.selectedBus?.let { bus ->
                    BusInspectorCard(
                        bus = bus,
                        onDismiss = { viewModel.selectBus(null) },
                        onVerifySighting = { onOpenVerifySighting(bus.routeId, bus.nextStopId) },
                        onOpenNextStop = { onOpenRiderStop(bus.nextStopId) }
                    )
                }
            }

            // Selected Bus Stop Inspector Card
            AnimatedVisibility(visible = uiState.selectedStop != null) {
                uiState.selectedStop?.let { stop ->
                    val demand = uiState.stopAnalytics.firstOrNull { it.stop.id == stop.id }
                    StopInspectorCard(
                        stop = stop,
                        demand = demand,
                        onDismiss = { viewModel.selectStop(null) },
                        onOpenRiderHub = { onOpenRiderStop(stop.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BusInspectorCard(
    bus: SimulatedBusState,
    onDismiss: () -> Unit,
    onVerifySighting: () -> Unit,
    onOpenNextStop: () -> Unit
) {
    val context = LocalContext.current
    val routeMeta = HeleOnNetworkDataset.routesById[bus.routeId]
    val delayColor = delayAccentColor(bus.delayMinutes)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = GlassSurface),
            border = BorderStroke(1.5.dp, LagoonBlue.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .testTag("bus_inspector_card")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.frame_polynesian_border),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.24f)
                )
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 100.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Route ${bus.shortCode}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PacificCyan
                                )
                                DelayStatusBadge(bus.delayMinutes)
                                if (bus.recalibrationCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = TealContainer
                                    ) {
                                        Text(
                                            text = "VERIFIED ×${bus.recalibrationCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PacificTeal,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = bus.routeName,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dismiss_bus_inspector")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close bus inspector", tint = InkMuted)
                        }
                    }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Next: ${bus.nextStopName} (${String.format(Locale.US, "%.1f", bus.distanceToNextStopMiles)} mi • ${bus.etaNextStopMin}m)",
                            style = MaterialTheme.typography.labelSmall,
                            color = PacificSky,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${bus.progressPercent}% • ${bus.speedMph} mph",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { bus.progressFraction.toFloat() },
                        color = delayColor,
                        trackColor = ObsidianElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${bus.timetableStatus} • ${bus.confidenceScore}% (${bus.lastVerifiedSource})",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            openExternalUrl(
                                context,
                                routeMeta?.officialScheduleUrl ?: OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inspector_official_schedule_link")
                    ) {
                        Text("Schedule", style = MaterialTheme.typography.labelSmall, color = SunsetGold)
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open official Hele-On schedule",
                            tint = SunsetGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlohaGradientButton(
                        text = "Spot / Verify",
                        onClick = onVerifySighting,
                        style = AlohaButtonStyle.COMMUNITY,
                        icon = Icons.Filled.CameraAlt,
                        testTagName = "inspector_verify_sighting_button",
                        modifier = Modifier.weight(1f)
                    )
                    AlohaGradientButton(
                        text = "Stop Details",
                        onClick = onOpenNextStop,
                        style = AlohaButtonStyle.PRIMARY,
                        icon = Icons.Filled.DirectionsBus,
                        testTagName = "inspector_next_stop_button",
                        modifier = Modifier.weight(1f)
                    )
                    }
                }
            }
        }

        ExplosiveBusBadge(
            drawableRes = busStatusDrawableRes(bus),
            contentDescription = "Hele-On Route ${bus.shortCode} status illustration",
            glowColor = delayColor,
            size = 108.dp,
            testTagName = "bus_inspector_explosive_badge",
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 2.dp, y = (-22).dp)
        )
    }
}

@Composable
private fun StopInspectorCard(
    stop: BusStop,
    demand: StopDemandAnalytics?,
    onDismiss: () -> Unit,
    onOpenRiderHub: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        border = BorderStroke(1.5.dp, SunsetGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stop_inspector_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stop.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(
                        text = "${stop.officialStopId} • ${stop.corridorRoad}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TropicalAqua
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close stop inspector", tint = InkMuted)
                }
            }
            Text(
                text = "Routes: ${stop.transferRouteIds.joinToString(", ")} • Est. Waiting: ${demand?.waitingEstimate ?: 5} • Avg Wait: ${demand?.avgWaitMin ?: 10}m",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Text(
                text = buildString {
                    append(if (stop.hasShelter) "Covered Shelter • " else "Open Curb • ")
                    append(if (stop.isAdaAccessible) "ADA Accessible • " else "Limited ADA • ")
                    append(if (stop.isParkAndRide) "Park & Ride Available" else "Bike Rack Equipped")
                },
                style = MaterialTheme.typography.labelSmall,
                color = LightTropical
            )
            AlohaGradientButton(
                text = "View Arrivals & Log Stop Crowding",
                onClick = onOpenRiderHub,
                style = AlohaButtonStyle.PRIMARY,
                icon = Icons.Filled.Schedule,
                testTagName = "stop_inspector_open_riders",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
