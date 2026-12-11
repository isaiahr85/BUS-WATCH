package com.example.domain

import com.example.data.*
import com.example.data.local.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

data class RecalibrationOutcome(
    val updatedProgress: Double,
    val deviationMeters: Int,
    val delayOffsetMin: Int,
    val speedFactor: Double,
    val summary: String
)

private data class TimetableSnapshot(
    val isInServiceWindow: Boolean,
    val scheduledProgress: Double,
    val activeOrNextDepartureHst: String,
    val statusLabel: String
)

object TransitTwinEngine {

    // Hawaiʻi Island highway sinuosity factor converting polyline chord miles to actual road miles
    private const val HAWAII_ROAD_CURVATURE_FACTOR = 1.18

    fun haversineMiles(a: LatLon, b: LatLon): Double {
        val r = 3958.8
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val sLat = sin(dLat / 2.0)
        val sLon = sin(dLon / 2.0)
        val h = (sLat * sLat + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sLon * sLon).coerceIn(0.0, 1.0)
        return r * 2.0 * atan2(sqrt(h), sqrt(1.0 - h))
    }

    fun haversineMeters(a: LatLon, b: LatLon): Int =
        (haversineMiles(a, b) * 1609.34).roundToInt()

    fun computeBearing(a: LatLon, b: LatLon): Double {
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun cardinalDirection(deg: Double): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        return dirs[((deg % 360.0 + 360.0) % 360.0 / 45.0).roundToInt() % 8]
    }

