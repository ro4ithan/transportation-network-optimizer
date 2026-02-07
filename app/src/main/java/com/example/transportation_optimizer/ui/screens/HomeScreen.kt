@file:OptIn(ExperimentalMaterial3Api::class)
package com.example.transportation_optimizer.ui.screens


import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val stats by viewModel.dashboardStats.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val gradientColors = listOf(
        Color(0xFF1A237E),
        Color(0xFF283593),
        Color(0xFF3949AB)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Card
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
                        .background(Brush.linearGradient(gradientColors))
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    "Transport Optimizer",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "Network Analysis & Route Optimization",
                                    fontSize = 14.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Status
                        if (isLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    statusMessage,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 13.sp
                                )
                            }
                        } else if (statusMessage.isNotEmpty()) {
                            Text(
                                statusMessage,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats Row 1
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Route,
                    title = "Routes Optimized",
                    value = "${stats.totalRoutesOptimized}",
                    color = Color(0xFF4CAF50)
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Speed,
                    title = "Distance Saved",
                    value = "${"%.1f".format(stats.totalDistanceSaved)} km",
                    color = Color(0xFF2196F3)
                )
            }
        }

        // Quick Stats Row 2
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.LocalShipping,
                    title = "Active Vehicles",
                    value = "${stats.activeVehicles}",
                    color = Color(0xFFFF9800)
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Hub,
                    title = "Network Nodes",
                    value = "${stats.networkNodes}",
                    color = Color(0xFF9C27B0)
                )
            }
        }

        // Quick Stats Row 3
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Traffic,
                    title = "Congestion",
                    value = stats.avgCongestion.name.replace("_", " "),
                    color = when (stats.avgCongestion) {
                        CongestionLevel.FREE_FLOW -> Color(0xFF4CAF50)
                        CongestionLevel.LIGHT -> Color(0xFF8BC34A)
                        CongestionLevel.MODERATE -> Color(0xFFFF9800)
                        CongestionLevel.HEAVY -> Color(0xFFFF5722)
                        CongestionLevel.SEVERE -> Color(0xFFF44336)
                    }
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.DirectionsBus,
                    title = "Transit Routes",
                    value = "${stats.transitRoutes}",
                    color = Color(0xFF00BCD4)
                )
            }
        }

        // Current Transport Mode
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    getTransportModeColor(stats.currentTransportMode)
                                        .copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                getTransportModeIcon(stats.currentTransportMode),
                                contentDescription = null,
                                tint = getTransportModeColor(stats.currentTransportMode),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Column {
                            Text(
                                "Current Mode",
                                fontSize = 13.sp,
                                color = Color.Gray
                            )
                            Text(
                                stats.currentTransportMode.name,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A237E)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                getTransportModeColor(stats.currentTransportMode)
                                    .copy(alpha = 0.1f)
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "LIVE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = getTransportModeColor(stats.currentTransportMode)
                        )
                    }
                }
            }
        }

        // Network Overview
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        "Network Overview",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A237E)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    NetworkInfoRow("Nodes", "${stats.networkNodes}", Icons.Default.Circle)
                    NetworkInfoRow("Edges", "${stats.networkEdges}", Icons.Default.Timeline)
                    NetworkInfoRow("Transit Routes", "${stats.transitRoutes}", Icons.Default.DirectionsBus)
                    NetworkInfoRow("Active Vehicles", "${stats.activeVehicles}", Icons.Default.LocalShipping)
                }
            }
        }

        // Reload Button
        item {
            Button(
                onClick = { viewModel.loadAllData() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1A237E)
                ),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reload All Datasets", fontSize = 16.sp)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A237E)
            )
            Text(
                title,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun NetworkInfoRow(label: String, value: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color(0xFF5C6BC0),
                modifier = Modifier.size(18.dp)
            )
            Text(label, fontSize = 14.sp, color = Color(0xFF616161))
        }
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1A237E)
        )
    }
}

fun getTransportModeIcon(mode: TransportMode): ImageVector {
    return when (mode) {
        TransportMode.WALKING -> Icons.Default.DirectionsWalk
        TransportMode.CYCLING -> Icons.Default.DirectionsBike
        TransportMode.BUS -> Icons.Default.DirectionsBus
        TransportMode.CAR -> Icons.Default.DirectionsCar
        TransportMode.TRAIN -> Icons.Default.Train
        TransportMode.TRAM -> Icons.Default.Tram
        TransportMode.SUBWAY -> Icons.Default.Subway
        TransportMode.STATIONARY -> Icons.Default.Person
        TransportMode.UNKNOWN -> Icons.Default.QuestionMark
        else -> Icons.Default.QuestionMark
    }
}

fun getTransportModeColor(mode: TransportMode): Color {
    return when (mode) {
        TransportMode.WALKING -> Color(0xFF4CAF50)
        TransportMode.CYCLING -> Color(0xFF2196F3)
        TransportMode.BUS -> Color(0xFFFF9800)
        TransportMode.CAR -> Color(0xFF9C27B0)
        TransportMode.TRAIN -> Color(0xFFF44336)
        TransportMode.TRAM -> Color(0xFF00BCD4)
        TransportMode.SUBWAY -> Color(0xFF795548)
        TransportMode.STATIONARY -> Color(0xFF607D8B)
        TransportMode.UNKNOWN -> Color(0xFF9E9E9E)
        else -> Color(0xFF9E9E9E)
    }
}

@Composable
fun DRIVING() {
    // Placeholder for DRIVING transport mode
}