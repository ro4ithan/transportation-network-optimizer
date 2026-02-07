@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.material3.ExperimentalMaterial3Api

@Composable
fun TrafficScreen(viewModel: MainViewModel) {
    val trafficData by viewModel.trafficData.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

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
                                listOf(Color(0xFFE65100), Color(0xFFFF6D00), Color(0xFFFF9100))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Text(
                            "Traffic Analytics",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Smart Mobility Traffic Dataset Analysis",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Summary Card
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
                            "Traffic Overview",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        val avgSpeed = trafficData.map { it.averageSpeed }.average()
                        val avgVolume = trafficData.map { it.volume.toDouble() }.average()
                        val congestionDist = trafficData.groupBy { it.congestionLevel }
                            .mapValues { it.value.size }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TrafficStatCard(
                                label = "Avg Speed",
                                value = "${"%.1f".format(avgSpeed)}",
                                unit = "km/h",
                                color = Color(0xFF4CAF50)
                            )
                            TrafficStatCard(
                                label = "Avg Volume",
                                value = "${"%.0f".format(avgVolume)}",
                                unit = "veh/hr",
                                color = Color(0xFFFF9800)
                            )
                            TrafficStatCard(
                                label = "Data Points",
                                value = trafficData.size.toString(),
                                unit = "total",
                                color = Color(0xFF2196F3)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            "Congestion Distribution",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFF424242)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        congestionDist.entries
                            .sortedByDescending { it.value }
                            .forEach { (level, count) ->
                                val pct = count.toFloat() / trafficData.size
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(trafficCongestionColor(level))
                                    )
                                    Text(
                                        level.name,
                                        fontSize = 13.sp,
                                        modifier = Modifier.width(80.dp)
                                    )
                                    LinearProgressIndicator(
                                        progress = pct,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = trafficCongestionColor(level),
                                        trackColor = Color(0xFFEEEEEE)
                                    )
                                    Text(
                                        "$count (${"%.0f".format(pct * 100)}%)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF424242)
                                    )
                                }
                            }
                    }
                }
            }

            // Road Segments
            item {
                Text(
                    "Road Segments",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF424242)
                )
            }

            items(trafficData.take(30)) { point ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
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
                                .background(trafficCongestionColor(point.congestionLevel).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                trafficCongestionIcon(point.congestionLevel),
                                contentDescription = null,
                                tint = trafficCongestionColor(point.congestionLevel),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                point.segmentName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = Color(0xFF212121)
                            )
                            Text(
                                "${point.congestionLevel.name} • ${point.volume} vehicles/hr • ${point.hour}:00",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${"%.1f".format(point.averageSpeed)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = trafficCongestionColor(point.congestionLevel)
                            )
                            Text(
                                "km/h",
                                fontSize = 11.sp,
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
                            Icons.Default.Traffic,
                            contentDescription = null,
                            tint = Color(0xFFBDBDBD),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No traffic data loaded", color = Color.Gray, fontSize = 16.sp)
                        Text("Load sample data to begin", color = Color.LightGray, fontSize = 13.sp)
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
                            Color(0xFFFFEBEE) else Color(0xFFFFF3E0)
                    )
                ) {
                    Text(
                        statusMessage,
                        modifier = Modifier.padding(16.dp),
                        color = if (statusMessage.contains("Error"))
                            Color(0xFFC62828) else Color(0xFFE65100),
                        fontSize = 14.sp
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

// ============================================
// Traffic Sub-Components
// ============================================

@Composable
private fun TrafficStatCard(
    label: String,
    value: String,
    unit: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(unit, fontSize = 11.sp, color = Color.Gray)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF616161))
    }
}

// ============================================
// Helper Functions (private to avoid conflicts)
// ============================================

private fun trafficCongestionColor(level: CongestionLevel): Color {
    return when (level) {
        CongestionLevel.FREE_FLOW -> Color(0xFF4CAF50)
        CongestionLevel.LIGHT -> Color(0xFF8BC34A)
        CongestionLevel.MODERATE -> Color(0xFFFF9800)
        CongestionLevel.HEAVY -> Color(0xFFF44336)
        CongestionLevel.SEVERE -> Color(0xFF880E4F)
    }
}

private fun trafficCongestionIcon(level: CongestionLevel): androidx.compose.ui.graphics.vector.ImageVector {
    return when (level) {
        CongestionLevel.FREE_FLOW -> Icons.Default.CheckCircle
        CongestionLevel.LIGHT -> Icons.Default.Speed
        CongestionLevel.MODERATE -> Icons.Default.Warning
        CongestionLevel.HEAVY -> Icons.Default.Error
        CongestionLevel.SEVERE -> Icons.Default.Dangerous
    }
}