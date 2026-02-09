@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)

package com.example.transportation_optimizer.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import com.example.transportation_optimizer.ui.screens.*

// ============================================================================
// SCREEN ROUTES — All screens in the app
// ============================================================================

object Routes {
    // Bottom nav screens (5 tabs)
    const val HOME = "home"
    const val TRAFFIC = "traffic"
    const val TRANSIT = "transit"
    const val ACTIVITY = "activity"       // Transport Mode Detection
    const val ANALYTICS = "analytics"     // Replaces old NetworkScreen

    // Full-screen flows (not in bottom nav)
    const val SEARCH = "search"
    const val ROUTE_PLANNER = "route_planner"
    const val NAVIGATION = "navigation"

    // Feature screens (accessible from Home or Settings)
    const val WEATHER = "weather"
    const val SENTIMENT = "sentiment"
    const val SETTINGS = "settings"
}

// ============================================================================
// BOTTOM NAV ITEMS — 5 tabs as specified in handoff
// ============================================================================

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : BottomNavItem(
        Routes.HOME, "Home",
        Icons.Filled.Home, Icons.Outlined.Home
    )
    data object Traffic : BottomNavItem(
        Routes.TRAFFIC, "Traffic",
        Icons.Filled.Traffic, Icons.Outlined.Traffic
    )
    data object Transit : BottomNavItem(
        Routes.TRANSIT, "Transit",
        Icons.Filled.DirectionsBus, Icons.Outlined.DirectionsBus
    )
    data object Activity : BottomNavItem(
        Routes.ACTIVITY, "Activity",
        Icons.AutoMirrored.Filled.DirectionsRun, Icons.AutoMirrored.Outlined.DirectionsRun
    )
    data object Analytics : BottomNavItem(
        Routes.ANALYTICS, "Analytics",
        Icons.Filled.BarChart, Icons.Outlined.BarChart
    )
}

val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Traffic,
    BottomNavItem.Transit,
    BottomNavItem.Activity,
    BottomNavItem.Analytics
)

// Set of routes that are bottom-nav tabs (used to determine when to show bottom bar)
private val bottomNavRoutes = bottomNavItems.map { it.route }.toSet()

// Full-screen routes where bottom bar and top bar are hidden
private val immersiveRoutes = setOf(Routes.NAVIGATION, Routes.SEARCH)

// ============================================================================
// MAIN APP SCAFFOLD — TransportApp
// ============================================================================

