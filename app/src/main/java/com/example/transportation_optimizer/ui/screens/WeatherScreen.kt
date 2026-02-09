@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.repository.TransportRepository
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk

// ====================================================================
// 🌤️ WEATHER SCREEN - Current + Forecast + Road Conditions + Travel Impact
// ====================================================================

@Composable
fun WeatherScreen(viewModel: MainViewModel) {
    val weather by viewModel.weather.collectAsState()
    val weatherImpact by viewModel.weatherImpact.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()

    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var forecast by remember { mutableStateOf<List<WeatherCondition>>(emptyList()) }
    var isForecastLoading by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableLongStateOf(0L) }
    var showAlertDialog by remember { mutableStateOf(false) }
    var activeAlerts by remember { mutableStateOf<List<WeatherAlert>>(emptyList()) }

    // Auto-load weather on first composition
    LaunchedEffect(Unit) {
        if (weather == null) {
            viewModel.loadWeather()
        }
    }

    // Generate alerts whenever weather changes
    LaunchedEffect(weather) {
        weather?.let { w ->
            activeAlerts = generateWeatherAlerts(w)
            lastUpdated = System.currentTimeMillis()
        }
    }

    // Alert dialog
    if (showAlertDialog && activeAlerts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showAlertDialog = false },
            confirmButton = {
                TextButton(onClick = { showAlertDialog = false }) {
                    Text("Got it", fontWeight = FontWeight.Bold)
                }
            },
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = Amber,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    "Active Weather Alerts (${activeAlerts.size})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    activeAlerts.forEach { alert ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(alert.icon, fontSize = 20.sp)
                            Column {
                                Text(
                                    alert.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = alert.color
                                )
                                Text(
                                    alert.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // Hero Section
            item {
                WeatherHeroSection(
                    weather = weather,
                    impact = weatherImpact,
                    isLoading = isLoading,
                    lastUpdated = lastUpdated,
                    alertCount = activeAlerts.size,
                    onAlertClick = { if (activeAlerts.isNotEmpty()) showAlertDialog = true }
                )
            }

            // Quick Stats Row
            if (weather != null) {
                item {
                    WeatherQuickStats(weather = weather!!)
                }
            }

            // Alert Banner (if any)
            if (activeAlerts.isNotEmpty() && weather != null) {
                item {
                    AlertBanner(
                        alerts = activeAlerts,
                        onClick = { showAlertDialog = true }
                    )
                }
            }

            // Tab Row
            item {
                WeatherTabRow(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        selectedTab = tab
                        if (tab == 1 && forecast.isEmpty() && !isForecastLoading) {
                            scope.launch {
                                isForecastLoading = true
                                try {
                                    forecast = TransportRepository.getWeatherForecast(
                                        currentLat, currentLon
                                    )
                                } catch (_: Exception) { }
                                isForecastLoading = false
                            }
                        }
                    }
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    if (weather != null) {
                        item { RoadConditionsCard(weather = weather!!) }
                        item { TrafficImpactCard(impact = weatherImpact, weather = weather!!) }
                        item { TravelPlanningCard(weather = weather!!, impact = weatherImpact) }
                        item { DrivingRecommendationsCard(weather = weather!!, impact = weatherImpact) }
                    } else if (!isLoading) {
                        item { WeatherEmptyState(onLoad = { viewModel.loadWeather() }) }
                    }
                }
                1 -> {
                    if (isForecastLoading) {
                        item { ForecastLoadingState() }
                    } else if (forecast.isNotEmpty()) {
                        item { HourlyForecastTimeline(forecast = forecast.take(16)) }
                        item { DailyForecastSection(forecast = forecast) }
                        item { ForecastTravelWindows(forecast = forecast) }
                    } else if (weather != null) {
                        item {
                            ForecastEmptyState(
                                onLoad = {
                                    scope.launch {
                                        isForecastLoading = true
                                        try {
                                            forecast = TransportRepository.getWeatherForecast(
                                                currentLat, currentLon
                                            )
                                        } catch (_: Exception) { }
                                        isForecastLoading = false
                                    }
                                }
                            )
                        }
                    } else {
                        item { WeatherEmptyState(onLoad = { viewModel.loadWeather() }) }
                    }
                }
                2 -> {
                    if (weather != null) {
                        item { ModeWeatherImpactSection(weather = weather!!, impact = weatherImpact) }
                        item { VisibilityDetailCard(weather = weather!!) }
                        item { WindDetailCard(weather = weather!!) }
                        item { PrecipitationDetailCard(weather = weather!!) }
                    } else if (!isLoading) {
                        item { WeatherEmptyState(onLoad = { viewModel.loadWeather() }) }
                    }
                }
            }

            // Error message
            if (errorMessage != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.08f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                errorMessage ?: "",
                                fontSize = 13.sp,
                                color = ErrorRed
                            )
                        }
                    }
                }
            }
        }

        // Refresh FAB
        FloatingActionButton(
            onClick = {
                viewModel.loadWeather()
                if (forecast.isNotEmpty()) {
                    scope.launch {
                        isForecastLoading = true
                        try {
                            forecast = TransportRepository.getWeatherForecast(currentLat, currentLon)
                        } catch (_: Exception) { }
                        isForecastLoading = false
                    }
                }
            },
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
                Icon(Icons.Default.Refresh, contentDescription = "Refresh weather")
            }
        }
    }
}

// ====================================================================
// DATA CLASSES
// ====================================================================

