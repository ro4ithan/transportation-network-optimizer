@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.ui.components.*
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import org.osmdroid.util.GeoPoint

// ============================================================
// HomeScreen.kt — Google Maps-inspired Dashboard
// Package: com.example.transportation_optimizer.ui.screens
//
// Layout (top to bottom):
//   1. Live OSMDroid map (top half) with blue GPS dot
//   2. Floating search bar over the map
//   3. Quick action chips (Home, Work, Recent)
//   4. Current weather card (auto from GPS)
//   5. Current transport mode indicator
//   6. Nearby traffic incidents
//   7. Nearby transit stops
//   8. Feature buttons (Traffic, Transit, Weather, etc.)
//
// All data comes from MainViewModel state flows.
// Tapping search bar → navigates to SearchScreen.
// ============================================================


@Composable

fun HomeScreen(
    viewModel: MainViewModel,
    onSearchClick: () -> Unit = {},
    onTrafficClick: () -> Unit = {},
    onTransitClick: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
    onDetectionClick: () -> Unit = {},
    onAnalyticsClick: () -> Unit = {},
    onSentimentClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onNavigateToRoute: (Double, Double, String) -> Unit = { _, _, _ -> }
) {
    // ── Collect all state from ViewModel ──
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val weatherImpact by viewModel.weatherImpact.collectAsState()
    val detectedMode by viewModel.detectedMode.collectAsState()
    val trafficIncidents by viewModel.trafficIncidents.collectAsState()
    val nearbyStops by viewModel.nearbyStops.collectAsState()
    val trafficData by viewModel.trafficData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val dashboardStats by viewModel.dashboardStats.collectAsState()

    // ── Load dashboard data on first composition ──
    LaunchedEffect(Unit) {
        viewModel.loadDashboard()
    }

    // ── Refresh when location changes significantly ──
    var lastRefreshLat by remember { mutableDoubleStateOf(0.0) }
    var lastRefreshLon by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(currentLat, currentLon) {
        val distanceMoved = kotlin.math.sqrt(
            (currentLat - lastRefreshLat).let { it * it } +
                    (currentLon - lastRefreshLon).let { it * it }
        )
        // Refresh if moved more than ~500m (roughly 0.005 degrees)
        if (distanceMoved > 0.005) {
            lastRefreshLat = currentLat
            lastRefreshLon = currentLon
            viewModel.loadDashboard()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // ════════════════════════════════════════
            // TOP: Live Map (takes ~40% of screen)
            // ════════════════════════════════════════
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
            ) {
                // Live OSMDroid map with GPS blue dot
                MapComponent(
                    modifier = Modifier.fillMaxSize(),
                    config = MapConfig(
                        centerLat = currentLat,
                        centerLon = currentLon,
                        zoomLevel = 15.0,
                        showMyLocation = true,
                        followMyLocation = true
                    ),
                    markers = buildHomeMarkers(nearbyStops.take(5), trafficIncidents.take(3)),
                    trafficSegments = buildTrafficSegments(trafficData)
                )

                // Floating search bar over the map
                TransportSearchBar(
                    query = "",
                    onQueryChange = {},
                    onClear = {},
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    placeholder = "Where do you want to go?",
                    onClick = onSearchClick,
                    readOnly = true
                )

                // Settings gear icon (top right)
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 12.dp, end = 4.dp)
                        .align(Alignment.TopEnd)
                        .size(44.dp)
                        .shadow(4.dp, CircleShape)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Current mode badge (bottom left of map)
                CurrentModeBadge(
                    mode = detectedMode.mode,
                    confidence = detectedMode.confidence,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }

            // ════════════════════════════════════════
            // BOTTOM: Scrollable content cards
            // ════════════════════════════════════════
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Quick Action Chips ──
                QuickActionsRow(
                    onHomeClick = {
                        // Navigate to saved Home location
                        onNavigateToRoute(43.6532, -79.3832, "Home")
                    },
                    onWorkClick = {
                        onNavigateToRoute(43.6452, -79.3806, "Work")
                    }
                )

                // ── Error Banner ──
                AnimatedVisibility(visible = errorMessage != null) {
                    errorMessage?.let { msg ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = ErrorRed.copy(alpha = 0.1f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearError() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = ErrorRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Weather Card ──
                if (weather != null) {
                    WeatherCard(
                        weather = weather,
                        modifier = Modifier.fillMaxWidth(),
                        compact = false
                    )
                    // Weather impact warning
                    if (weatherImpact > 1.15) {
                        WeatherImpactBanner(weatherImpact = weatherImpact, weather = weather)
                    }
                } else if (isLoading) {
                    ShimmerBox(height = 100.dp)
                }

                // ── Traffic Summary ──
                if (trafficIncidents.isNotEmpty()) {
                    SectionHeader(
                        title = "Nearby Incidents",
                        action = "See All",
                        onActionClick = onTrafficClick
                    )
                    trafficIncidents.take(2).forEach { incident ->
                        IncidentCard(
                            incident = incident,
                            onClick = onTrafficClick
                        )
                    }
                } else if (trafficData.isNotEmpty()) {
                    TrafficSummaryCard(
                        trafficData = trafficData,
                        onClick = onTrafficClick
                    )
                }

                // ── Nearby Transit Stops ──
                if (nearbyStops.isNotEmpty()) {
                    SectionHeader(
                        title = "Nearby Stops",
                        action = "See All",
                        onActionClick = onTransitClick
                    )
                    nearbyStops.take(3).forEach { stop ->
                        TransitStopCard(
                            stop = stop,
                            onClick = onTransitClick,
                            distance = formatStopDistance(
                                currentLat, currentLon,
                                stop.latitude, stop.longitude
                            )
                        )
                    }
                } else if (isLoading) {
                    SectionHeader(title = "Nearby Stops")
                    ShimmerCardList(count = 2)
                }

                // ── Feature Grid ──
                SectionHeader(title = "Explore")
                FeatureGridSection(
                    onTrafficClick = onTrafficClick,
                    onTransitClick = onTransitClick,
                    onWeatherClick = onWeatherClick,
                    onDetectionClick = onDetectionClick,
                    onAnalyticsClick = onAnalyticsClick,
                    onSentimentClick = onSentimentClick
                )

                // ── Dashboard Stats ──
                DashboardStatsRow(stats = dashboardStats)

                // Bottom padding for navigation bar
                Spacer(modifier = Modifier.height(90.dp))
            }
        }

        // ── Loading overlay ──
        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = ElectricBlue,
                trackColor = ElectricBlue.copy(alpha = 0.1f)
            )
        }
    }
}

