package com.example.transportation_optimizer.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Point
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

// ============================================================
// MapComponent.kt — Reusable OSMDroid Map Composable
// Package: com.example.transportation_optimizer.ui.components
//
// Features:
//   • Live GPS blue dot via MyLocationNewOverlay
//   • Route polyline drawing (multiple routes with different colors)
//   • Custom markers (origin, destination, waypoints, stops, incidents)
//   • Traffic color-coded segments
//   • Map click listener for picking locations
//   • Auto-center on user location or bounding box
//   • Smooth animated panning
//   • Navigation mode (follow user with bearing rotation)
//   • Lifecycle-aware (pause/resume tile loading)
// ============================================================

/**
 * Represents a marker to place on the map.
 */
data class MapMarker(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val title: String = "",
    val snippet: String = "",
    val color: MarkerColor = MarkerColor.RED,
    val anchor: MarkerAnchor = MarkerAnchor.CENTER_BOTTOM,
    val rotation: Float = 0f,
    val flat: Boolean = false
)

enum class MarkerColor {
    RED, BLUE, GREEN, ORANGE, PURPLE, TEAL, YELLOW, GRAY
}

enum class MarkerAnchor {
    CENTER_BOTTOM, CENTER_CENTER
}

/**
 * Represents a polyline (route) to draw on the map.
 */
data class MapPolyline(
    val id: String,
    val points: List<GeoPoint>,
    val color: Int = AndroidColor.parseColor("#448AFF"),
    val width: Float = 8f,
    val isDashed: Boolean = false,
    val outlineColor: Int = AndroidColor.parseColor("#1A237E"),
    val outlineWidth: Float = 12f
)

/**
 * Represents a traffic segment with congestion-based coloring.
 */
data class TrafficSegment(
    val points: List<GeoPoint>,
    val congestionLevel: String // FREE_FLOW, LIGHT, MODERATE, HEAVY, SEVERE
)

/**
 * Configuration for the map component.
 */
data class MapConfig(
    val centerLat: Double = 43.6532,
    val centerLon: Double = -79.3832,
    val zoomLevel: Double = 15.0,
    val minZoom: Double = 4.0,
    val maxZoom: Double = 20.0,
    val showMyLocation: Boolean = true,
    val followMyLocation: Boolean = false,
    val enableRotation: Boolean = true,
    val enableZoomControls: Boolean = false,
    val navigationMode: Boolean = false,
    val bearing: Float = 0f
)

/**
 * Main reusable OSMDroid map composable.
 *
 * @param modifier Compose modifier
 * @param config Map configuration (center, zoom, follow mode, etc.)
 * @param markers List of markers to display
 * @param polylines List of polylines (routes) to draw
 * @param trafficSegments List of traffic segments with congestion coloring
 * @param onMapClick Callback when user taps the map (lat, lon)
 * @param onMapLongClick Callback when user long-presses the map (lat, lon)
 * @param onMarkerClick Callback when a marker is tapped (marker id)
 * @param onMapReady Callback when the map is fully initialized
 */
@Composable
fun MapComponent(
    modifier: Modifier = Modifier.fillMaxSize(),
    config: MapConfig = MapConfig(),
    markers: List<MapMarker> = emptyList(),
    polylines: List<MapPolyline> = emptyList(),
    trafficSegments: List<TrafficSegment> = emptyList(),
    onMapClick: ((Double, Double) -> Unit)? = null,
    onMapLongClick: ((Double, Double) -> Unit)? = null,
    onMarkerClick: ((String) -> Unit)? = null,
    onMapReady: ((MapView) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Initialize OSMDroid configuration once
    LaunchedEffect(Unit) {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = context.cacheDir
            osmdroidTileCache = context.cacheDir
        }
    }

    // Remember the MapView instance
    val mapViewState = remember { mutableStateOf<MapView?>(null) }

    // Lifecycle management — pause/resume tile loading
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewState.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewState.value?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapViewState.value?.onDetach()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                createMapView(ctx, config).also { mapView ->
                    mapViewState.value = mapView
                    onMapReady?.invoke(mapView)
                }
            },
            update = { mapView ->
                updateMapView(
                    mapView = mapView,
                    config = config,
                    markers = markers,
                    polylines = polylines,
                    trafficSegments = trafficSegments,
                    onMapClick = onMapClick,
                    onMapLongClick = onMapLongClick,
                    onMarkerClick = onMarkerClick
                )
            }
        )
    }
}

/**
 * Creates and configures a new MapView instance.
 */
