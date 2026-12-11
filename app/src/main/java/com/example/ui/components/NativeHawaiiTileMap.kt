package com.example.ui.components

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.*

private const val DEFAULT_CENTER_LAT = 19.605
private const val DEFAULT_CENTER_LON = -155.495
private const val DEFAULT_ZOOM = 9.15f
private const val MIN_ZOOM = 8.2f
private const val MAX_ZOOM = 16.5f
private const val TILE_PX = 256.0
private const val INTERP_DURATION_NS = 1_480_000_000L

private val HAWAII_COAST_COORDS = listOf(
    20.268 to -155.835, 20.245 to -155.740, 20.175 to -155.605, 20.115 to -155.495,
    20.065 to -155.390, 19.995 to -155.255, 19.910 to -155.145, 19.815 to -155.095,
    19.735 to -155.085, 19.740 to -155.015, 19.635 to -154.960, 19.520 to -154.810,
    19.445 to -154.855, 19.355 to -154.970, 19.275 to -155.145, 19.225 to -155.315,
    19.160 to -155.455, 19.045 to -155.565, 18.912 to -155.681, 19.015 to -155.785,
    19.115 to -155.900, 19.280 to -155.895, 19.455 to -155.925, 19.605 to -155.980,
    19.655 to -156.015, 19.745 to -156.058, 19.835 to -155.995, 19.930 to -155.895,
    20.035 to -155.835, 20.155 to -155.895, 20.245 to -155.885
)

private val TOWN_MARKERS = listOf(
    Triple("HILO", 19.7241, -155.0868),
    Triple("KAILUA-KONA", 19.6400, -155.9969),
    Triple("WAIMEA", 20.0234, -155.6728),
    Triple("PĀHOA", 19.4959, -154.9462),
    Triple("VOLCANO", 19.4308, -155.2361),
    Triple("WAIKOLOA", 19.9255, -155.8866),
    Triple("HĀWĪ", 20.2367, -155.8303),
    Triple("NĀʻĀLEHU", 19.0631, -155.5861)
)

private data class BusAnimTrack(
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val startNanos: Long
)

private data class BusSpriteSet(
    val active: ImageBitmap?,
    val delayed: ImageBitmap?,
    val verified: ImageBitmap?
)

/**
 * Pure Kotlin + OkHttp + LruCache in-memory slippy tile loader.
 * Zero Android WebView / Chromium usage — eliminates renderer crashes and disk cache errors.
 */
private object HawaiiTileLoader {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val client: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 32
            maxRequestsPerHost = 12
        })
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // Up to 180 decoded 256x256 tiles (~45 MB max, well within modern Android heap budgets)
    private val cache = object : LruCache<String, ImageBitmap>(180) {}
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val failedAtMs = ConcurrentHashMap<String, Long>()
    private const val RETRY_COOLDOWN_MS = 15_000L

    fun cacheKey(layerId: String, z: Int, x: Int, y: Int): String = "$layerId/$z/$x/$y"

    fun getCached(layerId: String, z: Int, x: Int, y: Int): ImageBitmap? =
        cache.get(cacheKey(layerId, z, x, y))

    fun buildTileUrl(layerId: String, z: Int, x: Int, y: Int, cartoApiKey: String): String {
        val cleanKey = cartoApiKey.trim().takeIf {
            it.isNotEmpty() && it != "CARTO_API_KEY_DEFAULT_VALUE"
        }
        val keySuffix = if (cleanKey != null) "?key=$cleanKey" else ""
        val cartoSub = listOf("a", "b", "c", "d")[((x + y) and 3)]
        val topoSub = listOf("a", "b", "c")[Math.floorMod(x + y, 3)]
        return when (layerId) {
            "voyager" -> "https://$cartoSub.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png$keySuffix"
            "transit" -> "https://$cartoSub.basemaps.cartocdn.com/dark_all/$z/$x/$y.png$keySuffix"
            "street" -> "https://tile.openstreetmap.org/$z/$x/$y.png"
            "satellite" -> "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            "terrain" -> "https://$topoSub.tile.opentopomap.org/$z/$x/$y.png"
            "hybrid_labels" -> "https://$cartoSub.basemaps.cartocdn.com/rastertiles/voyager_only_labels/$z/$x/$y.png$keySuffix"
            else -> "https://$cartoSub.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png$keySuffix"
        }
    }

    fun requestTile(
        layerId: String,
        z: Int,
        x: Int,
        y: Int,
        cartoApiKey: String,
        onTileReady: () -> Unit
    ) {
        val key = cacheKey(layerId, z, x, y)
        if (cache.get(key) != null) return
        val lastFail = failedAtMs[key]
        if (lastFail != null && System.currentTimeMillis() - lastFail < RETRY_COOLDOWN_MS) return
        if (!inFlight.add(key)) return

        val url = buildTileUrl(layerId, z, x, y, cartoApiKey)
        scope.launch {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HeleOnDigitalTwin/1.0 (Android; Hawaii Island Transit)")
                    .header("Accept", "image/png,image/jpeg,image/*")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val bytes = response.body?.bytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                cache.put(key, bmp.asImageBitmap())
                                failedAtMs.remove(key)
                                mainHandler.post { onTileReady() }
                                return@launch
                            }
                        }
                    }
                    failedAtMs[key] = System.currentTimeMillis()
                }
            } catch (_: Throwable) {
                failedAtMs[key] = System.currentTimeMillis()
            } finally {
                inFlight.remove(key)
            }
        }
    }
}

