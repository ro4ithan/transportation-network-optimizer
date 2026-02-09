@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import android.view.ViewGroup
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.network.TransitlandService
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.*

@Composable
fun TransitScreen(viewModel: MainViewModel) {
    val nearbyStops by viewModel.nearbyStops.collectAsState()
    val transitRoutes by viewModel.transitRoutes.collectAsState()
    val transitCoverage by viewModel.transitCoverage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedStop by remember { mutableStateOf<GTFSStop?>(null) }
    var stopDepartures by remember { mutableStateOf<List<GTFSStopTime>>(emptyList()) }
    var isDeparturesLoading by remember { mutableStateOf(false) }
    var operators by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var isOperatorsLoading by remember { mutableStateOf(false) }
    var favoriteStopIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isMapExpanded by remember { mutableStateOf(false) }
    var selectedRouteTypeFilter by remember { mutableStateOf<Int?>(null) }

    val scope = rememberCoroutineScope()

    // Auto-load transit data
    LaunchedEffect(currentLat, currentLon) {
        viewModel.loadTransitData()
    }

    // Load operators once
    LaunchedEffect(Unit) {
        isOperatorsLoading = true
        try {
            operators = TransitlandService.getOperators(currentLat, currentLon)
        } catch (_: Exception) {
            operators = emptyList()
        }
        isOperatorsLoading = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // ====
            // 🗺️ Transit Map Section
            // ====
            item {
                TransitMapSection(
                    currentLat = currentLat,
                    currentLon = currentLon,
                    stops = nearbyStops,
                    isExpanded = isMapExpanded,
                    onToggleExpand = { isMapExpanded = !isMapExpanded },
                    onStopTap = { stop ->
                        selectedStop = stop
                        isDeparturesLoading = true
                        scope.launch {
                            try {
                                stopDepartures = TransitlandService.getStopDepartures(stop.stopId)
                            } catch (_: Exception) {
                                stopDepartures = emptyList()
                            }
                            isDeparturesLoading = false
                        }
                    }
                )
            }

            // ====
            // 📊 Quick Stats Bar
            // ====
            item {
                TransitQuickStatsBar(
                    stopsCount = nearbyStops.size,
                    routesCount = transitRoutes.size,
                    coverage = transitCoverage,
                    isLoading = isLoading
                )
            }

            // ====
            // 📑 Tab Row: Stops | Routes | Operators | Coverage
            // ====
            item {
                TransitTabRow(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
            }

            // ====
            // Tab Content
            // ====
            when (selectedTab) {
                0 -> {
                    // Nearby Stops Tab
                    if (nearbyStops.isEmpty() && !isLoading) {
                        item { EmptyTransitCard(type = "stops") }
                    } else {
                        // Favorite stops first
                        val sortedStops = nearbyStops.sortedWith(
                            compareByDescending<GTFSStop> { favoriteStopIds.contains(it.stopId) }
                                .thenBy { haversineDistance(currentLat, currentLon, it.latitude, it.longitude) }
                        )
                        items(sortedStops) { stop ->
                            StopCard(
                                stop = stop,
                                currentLat = currentLat,
                                currentLon = currentLon,
                                isFavorite = favoriteStopIds.contains(stop.stopId),
                                isSelected = selectedStop?.stopId == stop.stopId,
                                onToggleFavorite = {
                                    favoriteStopIds = if (favoriteStopIds.contains(stop.stopId)) {
                                        favoriteStopIds - stop.stopId
                                    } else {
                                        favoriteStopIds + stop.stopId
                                    }
                                },
                                onClick = {
                                    selectedStop = stop
                                    isDeparturesLoading = true
                                    scope.launch {
                                        try {
                                            stopDepartures = TransitlandService.getStopDepartures(stop.stopId)
                                        } catch (_: Exception) {
                                            stopDepartures = emptyList()
                                        }
                                        isDeparturesLoading = false
                                    }
                                }
                            )
                        }
                    }
                }
                1 -> {
                    // Routes Tab with type filter
                    item {
                        RouteTypeFilterRow(
                            routes = transitRoutes,
                            selectedType = selectedRouteTypeFilter,
                            onTypeSelected = { selectedRouteTypeFilter = it }
                        )
                    }
                    val filteredRoutes = if (selectedRouteTypeFilter != null) {
                        transitRoutes.filter { it.routeType == selectedRouteTypeFilter }
                    } else {
                        transitRoutes
                    }
                    if (filteredRoutes.isEmpty() && !isLoading) {
                        item { EmptyTransitCard(type = "routes") }
                    } else {
                        items(filteredRoutes) { route ->
                            RouteCard(route = route)
                        }
                    }
                }
                2 -> {
                    // Operators Tab
                    if (operators.isEmpty() && !isOperatorsLoading) {
                        item { EmptyTransitCard(type = "operators") }
                    } else if (isOperatorsLoading) {
                        item { LoadingCard(label = "Loading transit agencies...") }
                    } else {
                        items(operators) { operator ->
                            OperatorCard(operator = operator)
                        }
                    }
                }
                3 -> {
                    // Coverage Analysis Tab
                    item {
                        CoverageAnalysisSection(
                            coverage = transitCoverage,
                            stops = nearbyStops,
                            routes = transitRoutes,
                            isLoading = isLoading
                        )
                    }
                }
            }
        }

        // ====
        // 🔄 Refresh FAB
        // ====
        FloatingActionButton(
            onClick = {
                viewModel.loadTransitData()
                scope.launch {
                    isOperatorsLoading = true
                    try {
                        operators = TransitlandService.getOperators(currentLat, currentLon)
                    } catch (_: Exception) { }
                    isOperatorsLoading = false
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 88.dp),
            containerColor = Teal,
            contentColor = Color.White
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh transit")
            }
        }

        // ====
        // 📋 Stop Detail Bottom Sheet
        // ====
        if (selectedStop != null) {
            StopDetailSheet(
                stop = selectedStop!!,
                currentLat = currentLat,
                currentLon = currentLon,
                departures = stopDepartures,
                isDeparturesLoading = isDeparturesLoading,
                isFavorite = favoriteStopIds.contains(selectedStop!!.stopId),
                onToggleFavorite = {
                    val id = selectedStop!!.stopId
                    favoriteStopIds = if (favoriteStopIds.contains(id)) {
                        favoriteStopIds - id
                    } else {
                        favoriteStopIds + id
                    }
                },
                onDismiss = { selectedStop = null }
            )
        }
    }
}

