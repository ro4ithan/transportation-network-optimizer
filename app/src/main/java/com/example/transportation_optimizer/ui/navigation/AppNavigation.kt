@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.ui.screens.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import androidx.compose.material3.ExperimentalMaterial3Api

// ============================================
// Navigation Items
// ============================================

sealed class NavItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val activeIcon: ImageVector
) {
    data object Home : NavItem("home", "Home", Icons.Default.Home, Icons.Default.Home)
    data object Optimize : NavItem("optimize", "Optimize", Icons.Default.Route, Icons.Default.Route)
    data object Network : NavItem("network", "Network", Icons.Default.Hub, Icons.Default.Hub)
    data object Tracking : NavItem("tracking", "Track", Icons.Default.MyLocation, Icons.Default.MyLocation)
    data object Traffic : NavItem("traffic", "Traffic", Icons.Default.Traffic, Icons.Default.Traffic)
}

val navItems = listOf(
    NavItem.Home,
    NavItem.Optimize,
    NavItem.Network,
    NavItem.Tracking,
    NavItem.Traffic
)

// ============================================
// Main App Scaffold
// ============================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransportApp(viewModel: MainViewModel) {
    var currentRoute by remember { mutableStateOf("home") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1E88E5), Color(0xFF0D47A1))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                "TransportOptimizer",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0D47A1)
                            )
                            Text(
                                "Network Analysis & Optimization",
                                fontSize = 11.sp,
                                color = Color(0xFF64B5F6)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadSampleData() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Reload Data",
                            tint = Color(0xFF0D47A1)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            TransportBottomBar(
                currentRoute = currentRoute,
                onNavigate = { currentRoute = it }
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(300)
                    ) togetherWith fadeOut(animationSpec = tween(200))
                },
                label = "screen_transition"
            ) { route ->
                when (route) {
                    "home" -> HomeScreen(viewModel)
                    "optimize" -> OptimizeScreen(viewModel)
                    "network" -> NetworkScreen(viewModel)
                    "tracking" -> TrackingScreen(viewModel)
                    "traffic" -> TrafficScreen(viewModel)
                }
            }
        }
    }
}

// ============================================
// Bottom Navigation Bar
// ============================================

@Composable
fun TransportBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp),
        color = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { item ->
                val isSelected = currentRoute == item.route
                BottomNavItem(
                    item = item,
                    isSelected = isSelected,
                    onClick = { onNavigate(item.route) }
                )
            }
        }
    }
}

@Composable
fun BottomNavItem(
    item: NavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF0D47A1).copy(alpha = 0.12f) else Color.Transparent,
        animationSpec = tween(300),
        label = "bg_color"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF0D47A1) else Color(0xFFBDBDBD),
        animationSpec = tween(300),
        label = "icon_color"
    )

    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(horizontal = 4.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                if (isSelected) item.activeIcon else item.icon,
                contentDescription = item.title,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                item.title,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = iconColor
            )
        }
    }
}