@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.transportation_optimizer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import com.example.transportation_optimizer.network.RedditPost
import com.example.transportation_optimizer.network.SentimentResult
import com.example.transportation_optimizer.network.SentimentType
import com.example.transportation_optimizer.repository.TransportRepository
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

// ====================================================================
// 💬 SENTIMENT SCREEN - Community Reports + Reddit Traffic Sentiment
// ====================================================================

@Composable
fun SentimentScreen(viewModel: MainViewModel) {
    val sentimentPosts by viewModel.sentimentPosts.collectAsState()
    val sentimentAnalysis by viewModel.sentimentAnalysis.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val scope = rememberCoroutineScope()

    var city by remember { mutableStateOf("Toronto") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedFilter by remember { mutableStateOf("All") }
    var sortByScore by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableLongStateOf(0L) }

    // Auto-load on first composition
    LaunchedEffect(Unit) {
        if (sentimentPosts.isEmpty() && !isLoading) {
            viewModel.loadSentiment(city)
        }
    }

    // Track last updated
    LaunchedEffect(sentimentPosts) {
        if (sentimentPosts.isNotEmpty()) {
            lastUpdated = System.currentTimeMillis()
        }
    }

    // Filter posts
    val filteredPosts = remember(sentimentPosts, selectedFilter, sortByScore) {
        val filtered = when (selectedFilter) {
            "Positive" -> sentimentPosts.filter {
                it.sentiment.type == SentimentType.POSITIVE || it.sentiment.type == SentimentType.VERY_POSITIVE
            }
            "Negative" -> sentimentPosts.filter {
                it.sentiment.type == SentimentType.NEGATIVE || it.sentiment.type == SentimentType.VERY_NEGATIVE
            }
            "Neutral" -> sentimentPosts.filter {
                it.sentiment.type == SentimentType.NEUTRAL
            }
            else -> sentimentPosts
        }
        if (sortByScore) filtered.sortedByDescending { it.score } else filtered
    }

    // Info dialog
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Got it", fontWeight = FontWeight.Bold)
                }
            },
            icon = {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text("How Sentiment Works", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "We analyze Reddit posts about traffic in your city using keyword-based NLP sentiment analysis.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    HorizontalDivider()
                    SentimentExplainerRow("🟢", "Positive", "Posts mentioning smooth traffic, improvements, good conditions")
                    SentimentExplainerRow("🟡", "Neutral", "General traffic discussion without strong sentiment")
                    SentimentExplainerRow("🔴", "Negative", "Posts about congestion, accidents, delays, frustration")
                    HorizontalDivider()
                    Text(
                        "Keywords like 'accident', 'congestion', 'delay' lower the score. Words like 'smooth', 'clear', 'improved' raise it.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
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
                SentimentHeroSection(
                    analysis = sentimentAnalysis,
                    postCount = sentimentPosts.size,
                    isLoading = isLoading,
                    lastUpdated = lastUpdated,
                    onInfoClick = { showInfoDialog = true }
                )
            }

            // City Search Bar
            item {
                CitySearchCard(
                    city = city,
                    onCityChange = { city = it },
                    onSearch = {
                        if (city.isNotBlank()) {
                            viewModel.loadSentiment(city)
                        }
                    },
                    isLoading = isLoading
                )
            }

            // Sentiment Overview Cards
            if (sentimentAnalysis.isNotEmpty() && sentimentPosts.isNotEmpty()) {
                item {
                    SentimentOverviewRow(
                        analysis = sentimentAnalysis,
                        posts = sentimentPosts
                    )
                }
            }

            // Distribution Bar
            if (sentimentPosts.isNotEmpty()) {
                item {
                    SentimentDistributionCard(posts = sentimentPosts)
                }
            }

            // Top Keywords
            if (sentimentAnalysis.isNotEmpty()) {
                item {
                    TopKeywordsCard(analysis = sentimentAnalysis)
                }
            }

            // Tab Row
            if (sentimentPosts.isNotEmpty()) {
                item {
                    SentimentTabRow(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                }
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    if (sentimentPosts.isNotEmpty()) {
                        // Filter chips + sort
                        item {
                            FilterChipsRow(
                                selectedFilter = selectedFilter,
                                onFilterSelected = { selectedFilter = it },
                                sortByScore = sortByScore,
                                onSortToggle = { sortByScore = !sortByScore },
                                posts = sentimentPosts
                            )
                        }

                        // Posts list
                        if (filteredPosts.isNotEmpty()) {
                            item {
                                Text(
                                    "${filteredPosts.size} post${if (filteredPosts.size != 1) "s" else ""}",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(filteredPosts) { post ->
                                SentimentPostCard(post = post)
                            }
                        } else {
                            item { NoFilterResultsState(filter = selectedFilter) }
                        }
                    } else if (!isLoading) {
                        item { SentimentEmptyState(onLoad = { viewModel.loadSentiment(city) }) }
                    }
                }
                1 -> {
                    if (sentimentAnalysis.isNotEmpty()) {
                        item { SentimentBreakdownCard(analysis = sentimentAnalysis, posts = sentimentPosts) }
                        item { SentimentScoreCard(posts = sentimentPosts) }
                        item { SubredditBreakdownCard(posts = sentimentPosts) }
                    } else if (!isLoading) {
                        item { SentimentEmptyState(onLoad = { viewModel.loadSentiment(city) }) }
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
                if (city.isNotBlank()) {
                    viewModel.loadSentiment(city)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 88.dp),
            containerColor = SentimentPurple,
            contentColor = Color.White
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh sentiment")
            }
        }
    }
}

// ====================================================================
// COLORS
// ====================================================================

private val SentimentPurple = Color(0xFF6A1B9A)
private val SentimentPurpleLight = Color(0xFFAB47BC)
private val PositiveGreen = Color(0xFF4CAF50)
private val NegativeRed = Color(0xFFF44336)
private val NeutralAmber = Color(0xFFFF9800)
private val VeryPositiveGreen = Color(0xFF2E7D32)
private val VeryNegativeRed = Color(0xFFC62828)

// ====================================================================
// 🎯 HERO SECTION
// ====================================================================

@Composable
private fun SentimentHeroSection(
    analysis: Map<String, Any>,
    postCount: Int,
    isLoading: Boolean,
    lastUpdated: Long,
    onInfoClick: () -> Unit
) {
    val overallSentiment = analysis["overallSentiment"]?.toString() ?: ""
    val avgScore = (analysis["averageScore"] as? Double) ?: 0.0

    val gradient = when {
        avgScore > 0.1 -> listOf(
            Color(0xFF2E7D32).copy(alpha = 0.85f),
            Color(0xFF4CAF50).copy(alpha = 0.6f),
            MaterialTheme.colorScheme.background
        )
        avgScore < -0.1 -> listOf(
            Color(0xFFC62828).copy(alpha = 0.85f),
            Color(0xFFF44336).copy(alpha = 0.6f),
            MaterialTheme.colorScheme.background
        )
        postCount > 0 -> listOf(
            SentimentPurple.copy(alpha = 0.85f),
            SentimentPurpleLight.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.background
        )
        else -> listOf(
            SentimentPurple.copy(alpha = 0.8f),
            SentimentPurple.copy(alpha = 0.4f),
            MaterialTheme.colorScheme.background
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(colors = gradient))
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
                        "Sentiment",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (lastUpdated > 0) {
                        Text(
                            "Updated ${formatTimeAgo(lastUpdated)}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    } else {
                        Text(
                            "Reddit traffic analysis",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
                IconButton(onClick = onInfoClick) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = "How it works",
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (isLoading && postCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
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
                            "Analyzing community sentiment...",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            } else if (postCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            sentimentEmoji(avgScore),
                            fontSize = 56.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            overallSentiment.replace(" 😊", "").replace(" 🙂", "")
                                .replace(" 😐", "").replace(" 😟", ""),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "$postCount",
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "posts analyzed",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        // Score badge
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
                                        .background(sentimentScoreColor(avgScore))
                                )
                                Text(
                                    "Score: ${"%.2f".format(avgScore)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💬", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "No sentiment data yet",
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
// 🔍 CITY SEARCH CARD
// ====================================================================

@Composable
private fun CitySearchCard(
    city: String,
    onCityChange: (String) -> Unit,
    onSearch: () -> Unit,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = city,
                onValueChange = onCityChange,
                label = { Text("City name") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        Icons.Default.LocationCity,
                        contentDescription = null,
                        tint = SentimentPurple
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SentimentPurple,
                    focusedLabelColor = SentimentPurple,
                    cursorColor = SentimentPurple
                )
            )
            Button(
                onClick = onSearch,
                enabled = !isLoading && city.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SentimentPurple),
                modifier = Modifier.height(56.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Search, contentDescription = null)
                }
            }
        }
    }
}

// ====================================================================
// 📊 SENTIMENT OVERVIEW ROW
// ====================================================================

@Composable
private fun SentimentOverviewRow(
    analysis: Map<String, Any>,
    posts: List<RedditPost>
) {
    val avgScore = (analysis["averageScore"] as? Double) ?: 0.0
    val positiveCount = posts.count {
        it.sentiment.type == SentimentType.POSITIVE || it.sentiment.type == SentimentType.VERY_POSITIVE
    }
    val negativeCount = posts.count {
        it.sentiment.type == SentimentType.NEGATIVE || it.sentiment.type == SentimentType.VERY_NEGATIVE
    }
    val neutralCount = posts.count { it.sentiment.type == SentimentType.NEUTRAL }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OverviewStatChip(
            icon = Icons.Default.ThumbUp,
            value = "$positiveCount",
            label = "Positive",
            color = PositiveGreen,
            modifier = Modifier.weight(1f)
        )
        OverviewStatChip(
            icon = Icons.Default.Remove,
            value = "$neutralCount",
            label = "Neutral",
            color = NeutralAmber,
            modifier = Modifier.weight(1f)
        )
        OverviewStatChip(
            icon = Icons.Default.ThumbDown,
            value = "$negativeCount",
            label = "Negative",
            color = NegativeRed,
            modifier = Modifier.weight(1f)
        )
        OverviewStatChip(
            icon = Icons.Default.Score,
            value = "${"%.2f".format(avgScore)}",
            label = "Avg Score",
            color = sentimentScoreColor(avgScore),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OverviewStatChip(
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
                modifier = Modifier.size(18.dp)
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
// 📈 SENTIMENT DISTRIBUTION CARD
// ====================================================================

@Composable
private fun SentimentDistributionCard(posts: List<RedditPost>) {
    val total = posts.size.toFloat().coerceAtLeast(1f)
    val grouped = posts.groupBy { categorizePostSentiment(it) }

    val categories = listOf(
        Triple("Very Positive", grouped["Very Positive"]?.size ?: 0, VeryPositiveGreen),
        Triple("Positive", grouped["Positive"]?.size ?: 0, PositiveGreen),
        Triple("Neutral", grouped["Neutral"]?.size ?: 0, NeutralAmber),
        Triple("Negative", grouped["Negative"]?.size ?: 0, NegativeRed),
        Triple("Very Negative", grouped["Very Negative"]?.size ?: 0, VeryNegativeRed)
    )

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
                    Icons.Default.BarChart,
                    contentDescription = null,
                    tint = SentimentPurple,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Sentiment Distribution",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stacked bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                categories.forEach { (_, count, color) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat())
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Breakdown rows
            categories.forEach { (label, count, color) ->
                if (count > 0) {
                    val pct = (count / total * 100).roundToInt()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            label,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { count / total },
                            modifier = Modifier
                                .width(80.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = color.copy(alpha = 0.1f)
                        )
                        Text(
                            "$count ($pct%)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = color,
                            modifier = Modifier.width(60.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// 🏷️ TOP KEYWORDS CARD
// ====================================================================

@Composable
private fun TopKeywordsCard(analysis: Map<String, Any>) {
    @Suppress("UNCHECKED_CAST")
    val keywords = (analysis["topKeywords"] as? List<String>) ?: emptyList()
    if (keywords.isEmpty()) return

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
                    Icons.Default.Tag,
                    contentDescription = null,
                    tint = SentimentPurple,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Top Traffic Keywords",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Keyword chips in a flow layout using LazyRow
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(keywords) { keyword ->
                    val parts = keyword.split(" (")
                    val word = parts.firstOrNull() ?: keyword
                    val count = parts.getOrNull(1)?.removeSuffix(")") ?: ""

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SentimentPurple.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                word,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SentimentPurple
                            )
                            if (count.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = SentimentPurple.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        count,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SentimentPurple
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

// ====================================================================
// 📑 TAB ROW
// ====================================================================

@Composable
private fun SentimentTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("Posts", "Analytics")
    TabRow(
        selectedTabIndex = selectedTab,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = SentimentPurple,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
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
                            0 -> Icons.Outlined.Forum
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
// 🔘 FILTER CHIPS ROW
// ====================================================================

@Composable
private fun FilterChipsRow(
    selectedFilter: String,
    onFilterSelected: (String) -> Unit,
    sortByScore: Boolean,
    onSortToggle: () -> Unit,
    posts: List<RedditPost>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("All", "Positive", "Neutral", "Negative").forEach { filter ->
            val count = when (filter) {
                "Positive" -> posts.count {
                    it.sentiment.type == SentimentType.POSITIVE || it.sentiment.type == SentimentType.VERY_POSITIVE
                }
                "Negative" -> posts.count {
                    it.sentiment.type == SentimentType.NEGATIVE || it.sentiment.type == SentimentType.VERY_NEGATIVE
                }
                "Neutral" -> posts.count { it.sentiment.type == SentimentType.NEUTRAL }
                else -> posts.size
            }
            val isSelected = selectedFilter == filter
            FilterChip(
                selected = isSelected,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        "$filter ($count)",
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = filterColor(filter).copy(alpha = 0.12f),
                    selectedLabelColor = filterColor(filter)
                ),
                modifier = Modifier.height(32.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Sort toggle
        IconButton(
            onClick = onSortToggle,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                if (sortByScore) Icons.Default.TrendingDown else Icons.Default.Schedule,
                contentDescription = "Sort",
                tint = if (sortByScore) SentimentPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ====================================================================
// 📝 SENTIMENT POST CARD
// ====================================================================

@Composable
private fun SentimentPostCard(post: RedditPost) {
    val sentimentLabel = categorizePostSentiment(post)
    val sentimentColor = sentimentLabelColor(sentimentLabel)
    val scoreColor = sentimentScoreColor(post.sentiment.score)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top row: sentiment badge + score + engagement
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Sentiment badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = sentimentColor.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(sentimentColor)
                        )
                        Text(
                            sentimentLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = sentimentColor
                        )
                    }
                }

                // Engagement stats
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.ThumbUp,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${post.score}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Comment,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${post.numComments}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Title
            Text(
                post.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Body text
            if (post.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    post.text,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom row: subreddit + keywords + score
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            "r/${post.subreddit}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (post.sentiment.keywords.isNotEmpty()) {
                        post.sentiment.keywords.take(2).forEach { keyword ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SentimentPurple.copy(alpha = 0.06f)
                            ) {
                                Text(
                                    keyword,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp,
                                    color = SentimentPurple.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                // Sentiment score
                Text(
                    "${"%.2f".format(post.sentiment.score)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor
                )
            }
        }
    }
}

// ====================================================================
// 📊 ANALYTICS TAB CARDS
// ====================================================================

@Composable
private fun SentimentBreakdownCard(
    analysis: Map<String, Any>,
    posts: List<RedditPost>
) {
    val avgScore = (analysis["averageScore"] as? Double) ?: 0.0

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
                    Icons.Default.PieChart,
                    contentDescription = null,
                    tint = SentimentPurple,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Detailed Breakdown",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Score gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${"%.3f".format(avgScore)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = sentimentScoreColor(avgScore)
                    )
                    Text(
                        "Average Sentiment Score",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Range: -1.0 (very negative) to +1.0 (very positive)",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Detailed counts from analysis
            val veryPositive = (analysis["veryPositive"] as? Int) ?: 0
            val positive = (analysis["positive"] as? Int) ?: 0
            val neutral = (analysis["neutral"] as? Int) ?: 0
            val negative = (analysis["negative"] as? Int) ?: 0
            val veryNegative = (analysis["veryNegative"] as? Int) ?: 0

            listOf(
                Triple("Very Positive 🟢", veryPositive, VeryPositiveGreen),
                Triple("Positive 😊", positive, PositiveGreen),
                Triple("Neutral 😐", neutral, NeutralAmber),
                Triple("Negative 😟", negative, NegativeRed),
                Triple("Very Negative 🔴", veryNegative, VeryNegativeRed)
            ).forEach { (label, count, color) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            "$count",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SentimentScoreCard(posts: List<RedditPost>) {
    if (posts.isEmpty()) return

    val scores = posts.map { it.sentiment.score }
    val maxScore = scores.maxOrNull() ?: 0.0
    val minScore = scores.minOrNull() ?: 0.0
    val avgScore = scores.average()
    val medianScore = scores.sorted().let { sorted ->
        if (sorted.size % 2 == 0) {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        } else {
            sorted[sorted.size / 2]
        }
    }

    val avgEngagement = posts.map { it.score.toDouble() }.average()
    val avgComments = posts.map { it.numComments.toDouble() }.average()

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
                    Icons.Default.Analytics,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Score Statistics",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScoreStatItem("Highest", "${"%.3f".format(maxScore)}", sentimentScoreColor(maxScore), Modifier.weight(1f))
                ScoreStatItem("Lowest", "${"%.3f".format(minScore)}", sentimentScoreColor(minScore), Modifier.weight(1f))
                ScoreStatItem("Median", "${"%.3f".format(medianScore)}", sentimentScoreColor(medianScore), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScoreStatItem("Avg Upvotes", "${"%.0f".format(avgEngagement)}", ElectricBlue, Modifier.weight(1f))
                ScoreStatItem("Avg Comments", "${"%.0f".format(avgComments)}", SentimentPurple, Modifier.weight(1f))
                ScoreStatItem("Total Posts", "${posts.size}", Teal, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScoreStatItem(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.06f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = color
            )
            Text(
                label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubredditBreakdownCard(posts: List<RedditPost>) {
    val subredditGroups = posts.groupBy { it.subreddit }
        .entries
        .sortedByDescending { it.value.size }
        .take(8)

    if (subredditGroups.isEmpty()) return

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
                    Icons.Default.Forum,
                    contentDescription = null,
                    tint = SentimentPurple,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Subreddit Sources",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            subredditGroups.forEach { (subreddit, subredditPosts) ->
                val avgSentiment = subredditPosts.map { it.sentiment.score }.average()
                val sentColor = sentimentScoreColor(avgSentiment)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SentimentPurple.copy(alpha = 0.08f)
                    ) {
                        Text(
                            "r/$subreddit",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SentimentPurple
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        "${subredditPosts.size} posts",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = sentColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            "${"%.2f".format(avgSentiment)}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = sentColor
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// EMPTY / LOADING STATES
// ====================================================================

@Composable
private fun SentimentEmptyState(onLoad: () -> Unit) {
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
            Text("💬", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text("No Sentiment Data", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Enter a city name and tap Search to analyze Reddit traffic sentiment for that area.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onLoad,
                colors = ButtonDefaults.buttonColors(containerColor = SentimentPurple)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyze Sentiment")
            }
        }
    }
}

@Composable
private fun NoFilterResultsState(filter: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                when (filter) {
                    "Positive" -> "😊"
                    "Negative" -> "😟"
                    else -> "😐"
                },
                fontSize = 36.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "No $filter posts found",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SentimentExplainerRow(emoji: String, label: String, description: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(emoji, fontSize = 16.sp)
        Column {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                description,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }
    }
}

// ====================================================================
// HELPER FUNCTIONS
// ====================================================================

private fun categorizePostSentiment(post: RedditPost): String {
    return when (post.sentiment.type) {
        SentimentType.VERY_POSITIVE -> "Very Positive"
        SentimentType.POSITIVE -> "Positive"
        SentimentType.NEUTRAL -> "Neutral"
        SentimentType.NEGATIVE -> "Negative"
        SentimentType.VERY_NEGATIVE -> "Very Negative"
    }
}

private fun sentimentEmoji(score: Double): String = when {
    score > 0.3 -> "😊"
    score > 0.0 -> "🙂"
    score > -0.3 -> "😐"
    else -> "😟"
}

private fun sentimentScoreColor(score: Double): Color = when {
    score > 0.3 -> VeryPositiveGreen
    score > 0.1 -> PositiveGreen
    score > -0.1 -> NeutralAmber
    score > -0.3 -> NegativeRed
    else -> VeryNegativeRed
}

private fun sentimentLabelColor(label: String): Color = when (label) {
    "Very Positive" -> VeryPositiveGreen
    "Positive" -> PositiveGreen
    "Neutral" -> NeutralAmber
    "Negative" -> NegativeRed
    "Very Negative" -> VeryNegativeRed
    else -> NeutralAmber
}

private fun filterColor(filter: String): Color = when (filter) {
    "Positive" -> PositiveGreen
    "Negative" -> NegativeRed
    "Neutral" -> NeutralAmber
    else -> SentimentPurple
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