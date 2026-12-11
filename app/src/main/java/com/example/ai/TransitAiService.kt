package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.*
import com.example.data.local.PedestrianReportEntity
import com.example.data.local.RouteCalibrationEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TransitAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class TransitAiService {

    // 1. Vision Verification Structured JSON Schema
    private val visionSchema = Schema.obj(
        properties = mapOf(
            "busDetected" to Schema.boolean("True if a transit bus, shuttle, or bus stop scene is visible in the photo"),
            "detectedRouteCode" to Schema.string("Detected route number or headsign text (e.g. '40', '2 Blue Line', or 'Unreadable')"),
            "busColorAndType" to Schema.string("Observed vehicle color/livery and body type (e.g. 'White/Blue Gillig Low-Floor Bus')"),
            "timestampConsistent" to Schema.boolean("True if image lighting/EXIF timestamp is consistent with current HST observation"),
            "gpsConsistent" to Schema.boolean("True if EXIF GPS or visual Hawaiʻi Island landmarks align with expected route"),
            "confidenceScore" to Schema.integer("Confidence percentage from 0 to 100"),
            "verificationStatus" to Schema.enumeration(listOf("VERIFIED", "PARTIAL", "MISMATCH"), "Verification verdict"),
            "estimatedCorrectionMeters" to Schema.integer("Estimated spatial correction in meters (0 to 5000)"),
            "delayAdjustmentMinutes" to Schema.integer("Suggested schedule delay adjustment in minutes (-10 to +25)"),
            "routeConsistencyAnalysis" to Schema.string("2-sentence tactical analysis explaining visual cues and digital twin recalibration")
        )
    )

    // 2. Predictive Transit Analytics Forecast Schema
    private val forecastSchema = Schema.obj(
        properties = mapOf(
            "islandReliabilityScore" to Schema.integer("Overall Hawaiʻi Island transit reliability score 0-100"),
            "weatherImpactSummary" to Schema.string("Concise summary of NWS rain/wind/flood impact on bus operations"),
            "peakDemandOutlook" to Schema.string("Expected rider surge periods and busy hubs"),
            "topBottleneckAlert" to Schema.string("Single highest-priority roadway or transfer bottleneck right now"),
            "routeForecasts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "routeId" to Schema.string("Hele-On route ID e.g. R-40, R-2, R-10, R-75, R-201"),
                        "routeName" to Schema.string("Short route name"),
                        "delayProbabilityPercent" to Schema.integer("Probability of delay 0-100"),
                        "expectedDelayMin" to Schema.integer("Expected delay minutes 0-40"),
                        "reliabilityScore" to Schema.integer("Route reliability score 0-100"),
                        "bottleneckReason" to Schema.string("Primary delay factor (HDOT roadwork, rain, boarding wave, etc.)"),
                        "missedTransferRisk" to Schema.enumeration(listOf("LOW", "MODERATE", "HIGH"), "Transfer risk level"),
                        "passengerWaitMin" to Schema.integer("Predicted average passenger wait in minutes")
                    )
                ),
                description = "Forecasts for the top 5 highest-impact Hele-On routes"
            )
        )
    )

    // 3. @heleon / Service Alert Parser Schema
    private val alertParseSchema = Schema.obj(
        properties = mapOf(
            "affectedRouteIds" to Schema.array(
                items = Schema.string("Hele-On route ID like R-40, R-2, R-10, R-11, R-1, R-60, R-75, R-76, R-80, R-101, R-201, R-204, or ALL"),
                description = "List of impacted Hele-On route IDs"
            ),
            "severity" to Schema.enumeration(listOf("INFO", "DELAY", "DETOUR", "CRITICAL"), "Alert severity"),
            "headline" to Schema.string("Short 6-10 word operational alert title"),
            "summary" to Schema.string("Clear 1-2 sentence rider guidance summary"),
            "estimatedDelayMin" to Schema.integer("Estimated added delay in minutes (0 to 30)")
        )
    )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryVisionModel by lazy { buildJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, visionSchema, 4096) }
    private val fallbackVisionModel by lazy { buildJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, visionSchema, 4096) }

    private val primaryForecastModel by lazy { buildJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, forecastSchema, 8192) }
    private val fallbackForecastModel by lazy { buildJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, forecastSchema, 8192) }

    private val primaryAlertModel by lazy { buildJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, alertParseSchema, 4096) }
    private val fallbackAlertModel by lazy { buildJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, alertParseSchema, 4096) }

    private fun collectErrorChain(t: Throwable): String {
        val sb = StringBuilder()
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 5) {
            if (depth > 0) sb.append(" -> ")
            sb.append(cur::class.java.simpleName).append(": ").append(cur.message.orEmpty())
            cur = cur.cause
            depth++
        }
        return sb.toString()
    }

    private fun isNonTransientClientOrAuthError(chainLower: String): Boolean {
        return "app check" in chainLower ||
            "api key" in chainLower ||
            "permission denied" in chainLower ||
            "unauthenticated" in chainLower ||
            "invalid argument" in chainLower ||
            NON_TRANSIENT_HTTP_REGEX.containsMatchIn(chainLower)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val chainLower = collectErrorChain(e).lowercase()
        if (isNonTransientClientOrAuthError(chainLower)) return false
        if (e is ServerException) {
            return TRANSIENT_HTTP_REGEX.containsMatchIn(chainLower) || TRANSIENT_PHRASES.any { it in chainLower }
        }
        if (e is UnknownException) {
            // Firebase AI wraps Ktor SSE stream drops, EOF/socket resets, and transient transport errors as UnknownException.
            Log.w(TAG, "Transient UnknownException on stream (${collectErrorChain(e)})")
            return true
        }
        return false
    }

    private suspend fun collectJsonStream(model: GenerativeModel, prompt: Content): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
            }
        }
        return sb.toString()
    }

    private suspend fun collectJsonStream(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
            }
        }
        return sb.toString()
    }

    private suspend fun runJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        streamCall: suspend (GenerativeModel) -> String,
        unaryCall: suspend (GenerativeModel) -> String
    ): String {
        var preferUnaryFallback = false
        try {
            val primaryResult = withTimeout(PRIMARY_TIMEOUT_MS) { streamCall(primary) }
            if (primaryResult.isNotBlank()) return primaryResult
            Log.w(TAG, "Primary model returned blank stream; failing over to flash-lite")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            preferUnaryFallback = e is UnknownException
            Log.w(TAG, "Primary model hit transient error (preferUnary=$preferUnaryFallback); failing over to flash-lite", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            if (preferUnaryFallback) {
                unaryCall(fallback)
            } else {
                try {
                    val streamed = streamCall(fallback)
                    streamed.ifBlank { unaryCall(fallback) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: UnknownException) {
                    if (!isTransientFailure(e)) throw e
                    Log.w(TAG, "Fallback stream hit UnknownException; retrying unary generateContent on flash-lite", e)
                    unaryCall(fallback)
                }
            }
        }
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("Gemini returned an empty JSON response.")
        }
        return JSONObject(trimmed)
    }

    suspend fun verifyBusPhoto(
        bitmap: Bitmap,
        expectedRoute: HeleOnRoute,
        expectedStop: BusStop,
        simulatedBus: SimulatedBusState?,
        exif: ExifPhotoMetadata
    ): VisionVerificationResult {
        val promptContent = content {
            image(bitmap)
            text(
                """
                You are the AI Vision Verification Module for the Hawaiʻi Island Hele-On Bus Digital Twin.
                Analyze this rider-submitted transit photograph and compare it against the simulated digital twin state:
                - Expected Route: ${expectedRoute.routeId} (${expectedRoute.name}, Fleet: ${expectedRoute.busFleetType})
                - Reported Stop: ${expectedStop.name} (${expectedStop.officialStopId}, ${expectedStop.lat}, ${expectedStop.lon})
                - Current Digital Twin Bus Position: ${simulatedBus?.let { "${it.lat}, ${it.lon}, progress ${it.progressPercent}%, delay ${it.delayMinutes}m" } ?: "Not currently active"}
                - EXIF Captured Timestamp: ${exif.capturedTimestamp ?: "Not embedded"}
                - EXIF GPS Coordinates: ${exif.gpsLatLon?.let { "${it.lat}, ${it.lon}" } ?: "Not embedded"}

                Determine if a bus or transit stop is genuinely visible, read any visible route number/headsign or livery color,
                evaluate timestamp and GPS/visual consistency, assign an honest confidence score (0-100), and recommend
                estimated position correction in meters and delay adjustment in minutes to recalibrate the digital twin.
                """.trimIndent()
            )
        }

        val jsonStr = runJsonWithFallback(
            primary = primaryVisionModel,
            fallback = fallbackVisionModel,
            streamCall = { model -> collectJsonStream(model, promptContent) },
            unaryCall = { model -> model.generateContent(promptContent).text.orEmpty() }
        )

        val obj = extractJsonObject(jsonStr)
        val statusStr = obj.optString("verificationStatus", "PARTIAL")
        val status = when (statusStr.uppercase()) {
            "VERIFIED" -> VerificationStatus.VERIFIED
            "MISMATCH" -> VerificationStatus.MISMATCH
            else -> VerificationStatus.PARTIAL
        }

        return VisionVerificationResult(
            busDetected = obj.optBoolean("busDetected", false),
            detectedRouteCode = obj.optString("detectedRouteCode", "Unreadable"),
            busColorAndType = obj.optString("busColorAndType", "Transit Vehicle"),
            timestampConsistent = obj.optBoolean("timestampConsistent", true),
            gpsConsistent = obj.optBoolean("gpsConsistent", true),
            confidenceScore = obj.optInt("confidenceScore", 65).coerceIn(0, 100),
            verificationStatus = status,
            estimatedCorrectionMeters = obj.optInt("estimatedCorrectionMeters", 120).coerceIn(0, 5000),
            delayAdjustmentMinutes = obj.optInt("delayAdjustmentMinutes", 0).coerceIn(-10, 25),
            routeConsistencyAnalysis = obj.optString("routeConsistencyAnalysis", "Visual inspection completed against scheduled twin.")
        )
    }

    suspend fun generateTransitForecast(
        buses: List<SimulatedBusState>,
        weather: WeatherTelemetry,
        trafficZones: List<HdotTrafficZone>,
        sightingsCount: Int,
        pedestrianReports: List<PedestrianReportEntity>,
        calibrations: List<RouteCalibrationEntity>,
        hstTimestamp: String
    ): TransitAiForecast {
        val fleetSummary = buses.joinToString("\n") {
            "- ${it.routeId} (${it.routeName}): progress ${it.progressPercent}%, delay ${it.delayMinutes}m, speed ${it.speedMph}mph, next ${it.nextStopName} in ${it.etaNextStopMin}m, load ${it.passengerLoad.label}"
        }
        val trafficSummary = trafficZones.joinToString("; ") { "${it.highway} ${it.name} (+${it.delayMin}m)" }
        val pedSummary = if (pedestrianReports.isEmpty()) "No recent stop reports" else {
            pedestrianReports.take(6).joinToString("; ") {
                "${it.stopName}: ${it.waitingCount} waiting, ${it.crowdingLevel}, missed=${it.missedConnection}"
            }
        }
        val calSummary = if (calibrations.isEmpty()) "Baseline schedule" else {
            calibrations.take(6).joinToString("; ") { "${it.routeId} offset ${it.delayOffsetMin}m (${it.recalibrationCount}x)" }
        }

        val prompt = """
            You are the AI Forecasting & Predictive Transit Analytics engine for Hawaiʻi Island's Hele-On Bus Digital Twin.
            Current HST Time: $hstTimestamp
            Live Weather (${weather.stationCode}): Rain ${weather.rainMmHr} mm/hr, Wind ${weather.windMph} mph, Temp ${weather.tempF}F, FloodWarning=${weather.hasFloodWarning}, Alert=${weather.alertHeadline}
            Active HDOT Roadway Bottlenecks: $trafficSummary
            Crowd Sightings Logged: $sightingsCount | Calibrations: $calSummary
            Pedestrian Stop Reports: $pedSummary
            Live Simulated Fleet:
            $fleetSummary

            Forecast route delays, missed transfer risks, service bottlenecks, weather impacts, reliability scores, and passenger wait-time predictions for the top 5 highest-impact Hele-On routes right now.
        """.trimIndent()

        val jsonStr = runJsonWithFallback(
            primary = primaryForecastModel,
            fallback = fallbackForecastModel,
            streamCall = { model -> collectJsonStream(model, prompt) },
            unaryCall = { model -> model.generateContent(prompt).text.orEmpty() }
        )

        val obj = extractJsonObject(jsonStr)
        val arr = obj.optJSONArray("routeForecasts")
        val list = mutableListOf<RouteDelayForecast>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                list += RouteDelayForecast(
                    routeId = item.optString("routeId", "R-40"),
                    routeName = item.optString("routeName", "Hele-On Corridor"),
                    delayProbabilityPercent = item.optInt("delayProbabilityPercent", 35).coerceIn(0, 100),
                    expectedDelayMin = item.optInt("expectedDelayMin", 6).coerceIn(0, 45),
                    reliabilityScore = item.optInt("reliabilityScore", 82).coerceIn(0, 100),
                    bottleneckReason = item.optString("bottleneckReason", "Nominal traffic"),
                    missedTransferRisk = item.optString("missedTransferRisk", "LOW"),
                    passengerWaitMin = item.optInt("passengerWaitMin", 12).coerceIn(2, 60)
                )
            }
        }

        return TransitAiForecast(
            generatedAtHst = hstTimestamp,
            islandReliabilityScore = obj.optInt("islandReliabilityScore", 84).coerceIn(0, 100),
            weatherImpactSummary = obj.optString("weatherImpactSummary", "Trade wind conditions nominal across corridors."),
            peakDemandOutlook = obj.optString("peakDemandOutlook", "Commuter surges expected at Moʻoheau, Keaʻau, and Loloku hubs."),
            topBottleneckAlert = obj.optString("topBottleneckAlert", "Hwy 130 roundabout work affecting Route 40 schedules."),
            routeForecasts = list
        )
    }

    suspend fun parseServiceAlert(rawPostText: String): ParsedServiceAlert {
        val prompt = """
            Parse this Hawaiʻi Island Hele-On transit announcement (from @heleon X/Twitter or heleonbus.hawaiicounty.gov) into structured operational route telemetry.
            Known Hele-On route IDs: R-1, R-2, R-10, R-11, R-40, R-60, R-75, R-76, R-80, R-101, R-201, R-204. Use "ALL" if island-wide.
            Announcement text:
            "$rawPostText"
        """.trimIndent()

        val jsonStr = runJsonWithFallback(
            primary = primaryAlertModel,
            fallback = fallbackAlertModel,
            streamCall = { model -> collectJsonStream(model, prompt) },
            unaryCall = { model -> model.generateContent(prompt).text.orEmpty() }
        )

        val obj = extractJsonObject(jsonStr)
        val routesArr = obj.optJSONArray("affectedRouteIds")
        val routeIds = mutableListOf<String>()
        if (routesArr != null) {
            for (i in 0 until routesArr.length()) {
                val r = routesArr.optString(i)
                if (r.isNotBlank()) routeIds += r
            }
        }
        return ParsedServiceAlert(
            affectedRouteIds = routeIds.ifEmpty { listOf("ALL") },
            severity = obj.optString("severity", "DELAY"),
            headline = obj.optString("headline", "Hele-On Service Advisory"),
            summary = obj.optString("summary", rawPostText.take(160)),
            estimatedDelayMin = obj.optInt("estimatedDelayMin", 10).coerceIn(0, 30)
        )
    }
}
