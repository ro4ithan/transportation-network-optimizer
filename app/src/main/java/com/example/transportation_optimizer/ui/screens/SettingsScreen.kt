package com.example.transportation_optimizer.ui.screens

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.transportation_optimizer.model.TransportMode
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// ====
// DataStore singleton
// ====
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

object SettingsKeys {
    val USE_METRIC = booleanPreferencesKey("use_metric")
    val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
    val TTS_SPEED = floatPreferencesKey("tts_speed")
    val DARK_MODE = stringPreferencesKey("dark_mode") // "system", "light", "dark"
    val DEFAULT_TRANSPORT_MODE = stringPreferencesKey("default_transport_mode")
    val MAP_STYLE = stringPreferencesKey("map_style") // "standard", "satellite", "terrain"
    val TRAFFIC_OVERLAY = booleanPreferencesKey("traffic_overlay")
    val AUTO_REROUTE = booleanPreferencesKey("auto_reroute")
    val SPEED_ALERTS = booleanPreferencesKey("speed_alerts")
    val BACKGROUND_DETECTION = booleanPreferencesKey("background_detection")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
}

data class AppSettings(
    val useMetric: Boolean = true,
    val ttsEnabled: Boolean = true,
    val ttsSpeed: Float = 1.0f,
    val darkMode: String = "system",
    val defaultTransportMode: String = "CAR",
    val mapStyle: String = "standard",
    val trafficOverlay: Boolean = true,
    val autoReroute: Boolean = true,
    val speedAlerts: Boolean = false,
    val backgroundDetection: Boolean = true,
    val hapticFeedback: Boolean = true
)

fun settingsFlow(context: Context): Flow<AppSettings> {
    return context.settingsDataStore.data.map { prefs ->
        AppSettings(
            useMetric = prefs[SettingsKeys.USE_METRIC] ?: true,
            ttsEnabled = prefs[SettingsKeys.TTS_ENABLED] ?: true,
            ttsSpeed = prefs[SettingsKeys.TTS_SPEED] ?: 1.0f,
            darkMode = prefs[SettingsKeys.DARK_MODE] ?: "system",
            defaultTransportMode = prefs[SettingsKeys.DEFAULT_TRANSPORT_MODE] ?: "CAR",
            mapStyle = prefs[SettingsKeys.MAP_STYLE] ?: "standard",
            trafficOverlay = prefs[SettingsKeys.TRAFFIC_OVERLAY] ?: true,
            autoReroute = prefs[SettingsKeys.AUTO_REROUTE] ?: true,
            speedAlerts = prefs[SettingsKeys.SPEED_ALERTS] ?: false,
            backgroundDetection = prefs[SettingsKeys.BACKGROUND_DETECTION] ?: true,
            hapticFeedback = prefs[SettingsKeys.HAPTIC_FEEDBACK] ?: true
        )
    }
}