@Composable
fun TransportApp(viewModel: MainViewModel) {
    // Current screen route
    var currentRoute by remember { mutableStateOf(Routes.HOME) }

    // Navigation back stack for non-bottom-nav screens
    val backStack = remember { mutableStateListOf<String>() }

    // Navigate to a screen
    val navigateTo: (String) -> Unit = { route ->
        if (route in bottomNavRoutes) {
            // Bottom nav tap — clear back stack, go directly
            backStack.clear()
            currentRoute = route
        } else {
            // Push current route to back stack, navigate forward
            backStack.add(currentRoute)
            currentRoute = route
        }
    }

    // Navigate back
    val navigateBack: () -> Unit = {
        if (backStack.isNotEmpty()) {
            currentRoute = backStack.removeAt(backStack.lastIndex)
        } else {
            currentRoute = Routes.HOME
        }
    }

    // Determine UI visibility
    val isImmersive = currentRoute in immersiveRoutes
    val showBottomBar = currentRoute in bottomNavRoutes
    val showTopBar = !isImmersive

    // Collect navigation state to auto-switch to navigation screen
    val navigationState by viewModel.navigationState.collectAsState()
    LaunchedEffect(navigationState.isNavigating) {
        if (navigationState.isNavigating && currentRoute != Routes.NAVIGATION) {
            backStack.add(currentRoute)
            currentRoute = Routes.NAVIGATION
        }
    }

    Scaffold(
        topBar = {
            if (showTopBar) {
                TransportTopBar(
                    currentRoute = currentRoute,
                    canGoBack = backStack.isNotEmpty() && currentRoute !in bottomNavRoutes,
                    onBack = navigateBack,
                    onSettingsClick = { navigateTo(Routes.SETTINGS) },
                    onSearchClick = { navigateTo(Routes.SEARCH) }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                TransportBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateTo
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isImmersive) Modifier.padding(paddingValues)
                    else Modifier
                )
        ) {
            // Screen content with animated transitions
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    val isForward = targetState !in bottomNavRoutes ||
                            initialState !in bottomNavRoutes
                    if (isForward) {
                        (fadeIn(animationSpec = tween(250)) +
                                slideInHorizontally(
                                    initialOffsetX = { it / 4 },
                                    animationSpec = tween(250)
                                )) togetherWith
                                (fadeOut(animationSpec = tween(200)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { -it / 4 },
                                            animationSpec = tween(200)
                                        ))
                    } else {
                        fadeIn(animationSpec = tween(200)) togetherWith
                                fadeOut(animationSpec = tween(150))
                    }
                },
                label = "screen_transition"
            ) { route ->
                when (route) {
                    // ── Bottom Nav Screens ──
                    // These use CURRENT signatures (viewModel only).
                    // They will be updated when each screen is rewritten.
                    Routes.HOME -> HomeScreen(viewModel = viewModel)
                    Routes.TRAFFIC -> TrafficScreen(viewModel = viewModel)
                    Routes.TRANSIT -> TransitScreen(viewModel = viewModel)
                    Routes.ACTIVITY -> DetectionScreen(viewModel = viewModel)
                    Routes.ANALYTICS -> AnalyticsScreen(viewModel = viewModel)// placeholder until AnalyticsScreen is created

                    // ── Full-Screen Flows ──
                    // SearchScreen & RoutePlannerScreen don't exist yet — show placeholders
                    Routes.SEARCH -> PlaceholderScreen(
                        title = "Search",
                        subtitle = "SearchScreen will be built in Phase 3",
                        onBack = navigateBack
                    )
                    Routes.ROUTE_PLANNER -> {
                        val dest = viewModel.selectedDestination.collectAsState().value
                        if (dest != null) {
                            RoutePlannerScreen(
                                viewModel = viewModel,
                                destinationName = dest.name,
                                destinationLat = dest.latitude,
                                destinationLon = dest.longitude,
                                onStartNavigation = { mode ->
                                    // Find the matching planned route and start navigation
                                    val planned = viewModel.plannedRoutes.value.find { it.mode == mode }
                                    if (planned != null) {
                                        viewModel.startNavigation(planned)
                                    }
                                },
                                onBack = navigateBack
                            )
                        } else {
                            PlaceholderScreen(
                                title = "Route Planner",
                                subtitle = "Select a destination first",
                                onBack = navigateBack
                            )
                        }
                    } // placeholder until RoutePlannerScreen is created
                    Routes.NAVIGATION -> NavigationScreen(viewModel = viewModel)

                    // ── Feature Screens ──
                    Routes.WEATHER -> WeatherScreen(viewModel = viewModel)
                    Routes.SENTIMENT -> SentimentScreen(viewModel = viewModel)
                    Routes.SETTINGS -> PlaceholderScreen(
                        title = "Settings",
                        subtitle = "SettingsScreen will be built in Phase 4",
                        onBack = navigateBack
                    )
                }
            }
        }
    }
}

// ============================================================================
// PLACEHOLDER SCREEN — For screens not yet created
// ============================================================================

@Composable
fun PlaceholderScreen(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Construction,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Go Back")
        }
    }
}

// ============================================================================
// TOP APP BAR — Context-aware with back button, search, settings
// ============================================================================

