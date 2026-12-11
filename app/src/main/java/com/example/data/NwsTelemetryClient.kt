package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class NwsSyncResult(
    val success: Boolean,
    val statusText: String,
    val alertHeadline: String = "Nominal Hawaiʻi Island Trade Wind Conditions",
    val alertCount: Int = 0,
    val hasFloodWarning: Boolean = false,
    val hasHighWind: Boolean = false,
    val windMph: Float? = null,
    val rainMmHr: Float? = null,
    val tempF: Int? = null
)

class NwsTelemetryClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val userAgent = "(HeleOn-Digital-Twin-Android, community-transit@hawaii-island.app)"

    suspend fun syncLiveTelemetry(station: MetarStation): NwsSyncResult = withContext(Dispatchers.IO) {
        try {
            val alertsReq = Request.Builder()
                .url("https://api.weather.gov/alerts/active?area=HI")
                .header("User-Agent", userAgent)
                .header("Accept", "application/geo+json")
                .build()

            var bigIslandAlerts = 0
            var floodWarning = false
            var windWarning = false
            var headline = "No active NWS Hawaiʻi Island transit weather warnings"

            client.newCall(alertsReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val features = JSONObject(body).optJSONArray("features")
                    if (features != null) {
                        for (i in 0 until features.length()) {
                            val props = features.optJSONObject(i)?.optJSONObject("properties") ?: continue
                            val ugcs = props.optJSONObject("geocode")?.optJSONArray("UGC")
                            var matchesBigIsland = false
                            if (ugcs != null) {
                                for (j in 0 until ugcs.length()) {
                                    val code = ugcs.optString(j)
                                    if (code.startsWith("HIZ02") || code == "HIC001") {
                                        matchesBigIsland = true
                                        break
                                    }
                                }
                            }
                            if (matchesBigIsland) {
                                bigIslandAlerts++
                                val eventName = props.optString("event")
                                if (bigIslandAlerts == 1 && eventName.isNotBlank()) {
                                    headline = props.optString("headline").ifBlank { eventName }
                                }
                                if (eventName.contains("Flood", ignoreCase = true)) floodWarning = true
                                if (eventName.contains("Wind", ignoreCase = true)) windWarning = true
                            }
                        }
                    }
                }
            }

            val metarReq = Request.Builder()
                .url("https://api.weather.gov/stations/${station.code}/observations/latest")
                .header("User-Agent", userAgent)
                .header("Accept", "application/geo+json")
                .build()

            var observedWindMph: Float? = null
            var observedRainMm: Float? = null
            var observedTempF: Int? = null

            client.newCall(metarReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val props = JSONObject(resp.body?.string().orEmpty()).optJSONObject("properties")
                    val windObj = props?.optJSONObject("windGust")?.takeIf { !it.isNull("value") }
                        ?: props?.optJSONObject("windSpeed")
                    if (windObj != null && !windObj.isNull("value")) {
                        val kmh = windObj.optDouble("value", Double.NaN)
                        if (!kmh.isNaN()) {
                            observedWindMph = (kmh * 0.621371).roundToInt().coerceIn(2, 48).toFloat()
                        }
                    }
                    val precipObj = props?.optJSONObject("precipitationLastHour")
                    if (precipObj != null && !precipObj.isNull("value")) {
                        val meters = precipObj.optDouble("value", Double.NaN)
                        if (!meters.isNaN()) {
                            observedRainMm = ((meters * 1000.0).coerceIn(0.0, 25.0)).toFloat()
                        }
                    }
                    val tempObj = props?.optJSONObject("temperature")
                    if (tempObj != null && !tempObj.isNull("value")) {
                        val celsius = tempObj.optDouble("value", Double.NaN)
                        if (!celsius.isNaN()) {
                            observedTempF = ((celsius * 9.0 / 5.0) + 32.0).roundToInt()
                        }
                    }
                }
            }

            val summary = "NWS Live (${station.code}) • $bigIslandAlerts Big Island alert" +
                if (bigIslandAlerts == 1) "" else "s"

            NwsSyncResult(
                success = true,
                statusText = summary,
                alertHeadline = headline,
                alertCount = bigIslandAlerts,
                hasFloodWarning = floodWarning,
                hasHighWind = windWarning || (observedWindMph ?: 0f) >= 28f,
                windMph = observedWindMph,
                rainMmHr = observedRainMm,
                tempF = observedTempF
            )
        } catch (_: Exception) {
            NwsSyncResult(
                success = false,
                statusText = "Offline Schedule Model • NWS Unreachable"
            )
        }
    }
}