// ====
// Main Settings Screen
// ====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsFlow(context).collectAsState(initial = AppSettings())

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTransportModeSheet by remember { mutableStateOf(false) }
    var showMapStyleSheet by remember { mutableStateOf(false) }
    var showDarkModeSheet by remember { mutableStateOf(false) }
    var showTtsSpeedSlider by remember { mutableStateOf(false) }
    var historyClearedMessage by remember { mutableStateOf(false) }

    // Helper to update a single preference
    fun <T> updateSetting(key: Preferences.Key<T>, value: T) {
        scope.launch {
            context.settingsDataStore.edit { prefs ->
                prefs[key] = value
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // ====
            // Profile / App Header Card
            // ====
            item {
                SettingsHeaderCard()
                Spacer(modifier = Modifier.height(8.dp))
            }

            // ====
            // Navigation & Routing Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "Navigation & Routing",
                    icon = Icons.Default.Navigation
                )
            }

            // Default Transport Mode
            item {
                SettingsClickableRow(
                    icon = Icons.Default.DirectionsCar,
                    title = "Default Transport Mode",
                    subtitle = formatTransportMode(settings.defaultTransportMode),
                    onClick = { showTransportModeSheet = true }
                )
            }

            // Auto-Reroute
            item {
                SettingsToggleRow(
                    icon = Icons.Default.AltRoute,
                    title = "Auto-Reroute",
                    subtitle = "Automatically find new route when off-path",
                    checked = settings.autoReroute,
                    onCheckedChange = { updateSetting(SettingsKeys.AUTO_REROUTE, it) }
                )
            }

            // Speed Alerts
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Speed,
                    title = "Speed Alerts",
                    subtitle = "Warn when exceeding speed limit",
                    checked = settings.speedAlerts,
                    onCheckedChange = { updateSetting(SettingsKeys.SPEED_ALERTS, it) }
                )
            }

            item { SettingsDivider() }

            // ====
            // Voice & Sound Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "Voice & Sound",
                    icon = Icons.AutoMirrored.Filled.VolumeUp
                )
            }

            // TTS Toggle
            item {
                SettingsToggleRow(
                    icon = Icons.Default.RecordVoiceOver,
                    title = "Voice Navigation",
                    subtitle = "Text-to-speech turn-by-turn directions",
                    checked = settings.ttsEnabled,
                    onCheckedChange = { updateSetting(SettingsKeys.TTS_ENABLED, it) }
                )
            }

            // TTS Speed
            item {
                AnimatedVisibility(visible = settings.ttsEnabled) {
                    Column {
                        SettingsClickableRow(
                            icon = Icons.Default.Speed,
                            title = "Voice Speed",
                            subtitle = when {
                                settings.ttsSpeed <= 0.5f -> "Slow"
                                settings.ttsSpeed <= 0.8f -> "Slightly Slow"
                                settings.ttsSpeed <= 1.2f -> "Normal"
                                settings.ttsSpeed <= 1.5f -> "Fast"
                                else -> "Very Fast"
                            },
                            onClick = { showTtsSpeedSlider = !showTtsSpeedSlider }
                        )

                        AnimatedVisibility(visible = showTtsSpeedSlider) {
                            TtsSpeedSlider(
                                speed = settings.ttsSpeed,
                                onSpeedChange = { updateSetting(SettingsKeys.TTS_SPEED, it) }
                            )
                        }
                    }
                }
            }

            // Haptic Feedback
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Vibrate on turn notifications",
                    checked = settings.hapticFeedback,
                    onCheckedChange = { updateSetting(SettingsKeys.HAPTIC_FEEDBACK, it) }
                )
            }

            item { SettingsDivider() }

            // ====
            // Map & Display Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "Map & Display",
                    icon = Icons.Default.Map
                )
            }

            // Map Style
            item {
                SettingsClickableRow(
                    icon = Icons.Default.Layers,
                    title = "Map Style",
                    subtitle = settings.mapStyle.replaceFirstChar { it.uppercase() },
                    onClick = { showMapStyleSheet = true }
                )
            }

            // Traffic Overlay
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Traffic,
                    title = "Traffic Overlay",
                    subtitle = "Show live traffic colors on map",
                    checked = settings.trafficOverlay,
                    onCheckedChange = { updateSetting(SettingsKeys.TRAFFIC_OVERLAY, it) }
                )
            }

            // Dark Mode
            item {
                SettingsClickableRow(
                    icon = Icons.Default.DarkMode,
                    title = "Appearance",
                    subtitle = when (settings.darkMode) {
                        "light" -> "Light Mode"
                        "dark" -> "Dark Mode"
                        else -> "System Default"
                    },
                    onClick = { showDarkModeSheet = true }
                )
            }

            item { SettingsDivider() }

            // ====
            // Units & Measurement Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "Units & Measurement",
                    icon = Icons.Default.Straighten
                )
            }

            // Metric / Imperial Toggle
            item {
                SettingsToggleRow(
                    icon = Icons.Default.SwapHoriz,
                    title = "Use Metric Units",
                    subtitle = if (settings.useMetric) "Kilometers, Celsius" else "Miles, Fahrenheit",
                    checked = settings.useMetric,
                    onCheckedChange = { updateSetting(SettingsKeys.USE_METRIC, it) }
                )
            }

            item { SettingsDivider() }

            // ====
            // Activity & Detection Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "Activity & Detection",
                    icon = Icons.Default.DirectionsWalk
                )
            }

            // Background Mode Detection
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Sensors,
                    title = "Background Mode Detection",
                    subtitle = "Auto-detect walking, driving, cycling",
                    checked = settings.backgroundDetection,
                    onCheckedChange = { updateSetting(SettingsKeys.BACKGROUND_DETECTION, it) }
                )
            }

            item { SettingsDivider() }

            // ====
            // Data & Storage Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "Data & Storage",
                    icon = Icons.Default.Storage
                )
            }

            // Clear Trip History
            item {
                SettingsClickableRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "Clear Trip History",
                    subtitle = "Remove all saved trips and analytics data",
                    titleColor = ErrorRed,
                    onClick = { showClearHistoryDialog = true }
                )
            }

            item { SettingsDivider() }

            // ====
            // About Section
            // ====
            item {
                SettingsSectionHeader(
                    title = "About",
                    icon = Icons.Default.Info
                )
            }

            item {
                SettingsClickableRow(
                    icon = Icons.Default.Info,
                    title = "About This App",
                    subtitle = "Version, licenses, and credits",
                    onClick = { showAboutDialog = true }
                )
            }

            // ====
            // API Status Card
            // ====
            item {
                Spacer(modifier = Modifier.height(16.dp))
                ApiStatusCard()
            }

            // Cleared confirmation
            item {
                AnimatedVisibility(visible = historyClearedMessage) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SuccessGreen.copy(alpha = 0.1f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen
                            )
                            Text(
                                "Trip history cleared successfully",
                                color = SuccessGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    // ====
    // Bottom Sheets & Dialogs
    // ====

    // Transport Mode Bottom Sheet
    if (showTransportModeSheet) {
        TransportModeBottomSheet(
            currentMode = settings.defaultTransportMode,
            onModeSelected = { mode ->
                updateSetting(SettingsKeys.DEFAULT_TRANSPORT_MODE, mode)
                showTransportModeSheet = false
            },
            onDismiss = { showTransportModeSheet = false }
        )
    }

    // Map Style Bottom Sheet
    if (showMapStyleSheet) {
        MapStyleBottomSheet(
            currentStyle = settings.mapStyle,
            onStyleSelected = { style ->
                updateSetting(SettingsKeys.MAP_STYLE, style)
                showMapStyleSheet = false
            },
            onDismiss = { showMapStyleSheet = false }
        )
    }

    // Dark Mode Bottom Sheet
    if (showDarkModeSheet) {
        DarkModeBottomSheet(
            currentMode = settings.darkMode,
            onModeSelected = { mode ->
                updateSetting(SettingsKeys.DARK_MODE, mode)
                showDarkModeSheet = false
            },
            onDismiss = { showDarkModeSheet = false }
        )
    }

    // Clear History Confirmation Dialog
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    "Clear Trip History?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "This will permanently delete all your saved trips, " +
                            "analytics data, and route history. This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Clear route history in ViewModel
                        viewModel.refreshTrafficData() // This resets routeHistory
                        showClearHistoryDialog = false
                        historyClearedMessage = true
                        scope.launch {
                            kotlinx.coroutines.delay(3000)
                            historyClearedMessage = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRed
                    )
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // About Dialog
    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

// ====
// Header Card
// ====

@Composable
private fun SettingsHeaderCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(GradientStart, GradientMid, GradientEnd)
                    )
                )
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Route,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Column {
                    Text(
                        "Transport Optimizer",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        "Smart Navigation & Route Planning",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

// ====
// Section Header
// ====

@Composable
private fun SettingsSectionHeader(
    title: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = ElectricBlue,
            modifier = Modifier.size(20.dp)
        )
        Text(
            title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = ElectricBlue,
            letterSpacing = 0.5.sp
        )
    }
}

