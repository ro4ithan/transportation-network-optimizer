@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.network.NominatimService
import com.example.transportation_optimizer.network.OSRMService
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.text.SimpleDateFormat
import java.util.*

// ====
// 📦 Route Option Data (per transport mode)
// ====

data class RouteOption(
    val mode: TransportMode,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val routeResult: RouteResult?,
    val co2Grams: Double,
    val isLoading: Boolean = false,
    val error: String? = null
)

// ====
// 🗺️ RoutePlannerScreen — Compare Drive/Walk/Cycle/Transit routes
// ====

@Composable
fun RoutePlannerScreen(
    viewModel: MainViewModel,
    destinationName: String,
    destinationLat: Double,
    destinationLon: Double,
    onStartNavigation: (TransportMode) -> Unit,
    onBack: () -> Unit
) {
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val weatherImpact by viewModel.weatherImpact.collectAsState()

    val scope = rememberCoroutineScope()

    // Route options state — one per mode
    var driveRoute by remember { mutableStateOf<RouteOption?>(null) }
    var walkRoute by remember { mutableStateOf<RouteOption?>(null) }
    var cycleRoute by remember { mutableStateOf<RouteOption?>(null) }
    var transitRoute by remember { mutableStateOf<RouteOption?>(null) }

    var selectedMode by remember { mutableStateOf(TransportMode.CAR) }
    var originName by remember { mutableStateOf("Your Location") }
    var showTurnByTurn by remember { mutableStateOf(false) }

    // Reverse geocode origin name
    LaunchedEffect(currentLat, currentLon) {
        try {
            val result = NominatimService.reverseGeocode(currentLat, currentLon)
            if (result != null) {
                val parts = result.name.split(",").take(2)
                originName = parts.joinToString(",").trim()
            }
        } catch (_: Exception) { }
    }

    // Fetch all 4 route options in parallel
    LaunchedEffect(currentLat, currentLon, destinationLat, destinationLon) {
        // Drive
        driveRoute = RouteOption(
            mode = TransportMode.CAR,
            label = "Drive",
            icon = Icons.Filled.DirectionsCar,
            color = DrivingColor,
            routeResult = null,
            co2Grams = 0.0,
            isLoading = true
        )
        // Walk
        walkRoute = RouteOption(
            mode = TransportMode.WALKING,
            label = "Walk",
            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
            color = WalkingColor,
            routeResult = null,
            co2Grams = 0.0,
            isLoading = true
        )
        // Cycle
        cycleRoute = RouteOption(
            mode = TransportMode.CYCLING,
            label = "Cycle",
            icon = Icons.AutoMirrored.Filled.DirectionsBike,
            color = CyclingColor,
            routeResult = null,
            co2Grams = 0.0,
            isLoading = true
        )
        // Transit
        transitRoute = RouteOption(
            mode = TransportMode.BUS,
            label = "Transit",
            icon = Icons.Filled.DirectionsBus,
            color = TransitColor,
            routeResult = null,
            co2Grams = 0.0,
            isLoading = true
        )

        // Fetch driving route
        scope.launch {
            try {
                val result = OSRMService.getRoute(
                    currentLat, currentLon, destinationLat, destinationLon, "driving"
                )
                val co2 = (result?.totalDistance ?: 0.0) * 170.0 // ~170g CO2/km for car
                driveRoute = driveRoute?.copy(
                    routeResult = result,
                    co2Grams = co2,
                    isLoading = false,
                    error = if (result == null) "Route not found" else null
                )
            } catch (e: Exception) {
                driveRoute = driveRoute?.copy(isLoading = false, error = e.message)
            }
        }

        // Fetch walking route
        scope.launch {
            try {
                val result = OSRMService.getRoute(
                    currentLat, currentLon, destinationLat, destinationLon, "walking"
                )
                walkRoute = walkRoute?.copy(
                    routeResult = result,
                    co2Grams = 0.0,
                    isLoading = false,
                    error = if (result == null) "Route not found" else null
                )
            } catch (e: Exception) {
                walkRoute = walkRoute?.copy(isLoading = false, error = e.message)
            }
        }

        // Fetch cycling route
        scope.launch {
            try {
                val result = OSRMService.getRoute(
                    currentLat, currentLon, destinationLat, destinationLon, "cycling"
                )
                cycleRoute = cycleRoute?.copy(
                    routeResult = result,
                    co2Grams = 0.0,
                    isLoading = false,
                    error = if (result == null) "Route not found" else null
                )
            } catch (e: Exception) {
                cycleRoute = cycleRoute?.copy(isLoading = false, error = e.message)
            }
        }

        // Fetch transit route (use driving as proxy + add walk time to stop)
        scope.launch {
            try {
                val result = OSRMService.getRoute(
                    currentLat, currentLon, destinationLat, destinationLon, "driving"
                )
                // Transit is typically ~1.3x driving time, with lower CO2
                val transitResult = result?.copy(
                    totalTime = result.totalTime * 1.3,
                    trafficDelay = result.trafficDelay + 5.0 // avg wait time at stop
                )
                val co2 = (transitResult?.totalDistance ?: 0.0) * 68.0 // ~68g CO2/km for bus
                transitRoute = transitRoute?.copy(
                    routeResult = transitResult,
                    co2Grams = co2,
                    isLoading = false,
                    error = if (transitResult == null) "No transit routes found" else null
                )
            } catch (e: Exception) {
                transitRoute = transitRoute?.copy(isLoading = false, error = e.message)
            }
        }

        // Brief delay to let at least one route start resolving
        delay(500)
    }

    val allRoutes = listOfNotNull(driveRoute, walkRoute, cycleRoute, transitRoute)
    val selectedRouteOption = allRoutes.find { it.mode == selectedMode } ?: driveRoute

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ====
            // 📍 Origin → Destination Header
            // ====
            OriginDestinationHeader(
                originName = originName,
                destinationName = destinationName,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ====
            // 🗺️ Map Preview with Route Line
            // ====
            RouteMapPreview(
                currentLat = currentLat,
                currentLon = currentLon,
                destinationLat = destinationLat,
                destinationLon = destinationLon,
                waypoints = selectedRouteOption?.routeResult?.waypoints ?: emptyList(),
                routeColor = selectedRouteOption?.color ?: DrivingColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ====
            // 🚗🚶🚲🚌 Mode Selector Tabs
            // ====
            ModeTabRow(
                allRoutes = allRoutes,
                selectedMode = selectedMode,
                onModeSelected = { selectedMode = it },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ====
            // 📋 Route Details + Turn-by-Turn
            // ====
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Weather warning if impact is significant
                if (weather != null && weatherImpact < 0.8) {
                    item {
                        WeatherWarningCard(weather = weather!!, impact = weatherImpact)
                    }
                }

                // Selected route detail card
                item {
                    selectedRouteOption?.let { option ->
                        RouteDetailCard(
                            option = option,
                            weatherImpact = weatherImpact
                        )
                    }
                }

                // Route comparison summary
                item {
                    RouteComparisonCard(allRoutes = allRoutes, selectedMode = selectedMode)
                }

                // Turn-by-turn toggle
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTurnByTurn = !showTurnByTurn }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (showTurnByTurn) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showTurnByTurn) "Hide Directions" else "Show Directions (${selectedRouteOption?.routeResult?.waypoints?.size ?: 0} steps)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Turn-by-turn directions list
                if (showTurnByTurn) {
                    val waypoints = selectedRouteOption?.routeResult?.waypoints ?: emptyList()
                    items(waypoints) { waypoint ->
                        TurnByTurnItem(waypoint = waypoint)
                    }
                    if (waypoints.isEmpty()) {
                        item {
                            Text(
                                text = "No directions available",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // Bottom spacer for start button
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }

        // ====
        // 🟢 Floating Start Navigation Button
        // ====
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.BottomCenter
        ) {
            val canStart = selectedRouteOption?.routeResult != null && selectedRouteOption?.isLoading == false
            Button(
                onClick = {
                    selectedRouteOption?.let { onStartNavigation(it.mode) }
                },
                enabled = canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .height(56.dp)
                    .shadow(8.dp, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedRouteOption?.color ?: ElectricBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (selectedRouteOption?.isLoading == true) "Calculating..."
                    else "Start ${selectedRouteOption?.label ?: "Navigation"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ====
// 📍 Origin → Destination Header
// ====

@Composable
private fun OriginDestinationHeader(
    originName: String,
    destinationName: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dots + line connector
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue)
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Coral)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = originName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = destinationName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ====
// 🗺️ Route Map Preview with Polyline
// ====

@Composable
private fun RouteMapPreview(
    currentLat: Double,
    currentLon: Double,
    destinationLat: Double,
    destinationLon: Double,
    waypoints: List<NavigationWaypoint>,
    routeColor: Color,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(13.0)

                val centerLat = (currentLat + destinationLat) / 2.0
                val centerLon = (currentLon + destinationLon) / 2.0
                controller.setCenter(GeoPoint(centerLat, centerLon))
            }
        },
        update = { mapView ->
            mapView.overlays.clear()

            // Origin marker (blue)
            val originMarker = Marker(mapView).apply {
                position = GeoPoint(currentLat, currentLon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Your Location"
            }
            mapView.overlays.add(originMarker)

            // Destination marker (red)
            val destMarker = Marker(mapView).apply {
                position = GeoPoint(destinationLat, destinationLon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Destination"
            }
            mapView.overlays.add(destMarker)

            // Route polyline from waypoints
            if (waypoints.isNotEmpty()) {
                val polyline = Polyline().apply {
                    outlinePaint.color = android.graphics.Color.argb(
                        255,
                        (routeColor.red * 255).toInt(),
                        (routeColor.green * 255).toInt(),
                        (routeColor.blue * 255).toInt()
                    )
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.isAntiAlias = true
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND

                    val points = mutableListOf<GeoPoint>()
                    points.add(GeoPoint(currentLat, currentLon))
                    waypoints.forEach { wp ->
                        points.add(GeoPoint(wp.lat, wp.lon))
                    }
                    points.add(GeoPoint(destinationLat, destinationLon))
                    setPoints(points)
                }
                mapView.overlays.add(polyline)
            }

            // Fit bounds to show entire route
            try {
                val allLats = mutableListOf(currentLat, destinationLat)
                val allLongs = mutableListOf(currentLon, destinationLon)
                waypoints.forEach { allLats.add(it.lat); allLongs.add(it.lon) }

                val north = allLats.max() + 0.005
                val south = allLats.min() - 0.005
                val east = allLongs.max() + 0.005
                val west = allLongs.min() - 0.005

                mapView.zoomToBoundingBox(
                    BoundingBox(north, east, south, west),
                    true, 60
                )
            } catch (_: Exception) {
                mapView.controller.setCenter(
                    GeoPoint(
                        (currentLat + destinationLat) / 2.0,
                        (currentLon + destinationLon) / 2.0
                    )
                )
                mapView.controller.setZoom(13.0)
            }

            mapView.invalidate()
        },
        modifier = modifier
    )
}

// ====
// 🚗🚶🚲🚌 Mode Tab Row
// ====

@Composable
private fun ModeTabRow(
    allRoutes: List<RouteOption>,
    selectedMode: TransportMode,
    onModeSelected: (TransportMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        allRoutes.forEach { option ->
            val isSelected = option.mode == selectedMode
            val bgColor = if (isSelected) option.color else MaterialTheme.colorScheme.surfaceVariant
            val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

            Card(
                onClick = { onModeSelected(option.mode) },
                modifier = Modifier
                    .weight(1f)
                    .shadow(if (isSelected) 4.dp else 0.dp, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = bgColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (option.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = contentColor
                        )
                    } else {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (!option.isLoading && option.routeResult != null) {
                        Text(
                            text = formatDuration(option.routeResult.totalTime),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

// ====
// 📋 Route Detail Card (selected mode)
// ====

@Composable
private fun RouteDetailCard(
    option: RouteOption,
    weatherImpact: Double
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (option.isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = option.color
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Calculating ${option.label.lowercase()} route...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Card
            }

            if (option.error != null || option.routeResult == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = option.error ?: "Route not available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorRed
                    )
                }
                return@Card
            }

            val route = option.routeResult

            // Main stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time
                Column {
                    Text(
                        text = formatDuration(route.totalTime),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = option.color
                    )
                    if (route.trafficDelay > 1.0) {
                        Text(
                            text = "+${formatDuration(route.trafficDelay)} traffic",
                            style = MaterialTheme.typography.labelSmall,
                            color = Coral,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Distance
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatDistance(route.totalDistance),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "distance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // ETA
                Column(horizontalAlignment = Alignment.End) {
                    val eta = calculateETA(route.totalTime)
                    Text(
                        text = eta,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "arrival",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Detail chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // CO2 chip
                DetailChip(
                    icon = Icons.Filled.Eco,
                    label = if (option.co2Grams < 1.0) "0g CO₂"
                    else "${formatCO2(option.co2Grams)} CO₂",
                    color = if (option.co2Grams < 1.0) SuccessGreen else Amber,
                    modifier = Modifier.weight(1f)
                )

                // Weather impact chip
                if (weatherImpact < 0.95) {
                    val extraMinutes = route.totalTime * ((1.0 / weatherImpact) - 1.0)
                    DetailChip(
                        icon = Icons.Filled.Cloud,
                        label = "+${formatDuration(extraMinutes)} weather",
                        color = WarningYellow,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Steps count for walking
                if (option.mode == TransportMode.WALKING) {
                    val steps = (route.totalDistance * 1312).toInt() // ~1312 steps/km
                    DetailChip(
                        icon = Icons.Filled.FitnessCenter,
                        label = "${formatNumber(steps)} steps",
                        color = WalkingColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Calories for walking/cycling
                if (option.mode == TransportMode.WALKING || option.mode == TransportMode.CYCLING) {
                    val calPerKm = if (option.mode == TransportMode.WALKING) 65.0 else 35.0
                    val calories = (route.totalDistance * calPerKm).toInt()
                    DetailChip(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = "$calories cal",
                        color = Coral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ====
// 📊 Route Comparison Card
// ====

@Composable
private fun RouteComparisonCard(
    allRoutes: List<RouteOption>,
    selectedMode: TransportMode
) {
    val availableRoutes = allRoutes.filter { it.routeResult != null && !it.isLoading }
    if (availableRoutes.size < 2) return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Compare Routes",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Find fastest and greenest
            val fastest = availableRoutes.minByOrNull { it.routeResult!!.totalTime }
            val greenest = availableRoutes.minByOrNull { it.co2Grams }
            val shortest = availableRoutes.minByOrNull { it.routeResult!!.totalDistance }

            availableRoutes.forEach { option ->
                val isSelected = option.mode == selectedMode
                val route = option.routeResult!!

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = option.color,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.width(50.dp)
                    )
                    Text(
                        text = formatDuration(route.totalTime),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(55.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatDistance(route.totalDistance),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(60.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))

                    // Badges
                    if (option == fastest) {
                        ComparisonBadge(text = "Fastest", color = ElectricBlue)
                    }
                    if (option == greenest && option.co2Grams <= 0.0) {
                        ComparisonBadge(text = "Greenest", color = SuccessGreen)
                    }
                    if (option == shortest && option != fastest) {
                        ComparisonBadge(text = "Shortest", color = Teal)
                    }
                }
            }
        }
    }
}

// ====
// ⚠️ Weather Warning Card
// ====

@Composable
private fun WeatherWarningCard(weather: WeatherCondition, impact: Double) {
    val warningText = when {
        weather.condition == WeatherType.SNOW -> "Snow expected — roads may be slippery"
        weather.condition == WeatherType.HEAVY_RAIN -> "Heavy rain — reduced visibility, allow extra time"
        weather.condition == WeatherType.STORM -> "Storm warning — consider delaying your trip"
        weather.condition == WeatherType.FOG -> "Foggy conditions — drive carefully"
        weather.condition == WeatherType.RAIN -> "Rain expected — add extra time"
        weather.roadSurfaceCondition == RoadCondition.ICY -> "Icy roads — extreme caution advised"
        weather.windSpeed > 50 -> "High winds — be cautious on exposed roads"
        else -> "Weather may affect your travel time"
    }

    val warningColor = when {
        impact < 0.4 -> ErrorRed
        impact < 0.6 -> Coral
        else -> WarningYellow
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = warningColor.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = warningColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weather Alert",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = warningColor
                )
                Text(
                    text = warningText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ====
// 🔄 Turn-by-Turn Direction Item
// ====

@Composable
private fun TurnByTurnItem(waypoint: NavigationWaypoint) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Turn icon
        val turnIcon = when {
            waypoint.turnType.contains("left", ignoreCase = true) -> Icons.Filled.TurnLeft
            waypoint.turnType.contains("right", ignoreCase = true) -> Icons.Filled.TurnRight
            waypoint.turnType.contains("arrive", ignoreCase = true) -> Icons.Filled.Flag
            waypoint.turnType.contains("depart", ignoreCase = true) -> Icons.Filled.MyLocation
            waypoint.turnType.contains("roundabout", ignoreCase = true) -> Icons.AutoMirrored.Filled.RotateRight
            waypoint.turnType.contains("merge", ignoreCase = true) -> Icons.AutoMirrored.Filled.MergeType
            waypoint.turnType.contains("ramp", ignoreCase = true) -> Icons.Filled.RampRight
            else -> Icons.Filled.Straighten
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = turnIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = waypoint.instruction.ifEmpty { "Continue" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (waypoint.streetName.isNotEmpty()) {
                Text(
                    text = waypoint.streetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (waypoint.distance > 0.0) {
            Text(
                text = formatDistance(waypoint.distance),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ====
// 🏷️ Detail Chip
// ====

@Composable
private fun DetailChip(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ====
// 🏷️ Comparison Badge
// ====

@Composable
private fun ComparisonBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.15f),
        modifier = Modifier.padding(start = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 10.sp
        )
    }
}

// ====
// 🛠️ Formatting Utilities
// ====

private fun formatDuration(minutes: Double): String {
    return when {
        minutes < 1.0 -> "<1 min"
        minutes < 60.0 -> "${minutes.toInt()} min"
        else -> {
            val hours = (minutes / 60).toInt()
            val mins = (minutes % 60).toInt()
            if (mins == 0) "${hours}h" else "${hours}h ${mins}m"
        }
    }
}

private fun formatDistance(km: Double): String {
    return when {
        km < 0.01 -> "${(km * 1000).toInt()} m"
        km < 1.0 -> "${(km * 1000).toInt()} m"
        km < 10.0 -> "${"%.1f".format(km)} km"
        else -> "${km.toInt()} km"
    }
}

private fun formatCO2(grams: Double): String {
    return when {
        grams < 1000 -> "${grams.toInt()}g"
        else -> "${"%.1f".format(grams / 1000)}kg"
    }
}

private fun formatNumber(n: Int): String {
    return when {
        n < 1000 -> "$n"
        else -> "${"%.1f".format(n / 1000.0)}k"
    }
}

private fun calculateETA(minutesFromNow: Double): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MINUTE, minutesFromNow.toInt())
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    return sdf.format(cal.time)
}