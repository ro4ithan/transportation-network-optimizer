@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import android.view.ViewGroup
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

@Composable
fun TrafficScreen(viewModel: MainViewModel) {
    val trafficData by viewModel.trafficData.collectAsState()
    val trafficIncidents by viewModel.trafficIncidents.collectAsState()
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val weather by viewModel.weather.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showIncidentDetail by remember { mutableStateOf<Map<String, String>?>(null) }
    var isMapExpanded by remember { mutableStateOf(false) }

    // Auto-load traffic data on first composition
    LaunchedEffect(currentLat, currentLon) {
        viewModel.loadTrafficData()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // ====
            // 🗺️ Traffic Map Section
            // ====
            item {
                TrafficMapSection(
                    currentLat = currentLat,
                    currentLon = currentLon,
                    trafficData = trafficData,
                    incidents = trafficIncidents,
                    isExpanded = isMapExpanded,
                    onToggleExpand = { isMapExpanded = !isMapExpanded },
                    onIncidentTap = { showIncidentDetail = it }
                )
            }

            // ====
            // 🚦 Congestion Summary Bar
            // ====
            item {
                CongestionSummaryBar(
                    trafficData = trafficData,
                    isLoading = isLoading
                )
            }

            // ====
            // 📑 Tab Row: Overview | Incidents | Segments
            // ====
            item {
                TrafficTabRow(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
            }

            // ====
            // Tab Content
            // ====
            when (selectedTab) {
                0 -> {
                    // Overview Tab
                    item {
                        TrafficOverviewSection(
                            trafficData = trafficData,
                            weather = weather,
                            isLoading = isLoading
                        )
                    }
                    item {
                        TrafficPredictionCard(trafficData = trafficData)
                    }
                    item {
                        CongestionDistributionCard(trafficData = trafficData)
                    }
                }
                1 -> {
                    // Incidents Tab
                    if (trafficIncidents.isEmpty()) {
                        item {
                            EmptyIncidentsCard()
                        }
                    } else {
                        items(trafficIncidents) { incident ->
                            IncidentCard(
                                incident = incident,
                                onClick = { showIncidentDetail = incident }
                            )
                        }
                    }
                }
                2 -> {
                    // Segments Tab
                    if (trafficData.isEmpty()) {
                        item {
                            EmptySegmentsCard()
                        }
                    } else {
                        items(trafficData) { point ->
                            TrafficSegmentCard(point = point)
                        }
                    }
                }
            }
        }

        // ====
        // 🔄 Refresh FAB
        // ====
        FloatingActionButton(
            onClick = { viewModel.loadTrafficData() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 88.dp),
            containerColor = ElectricBlue,
            contentColor = Color.White
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh traffic")
            }
        }

        // ====
        // 📋 Incident Detail Bottom Sheet
        // ====
        if (showIncidentDetail != null) {
            IncidentDetailSheet(
                incident = showIncidentDetail!!,
                onDismiss = { showIncidentDetail = null }
            )
        }
    }
}

// ====================================================================
// 🗺️ TRAFFIC MAP SECTION
// ====================================================================