private fun createMapView(context: Context, config: MapConfig): MapView {
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        setBuiltInZoomControls(config.enableZoomControls)
        minZoomLevel = config.minZoom
        maxZoomLevel = config.maxZoom
        isHorizontalMapRepetitionEnabled = false
        isVerticalMapRepetitionEnabled = false

        // Set initial position
        controller.setZoom(config.zoomLevel)
        controller.setCenter(GeoPoint(config.centerLat, config.centerLon))

        // Enable my location overlay if requested
        if (config.showMyLocation) {
            val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(context), this)
            locationOverlay.enableMyLocation()
            if (config.followMyLocation) {
                locationOverlay.enableFollowLocation()
            }
            overlays.add(locationOverlay)
        }
    }
}

/**
 * Updates the MapView with new data (markers, polylines, traffic, config changes).
 * This is called on every recomposition with new state.
 */
private fun updateMapView(
    mapView: MapView,
    config: MapConfig,
    markers: List<MapMarker>,
    polylines: List<MapPolyline>,
    trafficSegments: List<TrafficSegment>,
    onMapClick: ((Double, Double) -> Unit)?,
    onMapLongClick: ((Double, Double) -> Unit)?,
    onMarkerClick: ((String) -> Unit)?
) {
    // Keep the MyLocationNewOverlay (index 0 if it exists), remove everything else
    val myLocationOverlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
    mapView.overlays.clear()

    // Re-add location overlay
    if (myLocationOverlay != null) {
        if (config.followMyLocation) {
            myLocationOverlay.enableFollowLocation()
        } else {
            myLocationOverlay.disableFollowLocation()
        }
        mapView.overlays.add(myLocationOverlay)
    } else if (config.showMyLocation) {
        val newLocationOverlay = MyLocationNewOverlay(
            GpsMyLocationProvider(mapView.context), mapView
        )
        newLocationOverlay.enableMyLocation()
        if (config.followMyLocation) {
            newLocationOverlay.enableFollowLocation()
        }
        mapView.overlays.add(newLocationOverlay)
    }

    // Draw traffic segments first (below routes)
    for (segment in trafficSegments) {
        if (segment.points.size >= 2) {
            val trafficLine = Polyline().apply {
                setPoints(segment.points)
                outlinePaint.color = congestionToColor(segment.congestionLevel)
                outlinePaint.strokeWidth = 10f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.isAntiAlias = true
            }
            mapView.overlays.add(trafficLine)
        }
    }

    // Draw polylines (route outlines first, then fill for depth effect)
    for (polyline in polylines) {
        if (polyline.points.size >= 2) {
            // Outline
            val outline = Polyline().apply {
                setPoints(polyline.points)
                outlinePaint.color = polyline.outlineColor
                outlinePaint.strokeWidth = polyline.outlineWidth
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.isAntiAlias = true
            }
            mapView.overlays.add(outline)

            // Fill
            val fill = Polyline().apply {
                setPoints(polyline.points)
                outlinePaint.color = polyline.color
                outlinePaint.strokeWidth = polyline.width
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.isAntiAlias = true
                if (polyline.isDashed) {
                    outlinePaint.pathEffect = android.graphics.DashPathEffect(
                        floatArrayOf(20f, 15f), 0f
                    )
                }
            }
            mapView.overlays.add(fill)
        }
    }

    // Add markers
    for (mapMarker in markers) {
        val marker = Marker(mapView).apply {
            position = GeoPoint(mapMarker.latitude, mapMarker.longitude)
            title = mapMarker.title
            snippet = mapMarker.snippet
            rotation = mapMarker.rotation
            setFlat(mapMarker.flat)

            when (mapMarker.anchor) {
                MarkerAnchor.CENTER_BOTTOM -> setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                MarkerAnchor.CENTER_CENTER -> setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }

            // Use colored circle drawable as icon
            icon = createColoredMarkerDrawable(mapView.context, mapMarker.color)

            if (onMarkerClick != null) {
                setOnMarkerClickListener { _, _ ->
                    onMarkerClick(mapMarker.id)
                    true
                }
            }
        }
        mapView.overlays.add(marker)
    }

    // Add tap overlay for map clicks
    if (onMapClick != null || onMapLongClick != null) {
        val tapOverlay = object : Overlay() {
            override fun onSingleTapConfirmed(e: MotionEvent?, mapView: MapView?): Boolean {
                if (e != null && mapView != null && onMapClick != null) {
                    val projection = mapView.projection
                    val geoPoint = projection.fromPixels(e.x.toInt(), e.y.toInt()) as GeoPoint
                    onMapClick(geoPoint.latitude, geoPoint.longitude)
                    return true
                }
                return false
            }

            override fun onLongPress(e: MotionEvent?, mapView: MapView?): Boolean {
                if (e != null && mapView != null && onMapLongClick != null) {
                    val projection = mapView.projection
                    val geoPoint = projection.fromPixels(e.x.toInt(), e.y.toInt()) as GeoPoint
                    onMapLongClick(geoPoint.latitude, geoPoint.longitude)
                    return true
                }
                return false
            }
        }
        mapView.overlays.add(tapOverlay)
    }

    // Navigation mode: rotate map to bearing
    if (config.navigationMode) {
        mapView.mapOrientation = -config.bearing
    } else {
        mapView.mapOrientation = 0f
    }

    mapView.invalidate()
}