private fun worldSize(zoom: Double): Double = TILE_PX * 2.0.pow(zoom)

private fun lonToWorldX(lon: Double, zoom: Double): Double =
    ((lon + 180.0) / 360.0) * worldSize(zoom)

private fun latToWorldY(lat: Double, zoom: Double): Double {
    val clamped = lat.coerceIn(-85.05112878, 85.05112878)
    val rad = Math.toRadians(clamped)
    val mercN = ln(tan(rad) + 1.0 / cos(rad))
    return ((1.0 - mercN / PI) / 2.0) * worldSize(zoom)
}

private fun worldXToLon(wx: Double, zoom: Double): Double =
    (wx / worldSize(zoom)) * 360.0 - 180.0

private fun worldYToLat(wy: Double, zoom: Double): Double {
    val n = PI * (1.0 - 2.0 * wy / worldSize(zoom))
    return Math.toDegrees(atan(sinh(n)))
}

/**
 * 100% Native Jetpack Compose Multi-Layer Slippy Tile Map for Hawaiʻi Island.
 * Renders real CARTO Voyager, CARTO Dark Transit, OpenStreetMap Street, Esri Satellite,
 * OpenTopoMap Terrain, and Satellite+Labels Hybrid tiles directly on Compose Canvas with
 * 60fps interpolated Hele-On moving bus sprites, route corridors, stops, HDOT traffic,
 * NWS weather, and demand heatmap overlays — with zero WebView / Chromium overhead.
 */
