package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.*
import com.example.domain.TransitTwinEngine
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TransitTwinViewModel
import com.example.viewmodel.TransitUiState
import kotlin.math.roundToInt

@Composable
fun RidersScreen(
    uiState: TransitUiState,
    viewModel: TransitTwinViewModel,
    onFocusStopOnMap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            FieldLocationHelper.requestCurrentLocation(context) { viewModel.applyUserLocation(it) }
        } else {
            viewModel.showMessage("Location permission declined — select any stop below manually.")
        }
    }

    val activeStop = HeleOnNetworkDataset.stopsById[uiState.selectedRiderStopId] ?: HeleOnNetworkDataset.stops.first()
    val stopDemand = uiState.stopAnalytics.firstOrNull { it.stop.id == activeStop.id }
    val servingBuses = remember(uiState.buses, activeStop.id) {
        uiState.buses.filter { it.routeId in activeStop.transferRouteIds }.sortedBy { it.etaNextStopMin }
    }

    // Pedestrian Stop Observation local form state
    var waitingCount by remember { mutableFloatStateOf(8f) }
    var boardingCount by remember { mutableFloatStateOf(4f) }
    var crowdingLevel by remember { mutableStateOf(PassengerLoad.MODERATE) }
    var missedConnection by remember { mutableStateOf(false) }
    var accessibilityIssue by remember { mutableStateOf("None") }
    var pedNotes by remember { mutableStateOf("") }

    val nextArrivalBus = servingBuses.firstOrNull()
    val mascotBrief = if (nextArrivalBus != null) {
        "Aloha! Route ${nextArrivalBus.shortCode} reaches ${activeStop.shortName} in ~${nextArrivalBus.etaNextStopMin} min (${nextArrivalBus.estimatedArrivalHst}). ${uiState.weather.alertHeadline}."
    } else {
        "Aloha! Tap Locate Stop to snap to your nearest Hawaiʻi Island Hele-On hub and check live transfers."
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 0. KAI — Hawaiian AI Assistant Mascot Wayfinder Briefing
            HawaiianAiMascotCard(
                title = "KAI • Rider Wayfinder",
                message = mascotBrief,
                actionLabel = "View ${activeStop.shortName} on Map",
                onActionClick = { onFocusStopOnMap(activeStop.id) },
                buttonStyle = AlohaButtonStyle.PRIMARY,
                heritageTag = "ALOHA • WAYFINDING",
                testTagName = "riders_mascot_card"
            )

            // 1. Nearest Bus Stop & Walking Directions Card
            AlohaGlassCard(
                borderColor = LagoonBlue.copy(alpha = 0.58f),
                modifier = Modifier.testTag("rider_nearest_stop_card")
            ) {
                HeritageAccentPill(
                    text = "MAHALO • FARE-FREE HELE-ON",
                    accentColor = LightTropical
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Passenger Stop & Walking Guide", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text("Hawaiʻi Island Transit • Up to 2 Bikes / 5 Bags", style = MaterialTheme.typography.labelSmall, color = LightTropical)
                    }
                    Spacer(Modifier.width(8.dp))
                    AlohaGradientButton(
                        text = "Nearest",
                        onClick = {
                            if (hasLocationPermission) {
                                FieldLocationHelper.requestCurrentLocation(context) { viewModel.applyUserLocation(it) }
                            } else {
                                locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                        },
                        style = AlohaButtonStyle.PRIMARY,
                        icon = Icons.Filled.MyLocation,
                        testTagName = "rider_find_nearest_gps_button"
                    )
                }

                StopDropdownField(
                    label = "Selected Hele-On Stop / Hub",
                    selectedStopId = activeStop.id,
                    onStopSelected = viewModel::selectRiderStop,
                    testTagName = "rider_stop_selector"
                )

                // Walking Directions & Coordinates
                val originCoord = uiState.userLocation ?: LatLon(activeStop.lat - 0.0028, activeStop.lon + 0.0022)
                val walkMiles = TransitTwinEngine.haversineMiles(originCoord, LatLon(activeStop.lat, activeStop.lon))
                val walkMin = ((walkMiles / 3.0) * 60.0).roundToInt().coerceAtLeast(1)
                val walkBearing = TransitTwinEngine.computeBearing(originCoord, LatLon(activeStop.lat, activeStop.lon))
                val walkDir = TransitTwinEngine.cardinalDirection(walkBearing)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSub,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.DirectionsWalk, contentDescription = "Walking directions", tint = PacificCyan)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Walk $walkDir • ${"%.2f".format(walkMiles)} mi (~$walkMin min)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = activeStop.corridorRoad,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PacificSky
                                )
                            }
                        }
                        TextButton(
                            onClick = { onFocusStopOnMap(activeStop.id) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("rider_show_on_map_button")
                        ) {
                            Text("Map", color = PacificTeal, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Amenities, Accessibility, Shelter & Safety Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmenityBadge(if (activeStop.hasShelter) "Covered Shelter" else "Open Curb", activeStop.hasShelter)
                    AmenityBadge(if (activeStop.isAdaAccessible) "ADA Ramp Ready" else "Curb Caution", activeStop.isAdaAccessible)
                    AmenityBadge(if (activeStop.isParkAndRide) "Park & Ride" else "Transit Stop", activeStop.isParkAndRide)
                    AmenityBadge("2-Bike Rack", activeStop.hasBikeRack)
                }

                Text(
                    text = "Safety Note: ${activeStop.safetyNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SunsetGold
                )
            }

        // 2. Live Arrival Countdowns & Transfers
        AlohaGlassCard(
            borderColor = GlassBorder,
            modifier = Modifier.testTag("rider_arrivals_card")
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Arrivals & Route Transfers", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(
                        text = "Est. Wait ${stopDemand?.avgWaitMin ?: 10}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = PacificCyan
                    )
                }

                if (servingBuses.isEmpty()) {
                    Text(
                        text = "No active buses currently assigned to this stop. Check schedule transfers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                } else {
                    servingBuses.forEach { bus ->
                        val route = HeleOnNetworkDataset.routesById[bus.routeId]
                        val statusColor = delayAccentColor(bus.delayMinutes)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianSub.copy(alpha = 0.90f),
                                border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.42f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 22.dp, top = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        start = 88.dp,
                                        end = 12.dp,
                                        top = 13.dp,
                                        bottom = 13.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Route ${bus.shortCode}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PacificTeal
                                            )
                                            DelayStatusBadge(bus.delayMinutes)
                                        }
                                        Text(
                                            text = bus.directionLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Scheduled: ${route?.scheduledDeparturesHst?.take(4)?.joinToString(", ") ?: "--"} • ${bus.passengerLoad.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${bus.etaNextStopMin} min",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = statusColor
                                        )
                                        Text(
                                            text = bus.estimatedArrivalHst,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                            }

                            ExplosiveBusBadge(
                                drawableRes = busStatusDrawableRes(bus),
                                contentDescription = "Route ${bus.shortCode} status illustration",
                                glowColor = statusColor,
                                size = 108.dp,
                                testTagName = "rider_arrival_bus_badge_${bus.routeId}",
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(x = (-10).dp, y = (-10).dp)
                            )
                        }
                    }
                }
            }

        // 3. Pedestrian Transit Intelligence — Log Bus Stop Activity
        AlohaGlassCard(
            borderColor = FernGreen.copy(alpha = 0.55f),
            modifier = Modifier.testTag("pedestrian_report_card")
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pedestrian Stop Observation", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(
                        text = "${uiState.pedestrianReports.size} logged",
                        style = MaterialTheme.typography.labelSmall,
                        color = PacificSky
                    )
                }
                Text(
                    text = "Log riders waiting, crowding, missed connections, or accessibility issues at ${activeStop.shortName} to update live demand heatmaps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                // Waiting & Boarding Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Waiting at Stop", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Text("${waitingCount.roundToInt()} riders", style = MaterialTheme.typography.labelMedium, color = PacificCyan)
                }
                Slider(
                    value = waitingCount,
                    onValueChange = { waitingCount = it },
                    valueRange = 0f..40f,
                    modifier = Modifier.testTag("ped_waiting_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Boarding Observed", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Text("${boardingCount.roundToInt()} riders", style = MaterialTheme.typography.labelMedium, color = TropicalEmerald)
                }
                Slider(
                    value = boardingCount,
                    onValueChange = { boardingCount = it },
                    valueRange = 0f..30f,
                    modifier = Modifier.testTag("ped_boarding_slider")
                )

                // Crowding Level Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PassengerLoad.entries.forEach { load ->
                        FilterChip(
                            selected = crowdingLevel == load,
                            onClick = { crowdingLevel = load },
                            label = { Text(load.label.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ped_load_${load.name.lowercase()}")
                        )
                    }
                }

                // Missed Connection + Accessibility Issue
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Missed Transfer / Connection Observed", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    Switch(
                        checked = missedConnection,
                        onCheckedChange = { missedConnection = it },
                        modifier = Modifier.testTag("ped_missed_connection_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("None", "Shelter Needed", "ADA Curb Blocked", "Lighting Dark").forEach { issue ->
                        FilterChip(
                            selected = accessibilityIssue == issue,
                            onClick = { accessibilityIssue = issue },
                            label = { Text(issue, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = pedNotes,
                    onValueChange = { pedNotes = it },
                    label = { Text("Stop Observation Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ped_notes_input")
                )

                AlohaGradientButton(
                    text = "Save Stop Observation to Heatmap",
                    onClick = {
                        viewModel.submitPedestrianReport(
                            stopId = activeStop.id,
                            waitingCount = waitingCount.roundToInt(),
                            boardingCount = boardingCount.roundToInt(),
                            crowdingLevel = crowdingLevel,
                            missedConnection = missedConnection,
                            accessibilityIssue = accessibilityIssue,
                            notes = pedNotes
                        )
                        pedNotes = ""
                        missedConnection = false
                    },
                    style = AlohaButtonStyle.COMMUNITY,
                    icon = Icons.Filled.Groups,
                    testTagName = "submit_pedestrian_report_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3B. Official Hele-On Bus Schedule Directory & Verified Links
            OfficialScheduleDirectoryCard(routes = HeleOnNetworkDataset.routes)

        // 4. Active Service Announcements & Official Public Links (@heleonbus & heleonbus.hawaiicounty.gov)
        AlohaGlassCard(borderColor = GlassBorder) {
                Text("Service Announcements & Public Feeds", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.weather.hasFloodWarning) CrimsonContainer else ObsidianSub,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "NWS Weather: ${uiState.weather.alertHeadline}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.weather.hasFloodWarning) SafetyCrimson else PacificSky,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                uiState.serviceAlerts.take(4).forEach { alert ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, LavaAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "[${alert.severity}] ${alert.headline} (${alert.affectedRoutesCsv})",
                                style = MaterialTheme.typography.labelMedium,
                                color = LavaAmber
                            )
                            Text(alert.summary, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            openExternalUrl(context, OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_heleon_website_button")
                    ) {
                        Text("Official Schedules", style = MaterialTheme.typography.labelMedium, color = PacificSky)
                    }
                    OutlinedButton(
                        onClick = {
                            openExternalUrl(context, OfficialHeleOnLinks.OFFICIAL_X_URL)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_heleon_x_button")
                    ) {
                        Text("x.com/@heleonbus", style = MaterialTheme.typography.labelMedium, color = PacificTeal)
                    }
                }
            }

            // 5. Animated Island Network Overview Card
            val onTimeCount = uiState.buses.count { it.delayMinutes < 5 }
            PolynesianFramedGifCard(
                gifAssetName = "anim_hawaii_transit_map.gif",
                contentDescription = "Animated Hawaiʻi Island rider network map",
                badgeLabel = "HELE-ON • ${uiState.buses.size} ROUTES LIVE",
                title = "Mokupuni o Hawaiʻi • Rider Network",
                subtitle = "$onTimeCount/${uiState.buses.size} routes on-time • ${uiState.sightings.size} community sightings • ${uiState.pedestrianReports.size} stop reports logged.",
                height = 340.dp,
                testTagName = "riders_gamified_command_card"
            )
        }
    }
}

@Composable
private fun AmenityBadge(label: String, positive: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (positive) EmeraldContainer else AmberContainer,
        border = BorderStroke(1.dp, (if (positive) TropicalEmerald else LavaAmber).copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (positive) TropicalEmerald else LavaAmber,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