data class WeatherAlert(
    val icon: String,
    val title: String,
    val description: String,
    val severity: AlertSeverity,
    val color: Color
)

enum class AlertSeverity { LOW, MODERATE, HIGH, SEVERE }

data class TravelWindow(
    val timeLabel: String,
    val condition: WeatherType,
    val temperature: Double,
    val impact: Double,
    val recommendation: String
)

// ====================================================================
// 🎯 HERO SECTION
// ====================================================================

@Composable
private fun WeatherHeroSection(
    weather: WeatherCondition?,
    impact: Double,
    isLoading: Boolean,
    lastUpdated: Long,
    alertCount: Int,
    onAlertClick: () -> Unit
) {
    val gradient = if (weather != null) {
        weatherGradientColors(weather.condition)
    } else {
        listOf(ElectricBlue.copy(alpha = 0.8f), ElectricBlue.copy(alpha = 0.4f), MaterialTheme.colorScheme.background)
    }

    val pulseAnim = rememberInfiniteTransition(label = "weather_pulse")
    val pulseAlpha by pulseAnim.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = gradient.map { it.copy(alpha = it.alpha * pulseAlpha) }
                )
            )
            .padding(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Title row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Weather",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (lastUpdated > 0) {
                        val timeAgo = formatTimeAgo(lastUpdated)
                        Text(
                            "Updated $timeAgo",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    } else {
                        Text(
                            "Real-time conditions",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
                if (alertCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Amber.copy(alpha = 0.2f),
                        modifier = Modifier.clickable { onAlertClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Amber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "$alertCount ALERT${if (alertCount > 1) "S" else ""}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Amber
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isLoading && weather == null) {
                // Loading state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Fetching weather data...",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            } else if (weather != null) {
                // Main weather display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            weatherEmoji(weather.condition),
                            fontSize = 64.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            weatherLabel(weather.condition),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (weather.precipitation > 0) {
                            Text(
                                "${"%.1f".format(weather.precipitation)} mm precipitation",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${"%.0f".format(weather.temperature)}°",
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Celsius",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        // Travel safety indicator
                        val safetyPct = (impact * 100).toInt()
                        val safetyColor = when {
                            safetyPct >= 80 -> SuccessGreen
                            safetyPct >= 60 -> Amber
                            safetyPct >= 40 -> CyclingColor
                            else -> ErrorRed
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(safetyColor)
                                )
                                Text(
                                    "${safetyPct}% safe",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                // No data state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌤️", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "No weather data yet",
                            fontSize = 15.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// 📊 QUICK STATS ROW
// ====================================================================

@Composable
private fun WeatherQuickStats(weather: WeatherCondition) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickStatChip(
            icon = Icons.Default.WaterDrop,
            value = "${"%.0f".format(weather.humidity)}%",
            label = "Humidity",
            color = DrivingColor,
            modifier = Modifier.weight(1f)
        )
        QuickStatChip(
            icon = Icons.Default.Air,
            value = "${"%.0f".format(weather.windSpeed)}",
            label = "km/h Wind",
            color = Teal,
            modifier = Modifier.weight(1f)
        )
        QuickStatChip(
            icon = Icons.Default.Visibility,
            value = "${"%.1f".format(weather.visibility)}",
            label = "km Vis.",
            color = TransitColor,
            modifier = Modifier.weight(1f)
        )
        QuickStatChip(
            icon = Icons.Default.Thermostat,
            value = feelsLikeTemp(weather),
            label = "Feels",
            color = tempColor(weather.temperature),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickStatChip(
    icon: ImageVector,
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = color,
                maxLines = 1
            )
            Text(
                label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

// ====================================================================
// ⚠️ ALERT BANNER
// ====================================================================

@Composable
private fun AlertBanner(
    alerts: List<WeatherAlert>,
    onClick: () -> Unit
) {
    val topAlert = alerts.maxByOrNull { it.severity.ordinal } ?: return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (topAlert.severity) {
                AlertSeverity.SEVERE -> ErrorRed.copy(alpha = 0.1f)
                AlertSeverity.HIGH -> CyclingColor.copy(alpha = 0.1f)
                AlertSeverity.MODERATE -> Amber.copy(alpha = 0.1f)
                AlertSeverity.LOW -> DrivingColor.copy(alpha = 0.08f)
            }
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(topAlert.icon, fontSize = 24.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    topAlert.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = topAlert.color
                )
                Text(
                    topAlert.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (alerts.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = topAlert.color.copy(alpha = 0.15f)
                ) {
                    Text(
                        "+${alerts.size - 1}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = topAlert.color
                    )
                }
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ====================================================================
// 📑 TAB ROW
// ====================================================================

@Composable
private fun WeatherTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("Conditions", "Forecast", "Details")
    ScrollableTabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = ElectricBlue,
        edgePadding = 16.dp
    ) {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                text = {
                    Text(
                        title,
                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp
                    )
                },
                icon = {
                    Icon(
                        when (index) {
                            0 -> Icons.Outlined.Cloud
                            1 -> Icons.Outlined.CalendarMonth
                            else -> Icons.Outlined.Analytics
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
// 🛣️ ROAD CONDITIONS CARD
// ====================================================================

@Composable
private fun RoadConditionsCard(weather: WeatherCondition) {
    val roadInfo = getRoadInfo(weather.roadSurfaceCondition)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(roadInfo.emoji, fontSize = 28.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Road Surface",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = roadInfo.color.copy(alpha = 0.12f)
                    ) {
                        Text(
                            weather.roadSurfaceCondition.name.replace("_", " "),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = roadInfo.color
                        )
                    }
                }
                // Safety ring
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(roadInfo.color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        roadInfo.safetyLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = roadInfo.color,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                roadInfo.description,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Speed recommendation
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = roadInfo.color.copy(alpha = 0.06f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Speed,
                        contentDescription = null,
                        tint = roadInfo.color,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        roadInfo.speedAdvice,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = roadInfo.color
                    )
                }
            }
        }
    }
}

// ====================================================================
// 📈 TRAFFIC IMPACT CARD
// ====================================================================

@Composable
private fun TrafficImpactCard(impact: Double, weather: WeatherCondition) {
    val impactPct = (impact * 100).toInt()
    val impactColor = when {
        impactPct >= 80 -> SuccessGreen
        impactPct >= 60 -> Amber
        impactPct >= 40 -> CyclingColor
        else -> ErrorRed
    }
    val impactLabel = when {
        impactPct >= 80 -> "Minimal Impact"
        impactPct >= 60 -> "Moderate Impact"
        impactPct >= 40 -> "Significant Impact"
        else -> "Severe Impact"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Traffic,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Traffic Impact Score",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Score display
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(impactColor.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(impactColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "$impactPct%",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = impactColor
                            )
                            Text(
                                "Safe",
                                fontSize = 10.sp,
                                color = impactColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = impactColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            impactLabel,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = impactColor
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Breakdown items
                    ImpactBreakdownRow("Temperature", tempImpactLabel(weather.temperature), tempImpactColor(weather.temperature))
                    ImpactBreakdownRow("Condition", weatherLabel(weather.condition), conditionImpactColor(weather.condition))
                    ImpactBreakdownRow("Wind", windImpactLabel(weather.windSpeed), windImpactColor(weather.windSpeed))
                    ImpactBreakdownRow("Visibility", visibilityImpactLabel(weather.visibility), visibilityImpactColor(weather.visibility))
                    ImpactBreakdownRow("Road", weather.roadSurfaceCondition.name.replace("_", " "), roadImpactColor(weather.roadSurfaceCondition))
                }
            }
        }
    }
}

@Composable
private fun ImpactBreakdownRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                value,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

// ====================================================================
// 🚗 TRAVEL PLANNING CARD
// ====================================================================

@Composable
private fun TravelPlanningCard(weather: WeatherCondition, impact: Double) {
    val delayMinutes = estimateWeatherDelay(weather, impact)
    val bestMode = recommendBestMode(weather)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ElectricBlue.copy(alpha = 0.06f)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Route,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Travel Planning",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Delay estimate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TravelPlanChip(
                    icon = Icons.Default.AccessTime,
                    title = "Est. Delay",
                    value = if (delayMinutes > 0) "+${delayMinutes} min" else "None",
                    color = if (delayMinutes > 10) ErrorRed
                    else if (delayMinutes > 5) Amber
                    else SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                TravelPlanChip(
                    icon = bestMode.second,
                    title = "Best Mode",
                    value = bestMode.first,
                    color = bestMode.third,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Advice text
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = Amber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        generateTravelAdvice(weather, impact, delayMinutes),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TravelPlanChip(
    icon: ImageVector,
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Column {
                Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
            }
        }
    }
}

// ====================================================================
// 🚗 DRIVING RECOMMENDATIONS CARD
// ====================================================================

@Composable
private fun DrivingRecommendationsCard(weather: WeatherCondition, impact: Double) {
    val recommendations = generateRecommendations(weather, impact)
    if (recommendations.isEmpty()) return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = DrivingColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Safety Recommendations",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            recommendations.forEachIndexed { index, rec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (index < recommendations.size - 1)
                                Modifier.padding(bottom = 8.dp)
                            else Modifier
                        ),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(rec.icon, fontSize = 18.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            rec.title,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            rec.detail,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = rec.severityColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            rec.severityLabel,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = rec.severityColor
                        )
                    }
                }
                if (index < recommendations.size - 1) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        modifier = Modifier.padding(start = 32.dp)
                    )
                }
            }
        }
    }
}

// ====================================================================
// ⏰ HOURLY FORECAST TIMELINE
// ====================================================================

@Composable
private fun HourlyForecastTimeline(forecast: List<WeatherCondition>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Hourly Forecast",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(forecast) { index, item ->
                    val hourLabel = formatHour(item.timestamp)
                    val isNow = index == 0

                    Column(
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isNow) ElectricBlue.copy(alpha = 0.08f)
                                else Color.Transparent
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (isNow) "Now" else hourLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal,
                            color = if (isNow) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            weatherEmoji(item.condition),
                            fontSize = 24.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${"%.0f".format(item.temperature)}°",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = tempColor(item.temperature)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (item.precipitation > 0) {
                            Text(
                                "${"%.1f".format(item.precipitation)}mm",
                                fontSize = 9.sp,
                                color = DrivingColor
                            )
                        } else {
                            Text(
                                "${"%.0f".format(item.windSpeed)}km/h",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        // Impact dot
                        val itemImpact = calculateSimpleImpact(item)
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        itemImpact >= 0.8 -> SuccessGreen
                                        itemImpact >= 0.6 -> Amber
                                        itemImpact >= 0.4 -> CyclingColor
                                        else -> ErrorRed
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    SuccessGreen to "Good",
                    Amber to "Fair",
                    CyclingColor to "Poor",
                    ErrorRed to "Bad"
                ).forEach { (color, label) ->
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ====================================================================
// 📅 DAILY FORECAST SECTION
// ====================================================================

@Composable
private fun DailyForecastSection(forecast: List<WeatherCondition>) {
    val dailyData = groupByDay(forecast)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = TransitColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "5-Day Forecast",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            dailyData.forEach { day ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        day.dayLabel,
                        fontSize = 13.sp,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (day.isToday) ElectricBlue else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(44.dp)
                    )
                    Text(
                        weatherEmoji(day.dominantCondition),
                        fontSize = 20.sp
                    )
                    // Temp range bar
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${"%.0f".format(day.minTemp)}°",
                                fontSize = 12.sp,
                                color = DrivingColor
                            )
                            Text(
                                "${"%.0f".format(day.maxTemp)}°",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ErrorRed
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            val range = 50.0 // -10 to 40 range
                            val startFraction = ((day.minTemp + 10) / range).coerceIn(0.0, 1.0)
                            val endFraction = ((day.maxTemp + 10) / range).coerceIn(0.0, 1.0)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(endFraction.toFloat())
                                    .padding(start = (startFraction * 100).dp.coerceAtMost(200.dp))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(DrivingColor, Amber, ErrorRed)
                                        )
                                    )
                            )
                        }
                    }
                    // Precipitation
                    if (day.totalPrecipitation > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = DrivingColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                "${"%.1f".format(day.totalPrecipitation)}",
                                fontSize = 10.sp,
                                color = DrivingColor
                            )
                        }
                    }
                    // Travel impact dot
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    day.avgImpact >= 0.8 -> SuccessGreen
                                    day.avgImpact >= 0.6 -> Amber
                                    day.avgImpact >= 0.4 -> CyclingColor
                                    else -> ErrorRed
                                }
                            )
                    )
                }
            }
        }
    }
}