/**
 * Creates a simple colored circle drawable for markers.
 */
private fun createColoredMarkerDrawable(
    context: Context,
    color: MarkerColor
): android.graphics.drawable.Drawable {
    val size = (context.resources.displayMetrics.density * 24).toInt()
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = markerColorToAndroid(color)
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = context.resources.displayMetrics.density * 2
    }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = AndroidColor.argb(60, 0, 0, 0)
        style = Paint.Style.FILL
    }

    val cx = size / 2f
    val cy = size / 2f
    val radius = size / 2f - context.resources.displayMetrics.density * 2

    // Shadow
    canvas.drawCircle(cx + 1f, cy + 2f, radius, shadowPaint)
    // Fill
    canvas.drawCircle(cx, cy, radius, fillPaint)
    // Stroke
    canvas.drawCircle(cx, cy, radius, strokePaint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}

/**
 * Converts MarkerColor enum to Android Color int.
 */
private fun markerColorToAndroid(color: MarkerColor): Int {
    return when (color) {
        MarkerColor.RED -> AndroidColor.parseColor("#F44336")
        MarkerColor.BLUE -> AndroidColor.parseColor("#448AFF")
        MarkerColor.GREEN -> AndroidColor.parseColor("#4CAF50")
        MarkerColor.ORANGE -> AndroidColor.parseColor("#FF9800")
        MarkerColor.PURPLE -> AndroidColor.parseColor("#9C27B0")
        MarkerColor.TEAL -> AndroidColor.parseColor("#00BFA5")
        MarkerColor.YELLOW -> AndroidColor.parseColor("#FFC107")
        MarkerColor.GRAY -> AndroidColor.parseColor("#607D8B")
    }
}

/**
 * Converts congestion level string to a color for traffic overlay.
 */
private fun congestionToColor(level: String): Int {
    return when (level.uppercase()) {
        "FREE_FLOW" -> AndroidColor.parseColor("#4CAF50")   // Green
        "LIGHT" -> AndroidColor.parseColor("#8BC34A")        // Light green
        "MODERATE" -> AndroidColor.parseColor("#FFC107")     // Yellow/Amber
        "HEAVY" -> AndroidColor.parseColor("#FF9800")        // Orange
        "SEVERE" -> AndroidColor.parseColor("#F44336")       // Red
        else -> AndroidColor.parseColor("#607D8B")           // Gray
    }
}

// ============================================================
// Helper extension functions for building map data from models
// ============================================================

/**
 * Converts a list of NavigationWaypoints to a MapPolyline.
 * Use this when drawing a route from OSRM waypoints.
 */
fun List<com.example.transportation_optimizer.model.NavigationWaypoint>.toMapPolyline(
    id: String = "route",
    color: Int = AndroidColor.parseColor("#448AFF"),
    width: Float = 8f,
    isDashed: Boolean = false
): MapPolyline {
    return MapPolyline(
        id = id,
        points = this.map { GeoPoint(it.lat, it.lon) },
        color = color,
        width = width,
        isDashed = isDashed
    )
}

/**
 * Converts a list of Location model objects to MapMarkers.
 */
fun List<com.example.transportation_optimizer.model.Location>.toMapMarkers(
    colorFn: (com.example.transportation_optimizer.model.Location) -> MarkerColor = { MarkerColor.RED }
): List<MapMarker> {
    return this.map { loc ->
        MapMarker(
            id = loc.id,
            latitude = loc.latitude,
            longitude = loc.longitude,
            title = loc.name,
            color = colorFn(loc)
        )
    }
}

/**
 * Converts GTFSStop list to MapMarkers for transit stops.
 */
fun List<com.example.transportation_optimizer.model.GTFSStop>.toTransitMarkers(): List<MapMarker> {
    return this.map { stop ->
        MapMarker(
            id = stop.stopId,
            latitude = stop.latitude,
            longitude = stop.longitude,
            title = stop.stopName,
            snippet = "Stop ID: ${stop.stopId}",
            color = MarkerColor.PURPLE
        )
    }
}

/**
 * Creates origin and destination markers for route planning.
 */
fun createRouteMarkers(
    originLat: Double,
    originLon: Double,
    originName: String = "Start",
    destLat: Double,
    destLon: Double,
    destName: String = "Destination"
): List<MapMarker> {
    return listOf(
        MapMarker(
            id = "origin",
            latitude = originLat,
            longitude = originLon,
            title = originName,
            color = MarkerColor.GREEN
        ),
        MapMarker(
            id = "destination",
            latitude = destLat,
            longitude = destLon,
            title = destName,
            color = MarkerColor.RED
        )
    )
}

