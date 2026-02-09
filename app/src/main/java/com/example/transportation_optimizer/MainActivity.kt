package com.example.transportation_optimizer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.preference.PreferenceManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.example.transportation_optimizer.model.TransportMode
import com.example.transportation_optimizer.ui.screens.*
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import org.osmdroid.config.Configuration
import androidx.compose.animation.animateColorAsState

// ====
// MAIN ACTIVITY — Entry point with permissions + OSMDroid config
// ====

class MainActivity : ComponentActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            fetchLastKnownLocation()
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // OSMDroid configuration — MUST be done before any MapView is created
        Configuration.getInstance().load(
            applicationContext,
            PreferenceManager.getDefaultSharedPreferences(applicationContext)
        )
        Configuration.getInstance().userAgentValue = packageName

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Check and request location permissions
        when {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                fetchLastKnownLocation()
            }
            else -> {
                locationPermissionRequest.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }

        setContent {
            TransportOptimizationTheme {
                TransportOptimizerApp()
            }
        }
    }

    private fun fetchLastKnownLocation() {
        try {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        initialLat = it.latitude
                        initialLon = it.longitude
                    }
                }
            }
        } catch (_: SecurityException) { }
    }

    companion object {
        var initialLat: Double = 43.6532  // Toronto default
        var initialLon: Double = -79.3832
    }
}

// ====
// APP SCREENS — Navigation routes
// ====

enum class AppScreen(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    // Bottom nav tabs (5)
    HOME("home", "Home", Icons.Outlined.Home, Icons.Filled.Home),
    TRAFFIC("traffic", "Traffic", Icons.Outlined.Traffic, Icons.Filled.Traffic),
    TRANSIT("transit", "Transit", Icons.Outlined.DirectionsBus, Icons.Filled.DirectionsBus),
    ACTIVITY("activity", "Activity", Icons.AutoMirrored.Outlined.DirectionsRun, Icons.AutoMirrored.Filled.DirectionsRun),
    ANALYTICS("analytics", "Analytics", Icons.Outlined.BarChart, Icons.Filled.BarChart),

    // Sub-screens (not in bottom nav)
    SEARCH("search", "Search", Icons.Default.Search, Icons.Default.Search),
    ROUTE_PLANNER("route_planner", "Route Planner", Icons.Default.Route, Icons.Default.Route),
    NAVIGATION("navigation", "Navigation", Icons.Default.Navigation, Icons.Default.Navigation),
    WEATHER("weather", "Weather", Icons.Default.Cloud, Icons.Default.Cloud),
    SENTIMENT("sentiment", "Sentiment", Icons.Default.Forum, Icons.Default.Forum),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings, Icons.Filled.Settings)
}

val bottomNavScreens = listOf(
    AppScreen.HOME,
    AppScreen.TRAFFIC,
    AppScreen.TRANSIT,
    AppScreen.ACTIVITY,
    AppScreen.ANALYTICS
)