// ====================================================================
// 🟢 BEST TRAVEL WINDOWS
// ====================================================================

@Composable
private fun ForecastTravelWindows(forecast: List<WeatherCondition>) {
    val windows = findBestTravelWindows(forecast)
    if (windows.isEmpty()) return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.06f)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Best Travel Windows",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            windows.take(5).forEach { window ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(weatherEmoji(window.condition), fontSize = 18.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            window.timeLabel,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            window.recommendation,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${"%.0f".format(window.temperature)}°",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = tempColor(window.temperature)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SuccessGreen.copy(alpha = 0.12f)
                    ) {
                        Text(
                            "${"%.0f".format(window.impact * 100)}%",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// 🚶 MODE WEATHER IMPACT SECTION (Details Tab)
// ====================================================================

@Composable
private fun ModeWeatherImpactSection(weather: WeatherCondition, impact: Double) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.CompareArrows,
                    contentDescription = null,
                    tint = TransitColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Impact by Transport Mode",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val modes = listOf(
                ModeWeatherData("Driving", Icons.Default.DirectionsCar, ErrorRed, calculateModeImpact(weather, "drive")),
                ModeWeatherData("Walking", Icons.Default.DirectionsWalk, WalkingColor, calculateModeImpact(weather, "walk")),
                ModeWeatherData("Cycling", Icons.Default.PedalBike, CyclingColor, calculateModeImpact(weather, "cycle")),
                ModeWeatherData("Bus", Icons.Default.DirectionsBus, DrivingColor, calculateModeImpact(weather, "bus")),
                ModeWeatherData("Train", Icons.Default.Train, TransitColor, calculateModeImpact(weather, "train")),
                ModeWeatherData("Subway", Icons.Default.Subway, NavyBlue, calculateModeImpact(weather, "subway"))
            )

            modes.sortedByDescending { it.suitability }.forEach { mode ->
                val suitPct = (mode.suitability * 100).toInt()
                val suitColor = when {
                    suitPct >= 80 -> SuccessGreen
                    suitPct >= 60 -> Amber
                    suitPct >= 40 -> CyclingColor
                    else -> ErrorRed
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        mode.icon,
                        contentDescription = null,
                        tint = mode.color,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        mode.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.width(64.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LinearProgressIndicator(
                        progress = { mode.suitability.toFloat() },
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = suitColor,
                        trackColor = suitColor.copy(alpha = 0.1f)
                    )
                    Text(
                        "$suitPct%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = suitColor,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "Subway and train are least affected by weather. Walking and cycling are most exposed.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
// ====================================================================
// HELPER DATA CLASSES
// ====================================================================

private data class RoadInfo(
    val emoji: String,
    val color: Color,
    val safetyLabel: String,
    val description: String,
    val speedAdvice: String
)

private data class Recommendation(
    val icon: String,
    val title: String,
    val detail: String,
    val severityColor: Color,
    val severityLabel: String
)

private data class DayForecast(
    val dayLabel: String,
    val isToday: Boolean,
    val dominantCondition: WeatherType,
    val minTemp: Double,
    val maxTemp: Double,
    val totalPrecipitation: Double,
    val avgImpact: Double
)

private data class ModeWeatherData(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val suitability: Double
)

// ====================================================================
// HELPER FUNCTIONS
// ====================================================================

private fun weatherEmoji(condition: WeatherType): String = when (condition) {
    WeatherType.CLEAR -> "☀️"
    WeatherType.CLOUDY -> "☁️"
    WeatherType.RAIN -> "🌧️"
    WeatherType.SNOW -> "❄️"
    WeatherType.FOG -> "🌫️"
    WeatherType.STORM -> "⛈️"
    WeatherType.WIND -> "💨"
    WeatherType.HAIL -> "🌨️"
    WeatherType.SLEET -> "🌨️"
    WeatherType.DRIZZLE -> "🌦️"
    else -> "🌤️"
}

private fun weatherLabel(condition: WeatherType): String = when (condition) {
    WeatherType.CLEAR -> "Clear Sky"
    WeatherType.CLOUDY -> "Cloudy"
    WeatherType.RAIN -> "Rainy"
    WeatherType.SNOW -> "Snowy"
    WeatherType.FOG -> "Foggy"
    WeatherType.STORM -> "Stormy"
    WeatherType.WIND -> "Windy"
    WeatherType.HAIL -> "Hail"
    WeatherType.SLEET -> "Sleet"
    WeatherType.DRIZZLE -> "Drizzle"
    else -> "Partly Cloudy"
}

private fun weatherGradientColors(condition: WeatherType): List<Color> = when (condition) {
    WeatherType.CLEAR -> listOf(Color(0xFFFF8C00), Color(0xFFFFD700), Color(0xFFFFF8DC))
    WeatherType.CLOUDY -> listOf(Color(0xFF78909C), Color(0xFFB0BEC5), Color(0xFFECEFF1))
    WeatherType.RAIN -> listOf(Color(0xFF1565C0), Color(0xFF42A5F5), Color(0xFFBBDEFB))
    WeatherType.SNOW -> listOf(Color(0xFF4FC3F7), Color(0xFFB3E5FC), Color(0xFFE1F5FE))
    WeatherType.FOG -> listOf(Color(0xFF90A4AE), Color(0xFFCFD8DC), Color(0xFFECEFF1))
    WeatherType.STORM -> listOf(Color(0xFF37474F), Color(0xFF546E7A), Color(0xFF78909C))
    WeatherType.WIND -> listOf(Color(0xFF00897B), Color(0xFF4DB6AC), Color(0xFFB2DFDB))
    WeatherType.HAIL -> listOf(Color(0xFF5C6BC0), Color(0xFF9FA8DA), Color(0xFFC5CAE9))
    WeatherType.SLEET -> listOf(Color(0xFF5C6BC0), Color(0xFF9FA8DA), Color(0xFFC5CAE9))
    WeatherType.DRIZZLE -> listOf(Color(0xFF1E88E5), Color(0xFF64B5F6), Color(0xFFBBDEFB))
    else -> listOf(Color(0xFF42A5F5), Color(0xFF90CAF9), Color(0xFFE3F2FD))
}

private fun tempColor(temp: Double): Color = when {
    temp <= 0 -> Color(0xFF4FC3F7)
    temp <= 10 -> Color(0xFF29B6F6)
    temp <= 20 -> Color(0xFF66BB6A)
    temp <= 30 -> Color(0xFFFFA726)
    else -> Color(0xFFEF5350)
}

private fun feelsLikeTemp(weather: WeatherCondition): String {
    // Wind chill / heat index approximation
    val t = weather.temperature
    val w = weather.windSpeed
    val h = weather.humidity
    val feelsLike = when {
        t <= 10 && w > 5 -> t - (w * 0.7) // wind chill
        t >= 27 && h > 40 -> t + ((h - 40) * 0.1) // heat index
        else -> t
    }
    return "${"%.0f".format(feelsLike)}°"
}

private fun formatTimeAgo(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        else -> "${minutes / 60}h ago"
    }
}

private fun formatHour(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun generateWeatherAlerts(weather: WeatherCondition): List<WeatherAlert> {
    val alerts = mutableListOf<WeatherAlert>()
    if (weather.windSpeed > 50) {
        alerts.add(WeatherAlert("💨", "High Wind Warning", "Wind speeds exceeding 50 km/h. Secure loose objects and avoid cycling.", AlertSeverity.HIGH, Color(0xFFEF5350)))
    } else if (weather.windSpeed > 30) {
        alerts.add(WeatherAlert("🌬️", "Wind Advisory", "Moderate winds may affect cycling and walking.", AlertSeverity.MODERATE, Amber))
    }
    if (weather.visibility < 1.0) {
        alerts.add(WeatherAlert("🌫️", "Low Visibility Alert", "Visibility below 1 km. Use headlights and reduce speed.", AlertSeverity.HIGH, Color(0xFFEF5350)))
    } else if (weather.visibility < 3.0) {
        alerts.add(WeatherAlert("🌁", "Reduced Visibility", "Visibility is limited. Drive with caution.", AlertSeverity.MODERATE, Amber))
    }
    if (weather.condition == WeatherType.STORM) {
        alerts.add(WeatherAlert("⛈️", "Thunderstorm Warning", "Severe thunderstorm in the area. Avoid outdoor travel if possible.", AlertSeverity.SEVERE, Color(0xFFD32F2F)))
    }
    if (weather.condition == WeatherType.SNOW || weather.condition == WeatherType.HAIL) {
        alerts.add(WeatherAlert("❄️", "Winter Weather Advisory", "Snow or hail expected. Roads may be slippery.", AlertSeverity.HIGH, Color(0xFF42A5F5)))
    }
    if (weather.temperature < -10) {
        alerts.add(WeatherAlert("🥶", "Extreme Cold", "Temperature below -10°C. Limit outdoor exposure.", AlertSeverity.HIGH, Color(0xFF4FC3F7)))
    } else if (weather.temperature > 35) {
        alerts.add(WeatherAlert("🔥", "Extreme Heat", "Temperature above 35°C. Stay hydrated and avoid prolonged sun exposure.", AlertSeverity.HIGH, Color(0xFFEF5350)))
    }
    if (weather.roadSurfaceCondition == RoadCondition.ICY || weather.roadSurfaceCondition == RoadCondition.SNOW_COVERED) {
        alerts.add(WeatherAlert("🧊", "Hazardous Road Conditions", "Roads are icy or snow-covered. Reduce speed significantly.", AlertSeverity.SEVERE, Color(0xFFD32F2F)))
    }
    return alerts
}

private fun getRoadInfo(condition: RoadCondition): RoadInfo = when (condition) {
    RoadCondition.DRY -> RoadInfo("🛣️", SuccessGreen, "SAFE", "Roads are dry with excellent traction. Normal driving conditions.", "Drive at normal posted speed limits.")
    RoadCondition.WET -> RoadInfo("💧", Amber, "CAUTION", "Wet roads reduce traction. Braking distances increase by 30-50%.", "Reduce speed by 10-15 km/h. Increase following distance.")
    RoadCondition.ICY -> RoadInfo("🧊", Color(0xFFD32F2F), "DANGER", "Icy roads are extremely hazardous. Traction is minimal.", "Reduce speed by 50% or more. Avoid sudden braking or turning.")
    RoadCondition.SNOW_COVERED -> RoadInfo("❄️", Color(0xFFEF5350), "HAZARD", "Snow-covered roads significantly reduce visibility and traction.", "Reduce speed by 30-40 km/h. Use snow tires if available.")
    RoadCondition.FLOODED -> RoadInfo("🌊", Color(0xFFD32F2F), "DANGER", "Flooded roads are extremely dangerous. Water depth is unknown.", "Do NOT drive through flooded areas. Find alternate routes.")
    else -> RoadInfo("🛤️", Color(0xFF78909C), "UNKNOWN", "Road conditions are uncertain. Exercise general caution.", "Drive cautiously and watch for changing conditions.")
}

private fun tempImpactLabel(temp: Double): String = when {
    temp in 15.0..25.0 -> "Ideal"
    temp in 5.0..35.0 -> "Moderate"
    else -> "Extreme"
}

private fun tempImpactColor(temp: Double): Color = when {
    temp in 15.0..25.0 -> SuccessGreen
    temp in 5.0..35.0 -> Amber
    else -> Color(0xFFEF5350)
}

private fun conditionImpactColor(condition: WeatherType): Color = when (condition) {
    WeatherType.CLEAR -> SuccessGreen
    WeatherType.CLOUDY, WeatherType.DRIZZLE -> Amber
    WeatherType.RAIN, WeatherType.WIND, WeatherType.FOG -> CyclingColor
    else -> Color(0xFFEF5350)
}

private fun windImpactLabel(speed: Double): String = when {
    speed < 15 -> "Calm"
    speed < 30 -> "Breezy"
    speed < 50 -> "Strong"
    else -> "Dangerous"
}

private fun windImpactColor(speed: Double): Color = when {
    speed < 15 -> SuccessGreen
    speed < 30 -> Amber
    speed < 50 -> CyclingColor
    else -> Color(0xFFEF5350)
}

private fun visibilityImpactLabel(vis: Double): String = when {
    vis >= 10 -> "Clear"
    vis >= 5 -> "Good"
    vis >= 2 -> "Reduced"
    else -> "Poor"
}

private fun visibilityImpactColor(vis: Double): Color = when {
    vis >= 10 -> SuccessGreen
    vis >= 5 -> Amber
    vis >= 2 -> CyclingColor
    else -> Color(0xFFEF5350)
}

private fun roadImpactColor(condition: RoadCondition): Color = when (condition) {
    RoadCondition.DRY -> SuccessGreen
    RoadCondition.WET -> Amber
    RoadCondition.SNOW_COVERED -> CyclingColor
    RoadCondition.ICY, RoadCondition.FLOODED -> Color(0xFFEF5350)
    else -> Color(0xFF78909C)
}

private fun estimateWeatherDelay(weather: WeatherCondition, impact: Double): Int {
    var delay = 0
    if (weather.condition == WeatherType.RAIN || weather.condition == WeatherType.DRIZZLE) delay += 5
    if (weather.condition == WeatherType.SNOW || weather.condition == WeatherType.STORM) delay += 15
    if (weather.condition == WeatherType.FOG) delay += 8
    if (weather.windSpeed > 30) delay += 5
    if (weather.visibility < 3) delay += 7
    if (weather.roadSurfaceCondition == RoadCondition.ICY) delay += 12
    if (weather.roadSurfaceCondition == RoadCondition.SNOW_COVERED) delay += 8
    if (weather.roadSurfaceCondition == RoadCondition.FLOODED) delay += 20
    return delay
}

private fun recommendBestMode(weather: WeatherCondition): Triple<String, ImageVector, Color> {
    return when {
        weather.condition == WeatherType.STORM || weather.condition == WeatherType.HAIL ||
                weather.roadSurfaceCondition == RoadCondition.FLOODED ->
            Triple("Subway", Icons.Default.Subway, Color(0xFF1A237E))
        weather.condition == WeatherType.SNOW || weather.condition == WeatherType.SLEET ||
                weather.roadSurfaceCondition == RoadCondition.ICY ->
            Triple("Train", Icons.Default.Train, TransitColor)
        weather.condition == WeatherType.RAIN || weather.condition == WeatherType.FOG ->
            Triple("Bus", Icons.Default.DirectionsBus, DrivingColor)
        weather.windSpeed > 30 ->
            Triple("Car", Icons.Default.DirectionsCar, Color(0xFFEF5350))
        weather.condition == WeatherType.CLEAR && weather.temperature in 10.0..28.0 ->
            Triple("Cycle", Icons.Default.PedalBike, CyclingColor)
        weather.condition == WeatherType.CLEAR && weather.temperature in 5.0..30.0 ->
            Triple("Walk", Icons.AutoMirrored.Filled.DirectionsWalk, WalkingColor)
        else ->
            Triple("Car", Icons.Default.DirectionsCar, Color(0xFFEF5350))
    }
}

private fun generateTravelAdvice(weather: WeatherCondition, impact: Double, delayMinutes: Int): String {
    val parts = mutableListOf<String>()
    if (delayMinutes > 10) parts.add("Expect significant delays of ~$delayMinutes minutes.")
    else if (delayMinutes > 0) parts.add("Minor delays of ~$delayMinutes minutes possible.")
    else parts.add("No significant weather-related delays expected.")

    when (weather.condition) {
        WeatherType.RAIN -> parts.add("Carry an umbrella and allow extra braking distance.")
        WeatherType.SNOW -> parts.add("Use winter tires and clear all windows before driving.")
        WeatherType.FOG -> parts.add("Use low-beam headlights. Avoid high beams in fog.")
        WeatherType.STORM -> parts.add("Consider postponing non-essential travel.")
        WeatherType.CLEAR -> parts.add("Great conditions for outdoor travel modes.")
        else -> {}
    }
    if (weather.temperature < 0) parts.add("Watch for black ice on bridges and overpasses.")
    if (weather.temperature > 32) parts.add("Stay hydrated and use sun protection.")
    return parts.joinToString(" ")
}

private fun generateRecommendations(weather: WeatherCondition, impact: Double): List<Recommendation> {
    val recs = mutableListOf<Recommendation>()
    if (weather.roadSurfaceCondition == RoadCondition.ICY || weather.roadSurfaceCondition == RoadCondition.SNOW_COVERED) {
        recs.add(Recommendation("🧊", "Reduce Speed", "Slow down significantly on icy/snowy roads. Increase following distance to 6+ seconds.", Color(0xFFD32F2F), "CRITICAL"))
    }
    if (weather.visibility < 3.0) {
        recs.add(Recommendation("🔦", "Use Headlights", "Turn on low-beam headlights to improve visibility for yourself and others.", Amber, "IMPORTANT"))
    }
    if (weather.windSpeed > 30) {
        recs.add(Recommendation("💨", "Watch for Gusts", "Strong crosswinds can push vehicles. Keep a firm grip on the steering wheel.", CyclingColor, "WARNING"))
    }
    if (weather.condition == WeatherType.RAIN || weather.condition == WeatherType.DRIZZLE) {
        recs.add(Recommendation("🌧️", "Avoid Hydroplaning", "Don't use cruise control in rain. Steer gently through puddles.", Amber, "CAUTION"))
    }
    if (weather.condition == WeatherType.STORM) {
        recs.add(Recommendation("⛈️", "Seek Shelter", "If caught in a severe storm, pull over to a safe location and wait.", Color(0xFFD32F2F), "CRITICAL"))
    }
    if (weather.temperature < -5) {
        recs.add(Recommendation("🥶", "Warm Up Vehicle", "Let your engine warm up briefly. Check antifreeze and battery.", Color(0xFF42A5F5), "TIP"))
    }
    if (weather.temperature > 32) {
        recs.add(Recommendation("☀️", "Prevent Overheating", "Check coolant levels. Never leave children or pets in parked cars.", Color(0xFFEF5350), "CRITICAL"))
    }
    if (recs.isEmpty()) {
        recs.add(Recommendation("✅", "Good Conditions", "Weather conditions are favorable. Drive normally and stay alert.", SuccessGreen, "INFO"))
    }
    return recs
}

private fun calculateSimpleImpact(weather: WeatherCondition): Double {
    var score = 1.0
    when (weather.condition) {
        WeatherType.CLEAR -> {}
        WeatherType.CLOUDY -> score -= 0.05
        WeatherType.DRIZZLE -> score -= 0.15
        WeatherType.RAIN -> score -= 0.25
        WeatherType.FOG -> score -= 0.3
        WeatherType.WIND -> score -= 0.2
        WeatherType.SNOW -> score -= 0.4
        WeatherType.SLEET -> score -= 0.35
        WeatherType.STORM -> score -= 0.5
        WeatherType.HAIL -> score -= 0.45
        else -> score -= 0.1
    }
    if (weather.windSpeed > 30) score -= 0.1
    if (weather.visibility < 3) score -= 0.15
    if (weather.temperature < 0 || weather.temperature > 35) score -= 0.1
    return score.coerceIn(0.1, 1.0)
}

private fun calculateModeImpact(weather: WeatherCondition, mode: String): Double {
    val base = calculateSimpleImpact(weather)
    return when (mode) {
        "drive" -> (base * 0.95).coerceIn(0.1, 1.0)
        "walk" -> (base * 0.7 - if (weather.windSpeed > 20) 0.15 else 0.0 - if (weather.precipitation > 2) 0.2 else 0.0).coerceIn(0.1, 1.0)
        "cycle" -> (base * 0.65 - if (weather.windSpeed > 15) 0.2 else 0.0 - if (weather.precipitation > 1) 0.25 else 0.0).coerceIn(0.1, 1.0)
        "bus" -> (base * 0.9).coerceIn(0.1, 1.0)
        "train" -> (base * 0.95 + 0.05).coerceIn(0.1, 1.0)
        "subway" -> 0.95 // subway is underground, barely affected
        else -> base
    }
}

private fun groupByDay(forecast: List<WeatherCondition>): List<DayForecast> {
    val sdf = SimpleDateFormat("EEE", Locale.getDefault())
    val daySdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val todayStr = daySdf.format(Date())

    return forecast.groupBy { daySdf.format(Date(it.timestamp)) }
        .entries
        .take(5)
        .map { (dayKey, items) ->
            val conditions = items.map { it.condition }
            val dominant = conditions.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: WeatherType.CLEAR
            DayForecast(
                dayLabel = sdf.format(Date(items.first().timestamp)),
                isToday = dayKey == todayStr,
                dominantCondition = dominant,
                minTemp = items.minOf { it.temperature },
                maxTemp = items.maxOf { it.temperature },
                totalPrecipitation = items.sumOf { it.precipitation },
                avgImpact = items.map { calculateSimpleImpact(it) }.average()
            )
        }
}

private fun findBestTravelWindows(forecast: List<WeatherCondition>): List<TravelWindow> {
    val sdf = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
    return forecast
        .map { w ->
            val impact = calculateSimpleImpact(w)
            TravelWindow(
                timeLabel = sdf.format(Date(w.timestamp)),
                condition = w.condition,
                temperature = w.temperature,
                impact = impact,
                recommendation = when {
                    impact >= 0.85 -> "Excellent travel conditions"
                    impact >= 0.7 -> "Good conditions with minor caution"
                    impact >= 0.5 -> "Fair – plan extra time"
                    else -> "Poor – consider alternatives"
                }
            )
        }
        .filter { it.impact >= 0.7 }
        .sortedByDescending { it.impact }
}

// ====================================================================
// EMPTY / LOADING STATE COMPOSABLES
// ====================================================================

@Composable
private fun WeatherEmptyState(onLoad: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🌤️", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text("No Weather Data", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Tap below to fetch current weather for your location.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onLoad,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Load Weather")
            }
        }
    }
}

@Composable
private fun ForecastLoadingState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = ElectricBlue, strokeWidth = 3.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Loading forecast...", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ForecastEmptyState(onLoad: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("📅", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text("No Forecast Data", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Tap below to load the weather forecast.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onLoad,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Load Forecast")
            }
        }
    }
}

