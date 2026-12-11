package com.example.data

object OfficialHeleOnLinks {
    const val HOME_URL = "https://www.heleonbus.hawaiicounty.gov"
    const val SCHEDULES_AND_MAPS_URL = "https://www.heleonbus.hawaiicounty.gov/getting-around/bus-schedules"
    const val RIDER_ALERTS_URL = "https://www.heleonbus.hawaiicounty.gov/getting-around/news-and-rider-alerts"
    const val LIVE_TRACKER_URL = "https://myheleonbus.org"
    const val OFFICIAL_X_URL = "https://x.com/heleonbus"
    const val DISPATCH_PHONE = "(808) 961-8744"
    const val AGENCY_EMAIL = "heleonbus@hawaiicounty.gov"
}

enum class CorridorSector(val label: String) {
    ALL("All Island"),
    EAST("East Hawaiʻi"),
    WEST("West Hawaiʻi"),
    NORTH("North Hawaiʻi"),
    SOUTH("South / Kaʻū")
}

enum class MapBaseMode(val label: String, val jsKey: String) {
    VOYAGER_GL("Voyager", "voyager"),
    TRANSIT_DARK("Transit", "transit"),
    STREET("Street", "street"),
    SATELLITE("Satellite", "satellite"),
    TERRAIN("Terrain", "terrain"),
    HYBRID("Hybrid", "hybrid")
}

data class MapOverlayFlags(
    val trafficHdot: Boolean = true,
    val weatherNws: Boolean = true,
    val demandHeatmap: Boolean = false,
    val stopsAndHubs: Boolean = true,
    val activeFleet: Boolean = true
)

enum class MetarStation(val code: String, val label: String) {
    PHTO("PHTO", "Hilo Intl"),
    PHKO("PHKO", "Kona Intl"),
    PHMU("PHMU", "Waimea"),
    PHSF("PHSF", "Bradshaw")
}

enum class PassengerLoad(val label: String, val weight: Int) {
    LIGHT("Light (Seats Open)", 1),
    MODERATE("Moderate (Half Full)", 2),
    BUSY("Busy (Few Seats)", 3),
    STANDING("Standing Room / Full", 4)
}

enum class VerificationStatus(val label: String) {
    VERIFIED("VERIFIED"),
    PARTIAL("PARTIAL MATCH"),
    MISMATCH("ROUTE MISMATCH")
}

data class LatLon(val lat: Double, val lon: Double)

data class BusStop(
    val id: String,
    val officialStopId: String,
    val name: String,
    val shortName: String,
    val sector: CorridorSector,
    val lat: Double,
    val lon: Double,
    val isHub: Boolean = false,
    val isParkAndRide: Boolean = false,
    val hasShelter: Boolean = true,
    val isAdaAccessible: Boolean = true,
    val hasBikeRack: Boolean = true,
    val transferRouteIds: List<String>,
    val corridorRoad: String,
    val safetyNote: String
)

data class HeleOnRoute(
    val routeId: String,
    val shortCode: String,
    val name: String,
    val sector: CorridorSector,
    val colorHex: String,
    val directionLabel: String,
    val stopIds: List<String>,
    val polyline: List<LatLon>,
    val speedLimitMph: Double,
    val baseDurationMin: Int,
    val scheduledDeparturesHst: List<String>,
    val frequencyNote: String,
    val busFleetType: String,
    val historicalAvgDelayMin: Double,
    val serviceDays: String = "Mon–Sun (Check Holidays)",
    val officialScheduleUrl: String = OfficialHeleOnLinks.SCHEDULES_AND_MAPS_URL,
    val officialTrackerUrl: String = OfficialHeleOnLinks.LIVE_TRACKER_URL
)

