@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.sensor.TransportModeDetector
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

// ====================================================================
// 🏃 DETECTION SCREEN - Transport Mode Detection + Trip Log + Insights
// ====================================================================

@Composable
fun DetectionScreen(viewModel: MainViewModel) {
    val detectedMode by viewModel.detectedMode.collectAsState()
    val sensorReadings by viewModel.sensorReadings.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val detector = remember { TransportModeDetector() }

    var isLiveDetecting by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSensorDetail by remember { mutableStateOf(false) }
    var liveAccX by remember { mutableFloatStateOf(0f) }
    var liveAccY by remember { mutableFloatStateOf(0f) }
    var liveAccZ by remember { mutableFloatStateOf(9.8f) }
    var liveGyroX by remember { mutableFloatStateOf(0f) }
    var liveGyroY by remember { mutableFloatStateOf(0f) }
    var liveGyroZ by remember { mutableFloatStateOf(0f) }
    var readingCount by remember { mutableIntStateOf(0) }

    // Trip log state (auto-detected trips)
    var tripLog by remember {
        mutableStateOf(
            listOf(
                TripEntry("Today, 8:15 AM", "Home → Office", TransportMode.CAR, 12.4, 22.0, 2.48),
                TripEntry("Today, 7:50 AM", "Morning Walk", TransportMode.WALKING, 0.8, 12.0, 0.0),
                TripEntry("Yesterday, 6:30 PM", "Office → Home", TransportMode.CAR, 13.1, 28.0, 2.62),
                TripEntry("Yesterday, 12:15 PM", "Lunch Walk", TransportMode.WALKING, 0.5, 8.0, 0.0),
                TripEntry("Yesterday, 8:00 AM", "Home → Office", TransportMode.BUS, 14.2, 35.0, 0.89),
                TripEntry("2 days ago", "Cycling to Park", TransportMode.CYCLING, 5.3, 18.0, 0.0),
                TripEntry("2 days ago", "Train to Downtown", TransportMode.TRAIN, 22.0, 25.0, 0.66),
                TripEntry("3 days ago", "Subway Commute", TransportMode.SUBWAY, 8.5, 15.0, 0.34)
            )
        )
    }

    // Weekly summary data
    val weeklySummary = remember {
        mapOf(
            TransportMode.CAR to 78.5,
            TransportMode.WALKING to 12.3,
            TransportMode.CYCLING to 8.7,
            TransportMode.BUS to 25.4,
            TransportMode.TRAIN to 45.0,
            TransportMode.SUBWAY to 18.2,
            TransportMode.STATIONARY to 0.0
        )
    }
    val totalWeeklyKm = weeklySummary.values.sum()
    val totalWeeklyCO2 = 78.5 * 0.2 + 25.4 * 0.063 + 45.0 * 0.03 + 18.2 * 0.04

    // Real sensor listener
    DisposableEffect(isLiveDetecting) {
        if (!isLiveDetecting) return@DisposableEffect onDispose { }

        val sensorManager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        liveAccX = event.values[0]
                        liveAccY = event.values[1]
                        liveAccZ = event.values[2]
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        liveGyroX = event.values[0]
                        liveGyroY = event.values[1]
                        liveGyroZ = event.values[2]
                    }
                }

                val reading = SensorReading(
                    timestamp = System.currentTimeMillis(),
                    accX = liveAccX,
                    accY = liveAccY,
                    accZ = liveAccZ,
                    gyroX = liveGyroX,
                    gyroY = liveGyroY,
                    gyroZ = liveGyroZ,
                    speed = 0f,
                    latitude = currentLat,
                    longitude = currentLon,
                    accuracy = 10f,
                    label = "live"
                )

                val result = detector.addReading(reading)
                if (result != null) {
                    viewModel.updateDetectedMode(result)
                    readingCount += 50
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroscope?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
            detector.reset()
        }
    }

    // Auto-load sample data if empty
    LaunchedEffect(Unit) {
        if (sensorReadings.isEmpty()) {
            viewModel.loadSampleSensorData()
        }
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
                CurrentModeHero(
                    detectedMode = detectedMode,
                    isLiveDetecting = isLiveDetecting,
                    currentSpeed = sensorReadings.lastOrNull()?.speed ?: 0f,
                    readingCount = readingCount
                )
            }

            // Live Detection Toggle
            item {
                LiveDetectionToggle(
                    isLiveDetecting = isLiveDetecting,
                    onToggle = { enabled ->
                        isLiveDetecting = enabled
                        if (enabled) {
                            readingCount = 0
                        } else {
                            detector.reset()
                        }
                    }
                )
            }

            // Live Sensor Gauges (when detecting)
            if (isLiveDetecting) {
                item {
                    LiveSensorGauges(
                        accX = liveAccX,
                        accY = liveAccY,
                        accZ = liveAccZ,
                        gyroX = liveGyroX,
                        gyroY = liveGyroY,
                        gyroZ = liveGyroZ
                    )
                }
            }

            // Tab Row
            item {
                DetectionTabRow(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    item {
                        ModeProbabilitiesSection(
                            detectedMode = detectedMode,
                            sensorReadings = sensorReadings,
                            onClassify = {
                                if (sensorReadings.isNotEmpty()) {
                                    val result = detector.classifyWindow(sensorReadings)
                                    viewModel.updateDetectedMode(result)
                                }
                            },
                            onLoadSample = { viewModel.loadSampleSensorData() }
                        )
                    }
                    if (sensorReadings.isNotEmpty()) {
                        item {
                            SensorDataSummaryCard(
                                readings = sensorReadings,
                                isExpanded = showSensorDetail,
                                onToggleExpand = { showSensorDetail = !showSensorDetail }
                            )
                        }
                    }
                }
                1 -> {
                    if (tripLog.isEmpty()) {
                        item { EmptyStateCard(type = "trips") }
                    } else {
                        item { TripLogHeader(tripCount = tripLog.size) }
                        items(tripLog) { trip ->
                            TripLogCard(trip = trip)
                        }
                    }
                }
                2 -> {
                    item {
                        WeeklySummarySection(
                            summary = weeklySummary,
                            totalKm = totalWeeklyKm,
                            totalCO2 = totalWeeklyCO2
                        )
                    }
                }
                3 -> {
                    item {
                        InsightsSection(
                            weeklySummary = weeklySummary,
                            totalKm = totalWeeklyKm,
                            totalCO2 = totalWeeklyCO2,
                            tripLog = tripLog
                        )
                    }
                }
            }
        }

        // Refresh FAB
        FloatingActionButton(
            onClick = {
                viewModel.loadSampleSensorData()
                scope.launch {
                    delay(100)
                    if (sensorReadings.isNotEmpty()) {
                        val result = detector.classifyWindow(sensorReadings)
                        viewModel.updateDetectedMode(result)
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 88.dp),
            containerColor = CyclingColor,
            contentColor = Color.White
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "New sample data")
            }
        }
    }
}