@Composable
fun NativeHawaiiTileMap(
    mapBaseMode: MapBaseMode,
    cartoApiKey: String,
    routes: List<HeleOnRoute>,
    stops: List<BusStop>,
    buses: List<SimulatedBusState>,
    overlays: MapOverlayFlags,
    weather: WeatherTelemetry,
    stopAnalytics: List<StopDemandAnalytics>,
    selectedBusId: String?,
    focusRequest: Triple<Double, Double, Int>?,
    zoomStepCommand: Pair<Int, Float>?,
    onFocusConsumed: () -> Unit,
    onBusSelected: (String) -> Unit,
    onStopSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var centerLat by remember { mutableDoubleStateOf(DEFAULT_CENTER_LAT) }
    var centerLon by remember { mutableDoubleStateOf(DEFAULT_CENTER_LON) }
    var zoom by remember { mutableFloatStateOf(DEFAULT_ZOOM) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var tileRevision by remember { mutableIntStateOf(0) }
    var animNowNanos by remember { mutableLongStateOf(System.nanoTime()) }

    val busTracks = remember { mutableStateMapOf<String, BusAnimTrack>() }

    // Decode illustrated Hawaiian bus sprites once from bundled assets
    val busSprites = remember(context) {
        fun loadAsset(path: String): ImageBitmap? = runCatching {
            context.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        BusSpriteSet(
            active = loadAsset("icons/bus_active.png"),
            delayed = loadAsset("icons/bus_delayed.png"),
            verified = loadAsset("icons/bus_verified.png")
        )
    }

    // Update 60fps bus interpolation targets whenever simulation ticks
    LaunchedEffect(buses) {
        val now = System.nanoTime()
        val activeIds = HashSet<String>(buses.size)
        buses.forEach { bus ->
            activeIds.add(bus.busId)
            val prev = busTracks[bus.busId]
            if (prev == null) {
                busTracks[bus.busId] = BusAnimTrack(bus.lat, bus.lon, bus.lat, bus.lon, now)
            } else {
                val frac = ((now - prev.startNanos).toDouble() / INTERP_DURATION_NS.toDouble()).coerceIn(0.0, 1.0)
                val curLat = prev.fromLat + (prev.toLat - prev.fromLat) * frac
                val curLon = prev.fromLon + (prev.toLon - prev.fromLon) * frac
                val jumpDeg = hypot(bus.lat - curLat, bus.lon - curLon)
                if (jumpDeg > 0.08) {
                    // Snap immediately on loop wrap or big recalibration
                    busTracks[bus.busId] = BusAnimTrack(bus.lat, bus.lon, bus.lat, bus.lon, now)
                } else {
                    busTracks[bus.busId] = BusAnimTrack(curLat, curLon, bus.lat, bus.lon, now)
                }
            }
        }
        val stale = busTracks.keys.filter { it !in activeIds }
        stale.forEach { busTracks.remove(it) }
    }

    // Smooth 60fps frame clock while active fleet layer is visible
    LaunchedEffect(overlays.activeFleet, buses.isNotEmpty()) {
        if (overlays.activeFleet && buses.isNotEmpty()) {
            while (true) {
                withFrameNanos { frameNanos ->
                    animNowNanos = frameNanos
                }
            }
        }
    }

    // Handle programmatic map focus requests (selecting a bus, stop, or sector)
    LaunchedEffect(focusRequest) {
        val req = focusRequest ?: return@LaunchedEffect
        centerLat = req.first.coerceIn(18.75, 20.45)
        centerLon = req.second.coerceIn(-156.35, -154.60)
        zoom = when {
            req.third <= 9 -> DEFAULT_ZOOM
            else -> req.third.toFloat().coerceIn(MIN_ZOOM, MAX_ZOOM)
        }
        onFocusConsumed()
    }

    // Handle + / - zoom button taps
    LaunchedEffect(zoomStepCommand) {
        val cmd = zoomStepCommand ?: return@LaunchedEffect
        zoom = (zoom + cmd.second).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    fun interpolatedBusPos(bus: SimulatedBusState, nowNs: Long): Pair<Double, Double> {
        val track = busTracks[bus.busId] ?: return bus.lat to bus.lon
        val t = ((nowNs - track.startNanos).toDouble() / INTERP_DURATION_NS.toDouble()).coerceIn(0.0, 1.0)
        val lat = track.fromLat + (track.toLat - track.fromLat) * t
        val lon = track.fromLon + (track.toLon - track.fromLon) * t
        return lat to lon
    }

    fun projectToScreen(lat: Double, lon: Double, w: Float, h: Float, z: Double, cLat: Double, cLon: Double): Offset {
        val cWx = lonToWorldX(cLon, z)
        val cWy = latToWorldY(cLat, z)
        val wx = lonToWorldX(lon, z)
        val wy = latToWorldY(lat, z)
        return Offset(
            x = (wx - cWx + w / 2.0).toFloat(),
            y = (wy - cWy + h / 2.0).toFloat()
        )
    }

    val latestBuses by rememberUpdatedState(buses)
    val latestStops by rememberUpdatedState(stops)
    val latestOverlays by rememberUpdatedState(overlays)

    val labelPaint = remember(density) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = with(density) { 11.5.dp.toPx() }
            isFakeBoldText = true
        }
    }

    val townPaint = remember(density) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = with(density) { 11.dp.toPx() }
            isFakeBoldText = true
        }
    }

    val isDarkBasemap = mapBaseMode == MapBaseMode.TRANSIT_DARK ||
        mapBaseMode == MapBaseMode.SATELLITE ||
        mapBaseMode == MapBaseMode.HYBRID

    val baseLayerId = when (mapBaseMode) {
        MapBaseMode.VOYAGER_GL -> "voyager"
        MapBaseMode.TRANSIT_DARK -> "transit"
        MapBaseMode.STREET -> "street"
        MapBaseMode.SATELLITE -> "satellite"
        MapBaseMode.TERRAIN -> "terrain"
        MapBaseMode.HYBRID -> "satellite"
    }
    val overlayLabelsLayerId = if (mapBaseMode == MapBaseMode.HYBRID) "hybrid_labels" else null

    val busHitRadiusPx = with(density) { 38.dp.toPx() }
    val stopHitRadiusPx = with(density) { 26.dp.toPx() }
    val spriteSizeNormalPx = with(density) { 44.dp.toPx().roundToInt() }
    val spriteSizeSelectedPx = with(density) { 54.dp.toPx().roundToInt() }
    val pillW = with(density) { 48.dp.toPx() }
    val pillH = with(density) { 18.dp.toPx() }
    val pillRadius = with(density) { 9.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDarkBasemap) {
                    Brush.verticalGradient(listOf(OceanDeepStart, OceanMid, DeepOcean))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFCDE7F5), Color(0xFFABD6ED)))
                }
            )
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoomChange, _ ->
                    val w = canvasSize.width
                    val h = canvasSize.height
                    if (w <= 0f || h <= 0f) return@detectTransformGestures

                    val oldZ = zoom.toDouble()
                    val newZ = (zoom + ln(zoomChange.coerceIn(0.5f, 2.0f)) / ln(2f))
                        .coerceIn(MIN_ZOOM, MAX_ZOOM)
                        .toDouble()

                    // Anchor zoom around pinch centroid + apply pan delta
                    val oldCenterWx = lonToWorldX(centerLon, oldZ)
                    val oldCenterWy = latToWorldY(centerLat, oldZ)
                    val focalWxOld = oldCenterWx + (centroid.x - w / 2.0) - pan.x
                    val focalWyOld = oldCenterWy + (centroid.y - h / 2.0) - pan.y
                    val focalLon = worldXToLon(focalWxOld, oldZ)
                    val focalLat = worldYToLat(focalWyOld, oldZ)

                    val focalWxNew = lonToWorldX(focalLon, newZ)
                    val focalWyNew = latToWorldY(focalLat, newZ)
                    val newCenterWx = focalWxNew - (centroid.x - w / 2.0)
                    val newCenterWy = focalWyNew - (centroid.y - h / 2.0)

                    centerLon = worldXToLon(newCenterWx, newZ).coerceIn(-156.35, -154.60)
                    centerLat = worldYToLat(newCenterWy, newZ).coerceIn(18.75, 20.45)
                    zoom = newZ.toFloat()
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val w = canvasSize.width
                    val h = canvasSize.height
                    if (w <= 0f || h <= 0f) return@detectTapGestures
                    val z = zoom.toDouble()
                    val nowNs = System.nanoTime()

                    if (latestOverlays.activeFleet) {
                        var closestBusId: String? = null
                        var bestDist = busHitRadiusPx.toDouble()
                        for (bus in latestBuses) {
                            val (bLat, bLon) = interpolatedBusPos(bus, nowNs)
                            val pt = projectToScreen(bLat, bLon, w, h, z, centerLat, centerLon)
                            val d = hypot((tapOffset.x - pt.x).toDouble(), (tapOffset.y - pt.y).toDouble())
                            if (d <= bestDist) {
                                bestDist = d
                                closestBusId = bus.busId
                            }
                        }
                        if (closestBusId != null) {
                            onBusSelected(closestBusId)
                            return@detectTapGestures
                        }
                    }

                    if (latestOverlays.stopsAndHubs) {
                        var closestStopId: String? = null
                        var bestDist = stopHitRadiusPx.toDouble()
                        for (stop in latestStops) {
                            val pt = projectToScreen(stop.lat, stop.lon, w, h, z, centerLat, centerLon)
                            val d = hypot((tapOffset.x - pt.x).toDouble(), (tapOffset.y - pt.y).toDouble())
                            if (d <= bestDist) {
                                bestDist = d
                                closestStopId = stop.id
                            }
                        }
                        if (closestStopId != null) {
                            onStopSelected(closestStopId)
                            return@detectTapGestures
                        }
                    }
                }
            }
            .testTag("heleon_live_map_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read state variables so Canvas redraws on tile loads and 60fps bus frames
            @Suppress("UNUSED_VARIABLE")
            val rev = tileRevision
            val frameNanos = animNowNanos

            canvasSize = size
            val w = size.width
            val h = size.height
            val zDouble = zoom.toDouble()
            val cWx = lonToWorldX(centerLon, zDouble)
            val cWy = latToWorldY(centerLat, zDouble)

            // 1. Instant Hawaiʻi Island coastline underlay (guarantees 0ms non-blank startup)
            val islandPath = Path().apply {
                HAWAII_COAST_COORDS.forEachIndexed { idx, (lat, lon) ->
                    val p = projectToScreen(lat, lon, w, h, zDouble, centerLat, centerLon)
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(
                path = islandPath,
                color = if (isDarkBasemap) Color(0xFF143A3A) else Color(0xFFDDEBD8)
            )
            drawPath(
                path = islandPath,
                color = if (isDarkBasemap) TropicalAqua.copy(alpha = 0.55f) else PacificBlue.copy(alpha = 0.5f),
                style = Stroke(width = 3f, join = StrokeJoin.Round)
            )

            // 2. Real Multi-Layer Slippy Raster Tiles (CARTO / OSM / Esri / OpenTopoMap)
            val tileZ = zoom.roundToInt().coerceIn(8, 16)
            val tileScale = 2.0.pow(zDouble - tileZ)
            val tileDrawPx = TILE_PX * tileScale
            val maxTileIdx = (1 shl tileZ) - 1

            val minWx = cWx - w / 2.0
            val maxWx = cWx + w / 2.0
            val minWy = cWy - h / 2.0
            val maxWy = cWy + h / 2.0

            val minTx = floor(minWx / tileDrawPx).toInt().coerceIn(0, maxTileIdx)
            val maxTx = floor(maxWx / tileDrawPx).toInt().coerceIn(0, maxTileIdx)
            val minTy = floor(minWy / tileDrawPx).toInt().coerceIn(0, maxTileIdx)
            val maxTy = floor(maxWy / tileDrawPx).toInt().coerceIn(0, maxTileIdx)

            var anyBaseTileDrawn = false

            fun drawLayerTile(layerId: String, tx: Int, ty: Int, dstOffset: IntOffset, dstSize: IntSize): Boolean {
                val bmp = HawaiiTileLoader.getCached(layerId, tileZ, tx, ty)
                if (bmp != null) {
                    drawImage(
                        image = bmp,
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        filterQuality = FilterQuality.Medium
                    )
                    return true
                }
                // Parent tile fallback while child tile streams in
                if (tileZ > 8) {
                    val parentBmp = HawaiiTileLoader.getCached(layerId, tileZ - 1, tx / 2, ty / 2)
                    if (parentBmp != null) {
                        val halfW = parentBmp.width / 2
                        val halfH = parentBmp.height / 2
                        val srcX = (tx % 2) * halfW
                        val srcY = (ty % 2) * halfH
                        drawImage(
                            image = parentBmp,
                            srcOffset = IntOffset(srcX, srcY),
                            srcSize = IntSize(halfW, halfH),
                            dstOffset = dstOffset,
                            dstSize = dstSize,
                            filterQuality = FilterQuality.Medium
                        )
                    }
                }
                HawaiiTileLoader.requestTile(layerId, tileZ, tx, ty, cartoApiKey) {
                    tileRevision++
                }
                return false
            }

            for (tx in minTx..maxTx) {
                val left = (tx * tileDrawPx - cWx + w / 2.0).roundToInt()
                val right = ((tx + 1) * tileDrawPx - cWx + w / 2.0).roundToInt()
                val tileW = (right - left).coerceAtLeast(1)
                for (ty in minTy..maxTy) {
                    val top = (ty * tileDrawPx - cWy + h / 2.0).roundToInt()
                    val bottom = ((ty + 1) * tileDrawPx - cWy + h / 2.0).roundToInt()
                    val tileH = (bottom - top).coerceAtLeast(1)
                    val dstOffset = IntOffset(left, top)
                    val dstSize = IntSize(tileW, tileH)

                    if (drawLayerTile(baseLayerId, tx, ty, dstOffset, dstSize)) {
                        anyBaseTileDrawn = true
                    }
                    if (overlayLabelsLayerId != null) {
                        drawLayerTile(overlayLabelsLayerId, tx, ty, dstOffset, dstSize)
                    }
                }
            }

            // Show town labels only if base map tiles haven't loaded yet (offline fallback)
            if (!anyBaseTileDrawn) {
                TOWN_MARKERS.forEach { (name, lat, lon) ->
                    val tp = projectToScreen(lat, lon, w, h, zDouble, centerLat, centerLon)
                    townPaint.color = android.graphics.Color.argb(215, 0, 29, 61)
                    drawContext.canvas.nativeCanvas.drawText(name, tp.x + 1.5f, tp.y - 10f, townPaint)
                    townPaint.color = android.graphics.Color.parseColor("#FFD166")
                    drawContext.canvas.nativeCanvas.drawText(name, tp.x, tp.y - 12f, townPaint)
                }
            }

            val zoomFactor = 2.0.pow(zDouble - DEFAULT_ZOOM).toFloat().coerceIn(0.65f, 3.5f)

            // 3. NWS Weather Radar / Windward Rain Zone
            if (overlays.weatherNws) {
                val wp = projectToScreen(19.65, -155.06, w, h, zDouble, centerLat, centerLon)
                val radius = (if (weather.rainMmHr >= 10f) 96f else 64f) * zoomFactor
                val wColor = if (weather.hasFloodWarning) VolcanoRed else LagoonBlue
                drawCircle(wColor.copy(alpha = 0.22f), radius = radius, center = wp)
                drawCircle(wColor.copy(alpha = 0.85f), radius = radius, center = wp, style = Stroke(width = 2.5f))
            }

            // 4. HDOT Traffic Bottleneck Rings
            if (overlays.trafficHdot) {
                HeleOnNetworkDataset.hdotTrafficZones.forEach { zone ->
                    val tp = projectToScreen(zone.lat, zone.lon, w, h, zDouble, centerLat, centerLon)
                    val zColor = if (zone.severity == "HIGH") VolcanoRed else EmberYellow
                    val r = (if (zone.severity == "HIGH") 22f else 15f) * zoomFactor.coerceAtMost(1.8f)
                    drawCircle(zColor.copy(alpha = 0.28f), radius = r, center = tp)
                    drawCircle(zColor, radius = r, center = tp, style = Stroke(width = 2.5f))
                }
            }

            // 5. Passenger Stop Demand Heatmap
            if (overlays.demandHeatmap) {
                stopAnalytics.forEach { item ->
                    val hp = projectToScreen(item.stop.lat, item.stop.lon, w, h, zDouble, centerLat, centerLon)
                    val hColor = if (item.crowdingScore >= 65) LavaOrange else SunsetGold
                    val r = (14f + item.crowdingScore * 0.28f) * zoomFactor.coerceAtMost(2.0f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(hColor.copy(alpha = 0.55f), hColor.copy(alpha = 0.0f)),
                            center = hp,
                            radius = r
                        ),
                        radius = r,
                        center = hp
                    )
                }
            }

            // 6. Hele-On Official Transit Corridors
            val casingWidth = (8.5f * zoomFactor.coerceIn(0.85f, 1.6f))
            val innerWidth = (4.8f * zoomFactor.coerceIn(0.85f, 1.6f))
            routes.forEach { route ->
                if (route.polyline.size >= 2) {
                    val path = Path().apply {
                        route.polyline.forEachIndexed { idx, coord ->
                            val pt = projectToScreen(coord.lat, coord.lon, w, h, zDouble, centerLat, centerLon)
                            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    val routeColor = runCatching {
                        Color(android.graphics.Color.parseColor(route.colorHex))
                    }.getOrDefault(LagoonBlue)
                    drawPath(
                        path = path,
                        color = OceanDeepStart.copy(alpha = 0.88f),
                        style = Stroke(width = casingWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = routeColor,
                        style = Stroke(width = innerWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 7. Bus Stops & Gold Transfer Hubs
            if (overlays.stopsAndHubs) {
                stops.forEach { stop ->
                    val sp = projectToScreen(stop.lat, stop.lon, w, h, zDouble, centerLat, centerLon)
                    if (sp.x < -30f || sp.x > w + 30f || sp.y < -30f || sp.y > h + 30f) return@forEach
                    val r = if (stop.isHub) 9.5f else 5.5f
                    drawCircle(if (stop.isHub) OceanDeepStart else TropicalAqua, radius = r, center = sp)
                    drawCircle(
                        color = if (stop.isHub) SunsetGold else OceanDeepStart,
                        radius = r,
                        center = sp,
                        style = Stroke(width = if (stop.isHub) 3.2f else 1.8f)
                    )
                }
            }

            // 8. 60fps Interpolated Live Moving Hele-On Buses (draw unselected first, selected on top)
            if (overlays.activeFleet) {
                val orderedBuses = if (selectedBusId != null) {
                    buses.sortedBy { if (it.busId == selectedBusId) 1 else 0 }
                } else {
                    buses
                }
                orderedBuses.forEach { bus ->
                    val (bLat, bLon) = interpolatedBusPos(bus, frameNanos)
                    val bp = projectToScreen(bLat, bLon, w, h, zDouble, centerLat, centerLon)
                    if (bp.x < -80f || bp.x > w + 80f || bp.y < -80f || bp.y > h + 80f) return@forEach

                    val isSelected = selectedBusId == bus.busId
                    val busColor = runCatching {
                        Color(android.graphics.Color.parseColor(bus.routeColorHex))
                    }.getOrDefault(LagoonBlue)
                    val statusColor = when {
                        bus.recalibrationCount > 0 -> FernGreen
                        bus.delayMinutes >= 10 -> VolcanoRed
                        bus.delayMinutes >= 5 -> EmberYellow
                        else -> FernGreen
                    }

                    val spriteSize = if (isSelected) spriteSizeSelectedPx else spriteSizeNormalPx
                    val halfSprite = spriteSize / 2

                    if (isSelected) {
                        drawCircle(SunsetGold.copy(alpha = 0.36f), radius = halfSprite * 1.25f, center = bp)
                        drawCircle(
                            color = SunsetGold,
                            radius = halfSprite * 1.12f,
                            center = bp,
                            style = Stroke(width = 3.5f)
                        )
                    } else {
                        drawCircle(OceanDeepStart.copy(alpha = 0.55f), radius = halfSprite * 0.88f, center = bp)
                    }

                    val sprite = when {
                        bus.recalibrationCount > 0 -> busSprites.verified
                        bus.delayMinutes >= 5 -> busSprites.delayed
                        else -> busSprites.active
                    }

                    if (sprite != null) {
                        drawImage(
                            image = sprite,
                            dstOffset = IntOffset(
                                x = (bp.x - halfSprite).roundToInt(),
                                y = (bp.y - halfSprite).roundToInt()
                            ),
                            dstSize = IntSize(spriteSize, spriteSize),
                            filterQuality = FilterQuality.Medium
                        )
                    } else {
                        drawCircle(OceanDeepStart, radius = 18f, center = bp)
                        drawCircle(statusColor, radius = 14f, center = bp)
                    }

                    // Crisp Route Badge Pill underneath the bus sprite
                    val pillTop = bp.y + halfSprite * 0.65f
                    drawRoundRect(
                        color = busColor,
                        topLeft = Offset(bp.x - pillW / 2f, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillRadius, pillRadius)
                    )
                    drawRoundRect(
                        color = if (isSelected) SunsetGold else OceanDeepStart,
                        topLeft = Offset(bp.x - pillW / 2f, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillRadius, pillRadius),
                        style = Stroke(width = if (isSelected) 3f else 2f)
                    )
                    // Status dot on pill left edge
                    drawCircle(
                        color = statusColor,
                        radius = 4.2f,
                        center = Offset(bp.x - pillW / 2f + 8f, pillTop + pillH / 2f)
                    )
                    labelPaint.color = android.graphics.Color.parseColor("#001D3D")
                    drawContext.canvas.nativeCanvas.drawText(
                        "Rt ${bus.shortCode}",
                        bp.x + 4f,
                        pillTop + pillH * 0.72f,
                        labelPaint
                    )
                }
            }
        }
    }
}