@Composable
private fun TransportTopBar(
    currentRoute: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    val title = getScreenTitle(currentRoute)
    val subtitle = getScreenSubtitle(currentRoute)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button (only for non-bottom-nav screens)
            if (canGoBack) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(4.dp))
            }

            // App icon + title
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                ElectricBlue
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    getScreenIcon(currentRoute),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Search button (only on Home)
            if (currentRoute == Routes.HOME) {
                IconButton(onClick = onSearchClick) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Settings button (on bottom nav screens)
            if (currentRoute in bottomNavRoutes) {
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ============================================================================
// BOTTOM NAVIGATION BAR — 5 tabs with animated indicator
// ============================================================================

@Composable
private fun TransportBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavItems.forEach { item ->
                val isSelected = currentRoute == item.route
                BottomNavTab(
                    item = item,
                    isSelected = isSelected,
                    onClick = { onNavigate(item.route) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavTab(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        animationSpec = tween(250),
        label = "tab_color"
    )
    val animatedBgAlpha by animateFloatAsState(
        targetValue = if (isSelected) 0.12f else 0f,
        animationSpec = tween(250),
        label = "tab_bg"
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.9f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tab_scale"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = animatedBgAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.title,
            tint = animatedColor,
            modifier = Modifier.size((24 * animatedScale).dp)
        )
        Text(
            text = item.title,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = animatedColor,
            maxLines = 1
        )
        // Active indicator dot
        AnimatedVisibility(
            visible = isSelected,
            enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = scaleOut()
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

// ============================================================================
// HELPER FUNCTIONS — Screen metadata
// ============================================================================

private fun getScreenTitle(route: String): String = when (route) {
    Routes.HOME -> "TransportOptimizer"
    Routes.TRAFFIC -> "Traffic"
    Routes.TRANSIT -> "Transit"
    Routes.ACTIVITY -> "Activity"
    Routes.ANALYTICS -> "Analytics"
    Routes.SEARCH -> "Search"
    Routes.ROUTE_PLANNER -> "Route Planner"
    Routes.NAVIGATION -> "Navigation"
    Routes.WEATHER -> "Weather"
    Routes.SENTIMENT -> "Sentiment"
    Routes.SETTINGS -> "Settings"
    else -> "TransportOptimizer"
}

private fun getScreenSubtitle(route: String): String = when (route) {
    Routes.HOME -> "Dashboard & Overview"
    Routes.TRAFFIC -> "Real-time Traffic Analytics"
    Routes.TRANSIT -> "GTFS Public Transit"
    Routes.ACTIVITY -> "Transport Mode Detection"
    Routes.ANALYTICS -> "Personal Travel Stats"
    Routes.SEARCH -> "Where do you want to go?"
    Routes.ROUTE_PLANNER -> "Compare Routes & Modes"
    Routes.NAVIGATION -> "Turn-by-Turn Directions"
    Routes.WEATHER -> "Weather Impact Analysis"
    Routes.SENTIMENT -> "Community Traffic Reports"
    Routes.SETTINGS -> "Preferences & Configuration"
    else -> "Network Analysis & Optimization"
}

private fun getScreenIcon(route: String): ImageVector = when (route) {
    Routes.HOME -> Icons.Default.Home
    Routes.TRAFFIC -> Icons.Default.Traffic
    Routes.TRANSIT -> Icons.Default.DirectionsBus
    Routes.ACTIVITY -> Icons.AutoMirrored.Filled.DirectionsRun
    Routes.ANALYTICS -> Icons.Default.BarChart
    Routes.SEARCH -> Icons.Default.Search
    Routes.ROUTE_PLANNER -> Icons.AutoMirrored.Filled.AltRoute
    Routes.NAVIGATION -> Icons.Default.Navigation
    Routes.WEATHER -> Icons.Default.Cloud
    Routes.SENTIMENT -> Icons.Default.Forum
    Routes.SETTINGS -> Icons.Default.Settings
    else -> Icons.Default.DirectionsCar
}