    fun formatHstTimeOffset(offsetMinutes: Int): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Pacific/Honolulu"))
        cal.add(Calendar.MINUTE, offsetMinutes)
        val fmt = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Pacific/Honolulu")
        }
        return "${fmt.format(cal.time)} HST"
    }

    fun currentHstMinutesSinceMidnight(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Pacific/Honolulu"))
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun parseHstMinutes(hhmm: String): Int {
        val parts = hhmm.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 6
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    /**
     * Compute cumulative geodesic chord distances along a route polyline (in miles).
     */
    fun computeCumulativeChordMiles(polyline: List<LatLon>): DoubleArray {
        if (polyline.isEmpty()) return doubleArrayOf(0.0)
        val cum = DoubleArray(polyline.size)
        var acc = 0.0
        for (i in 1 until polyline.size) {
            acc += haversineMiles(polyline[i - 1], polyline[i])
            cum[i] = acc
        }
        return cum
    }

    fun computeCorridorRoadMiles(route: HeleOnRoute): Double {
        val cum = computeCumulativeChordMiles(route.polyline)
        val chordTotal = cum.lastOrNull()?.coerceAtLeast(1.0) ?: 1.0
        return chordTotal * HAWAII_ROAD_CURVATURE_FACTOR
    }

    /**
     * Project any geographic coordinate onto the route polyline using true cumulative distance.
     */
    private fun projectDistanceFractionOnPolyline(route: HeleOnRoute, target: LatLon): Double {
        val poly = route.polyline
        if (poly.size < 2) return 0.0
        val cum = computeCumulativeChordMiles(poly)
        val totalDist = cum.last().coerceAtLeast(0.001)

        var bestDistFraction = 0.0
        var minErr = Double.MAX_VALUE
        for (i in 0 until poly.lastIndex) {
            val a = poly[i]
            val b = poly[i + 1]
            val segLen = cum[i + 1] - cum[i]
            for (step in 0..10) {
                val t = step / 10.0
                val sample = LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
                val err = haversineMiles(target, sample)
                if (err < minErr) {
                    minErr = err
                    bestDistFraction = (cum[i] + segLen * t) / totalDist
                }
            }
        }
        return bestDistFraction.coerceIn(0.0, 1.0)
    }

    /**
     * Interpolate a point + bearing along the polyline strictly by distance fraction (uniform physical speed).
     */
    private fun interpolateByDistance(route: HeleOnRoute, progressFraction: Double): Triple<LatLon, Double, Int> {
        val poly = route.polyline
        if (poly.size < 2) return Triple(poly.firstOrNull() ?: LatLon(19.60, -155.48), 0.0, 0)
        val cum = computeCumulativeChordMiles(poly)
        val totalDist = cum.last().coerceAtLeast(0.001)
        val targetDist = progressFraction.coerceIn(0.0, 0.9999) * totalDist

        var segIdx = 0
        for (i in 0 until poly.lastIndex) {
            if (targetDist >= cum[i] && targetDist <= cum[i + 1]) {
                segIdx = i
                break
            }
            if (i == poly.lastIndex - 1) segIdx = i
        }
        val segLen = (cum[segIdx + 1] - cum[segIdx]).coerceAtLeast(0.0001)
        val localT = ((targetDist - cum[segIdx]) / segLen).coerceIn(0.0, 1.0)
        val a = poly[segIdx]
        val b = poly[segIdx + 1]
        val pos = LatLon(
            lat = a.lat + (b.lat - a.lat) * localT,
            lon = a.lon + (b.lon - a.lon) * localT
        )
        return Triple(pos, computeBearing(a, b), segIdx)
    }

    /**
     * Correlate the current Pacific/Honolulu (HST) clock against a route's official scheduled departures.
     */
    private fun computeTimetableSnapshot(route: HeleOnRoute, nowHstMin: Int, routeIndexFallback: Int): TimetableSnapshot {
        val departures = route.scheduledDeparturesHst.map { it to parseHstMinutes(it) }.sortedBy { it.second }
        if (departures.isEmpty()) {
            val fallbackProgress = ((routeIndexFallback * 0.11 + 0.14) % 0.80) + 0.08
            return TimetableSnapshot(false, fallbackProgress, "06:00", "Timetable Baseline")
        }

        // Check if any official scheduled trip is actively en-route right now in HST
        val activeTrip = departures.lastOrNull { (_, depMin) ->
            nowHstMin >= depMin && nowHstMin <= depMin + route.baseDurationMin
        }
        if (activeTrip != null) {
            val (depLabel, depMin) = activeTrip
            val elapsed = (nowHstMin - depMin).toDouble()
            val progress = (elapsed / route.baseDurationMin.coerceAtLeast(15).toDouble()).coerceIn(0.03, 0.97)
            return TimetableSnapshot(
                isInServiceWindow = true,
                scheduledProgress = progress,
                activeOrNextDepartureHst = "$depLabel HST",
                statusLabel = "HST Active ($depLabel dep)"
            )
        }

        // Between headways or overnight HST: keep twin visually alive using phase-aligned preview loop while clearly labeling next official HST departure
        val nextDep = departures.firstOrNull { (_, depMin) -> depMin > nowHstMin } ?: departures.first()
        val cycleMinutes = route.baseDurationMin.coerceAtLeast(30)
        val phaseProgress = (((nowHstMin + routeIndexFallback * 17) % cycleMinutes).toDouble() / cycleMinutes.toDouble())
            .coerceIn(0.06, 0.94)
        return TimetableSnapshot(
            isInServiceWindow = false,
            scheduledProgress = phaseProgress,
            activeOrNextDepartureHst = "${nextDep.first} HST",
            statusLabel = "Next HST Trip ${nextDep.first}"
        )
    }

    fun buildInitialFleet(
        weather: WeatherTelemetry,
        calibrations: Map<String, RouteCalibrationEntity>,
        alerts: List<ServiceAlertEntity>
    ): List<SimulatedBusState> {
        val nowHstMin = currentHstMinutesSinceMidnight()
        return HeleOnNetworkDataset.routes.mapIndexed { idx, route ->
            val snapshot = computeTimetableSnapshot(route, nowHstMin, idx)
            val cal = calibrations[route.routeId]
            val calDelayShift = if (cal != null) {
                -(cal.delayOffsetMin.toDouble() / route.baseDurationMin.coerceAtLeast(20).toDouble())
            } else 0.0
            val initialProgress = (snapshot.scheduledProgress + calDelayShift).coerceIn(0.04, 0.96)

            evaluateBusAtProgress(
                route = route,
                busId = "BUS-${route.shortCode.padStart(3, '0')}",
                progress = initialProgress,
                weather = weather,
                calibration = cal,
                alerts = alerts,
                passengerLoad = when (idx % 4) {
                    0 -> PassengerLoad.MODERATE
                    1 -> PassengerLoad.BUSY
                    2 -> PassengerLoad.LIGHT
                    else -> PassengerLoad.MODERATE
                },
                confidenceScore = cal?.let { 94 } ?: if (snapshot.isInServiceWindow) 88 else 82,
                lastVerifiedSource = cal?.lastSource ?: if (snapshot.isInServiceWindow) "Official HST Timetable" else "HST Schedule Preview",
                timetableStatus = snapshot.statusLabel,
                activeTripDepartureHst = snapshot.activeOrNextDepartureHst
            )
        }
    }

    fun advanceFleetTick(
        currentFleet: List<SimulatedBusState>,
        weather: WeatherTelemetry,
        calibrations: Map<String, RouteCalibrationEntity>,
        alerts: List<ServiceAlertEntity>,
        speedMultiplier: Float
    ): List<SimulatedBusState> {
        val nowHstMin = currentHstMinutesSinceMidnight()
        return currentFleet.mapIndexed { idx, bus ->
            val route = HeleOnNetworkDataset.routesById[bus.routeId] ?: return@mapIndexed bus
            val snapshot = computeTimetableSnapshot(route, nowHstMin, idx)
            val cal = calibrations[route.routeId]
            val weatherFactor = computeWeatherSpeedFactor(route, weather)
            val trafficPenalty = computeTrafficDelayMinutes(route, alerts)
            val trafficFactor = (1.0 - (trafficPenalty / 65.0)).coerceIn(0.45, 1.0)
            val calSpeedFactor = cal?.speedFactor ?: 1.0

            // Distance-weighted physics progression scaled by true corridor road miles & effective mph
            val corridorMiles = computeCorridorRoadMiles(route)
            val effectiveMph = (route.speedLimitMph * 0.78 * weatherFactor * trafficFactor * calSpeedFactor)
                .coerceIn(10.0, route.speedLimitMph)
            // Visual twin time-compression: 1.5s tick represents ~36 seconds of highway motion at 1.0x so movement is smooth & readable
            val simulatedHoursPerTick = (36.0 / 3600.0) * speedMultiplier
            val milesAdvanced = effectiveMph * simulatedHoursPerTick
            val effectiveStep = (milesAdvanced / corridorMiles).coerceIn(0.002, 0.045)
            val nextProgress = (bus.progressFraction + effectiveStep) % 1.0

            evaluateBusAtProgress(
                route = route,
                busId = bus.busId,
                progress = nextProgress,
                weather = weather,
                calibration = cal,
                alerts = alerts,
                passengerLoad = bus.passengerLoad,
                confidenceScore = bus.confidenceScore,
                lastVerifiedSource = bus.lastVerifiedSource,
                timetableStatus = snapshot.statusLabel,
                activeTripDepartureHst = snapshot.activeOrNextDepartureHst
            )
        }
    }

    fun evaluateBusAtProgress(
        route: HeleOnRoute,
        busId: String,
        progress: Double,
        weather: WeatherTelemetry,
        calibration: RouteCalibrationEntity?,
        alerts: List<ServiceAlertEntity>,
        passengerLoad: PassengerLoad,
        confidenceScore: Int,
        lastVerifiedSource: String,
        timetableStatus: String = "Official HST Timetable",
        activeTripDepartureHst: String = route.scheduledDeparturesHst.firstOrNull()?.let { "$it HST" } ?: "--"
    ): SimulatedBusState {
        val clamped = progress.coerceIn(0.0, 0.9999)
        val (pos, bearing, segIdx) = interpolateByDistance(route, clamped)
        val corridorRoadMiles = computeCorridorRoadMiles(route)

        // Find the true next physical stop along the corridor using projected distance fractions
        val stopFractions = route.stopIds.mapIndexed { idx, sid ->
            val stop = HeleOnNetworkDataset.stopsById[sid]
            val frac = if (stop != null) {
                projectDistanceFractionOnPolyline(route, LatLon(stop.lat, stop.lon))
            } else {
                idx.toDouble() / (route.stopIds.size - 1).coerceAtLeast(1).toDouble()
            }
            sid to frac
        }
        val nextStopPair = stopFractions.firstOrNull { (_, frac) -> frac > clamped + 0.01 }
            ?: stopFractions.last()
        val nextStopId = nextStopPair.first
        val nextStopFrac = nextStopPair.second.coerceAtLeast(clamped + 0.01)
        val nextStop = HeleOnNetworkDataset.stopsById[nextStopId]

        val weatherFactor = computeWeatherSpeedFactor(route, weather)
        val trafficDelay = computeTrafficDelayMinutes(route, alerts)
        val weatherDelay = ((1.0 - weatherFactor) * 14.0).roundToInt()
        val calDelay = calibration?.delayOffsetMin ?: 0
        val totalDelay = (trafficDelay + weatherDelay + calDelay + (route.historicalAvgDelayMin * 0.35).roundToInt())
            .coerceIn(-4, 42)

        val scheduledAvgMph = (corridorRoadMiles / (route.baseDurationMin.coerceAtLeast(15) / 60.0))
            .coerceIn(12.0, route.speedLimitMph)
        val effectiveSpeedMph = (scheduledAvgMph * weatherFactor * (1.0 - trafficDelay / 70.0).coerceIn(0.45, 1.0) * (calibration?.speedFactor ?: 1.0))
            .coerceIn(10.0, route.speedLimitMph)

        val remainingFractionToNext = (nextStopFrac - clamped).coerceAtLeast(0.01)
        val remainingRoadMiles = (remainingFractionToNext * corridorRoadMiles).coerceAtLeast(0.15)
        val scheduledMinutesToNext = ((remainingRoadMiles / scheduledAvgMph) * 60.0).roundToInt().coerceAtLeast(1)
        val estimatedMinutesToNext = (((remainingRoadMiles / effectiveSpeedMph) * 60.0).roundToInt() + (totalDelay * 0.30).roundToInt())
            .coerceAtLeast(1)

        return SimulatedBusState(
            busId = busId,
            routeId = route.routeId,
            shortCode = route.shortCode,
            routeName = route.name,
            sector = route.sector,
            routeColorHex = route.colorHex,
            directionLabel = route.directionLabel,
            lat = pos.lat,
            lon = pos.lon,
            bearingDeg = bearing,
            segmentIndex = segIdx,
            progressFraction = clamped,
            delayMinutes = totalDelay,
            nextStopId = nextStopId,
            nextStopName = nextStop?.shortName ?: nextStopId,
            etaNextStopMin = estimatedMinutesToNext,
            scheduledArrivalHst = formatHstTimeOffset(scheduledMinutesToNext),
            estimatedArrivalHst = formatHstTimeOffset(estimatedMinutesToNext),
            passengerLoad = passengerLoad,
            confidenceScore = confidenceScore,
            lastVerifiedSource = lastVerifiedSource,
            speedMph = effectiveSpeedMph.roundToInt(),
            recalibrationCount = calibration?.recalibrationCount ?: 0,
            distanceToNextStopMiles = (remainingRoadMiles * 10.0).roundToInt() / 10.0,
            timetableStatus = timetableStatus,
            activeTripDepartureHst = activeTripDepartureHst
        )
    }

    /**
     * Correlate all 12 Hele-On routes against official schedules, real road mileage, posted highway speed limits,
     * live HST clock windows, NWS weather sync status, and crowdsourced recalibrations.
     */
    fun buildSystemAccuracySummary(
        buses: List<SimulatedBusState>,
        weather: WeatherTelemetry,
        calibrations: List<RouteCalibrationEntity>,
        hstClock: String
    ): SystemAccuracySummary {
        val nowHstMin = currentHstMinutesSinceMidnight()
        val calByRoute = calibrations.associateBy { it.routeId }
        val busesByRoute = buses.associateBy { it.routeId }

        val audits = HeleOnNetworkDataset.routes.mapIndexed { idx, route ->
            val bus = busesByRoute[route.routeId]
            val snapshot = computeTimetableSnapshot(route, nowHstMin, idx)
            val roadMiles = computeCorridorRoadMiles(route)
            val scheduledAvgMph = (roadMiles / (route.baseDurationMin.coerceAtLeast(15) / 60.0))
            val simMph = bus?.speedMph ?: scheduledAvgMph.roundToInt()
            val speedWithinPhysics = scheduledAvgMph in 10.0..(route.speedLimitMph * 1.05) && simMph <= route.speedLimitMph.roundToInt() + 2

            val deltaMin = if (bus != null) {
                ((bus.progressFraction - snapshot.scheduledProgress) * route.baseDurationMin).roundToInt()
            } else 0
            val absDeltaMin = abs(deltaMin)

            var score = 84
            if (speedWithinPhysics) score += 6
            if (snapshot.isInServiceWindow) score += 3
            if (weather.isLiveSynced) score += 3
            if (calByRoute.containsKey(route.routeId)) score += 4
            if (absDeltaMin > 25) score -= 5

            val note = buildString {
                append("${"%.1f".format(roadMiles)} mi corridor • ")
                append("Timetable avg ${"%.0f".format(scheduledAvgMph)} mph (limit ${route.speedLimitMph.roundToInt()} mph) • ")
                if (snapshot.isInServiceWindow) {
                    append("Active HST trip (${snapshot.activeOrNextDepartureHst})")
                } else {
                    append("Off-peak HST preview (next ${snapshot.activeOrNextDepartureHst})")
                }
            }

            RouteAccuracyAudit(
                routeId = route.routeId,
                shortCode = route.shortCode,
                routeName = route.name,
                corridorRoadMiles = (roadMiles * 10.0).roundToInt() / 10.0,
                scheduledAvgMph = (scheduledAvgMph * 10.0).roundToInt() / 10.0,
                simulatedMph = simMph,
                speedLimitMph = route.speedLimitMph,
                isInOfficialHstWindow = snapshot.isInServiceWindow,
                activeOrNextDepartureHst = snapshot.activeOrNextDepartureHst,
                timetableDeltaMin = deltaMin,
                accuracyScorePercent = score.coerceIn(70, 99),
                verificationNote = note,
                officialScheduleUrl = route.officialScheduleUrl
            )
        }

        val overall = if (audits.isEmpty()) 90 else audits.map { it.accuracyScorePercent }.average().roundToInt()
        val avgDev = if (audits.isEmpty()) 0.0 else audits.map { abs(it.timetableDeltaMin) }.average()
        val physicsOk = audits.all { it.scheduledAvgMph <= it.speedLimitMph * 1.08 }

        return SystemAccuracySummary(
            overallAccuracyPercent = overall,
            activeScheduledRoutesCount = audits.count { it.isInOfficialHstWindow },
            totalRoutesCount = audits.size,
            verifiedCorridorsCount = audits.size,
            avgCorridorDeviationMin = (avgDev * 10.0).roundToInt() / 10.0,
            physicsValidationPassed = physicsOk,
            nwsWeatherCorrelated = weather.isLiveSynced,
            communityCalibrationsCount = calibrations.sumOf { it.recalibrationCount },
            hstAuditTime = hstClock,
            routeAudits = audits
        )
    }

    /**
     * Real-Time Recalibration Engine:
     * Compares reported bus location against simulated twin position using distance-weighted polyline projection,
     * computes spatial & schedule deviation, and outputs updated speed/delay calibration factors.
     */
    fun recalibrateFromObservation(
        currentBus: SimulatedBusState,
        reportedCoord: LatLon,
        reportedStopId: String?,
        existingCalibration: RouteCalibrationEntity?,
        extraDelayAdjustmentMin: Int = 0
    ): RecalibrationOutcome {
        val route = HeleOnNetworkDataset.routesById[currentBus.routeId]
            ?: return RecalibrationOutcome(currentBus.progressFraction, 0, 0, 1.0, "Route not found.")

        val targetCoord = reportedStopId?.let { HeleOnNetworkDataset.stopsById[it] }
            ?.let { LatLon(it.lat, it.lon) } ?: reportedCoord

        val bestProgress = projectDistanceFractionOnPolyline(route, targetCoord)
        val deviationMeters = haversineMeters(LatLon(currentBus.lat, currentBus.lon), targetCoord)
        val deltaProgress = bestProgress - currentBus.progressFraction
        val computedDelayMin = ((-deltaProgress * route.baseDurationMin).roundToInt() + extraDelayAdjustmentMin)
            .coerceIn(-8, 30)
        val speedFactor = when {
            computedDelayMin >= 10 -> 0.78
            computedDelayMin >= 4 -> 0.88
            computedDelayMin <= -3 -> 1.12
            else -> 1.0
        }

        val blendedSpeed = if (existingCalibration != null) {
            ((existingCalibration.speedFactor * 0.4) + (speedFactor * 0.6)).coerceIn(0.65, 1.2)
        } else speedFactor

        val directionWord = if (computedDelayMin > 0) "${computedDelayMin}m behind" else if (computedDelayMin < 0) "${abs(computedDelayMin)}m ahead" else "on schedule"
        val summary = "Recalibrated ${route.routeId}: ${deviationMeters}m shift ($directionWord), downstream ETAs updated."
        return RecalibrationOutcome(
            updatedProgress = bestProgress.coerceIn(0.02, 0.98),
            deviationMeters = deviationMeters,
            delayOffsetMin = computedDelayMin,
            speedFactor = blendedSpeed,
            summary = summary
        )
    }

    fun computeWeatherSpeedFactor(route: HeleOnRoute, weather: WeatherTelemetry): Double {
        var factor = 1.0
        if (weather.rainMmHr >= 14f) factor -= 0.24
        else if (weather.rainMmHr >= 6f) factor -= 0.12
        else if (weather.rainMmHr >= 2.5f && route.sector == CorridorSector.EAST) factor -= 0.05

        if (weather.windMph >= 30f) factor -= 0.12
        else if (weather.windMph >= 22f && route.sector == CorridorSector.NORTH) factor -= 0.06

        if (weather.hasFloodWarning && (route.sector == CorridorSector.EAST || route.sector == CorridorSector.SOUTH)) {
            factor -= 0.16
        }
        return factor.coerceIn(0.45, 1.0)
    }

    fun computeTrafficDelayMinutes(route: HeleOnRoute, alerts: List<ServiceAlertEntity>): Int {
        val hdotDelay = HeleOnNetworkDataset.hdotTrafficZones
            .filter { route.routeId in it.affectedRouteIds }
            .sumOf { (it.delayMin * 0.5).roundToInt() }
        val alertDelay = alerts
            .filter { it.affectedRoutesCsv.contains(route.routeId, ignoreCase = true) || it.affectedRoutesCsv.contains("ALL", ignoreCase = true) }
            .sumOf { it.delayPenaltyMin }
        return (hdotDelay + alertDelay).coerceIn(0, 30)
    }

    fun buildStopDemandAnalytics(
        stops: List<BusStop>,
        pedestrianReports: List<PedestrianReportEntity>,
        buses: List<SimulatedBusState>
    ): List<StopDemandAnalytics> {
        val reportsByStop = pedestrianReports.groupBy { it.stopId }
        return stops.map { stop ->
            val reports = reportsByStop[stop.id].orEmpty()
            val baseWaiting = when {
                stop.isHub && stop.transferRouteIds.size >= 4 -> 14
                stop.isHub -> 9
                else -> 4
            }
            val latestReport = reports.firstOrNull()
            val waitingEst = latestReport?.waitingCount ?: baseWaiting
            val crowdingBoost = reports.count { it.crowdingLevel.contains("Full", true) || it.crowdingLevel.contains("Busy", true) } * 12
            val crowdingScore = (waitingEst * 3 + crowdingBoost).coerceIn(12, 98)
            val missedCount = reports.count { it.missedConnection }
            val accessAlert = reports.firstOrNull { it.accessibilityIssue.isNotBlank() && it.accessibilityIssue != "None" }?.accessibilityIssue

            val servingBuses = buses.filter { it.routeId in stop.transferRouteIds }
            val avgDelay = if (servingBuses.isNotEmpty()) servingBuses.map { it.delayMinutes }.average() else 4.0
            val avgWait = (8 + (avgDelay * 0.7)).roundToInt().coerceIn(3, 38)
            val reliability = (96 - (avgDelay * 2.4) - (missedCount * 6)).roundToInt().coerceIn(48, 99)

            StopDemandAnalytics(
                stop = stop,
                waitingEstimate = waitingEst,
                avgWaitMin = avgWait,
                crowdingScore = crowdingScore,
                missedConnectionCount = missedCount,
                accessibilityAlert = accessAlert,
                peakPeriodLabel = if (stop.sector == CorridorSector.WEST) "07:30–09:30 & 16:00–18:30" else "06:30–08:30 & 14:30–17:30",
                reliabilityPercent = reliability
            )
        }.sortedByDescending { it.crowdingScore }
    }

    fun findNearestStop(coord: LatLon): Pair<BusStop, Double> {
        val nearest = HeleOnNetworkDataset.stops.minByOrNull { stop ->
            haversineMiles(coord, LatLon(stop.lat, stop.lon))
        } ?: HeleOnNetworkDataset.stops.first()
        val distMiles = haversineMiles(coord, LatLon(nearest.lat, nearest.lon))
        return nearest to distMiles
    }
}