// ============================================================
// 🚗 Current Transport Mode Badge (floating on map)
// ============================================================

@Composable
private fun CurrentModeBadge(
    mode: TransportMode,
    confidence: Float,
    modifier: Modifier = Modifier
) {
    val modeColor = getModeColor(mode)
    val modeIcon = getModeIcon(mode)
    val modeName = getModeName(mode)

    // Pulse animation for LIVE indicator
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        modifier = modifier.shadow(6.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pulsing dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SuccessGreen.copy(alpha = pulseAlpha))
            )
            Icon(
                imageVector = modeIcon,
                contentDescription = null,
                tint = modeColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = modeName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = modeColor
            )
            if (confidence > 0f) {
                Text(
                    text = "${(confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ============================================================
// ⚡ Quick Actions Row (Home, Work, Recent)
// ============================================================

@Composable
private fun QuickActionsRow(
    onHomeClick: () -> Unit,
    onWorkClick: () -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        item {
            QuickActionChip(
                label = "Home",
                icon = Icons.Default.Home,
                onClick = onHomeClick
            )
        }
        item {
            QuickActionChip(
                label = "Work",
                icon = Icons.Default.Work,
                onClick = onWorkClick
            )
        }
        item {
            QuickActionChip(
                label = "Gas Station",
                icon = Icons.Default.LocalGasStation,
                onClick = {}
            )
        }
        item {
            QuickActionChip(
                label = "Parking",
                icon = Icons.Default.LocalParking,
                onClick = {}
            )
        }
        item {
            QuickActionChip(
                label = "Food",
                icon = Icons.Default.Restaurant,
                onClick = {}
            )
        }
    }
}

// ============================================================
// 🌧️ Weather Impact Banner
// ============================================================

@Composable
private fun WeatherImpactBanner(
    weatherImpact: Double,
    weather: WeatherCondition?
) {
    val impactPercent = ((weatherImpact - 1.0) * 100).toInt()
    val impactColor = when {
        impactPercent > 30 -> ErrorRed
        impactPercent > 15 -> WarningYellow
        else -> InfoBlue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = impactColor.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = impactColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weather may affect travel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = impactColor
                )
                Text(
                    text = "${getWeatherLabel(weather?.condition ?: WeatherType.CLEAR)} — expect +$impactPercent% travel time",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ============================================================
// 🚦 Traffic Summary Card (when no incidents)
// ============================================================

@Composable
private fun TrafficSummaryCard(
    trafficData: List<TrafficDataPoint>,
    onClick: () -> Unit
) {
    val avgCongestion = trafficData.firstOrNull()?.congestionLevel ?: CongestionLevel.FREE_FLOW
    val avgSpeed = if (trafficData.isNotEmpty())
        trafficData.map { it.averageSpeed }.average()
    else 0.0

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DrivingColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Traffic,
                    contentDescription = null,
                    tint = DrivingColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Traffic Around You",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrafficBadge(congestionLevel = avgCongestion)
                    if (avgSpeed > 0) {
                        Text(
                            text = "Avg ${avgSpeed.toInt()} km/h",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ============================================================
// 🧩 Feature Grid Section
// ============================================================

@Composable
private fun FeatureGridSection(
    onTrafficClick: () -> Unit,
    onTransitClick: () -> Unit,
    onWeatherClick: () -> Unit,
    onDetectionClick: () -> Unit,
    onAnalyticsClick: () -> Unit,
    onSentimentClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FeatureButton(
                title = "Traffic",
                subtitle = "Live conditions",
                icon = Icons.Default.Traffic,
                color = DrivingColor,
                onClick = onTrafficClick,
                modifier = Modifier.weight(1f)
            )
            FeatureButton(
                title = "Transit",
                subtitle = "Nearby stops",
                icon = Icons.Default.DirectionsBus,
                color = TransitColor,
                onClick = onTransitClick,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FeatureButton(
                title = "Weather",
                subtitle = "Road conditions",
                icon = Icons.Default.WbSunny,
                color = Amber,
                onClick = onWeatherClick,
                modifier = Modifier.weight(1f)
            )
            FeatureButton(
                title = "Activity",
                subtitle = "Mode detection",
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                color = WalkingColor,
                onClick = onDetectionClick,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FeatureButton(
                title = "Analytics",
                subtitle = "Travel stats",
                icon = Icons.Default.BarChart,
                color = ElectricBlue,
                onClick = onAnalyticsClick,
                modifier = Modifier.weight(1f)
            )
            FeatureButton(
                title = "Sentiment",
                subtitle = "Community reports",
                icon = Icons.Default.Forum,
                color = Coral,
                onClick = onSentimentClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ============================================================
// 📊 Dashboard Stats Row
// ============================================================

@Composable
private fun DashboardStatsRow(stats: DashboardStats) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard(
            title = "Routes",
            value = "${stats.totalRoutesOptimized}",
            icon = Icons.Default.Route,
            modifier = Modifier.weight(1f),
            color = SuccessGreen
        )
        StatCard(
            title = "Saved",
            value = "${"%.1f".format(stats.totalDistanceSaved)} km",
            icon = Icons.Default.TrendingDown,
            modifier = Modifier.weight(1f),
            color = ElectricBlue
        )
        StatCard(
            title = "Transit",
            value = "${stats.transitRoutes}",
            icon = Icons.Default.DirectionsBus,
            modifier = Modifier.weight(1f),
            color = TransitColor
        )
    }
}

// ============================================================
// 🛠️ Helper Functions
// ============================================================

/**
 * Builds map markers for nearby transit stops and traffic incidents.
 */
private fun buildHomeMarkers(
    stops: List<GTFSStop>,
    incidents: List<Map<String, String>>
): List<MapMarker> {
    val stopMarkers = stops.map { stop ->
        MapMarker(
            id = "stop_${stop.stopId}",
            latitude = stop.latitude,
            longitude = stop.longitude,
            title = stop.stopName,
            snippet = "Transit Stop",
            color = MarkerColor.PURPLE
        )
    }

    val incidentMarkers = incidents.mapIndexed { index, incident ->
        val lat = incident["latitude"]?.toDoubleOrNull() ?: return@mapIndexed null
        val lon = incident["longitude"]?.toDoubleOrNull() ?: return@mapIndexed null
        MapMarker(
            id = "incident_$index",
            latitude = lat,
            longitude = lon,
            title = incident["description"] ?: "Incident",
            snippet = incident["severity"] ?: "",
            color = when (incident["severity"]?.lowercase()) {
                "major" -> MarkerColor.RED
                "moderate" -> MarkerColor.ORANGE
                else -> MarkerColor.YELLOW
            }
        )
    }.filterNotNull()

    return stopMarkers + incidentMarkers
}

/**
 * Builds traffic segments for the map overlay from traffic data points.
 */
private fun buildTrafficSegments(trafficData: List<TrafficDataPoint>): List<TrafficSegment> {
    // Traffic data points don't have geometry, so we skip map overlay
    // In a real app, TomTom flow API would return segment coordinates
    return emptyList()
}

/**
 * Calculates approximate distance between two GPS coordinates.
 * Returns a formatted string like "350m" or "1.2 km".
 */
private fun formatStopDistance(
    fromLat: Double,
    fromLon: Double,
    toLat: Double,
    toLon: Double
): String {
    val earthRadius = 6371000.0 // meters
    val dLat = Math.toRadians(toLat - fromLat)
    val dLon = Math.toRadians(toLon - fromLon)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(fromLat)) *
            kotlin.math.cos(Math.toRadians(toLat)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    val distance = earthRadius * c

    return when {
        distance < 1000 -> "${distance.toInt()}m"
        else -> "${"%.1f".format(distance / 1000)} km"
    }
}