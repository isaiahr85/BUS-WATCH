package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.theme.*
import java.util.Locale

fun openExternalUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

/**
 * Official Hele-On Schedule Links & Live Simulation Accuracy Audit Card.
 * Correlates real HST time, official route corridors, road distances, posted speed limits,
 * and simulated bus physics across all 12 Hawaiʻi Island routes.
 */
@Composable
fun ScheduleCorrelationAuditCard(
    summary: SystemAccuracySummary,
    onSyncToHstSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAllRoutes by remember { mutableStateOf(false) }
    val visibleAudits = if (showAllRoutes) summary.routeAudits else summary.routeAudits.take(5)

    AlohaGlassCard(
        borderColor = TropicalAqua.copy(alpha = 0.60f),
        modifier = modifier.testTag("schedule_accuracy_audit_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                HeritageAccentPill(
                    text = "HELE-ON • OFFICIAL SCHEDULE AUDIT",
                    accentColor = LightTropical
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Schedule Correlation & Twin Accuracy",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = "${summary.hstAuditTime} • ${summary.verifiedCorridorsCount}/${summary.totalRoutesCount} official corridors verified",
                    style = MaterialTheme.typography.labelSmall,
                    color = TropicalAqua
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldContainer,
                border = BorderStroke(1.2.dp, FernGreen)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${summary.overallAccuracyPercent}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = LightTropical
                    )
                    Text(
                        text = "ACCURACY",
                        style = MaterialTheme.typography.labelSmall,
                        color = FernGreen
                    )
                }
            }
        }

        // Verification Checklist Badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AuditStatusPill(
                label = if (summary.physicsValidationPassed) "Speed/Distance Physics OK" else "Physics Check Warning",
                positive = summary.physicsValidationPassed
            )
            AuditStatusPill(
                label = "${summary.activeScheduledRoutesCount}/${summary.totalRoutesCount} In HST Service Window",
                positive = summary.activeScheduledRoutesCount > 0
            )
            AuditStatusPill(
                label = if (summary.nwsWeatherCorrelated) "NWS Live Synced" else "NWS Baseline",
                positive = summary.nwsWeatherCorrelated
            )
            AuditStatusPill(
                label = "${summary.communityCalibrationsCount} Crowd Calibrations",
                positive = summary.communityCalibrationsCount > 0
            )
        }

        // Sync Fleet to Real HST Timetable Button
        AlohaGradientButton(
            text = "Correlate & Snap Fleet to Official HST Clock",
            onClick = onSyncToHstSchedule,
            style = AlohaButtonStyle.PRIMARY,
            icon = Icons.Filled.Sync,
            testTagName = "sync_fleet_hst_timetable_button",
            modifier = Modifier.fillMaxWidth()
        )

        // Official Hawaiʻi County Mass Transit Links Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfficialLinkChip(
                label = "Official Schedules",
                url = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
                testTagName = "audit_link_official_schedules",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL) }
            )
            OfficialLinkChip(
                label = "myheleonbus.org",
                url = OfficialHeleOnLinks.LIVE_TRACKER_URL,
                testTagName = "audit_link_live_tracker",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.LIVE_TRACKER_URL) }
            )
            OfficialLinkChip(
                label = "Rider Alerts",
                url = OfficialHeleOnLinks.RIDER_ALERTS_URL,
                testTagName = "audit_link_rider_alerts",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.RIDER_ALERTS_URL) }
            )
            OfficialLinkChip(
                label = "@heleonbus",
                url = OfficialHeleOnLinks.OFFICIAL_X_URL,
                testTagName = "audit_link_x_heleonbus",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.OFFICIAL_X_URL) }
            )
        }

        // Per-Route Correlation Breakdown
        visibleAudits.forEach { audit ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianSub,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Rt ${audit.shortCode}",
                                style = MaterialTheme.typography.titleSmall,
                                color = LagoonBlue
                            )
                            Text(
                                text = "${audit.accuracyScorePercent}% match",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (audit.accuracyScorePercent >= 88) FernGreen else SunsetGold
                            )
                            if (audit.isInOfficialHstWindow) {
                                Text(
                                    text = "• LIVE HST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LightTropical
                                )
                            }
                        }
                        Text(
                            text = audit.routeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", audit.corridorRoadMiles)} mi • Sim ${audit.simulatedMph} mph (Sched ${String.format(Locale.US, "%.0f", audit.scheduledAvgMph)} / Lim ${audit.speedLimitMph.toInt()}) • ${audit.activeOrNextDepartureHst}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    TextButton(
                        onClick = { openExternalUrl(context, audit.officialScheduleUrl) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audit_route_schedule_${audit.shortCode}")
                    ) {
                        Text("PDF", style = MaterialTheme.typography.labelMedium, color = SunsetGold)
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open official schedule for Route ${audit.shortCode}",
                            tint = SunsetGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (summary.routeAudits.size > 5) {
            TextButton(
                onClick = { showAllRoutes = !showAllRoutes },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
                    .testTag("toggle_all_route_audits_button")
            ) {
                Text(
                    text = if (showAllRoutes) "Show Top 5 Corridors" else "Inspect All ${summary.routeAudits.size} Corridors",
                    style = MaterialTheme.typography.labelLarge,
                    color = LagoonBlue
                )
            }
        }
    }
}

