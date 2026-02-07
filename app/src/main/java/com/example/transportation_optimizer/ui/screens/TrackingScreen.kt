@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import androidx.compose.material3.ExperimentalMaterial3Api

@Composable
fun TrackingScreen(viewModel: MainViewModel) {
    val isLoading by viewModel.isLoading.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val detectedMode by viewModel.detectedMode.collectAsState()
    val sensorReadings by viewModel.sensorReadings.collectAsState()
    val navigationWaypoints by viewModel.navigationWaypoints.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF1E88E5))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Text(
                            "Tracking & Detection",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Transport Mode Detection & Navigation",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Tab Selector
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    listOf("Detection", "Navigation", "Sensors").forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Button(
                            onClick = { selectedTab = index },
                            modifier = Modifier
                                .weight(1f)
                                .padding(2.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(0xFF0D47A1) else Color.Transparent,
                                contentColor = if (isSelected) Color.White else Color(0xFF0D47A1)
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            // ============================================
            // Detection Tab
            // ============================================
            0 -> {
                item {
                    Button(
                        onClick = { viewModel.detectTransportMode() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D47A1)),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Sensors, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Detect Transport Mode", fontSize = 16.sp)
                        }
                    }
                }

                // Detection Result
                detectedMode?.let { result ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(6.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(
                                            trackingModeColor(result.mode).copy(alpha = 0.15f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        trackingModeIcon(result.mode),
                                        contentDescription = null,
                                        tint = trackingModeColor(result.mode),
                                        modifier = Modifier.size(44.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    result.mode.name,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = trackingModeColor(result.mode)
                                )

                                Text(
                                    "Confidence: ${(result.confidence * 100).toInt()}%",
                                    fontSize = 16.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                LinearProgressIndicator(
                                    progress = result.confidence,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = trackingModeColor(result.mode),
                                    trackColor = Color(0xFFE0E0E0)
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Text(
                                    "All Probabilities",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF424242)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                result.allProbabilities
                                    .entries
                                    .sortedByDescending { it.value }
                                    .forEach { (mode, prob) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                trackingModeIcon(mode),
                                                contentDescription = null,
                                                tint = trackingModeColor(mode),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                mode.name,
                                                fontSize = 13.sp,
                                                modifier = Modifier.width(90.dp)
                                            )
                                            LinearProgressIndicator(
                                                progress = prob,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = trackingModeColor(mode),
                                                trackColor = Color(0xFFEEEEEE)
                                            )
                                            Text(
                                                "${(prob * 100).toInt()}%",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = trackingModeColor(mode)
                                            )
                                        }
                                    }
                            }
                        }
                    }
                }

                // Dataset info
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF1565C0)
                            )
                            Column {
                                Text(
                                    "US-TransportationMode & Collecty Datasets",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF0D47A1)
                                )
                                Text(
                                    "${sensorReadings.size} sensor readings loaded",
                                    fontSize = 12.sp,
                                    color = Color(0xFF1565C0)
                                )
                            }
                        }
                    }
                }
            }

            // ============================================
            // Navigation Tab
            // ============================================
            1 -> {
                if (navigationWaypoints.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Navigation,
                                        contentDescription = null,
                                        tint = Color(0xFF0D47A1)
                                    )
                                    Text(
                                        "Navigation Route",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0D47A1)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                val totalDist = navigationWaypoints.sumOf { it.distanceToNext }
                                ResultRow("Waypoints", "${navigationWaypoints.size}")
                                ResultRow("Total Distance", "${"%.2f".format(totalDist)} km")
                                ResultRow("Est. Time", "${"%.0f".format(totalDist / 40.0 * 60)} min")
                            }
                        }
                    }

                    items(navigationWaypoints) { waypoint ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(turnColor(waypoint.turnType)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        turnIcon(waypoint.turnType),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        waypoint.instruction,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF212121)
                                    )
                                    Text(
                                        "${waypoint.streetName} • ${"%.2f".format(waypoint.distanceToNext)} km",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.Navigation,
                                    contentDescription = null,
                                    tint = Color(0xFFBDBDBD),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "No navigation route loaded",
                                    color = Color.Gray,
                                    fontSize = 16.sp
                                )
                                Text(
                                    "Run route optimization first",
                                    color = Color.LightGray,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // ============================================
            // Sensors Tab
            // ============================================
            2 -> {
                if (sensorReadings.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Sensor Data Summary",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0D47A1)
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                val avgSpeed = sensorReadings.map { it.speed }.average()
                                val avgAcc = sensorReadings.map {
                                    kotlin.math.sqrt(
                                        (it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ).toDouble()
                                    )
                                }.average()
                                val labels = sensorReadings.groupBy { it.label }
                                    .mapValues { it.value.size }

                                ResultRow("Total Readings", "${sensorReadings.size}")
                                ResultRow("Avg Speed", "${"%.2f".format(avgSpeed)} m/s")
                                ResultRow("Avg Acceleration", "${"%.2f".format(avgAcc)} m/s²")

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Mode Distribution",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                labels.forEach { (label, count) ->
                                    val pct = count.toFloat() / sensorReadings.size * 100
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(label.ifEmpty { "Unknown" }, fontSize = 13.sp)
                                        Text(
                                            "$count (${"%.0f".format(pct)}%)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF0D47A1)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recent readings
                    item {
                        Text(
                            "Recent Readings",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF424242)
                        )
                    }

                    items(sensorReadings.takeLast(20).reversed()) { reading ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "Acc: (${"%.2f".format(reading.accX)}, ${"%.2f".format(reading.accY)}, ${"%.2f".format(reading.accZ)})",
                                        fontSize = 12.sp,
                                        color = Color(0xFF424242)
                                    )
                                    Text(
                                        "Speed: ${"%.2f".format(reading.speed)} m/s",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                                Text(
                                    reading.label.ifEmpty { "—" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0D47A1)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.Sensors,
                                    contentDescription = null,
                                    tint = Color(0xFFBDBDBD),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "No sensor data available",
                                    color = Color.Gray,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Status Message
        if (statusMessage.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (statusMessage.contains("Error"))
                            Color(0xFFFFEBEE) else Color(0xFFE3F2FD)
                    )
                ) {
                    Text(
                        statusMessage,
                        modifier = Modifier.padding(16.dp),
                        color = if (statusMessage.contains("Error"))
                            Color(0xFFC62828) else Color(0xFF0D47A1),
                        fontSize = 14.sp
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

// ============================================
// Private Helper Functions (no conflict with HomeScreen)
// ============================================

private fun trackingModeColor(mode: TransportMode): Color {
    return when (mode) {
        TransportMode.WALKING -> Color(0xFF4CAF50)
        TransportMode.CYCLING -> Color(0xFF2196F3)
        TransportMode.BUS -> Color(0xFFFF9800)
        TransportMode.TRAIN -> Color(0xFF9C27B0)
        TransportMode.CAR -> Color(0xFFF44336)
        TransportMode.STATIONARY -> Color(0xFF607D8B)
        TransportMode.SUBWAY -> Color(0xFF3F51B5)
        TransportMode.TRAM -> Color(0xFF00BCD4)
        TransportMode.UNKNOWN -> Color(0xFF9E9E9E)
    }
}

private fun trackingModeIcon(mode: TransportMode): ImageVector {
    return when (mode) {
        TransportMode.WALKING -> Icons.Default.DirectionsWalk
        TransportMode.CYCLING -> Icons.Default.DirectionsBike
        TransportMode.BUS -> Icons.Default.DirectionsBus
        TransportMode.TRAIN -> Icons.Default.Train
        TransportMode.CAR -> Icons.Default.DirectionsCar
        TransportMode.STATIONARY -> Icons.Default.PauseCircle
        TransportMode.SUBWAY -> Icons.Default.Subway
        TransportMode.TRAM -> Icons.Default.Tram
        TransportMode.UNKNOWN -> Icons.Default.HelpOutline
    }
}

private fun turnColor(turnType: String): Color {
    return when (turnType.lowercase()) {
        "left" -> Color(0xFF2196F3)
        "right" -> Color(0xFFFF9800)
        "straight" -> Color(0xFF4CAF50)
        "u-turn" -> Color(0xFFF44336)
        "arrive" -> Color(0xFF9C27B0)
        "depart" -> Color(0xFF0D47A1)
        else -> Color(0xFF607D8B)
    }
}

private fun turnIcon(turnType: String): ImageVector {
    return when (turnType.lowercase()) {
        "left" -> Icons.Default.TurnLeft
        "right" -> Icons.Default.TurnRight
        "straight" -> Icons.Default.ArrowUpward
        "u-turn" -> Icons.Default.UTurnLeft
        "arrive" -> Icons.Default.Flag
        "depart" -> Icons.Default.PlayArrow
        else -> Icons.AutoMirrored.Filled.ArrowForward
    }
}