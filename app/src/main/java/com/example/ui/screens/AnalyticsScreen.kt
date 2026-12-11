package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TransitTwinViewModel
import com.example.viewmodel.TransitUiState
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: TransitUiState,
    viewModel: TransitTwinViewModel,
    modifier: Modifier = Modifier
) {
    val avgDelay = remember(uiState.buses) {
        if (uiState.buses.isEmpty()) 0.0 else uiState.buses.map { it.delayMinutes }.average()
    }
    val onTimePct = remember(uiState.buses) {
        if (uiState.buses.isEmpty()) 100 else (uiState.buses.count { it.delayMinutes < 5 } * 100 / uiState.buses.size)
    }

    val mascotForecastSummary = when (val fState = uiState.forecastTaskState) {
        is AiTaskState.Success -> "Reliability ${fState.data.islandReliabilityScore}% • ${fState.data.topBottleneckAlert}"
        is AiTaskState.Loading -> fState.status
        is AiTaskState.Error -> "Could not refresh forecast — tap to retry with Gemini AI."
        is AiTaskState.Idle -> "Aloha! Tap Run Forecast for live Gemini delay probabilities, Saddle Road & Hwy 130 bottlenecks, and transfer risks."
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 0. Animated Hawaiʻi Island Transit Command Hero Banner
            PolynesianFramedGifCard(
                gifAssetName = "anim_hawaii_transit_map.gif",
                contentDescription = "Animated Hawaiʻi Island transit network map",
                badgeLabel = "ALOHA • ISLAND INTELLIGENCE • $onTimePct% ON-TIME",
                title = "Transit Intelligence Command Center",
                subtitle = "${uiState.buses.size} active routes • ${uiState.weather.tempF}°F • ${uiState.weather.alertHeadline}",
                height = 372.dp,
                testTagName = "analytics_hero_command_banner"
            )

            // 1. Operational KPI Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransitMetricTile("ON-TIME", "$onTimePct%", if (onTimePct >= 75) FernGreen else SunsetGold, Modifier.weight(1f))
                TransitMetricTile("ACCURACY", "${uiState.accuracySummary.overallAccuracyPercent}%", LightTropical, Modifier.weight(1f))
                TransitMetricTile("AVG DELAY", "${"%.1f".format(avgDelay)}m", delayAccentColor(avgDelay.roundToInt()), Modifier.weight(1f))
                TransitMetricTile("RECAL", "${uiState.calibrations.sumOf { it.recalibrationCount }}", SunsetGold, Modifier.weight(0.9f))
            }

            // 1A. Official Hele-On Schedule Links & Live Simulation Accuracy Audit
            ScheduleCorrelationAuditCard(
                summary = uiState.accuracySummary,
                onSyncToHstSchedule = viewModel::realignFleetToHstSchedule
            )

            // 1B. KAI (Knowledge Assisted Intelligence) Mascot Forecasting Briefing
            HawaiianAiMascotCard(
                title = "KAI • AI Forecast Guide",
                message = mascotForecastSummary,
                actionLabel = "Run Gemini Forecast",
                onActionClick = viewModel::runAiTransitForecast,
                buttonStyle = AlohaButtonStyle.AI,
                heritageTag = "WAYFINDING • KAI AI",
                isLoading = uiState.forecastTaskState is AiTaskState.Loading,
                testTagName = "analytics_mascot_card"
            )

            // 2. Gemini AI Forecasting & Predictive Analytics Card
            AlohaGlassCard(
                borderColor = LavaOrange.copy(alpha = 0.62f),
                modifier = Modifier.testTag("ai_forecast_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.btn_ai_route_prediction),
                            contentDescription = "AI Route Prediction icon",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("AI Delay & Transfer Forecaster", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text("Gemini Predictive Transit Analytics", style = MaterialTheme.typography.labelSmall, color = TropicalAqua)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    AlohaGradientButton(
                        text = "Forecast",
                        onClick = viewModel::runAiTransitForecast,
                        style = AlohaButtonStyle.AI,
                        enabled = uiState.forecastTaskState !is AiTaskState.Loading,
                        isLoading = uiState.forecastTaskState is AiTaskState.Loading,
                        testTagName = "run_ai_forecast_button"
                    )
                }

                when (val fState = uiState.forecastTaskState) {
                    is AiTaskState.Idle -> {
                        Text(
                            text = "Tap Forecast to analyze live Hele-On fleet positions, NWS rain/wind telemetry, HDOT roadwork, and logged sightings for delay probabilities and missed-transfer risks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PacificTeal)
                            Text(fState.status, style = MaterialTheme.typography.bodySmall, color = PacificSky)
                        }
                    }
                    is AiTaskState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrimsonContainer,
                            border = BorderStroke(1.dp, SafetyCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Forecast Error: ${fState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SafetyCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AiTaskState.Success -> {
                        val f = fState.data
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSub,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_forecast_result")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Island Reliability: ${f.islandReliabilityScore}%", style = MaterialTheme.typography.titleSmall, color = TropicalEmerald)
                                    Text(f.generatedAtHst, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                }
                                Text("Top Bottleneck: ${f.topBottleneckAlert}", style = MaterialTheme.typography.bodySmall, color = LavaAmber)
                                Text("Weather Impact: ${f.weatherImpactSummary}", style = MaterialTheme.typography.bodySmall, color = PacificSky)
                                Text("Demand Outlook: ${f.peakDemandOutlook}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }

                        f.routeForecasts.forEach { rf ->
                            val riskColor = when (rf.missedTransferRisk.uppercase()) {
                                "HIGH" -> SafetyCrimson
                                "MODERATE" -> LavaAmber
                                else -> TropicalEmerald
                            }
                            val matchedBus = uiState.buses.firstOrNull {
                                it.routeId.equals(rf.routeId, ignoreCase = true) ||
                                    it.shortCode.equals(rf.routeId.removePrefix("R-"), ignoreCase = true)
                            }
                            val forecastBusRes = matchedBus?.let(::busStatusDrawableRes) ?: when {
                                rf.expectedDelayMin >= 5 || rf.missedTransferRisk.equals("HIGH", ignoreCase = true) ->
                                    R.drawable.bus_status_delayed
                                else -> R.drawable.bus_status_active
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ObsidianSub.copy(alpha = 0.90f),
                                    border = BorderStroke(1.2.dp, riskColor.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, top = 14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 84.dp,
                                            end = 12.dp,
                                            top = 12.dp,
                                            bottom = 12.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${rf.routeId} • ${rf.routeName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "${rf.delayProbabilityPercent}% prob",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = riskColor
                                            )
                                        }
                                        Text(
                                            text = "Exp Delay: +${rf.expectedDelayMin}m • Wait: ${rf.passengerWaitMin}m • Rel: ${rf.reliabilityScore}% • Risk: ${rf.missedTransferRisk}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PacificSky
                                        )
                                        Text(
                                            text = rf.bottleneckReason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                }

                                ExplosiveBusBadge(
                                    drawableRes = forecastBusRes,
                                    contentDescription = "${rf.routeId} AI forecast bus status",
                                    glowColor = riskColor,
                                    size = 104.dp,
                                    testTagName = "ai_route_bus_badge_${rf.routeId}",
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .offset(x = (-10).dp, y = (-10).dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2B. Aloha Wayfinder Gamification — Achievements & 7 Hawaiian Badges
            AlohaGamificationCard(uiState = uiState)

        // 3. Simulation Speed & Weather Scenario Controls
        AlohaGlassCard(borderColor = LagoonBlue.copy(alpha = 0.45f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.btn_weather_layer),
                        contentDescription = "Weather layer controls",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(50.dp)
                    )
                    Image(
                        painter = painterResource(id = R.drawable.btn_traffic_intelligence),
                        contentDescription = "Traffic intelligence controls",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(50.dp)
                    )
                    Text("Digital Twin Simulator & Weather Controls", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                }

                // Speed Multiplier Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speed:", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    listOf(0.5f, 1.0f, 2.0f, 4.0f).forEach { speed ->
                        FilterChip(
                            selected = uiState.simSpeedMultiplier == speed,
                            onClick = { viewModel.setSimSpeed(speed) },
                            label = { Text("${speed}x", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sim_speed_${speed}")
                        )
                    }
                }

                // Weather Scenario Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { viewModel.triggerWeatherScenario(1.5f, 14f, false, "Nominal Trade Winds") },
                        label = { Text("Trade Winds", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    AssistChip(
                        onClick = { viewModel.triggerWeatherScenario(9.5f, 22f, false, "Hilo / Puna Rain Band") },
                        label = { Text("Windward Rain", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    AssistChip(
                        onClick = { viewModel.triggerWeatherScenario(18.5f, 34f, true, "Kona Low Flash Flood Watch") },
                        label = { Text("Kona Low Flood", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("weather_preset_kona_low")
                    )
                    AssistChip(
                        onClick = viewModel::syncLiveNwsWeather,
                        label = { Text("Live NWS Sync", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                // METAR Station Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetarStation.entries.forEach { st ->
                        FilterChip(
                            selected = uiState.metarStation == st,
                            onClick = { viewModel.selectMetarStation(st) },
                            label = { Text("${st.code} • ${st.label}", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

        // 4. Live Fleet Delay Telemetry Chart (Compose Canvas)
        AlohaGlassCard(borderColor = GlassBorder) {
                Text("Route Delay Distribution (Live Minutes)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                uiState.buses.take(8).forEach { bus ->
                    val frac = (bus.delayMinutes.coerceAtLeast(1) / 25f).coerceIn(0.06f, 1f)
                    val barColor = delayAccentColor(bus.delayMinutes)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Rt ${bus.shortCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                            modifier = Modifier.width(44.dp)
                        )
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(12.dp)
                        ) {
                            drawRoundRect(
                                color = ObsidianElevated,
                                size = size,
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width * frac, size.height),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        Text(
                            text = "+${bus.delayMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = barColor,
                            modifier = Modifier.width(36.dp)
                        )
                    }
                }
            }

        // 4B. Animated Hawaiʻi Island Opportunity & Corridor Hotspots Card
        val hottestStop = uiState.stopAnalytics.firstOrNull()
        PolynesianFramedGifCard(
            gifAssetName = "anim_hawaii_transit_map.gif",
            contentDescription = "Animated Hawaiʻi Island opportunity and corridor hotspot map",
            badgeLabel = "WAYFINDING • DEMAND HEATMAP",
            title = "Island Opportunity & Corridor Hotspots",
            subtitle = if (hottestStop != null) {
                "Peak hotspot: ${hottestStop.stop.name} (${hottestStop.waitingEstimate} waiting • ~${hottestStop.avgWaitMin}m wait) • Waimea, Kona, Hilo, Pāhoa & Volcano."
            } else {
                "Predictive demand hotspots across Waimea, Waikoloa, Kona, Hilo, Pāhoa & Volcano."
            },
            height = 340.dp,
            testTagName = "analytics_opportunity_heatmap_card"
        )

        // 5. Bus Stop Demand Analytics & Crowding Leaderboard
        AlohaGlassCard(borderColor = GlassBorder) {
                Text("Top Bus Stop Demand & Wait Times", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                uiState.stopAnalytics.take(6).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianSub)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.stop.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Peak ${item.peakPeriodLabel} • Rel ${item.reliabilityPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${item.waitingEstimate} waiting", style = MaterialTheme.typography.labelMedium, color = if (item.crowdingScore >= 60) LavaAmber else PacificCyan)
                            Text("Wait ~${item.avgWaitMin}m", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                    }
                }
            }

        // 6. Historical Route Recalibrations (Persisted in Room)
        if (uiState.calibrations.isNotEmpty()) {
            AlohaGlassCard(borderColor = LagoonBlue.copy(alpha = 0.45f)) {
                Text("Real-Time Recalibration History", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                uiState.calibrations.forEach { cal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(OceanDeepStart.copy(alpha = 0.72f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${cal.routeId} (${cal.recalibrationCount}× calibrated)", style = MaterialTheme.typography.titleSmall, color = LagoonBlue)
                            Text(cal.lastSource, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                        Text(
                            text = "${cal.lastDeviationMeters}m / ${cal.delayOffsetMin}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = SunsetGold
                        )
                    }
                }
            }
        }

        // Independent Community Companion Policy Notice
        Text(
            text = stringResource(R.string.independent_tool_notice),
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        }
    }
}