// ====================================================================
// DATA CLASSES
// ====================================================================

data class TripEntry(
    val timeLabel: String,
    val description: String,
    val mode: TransportMode,
    val distanceKm: Double,
    val durationMin: Double,
    val co2Kg: Double
)

data class ModeInfo(
    val label: String,
    val icon: ImageVector,
    val color: Color
)

fun getModeInfo(mode: TransportMode): ModeInfo {
    return when (mode) {
        TransportMode.WALKING -> ModeInfo("Walking", Icons.Default.DirectionsWalk, WalkingColor)
        TransportMode.CYCLING -> ModeInfo("Cycling", Icons.Default.PedalBike, CyclingColor)
        TransportMode.BUS -> ModeInfo("Bus", Icons.Default.DirectionsBus, DrivingColor)
        TransportMode.CAR -> ModeInfo("Car", Icons.Default.DirectionsCar, ErrorRed)
        TransportMode.TRAIN -> ModeInfo("Train", Icons.Default.Train, TransitColor)
        TransportMode.TRAM -> ModeInfo("Tram", Icons.Default.Tram, Teal)
        TransportMode.SUBWAY -> ModeInfo("Subway", Icons.Default.Subway, NavyBlue)
        TransportMode.STATIONARY -> ModeInfo("Stationary", Icons.Default.PauseCircle, StationaryColor)
        TransportMode.UNKNOWN -> ModeInfo("Unknown", Icons.Default.QuestionMark, StationaryColor)
    }
}