data class SimulatedBusState(
    val busId: String,
    val routeId: String,
    val shortCode: String,
    val routeName: String,
    val sector: CorridorSector,
    val routeColorHex: String,
    val directionLabel: String,
    val lat: Double,
    val lon: Double,
    val bearingDeg: Double,
    val segmentIndex: Int,
    val progressFraction: Double,
    val delayMinutes: Int,
    val nextStopId: String,
    val nextStopName: String,
    val etaNextStopMin: Int,
    val scheduledArrivalHst: String,
    val estimatedArrivalHst: String,
    val passengerLoad: PassengerLoad,
    val confidenceScore: Int,
    val lastVerifiedSource: String,
    val speedMph: Int,
    val recalibrationCount: Int = 0,
    val distanceToNextStopMiles: Double = 0.0,
    val timetableStatus: String = "HST Timetable Synced",
    val activeTripDepartureHst: String = ""
) {
    val progressPercent: Int get() = (progressFraction * 100.0).toInt().coerceIn(0, 100)
}

data class RouteAccuracyAudit(
    val routeId: String,
    val shortCode: String,
    val routeName: String,
    val corridorRoadMiles: Double,
    val scheduledAvgMph: Double,
    val simulatedMph: Int,
    val speedLimitMph: Double,
    val isInOfficialHstWindow: Boolean,
    val activeOrNextDepartureHst: String,
    val timetableDeltaMin: Int,
    val accuracyScorePercent: Int,
    val verificationNote: String,
    val officialScheduleUrl: String
)

data class SystemAccuracySummary(
    val overallAccuracyPercent: Int = 92,
    val activeScheduledRoutesCount: Int = 0,
    val totalRoutesCount: Int = 12,
    val verifiedCorridorsCount: Int = 12,
    val avgCorridorDeviationMin: Double = 0.0,
    val physicsValidationPassed: Boolean = true,
    val nwsWeatherCorrelated: Boolean = false,
    val communityCalibrationsCount: Int = 0,
    val hstAuditTime: String = "HST --:--",
    val routeAudits: List<RouteAccuracyAudit> = emptyList()
)

data class HdotTrafficZone(
    val id: String,
    val name: String,
    val highway: String,
    val lat: Double,
    val lon: Double,
    val delayMin: Int,
    val severity: String,
    val description: String,
    val affectedRouteIds: List<String>
)

data class WeatherTelemetry(
    val rainMmHr: Float = 2.0f,
    val windMph: Float = 14f,
    val tempF: Int = 79,
    val alertHeadline: String = "Nominal Hawaiʻi Island Trade Wind Conditions",
    val hasFloodWarning: Boolean = false,
    val hasHighWind: Boolean = false,
    val stationCode: String = "PHTO",
    val statusText: String = "Schedule Baseline • Ready to sync NWS",
    val isLiveSynced: Boolean = false
)

data class StopDemandAnalytics(
    val stop: BusStop,
    val waitingEstimate: Int,
    val avgWaitMin: Int,
    val crowdingScore: Int,
    val missedConnectionCount: Int,
    val accessibilityAlert: String?,
    val peakPeriodLabel: String,
    val reliabilityPercent: Int
)

data class ExifPhotoMetadata(
    val capturedTimestamp: String?,
    val gpsLatLon: LatLon?,
    val cameraModel: String?
)

data class VisionVerificationResult(
    val busDetected: Boolean,
    val detectedRouteCode: String,
    val busColorAndType: String,
    val timestampConsistent: Boolean,
    val gpsConsistent: Boolean,
    val confidenceScore: Int,
    val verificationStatus: VerificationStatus,
    val estimatedCorrectionMeters: Int,
    val delayAdjustmentMinutes: Int,
    val routeConsistencyAnalysis: String
)

data class RouteDelayForecast(
    val routeId: String,
    val routeName: String,
    val delayProbabilityPercent: Int,
    val expectedDelayMin: Int,
    val reliabilityScore: Int,
    val bottleneckReason: String,
    val missedTransferRisk: String,
    val passengerWaitMin: Int
)

data class TransitAiForecast(
    val generatedAtHst: String,
    val islandReliabilityScore: Int,
    val weatherImpactSummary: String,
    val peakDemandOutlook: String,
    val topBottleneckAlert: String,
    val routeForecasts: List<RouteDelayForecast>
)

data class ParsedServiceAlert(
    val affectedRouteIds: List<String>,
    val severity: String,
    val headline: String,
    val summary: String,
    val estimatedDelayMin: Int
)

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data class Loading(val status: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}
