@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.network.GeocodingResult
import com.example.transportation_optimizer.network.RedditPost
import com.example.transportation_optimizer.network.SentimentType
import com.example.transportation_optimizer.ui.theme.*

// ============================================================
// 🔍 SEARCH BAR — Google Maps style "Where do you want to go?"
// ============================================================

@Composable
fun TransportSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Where do you want to go?",
    onClick: (() -> Unit)? = null,
    readOnly: Boolean = false,
    leadingIcon: ImageVector = Icons.Default.Search
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(28.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            if (readOnly) {
                Text(
                    text = if (query.isEmpty()) placeholder else query,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (query.isEmpty())
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    decorationBox = { innerTextField ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
            if (query.isNotEmpty() && !readOnly) {
                IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ============================================================
// 🗺️ ROUTE CARD — Shows a route option (Drive/Walk/Cycle/Transit)
// ============================================================

@Composable
fun RouteCard(
    mode: TransportMode,
    distance: String,
    duration: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trafficDelay: String = "",
    co2Estimate: String = "",
    isSelected: Boolean = false
) {
    val modeColor = getModeColor(mode)
    val modeIcon = getModeIcon(mode)
    val modeLabel = getModeName(mode)

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isSelected) Modifier.border(2.dp, modeColor, RoundedCornerShape(16.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                modeColor.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(modeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = modeLabel,
                    tint = modeColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))

            // Route info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) modeColor else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = distance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = " · ",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = duration,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (trafficDelay.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = trafficDelay,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningYellow
                    )
                }
            }

            // CO2 badge
            if (co2Estimate.isNotEmpty()) {
                Column(horizontalAlignment = Alignment.End) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = "CO2",
                        tint = SuccessGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = co2Estimate,
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ============================================================
// 🚦 TRAFFIC BADGE — Congestion level indicator
// ============================================================

@Composable
fun TrafficBadge(
    congestionLevel: CongestionLevel,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    val (color, label) = when (congestionLevel) {
        CongestionLevel.FREE_FLOW -> Pair(SuccessGreen, "Free Flow")
        CongestionLevel.LIGHT -> Pair(Color(0xFF8BC34A), "Light")
        CongestionLevel.MODERATE -> Pair(WarningYellow, "Moderate")
        CongestionLevel.HEAVY -> Pair(Coral, "Heavy")
        CongestionLevel.SEVERE -> Pair(ErrorRed, "Severe")
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            if (showLabel) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ============================================================
// 🌤️ WEATHER CARD — Compact weather display
// ============================================================

@Composable
fun WeatherCard(
    weather: WeatherCondition?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (weather == null) return

    val weatherIcon = getWeatherIcon(weather.condition)
    val weatherLabel = getWeatherLabel(weather.condition)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        if (compact) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = weatherIcon,
                    contentDescription = weatherLabel,
                    tint = getWeatherColor(weather.condition),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${weather.temperature.toInt()}°",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = weatherLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = weatherLabel,
                        tint = getWeatherColor(weather.condition),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${weather.temperature.toInt()}°C",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = weatherLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeatherDetail(
                        icon = Icons.Default.WaterDrop,
                        label = "Humidity",
                        value = "${weather.humidity.toInt()}%"
                    )
                    WeatherDetail(
                        icon = Icons.Default.Air,
                        label = "Wind",
                        value = "${weather.windSpeed.toInt()} km/h"
                    )
                    WeatherDetail(
                        icon = Icons.Default.Visibility,
                        label = "Visibility",
                        value = "${weather.visibility.toInt()} km"
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherDetail(
    icon: ImageVector,
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ============================================================
// 📍 SEARCH RESULT ITEM — For autocomplete results
// ============================================================

@Composable
fun SearchResultItem(
    result: GeocodingResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getCategoryIcon(result.category),
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.name.split(",").firstOrNull() ?: result.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (result.city.isNotEmpty()) append(result.city)
                        if (result.state.isNotEmpty()) {
                            if (isNotEmpty()) append(", ")
                            append(result.state)
                        }
                        if (result.country.isNotEmpty()) {
                            if (isNotEmpty()) append(", ")
                            append(result.country)
                        }
                    }.ifEmpty { result.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================
// 🚌 TRANSIT STOP CARD — Nearby stop with distance
// ============================================================

@Composable
fun TransitStopCard(
    stop: GTFSStop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    distance: String = "",
    isFavorite: Boolean = false,
    onFavoriteClick: () -> Unit = {}
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TransitColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsBus,
                    contentDescription = null,
                    tint = TransitColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.stopName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (distance.isNotEmpty()) {
                    Text(
                        text = distance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onFavoriteClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ============================================================
// 🚗 TRANSPORT MODE CHIP — Selectable mode chip
// ============================================================

@Composable
fun TransportModeChip(
    mode: TransportMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = getModeColor(mode)
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = getModeName(mode),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        leadingIcon = {
            Icon(
                imageVector = getModeIcon(mode),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color.copy(alpha = 0.15f),
            selectedLabelColor = color,
            selectedLeadingIconColor = color
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = color.copy(alpha = 0.3f),
            selectedBorderColor = color,
            enabled = true,
            selected = isSelected
        )
    )
}

// ============================================================
// 📊 INCIDENT CARD — Traffic incident display
// ============================================================

@Composable
fun IncidentCard(
    incident: Map<String, String>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val severity = incident["severity"] ?: "unknown"
    val incidentColor = when (severity.lowercase()) {
        "major" -> ErrorRed
        "moderate" -> WarningYellow
        "minor" -> InfoBlue
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(incidentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getIncidentIcon(incident["type"] ?: ""),
                    contentDescription = null,
                    tint = incidentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = incident["description"] ?: "Traffic Incident",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (incident["road"] != null) {
                        Text(
                            text = incident["road"] ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = " · ",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusChip(
                        text = severity.replaceFirstChar { it.uppercase() },
                        color = incidentColor
                    )
                }
            }
        }
    }
}

// ============================================================
// 💬 SENTIMENT POST CARD — Reddit post with sentiment
// ============================================================

@Composable
fun SentimentPostCard(
    post: RedditPost,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val sentimentColor = when (post.sentiment.type) {
        SentimentType.VERY_POSITIVE -> SuccessGreen
        SentimentType.POSITIVE -> Color(0xFF8BC34A)
        SentimentType.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        SentimentType.NEGATIVE -> Coral
        SentimentType.VERY_NEGATIVE -> ErrorRed
    }
    val sentimentEmoji = when (post.sentiment.type) {
        SentimentType.VERY_POSITIVE -> "😊"
        SentimentType.POSITIVE -> "🙂"
        SentimentType.NEUTRAL -> "😐"
        SentimentType.NEGATIVE -> "😟"
        SentimentType.VERY_NEGATIVE -> "😡"
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = sentimentEmoji, fontSize = 18.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "r/${post.subreddit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    Text(
                        text = " · ↑${post.score} · 💬${post.numComments}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusChip(
                    text = post.sentiment.type.name.replace("_", " ")
                        .lowercase()
                        .replaceFirstChar { it.uppercase() },
                    color = sentimentColor
                )
            }
            if (post.sentiment.keywords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    post.sentiment.keywords.take(3).forEach { keyword ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = keyword,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// 🏃 TRIP LOG CARD — Auto-detected trip display
// ============================================================

@Composable
fun TripLogCard(
    mode: TransportMode,
    distance: String,
    duration: String,
    co2: String,
    startTime: String,
    modifier: Modifier = Modifier
) {
    val modeColor = getModeColor(mode)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(modeColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getModeIcon(mode),
                    contentDescription = null,
                    tint = modeColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = getModeName(mode),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "$distance · $duration",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = startTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = co2,
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen
                    )
                }
            }
        }
    }
}

// ============================================================
// 🧭 TURN INSTRUCTION CARD — Navigation turn-by-turn item
// ============================================================

@Suppress("SpellCheckingInspection")
@Composable
fun TurnInstructionCard(
    waypoint: NavigationWaypoint,
    modifier: Modifier = Modifier,
    isNext: Boolean = false
) {
    val turnIcon = when (waypoint.turnType.lowercase()) {
        "left" -> Icons.Default.TurnLeft
        "right" -> Icons.Default.TurnRight
        "slight left" -> Icons.Default.TurnSlightLeft
        "slight right" -> Icons.Default.TurnSlightRight
        "sharp left" -> Icons.Default.TurnSharpLeft
        "sharp right" -> Icons.Default.TurnSharpRight
        "uturn" -> Icons.Default.UTurnLeft
        "arrive" -> Icons.Default.Flag
        else -> Icons.Default.Straight
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (isNext) ElectricBlue.copy(alpha = 0.08f)
                else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isNext) ElectricBlue.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = turnIcon,
                contentDescription = null,
                tint = if (isNext) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = waypoint.instruction,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (waypoint.streetName.isNotEmpty()) {
                Text(
                    text = waypoint.streetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = formatTurnDistance(waypoint.distance),
            style = MaterialTheme.typography.labelMedium,
            color = if (isNext) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

// ============================================================
// 📊 QUICK ACTION CHIP — Home, Work, Recent places
// ============================================================

@Composable
fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = modifier,
        shape = RoundedCornerShape(20.dp)
    )
}

// ============================================================
// EXISTING COMPONENTS (kept & polished)
// ============================================================

@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(GradientStart, GradientMid),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(colors))
                .padding(20.dp),
            content = content
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Card(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun FeatureButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String = "",
    onActionClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (action.isNotEmpty()) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = action,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlue
                )
            }
        }
    }
}

@Composable
fun LoadingIndicator(message: String = "Processing...") {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun StatusChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String = "",
    onAction: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
        if (actionLabel.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun AnimatedCounter(targetValue: Int, label: String, color: Color) {
    val animatedValue by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "counter"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$animatedValue",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color.Gray
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ============================================================
// 🔄 SHIMMER LOADING — Skeleton screen placeholder
// ============================================================

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    val shimmerColors = listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    Box(
        modifier = modifier
            .height(height)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    colors = shimmerColors,
                    startX = translateAnim - 200f,
                    endX = translateAnim + 200f
                )
            )
    )
}

@Composable
fun ShimmerCardList(count: Int = 3) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            ShimmerBox(height = 72.dp)
        }
    }
}

// ============================================================
// ❌ ERROR STATE — With retry button
// ============================================================

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = ErrorRed.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onRetry,
            shape = RoundedCornerShape(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Retry")
        }
    }
}

// ============================================================
// 🛠️ HELPER FUNCTIONS
// ============================================================

fun getModeColor(mode: TransportMode): Color = when (mode) {
    TransportMode.WALKING -> WalkingColor
    TransportMode.CYCLING -> CyclingColor
    TransportMode.CAR -> DrivingColor
    TransportMode.BUS -> TransitColor
    TransportMode.TRAIN -> TransitColor
    TransportMode.TRAM -> TransitColor
    TransportMode.SUBWAY -> TransitColor
    TransportMode.STATIONARY -> StationaryColor
    TransportMode.UNKNOWN -> StationaryColor
}

fun getModeIcon(mode: TransportMode): ImageVector = when (mode) {
    TransportMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
    TransportMode.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
    TransportMode.CAR -> Icons.Default.DirectionsCar
    TransportMode.BUS -> Icons.Default.DirectionsBus
    TransportMode.TRAIN -> Icons.Default.Train
    TransportMode.TRAM -> Icons.Default.Tram
    TransportMode.SUBWAY -> Icons.Default.Subway
    TransportMode.STATIONARY -> Icons.Default.Person
    TransportMode.UNKNOWN -> Icons.AutoMirrored.Filled.HelpOutline
}

fun getModeName(mode: TransportMode): String = when (mode) {
    TransportMode.WALKING -> "Walk"
    TransportMode.CYCLING -> "Cycle"
    TransportMode.CAR -> "Drive"
    TransportMode.BUS -> "Bus"
    TransportMode.TRAIN -> "Train"
    TransportMode.TRAM -> "Tram"
    TransportMode.SUBWAY -> "Subway"
    TransportMode.STATIONARY -> "Stationary"
    TransportMode.UNKNOWN -> "Unknown"
}

fun getWeatherIcon(type: WeatherType): ImageVector = when (type) {
    WeatherType.CLEAR -> Icons.Default.WbSunny
    WeatherType.CLOUDY -> Icons.Default.Cloud
    WeatherType.RAIN -> Icons.Default.Umbrella
    WeatherType.HEAVY_RAIN -> Icons.Default.Thunderstorm
    WeatherType.SNOW -> Icons.Default.AcUnit
    WeatherType.FOG -> Icons.Outlined.Cloud
    WeatherType.STORM -> Icons.Default.Thunderstorm
    WeatherType.WIND -> Icons.Default.Air
    WeatherType.HAIL -> Icons.Default.Grain
    WeatherType.SLEET -> Icons.Default.Grain
    WeatherType.DRIZZLE -> Icons.Default.WaterDrop
    WeatherType.SNOWY -> Icons.Default.AcUnit
}

fun getWeatherColor(type: WeatherType): Color = when (type) {
    WeatherType.CLEAR -> Amber
    WeatherType.CLOUDY -> StationaryColor
    WeatherType.RAIN -> InfoBlue
    WeatherType.HEAVY_RAIN -> ElectricBlue
    WeatherType.SNOW -> LightBlue
    WeatherType.FOG -> StationaryColor
    WeatherType.STORM -> ErrorRed
    WeatherType.WIND -> StationaryColor
    WeatherType.HAIL -> ErrorRed
    WeatherType.SLEET -> InfoBlue
    WeatherType.DRIZZLE -> InfoBlue
    WeatherType.SNOWY -> LightBlue
}

fun getWeatherLabel(type: WeatherType): String = when (type) {
    WeatherType.CLEAR -> "Clear"
    WeatherType.CLOUDY -> "Cloudy"
    WeatherType.RAIN -> "Rain"
    WeatherType.HEAVY_RAIN -> "Heavy Rain"
    WeatherType.SNOW -> "Snow"
    WeatherType.FOG -> "Foggy"
    WeatherType.STORM -> "Storm"
    WeatherType.WIND -> "Windy"
    WeatherType.HAIL -> "Hail"
    WeatherType.SLEET -> "Sleet"
    WeatherType.DRIZZLE -> "Drizzle"
    WeatherType.SNOWY -> "Snowy"
}

@Suppress("SpellCheckingInspection")
fun getCategoryIcon(category: String): ImageVector = when (category.lowercase()) {
    "amenity" -> Icons.Default.Restaurant
    "shop" -> Icons.Default.ShoppingCart
    "tourism" -> Icons.Default.Attractions
    "highway" -> Icons.Default.Route
    "building" -> Icons.Default.Business
    "place" -> Icons.Default.Place
    "leisure" -> Icons.Default.Park
    "office" -> Icons.Default.Work
    "aeroway" -> Icons.Default.Flight
    "railway" -> Icons.Default.Train
    else -> Icons.Default.LocationOn
}

fun getIncidentIcon(type: String): ImageVector = when (type.lowercase()) {
    "accident" -> Icons.Default.CarCrash
    "construction" -> Icons.Default.Construction
    "closure" -> Icons.Default.Block
    "congestion" -> Icons.Default.Traffic
    "weather" -> Icons.Default.Thunderstorm
    "event" -> Icons.Default.Event
    else -> Icons.Default.Warning
}

fun formatTurnDistance(meters: Double): String = when {
    meters < 1000 -> "${meters.toInt()}m"
    else -> "${"%.1f".format(meters / 1000)}km"
}