// ====================================================================
// 🗺️ TRANSIT MAP SECTION
// ====================================================================

@Composable
private fun TransitMapSection(
    currentLat: Double,
    currentLon: Double,
    stops: List<GTFSStop>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onStopTap: (GTFSStop) -> Unit
) {
    val mapHeight by animateDpAsState(
        targetValue = if (isExpanded) 400.dp else 240.dp,
        animationSpec = tween(300),
        label = "mapHeight"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(mapHeight)
    ) {
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(15.0)
                    controller.setCenter(GeoPoint(currentLat, currentLon))

                    // Current location marker
                    val locationMarker = Marker(this)
                    locationMarker.position = GeoPoint(currentLat, currentLon)
                    locationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    locationMarker.title = "Your Location"
                    locationMarker.snippet = "Current GPS position"
                    overlays.add(locationMarker)

                    // Walking radius circle (500m)
                    val walkCircle = Polygon(this)
                    walkCircle.points = Polygon.pointsAsCircle(
                        GeoPoint(currentLat, currentLon), 500.0
                    )
                    walkCircle.fillPaint.color = android.graphics.Color.argb(25, 0, 191, 165)
                    walkCircle.outlinePaint.color = android.graphics.Color.argb(80, 0, 191, 165)
                    walkCircle.outlinePaint.strokeWidth = 2f
                    walkCircle.title = "5 min walk"
                    overlays.add(walkCircle)

                    // Stop markers
                    stops.forEach { stop ->
                        val stopMarker = Marker(this)
                        stopMarker.position = GeoPoint(stop.latitude, stop.longitude)
                        stopMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        stopMarker.title = stop.stopName
                        stopMarker.snippet = "ID: ${stop.stopId} • ${locationTypeLabel(stop.locationType)}"
                        stopMarker.setOnMarkerClickListener { _, _ ->
                            onStopTap(stop)
                            true
                        }
                        overlays.add(stopMarker)
                    }

                    invalidate()
                }
            },
            update = { mapView ->
                mapView.controller.setCenter(GeoPoint(currentLat, currentLon))
                mapView.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top gradient overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Title overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopStart),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Transit",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "Nearby stops & routes",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            IconButton(
                onClick = onToggleExpand,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.3f)
                )
            ) {
                Icon(
                    if (isExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = "Toggle map size",
                    tint = Color.White
                )
            }
        }

        // Stop count badge
        if (stops.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.NearMe,
                        contentDescription = null,
                        tint = Teal,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "${stops.size} stops nearby",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Walking radius badge
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = Teal.copy(alpha = 0.9f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "500m radius",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

// ====================================================================
// 📊 QUICK STATS BAR
// ====================================================================

@Composable
private fun TransitQuickStatsBar(
    stopsCount: Int,
    routesCount: Int,
    coverage: Map<String, Any>,
    isLoading: Boolean
) {
    val coverageScore = coverage["coverageScore"]?.toString() ?: "—"
    val scoreColor = when (coverageScore) {
        "Excellent" -> SuccessGreen
        "Good" -> Color(0xFF8BC34A)
        "Moderate" -> Amber
        "Limited" -> Color(0xFFFF9800)
        "Poor" -> ErrorRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Teal.copy(alpha = 0.08f),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickStatItem(
                icon = Icons.Default.LocationOn,
                value = "$stopsCount",
                label = "Stops",
                color = Teal
            )
            VerticalDividerSmall()
            QuickStatItem(
                icon = Icons.Default.Route,
                value = "$routesCount",
                label = "Routes",
                color = ElectricBlue
            )
            VerticalDividerSmall()
            QuickStatItem(
                icon = Icons.Default.Assessment,
                value = coverageScore,
                label = "Coverage",
                color = scoreColor
            )
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Teal
                )
            }
        }
    }
}

