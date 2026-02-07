package com.example.transportation_optimizer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.viewmodel.MainViewModel

@Composable
fun RouteScreen(viewModel: MainViewModel) {
    val trafficData by viewModel.trafficData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val gtfsStops by viewModel.gtfsStops.collectAsState()
    val gtfsRoutes by viewModel.gtfsRoutes.collectAsState()
    val routeHistory by viewModel.routeHistory.collectAsState()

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
                                listOf(Color(0xFFBF360C), Color(0xFFE64A19), Color(0xFFFF7043))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Text(
                            "Traffic & Transit",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Real-time Traffic & GTFS Transit Data",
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
                    listOf("Traffic", "Transit", "History").forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Button(
                            onClick = { selectedTab = index },
                            modifier = Modifier
                                .weight(1f)
                                .padding(2.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(0xFFBF360C) else Color.Transparent,
                                contentColor = if (isSelected) Color.White else Color(0xFFBF360C)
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
            // Traffic Tab
            // ============================================
            0 -> {
                item {
                    Button(
                        onClick = { viewModel.refreshTrafficData() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF360C)),
                        enabled = !isLoading
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Refresh Traffic Data")
                    }
                }

                // Traffic Summary
                if (trafficData.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Traffic Summary",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFBF360C)
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                val avgSpeed = trafficData.map { it.averageSpeed }.average()
                                val avgVolume = trafficData.map { it.volume }.average()
                                val congestionCounts = trafficData.groupBy { it.congestionLevel }
                                    .mapValues { it.value.size }

                                ResultRow("Data Points", "${trafficData.size}")
                                ResultRow("Avg Speed", "${"%.1f".format(avgSpeed)} km/h")
                                ResultRow("Avg Volume", "${"%.0f".format(avgVolume)} vehicles")

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Congestion Distribution",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                congestionCounts.forEach { (level, count) ->
                                    val total = trafficData.size.toFloat()
                                    val pct = (count / total * 100)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(routeCongestionColor(level))
                                        )
                                        Text(
                                            level.name.replace("_", " "),
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        LinearProgressIndicator(
                                            progress = count / total,
                                            modifier = Modifier
                                                .width(80.dp)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = routeCongestionColor(level),
                                            trackColor = Color(0xFFEEEEEE)
                                        )
                                        Text(
                                            "${"%.0f".format(pct)}%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = routeCongestionColor(level)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Traffic Data Points
                    items(trafficData.take(20)) { point ->
                        TrafficDataCard(point)
                    }
                }
            }

            // ============================================
            // Transit Tab
            // ============================================
            1 -> {
                // GTFS Routes
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "Transit Routes (${gtfsRoutes.size})",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBF360C)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                items(gtfsRoutes) { route ->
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
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        try {
                                            Color(android.graphics.Color.parseColor("#${route.routeColor}"))
                                        } catch (_: Exception) {
                                            Color(0xFF2196F3)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    route.routeShortName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    route.routeLongName,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF212121)
                                )
                                Text(
                                    routeTypeName(route.routeType),
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                            Icon(
                                routeTypeIcon(route.routeType),
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // GTFS Stops
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "Transit Stops (${gtfsStops.size})",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBF360C)
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            gtfsStops.take(10).forEach { stop ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = Color(0xFFE64A19),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            stop.stopName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "${"%.4f".format(stop.latitude)}, ${"%.4f".format(stop.longitude)}",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }

                            if (gtfsStops.size > 10) {
                                Text(
                                    "... and ${gtfsStops.size - 10} more stops",
                                    fontSize = 12.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ============================================
            // History Tab
            // ============================================
            2 -> {
                if (routeHistory.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Performance Summary",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFBF360C)
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                val avgDist = routeHistory.map { it.distance }.average()
                                val avgDuration = routeHistory.map { it.duration }.average()
                                val avgFuel = routeHistory.map { it.fuelConsumption }.average()
                                val totalCO2 = routeHistory.sumOf { it.co2Emissions }

                                ResultRow("Total Routes", "${routeHistory.size}")
                                ResultRow("Avg Distance", "${"%.1f".format(avgDist)} km")
                                ResultRow("Avg Duration", "${"%.0f".format(avgDuration)} min")
                                ResultRow("Avg Fuel", "${"%.1f".format(avgFuel)} L")
                                ResultRow("Total CO₂", "${"%.1f".format(totalCO2)} kg")
                            }
                        }
                    }

                    items(routeHistory) { perf ->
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
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFBF360C).copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Timeline,
                                        contentDescription = null,
                                        tint = Color(0xFFBF360C),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Route ${perf.routeId}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "${"%.1f".format(perf.distance)} km • ${"%.0f".format(perf.duration)} min • ${perf.stops} stops",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${"%.1f".format(perf.averageSpeed)} km/h",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFFBF360C)
                                    )
                                    Text(
                                        "${"%.1f".format(perf.co2Emissions)} kg CO₂",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Status
        if (statusMessage.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (statusMessage.contains("Error"))
                            Color(0xFFFFEBEE) else Color(0xFFFBE9E7)
                    )
                ) {
                    Text(
                        statusMessage,
                        modifier = Modifier.padding(16.dp),
                        color = if (statusMessage.contains("Error"))
                            Color(0xFFC62828) else Color(0xFFBF360C),
                        fontSize = 14.sp
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun TrafficDataCard(point: TrafficDataPoint) {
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
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(routeCongestionColor(point.congestionLevel))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    point.segmentName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    "Vol: ${point.volume} • ${"%.0f".format(point.averageSpeed)} km/h • ${point.hour}:00",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Text(
                point.congestionLevel.name.replace("_", " "),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = routeCongestionColor(point.congestionLevel)
            )
        }
    }
}

// ============================================
// Private Helper Functions
// ============================================

private fun routeCongestionColor(level: CongestionLevel): Color {
    return when (level) {
        CongestionLevel.FREE_FLOW -> Color(0xFF4CAF50)
        CongestionLevel.LIGHT -> Color(0xFF8BC34A)
        CongestionLevel.MODERATE -> Color(0xFFFF9800)
        CongestionLevel.HEAVY -> Color(0xFFFF5722)
        CongestionLevel.SEVERE -> Color(0xFFF44336)
    }
}

private fun routeTypeName(type: Int): String {
    return when (type) {
        0 -> "Tram / Light Rail"
        1 -> "Subway / Metro"
        2 -> "Rail"
        3 -> "Bus"
        4 -> "Ferry"
        5 -> "Cable Tram"
        6 -> "Gondola"
        7 -> "Funicular"
        else -> "Unknown"
    }
}

private fun routeTypeIcon(type: Int): androidx.compose.ui.graphics.vector.ImageVector {
    return when (type) {
        0 -> Icons.Default.Tram
        1 -> Icons.Default.Subway
        2 -> Icons.Default.Train
        3 -> Icons.Default.DirectionsBus
        4 -> Icons.Default.DirectionsBoat
        else -> Icons.Default.DirectionsBus
    }
}