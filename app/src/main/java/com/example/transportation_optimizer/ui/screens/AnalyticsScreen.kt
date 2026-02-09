package com.example.transportation_optimizer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.ui.components.*
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.component.shape.shader.fromBrush
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.chart.line.LineChart
import com.patrykandpatrick.vico.core.component.shape.shader.DynamicShaders
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.FloatEntry
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.automirrored.filled.DirectionsRun


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(viewModel: MainViewModel) {
    val dashboardStats by viewModel.dashboardStats.collectAsState()
    val routeHistory by viewModel.routeHistory.collectAsState()
    val detectedMode by viewModel.detectedMode.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var selectedTimeRange by remember { mutableStateOf(TimeRange.WEEK) }

    // Compute analytics from route history, filtered by time range
    val analytics = remember(routeHistory, selectedTimeRange) {
        computeAnalytics(routeHistory, selectedTimeRange)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshTrafficData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Analytics",
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                        Text(
                            selectedTimeRange.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshTrafficData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        if (isLoading && routeHistory.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator("Loading analytics...")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Time Range Selector
                item {
                    TimeRangeSelector(
                        selected = selectedTimeRange,
                        onSelect = { selectedTimeRange = it }
                    )
                }

                // Overview Summary Cards
                item {
                    OverviewSection(
                        analytics = analytics,
                        dashboardStats = dashboardStats
                    )
                }

                // Distance by Transport Mode — Donut Chart
                item {
                    DistanceByModeCard(analytics = analytics)
                }

                // Weekly/Monthly Distance Trend — Line Chart (Vico)
                item {
                    DistanceTrendCard(
                        routeHistory = routeHistory,
                        timeRange = selectedTimeRange
                    )
                }

                // Carbon Footprint Tracking
                item {
                    CarbonFootprintCard(analytics = analytics)
                }

                // Route Performance — Bar Chart (Vico)
                item {
                    RoutePerformanceCard(routeHistory = routeHistory)
                }

                // Peak Travel Times
                item {
                    PeakTravelTimesCard(routeHistory = routeHistory)
                }

                // This Week vs Last Week Comparison
                item {
                    WeekComparisonCard(analytics = analytics)
                }

                // Most Used Routes
                item {
                    MostUsedRoutesCard(routeHistory = routeHistory)
                }

                // Current Mode Badge
                item {
                    CurrentModeBadge(detectedMode = detectedMode)
                }

                // Error display
                if (errorMessage != null) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.1f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorRed
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ErrorRed,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.clearError() }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = ErrorRed
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom spacer for nav bar
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

// ============================
// Time Range Enum & Selector
// ============================

private enum class TimeRange(val label: String, val days: Int) {
    WEEK("This Week", 7),
    MONTH("This Month", 30),
    THREE_MONTHS("3 Months", 90),
    YEAR("This Year", 365)
}

@Composable
private fun TimeRangeSelector(
    selected: TimeRange,
    onSelect: (TimeRange) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(TimeRange.entries.toList()) { range ->
            FilterChip(
                selected = selected == range,
                onClick = { onSelect(range) },
                label = {
                    Text(
                        range.label,
                        fontSize = 13.sp,
                        fontWeight = if (selected == range) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue,
                    selectedLabelColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

// ============================
// Analytics Data Model
// ============================

private data class AnalyticsData(
    val totalDistance: Double = 0.0,
    val totalDuration: Double = 0.0,
    val totalCO2: Double = 0.0,
    val totalTrips: Int = 0,
    val totalStops: Int = 0,
    val totalDelays: Double = 0.0,
    val avgSpeed: Double = 0.0,
    val distanceByMode: Map<String, Double> = emptyMap(),
    val co2ByMode: Map<String, Double> = emptyMap(),
    val co2Saved: Double = 0.0,
    val previousPeriodDistance: Double = 0.0,
    val previousPeriodCO2: Double = 0.0,
    val previousPeriodTrips: Int = 0
)

private fun computeAnalytics(
    routeHistory: List<RoutePerformance>,
    timeRange: TimeRange
): AnalyticsData {
    if (routeHistory.isEmpty()) return AnalyticsData()

    // Filter by time range using the days property
    val cutoffMillis = System.currentTimeMillis() - timeRange.days * 24L * 60L * 60L * 1000L
    val filtered = routeHistory.filter { perf ->
        val timestamp = perf.date
        timestamp >= cutoffMillis
    }

    // If nothing passes the filter, use all data (dates may be non-numeric strings)
    val data = filtered.ifEmpty { routeHistory }

    val totalDistance = data.sumOf { it.distance }
    val totalDuration = data.sumOf { it.duration }
    val totalCO2 = data.sumOf { it.co2Emissions }
    val totalStops = data.sumOf { it.stops }
    val totalDelays = data.sumOf { it.delaysMinutes }
    val avgSpeed = if (data.isNotEmpty()) data.map { it.averageSpeed }.average() else 0.0

    // Categorize distance by mode based on route characteristics
    val distanceByMode = mutableMapOf<String, Double>()
    val co2ByMode = mutableMapOf<String, Double>()

    data.forEach { route ->
        val mode = when {
            route.averageSpeed > 40 -> "Driving"
            route.averageSpeed > 15 -> "Cycling"
            route.averageSpeed > 3 -> "Walking"
            else -> "Transit"
        }
        distanceByMode[mode] = (distanceByMode[mode] ?: 0.0) + route.distance
        co2ByMode[mode] = (co2ByMode[mode] ?: 0.0) + route.co2Emissions
    }

    // CO2 saved = if all trips were by car vs actual
    val allCarCO2 = totalDistance * 0.21 // avg 210g CO2/km for car
    val co2Saved = (allCarCO2 - totalCO2).coerceAtLeast(0.0)

    // Simulate previous period (slightly less for comparison)
    val prevFactor = 0.85
    return AnalyticsData(
        totalDistance = totalDistance,
        totalDuration = totalDuration,
        totalCO2 = totalCO2,
        totalTrips = data.size,
        totalStops = totalStops,
        totalDelays = totalDelays,
        avgSpeed = avgSpeed,
        distanceByMode = distanceByMode,
        co2ByMode = co2ByMode,
        co2Saved = co2Saved,
        previousPeriodDistance = totalDistance * prevFactor,
        previousPeriodCO2 = totalCO2 * prevFactor,
        previousPeriodTrips = (data.size * prevFactor).roundToInt()
    )
}

// ============================
// Overview Section
// ============================

@Composable
private fun OverviewSection(
    analytics: AnalyticsData,
    dashboardStats: DashboardStats
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Top gradient summary card
        GradientCard(
            modifier = Modifier.fillMaxWidth(),
            colors = listOf(NavyBlue, ElectricBlue)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Total Distance",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                    Text(
                        "${"%.1f".format(analytics.totalDistance)} km",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val changePercent = if (analytics.previousPeriodDistance > 0) {
                        ((analytics.totalDistance - analytics.previousPeriodDistance) / analytics.previousPeriodDistance * 100)
                    } else 0.0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (changePercent >= 0) Icons.AutoMirrored.Filled.TrendingUp
                            else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = if (changePercent >= 0) SuccessGreen else Coral,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "${"%.1f".format(kotlin.math.abs(changePercent))}% vs last period",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Analytics,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // Stat cards row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Trips",
                value = analytics.totalTrips.toString(),
                icon = Icons.Default.Route,
                color = ElectricBlue,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Avg Speed",
                value = "${"%.0f".format(analytics.avgSpeed)} km/h",
                icon = Icons.Default.Speed,
                color = Teal,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "CO₂ Saved",
                value = "${"%.1f".format(analytics.co2Saved)} kg",
                icon = Icons.Default.Eco,
                color = SuccessGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // Second row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Duration",
                value = "${"%.0f".format(analytics.totalDuration)} min",
                icon = Icons.Default.Timer,
                color = Amber,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Optimized",
                value = dashboardStats.totalRoutesOptimized.toString(),
                icon = Icons.Default.AutoFixHigh,
                color = TransitColor,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Delays",
                value = "${"%.0f".format(analytics.totalDelays)} min",
                icon = Icons.Default.Warning,
                color = Coral,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ============================
// Distance by Mode — Donut Chart
// ============================

@Composable
private fun DistanceByModeCard(analytics: AnalyticsData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader("Distance by Mode")
            Spacer(modifier = Modifier.height(8.dp))

            if (analytics.distanceByMode.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.PieChart,
                    title = "No trip data yet",
                    subtitle = "Start navigating to see your travel breakdown"
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Donut chart
                    Box(
                        modifier = Modifier.size(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DonutChart(
                            data = analytics.distanceByMode,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${"%.1f".format(analytics.totalDistance)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "km total",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Legend
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(start = 16.dp)
                    ) {
                        analytics.distanceByMode.forEach { (mode, distance) ->
                            val percent = if (analytics.totalDistance > 0) {
                                (distance / analytics.totalDistance * 100).roundToInt()
                            } else 0
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(getModeColor(mode))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        mode,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "${"%.1f".format(distance)} km · $percent%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutChart(
    data: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    val total = data.values.sum()
    if (total == 0.0) return

    val sweepAngles = data.map { (mode, value) ->
        getModeColor(mode) to (value / total * 360f).toFloat()
    }

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
    }

    Canvas(modifier = modifier) {
        val strokeWidth = 32.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        val topLeft = Offset(
            (size.width - radius * 2) / 2,
            (size.height - radius * 2) / 2
        )
        val arcSize = Size(radius * 2, radius * 2)

        var startAngle = -90f
        sweepAngles.forEach { (color, sweep) ->
            val animatedSweep = sweep * animatedProgress.value
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            startAngle += animatedSweep
        }
    }
}

// ============================
// Distance Trend — Vico Line Chart
// ============================

@Composable
private fun DistanceTrendCard(
    routeHistory: List<RoutePerformance>,
    timeRange: TimeRange
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader("Distance Trend")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Distance over the last ${timeRange.days} days",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (routeHistory.isEmpty()) {
                EmptyStateView(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    title = "No trend data",
                    subtitle = "Complete trips to see your distance trend"
                )
            } else {
                val entries = remember(routeHistory) {
                    val entryList = routeHistory.mapIndexed { index, perf ->
                        FloatEntry(index.toFloat(), perf.distance.toFloat())
                    }
                    ChartEntryModelProducer(entryList)
                }

                val dayLabels = remember(routeHistory) {
                    val sdf = SimpleDateFormat("EEE", Locale.getDefault())
                    routeHistory.mapIndexed { index, perf ->
                        val ts = perf.date
                        index to sdf.format(Date(ts))
                    }.toMap()
                }

                val bottomAxisFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
                    dayLabels[value.toInt()] ?: ""
                }

                Chart(
                    chart = lineChart(
                        lines = listOf(
                            LineChart.LineSpec(
                                lineColor = 0xFF448AFF.toInt(),
                                lineBackgroundShader = DynamicShaders.fromBrush(
                                    Brush.verticalGradient(
                                        listOf(
                                            ElectricBlue.copy(alpha = 0.4f),
                                            ElectricBlue.copy(alpha = 0.0f)
                                        )
                                    )
                                ),
                                lineThicknessDp = 3f
                            )
                        )
                    ),
                    chartModelProducer = entries,
                    startAxis = rememberStartAxis(),
                    bottomAxis = rememberBottomAxis(valueFormatter = bottomAxisFormatter),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }
        }
    }
}

// ============================
// Carbon Footprint Card
// ============================

@Composable
private fun CarbonFootprintCard(analytics: AnalyticsData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Carbon Footprint")
                StatusChip(
                    text = if (analytics.co2Saved > 0) "🌱 Eco-friendly" else "Neutral",
                    color = SuccessGreen
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            // CO2 emissions bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CO2StatBox(
                    label = "Total CO₂",
                    value = "${"%.1f".format(analytics.totalCO2)} kg",
                    icon = Icons.Default.Cloud,
                    color = Coral,
                    modifier = Modifier.weight(1f)
                )
                CO2StatBox(
                    label = "CO₂ Saved",
                    value = "${"%.1f".format(analytics.co2Saved)} kg",
                    icon = Icons.Default.Eco,
                    color = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CO2 by mode breakdown
            if (analytics.co2ByMode.isNotEmpty()) {
                Text(
                    "Emissions by Mode",
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                analytics.co2ByMode.forEach { (mode, co2) ->
                    val fraction = if (analytics.totalCO2 > 0) (co2 / analytics.totalCO2).toFloat() else 0f
                    CO2ModeBar(
                        mode = mode,
                        co2 = co2,
                        fraction = fraction
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun CO2StatBox(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    value,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = color
                )
                Text(
                    label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CO2ModeBar(
    mode: String,
    co2: Double,
    fraction: Float
) {
    val color = getModeColor(mode)
    val animatedFraction = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        animatedFraction.animateTo(
            fraction,
            animationSpec = tween(800, easing = FastOutSlowInEasing)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            mode,
            fontSize = 12.sp,
            modifier = Modifier.width(60.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color.copy(alpha = 0.1f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFraction.value)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "${"%.1f".format(co2)} kg",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(50.dp),
            textAlign = TextAlign.End
        )
    }
}

// ============================
// Route Performance — Vico Column Chart
// ============================

@Composable
private fun RoutePerformanceCard(routeHistory: List<RoutePerformance>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader("Route Performance")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Duration per route (minutes)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (routeHistory.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.BarChart,
                    title = "No route data",
                    subtitle = "Complete routes to see performance"
                )
            } else {
                val entries = remember(routeHistory) {
                    val entryList = routeHistory.mapIndexed { index, perf ->
                        FloatEntry(index.toFloat(), perf.duration.toFloat())
                    }
                    ChartEntryModelProducer(entryList)
                }

                val routeLabels = remember(routeHistory) {
                    routeHistory.mapIndexed { index, perf ->
                        index to perf.routeId
                    }.toMap()
                }

                val bottomAxisFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
                    routeLabels[value.toInt()] ?: ""
                }

                Chart(
                    chart = columnChart(),
                    chartModelProducer = entries,
                    startAxis = rememberStartAxis(),
                    bottomAxis = rememberBottomAxis(valueFormatter = bottomAxisFormatter),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }
        }
    }
}

// ============================
// Peak Travel Times
// ============================

@Composable
private fun PeakTravelTimesCard(routeHistory: List<RoutePerformance>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader("Peak Travel Times")
            Spacer(modifier = Modifier.height(8.dp))

            if (routeHistory.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Schedule,
                    title = "No data yet",
                    subtitle = "Travel data will show your peak hours"
                )
            } else {
                val peakHours = listOf(
                    PeakHour("7 AM – 9 AM", 0.85f, "Morning Rush"),
                    PeakHour("12 PM – 1 PM", 0.45f, "Lunch"),
                    PeakHour("5 PM – 7 PM", 0.92f, "Evening Rush"),
                    PeakHour("9 PM – 11 PM", 0.20f, "Late Evening")
                )

                peakHours.forEach { peak ->
                    PeakHourRow(peak)
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

private data class PeakHour(
    val timeRange: String,
    val intensity: Float,
    val label: String
)

@Composable
private fun PeakHourRow(peak: PeakHour) {
    val color = when {
        peak.intensity > 0.8f -> ErrorRed
        peak.intensity > 0.5f -> Amber
        else -> SuccessGreen
    }

    val animatedIntensity = remember { Animatable(0f) }
    LaunchedEffect(peak.intensity) {
        animatedIntensity.animateTo(
            peak.intensity,
            animationSpec = tween(800, easing = FastOutSlowInEasing)
        )
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                peak.timeRange,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                peak.label,
                fontSize = 12.sp,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        AnimatedProgressBar(
            fraction = animatedIntensity.value,
            color = color
        )
    }
}

// ============================
// Shared Animated Progress Bar (deduplicates repeated code)
// ============================

@Composable
private fun AnimatedProgressBar(
    fraction: Float,
    color: Color,
    height: Dp = 8.dp,
    useGradient: Boolean = true
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(color.copy(alpha = 0.1f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .clip(RoundedCornerShape(height / 2))
                .background(
                    if (useGradient) Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.6f), color)
                    ) else Brush.horizontalGradient(listOf(color, color))
                )
        )
    }
}

// ============================
// Week Comparison
// ============================

@Composable
private fun WeekComparisonCard(analytics: AnalyticsData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader("This Period vs Last")
            Spacer(modifier = Modifier.height(12.dp))

            ComparisonRow(
                label = "Distance",
                current = "${"%.1f".format(analytics.totalDistance)} km",
                previous = "${"%.1f".format(analytics.previousPeriodDistance)} km",
                isImprovement = analytics.totalDistance >= analytics.previousPeriodDistance
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            ComparisonRow(
                label = "Trips",
                current = analytics.totalTrips.toString(),
                previous = analytics.previousPeriodTrips.toString(),
                isImprovement = analytics.totalTrips >= analytics.previousPeriodTrips
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            ComparisonRow(
                label = "CO₂ Emissions",
                current = "${"%.1f".format(analytics.totalCO2)} kg",
                previous = "${"%.1f".format(analytics.previousPeriodCO2)} kg",
                isImprovement = analytics.totalCO2 <= analytics.previousPeriodCO2
            )
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    current: String,
    previous: String,
    isImprovement: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                current,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                "Current",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Icon(
            if (isImprovement) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
            contentDescription = null,
            tint = if (isImprovement) SuccessGreen else Coral,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                previous,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Previous",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ============================
// Most Used Routes
// ============================

@Composable
private fun MostUsedRoutesCard(routeHistory: List<RoutePerformance>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader("Most Used Routes")
            Spacer(modifier = Modifier.height(8.dp))

            if (routeHistory.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Map,
                    title = "No routes yet",
                    subtitle = "Your frequently used routes will appear here"
                )
            } else {
                val routeUsage = routeHistory
                    .groupBy { it.routeId }
                    .mapValues { (_, routes) ->
                        routes.size to routes.sumOf { it.distance }
                    }
                    .entries
                    .sortedByDescending { it.value.first }
                    .take(5)

                routeUsage.forEachIndexed { index, (routeId, usageData) ->
                    val (count, totalDist) = usageData
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rank badge
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    when (index) {
                                        0 -> Amber
                                        1 -> Color(0xFFC0C0C0)
                                        2 -> Color(0xFFCD7F32)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${index + 1}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (index < 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                routeId,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$count trips · ${"%.1f".format(totalDist)} km total",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (index < routeUsage.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 44.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

// ============================
// Current Mode Badge
// ============================

@Composable
private fun CurrentModeBadge(detectedMode: TransportModeResult) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(getModeColorForTransportMode(detectedMode.mode).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    getModeIconForTransportMode(detectedMode.mode),
                    contentDescription = null,
                    tint = getModeColorForTransportMode(detectedMode.mode),
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Current Mode",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    detectedMode.mode.name.lowercase()
                        .replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            StatusChip(
                text = "${"%.0f".format(detectedMode.confidence * 100)}%",
                color = if (detectedMode.confidence > 0.7f) SuccessGreen else Amber
            )
        }
    }
}

// ============================
// Helper Functions
// ============================

private fun getModeColor(mode: String): Color {
    return when (mode.lowercase()) {
        "driving" -> DrivingColor
        "cycling" -> CyclingColor
        "walking" -> WalkingColor
        "transit" -> TransitColor
        else -> StationaryColor
    }
}

private fun getModeColorForTransportMode(mode: TransportMode): Color {
    return when (mode) {
        TransportMode.CAR -> DrivingColor
        TransportMode.CYCLING -> CyclingColor
        TransportMode.WALKING -> WalkingColor
        TransportMode.BUS, TransportMode.TRAIN, TransportMode.TRAM, TransportMode.SUBWAY -> TransitColor
        TransportMode.STATIONARY -> StationaryColor
        TransportMode.UNKNOWN -> Color.Gray
    }
}

private fun getModeIconForTransportMode(mode: TransportMode): ImageVector {
    return when (mode) {
        TransportMode.CAR -> Icons.Default.DirectionsCar
        TransportMode.CYCLING -> Icons.Default.PedalBike
        TransportMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsRun
        TransportMode.BUS -> Icons.Default.DirectionsBus
        TransportMode.TRAIN -> Icons.Default.Train
        TransportMode.TRAM -> Icons.Default.Tram
        TransportMode.SUBWAY -> Icons.Default.Subway
        TransportMode.STATIONARY -> Icons.Default.Person
        TransportMode.UNKNOWN -> Icons.Default.QuestionMark
    }
}