/**
 * Creates a MapPolyline for a specific transport mode with appropriate color.
 */
fun createModePolyline(
    id: String,
    points: List<GeoPoint>,
    mode: com.example.transportation_optimizer.model.TransportMode
): MapPolyline {
    val (color, outline) = when (mode) {
        com.example.transportation_optimizer.model.TransportMode.CAR ->
            AndroidColor.parseColor("#2196F3") to AndroidColor.parseColor("#1565C0")
        com.example.transportation_optimizer.model.TransportMode.WALKING ->
            AndroidColor.parseColor("#4CAF50") to AndroidColor.parseColor("#2E7D32")
        com.example.transportation_optimizer.model.TransportMode.CYCLING ->
            AndroidColor.parseColor("#FF9800") to AndroidColor.parseColor("#E65100")
        com.example.transportation_optimizer.model.TransportMode.BUS,
        com.example.transportation_optimizer.model.TransportMode.TRAIN,
        com.example.transportation_optimizer.model.TransportMode.TRAM,
        com.example.transportation_optimizer.model.TransportMode.SUBWAY ->
            AndroidColor.parseColor("#9C27B0") to AndroidColor.parseColor("#6A1B9A")
        else ->
            AndroidColor.parseColor("#607D8B") to AndroidColor.parseColor("#37474F")
    }
    return MapPolyline(
        id = id,
        points = points,
        color = color,
        outlineColor = outline,
        width = 8f,
        outlineWidth = 12f
    )
}

/**
 * Calculates a BoundingBox that fits all given GeoPoints with padding.
 * Useful for zooming to fit a route or set of markers.
 */
fun calculateBoundingBox(points: List<GeoPoint>, paddingDegrees: Double = 0.005): BoundingBox? {
    if (points.isEmpty()) return null
    var north = points[0].latitude
    var south = points[0].latitude
    var east = points[0].longitude
    var west = points[0].longitude
    for (p in points) {
        if (p.latitude > north) north = p.latitude
        if (p.latitude < south) south = p.latitude
        if (p.longitude > east) east = p.longitude
        if (p.longitude < west) west = p.longitude
    }
    return BoundingBox(
        north + paddingDegrees,
        east + paddingDegrees,
        south - paddingDegrees,
        west - paddingDegrees
    )
}

/**
 * Animates the map to center on a specific point with zoom.
 */
fun MapView.animateToPoint(lat: Double, lon: Double, zoom: Double = 16.0) {
    controller.animateTo(GeoPoint(lat, lon), zoom, 800L)
}

/**
 * Animates the map to fit a bounding box.
 */
fun MapView.zoomToBoundingBox(box: BoundingBox, animated: Boolean = true) {
    this.zoomToBoundingBox(box, animated, 80)
}

/**
 * Simplified composable for screens that just need a basic map with current location.
 * No markers, no routes — just a live GPS map.
 */
@Composable
fun SimpleLocationMap(
    modifier: Modifier = Modifier.fillMaxSize(),
    latitude: Double = 43.6532,
    longitude: Double = -79.3832,
    zoomLevel: Double = 15.0,
    followUser: Boolean = true,
    onMapClick: ((Double, Double) -> Unit)? = null
) {
    MapComponent(
        modifier = modifier,
        config = MapConfig(
            centerLat = latitude,
            centerLon = longitude,
            zoomLevel = zoomLevel,
            showMyLocation = true,
            followMyLocation = followUser
        ),
        onMapClick = onMapClick
    )
}

/**
 * Navigation-focused map composable with bearing rotation and route display.
 */
@Composable
fun NavigationMap(
    modifier: Modifier = Modifier.fillMaxSize(),
    latitude: Double,
    longitude: Double,
    bearing: Float = 0f,
    routePoints: List<GeoPoint> = emptyList(),
    waypoints: List<MapMarker> = emptyList(),
    zoomLevel: Double = 17.0
) {
    val polylines = if (routePoints.size >= 2) {
        listOf(
            MapPolyline(
                id = "nav_route",
                points = routePoints,
                color = AndroidColor.parseColor("#448AFF"),
                width = 10f,
                outlineColor = AndroidColor.parseColor("#1A237E"),
                outlineWidth = 14f
            )
        )
    } else {
        emptyList()
    }

    MapComponent(
        modifier = modifier,
        config = MapConfig(
            centerLat = latitude,
            centerLon = longitude,
            zoomLevel = zoomLevel,
            showMyLocation = true,
            followMyLocation = true,
            navigationMode = true,
            bearing = bearing
        ),
        markers = waypoints,
        polylines = polylines
    )
}