/**
 * Official Hele-On Schedule Directory & Agency Contact Card for Riders.
 */
@Composable
fun OfficialScheduleDirectoryCard(
    routes: List<HeleOnRoute>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val shownRoutes = if (expanded) routes else routes.take(4)

    AlohaGlassCard(
        borderColor = SunsetGold.copy(alpha = 0.55f),
        modifier = modifier.testTag("official_schedule_directory_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Official Hele-On Bus Schedules",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = "County of Hawaiʻi Mass Transit • ${OfficialHeleOnLinks.DISPATCH_PHONE}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SunsetGold
                )
            }
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Official Hele-On links",
                tint = LightTropical,
                modifier = Modifier.size(28.dp)
            )
        }

        // Primary Official Links Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfficialLinkChip(
                label = "All Schedules & Maps",
                url = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
                testTagName = "riders_official_schedules_link",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL) }
            )
            OfficialLinkChip(
                label = "Live Tracker (myheleonbus)",
                url = OfficialHeleOnLinks.LIVE_TRACKER_URL,
                testTagName = "riders_official_tracker_link",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.LIVE_TRACKER_URL) }
            )
            OfficialLinkChip(
                label = "News & Rider Alerts",
                url = OfficialHeleOnLinks.RIDER_ALERTS_URL,
                testTagName = "riders_official_alerts_link",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.RIDER_ALERTS_URL) }
            )
            OfficialLinkChip(
                label = "x.com/@heleonbus",
                url = OfficialHeleOnLinks.OFFICIAL_X_URL,
                testTagName = "riders_official_x_link",
                onClick = { openExternalUrl(context, OfficialHeleOnLinks.OFFICIAL_X_URL) }
            )
        }

        shownRoutes.forEach { route ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSub)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rt ${route.shortCode} • ${route.name.substringAfter("— ").ifBlank { route.name }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${route.serviceDays} • ${route.baseDurationMin}m trip • ${route.scheduledDeparturesHst.first()}–${route.scheduledDeparturesHst.last()} HST",
                        style = MaterialTheme.typography.labelSmall,
                        color = TropicalAqua,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = { openExternalUrl(context, route.officialScheduleUrl) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rider_route_schedule_${route.shortCode}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = "Open official schedule for Route ${route.shortCode}",
                        tint = LagoonBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Schedule", style = MaterialTheme.typography.labelSmall, color = LagoonBlue)
                }
            }
        }

        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp)
                .testTag("toggle_official_schedule_directory")
        ) {
            Text(
                text = if (expanded) "Show Fewer Routes" else "View All ${routes.size} Official Route Timetables",
                style = MaterialTheme.typography.labelLarge,
                color = SunsetGold
            )
        }
    }
}

@Composable
private fun AuditStatusPill(label: String, positive: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (positive) EmeraldContainer else AmberContainer,
        border = BorderStroke(1.dp, (if (positive) FernGreen else SunsetGold).copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (positive) LightTropical else SunsetGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (positive) LightTropical else SunsetGold
            )
        }
    }
}

@Composable
private fun OfficialLinkChip(
    label: String,
    url: String,
    testTagName: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall, color = InkPrimary) },
        trailingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open $url",
                tint = LagoonBlue,
                modifier = Modifier.size(15.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = OceanElevatedGlass
        ),
        border = BorderStroke(1.dp, LagoonBlue.copy(alpha = 0.55f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTagName)
    )
}