// ====
// Toggle Row
// ====

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
            Text(
                subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricBlue,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

// ====
// Clickable Row
// ====

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (titleColor == ErrorRed) ErrorRed
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = titleColor
            )
            Text(
                subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}

// ====
// Divider
// ====

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

// ====
// TTS Speed Slider
// ====

@Composable
private fun TtsSpeedSlider(
    speed: Float,
    onSpeedChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Slow", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${"%.1f".format(speed)}x",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricBlue
                )
                Text("Fast", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = speed,
                onValueChange = onSpeedChange,
                valueRange = 0.25f..2.0f,
                steps = 6,
                colors = SliderDefaults.colors(
                    thumbColor = ElectricBlue,
                    activeTrackColor = ElectricBlue,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}

// ====
// Transport Mode Bottom Sheet
// ====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransportModeBottomSheet(
    currentMode: String,
    onModeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(
        Triple("CAR", Icons.Default.DirectionsCar, "Driving"),
        Triple("WALKING", Icons.Default.DirectionsWalk, "Walking"),
        Triple("CYCLING", Icons.Default.DirectionsBike, "Cycling"),
        Triple("BUS", Icons.Default.DirectionsBus, "Transit"),
        Triple("TRAIN", Icons.Default.Train, "Train"),
        Triple("SUBWAY", Icons.Default.Subway, "Subway")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                "Default Transport Mode",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
            Text(
                "Choose your preferred mode of transportation",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            modes.forEach { (mode, icon, label) ->
                val isSelected = currentMode == mode
                ListItem(
                    headlineContent = {
                        Text(
                            label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ElectricBlue.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = label,
                                tint = if (isSelected) ElectricBlue
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingContent = {
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = ElectricBlue
                            )
                        }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onModeSelected(mode) }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ====
// Map Style Bottom Sheet
// ====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapStyleBottomSheet(
    currentStyle: String,
    onStyleSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val styles = listOf(
        Triple("standard", Icons.Default.Map, "Standard — Classic road map view"),
        Triple("satellite", Icons.Default.Satellite, "Satellite — Aerial imagery"),
        Triple("terrain", Icons.Default.Terrain, "Terrain — Elevation and contours")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                "Map Style",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            styles.forEach { (style, icon, description) ->
                val isSelected = currentStyle == style
                val parts = description.split(" — ")
                ListItem(
                    headlineContent = {
                        Text(
                            parts[0],
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    supportingContent = {
                        if (parts.size > 1) {
                            Text(
                                parts[1],
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ElectricBlue.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = style,
                                tint = if (isSelected) ElectricBlue
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingContent = {
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = ElectricBlue
                            )
                        }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onStyleSelected(style) }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ====
// Dark Mode Bottom Sheet
// ====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DarkModeBottomSheet(
    currentMode: String,
    onModeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(
        Triple("system", Icons.Default.SettingsBrightness, "System Default"),
        Triple("light", Icons.Default.LightMode, "Light Mode"),
        Triple("dark", Icons.Default.DarkMode, "Dark Mode")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                "Appearance",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            modes.forEach { (mode, icon, label) ->
                val isSelected = currentMode == mode
                ListItem(
                    headlineContent = {
                        Text(
                            label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ElectricBlue.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = label,
                                tint = if (isSelected) ElectricBlue
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingContent = {
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = ElectricBlue
                            )
                        }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onModeSelected(mode) }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ====
// API Status Card
// ====

@Composable
private fun ApiStatusCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "API Services",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val apis = listOf(
                Triple("OSRM Routing", "Free — No key", SuccessGreen),
                Triple("Nominatim Geocoding", "Free — No key", SuccessGreen),
                Triple("Open-Meteo Weather", "Free — No key", SuccessGreen),
                Triple("TomTom Traffic", "Free tier — 2,500/day", Amber),
                Triple("Transitland Transit", "Free", SuccessGreen),
                Triple("OSMDroid Maps", "Free — No key", SuccessGreen)
            )

            apis.forEach { (name, status, color) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            name,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        status,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

// ====
// About Dialog
// ====

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(GradientStart, GradientEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Route,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                "Transportation Network Optimizer",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AboutInfoRow("Version", "1.0.0")
                AboutInfoRow("Build", "2024.06.00 (Compose BOM)")
                AboutInfoRow("Min SDK", "26 (Android 8.0)")
                AboutInfoRow("Target SDK", "34 (Android 14)")

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    "Powered By",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val technologies = listOf(
                    "Kotlin + Jetpack Compose",
                    "OSMDroid Maps",
                    "OSRM Routing Engine",
                    "TomTom Traffic API",
                    "Nominatim Geocoding",
                    "Open-Meteo Weather",
                    "Transitland GTFS",
                    "Vico Charts"
                )
                technologies.forEach { tech ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue)
                        )
                        Text(
                            tech,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    "Datasets",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val datasets = listOf(
                    "US-TransportationMode",
                    "Collecty Sensor Data",
                    "Transportation Networks Library",
                    "GTFS Public Transit Data",
                    "Smart Mobility Traffic Dataset"
                )
                datasets.forEach { ds ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(Teal)
                        )
                        Text(
                            ds,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    "Algorithms: TSP (Nearest Neighbor + 2-Opt), " +
                            "VRP (Clarke-Wright Savings), Dijkstra Shortest Path, " +
                            "Betweenness Centrality, BPR Traffic Assignment",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue
                )
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ====
// Utility
// ====

private fun formatTransportMode(mode: String): String {
    return when (mode) {
        "CAR" -> "🚗 Driving"
        "WALKING" -> "🚶 Walking"
        "CYCLING" -> "🚲 Cycling"
        "BUS" -> "🚌 Bus"
        "TRAIN" -> "🚆 Train"
        "SUBWAY" -> "🚇 Subway"
        "TRAM" -> "🚊 Tram"
        else -> "🚗 Driving"
    }
}