@Composable
private fun TrafficMapSection(
    currentLat: Double,
    currentLon: Double,
    trafficData: List<TrafficDataPoint>,
    incidents: List<Map<String, String>>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onIncidentTap: (Map<String, String>) -> Unit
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
        // OSMDroid Map
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(14.0)
                    controller.setCenter(GeoPoint(currentLat, currentLon))

                    // Current location marker
                    val locationMarker = Marker(this)
                    locationMarker.position = GeoPoint(currentLat, currentLon)
                    locationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    locationMarker.title = "Your Location"
                    locationMarker.snippet = "Current GPS position"
                    overlays.add(locationMarker)

                    // Traffic congestion circle overlay
                    if (trafficData.isNotEmpty()) {
                        val mapAvgSpeed = trafficData.map { dp -> dp.averageSpeed }.average()
                        val congestionColor = when {
                            mapAvgSpeed >= 50 -> android.graphics.Color.argb(60, 76, 175, 80)
                            mapAvgSpeed >= 35 -> android.graphics.Color.argb(60, 255, 193, 7)
                            mapAvgSpeed >= 20 -> android.graphics.Color.argb(60, 255, 152, 0)
                            else -> android.graphics.Color.argb(60, 244, 67, 54)
                        }
                        val circle = Polygon(this)
                        circle.points = Polygon.pointsAsCircle(
                            GeoPoint(currentLat, currentLon), 1500.0
                        )
                        circle.fillPaint.color = congestionColor
                        circle.outlinePaint.color = android.graphics.Color.argb(100, 100, 100, 100)
                        circle.outlinePaint.strokeWidth = 2f
                        circle.title = "Traffic Zone"
                        circle.snippet = "Avg speed: ${"%.0f".format(mapAvgSpeed)} km/h"
                        overlays.add(circle)
                    }

                    // Incident markers
                    incidents.forEach { incident ->
                        val incidentMarker = Marker(this)
                        val offsetLat = currentLat + (Math.random() - 0.5) * 0.02
                        val offsetLon = currentLon + (Math.random() - 0.5) * 0.02
                        incidentMarker.position = GeoPoint(offsetLat, offsetLon)
                        incidentMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        incidentMarker.title = incident["type"] ?: "Incident"
                        incidentMarker.snippet = incident["description"] ?: ""
                        incidentMarker.setOnMarkerClickListener { _, _ ->
                            onIncidentTap(incident)
                            true
                        }
                        overlays.add(incidentMarker)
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

        // Top gradient overlay for readability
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
                    "Traffic",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "Live conditions near you",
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

        // Live badge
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
                // Pulsing red dot
                val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                val alpha by infiniteTransition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(800),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulseAlpha"
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ErrorRed.copy(alpha = alpha))
                )
                Text("LIVE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // Incident count badge
        if (incidents.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = ErrorRed
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "${incidents.size} incident${if (incidents.size > 1) "s" else ""}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ====================================================================
// 🚦 CONGESTION SUMMARY BAR
// ====================================================================

@Composable
private fun CongestionSummaryBar(
    trafficData: List<TrafficDataPoint>,
    isLoading: Boolean
) {
    val avgSpeed = if (trafficData.isNotEmpty()) trafficData.map { dp -> dp.averageSpeed }.average() else 0.0
    val overallCongestion = speedToCongestionLevel(avgSpeed)
    val congestionColor = congestionToColor(overallCongestion)
    val congestionLabel = congestionToLabel(overallCongestion)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = congestionColor.copy(alpha = 0.1f),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(congestionColor)
                )
                Column {
                    Text(
                        congestionLabel,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = congestionColor
                    )
                    if (trafficData.isNotEmpty()) {
                        Text(
                            "Avg speed: ${"%.0f".format(avgSpeed)} km/h",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = congestionColor
                )
            } else {
                Icon(
                    congestionToIcon(overallCongestion),
                    contentDescription = null,
                    tint = congestionColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

// ====================================================================
// 📑 TAB ROW
// ====================================================================

@Composable
private fun TrafficTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("Overview", "Incidents", "Segments")
    TabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = ElectricBlue
    ) {
        tabs.forEachIndexed { tabIndex, title ->
            Tab(
                selected = selectedTab == tabIndex,
                onClick = { onTabSelected(tabIndex) },
                text = {
                    Text(
                        title,
                        fontWeight = if (selectedTab == tabIndex) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 14.sp
                    )
                },
                icon = {
                    Icon(
                        when (tabIndex) {
                            0 -> Icons.Outlined.Dashboard
                            1 -> Icons.Outlined.Warning
                            else -> Icons.Outlined.Route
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
// 📊 OVERVIEW SECTION
// ====================================================================

@Composable
private fun TrafficOverviewSection(
    trafficData: List<TrafficDataPoint>,
    weather: WeatherCondition?,
    isLoading: Boolean
) {
    if (trafficData.isEmpty() && !isLoading) {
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
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Traffic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "No traffic data available",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Pull to refresh or check your connection",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        return
    }

    Column(modifier = Modifier.padding(16.dp)) {
        // Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val avgSpeed = trafficData.map { dp -> dp.averageSpeed }.average()
            val avgVolume = trafficData.map { dp -> dp.volume.toDouble() }.average()
            val maxSpeed = trafficData.maxOfOrNull { dp -> dp.averageSpeed } ?: 0.0

            TrafficStatChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Speed,
                label = "Avg Speed",
                value = "${"%.0f".format(avgSpeed)} km/h",
                color = SuccessGreen
            )
            TrafficStatChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.DirectionsCar,
                label = "Volume",
                value = "${"%.0f".format(avgVolume)} veh/hr",
                color = Amber
            )
            TrafficStatChip(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                label = "Peak Speed",
                value = "${"%.0f".format(maxSpeed)} km/h",
                color = ElectricBlue
            )
        }

        // Weather impact card
        if (weather != null) {
            Spacer(modifier = Modifier.height(12.dp))
            WeatherImpactCard(weather = weather)
        }
    }
}

@Composable
private fun TrafficStatChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = color,
                textAlign = TextAlign.Center
            )
            Text(
                label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WeatherImpactCard(weather: WeatherCondition) {
    val impactText = when (weather.condition) {
        WeatherType.RAIN -> "Rain may slow traffic by ~15%"
        WeatherType.HEAVY_RAIN -> "Heavy rain — expect significant delays"
        WeatherType.SNOW, WeatherType.SNOWY -> "Snow conditions — drive carefully, expect delays"
        WeatherType.FOG -> "Low visibility — reduced speeds expected"
        WeatherType.STORM -> "Storm warning — avoid travel if possible"
        WeatherType.CLOUDY -> "Overcast — minimal traffic impact"
        WeatherType.CLEAR -> "Clear skies — no weather impact"
        WeatherType.WIND -> "Strong winds — use caution on exposed roads"
        WeatherType.HAIL -> "Hail warning — seek shelter, expect delays"
        WeatherType.SLEET -> "Sleet — slippery roads, reduce speed"
        WeatherType.DRIZZLE -> "Light drizzle — minor impact on traffic"
    }
    val impactColor = when (weather.condition) {
        WeatherType.CLEAR, WeatherType.CLOUDY -> SuccessGreen
        WeatherType.RAIN, WeatherType.FOG, WeatherType.DRIZZLE, WeatherType.WIND -> Amber
        WeatherType.HEAVY_RAIN, WeatherType.SNOW, WeatherType.STORM, WeatherType.HAIL, WeatherType.SLEET, WeatherType.SNOWY -> ErrorRed
    }
    val weatherIcon = when (weather.condition) {
        WeatherType.CLEAR -> Icons.Default.WbSunny
        WeatherType.CLOUDY -> Icons.Default.Cloud
        WeatherType.RAIN -> Icons.Default.Grain
        WeatherType.HEAVY_RAIN -> Icons.Default.Thunderstorm
        WeatherType.SNOW, WeatherType.SNOWY -> Icons.Default.AcUnit
        WeatherType.FOG -> Icons.Default.BlurOn
        WeatherType.STORM -> Icons.Default.Thunderstorm
        WeatherType.WIND -> Icons.Default.Air
        WeatherType.HAIL -> Icons.Default.Grain
        WeatherType.SLEET -> Icons.Default.Grain
        WeatherType.DRIZZLE -> Icons.Default.WaterDrop
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = impactColor.copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                weatherIcon,
                contentDescription = null,
                tint = impactColor,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Weather Impact",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    impactText,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${"%.0f".format(weather.temperature)}°",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = impactColor
            )
        }
    }
}

// ====================================================================
// 🔮 TRAFFIC PREDICTION CARD
// ====================================================================

@Composable
private fun TrafficPredictionCard(trafficData: List<TrafficDataPoint>) {
    if (trafficData.isEmpty()) return

    val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)

    // Simple prediction logic based on time of day
    val prediction = when (currentHour) {
        in 7..9 -> "Morning rush — traffic may ease by ${currentHour + 2}:00"
        in 16..18 -> "Evening rush — expect delays until ${currentHour + 2}:00"
        in 10..15 -> "Mid-day — traffic is relatively light"
        in 19..22 -> "Evening — traffic clearing up"
        else -> "Off-peak hours — roads are clear"
    }
    val isRushHour = currentHour in 7..9 || currentHour in 16..18
    val predictionIcon = if (isRushHour) {
        Icons.AutoMirrored.Filled.TrendingUp
    } else {
        Icons.AutoMirrored.Filled.TrendingDown
    }
    val predictionColor = if (isRushHour) Amber else SuccessGreen

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(predictionColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    predictionIcon,
                    contentDescription = null,
                    tint = predictionColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Traffic Prediction",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    prediction,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ====================================================================
// 📊 CONGESTION DISTRIBUTION CARD
// ====================================================================

@Composable
private fun CongestionDistributionCard(trafficData: List<TrafficDataPoint>) {
    if (trafficData.isEmpty()) return

    val congestionDist = trafficData
        .groupBy { dp -> dp.congestionLevel }
        .mapValues { entry -> entry.value.size }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Congestion Distribution",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Horizontal bar visualization
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                val total = trafficData.size.toFloat()
                CongestionLevel.entries.forEach { level ->
                    val count = congestionDist[level] ?: 0
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count / total)
                                .fillMaxHeight()
                                .background(congestionToColor(level))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Legend
            CongestionLevel.entries.forEach { level ->
                val count = congestionDist[level] ?: 0
                if (count > 0) {
                    val pct = count.toFloat() / trafficData.size * 100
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
                                .background(congestionToColor(level))
                        )
                        Text(
                            level.name.replace("_", " "),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "$count (${"%.0f".format(pct)}%)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// 🚨 INCIDENT CARDS
// ====================================================================

@Composable
private fun IncidentCard(
    incident: Map<String, String>,
    onClick: () -> Unit
) {
    val incidentInfo = parseIncidentInfo(incident)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onClick() },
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
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(incidentInfo.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    incidentInfo.icon,
                    contentDescription = null,
                    tint = incidentInfo.color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    incidentInfo.type.replace("_", " ").lowercase()
                        .replaceFirstChar { ch -> ch.uppercase() },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    incidentInfo.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (incidentInfo.from.isNotEmpty()) {
                    Text(
                        if (incidentInfo.to.isNotEmpty()) "${incidentInfo.from} → ${incidentInfo.to}" else incidentInfo.from,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (incidentInfo.delay > 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "+${incidentInfo.delay}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = incidentInfo.color
                    )
                    Text(
                        "min",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyIncidentsCard() {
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
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "No incidents reported",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Roads around you are clear",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ====================================================================
// 🛣️ TRAFFIC SEGMENT CARDS
// ====================================================================

@Composable
private fun TrafficSegmentCard(point: TrafficDataPoint) {
    val congestionColor = congestionToColor(point.congestionLevel)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Congestion indicator bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(congestionColor)
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(congestionColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    congestionToIcon(point.congestionLevel),
                    contentDescription = null,
                    tint = congestionColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    point.segmentName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        point.congestionLevel.name.replace("_", " "),
                        fontSize = 11.sp,
                        color = congestionColor,
                        fontWeight = FontWeight.Medium
                    )
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${point.volume} veh/hr",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${point.hour}:00",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "%.0f".format(point.averageSpeed),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = congestionColor
                )
                Text(
                    "km/h",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptySegmentsCard() {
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
                Icons.Default.Route,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "No segment data",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Traffic segment data will appear here",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ====================================================================
// 📋 INCIDENT DETAIL BOTTOM SHEET
// ====================================================================

@Composable
private fun IncidentDetailSheet(
    incident: Map<String, String>,
    onDismiss: () -> Unit
) {
    val incidentInfo = parseIncidentInfo(incident)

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
                            .background(incidentInfo.color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = incidentInfo.color,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        Text(
                            incidentInfo.type.replace("_", " ").lowercase()
                                .replaceFirstChar { ch -> ch.uppercase() },
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (incidentInfo.delay > 0) {
                            Text(
                                "Delay: +${incidentInfo.delay} minutes",
                                fontSize = 14.sp,
                                color = incidentInfo.color,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                // Description
                Text(
                    "Description",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    incidentInfo.description,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )

                // Location
                if (incidentInfo.from.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Location",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (incidentInfo.to.isNotEmpty()) "${incidentInfo.from} → ${incidentInfo.to}" else incidentInfo.from,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Severity
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SeverityChip(
                        label = "Severity",
                        value = when {
                            incidentInfo.severity >= 3 -> "High"
                            incidentInfo.severity >= 2 -> "Medium"
                            else -> "Low"
                        },
                        color = incidentInfo.color,
                        modifier = Modifier.weight(1f)
                    )
                    if (incidentInfo.delay > 0) {
                        SeverityChip(
                            label = "Delay",
                            value = "+${incidentInfo.delay} min",
                            color = incidentInfo.color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Close button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SeverityChip(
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
                fontSize = 16.sp,
                color = color
            )
        }
    }
}

// ====================================================================
// 🎨 HELPER FUNCTIONS & DATA CLASSES
// ====================================================================

private data class IncidentInfo(
    val type: String,
    val description: String,
    val from: String,
    val to: String,
    val delay: Int,
    val severity: Int,
    val color: Color,
    val icon: ImageVector
)

private fun parseIncidentInfo(incident: Map<String, String>): IncidentInfo {
    val type = incident["type"] ?: "UNKNOWN"
    val description = incident["description"] ?: "Unknown incident"
    val from = incident["from"] ?: ""
    val to = incident["to"] ?: ""
    val delay = incident["delay"]?.toIntOrNull() ?: 0
    val severity = incident["severity"]?.toIntOrNull() ?: 0

    val color = when {
        severity >= 3 || delay > 30 -> ErrorRed
        severity >= 2 || delay > 15 -> Amber
        else -> WarningYellow
    }
    val icon = when (type.uppercase()) {
        "CONSTRUCTION" -> Icons.Default.Construction
        "ROAD_CLOSURE", "ROAD CLOSURE" -> Icons.Default.Block
        "ACCIDENT" -> Icons.Default.CarCrash
        "WEATHER" -> Icons.Default.Thunderstorm
        else -> Icons.Default.Warning
    }

    return IncidentInfo(type, description, from, to, delay, severity, color, icon)
}

private fun speedToCongestionLevel(avgSpeed: Double): CongestionLevel {
    return when {
        avgSpeed >= 50 -> CongestionLevel.FREE_FLOW
        avgSpeed >= 35 -> CongestionLevel.LIGHT
        avgSpeed >= 20 -> CongestionLevel.MODERATE
        avgSpeed >= 10 -> CongestionLevel.HEAVY
        else -> CongestionLevel.SEVERE
    }
}

private fun congestionToLabel(level: CongestionLevel): String {
    return when (level) {
        CongestionLevel.FREE_FLOW -> "Free Flow"
        CongestionLevel.LIGHT -> "Light Traffic"
        CongestionLevel.MODERATE -> "Moderate Traffic"
        CongestionLevel.HEAVY -> "Heavy Traffic"
        CongestionLevel.SEVERE -> "Severe Congestion"
    }
}

private fun congestionToColor(level: CongestionLevel): Color {
    return when (level) {
        CongestionLevel.FREE_FLOW -> Color(0xFF4CAF50)
        CongestionLevel.LIGHT -> Color(0xFF8BC34A)
        CongestionLevel.MODERATE -> Color(0xFFFF9800)
        CongestionLevel.HEAVY -> Color(0xFFF44336)
        CongestionLevel.SEVERE -> Color(0xFF880E4F)
    }
}

private fun congestionToIcon(level: CongestionLevel): ImageVector {
    return when (level) {
        CongestionLevel.FREE_FLOW -> Icons.Default.CheckCircle
        CongestionLevel.LIGHT -> Icons.Default.Speed
        CongestionLevel.MODERATE -> Icons.Default.Warning
        CongestionLevel.HEAVY -> Icons.Default.Error
        CongestionLevel.SEVERE -> Icons.Default.Dangerous
    }
}