// ====================================================================
// 🎯 CURRENT MODE HERO SECTION
// ====================================================================

@Composable
private fun CurrentModeHero(
    detectedMode: TransportModeResult,
    isLiveDetecting: Boolean,
    currentSpeed: Float,
    readingCount: Int
) {
    val modeInfo = getModeInfo(detectedMode.mode)

    val pulseAnim = rememberInfiniteTransition(label = "hero_pulse")
    val pulseScale by pulseAnim.animateFloat(
        initialValue = 1f,
        targetValue = if (isLiveDetecting) 1.06f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val glowAlpha by pulseAnim.animateFloat(
        initialValue = 0.15f,
        targetValue = if (isLiveDetecting) 0.35f else 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        modeInfo.color.copy(alpha = 0.15f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Title row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Activity",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (isLiveDetecting) "Live detection active" else "Tap to start detection",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isLiveDetecting) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SuccessGreen.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreen)
                            )
                            Text(
                                "LIVE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Animated mode icon
            Box(
                modifier = Modifier
                    .size((100 * pulseScale).dp)
                    .clip(CircleShape)
                    .background(modeInfo.color.copy(alpha = glowAlpha)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size((76 * pulseScale).dp)
                        .clip(CircleShape)
                        .background(modeInfo.color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((56 * pulseScale).dp)
                            .clip(CircleShape)
                            .background(modeInfo.color),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            modeInfo.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                modeInfo.label,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = modeInfo.color
            )

            Text(
                when {
                    isLiveDetecting && detectedMode.mode != TransportMode.STATIONARY ->
                        "You're currently ${modeInfo.label.lowercase()}"
                    isLiveDetecting -> "You're stationary"
                    else -> "Detection paused"
                },
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Confidence bar
            Row(
                modifier = Modifier.fillMaxWidth(0.6f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { detectedMode.confidence },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = modeInfo.color,
                    trackColor = modeInfo.color.copy(alpha = 0.12f)
                )
                Text(
                    "${"%.0f".format(detectedMode.confidence * 100)}%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = modeInfo.color
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HeroStatItem(
                    icon = Icons.Default.Speed,
                    value = "${"%.1f".format(currentSpeed)} m/s",
                    label = "Speed",
                    color = ElectricBlue
                )
                HeroStatItem(
                    icon = Icons.Default.Sensors,
                    value = "$readingCount",
                    label = "Readings",
                    color = Teal
                )
                HeroStatItem(
                    icon = Icons.Default.Eco,
                    value = if (detectedMode.mode == TransportMode.WALKING || detectedMode.mode == TransportMode.CYCLING) "0g" else "~120g",
                    label = "CO₂/km",
                    color = SuccessGreen
                )
            }
        }
    }
}

@Composable
private fun HeroStatItem(
    icon: ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = color.copy(alpha = 0.1f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ====================================================================
// 🔘 LIVE DETECTION TOGGLE
// ====================================================================

@Composable
private fun LiveDetectionToggle(
    isLiveDetecting: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLiveDetecting)
                CyclingColor.copy(alpha = 0.08f)
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLiveDetecting) CyclingColor.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isLiveDetecting) Icons.Default.Sensors else Icons.Default.SensorsOff,
                        contentDescription = null,
                        tint = if (isLiveDetecting) CyclingColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        "Live Sensor Detection",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (isLiveDetecting) "Using accelerometer & gyroscope"
                        else "Tap to start real-time detection",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = isLiveDetecting,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = CyclingColor
                )
            )
        }
    }
}

