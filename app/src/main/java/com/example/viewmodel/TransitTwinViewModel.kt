package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.TransitAiService
import com.example.data.*
import com.example.data.local.*
import com.example.domain.TransitTwinEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

private const val TAG = "TransitTwinVM"

data class TransitUiState(
    val sectorFilter: CorridorSector = CorridorSector.ALL,
    val mapBaseMode: MapBaseMode = MapBaseMode.VOYAGER_GL,
    val overlays: MapOverlayFlags = MapOverlayFlags(),
    val isLiveSimRunning: Boolean = true,
    val simSpeedMultiplier: Float = 1.0f,
    val hstClock: String = "HST --:--",
    val metarStation: MetarStation = MetarStation.PHTO,
    val weather: WeatherTelemetry = WeatherTelemetry(),
    val isSyncingWeather: Boolean = false,
    val buses: List<SimulatedBusState> = emptyList(),
    val selectedBusId: String? = null,
    val selectedStopId: String? = null,
    val selectedRiderStopId: String = "HLO-001",
    val userLocation: LatLon? = null,
    val stopAnalytics: List<StopDemandAnalytics> = emptyList(),
    val accuracySummary: SystemAccuracySummary = SystemAccuracySummary(),
    // Room-backed collections
    val sightings: List<SightingReportEntity> = emptyList(),
    val visionVerifications: List<VisionVerificationEntity> = emptyList(),
    val pedestrianReports: List<PedestrianReportEntity> = emptyList(),
    val calibrations: List<RouteCalibrationEntity> = emptyList(),
    val serviceAlerts: List<ServiceAlertEntity> = emptyList(),
    // Active Photo Verification state
    val selectedPhotoBitmap: Bitmap? = null,
    val selectedPhotoExif: ExifPhotoMetadata? = null,
    val visionTaskState: AiTaskState<VisionVerificationResult> = AiTaskState.Idle,
    // AI Forecast & @heleon Alert Parser states
    val forecastTaskState: AiTaskState<TransitAiForecast> = AiTaskState.Idle,
    val alertParseState: AiTaskState<ParsedServiceAlert> = AiTaskState.Idle,
    // Map camera target pulse
    val mapFocusRequest: Triple<Double, Double, Int>? = null,
    val snackbarMessage: String? = null
) {
    val selectedBus: SimulatedBusState?
        get() = buses.firstOrNull { it.busId == selectedBusId }

    val selectedStop: BusStop?
        get() = selectedStopId?.let { HeleOnNetworkDataset.stopsById[it] }

    val filteredBuses: List<SimulatedBusState>
        get() = buses.filter { sectorFilter == CorridorSector.ALL || it.sector == sectorFilter }
}

class TransitTwinViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransitRepository = TransitRepository(
        TransitDatabase.getInstance(application).transitDao()
    )
    private val nwsClient = NwsTelemetryClient()
    private val aiService = TransitAiService()

    private val _uiState = MutableStateFlow(TransitUiState())
    val uiState: StateFlow<TransitUiState> = _uiState.asStateFlow()

    private var simJob: Job? = null
    private var latestCalibrationsMap: Map<String, RouteCalibrationEntity> = emptyMap()
    private var latestAlertsList: List<ServiceAlertEntity> = emptyList()

    init {
        initializeFleet()
        observeRoomStreams()
        startHstClock()
        startSimulationLoop()
    }

    private fun initializeFleet() {
        val initialBuses = TransitTwinEngine.buildInitialFleet(
            weather = _uiState.value.weather,
            calibrations = emptyMap(),
            alerts = emptyList()
        )
        val initialStopAnalytics = TransitTwinEngine.buildStopDemandAnalytics(
            stops = HeleOnNetworkDataset.stops,
            pedestrianReports = emptyList(),
            buses = initialBuses
        )
        val initialAccuracy = TransitTwinEngine.buildSystemAccuracySummary(
            buses = initialBuses,
            weather = _uiState.value.weather,
            calibrations = emptyList(),
            hstClock = _uiState.value.hstClock
        )
        _uiState.update {
            it.copy(
                buses = initialBuses,
                stopAnalytics = initialStopAnalytics,
                accuracySummary = initialAccuracy
            )
        }
    }

    private fun observeRoomStreams() {
        viewModelScope.launch {
            repository.sightings.collect { list ->
                _uiState.update { it.copy(sightings = list) }
            }
        }
        viewModelScope.launch {
            repository.visionVerifications.collect { list ->
                _uiState.update { it.copy(visionVerifications = list) }
            }
        }
        viewModelScope.launch {
            repository.pedestrianReports.collect { list ->
                _uiState.update { cur ->
                    val analytics = TransitTwinEngine.buildStopDemandAnalytics(
                        stops = HeleOnNetworkDataset.stops,
                        pedestrianReports = list,
                        buses = cur.buses
                    )
                    cur.copy(pedestrianReports = list, stopAnalytics = analytics)
                }
            }
        }
        viewModelScope.launch {
            repository.routeCalibrations.collect { list ->
                latestCalibrationsMap = list.associateBy { it.routeId }
                _uiState.update { it.copy(calibrations = list) }
            }
        }
        viewModelScope.launch {
            repository.serviceAlerts.collect { list ->
                latestAlertsList = list
                _uiState.update { it.copy(serviceAlerts = list) }
            }
        }
    }

    private fun startHstClock() {
        val fmt = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Pacific/Honolulu")
        }
        viewModelScope.launch {
            while (true) {
                _uiState.update { it.copy(hstClock = "HST ${fmt.format(Date())}") }
                delay(1000L)
            }
        }
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            while (true) {
                delay(1500L)
                val s = _uiState.value
                if (s.isLiveSimRunning && s.buses.isNotEmpty()) {
                    val nextBuses = TransitTwinEngine.advanceFleetTick(
                        currentFleet = s.buses,
                        weather = s.weather,
                        calibrations = latestCalibrationsMap,
                        alerts = latestAlertsList,
                        speedMultiplier = s.simSpeedMultiplier
                    )
                    val analytics = TransitTwinEngine.buildStopDemandAnalytics(
                        stops = HeleOnNetworkDataset.stops,
                        pedestrianReports = s.pedestrianReports,
                        buses = nextBuses
                    )
                    val accuracy = TransitTwinEngine.buildSystemAccuracySummary(
                        buses = nextBuses,
                        weather = s.weather,
                        calibrations = s.calibrations,
                        hstClock = s.hstClock
                    )
                    _uiState.update {
                        it.copy(
                            buses = nextBuses,
                            stopAnalytics = analytics,
                            accuracySummary = accuracy
                        )
                    }
                }
            }
        }
    }

    fun realignFleetToHstSchedule() {
        val s = _uiState.value
        val alignedBuses = TransitTwinEngine.buildInitialFleet(
            weather = s.weather,
            calibrations = latestCalibrationsMap,
            alerts = latestAlertsList
        )
        val analytics = TransitTwinEngine.buildStopDemandAnalytics(
            stops = HeleOnNetworkDataset.stops,
            pedestrianReports = s.pedestrianReports,
            buses = alignedBuses
        )
        val accuracy = TransitTwinEngine.buildSystemAccuracySummary(
            buses = alignedBuses,
            weather = s.weather,
            calibrations = s.calibrations,
            hstClock = s.hstClock
        )
        _uiState.update {
            it.copy(
                buses = alignedBuses,
                stopAnalytics = analytics,
                accuracySummary = accuracy,
                snackbarMessage = "Correlated all ${alignedBuses.size} routes to official HST timetable (${accuracy.overallAccuracyPercent}% accuracy)."
            )
        }
    }

    fun toggleLiveSim(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isLiveSimRunning = enabled,
                snackbarMessage = if (enabled) "Digital Twin live simulation running." else "Simulation paused."
            )
        }
    }

    fun setSimSpeed(multiplier: Float) {
        _uiState.update { it.copy(simSpeedMultiplier = multiplier.coerceIn(0.5f, 4.0f)) }
    }

    fun setMapBaseMode(mode: MapBaseMode) {
        _uiState.update { it.copy(mapBaseMode = mode) }
    }

    fun toggleOverlay(transform: (MapOverlayFlags) -> MapOverlayFlags) {
        _uiState.update { it.copy(overlays = transform(it.overlays)) }
    }

    fun selectSector(sector: CorridorSector) {
        val focus = when (sector) {
            CorridorSector.ALL -> Triple(19.62, -155.48, 9)
            CorridorSector.EAST -> Triple(19.62, -155.05, 11)
            CorridorSector.WEST -> Triple(19.72, -155.94, 11)
            CorridorSector.NORTH -> Triple(20.08, -155.70, 11)
            CorridorSector.SOUTH -> Triple(19.12, -155.60, 11)
        }
        _uiState.update { it.copy(sectorFilter = sector, mapFocusRequest = focus) }
    }

    fun selectBus(busId: String?) {
        val bus = _uiState.value.buses.firstOrNull { it.busId == busId }
        _uiState.update {
            it.copy(
                selectedBusId = busId,
                selectedStopId = null,
                mapFocusRequest = bus?.let { b -> Triple(b.lat, b.lon, 12) } ?: it.mapFocusRequest
            )
        }
    }

    fun selectStop(stopId: String?) {
        val stop = stopId?.let { HeleOnNetworkDataset.stopsById[it] }
        _uiState.update {
            it.copy(
                selectedStopId = stopId,
                selectedBusId = null,
                selectedRiderStopId = stopId ?: it.selectedRiderStopId,
                mapFocusRequest = stop?.let { s -> Triple(s.lat, s.lon, 13) } ?: it.mapFocusRequest
            )
        }
    }

    fun selectRiderStop(stopId: String) {
        _uiState.update { it.copy(selectedRiderStopId = stopId) }
    }

    fun applyUserLocation(coord: LatLon?) {
        if (coord == null) {
            showMessage("Could not acquire GPS fix — select any Hawaiʻi Island hub manually.")
            return
        }
        val distToIsland = TransitTwinEngine.haversineMiles(coord, LatLon(19.6, -155.5))
        if (distToIsland < 140.0) {
            val (nearest, miles) = TransitTwinEngine.findNearestStop(coord)
            _uiState.update {
                it.copy(
                    userLocation = coord,
                    selectedRiderStopId = nearest.id,
                    mapFocusRequest = Triple(coord.lat, coord.lon, 13),
                    snackbarMessage = "Nearest stop: ${nearest.shortName} (${"%.2f".format(miles)} mi)"
                )
            }
        } else {
            showMessage("GPS outside Hawaiʻi Island — using Moʻoheau Terminal reference.")
        }
    }

    fun selectMetarStation(station: MetarStation) {
        _uiState.update { it.copy(metarStation = station) }
    }

    fun triggerWeatherScenario(rainMmHr: Float, windMph: Float, floodWarning: Boolean, label: String) {
        _uiState.update {
            it.copy(
                weather = it.weather.copy(
                    rainMmHr = rainMmHr,
                    windMph = windMph,
                    hasFloodWarning = floodWarning,
                    hasHighWind = windMph >= 28f,
                    alertHeadline = label,
                    statusText = "Weather Override: $label"
                ),
                snackbarMessage = "Applied weather impact: $label"
            )
        }
    }

    fun syncLiveNwsWeather() {
        if (_uiState.value.isSyncingWeather) return
        val station = _uiState.value.metarStation
        _uiState.update {
            it.copy(
                isSyncingWeather = true,
                weather = it.weather.copy(statusText = "Syncing api.weather.gov (${station.code})...")
            )
        }
        viewModelScope.launch {
            val res = nwsClient.syncLiveTelemetry(station)
            _uiState.update { cur ->
                val nextWeather = if (res.success) {
                    cur.weather.copy(
                        rainMmHr = res.rainMmHr ?: cur.weather.rainMmHr,
                        windMph = res.windMph ?: cur.weather.windMph,
                        tempF = res.tempF ?: cur.weather.tempF,
                        alertHeadline = res.alertHeadline,
                        hasFloodWarning = res.hasFloodWarning,
                        hasHighWind = res.hasHighWind,
                        stationCode = station.code,
                        statusText = res.statusText,
                        isLiveSynced = true
                    )
                } else {
                    cur.weather.copy(statusText = res.statusText, isLiveSynced = false)
                }
                cur.copy(
                    isSyncingWeather = false,
                    weather = nextWeather,
                    snackbarMessage = res.statusText
                )
            }
        }
    }

    /**
     * Submit a Community Bus Sighting Report -> validates duplicates, scores confidence,
     * persists to Room, and immediately runs the Real-Time Recalibration Engine.
     */
    fun submitCommunitySighting(
        routeId: String,
        stopId: String,
        direction: String,
        busTypeColor: String,
        passengerLoad: PassengerLoad,
        notes: String,
        photoVerifiedBoost: Boolean = false,
        extraDelayAdjMin: Int = 0
    ) {
        val stop = HeleOnNetworkDataset.stopsById[stopId] ?: HeleOnNetworkDataset.stops.first()
        viewModelScope.launch {
            val duplicate = repository.findRecentDuplicate(routeId, stopId)
            val baseConfidence = when {
                photoVerifiedBoost -> 96
                duplicate != null -> 91
                notes.isNotBlank() -> 84
                else -> 78
            }

            repository.saveSighting(
                SightingReportEntity(
                    routeId = routeId,
                    stopId = stop.id,
                    stopName = stop.shortName,
                    lat = stop.lat,
                    lon = stop.lon,
                    direction = direction,
                    busTypeColor = busTypeColor,
                    passengerLoad = passengerLoad.label,
                    notes = notes.ifBlank { "Community sighting confirmed at ${stop.shortName}" },
                    confidenceScore = baseConfidence,
                    isDuplicateMerged = duplicate != null,
                    hasPhotoVerified = photoVerifiedBoost
                )
            )

            // Invoke Real-Time Recalibration Engine
            val curBus = _uiState.value.buses.firstOrNull { it.routeId == routeId }
            if (curBus != null) {
                val existingCal = repository.getCalibration(routeId)
                val outcome = TransitTwinEngine.recalibrateFromObservation(
                    currentBus = curBus,
                    reportedCoord = LatLon(stop.lat, stop.lon),
                    reportedStopId = stop.id,
                    existingCalibration = existingCal,
                    extraDelayAdjustmentMin = extraDelayAdjMin
                )

                val newCal = RouteCalibrationEntity(
                    routeId = routeId,
                    delayOffsetMin = outcome.delayOffsetMin,
                    speedFactor = outcome.speedFactor,
                    historicalAvgDelayMin = ((existingCal?.historicalAvgDelayMin ?: 4.0) * 0.7) + (outcome.delayOffsetMin * 0.3),
                    lastDeviationMeters = outcome.deviationMeters,
                    recalibrationCount = (existingCal?.recalibrationCount ?: 0) + 1,
                    lastSource = if (photoVerifiedBoost) "Gemini Vision + Rider Photo" else "Crowd Sighting (${stop.shortName})"
                )
                repository.saveCalibration(newCal)

                val route = HeleOnNetworkDataset.routesById[routeId]
                if (route != null) {
                    val recalibratedBus = TransitTwinEngine.evaluateBusAtProgress(
                        route = route,
                        busId = curBus.busId,
                        progress = outcome.updatedProgress,
                        weather = _uiState.value.weather,
                        calibration = newCal,
                        alerts = latestAlertsList,
                        passengerLoad = passengerLoad,
                        confidenceScore = baseConfidence,
                        lastVerifiedSource = newCal.lastSource
                    )
                    _uiState.update { state ->
                        state.copy(
                            buses = state.buses.map { if (it.routeId == routeId) recalibratedBus else it },
                            selectedBusId = recalibratedBus.busId,
                            mapFocusRequest = Triple(recalibratedBus.lat, recalibratedBus.lon, 12),
                            snackbarMessage = if (duplicate != null) {
                                "Corroborated duplicate report (+confidence ${baseConfidence}%). ${outcome.summary}"
                            } else {
                                outcome.summary
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * Load a user-selected bus photo (from Photo Picker or Camera) and extract EXIF metadata.
     */
    fun loadPhotoForVision(uri: Uri) {
        viewModelScope.launch {
            val (bmp, exif) = PhotoMetadataHelper.loadScaledBitmapAndExif(getApplication(), uri)
            if (bmp == null) {
                showMessage("Could not decode selected photo.")
                return@launch
            }
            _uiState.update {
                it.copy(
                    selectedPhotoBitmap = bmp,
                    selectedPhotoExif = exif,
                    visionTaskState = AiTaskState.Idle,
                    snackbarMessage = "Photo ready for Gemini Vision verification."
                )
            }
        }
    }

    private fun formatAiError(e: Exception, fallbackMessage: String): String {
        val causeMsg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
        val baseMsg = e.localizedMessage?.takeIf { it.isNotBlank() }
        return when {
            causeMsg != null && baseMsg != null && baseMsg.contains("Something unexpected happened", ignoreCase = true) -> causeMsg
            baseMsg != null -> baseMsg
            causeMsg != null -> causeMsg
            else -> fallbackMessage
        }
    }

    /**
     * Run Gemini Multimodal Vision Verification on the loaded bus photo and recalibrate twin if verified.
     */
    fun runGeminiVisionVerification(
        routeId: String,
        stopId: String,
        passengerLoad: PassengerLoad
    ) {
        if (_uiState.value.visionTaskState is AiTaskState.Loading) return
        val bmp = _uiState.value.selectedPhotoBitmap
        if (bmp == null) {
            showMessage("Select or capture a bus photo first.")
            return
        }
        val route = HeleOnNetworkDataset.routesById[routeId] ?: HeleOnNetworkDataset.routes.first()
        val stop = HeleOnNetworkDataset.stopsById[stopId] ?: HeleOnNetworkDataset.stops.first()
        val exif = _uiState.value.selectedPhotoExif ?: ExifPhotoMetadata(null, null, null)
        val simBus = _uiState.value.buses.firstOrNull { it.routeId == routeId }

        viewModelScope.launch {
            _uiState.update { it.copy(visionTaskState = AiTaskState.Loading("Analyzing bus headsign, livery & EXIF metadata with Gemini Vision...")) }
            try {
                val result = aiService.verifyBusPhoto(bmp, route, stop, simBus, exif)
                repository.saveVisionVerification(
                    VisionVerificationEntity(
                        routeId = route.routeId,
                        detectedRouteCode = result.detectedRouteCode,
                        busDetected = result.busDetected,
                        busColorAndType = result.busColorAndType,
                        timestampConsistent = result.timestampConsistent,
                        gpsConsistent = result.gpsConsistent,
                        confidenceScore = result.confidenceScore,
                        verificationStatus = result.verificationStatus.label,
                        estimatedCorrectionMeters = result.estimatedCorrectionMeters,
                        delayAdjustmentMinutes = result.delayAdjustmentMinutes,
                        analysisSummary = result.routeConsistencyAnalysis
                    )
                )
                _uiState.update { it.copy(visionTaskState = AiTaskState.Success(result)) }

                // If verified or partial with reasonable confidence, auto-recalibrate the digital twin!
                if (result.verificationStatus != VerificationStatus.MISMATCH && result.confidenceScore >= 55) {
                    submitCommunitySighting(
                        routeId = route.routeId,
                        stopId = stop.id,
                        direction = route.directionLabel,
                        busTypeColor = result.busColorAndType,
                        passengerLoad = passengerLoad,
                        notes = "Gemini Vision (${result.confidenceScore}%): ${result.routeConsistencyAnalysis}",
                        photoVerifiedBoost = true,
                        extraDelayAdjMin = result.delayAdjustmentMinutes
                    )
                } else {
                    showMessage("Vision check completed (${result.verificationStatus.label}) — digital twin unchanged.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Vision timed out", e)
                _uiState.update { it.copy(visionTaskState = AiTaskState.Error("Vision verification timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Vision failed (cause=${e.cause})", e)
                _uiState.update { it.copy(visionTaskState = AiTaskState.Error(formatAiError(e, "Vision verification failed."))) }
            }
        }
    }

    /**
     * Submit Pedestrian Bus Stop Activity Observation -> persists to Room and updates heatmaps & demand analytics.
     */
    fun submitPedestrianReport(
        stopId: String,
        waitingCount: Int,
        boardingCount: Int,
        crowdingLevel: PassengerLoad,
        missedConnection: Boolean,
        accessibilityIssue: String,
        notes: String
    ) {
        val stop = HeleOnNetworkDataset.stopsById[stopId] ?: return
        viewModelScope.launch {
            repository.savePedestrianReport(
                PedestrianReportEntity(
                    stopId = stop.id,
                    stopName = stop.shortName,
                    waitingCount = waitingCount.coerceIn(0, 80),
                    boardingCount = boardingCount.coerceIn(0, 60),
                    crowdingLevel = crowdingLevel.label,
                    missedConnection = missedConnection,
                    accessibilityIssue = accessibilityIssue,
                    notes = notes
                )
            )
            showMessage("Logged stop observation at ${stop.shortName} ($waitingCount waiting).")
        }
    }

    /**
     * Run Gemini Predictive Transit Analytics across the live fleet, weather, HDOT zones, and Room history.
     */
    fun runAiTransitForecast() {
        val s = _uiState.value
        if (s.forecastTaskState is AiTaskState.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(forecastTaskState = AiTaskState.Loading("Forecasting Hawaiʻi Island delays, bottlenecks & transfer risk with Gemini...")) }
            try {
                val forecast = aiService.generateTransitForecast(
                    buses = s.buses,
                    weather = s.weather,
                    trafficZones = HeleOnNetworkDataset.hdotTrafficZones,
                    sightingsCount = s.sightings.size,
                    pedestrianReports = s.pedestrianReports,
                    calibrations = s.calibrations,
                    hstTimestamp = s.hstClock
                )
                _uiState.update {
                    it.copy(
                        forecastTaskState = AiTaskState.Success(forecast),
                        snackbarMessage = "AI Forecast updated: Island Reliability ${forecast.islandReliabilityScore}%."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI forecast timed out", e)
                _uiState.update { it.copy(forecastTaskState = AiTaskState.Error("Forecast timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI forecast failed (cause=${e.cause})", e)
                _uiState.update { it.copy(forecastTaskState = AiTaskState.Error(formatAiError(e, "AI forecast failed."))) }
            }
        }
    }

    /**
     * Parse a pasted @heleon X announcement or heleonbus.hawaiicounty.gov bulletin using Gemini
     * and apply its delay/detour impact directly onto the digital twin routes.
     */
    fun parseAndApplyServiceAlert(rawText: String, sourceLabel: String = "@heleon X / Website") {
        if (_uiState.value.alertParseState is AiTaskState.Loading) return
        if (rawText.isBlank()) {
            showMessage("Paste a @heleon announcement or detour notice first.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(alertParseState = AiTaskState.Loading("Extracting impacted routes & delay penalty with Gemini...")) }
            try {
                val parsed = aiService.parseServiceAlert(rawText)
                repository.saveServiceAlert(
                    ServiceAlertEntity(
                        source = sourceLabel,
                        affectedRoutesCsv = parsed.affectedRouteIds.joinToString(","),
                        severity = parsed.severity,
                        headline = parsed.headline,
                        summary = parsed.summary,
                        delayPenaltyMin = parsed.estimatedDelayMin
                    )
                )
                _uiState.update {
                    it.copy(
                        alertParseState = AiTaskState.Success(parsed),
                        snackbarMessage = "Applied ${parsed.severity} alert to ${parsed.affectedRouteIds.joinToString(", ")} (+${parsed.estimatedDelayMin}m)."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Alert parser timed out", e)
                _uiState.update { it.copy(alertParseState = AiTaskState.Error("Alert parsing timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Alert parser failed (cause=${e.cause})", e)
                _uiState.update { it.copy(alertParseState = AiTaskState.Error(formatAiError(e, "Failed to parse alert."))) }
            }
        }
    }

    /**
     * Serialize current Digital Twin state as compact JSON for the Leaflet multi-layer WebView bridge.
     */
    fun buildMapPayloadJson(state: TransitUiState): String {
        val root = JSONObject()
        val rawCartoKey = BuildConfig.CARTO_API_KEY.trim()
        val cartoKey = if (rawCartoKey.isNotEmpty() && rawCartoKey != "CARTO_API_KEY_DEFAULT_VALUE") rawCartoKey else ""
        root.put("baseMode", state.mapBaseMode.jsKey)
        root.put("cartoKey", cartoKey)
        root.put("overlays", JSONObject().apply {
            put("traffic", state.overlays.trafficHdot)
            put("weather", state.overlays.weatherNws)
            put("heatmap", state.overlays.demandHeatmap)
            put("stops", state.overlays.stopsAndHubs)
            put("fleet", state.overlays.activeFleet)
        })
        root.put("selectedBusId", state.selectedBusId ?: "")
        root.put("selectedStopId", state.selectedStopId ?: "")

        // Routes
        val routesArr = JSONArray()
        HeleOnNetworkDataset.routes
            .filter { state.sectorFilter == CorridorSector.ALL || it.sector == state.sectorFilter }
            .forEach { r ->
                val pts = JSONArray()
                r.polyline.forEach { p -> pts.put(JSONArray().put(p.lat).put(p.lon)) }
                routesArr.put(JSONObject().apply {
                    put("routeId", r.routeId)
                    put("shortCode", r.shortCode)
                    put("name", r.name)
                    put("color", r.colorHex)
                    put("points", pts)
                })
            }
        root.put("routes", routesArr)

        // Stops
        val stopsArr = JSONArray()
        HeleOnNetworkDataset.stops
            .filter { state.sectorFilter == CorridorSector.ALL || it.sector == state.sectorFilter }
            .forEach { st ->
                stopsArr.put(JSONObject().apply {
                    put("id", st.id)
                    put("officialId", st.officialStopId)
                    put("name", st.shortName)
                    put("lat", st.lat)
                    put("lon", st.lon)
                    put("isHub", st.isHub)
                    put("isParkRide", st.isParkAndRide)
                })
            }
        root.put("stops", stopsArr)

        // Buses
        val busesArr = JSONArray()
        state.filteredBuses.forEach { b ->
            busesArr.put(JSONObject().apply {
                put("busId", b.busId)
                put("routeId", b.routeId)
                put("code", b.shortCode)
                put("color", b.routeColorHex)
                put("lat", b.lat)
                put("lon", b.lon)
                put("bearing", b.bearingDeg)
                put("delayMin", b.delayMinutes)
                put("nextStop", b.nextStopName)
                put("etaMin", b.etaNextStopMin)
                put("recalCount", b.recalibrationCount)
            })
        }
        root.put("buses", busesArr)

        // HDOT Traffic Zones
        val hdotArr = JSONArray()
        HeleOnNetworkDataset.hdotTrafficZones.forEach { z ->
            hdotArr.put(JSONObject().apply {
                put("name", z.name)
                put("highway", z.highway)
                put("lat", z.lat)
                put("lon", z.lon)
                put("delayMin", z.delayMin)
                put("severity", z.severity)
            })
        }
        root.put("traffic", hdotArr)

        // Weather overlay payload
        root.put("weather", JSONObject().apply {
            put("rainMmHr", state.weather.rainMmHr.toDouble())
            put("windMph", state.weather.windMph.toDouble())
            put("hasFlood", state.weather.hasFloodWarning)
            put("headline", state.weather.alertHeadline)
        })

        // Demand Heatmap points
        val heatArr = JSONArray()
        state.stopAnalytics.forEach { a ->
            heatArr.put(JSONObject().apply {
                put("lat", a.stop.lat)
                put("lon", a.stop.lon)
                put("intensity", a.crowdingScore)
                put("waiting", a.waitingEstimate)
            })
        }
        root.put("heatmap", heatArr)

        return root.toString()
    }

    fun clearMapFocus() {
        _uiState.update { it.copy(mapFocusRequest = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