// ====================================================================
// DETAIL CARDS (Details Tab)
// ====================================================================

@Composable
private fun VisibilityDetailCard(weather: WeatherCondition) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = TransitColor, modifier = Modifier.size(20.dp))
                Text("Visibility", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("${"%.1f".format(weather.visibility)} km", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = visibilityImpactColor(weather.visibility))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                when {
                    weather.visibility >= 10 -> "Excellent visibility. No restrictions on travel."
                    weather.visibility >= 5 -> "Good visibility. Normal driving conditions."
                    weather.visibility >= 2 -> "Reduced visibility. Use headlights and reduce speed."
                    weather.visibility >= 0.5 -> "Poor visibility. Significant caution required."
                    else -> "Very poor visibility. Avoid travel if possible."
                },
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun WindDetailCard(weather: WeatherCondition) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Air, contentDescription = null, tint = Teal, modifier = Modifier.size(20.dp))
                Text("Wind", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("${"%.1f".format(weather.windSpeed)} km/h", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = windImpactColor(weather.windSpeed))
            Spacer(modifier = Modifier.height(6.dp))
            val beaufort = when {
                weather.windSpeed < 2 -> "Calm"
                weather.windSpeed < 12 -> "Light breeze"
                weather.windSpeed < 20 -> "Gentle breeze"
                weather.windSpeed < 29 -> "Moderate breeze"
                weather.windSpeed < 39 -> "Fresh breeze"
                weather.windSpeed < 50 -> "Strong breeze"
                weather.windSpeed < 62 -> "Near gale"
                else -> "Gale force"
            }
            Text("Beaufort: $beaufort", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                when {
                    weather.windSpeed < 20 -> "Light winds. Safe for all transport modes including cycling."
                    weather.windSpeed < 40 -> "Moderate winds. Cycling may be difficult. Secure loose items."
                    weather.windSpeed < 60 -> "Strong winds. Avoid cycling and motorcycles. Drive carefully."
                    else -> "Dangerous winds. Avoid travel. High-sided vehicles at risk."
                },
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun PrecipitationDetailCard(weather: WeatherCondition) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = DrivingColor, modifier = Modifier.size(20.dp))
                Text("Precipitation", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("${"%.1f".format(weather.precipitation)} mm", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = if (weather.precipitation > 5) Color(0xFFEF5350) else if (weather.precipitation > 1) Amber else SuccessGreen)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Humidity: ${"%.0f".format(weather.humidity)}%", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                when {
                    weather.precipitation <= 0 -> "No precipitation. Roads should be dry."
                    weather.precipitation <= 2.5 -> "Light precipitation. Roads may be damp."
                    weather.precipitation <= 7.5 -> "Moderate precipitation. Expect wet roads and reduced traction."
                    else -> "Heavy precipitation. Risk of flooding and hydroplaning."
                },
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp
            )
        }
    }
}