// ====================================================================
// 📊 LIVE SENSOR GAUGES
// ====================================================================

@Composable
private fun LiveSensorGauges(
    accX: Float, accY: Float, accZ: Float,
    gyroX: Float, gyroY: Float, gyroZ: Float
) {
    val accMag = sqrt(accX * accX + accY * accY + accZ * accZ)
    val gyroMag = sqrt(gyroX * gyroX + gyroY * gyroY + gyroZ * gyroZ)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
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
                    Icons.Default.Sensors,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    "Live Sensor Data",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Accelerometer",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorAxisBar("X", accX, -20f, 20f, Color(0xFFE53935), Modifier.weight(1f))
                SensorAxisBar("Y", accY, -20f, 20f, Color(0xFF43A047), Modifier.weight(1f))
                SensorAxisBar("Z", accZ, -20f, 20f, Color(0xFF1E88E5), Modifier.weight(1f))
                SensorAxisBar("Mag", accMag, 0f, 25f, CyclingColor, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Gyroscope",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorAxisBar("X", gyroX, -5f, 5f, Color(0xFFAB47BC), Modifier.weight(1f))
                SensorAxisBar("Y", gyroY, -5f, 5f, Color(0xFFFF7043), Modifier.weight(1f))
                SensorAxisBar("Z", gyroZ, -5f, 5f, Color(0xFF26A69A), Modifier.weight(1f))
                SensorAxisBar("Mag", gyroMag, 0f, 8f, Amber, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SensorAxisBar(
    label: String,
    value: Float,
    minVal: Float,
    maxVal: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val normalizedValue = ((value - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "${"%.2f".format(value)}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(normalizedValue)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ====================================================================
// 📑 TAB ROW
// ====================================================================

@Composable
private fun DetectionTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("Classify", "Trip Log", "Weekly", "Insights")
    ScrollableTabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = CyclingColor,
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
                            0 -> Icons.Outlined.BarChart
                            1 -> Icons.Outlined.History
                            2 -> Icons.Outlined.CalendarMonth
                            else -> Icons.Outlined.Insights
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
// 📊 MODE PROBABILITIES SECTION
// ====================================================================

@Composable
private fun ModeProbabilitiesSection(
    detectedMode: TransportModeResult,
    sensorReadings: List<SensorReading>,
    onClassify: () -> Unit,
    onLoadSample: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        // All Probabilities Card
        if (detectedMode.allProbabilities.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                            Icons.Default.BarChart,
                            contentDescription = null,
                            tint = CyclingColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Mode Probabilities",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    detectedMode.allProbabilities
                        .entries
                        .sortedByDescending { it.value }
                        .forEach { (mode, prob) ->
                            val info = getModeInfo(mode)
                            val isTop = mode == detectedMode.mode

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .then(
                                        if (isTop) Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(info.color.copy(alpha = 0.06f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                        else Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    info.icon,
                                    contentDescription = null,
                                    tint = info.color,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    info.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isTop) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.width(80.dp),
                                    color = if (isTop) info.color else MaterialTheme.colorScheme.onSurface
                                )
                                LinearProgressIndicator(
                                    progress = { prob },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = info.color,
                                    trackColor = info.color.copy(alpha = 0.1f)
                                )
                                Text(
                                    "${"%.1f".format(prob * 100)}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = info.color,
                                    modifier = Modifier.width(48.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onLoadSample,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Data", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            Button(
                onClick = onClassify,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyclingColor),
                enabled = sensorReadings.isNotEmpty()
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Classify", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Dataset info
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "Compatible with US-TransportationMode & Collecty dataset formats. " +
                            "Uses feature extraction from accelerometer, gyroscope & GPS speed.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

// ====================================================================
// 📱 SENSOR DATA SUMMARY CARD
// ====================================================================

@Composable
private fun SensorDataSummaryCard(
    readings: List<SensorReading>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val avgSpeed = readings.map { it.speed.toDouble() }.average()
    val maxSpeed = readings.maxOf { it.speed.toDouble() }
    val avgAcc = readings.map {
        sqrt((it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ).toDouble())
    }.average()
    val avgGyro = readings.map {
        sqrt((it.gyroX * it.gyroX + it.gyroY * it.gyroY + it.gyroZ * it.gyroZ).toDouble())
    }.average()
    val accStd = run {
        val mags = readings.map { sqrt((it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ).toDouble()) }
        val mean = mags.average()
        sqrt(mags.sumOf { (it - mean) * (it - mean) } / mags.size)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.DataUsage,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Sensor Data (${readings.size} readings)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SensorStatChip("Avg Speed", "${"%.1f".format(avgSpeed)} m/s", ElectricBlue)
                SensorStatChip("Max Speed", "${"%.1f".format(maxSpeed)} m/s", ErrorRed)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SensorStatChip("Avg Accel", "${"%.2f".format(avgAcc)} m/s²", SuccessGreen)
                SensorStatChip("Accel σ", "${"%.2f".format(accStd)}", Amber)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SensorStatChip("Avg Gyro", "${"%.3f".format(avgGyro)} rad/s", TransitColor)
                SensorStatChip("Readings", "${readings.size}", StationaryColor)
            }

            // Expanded: show recent readings
            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Recent Readings",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Accel (X, Y, Z)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Gyro (X, Y, Z)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Speed", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                readings.takeLast(8).reversed().forEach { reading ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "(${"%+.1f".format(reading.accX)}, ${"%+.1f".format(reading.accY)}, ${"%+.1f".format(reading.accZ)})",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "(${"%+.2f".format(reading.gyroX)}, ${"%+.2f".format(reading.gyroY)}, ${"%+.2f".format(reading.gyroZ)})",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${"%.1f".format(reading.speed)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = ElectricBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorStatChip(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ====================================================================
// 📋 TRIP LOG SECTION
// ====================================================================

@Composable
private fun TripLogHeader(tripCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Auto-Detected Trips ($tripCount)",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CyclingColor.copy(alpha = 0.1f)
        ) {
            Text(
                "This Week",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CyclingColor
            )
        }
    }
}

@Composable
private fun TripLogCard(trip: TripEntry) {
    val modeInfo = getModeInfo(trip.mode)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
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
                    .background(modeInfo.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modeInfo.icon,
                    contentDescription = null,
                    tint = modeInfo.color,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    trip.description,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        trip.timeLabel,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        modeInfo.label,
                        fontSize = 11.sp,
                        color = modeInfo.color,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${"%.1f".format(trip.distanceKm)} km",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "${"%.0f".format(trip.durationMin)} min",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (trip.co2Kg > 0) {
                    Text(
                        "${"%.2f".format(trip.co2Kg)} kg CO₂",
                        fontSize = 10.sp,
                        color = ErrorRed.copy(alpha = 0.7f)
                    )
                } else {
                    Text(
                        "Zero emission",
                        fontSize = 10.sp,
                        color = SuccessGreen
                    )
                }
            }
        }
    }
}

// ====================================================================
// EMPTY STATE
// ====================================================================

@Composable
private fun EmptyStateCard(type: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                when (type) {
                    "trips" -> Icons.Outlined.History
                    else -> Icons.Outlined.Info
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                when (type) {
                    "trips" -> "No trips detected yet"
                    else -> "No data available"
                },
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                when (type) {
                    "trips" -> "Enable live detection to start logging your trips automatically"
                    else -> "Check back later"
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// ====================================================================
// 📅 WEEKLY SUMMARY SECTION
// ====================================================================

@Composable
private fun WeeklySummarySection(
    summary: Map<TransportMode, Double>,
    totalKm: Double,
    totalCO2: Double
) {
    Column(modifier = Modifier.padding(16.dp)) {
        // Total stats card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CyclingColor.copy(alpha = 0.08f)),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "This Week's Activity",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "${"%.1f".format(totalKm)} km",
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = CyclingColor
                )
                Text(
                    "Total distance traveled",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${"%.1f".format(totalCO2)} kg",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = ErrorRed
                        )
                        Text("CO₂ emitted", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val activeKm = (summary[TransportMode.WALKING] ?: 0.0) + (summary[TransportMode.CYCLING] ?: 0.0)
                        Text(
                            "${"%.1f".format(activeKm)} km",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = SuccessGreen
                        )
                        Text("Active travel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val calories = ((summary[TransportMode.WALKING] ?: 0.0) * 60 + (summary[TransportMode.CYCLING] ?: 0.0) * 30).toInt()
                        Text(
                            "$calories",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Amber
                        )
                        Text("Calories", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Mode distribution bar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Distance by Mode",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                val activeModes = summary.filter { it.value > 0 }.entries.sortedByDescending { it.value }
                if (activeModes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        activeModes.forEach { (mode, km) ->
                            val info = getModeInfo(mode)
                            Box(
                                modifier = Modifier
                                    .weight((km / totalKm).toFloat().coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(info.color)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    activeModes.forEach { (mode, km) ->
                        val info = getModeInfo(mode)
                        val pct = km / totalKm * 100

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(info.color)
                            )
                            Icon(info.icon, contentDescription = null, tint = info.color, modifier = Modifier.size(18.dp))
                            Text(
                                info.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${"%.1f".format(km)} km",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = info.color
                            )
                            Text(
                                "(${"%.0f".format(pct)}%)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Daily breakdown
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Daily Breakdown",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                val dailyKm = listOf(32.5, 28.0, 35.2, 22.8, 30.1, 18.5, 21.0)
                val maxDailyKm = dailyKm.max()

                days.forEachIndexed { index, day ->
                    val km = dailyKm[index]
                    val isToday = index == 6

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            day,
                            fontSize = 12.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) CyclingColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(32.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((km / maxDailyKm).toFloat())
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isToday) CyclingColor
                                        else CyclingColor.copy(alpha = 0.5f)
                                    )
                            )
                        }
                        Text(
                            "${"%.1f".format(km)} km",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(52.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// 💡 INSIGHTS SECTION
// ====================================================================

@Composable
private fun InsightsSection(
    weeklySummary: Map<TransportMode, Double>,
    totalKm: Double,
    totalCO2: Double,
    tripLog: List<TripEntry>
) {
    Column(modifier = Modifier.padding(16.dp)) {
        // Eco Score Card
        val walkCycleKm = (weeklySummary[TransportMode.WALKING] ?: 0.0) + (weeklySummary[TransportMode.CYCLING] ?: 0.0)
        val transitKm = (weeklySummary[TransportMode.BUS] ?: 0.0) + (weeklySummary[TransportMode.TRAIN] ?: 0.0) +
                (weeklySummary[TransportMode.SUBWAY] ?: 0.0) + (weeklySummary[TransportMode.TRAM] ?: 0.0)
        val carKm = weeklySummary[TransportMode.CAR] ?: 0.0
        val ecoScore = if (totalKm > 0) {
            ((walkCycleKm * 100 + transitKm * 70 + carKm * 20) / totalKm).coerceIn(0.0, 100.0)
        } else 50.0

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    ecoScore >= 70 -> SuccessGreen.copy(alpha = 0.08f)
                    ecoScore >= 40 -> Amber.copy(alpha = 0.08f)
                    else -> ErrorRed.copy(alpha = 0.08f)
                }
            ),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Eco Score",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                val scoreColor = when {
                    ecoScore >= 70 -> SuccessGreen
                    ecoScore >= 40 -> Amber
                    else -> ErrorRed
                }

                Text(
                    "${"%.0f".format(ecoScore)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                    color = scoreColor
                )
                Text(
                    "out of 100",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { (ecoScore / 100.0).toFloat() },
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = scoreColor,
                    trackColor = scoreColor.copy(alpha = 0.15f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    when {
                        ecoScore >= 70 -> "🌿 Great job! You're traveling sustainably."
                        ecoScore >= 40 -> "🚶 Good effort! Try more walking or cycling."
                        else -> "🚗 Consider greener transport options."
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Insight Cards
        InsightCard(
            icon = Icons.Default.Eco,
            title = "CO₂ Savings Potential",
            description = if (carKm > 0) {
                val potentialSaving = carKm * 0.2 - carKm * 0.063
                "Switching car trips to bus could save ${"%.1f".format(potentialSaving)} kg CO₂ per week."
            } else {
                "You're already minimizing car usage. Keep it up!"
            },
            color = SuccessGreen
        )

        Spacer(modifier = Modifier.height(8.dp))

        InsightCard(
            icon = Icons.Default.FitnessCenter,
            title = "Active Travel",
            description = if (walkCycleKm > 0) {
                val calories = ((weeklySummary[TransportMode.WALKING] ?: 0.0) * 60 +
                        (weeklySummary[TransportMode.CYCLING] ?: 0.0) * 30).toInt()
                "You burned ~$calories calories through active travel this week (${"%.1f".format(walkCycleKm)} km)."
            } else {
                "Try incorporating walking or cycling into your routine for health benefits."
            },
            color = CyclingColor
        )

        Spacer(modifier = Modifier.height(8.dp))

        InsightCard(
            icon = Icons.Default.AccessTime,
            title = "Commute Pattern",
            description = run {
                val commutes = tripLog.filter {
                    it.description.contains("Office", ignoreCase = true) ||
                            it.description.contains("Home", ignoreCase = true)
                }
                if (commutes.isNotEmpty()) {
                    val avgDuration = commutes.map { it.durationMin }.average()
                    val primaryMode = commutes.groupBy { it.mode }
                        .maxByOrNull { it.value.size }?.key
                    val modeLabel = primaryMode?.let { getModeInfo(it).label } ?: "mixed"
                    "Your average commute is ${"%.0f".format(avgDuration)} min, primarily by $modeLabel."
                } else {
                    "Start logging trips to see your commute patterns."
                }
            },
            color = ElectricBlue
        )

        Spacer(modifier = Modifier.height(8.dp))

        InsightCard(
            icon = Icons.Default.TrendingUp,
            title = "Weekly Trend",
            description = "You've traveled ${"%.1f".format(totalKm)} km this week across " +
                    "${weeklySummary.count { it.value > 0 }} different transport modes. " +
                    "Your most used mode is ${
                        weeklySummary.filter { it.value > 0 }
                            .maxByOrNull { it.value }
                            ?.let { getModeInfo(it.key).label }
                            ?: "N/A"
                    }.",
            color = Amber
        )

        Spacer(modifier = Modifier.height(8.dp))

        InsightCard(
            icon = Icons.Default.MonetizationOn,
            title = "Cost Estimate",
            description = run {
                val fuelCost = carKm * 0.12 // ~$0.12/km fuel
                val transitCost = transitKm * 0.08 // ~$0.08/km transit
                val totalCost = fuelCost + transitCost
                "Estimated transport cost this week: $${"%.2f".format(totalCost)}. " +
                        "Walking & cycling saved you ~$${"%.2f".format(walkCycleKm * 0.12)}."
            },
            color = TransitColor
        )
    }
}

@Composable
private fun InsightCard(
    icon: ImageVector,
    title: String,
    description: String,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }
    }
}