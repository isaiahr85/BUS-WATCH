package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiTaskState
import com.example.ui.theme.*
import com.example.viewmodel.TransitUiState

private data class WayfinderAchievement(
    val title: String,
    val detail: String,
    val unlocked: Boolean,
    val accent: Color,
    val icon: ImageVector
)

private data class HawaiianBadgeItem(
    val name: String,
    val meaning: String,
    val unlocked: Boolean,
    val accent: Color,
    val icon: ImageVector
)

@Composable
fun AlohaGamificationCard(
    uiState: TransitUiState,
    modifier: Modifier = Modifier
) {
    val sightingsCount = uiState.sightings.size
    val photoVerifiedCount = uiState.sightings.count { it.hasPhotoVerified }
    val pedReportsCount = uiState.pedestrianReports.size
    val recalCount = uiState.calibrations.sumOf { it.recalibrationCount }
    val uniqueRoutesTracked = remember(uiState.sightings, uiState.calibrations) {
        (uiState.sightings.map { it.routeId } + uiState.calibrations.map { it.routeId }).toSet().size
    }
    val hasForecast = uiState.forecastTaskState is AiTaskState.Success
    val hasWeatherSync = uiState.weather.stationCode.isNotBlank()

    val achievements = remember(
        sightingsCount,
        photoVerifiedCount,
        pedReportsCount,
        recalCount,
        uniqueRoutesTracked,
        hasForecast,
        hasWeatherSync,
        uiState.serviceAlerts.size
    ) {
        listOf(
            WayfinderAchievement("Island Explorer", "${uiState.buses.size} live routes tracked", uiState.buses.isNotEmpty(), LagoonBlue, Icons.Filled.Explore),
            WayfinderAchievement("Bus Spotter", "$sightingsCount community sightings", sightingsCount >= 1, FernGreen, Icons.Filled.DirectionsBus),
            WayfinderAchievement("Transit Master", "$recalCount twin recalibrations", recalCount >= 2, SunsetGold, Icons.Filled.WorkspacePremium),
            WayfinderAchievement("Community Navigator", "$pedReportsCount stop crowd reports", pedReportsCount >= 1, LightTropical, Icons.Filled.Groups),
            WayfinderAchievement("Aloha Ambassador", "$photoVerifiedCount Gemini photo scans", photoVerifiedCount >= 1, WaikikiPink, Icons.Filled.Verified),
            WayfinderAchievement("Weather Watcher", "NWS ${uiState.weather.stationCode} synced", hasWeatherSync, TropicalAqua, Icons.Filled.CloudQueue),
            WayfinderAchievement("Route Expert", "$uniqueRoutesTracked routes verified", uniqueRoutesTracked >= 2 || hasForecast, LavaOrange, Icons.Filled.AltRoute),
            WayfinderAchievement("Safety Champion", "${uiState.serviceAlerts.size} advisories monitored", uiState.serviceAlerts.isNotEmpty() || uiState.overlays.trafficHdot, EmberYellow, Icons.Filled.HealthAndSafety)
        )
    }

    val badges = remember(
        sightingsCount,
        photoVerifiedCount,
        pedReportsCount,
        recalCount,
        hasForecast,
        uiState.weather.hasFloodWarning
    ) {
        listOf(
            HawaiianBadgeItem("Honu", "Island Guardian", true, FernGreen, Icons.Filled.Shield),
            HawaiianBadgeItem("Kukui Nut", "Guiding Light", hasForecast || sightingsCount >= 1, SunsetGold, Icons.Filled.AutoAwesome),
            HawaiianBadgeItem("Outrigger Canoe", "Wayfinder Crew", pedReportsCount >= 1 || sightingsCount >= 1, LagoonBlue, Icons.Filled.Sailing),
            HawaiianBadgeItem("Wayfinding Star", "Celestial Accuracy", recalCount >= 1, TropicalAqua, Icons.Filled.Star),
            HawaiianBadgeItem("Mauna Kea Summit", "Peak Insight", hasForecast, AlohaPeach, Icons.Filled.Landscape),
            HawaiianBadgeItem("Volcano Explorer", "Lava Alert Ready", uiState.weather.hasFloodWarning || uiState.serviceAlerts.isNotEmpty(), LavaOrange, Icons.Filled.LocalFireDepartment),
            HawaiianBadgeItem("Hibiscus Flower", "Aloha Spirit", photoVerifiedCount >= 1 || (sightingsCount + pedReportsCount) >= 2, WaikikiPink, Icons.Filled.LocalFlorist)
        )
    }

    val unlockedAchievements = achievements.count { it.unlocked }
    val unlockedBadges = badges.count { it.unlocked }
    val wayfinderXp = (unlockedAchievements * 120) + (sightingsCount * 45) + (photoVerifiedCount * 85) + (pedReportsCount * 35)
    val rankTitle = when {
        wayfinderXp >= 900 -> "Master Wayfinder"
        wayfinderXp >= 600 -> "Island Navigator"
        wayfinderXp >= 350 -> "Transit Scout"
        else -> "Aloha Explorer"
    }

    AlohaGlassCard(
        borderColor = SunsetGold.copy(alpha = 0.55f),
        modifier = modifier.testTag("aloha_gamification_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HeritageAccentPill(
                    text = "WAYFINDING • ALOHA REWARDS",
                    accentColor = SunsetGold
                )
                Text(
                    text = "$rankTitle • $wayfinderXp XP",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KukuiGreen.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, FernGreen)
            ) {
                Text(
                    text = "$unlockedAchievements/8 • $unlockedBadges/7",
                    style = MaterialTheme.typography.labelMedium,
                    color = LightTropical,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        LinearProgressIndicator(
            progress = { (unlockedAchievements / 8f).coerceIn(0.12f, 1f) },
            color = SunsetGold,
            trackColor = OceanDeepStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
        )

        Text(
            text = "Hawaiian Wayfinder Badges ($unlockedBadges of ${badges.size} Earned)",
            style = MaterialTheme.typography.titleSmall,
            color = TropicalAqua
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            badges.forEach { badge ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (badge.unlocked) badge.accent.copy(alpha = 0.18f) else OceanDeepStart.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (badge.unlocked) 1.4.dp else 1.dp,
                        color = if (badge.unlocked) badge.accent else GlassBorder
                    ),
                    modifier = Modifier.width(108.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            badge.accent.copy(alpha = if (badge.unlocked) 0.45f else 0.12f),
                                            OceanDeepStart.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        ) {
                            Icon(
                                imageVector = badge.icon,
                                contentDescription = badge.name,
                                tint = if (badge.unlocked) badge.accent else InkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = badge.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (badge.unlocked) InkPrimary else InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = badge.meaning,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badge.unlocked) badge.accent else InkMuted.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Text(
            text = "Community Transit Achievements",
            style = MaterialTheme.typography.titleSmall,
            color = SunsetGold
        )

        // Two-column compact achievement grid
        achievements.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { ach ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (ach.unlocked) OceanDeepStart.copy(alpha = 0.78f) else OceanDeepStart.copy(alpha = 0.40f),
                        border = BorderStroke(
                            1.dp,
                            if (ach.unlocked) ach.accent.copy(alpha = 0.65f) else GlassBorder
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = ach.icon,
                                contentDescription = ach.title,
                                tint = if (ach.unlocked) ach.accent else InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ach.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ach.unlocked) InkPrimary else InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ach.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ach.unlocked) ach.accent else InkMuted.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
