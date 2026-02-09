@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.ui.components.*
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

// ====
// NavigationScreen.kt — Full-Screen Map Navigation with Bottom Sheet
// Package: com.example.transportation_optimizer.ui.screens
//
// Layout:
//   • Full-screen OSMDroid map with live GPS blue dot + route polyline
//   • Top instruction banner (next turn + distance)
//   • Bottom panel: speed, ETA, distance remaining, progress
//   • Expandable turn-by-turn list (bottom sheet style)
//   • TTS toggle, stop navigation, recenter buttons
//   • Off-route detection banner
//   • Arrival celebration overlay
// ====

@Composable
fun NavigationScreen(
    viewModel: MainViewModel,
    onStopNavigation: () -> Unit = {}
) {
    val navigationState by viewModel.navigationState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val trafficIncidents by viewModel.trafficIncidents.collectAsState()

    var ttsEnabled by remember { mutableStateOf(true) }
    var showDirectionsList by remember { mutableStateOf(false) }
    var isRecentered by remember { mutableStateOf(true) }

    val isNavigating = navigationState.status == NavigationStatus.NAVIGATING ||
            navigationState.status == NavigationStatus.REROUTING ||
            navigationState.status == NavigationStatus.OFF_ROUTE
    val isArrived = navigationState.status == NavigationStatus.ARRIVED
    val isIdle = navigationState.status == NavigationStatus.IDLE

    // Pulsing animation
    val infiniteTransition = rememberInfiniteTransition(label = "nav_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val statusColor = when (navigationState.status) {
        NavigationStatus.NAVIGATING -> SuccessGreen
        NavigationStatus.REROUTING -> CyclingColor
        NavigationStatus.ARRIVED -> ElectricBlue
        NavigationStatus.OFF_ROUTE -> ErrorRed
        NavigationStatus.IDLE -> StationaryColor
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // ════════════════════════════════════════
        // FULL-SCREEN MAP
        // ════════════════════════════════════════
        NavigationMapView(
            currentLat = navigationState.currentLat,
            currentLon = navigationState.currentLon,
            bearing = navigationState.currentBearing.toFloat(),
            waypoints = navigationState.upcomingWaypoints,
            isNavigating = isNavigating,
            isRecentered = isRecentered,
            modifier = Modifier.fillMaxSize()
        )

        // ════════════════════════════════════════
        // TOP: Current Instruction Banner
        // ════════════════════════════════════════
        if (isNavigating && navigationState.currentInstruction.isNotBlank()) {
            InstructionBanner(
                instruction = navigationState.currentInstruction,
                distanceToNextTurn = navigationState.distanceToNextTurn,
                statusColor = statusColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .align(Alignment.TopCenter)
            )
        }

        // ════════════════════════════════════════
        // OFF-ROUTE WARNING BANNER
        // ════════════════════════════════════════
        AnimatedVisibility(
            visible = navigationState.status == NavigationStatus.OFF_ROUTE,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = if (navigationState.currentInstruction.isNotBlank()) 100.dp else 8.dp)
                .padding(horizontal = 16.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ErrorRed)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.GpsOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Off Route",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                        Text(
                            "Recalculating route…",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                }
            }
        }

        // ════════════════════════════════════════
        // REROUTING BANNER
        // ════════════════════════════════════════
        AnimatedVisibility(
            visible = navigationState.status == NavigationStatus.REROUTING,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = if (navigationState.currentInstruction.isNotBlank()) 100.dp else 8.dp)
                .padding(horizontal = 16.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CyclingColor)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.AltRoute,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        "Rerouting…",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                }
            }
        }

        // ════════════════════════════════════════
        // RIGHT SIDE: Action Buttons (TTS, Recenter)
        // ════════════════════════════════════════
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // TTS toggle
            FloatingActionButton(
                onClick = { ttsEnabled = !ttsEnabled },
                modifier = Modifier.size(44.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = if (ttsEnabled) ElectricBlue else StationaryColor,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(
                    if (ttsEnabled) Icons.AutoMirrored.Filled.VolumeUp
                    else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Toggle TTS",
                    modifier = Modifier.size(22.dp)
                )
            }

            // Recenter
            FloatingActionButton(
                onClick = { isRecentered = true },
                modifier = Modifier.size(44.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ElectricBlue,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = "Recenter",
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // ════════════════════════════════════════
        // BOTTOM PANEL: Stats + Controls
        // ════════════════════════════════════════
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            // Expandable directions list
            AnimatedVisibility(
                visible = showDirectionsList,
                enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
            ) {
                DirectionsListPanel(
                    waypoints = navigationState.upcomingWaypoints,
                    currentSegmentIndex = navigationState.currentSegmentIndex,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                )
            }

            // Main bottom card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // Handle bar + directions toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDirectionsList = !showDirectionsList },
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Progress bar
                    if (isNavigating || isArrived) {
                        LinearProgressIndicator(
                            progress = { navigationState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = statusColor,
                            trackColor = statusColor.copy(alpha = 0.12f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Stats row: Speed | ETA | Distance
                    if (isNavigating) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BottomStatItem(
                                value = "${"%.0f".format(navigationState.currentSpeed)}",
                                unit = "km/h",
                                label = "Speed",
                                color = DrivingColor
                            )
                            // Vertical divider
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(48.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            BottomStatItem(
                                value = formatNavETA(navigationState.estimatedTimeArrival),
                                unit = "",
                                label = "ETA",
                                color = SuccessGreen
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(48.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            BottomStatItem(
                                value = formatNavDistance(navigationState.distanceRemaining),
                                unit = "",
                                label = "Remaining",
                                color = ElectricBlue
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Action buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isIdle) {
                            // Start navigation
                            Button(
                                onClick = {
                                    viewModel.startSimulatedNavigation(ttsEnabled, true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Navigation", fontWeight = FontWeight.Bold)
                            }

                            // Demo route
                            OutlinedButton(
                                onClick = { viewModel.loadDemoNavigation() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Map, null, modifier = Modifier.size(20.dp), tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Demo Route", fontWeight = FontWeight.Bold, color = ElectricBlue)
                            }
                        } else if (isNavigating) {
                            // Directions toggle
                            OutlinedButton(
                                onClick = { showDirectionsList = !showDirectionsList },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    if (showDirectionsList) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "${navigationState.upcomingWaypoints.size} Steps",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }

                            // Stop navigation
                            Button(
                                onClick = {
                                    viewModel.stopNavigation()
                                    onStopNavigation()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                            ) {
                                Icon(Icons.Default.Stop, null, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Stop", fontWeight = FontWeight.Bold)
                            }
                        } else if (isArrived) {
                            // Arrived — close button
                            Button(
                                onClick = {
                                    viewModel.stopNavigation()
                                    onStopNavigation()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                            ) {
                                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Done — Trip Saved", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Bottom safe area padding
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // ════════════════════════════════════════
        // ARRIVAL CELEBRATION OVERLAY
        // ════════════════════════════════════════
        AnimatedVisibility(
            visible = isArrived,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 120.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .shadow(16.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(ElectricBlue, Teal))
                        )
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "You've Arrived! 🎉",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Trip saved to Analytics",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // ════════════════════════════════════════
        // LOADING OVERLAY
        // ════════════════════════════════════════
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ElectricBlue,
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp
                        )
                        Text(
                            "Calculating route…",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// ====
// 🗺️ FULL-SCREEN NAVIGATION MAP
// ====

@Composable
private fun NavigationMapView(
    currentLat: Double,
    currentLon: Double,
    bearing: Float,
    waypoints: List<NavigationWaypoint>,
    isNavigating: Boolean,
    isRecentered: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                setBuiltInZoomControls(false)
                minZoomLevel = 4.0
                maxZoomLevel = 20.0

                // Enable my location overlay
                val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this)
                locationOverlay.enableMyLocation()
                locationOverlay.enableFollowLocation()
                overlays.add(locationOverlay)

                controller.setZoom(17.0)
                controller.setCenter(GeoPoint(currentLat, currentLon))
            }
        },
        update = { mapView ->
            // Update map center and bearing
            if (isRecentered || isNavigating) {
                mapView.controller.animateTo(GeoPoint(currentLat, currentLon), 17.0, 500L)
            }

            // Rotate map to bearing in navigation mode
            if (isNavigating) {
                mapView.mapOrientation = -bearing
            } else {
                mapView.mapOrientation = 0f
            }

            // Clear non-location overlays and redraw route
            val locationOverlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
            mapView.overlays.clear()
            locationOverlay?.let { mapView.overlays.add(it) }

            // Draw route polyline from waypoints
            if (waypoints.isNotEmpty()) {
                val routePoints = waypoints.map { GeoPoint(it.lat, it.lon) }

                // Outline
                val outline = Polyline().apply {
                    setPoints(routePoints)
                    outlinePaint.color = AndroidColor.parseColor("#1A237E")
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                    outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                    outlinePaint.isAntiAlias = true
                }
                mapView.overlays.add(outline)

                // Fill
                val fill = Polyline().apply {
                    setPoints(routePoints)
                    outlinePaint.color = AndroidColor.parseColor("#448AFF")
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                    outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                    outlinePaint.isAntiAlias = true
                }
                mapView.overlays.add(fill)

                // Destination marker (last waypoint)
                val lastWp = waypoints.last()
                val destMarker = Marker(mapView).apply {
                    position = GeoPoint(lastWp.lat, lastWp.lon)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Destination"
                }
                mapView.overlays.add(destMarker)
            }

            mapView.invalidate()
        },
        modifier = modifier
    )
}

// ====
// 🧭 TOP INSTRUCTION BANNER
// ====

@Composable
private fun InstructionBanner(
    instruction: String,
    distanceToNextTurn: Double,
    statusColor: Color,
    modifier: Modifier = Modifier
) {
    val maneuverIcon = getNavManeuverIcon(instruction)

    Card(
        modifier = modifier.shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = statusColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Maneuver icon
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    maneuverIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                // Distance to next turn
                if (distanceToNextTurn > 0) {
                    Text(
                        formatNavTurnDistance(distanceToNextTurn),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                // Instruction text
                Text(
                    instruction,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ====
// 📋 DIRECTIONS LIST PANEL
// ====

@Composable
private fun DirectionsListPanel(
    waypoints: List<NavigationWaypoint>,
    currentSegmentIndex: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(waypoints) { index, waypoint ->
                val isCurrentStep = index == currentSegmentIndex
                TurnInstructionCard(
                    waypoint = waypoint,
                    isNext = isCurrentStep
                )
            }
        }
    }
}

// ====
// 📊 BOTTOM STAT ITEM
// ====

@Composable
private fun BottomStatItem(
    value: String,
    unit: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = color
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    unit,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = color.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        Text(
            label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ====
// 🛠️ HELPER FUNCTIONS
// ====

private fun getNavManeuverIcon(instruction: String): ImageVector {
    val lower = instruction.lowercase()
    return when {
        "left" in lower -> Icons.Default.TurnLeft
        "right" in lower -> Icons.Default.TurnRight
        "straight" in lower || "continue" in lower -> Icons.Default.Straight
        "arrive" in lower || "destination" in lower -> Icons.Default.Flag
        "reroute" in lower || "recalculate" in lower -> Icons.AutoMirrored.Filled.AltRoute
        "u-turn" in lower || "uturn" in lower -> Icons.Default.UTurnLeft
        "head" in lower -> Icons.Default.NearMe
        else -> Icons.Default.Navigation
    }
}

private fun formatNavTurnDistance(meters: Double): String {
    return when {
        meters <= 0 -> ""
        meters < 100 -> "${meters.toInt()} m"
        meters < 1000 -> "${(meters / 10).toInt() * 10} m"
        else -> "${"%.1f".format(meters / 1000)} km"
    }
}

private fun formatNavDistance(km: Double): String {
    return when {
        km <= 0 -> "—"
        km < 1 -> "${(km * 1000).toInt()} m"
        km < 10 -> "${"%.1f".format(km)} km"
        else -> "${km.toInt()} km"
    }
}

private fun formatNavETA(minutes: Double): String {
    return when {
        minutes <= 0 -> "—"
        minutes < 1 -> "<1 min"
        minutes < 60 -> "${minutes.toInt()} min"
        else -> {
            val hrs = (minutes / 60).toInt()
            val mins = (minutes % 60).toInt()
            if (mins == 0) "${hrs}h" else "${hrs}h ${mins}m"
        }
    }
}