@Composable
private fun QuickStatItem(
    icon: ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = color
        )
        Text(
            label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VerticalDividerSmall() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    )
}

// ====================================================================
// 📑 TAB ROW
// ====================================================================

@Composable
private fun TransitTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("Stops", "Routes", "Operators", "Coverage")
    TabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = Teal
    ) {
        tabs.forEachIndexed { tabIndex, title ->
            Tab(
                selected = selectedTab == tabIndex,
                onClick = { onTabSelected(tabIndex) },
                text = {
                    Text(
                        title,
                        fontWeight = if (selectedTab == tabIndex) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp
                    )
                },
                icon = {
                    Icon(
                        when (tabIndex) {
                            0 -> Icons.Outlined.LocationOn
                            1 -> Icons.Outlined.Route
                            2 -> Icons.Outlined.Business
                            else -> Icons.Outlined.Assessment
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

// ====================================================================
// 🚏 STOP CARD
// ====================================================================

@Composable
private fun StopCard(
    stop: GTFSStop,
    currentLat: Double,
    currentLon: Double,
    isFavorite: Boolean,
    isSelected: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val distance = haversineDistance(currentLat, currentLon, stop.latitude, stop.longitude)
    val walkMinutes = (distance / 0.08).toInt() // ~5 km/h walking speed
    val distColor = distanceColor(distance)
    val borderColor = if (isSelected) Teal else Color.Transparent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                Teal.copy(alpha = 0.06f)
            else
                MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, Teal.copy(alpha = 0.4f)) else null,
        elevation = CardDefaults.cardElevation(if (isSelected) 4.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stop type icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(stopTypeColor(stop.locationType).copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    stopTypeIcon(stop.locationType),
                    contentDescription = null,
                    tint = stopTypeColor(stop.locationType),
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        stop.stopName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isFavorite) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = Amber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        locationTypeLabel(stop.locationType),
                        fontSize = 11.sp,
                        color = stopTypeColor(stop.locationType),
                        fontWeight = FontWeight.Medium
                    )
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "ID: ${stop.stopId}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Distance & walk time
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = distColor.copy(alpha = 0.1f)
                ) {
                    Text(
                        if (distance < 1.0) "${"%.0f".format(distance * 1000)}m"
                        else "${"%.1f".format(distance)}km",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = distColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "~${walkMinutes} min walk",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Favorite toggle
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Toggle favorite",
                    tint = if (isFavorite) Amber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ====================================================================
// 🚌 ROUTE CARD
// ====================================================================

@Composable
private fun RouteCard(route: GTFSRoute) {
    val routeColor = try {
        Color("#${route.routeColor}".toColorInt())
    } catch (_: Exception) {
        ElectricBlue
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Route badge
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(routeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    route.routeShortName.take(4),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (route.routeShortName.length > 3) 11.sp else 15.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    route.routeLongName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        routeTypeIcon(route.routeType),
                        contentDescription = null,
                        tint = routeTypeColor(route.routeType),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        getRouteTypeLabel(route.routeType),
                        fontSize = 11.sp,
                        color = routeTypeColor(route.routeType),
                        fontWeight = FontWeight.Medium
                    )
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "ID: ${route.routeId}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Route type chip
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = routeTypeColor(route.routeType).copy(alpha = 0.1f)
            ) {
                Text(
                    getRouteTypeLabel(route.routeType),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = routeTypeColor(route.routeType)
                )
            }
        }
    }
}

// ====================================================================
// 🏢 OPERATOR CARD
// ====================================================================

@Composable
private fun OperatorCard(operator: Map<String, String>) {
    val name = operator["name"] ?: "Unknown"
    val shortName = operator["shortName"] ?: ""
    val website = operator["website"] ?: ""
    val feedCount = operator["feedCount"] ?: "0"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(TransitColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Business,
                    contentDescription = null,
                    tint = TransitColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (shortName.isNotEmpty()) {
                    Text(
                        shortName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (feedCount != "0") {
                        Text(
                            "$feedCount feed${if (feedCount != "1") "s" else ""}",
                            fontSize = 11.sp,
                            color = Teal,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (website.isNotEmpty()) {
                        Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Has website",
                            fontSize = 11.sp,
                            color = ElectricBlue
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// 🔍 ROUTE TYPE FILTER ROW
// ====================================================================

@Composable
private fun RouteTypeFilterRow(
    routes: List<GTFSRoute>,
    selectedType: Int?,
    onTypeSelected: (Int?) -> Unit
) {
    val routeTypes = routes.map { it.routeType }.distinct().sorted()

    if (routeTypes.size <= 1) return

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedType == null,
                onClick = { onTypeSelected(null) },
                label = { Text("All (${routes.size})", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Teal,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
            )
        }
        items(routeTypes) { type ->
            val count = routes.count { it.routeType == type }
            FilterChip(
                selected = selectedType == type,
                onClick = { onTypeSelected(if (selectedType == type) null else type) },
                label = { Text("${getRouteTypeLabel(type)} ($count)", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(routeTypeIcon(type), contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = routeTypeColor(type),
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
            )
        }
    }
}

// ====================================================================
// 📊 COVERAGE ANALYSIS SECTION
// ====================================================================

@Composable
private fun CoverageAnalysisSection(
    coverage: Map<String, Any>,
    stops: List<GTFSStop>,
    routes: List<GTFSRoute>,
    isLoading: Boolean
) {
    if (coverage.isEmpty() && !isLoading) {
        EmptyTransitCard(type = "coverage")
        return
    }

    Column(modifier = Modifier.padding(16.dp)) {
        // Coverage Score Card
        val coverageScore = coverage["coverageScore"]?.toString() ?: "—"
        val scoreColor = when (coverageScore) {
            "Excellent" -> SuccessGreen
            "Good" -> Color(0xFF8BC34A)
            "Moderate" -> Amber
            "Limited" -> Color(0xFFFF9800)
            "Poor" -> ErrorRed
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = scoreColor.copy(alpha = 0.08f)),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Transit Coverage Score",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    coverageScore,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = scoreColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${stops.size} stops • ${routes.size} routes within range",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Route type breakdown
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Route Type Breakdown",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Horizontal bar
                if (routes.isNotEmpty()) {
                    val grouped = routes.groupBy { it.routeType }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        val total = routes.size.toFloat()
                        grouped.entries.sortedByDescending { it.value.size }.forEach { (type, typeRoutes) ->
                            Box(
                                modifier = Modifier
                                    .weight(typeRoutes.size / total)
                                    .fillMaxHeight()
                                    .background(routeTypeColor(type))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Legend
                    grouped.entries.sortedByDescending { it.value.size }.forEach { (type, typeRoutes) ->
                        val pct = typeRoutes.size.toFloat() / routes.size * 100
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(routeTypeColor(type))
                            )
                            Icon(
                                routeTypeIcon(type),
                                contentDescription = null,
                                tint = routeTypeColor(type),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                getRouteTypeLabel(type),
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${typeRoutes.size} (${"%.0f".format(pct)}%)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Coverage details from API
        val detailKeys = coverage.keys.filter { it != "stops" && it != "routes" && it != "coverageScore" }
        if (detailKeys.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Coverage Details",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    detailKeys.forEach { key ->
                        val label = key.replaceFirstChar { it.uppercase() }
                            .replace(Regex("([A-Z])"), " \$1").trim()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                label,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                coverage[key].toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Stop distance distribution
        if (stops.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            StopDistanceDistributionCard(
                stops = stops,
                currentLat = coverage["lat"] as? Double ?: 0.0,
                currentLon = coverage["lon"] as? Double ?: 0.0
            )
        }
    }
}

@Composable
private fun StopDistanceDistributionCard(
    stops: List<GTFSStop>,
    currentLat: Double,
    currentLon: Double
) {
    // If we don't have valid coordinates from coverage, skip
    if (currentLat == 0.0 && currentLon == 0.0 && stops.isEmpty()) return

    val within200m = stops.count { haversineDistance(currentLat, currentLon, it.latitude, it.longitude) < 0.2 }
    val within500m = stops.count { haversineDistance(currentLat, currentLon, it.latitude, it.longitude) < 0.5 }
    val within1km = stops.count { haversineDistance(currentLat, currentLon, it.latitude, it.longitude) < 1.0 }
    val beyond1km = stops.size - within1km

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Stop Distance Distribution",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            DistanceRow("< 200m (2 min walk)", within200m, SuccessGreen)
            DistanceRow("< 500m (5 min walk)", within500m, Color(0xFF8BC34A))
            DistanceRow("< 1 km (12 min walk)", within1km, Amber)
            DistanceRow("> 1 km", beyond1km, ErrorRed)
        }
    }
}

@Composable
private fun DistanceRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            label,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "$count stop${if (count != 1) "s" else ""}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

// ====================================================================
// 📋 STOP DETAIL BOTTOM SHEET
// ====================================================================

@Composable
private fun StopDetailSheet(
    stop: GTFSStop,
    currentLat: Double,
    currentLon: Double,
    departures: List<GTFSStopTime>,
    isDeparturesLoading: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
) {
    val distance = haversineDistance(currentLat, currentLon, stop.latitude, stop.longitude)
    val walkMinutes = (distance / 0.08).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable { onDismiss() }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .clickable(enabled = false) { },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // Handle bar
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(stopTypeColor(stop.locationType).copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            stopTypeIcon(stop.locationType),
                            contentDescription = null,
                            tint = stopTypeColor(stop.locationType),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stop.stopName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${locationTypeLabel(stop.locationType)} • ${
                                if (distance < 1.0) "${"%.0f".format(distance * 1000)}m"
                                else "${"%.1f".format(distance)}km"
                            } • ~${walkMinutes} min walk",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (isFavorite) Amber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                // Coordinates
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DetailChip(
                        label = "Latitude",
                        value = "${"%.5f".format(stop.latitude)}",
                        color = Teal,
                        modifier = Modifier.weight(1f)
                    )
                    DetailChip(
                        label = "Longitude",
                        value = "${"%.5f".format(stop.longitude)}",
                        color = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Departures section
                Text(
                    "Upcoming Departures",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (isDeparturesLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Teal
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Loading departures...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (departures.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "No departure data available",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    departures.take(6).forEach { departure ->
                        DepartureRow(departure = departure)
                    }
                    if (departures.size > 6) {
                        Text(
                            "+${departures.size - 6} more departures",
                            fontSize = 12.sp,
                            color = Teal,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Close button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DetailChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = color
            )
        }
    }
}

@Composable
private fun DepartureRow(departure: GTFSStopTime) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Default.Schedule,
            contentDescription = null,
            tint = Teal,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Trip: ${departure.tripId}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Stop #${departure.stopSequence}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Teal.copy(alpha = 0.1f)
        ) {
            Text(
                departure.departureTime,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Teal
            )
        }
    }
}

// ====================================================================
// 📭 EMPTY & LOADING CARDS
// ====================================================================

@Composable
private fun EmptyTransitCard(type: String) {
    val (icon, title, subtitle) = when (type) {
        "stops" -> Triple(Icons.Default.LocationOn, "No stops found", "No transit stops found near your location")
        "routes" -> Triple(Icons.Default.Route, "No routes found", "No transit routes found in your area")
        "operators" -> Triple(Icons.Default.Business, "No operators found", "No transit agencies found nearby")
        "coverage" -> Triple(Icons.Default.Assessment, "No coverage data", "Load transit data to see coverage analysis")
        else -> Triple(Icons.Default.Info, "No data", "No data available")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoadingCard(label: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = Teal
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                label,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ====================================================================
// 🎨 HELPER FUNCTIONS
// ====================================================================

private fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

private fun distanceColor(distanceKm: Double): Color {
    return when {
        distanceKm < 0.3 -> Color(0xFF4CAF50)
        distanceKm < 0.8 -> Color(0xFFFF9800)
        distanceKm < 1.5 -> Color(0xFFFF5722)
        else -> Color(0xFFF44336)
    }
}

private fun locationTypeLabel(type: Int): String {
    return when (type) {
        0 -> "Stop"
        1 -> "Station"
        2 -> "Entrance"
        3 -> "Generic Node"
        else -> "Other"
    }
}

private fun stopTypeIcon(type: Int): ImageVector {
    return when (type) {
        0 -> Icons.Default.DirectionsBus
        1 -> Icons.Default.Train
        2 -> Icons.Default.DoorFront
        else -> Icons.Default.LocationOn
    }
}

private fun stopTypeColor(type: Int): Color {
    return when (type) {
        0 -> Color(0xFF00897B)
        1 -> Color(0xFF5C6BC0)
        2 -> Color(0xFF8D6E63)
        else -> Color(0xFF78909C)
    }
}

private fun routeTypeIcon(routeType: Int): ImageVector {
    return when (routeType) {
        0 -> Icons.Default.Tram
        1 -> Icons.Default.Subway
        2 -> Icons.Default.Train
        3 -> Icons.Default.DirectionsBus
        4 -> Icons.Default.DirectionsBoat
        5 -> Icons.Default.Tram
        6 -> Icons.Default.Landscape
        7 -> Icons.Default.Tram
        11 -> Icons.Default.DirectionsBus
        12 -> Icons.Default.Train
        else -> Icons.Default.DirectionsTransit
    }
}

private fun routeTypeColor(routeType: Int): Color {
    return when (routeType) {
        0 -> Color(0xFFE91E63)   // Tram - pink
        1 -> Color(0xFF673AB7)   // Subway - deep purple
        2 -> Color(0xFF3F51B5)   // Rail - indigo
        3 -> Color(0xFF009688)   // Bus - teal
        4 -> Color(0xFF00BCD4)   // Ferry - cyan
        5 -> Color(0xFFFF5722)   // Cable Tram - deep orange
        6 -> Color(0xFF795548)   // Aerial Lift - brown
        7 -> Color(0xFFFF9800)   // Funicular - orange
        11 -> Color(0xFF4CAF50)  // Trolleybus - green
        12 -> Color(0xFF607D8B)  // Monorail - blue grey
        else -> Color(0xFF9E9E9E)
    }
}

private fun getRouteTypeLabel(routeType: Int): String {
    return when (routeType) {
        0 -> "Tram"
        1 -> "Subway"
        2 -> "Rail"
        3 -> "Bus"
        4 -> "Ferry"
        5 -> "Cable Tram"
        6 -> "Aerial Lift"
        7 -> "Funicular"
        11 -> "Trolleybus"
        12 -> "Monorail"
        else -> "Transit"
    }
}