// ====
// MAIN APP COMPOSABLE
// ====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransportOptimizerApp() {
    val viewModel: MainViewModel = viewModel()
    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    val isLoading by viewModel.isLoading.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // State for route planner destination (passed from search or home)
    var destinationName by remember { mutableStateOf("") }
    var destinationLat by remember { mutableDoubleStateOf(0.0) }
    var destinationLon by remember { mutableDoubleStateOf(0.0) }

    // Initialize location from Activity companion
    LaunchedEffect(Unit) {
        viewModel.updateLocation(MainActivity.initialLat, MainActivity.initialLon)
        // Don't load all data eagerly — let each screen load its own data
    }

    // Navigation callbacks
    val onNavigateToSearch: () -> Unit = { currentScreen = AppScreen.SEARCH }
    val onNavigateToWeather: () -> Unit = { currentScreen = AppScreen.WEATHER }
    val onNavigateToSettings: () -> Unit = { currentScreen = AppScreen.SETTINGS }
    val onNavigateToTraffic: () -> Unit = { currentScreen = AppScreen.TRAFFIC }
    val onNavigateToTransit: () -> Unit = { currentScreen = AppScreen.TRANSIT }
    val onNavigateBack: () -> Unit = { currentScreen = AppScreen.HOME }

    val isSubScreen = currentScreen !in bottomNavScreens

    Scaffold(
        topBar = {
            if (isSubScreen && currentScreen != AppScreen.ROUTE_PLANNER) {
                TopAppBar(
                    title = {
                        Text(
                            text = currentScreen.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(24.dp)
                                    .padding(end = 8.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        bottomBar = {
            if (!isSubScreen) {
                TransportBottomNavBar(
                    currentScreen = currentScreen,
                    onNavigate = { currentScreen = it }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Screen content with animated transitions
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    if (targetState in bottomNavScreens && initialState in bottomNavScreens) {
                        fadeIn(animationSpec = tween(250)) togetherWith
                                fadeOut(animationSpec = tween(200))
                    } else if (targetState in bottomNavScreens) {
                        (fadeIn(tween(300)) + slideInVertically { -it / 4 }) togetherWith
                                (fadeOut(tween(200)) + slideOutVertically { it / 4 })
                    } else {
                        (fadeIn(tween(300)) + slideInVertically { it / 4 }) togetherWith
                                (fadeOut(tween(200)) + slideOutVertically { -it / 4 })
                    }
                },
                label = "screen_transition"
            ) { screen ->
                when (screen) {
                    // Bottom nav screens
                    AppScreen.HOME -> HomeScreen(
                        viewModel = viewModel,
                        onSearchClick = onNavigateToSearch,
                        onTrafficClick = onNavigateToTraffic,
                        onTransitClick = onNavigateToTransit,
                        onWeatherClick = onNavigateToWeather,
                        onSettingsClick = onNavigateToSettings,
                        onNavigateToRoute = { lat, lon, name ->
                            destinationLat = lat
                            destinationLon = lon
                            destinationName = name
                            currentScreen = AppScreen.ROUTE_PLANNER
                        }
                    )
                    AppScreen.TRAFFIC -> TrafficScreen(viewModel = viewModel)
                    AppScreen.TRANSIT -> TransitScreen(viewModel = viewModel)
                    AppScreen.ACTIVITY -> DetectionScreen(viewModel = viewModel)
                    AppScreen.ANALYTICS -> AnalyticsScreen(viewModel = viewModel)

                    // Sub-screens
                    AppScreen.SEARCH -> SearchScreen(
                        viewModel = viewModel,
                        onBackPress = onNavigateBack,
                        onPlaceSelected = { result ->
                            destinationLat = result.latitude
                            destinationLon = result.longitude
                            destinationName = result.name.split(",").firstOrNull()?.trim() ?: result.name
                            currentScreen = AppScreen.ROUTE_PLANNER
                        }
                    )
                    AppScreen.ROUTE_PLANNER -> RoutePlannerScreen(
                        viewModel = viewModel,
                        destinationName = destinationName,
                        destinationLat = destinationLat,
                        destinationLon = destinationLon,
                        onStartNavigation = { _: TransportMode ->
                            currentScreen = AppScreen.NAVIGATION
                        },
                        onBack = onNavigateBack
                    )
                    AppScreen.NAVIGATION -> NavigationScreen(
                        viewModel = viewModel
                    )
                    AppScreen.WEATHER -> WeatherScreen(viewModel = viewModel)
                    AppScreen.SENTIMENT -> SentimentScreen(viewModel = viewModel)
                    AppScreen.SETTINGS -> SettingsScreen(viewModel = viewModel)
                }
            }

            // Global status snackbar
            AnimatedVisibility(
                visible = statusMessage.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (statusMessage.contains("Error", ignoreCase = true))
                            ErrorRed else ElectricBlue
                    ),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = when {
                                    statusMessage.contains("Error", ignoreCase = true) -> Icons.Default.Error
                                    statusMessage.contains("✓") -> Icons.Default.CheckCircle
                                    else -> Icons.Default.Info
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = statusMessage,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Error snackbar
            AnimatedVisibility(
                visible = errorMessage != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = ErrorRed)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage ?: "",
                            color = Color.White,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearError() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ====
// BOTTOM NAVIGATION BAR — 5 tabs: Home, Traffic, Transit, Activity, Analytics
// ====

@Composable
fun TransportBottomNavBar(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavScreens.forEach { screen ->
                val isSelected = currentScreen == screen
                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(300),
                    label = "nav_color_${screen.route}"
                )

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (isSelected) Modifier.background(
                                ElectricBlue.copy(alpha = 0.1f)
                            ) else Modifier
                        )
                        .clickable { onNavigate(screen) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isSelected) screen.selectedIcon else screen.icon,
                        contentDescription = screen.title,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = screen.title,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = iconColor
                    )
                }
            }
        }
    }
}