package com.example.ui.screens

import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CorridorSector
import com.example.data.HeleOnNetworkDataset
import com.example.data.OfficialHeleOnLinks
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TransitUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StartupCommandScreen(
    uiState: TransitUiState,
    onOpenLiveMap: () -> Unit,
    onSelectBusOnMap: (String) -> Unit,
    onOpenMapWithSector: (CorridorSector) -> Unit,
    onOpenMapWeatherTraffic: () -> Unit,
    onOpenRiders: () -> Unit,
    onOpenVerifyAi: () -> Unit,
    onOpenAnalyticsForecast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val onTimePct = remember(uiState.buses) {
        if (uiState.buses.isEmpty()) 100 else (uiState.buses.count { it.delayMinutes < 5 } * 100 / uiState.buses.size)
    }
    val avgDelay = remember(uiState.buses) {
        if (uiState.buses.isEmpty()) 0.0 else uiState.buses.map { it.delayMinutes }.average()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Flagship Animated Holographic Command Center Hero
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = OceanDeepStart),
                border = BorderStroke(1.8.dp, SunsetGold.copy(alpha = 0.78f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("startup_command_center_hero")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        // Crisp high-res Command Center poster backdrop visible immediately
                        Image(
                            painter = painterResource(id = R.drawable.hero_command_center),
                            contentDescription = stringResource(R.string.startup_hero_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Animated Command Center Hologram GIF playing seamlessly on top
                        AnimatedAssetGif(
                            assetName = "anim_command_center.gif",
                            contentDescription = stringResource(R.string.startup_hero_cd),
                            scaleType = ImageView.ScaleType.CENTER_CROP,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.60f to Color.Transparent,
                                            0.84f to OceanDeepStart.copy(alpha = 0.72f),
                                            1.0f to OceanDeepStart.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeritageAccentPill(
                                text = "ALOHA • BIG ISLAND COMMAND CENTER",
                                accentColor = SunsetGold,
                                containerColor = OceanDeepStart.copy(alpha = 0.88f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldContainer.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, FernGreen.copy(alpha = 0.75f))
                            ) {
                                Text(
                                    text = "${uiState.buses.size} LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LightTropical,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.startup_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = "${uiState.hstClock} • ${uiState.weather.tempF}°F • ${uiState.weather.alertHeadline}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TropicalAqua,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AlohaGradientButton(
                                text = stringResource(R.string.startup_launch_map),
                                onClick = onOpenLiveMap,
                                style = AlohaButtonStyle.PRIMARY,
                                icon = Icons.Filled.Map,
                                testTagName = "startup_launch_map_button",
                                modifier = Modifier.weight(1f)
                            )
                            AlohaGradientButton(
                                text = stringResource(R.string.startup_verify_photo),
                                onClick = onOpenVerifyAi,
                                style = AlohaButtonStyle.AI,
                                icon = Icons.Filled.CameraAlt,
                                testTagName = "startup_verify_photo_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Live Island Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransitMetricTile("ON-TIME", "$onTimePct%", if (onTimePct >= 75) FernGreen else SunsetGold, Modifier.weight(1f))
                TransitMetricTile("AVG DELAY", "${String.format(Locale.US, "%.1f", avgDelay)}m", delayAccentColor(avgDelay.roundToInt()), Modifier.weight(1f))
                TransitMetricTile("ACCURACY", "${uiState.accuracySummary.overallAccuracyPercent}%", LightTropical, Modifier.weight(1f))
                TransitMetricTile("WEATHER", "${uiState.weather.tempF}°F", LagoonBlue, Modifier.weight(0.95f))
            }

            // 2B. Live Island Fleet Pulse & Road Operations (anchors first viewport below Command Center GIF)
            AlohaGlassCard(
                borderColor = LagoonBlue.copy(alpha = 0.56f),
                modifier = Modifier.testTag("startup_live_fleet_pulse_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeritageAccentPill(
                        text = "LIVE FLEET PULSE • ${uiState.buses.size} ACTIVE",
                        accentColor = TropicalAqua
                    )
                    TextButton(
                        onClick = onOpenLiveMap,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("startup_pulse_view_all_button")
                    ) {
                        Text("Track All", style = MaterialTheme.typography.labelMedium, color = SunsetGold)
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open all active buses on live map",
                            tint = SunsetGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                uiState.buses.take(3).forEach { bus ->
                    val statusColor = delayAccentColor(bus.delayMinutes)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianSub.copy(alpha = 0.90f),
                            border = BorderStroke(1.1.dp, statusColor.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, top = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectBusOnMap(bus.busId) }
                                .testTag("startup_pulse_bus_${bus.routeId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 74.dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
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
                                            color = PacificCyan
                                        )
                                        DelayStatusBadge(bus.delayMinutes)
                                    }
                                    Text(
                                        text = "Next: ${bus.nextStopName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${bus.speedMph} mph • ${bus.timetableStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${bus.etaNextStopMin}m",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = statusColor
                                    )
                                    Text(
                                        text = "${bus.progressPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PacificSky
                                    )
                                }
                            }
                        }

                        ExplosiveBusBadge(
                            drawableRes = busStatusDrawableRes(bus),
                            contentDescription = "Route ${bus.shortCode} live pulse status",
                            glowColor = statusColor,
                            size = 90.dp,
                            onClick = { onSelectBusOnMap(bus.busId) },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = (-8).dp, y = (-6).dp)
                        )
                    }
                }

                HorizontalDivider(color = GlassBorder, thickness = 1.dp)

                // Live Weather & HDOT Corridor Status Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "HDOT & NWS Island Watch",
                            style = MaterialTheme.typography.labelMedium,
                            color = SunsetGold
                        )
                        Text(
                            text = "${HeleOnNetworkDataset.hdotTrafficZones.size} traffic corridors monitored • Rain ${String.format(Locale.US, "%.1f", uiState.weather.rainMmHr)} mm/hr • Wind ${uiState.weather.windMph.toInt()} mph",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenRiders,
                        border = BorderStroke(1.dp, FernGreen.copy(alpha = 0.72f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("startup_pulse_riders_button")
                    ) {
                        Text("Arrivals", style = MaterialTheme.typography.labelMedium, color = LightTropical)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 3. Animated Hele-On Bus & Volcanic Island Wave Showcase (cleanly below the fold)
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = OceanDeepStart),
                border = BorderStroke(1.6.dp, LagoonBlue.copy(alpha = 0.72f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("startup_wayfinder_wave_card")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clickable(onClick = onOpenLiveMap)
                    ) {
                        AnimatedAssetGif(
                            assetName = "anim_bus_island_wave.gif",
                            contentDescription = stringResource(R.string.startup_wayfinder_cd),
                            scaleType = ImageView.ScaleType.CENTER_CROP,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.62f to Color.Transparent,
                                            1.0f to OceanDeepStart.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeritageAccentPill(
                                text = "WAYFINDING • LIVE ISLAND CORRIDORS",
                                accentColor = TropicalAqua,
                                containerColor = OceanDeepStart.copy(alpha = 0.86f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open live corridor map",
                                tint = SunsetGold
                            )
                        }
                    }

                    // Quick Sector Jump Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassSurface)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CorridorSector.entries.forEach { sector ->
                            AssistChip(
                                onClick = { onOpenMapWithSector(sector) },
                                label = {
                                    Text(
                                        text = sector.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Explore,
                                        contentDescription = null,
                                        tint = SunsetGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = OceanElevatedGlass.copy(alpha = 0.85f)
                                ),
                                border = BorderStroke(1.dp, LagoonBlue.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("startup_sector_${sector.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 4. Command Center Launchpad (2x2 Illustrated Hawaiian Modules)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StartupModuleCard(
                    iconRes = R.drawable.btn_live_bus_tracking,
                    title = "Live Bus Map",
                    subtitle = "${uiState.buses.size} routes moving",
                    accentColor = LagoonBlue,
                    testTagName = "startup_tile_live_map",
                    onClick = onOpenLiveMap,
                    modifier = Modifier.weight(1f)
                )
                StartupModuleCard(
                    iconRes = R.drawable.btn_ai_route_prediction,
                    title = "Gemini AI",
                    subtitle = "Delay & risk forecasts",
                    accentColor = LavaOrange,
                    testTagName = "startup_tile_ai_forecast",
                    onClick = onOpenAnalyticsForecast,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StartupModuleCard(
                    iconRes = R.drawable.btn_community_sighting,
                    title = "Rider Hub",
                    subtitle = "Stops, ETAs & crowds",
                    accentColor = FernGreen,
                    testTagName = "startup_tile_riders",
                    onClick = onOpenRiders,
                    modifier = Modifier.weight(1f)
                )
                StartupModuleCard(
                    iconRes = R.drawable.btn_traffic_intelligence,
                    title = "Weather & HDOT",
                    subtitle = "Radar & traffic layers",
                    accentColor = SunsetGold,
                    testTagName = "startup_tile_weather_traffic",
                    onClick = onOpenMapWeatherTraffic,
                    modifier = Modifier.weight(1f)
                )
            }

            // 5. High-Resolution Command Center Panorama & Official Hele-On Schedule Portal
            AlohaGlassCard(
                borderColor = SunsetGold.copy(alpha = 0.52f),
                modifier = Modifier.testTag("startup_hd_panorama_card")
            ) {
                HeritageAccentPill(
                    text = "HELE-ON • OFFICIAL COUNTY OF HAWAIʻI LINKS",
                    accentColor = SunsetGold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_command_center),
                        contentDescription = stringResource(R.string.startup_panorama_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = R.drawable.frame_polynesian_border),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.55f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL) },
                        border = BorderStroke(1.dp, SunsetGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("startup_official_schedules_button")
                    ) {
                        Text("Schedules", style = MaterialTheme.typography.labelMedium, color = SunsetGold)
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open official Hele-On schedules",
                            tint = SunsetGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { openExternalUrl(context, OfficialHeleOnLinks.LIVE_TRACKER_URL) },
                        border = BorderStroke(1.dp, LagoonBlue.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("startup_official_tracker_button")
                    ) {
                        Text("MyHeleOnBus", style = MaterialTheme.typography.labelMedium, color = TropicalAqua)
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open official MyHeleOnBus tracker",
                            tint = TropicalAqua,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StartupModuleCard(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GlassSurface,
        border = BorderStroke(1.4.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .heightIn(min = 122.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(62.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
