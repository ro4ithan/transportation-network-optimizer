package com.example.transportation_optimizer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transportation_optimizer.network.GeocodingResult
import com.example.transportation_optimizer.ui.theme.*
import com.example.transportation_optimizer.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ====
// 🔍 SEARCH SCREEN
// Full-screen search with autocomplete, recent searches, saved locations,
// and category quick-filters. Inspired by Google Maps search UX.
// ====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onBackPress: () -> Unit,
    onPlaceSelected: (GeocodingResult) -> Unit
) {
    val searchResults by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentLat by viewModel.currentLat.collectAsState()
    val currentLon by viewModel.currentLon.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var recentSearches by remember {
        mutableStateOf(
            listOf(
                RecentSearch("Union Station", "65 Front St W, Toronto", Icons.Filled.Train, 43.6453, -79.3806),
                RecentSearch("Toronto Pearson Airport", "6301 Silver Dart Dr, Mississauga", Icons.Filled.Flight, 43.6777, -79.6248),
                RecentSearch("Eaton Centre", "220 Yonge St, Toronto", Icons.Filled.ShoppingCart, 43.6544, -79.3807)
            )
        )
    }
    var savedHome by remember {
        mutableStateOf<SavedLocation?>(
            SavedLocation("Home", "Set your home address", null, null)
        )
    }
    var savedWork by remember {
        mutableStateOf<SavedLocation?>(
            SavedLocation("Work", "Set your work address", null, null)
        )
    }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showCategoryResults by remember { mutableStateOf(false) }
    var categoryResults by remember { mutableStateOf<List<GeocodingResult>>(emptyList()) }
    var isCategoryLoading by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    // Auto-focus the search field on entry
    LaunchedEffect(Unit) {
        delay(200)
        focusRequester.requestFocus()
    }

    // Debounced autocomplete search
    LaunchedEffect(searchQuery) {
        if (searchQuery.length >= 3) {
            delay(400) // debounce 400ms
            viewModel.searchPlace(searchQuery)
        }
    }

    // Category search handler
    fun searchCategory(category: String) {
        selectedCategory = category
        showCategoryResults = true
        isCategoryLoading = true
        coroutineScope.launch {
            try {
                val results = com.example.transportation_optimizer.repository.TransportRepository
                    .searchNearby(currentLat, currentLon, category)
                categoryResults = results
            } catch (e: Exception) {
                categoryResults = emptyList()
            } finally {
                isCategoryLoading = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ====
            // 🔍 Search Header with Back Button + Text Field
            // ====
            SearchHeader(
                query = searchQuery,
                onQueryChange = { newQuery ->
                    searchQuery = newQuery
                    showCategoryResults = false
                    selectedCategory = null
                },
                onBackPress = onBackPress,
                onClear = {
                    searchQuery = ""
                    showCategoryResults = false
                    selectedCategory = null
                },
                onSearch = {
                    if (searchQuery.isNotBlank()) {
                        keyboardController?.hide()
                        viewModel.searchPlace(searchQuery)
                    }
                },
                focusRequester = focusRequester
            )

            // ====
            // Content: either search results or default suggestions
            // ====
            if (showCategoryResults) {
                // Category search results
                CategoryResultsSection(
                    category = selectedCategory ?: "",
                    results = categoryResults,
                    isLoading = isCategoryLoading,
                    currentLat = currentLat,
                    currentLon = currentLon,
                    onResultClick = { result ->
                        keyboardController?.hide()
                        onPlaceSelected(result)
                    },
                    onBack = {
                        showCategoryResults = false
                        selectedCategory = null
                    }
                )
            } else if (searchQuery.length >= 3 && (searchResults.isNotEmpty() || isLoading)) {
                // Autocomplete results
                AutocompleteResultsList(
                    results = searchResults,
                    isLoading = isLoading,
                    currentLat = currentLat,
                    currentLon = currentLon,
                    onResultClick = { result ->
                        keyboardController?.hide()
                        // Add to recent searches
                        val newRecent = RecentSearch(
                            name = result.name.split(",").firstOrNull() ?: result.name,
                            address = result.name,
                            icon = Icons.Filled.LocationOn,
                            lat = result.latitude,
                            lon = result.longitude
                        )
                        recentSearches = (listOf(newRecent) + recentSearches).distinctBy { it.name }.take(10)
                        onPlaceSelected(result)
                    }
                )
            } else {
                // Default view: saved locations, categories, recent searches
                DefaultSearchContent(
                    savedHome = savedHome,
                    savedWork = savedWork,
                    recentSearches = recentSearches,
                    onHomeClick = {
                        savedHome?.let { home ->
                            if (home.lat != null && home.lon != null) {
                                onPlaceSelected(
                                    GeocodingResult(
                                        name = home.address,
                                        latitude = home.lat,
                                        longitude = home.lon
                                    )
                                )
                            } else {
                                searchQuery = "Home"
                            }
                        }
                    },
                    onWorkClick = {
                        savedWork?.let { work ->
                            if (work.lat != null && work.lon != null) {
                                onPlaceSelected(
                                    GeocodingResult(
                                        name = work.address,
                                        latitude = work.lat,
                                        longitude = work.lon
                                    )
                                )
                            } else {
                                searchQuery = "Work"
                            }
                        }
                    },
                    onRecentClick = { recent ->
                        onPlaceSelected(
                            GeocodingResult(
                                name = recent.address,
                                latitude = recent.lat,
                                longitude = recent.lon
                            )
                        )
                    },
                    onRecentRemove = { recent ->
                        recentSearches = recentSearches.filter { it.name != recent.name }
                    },
                    onCategoryClick = { category ->
                        searchCategory(category)
                    }
                )
            }
        }
    }
}

// ====
// 🔍 Search Header Component
// ====

@Composable
private fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onBackPress: () -> Unit,
    onClear: () -> Unit,
    onSearch: () -> Unit,
    focusRequester: FocusRequester
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button
            IconButton(onClick = onBackPress) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            // Search text field
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Where do you want to go?",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(ElectricBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() })
                )
            }

            // Clear / Voice button
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                IconButton(onClick = { /* Voice search placeholder */ }) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice search",
                        tint = ElectricBlue
                    )
                }
            }
        }
    }
}

// ====
// 🏠 Default Search Content (Saved Locations + Categories + Recents)
// ====

@Composable
private fun DefaultSearchContent(
    savedHome: SavedLocation?,
    savedWork: SavedLocation?,
    recentSearches: List<RecentSearch>,
    onHomeClick: () -> Unit,
    onWorkClick: () -> Unit,
    onRecentClick: (RecentSearch) -> Unit,
    onRecentRemove: (RecentSearch) -> Unit,
    onCategoryClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        // ====
        // 🏠 Saved Locations (Home & Work)
        // ====
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                // Home
                SavedLocationRow(
                    icon = Icons.Filled.Home,
                    iconColor = ElectricBlue,
                    label = savedHome?.label ?: "Home",
                    subtitle = savedHome?.address ?: "Set your home address",
                    isSet = savedHome?.lat != null,
                    onClick = onHomeClick
                )

                HorizontalDivider(
                    modifier = Modifier.padding(start = 56.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )

                // Work
                SavedLocationRow(
                    icon = Icons.Filled.Work,
                    iconColor = Teal,
                    label = savedWork?.label ?: "Work",
                    subtitle = savedWork?.address ?: "Set your work address",
                    isSet = savedWork?.lat != null,
                    onClick = onWorkClick
                )
            }
        }

        // ====
        // 🏷️ Category Quick Filters
        // ====
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Explore nearby",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val categories = listOf(
                    CategoryChipData("Restaurants", Icons.Filled.Restaurant, Color(0xFFE65100)),
                    CategoryChipData("Gas Stations", Icons.Filled.LocalGasStation, Color(0xFF1565C0)),
                    CategoryChipData("Parking", Icons.Filled.LocalParking, Color(0xFF6A1B9A)),
                    CategoryChipData("Hotels", Icons.Filled.Hotel, Color(0xFF00838F)),
                    CategoryChipData("Hospitals", Icons.Filled.LocalHospital, ErrorRed),
                    CategoryChipData("Pharmacies", Icons.Filled.LocalPharmacy, SuccessGreen),
                    CategoryChipData("Coffee", Icons.Filled.Coffee, Color(0xFF795548)),
                    CategoryChipData("ATMs", Icons.Filled.Atm, Amber),
                    CategoryChipData("Grocery", Icons.Filled.ShoppingCart, Color(0xFF2E7D32))
                )
                items(categories) { category ->
                    CategoryChip(
                        label = category.label,
                        icon = category.icon,
                        color = category.color,
                        onClick = { onCategoryClick(category.label.lowercase()) }
                    )
                }
            }
        }

        // ====
        // 🕐 Recent Searches
        // ====
        if (recentSearches.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(recentSearches) { recent ->
                RecentSearchRow(
                    recent = recent,
                    onClick = { onRecentClick(recent) },
                    onRemove = { onRecentRemove(recent) }
                )
            }
        }

        // Bottom spacer for navigation bar
        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

// ====
// 📍 Saved Location Row
// ====

@Composable
private fun SavedLocationRow(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    subtitle: String,
    isSet: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSet) MaterialTheme.colorScheme.onSurfaceVariant
                else ElectricBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!isSet) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Set $label",
                tint = ElectricBlue,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Navigate",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ====
// 🏷️ Category Chip
// ====

@Composable
private fun CategoryChip(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.1f),
        border = null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = color
            )
        }
    }
}

// ====
// 🕐 Recent Search Row
// ====

@Composable
private fun RecentSearchRow(
    recent: RecentSearch,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = "Recent",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = recent.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = recent.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// ====
// 🔍 Autocomplete Results List
// ====

@Composable
private fun AutocompleteResultsList(
    results: List<GeocodingResult>,
    isLoading: Boolean,
    currentLat: Double,
    currentLon: Double,
    onResultClick: (GeocodingResult) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        // Loading shimmer
        if (isLoading && results.isEmpty()) {
            items(5) {
                SearchResultShimmer()
            }
        }

        // Actual results
        items(results) { result ->
            SearchResultRow(
                result = result,
                currentLat = currentLat,
                currentLon = currentLon,
                onClick = { onResultClick(result) }
            )
        }

        // No results message
        if (!isLoading && results.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No results found",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Try a different search term",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

// ====
// 📍 Single Search Result Row
// ====

@Composable
private fun SearchResultRow(
    result: GeocodingResult,
    currentLat: Double,
    currentLon: Double,
    onClick: () -> Unit
) {
    // Calculate distance from current location
    val distance = remember(result, currentLat, currentLon) {
        calculateHaversineDistance(currentLat, currentLon, result.latitude, result.longitude)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Location icon with category color
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(getCategoryColor(result.category).copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = getCategoryIcon(result.category),
                contentDescription = null,
                tint = getCategoryColor(result.category),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Place name (first part before comma)
            Text(
                text = result.name.split(",").firstOrNull()?.trim() ?: result.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Full address
            Text(
                text = buildString {
                    if (result.city.isNotBlank()) append(result.city)
                    if (result.state.isNotBlank()) {
                        if (isNotBlank()) append(", ")
                        append(result.state)
                    }
                    if (result.country.isNotBlank()) {
                        if (isNotBlank()) append(", ")
                        append(result.country)
                    }
                    if (isBlank()) append(result.name)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Distance badge
        Text(
            text = formatSearchDistance(distance),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ====
// 🏷️ Category Results Section
// ====

@Composable
private fun CategoryResultsSection(
    category: String,
    results: List<GeocodingResult>,
    isLoading: Boolean,
    currentLat: Double,
    currentLon: Double,
    onResultClick: (GeocodingResult) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Category header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onBack)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Nearby ${category.replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (isLoading) {
                Spacer(modifier = Modifier.width(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = ElectricBlue
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

        if (results.isEmpty() && !isLoading) {
            // Empty state
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No ${category} found nearby",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                if (isLoading) {
                    items(5) { SearchResultShimmer() }
                }
                items(results) { result ->
                    SearchResultRow(
                        result = result,
                        currentLat = currentLat,
                        currentLon = currentLon,
                        onClick = { onResultClick(result) }
                    )
                }
            }
        }
    }
}

// ====
// ✨ Shimmer Loading Placeholder
// ====

@Composable
private fun SearchResultShimmer() {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha * 0.7f))
            )
        }
    }
}

// ====
// 🛠️ Helper Data Classes
// ====

private data class RecentSearch(
    val name: String,
    val address: String,
    val icon: ImageVector,
    val lat: Double,
    val lon: Double
)

private data class SavedLocation(
    val label: String,
    val address: String,
    val lat: Double?,
    val lon: Double?
)

private data class CategoryChipData(
    val label: String,
    val icon: ImageVector,
    val color: Color
)

// ====
// 🛠️ Helper Functions
// ====

private fun calculateHaversineDistance(
    lat1: Double, lon1: Double,
    lat2: Double, lon2: Double
): Double {
    val r = 6371.0 // Earth radius in km
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return r * c
}

private fun formatSearchDistance(distanceKm: Double): String {
    return when {
        distanceKm < 1.0 -> "${(distanceKm * 1000).toInt()} m"
        distanceKm < 10.0 -> "${"%.1f".format(distanceKm)} km"
        else -> "${distanceKm.toInt()} km"
    }
}

private fun getCategoryIcon(category: String): ImageVector {
    return when (category.lowercase()) {
        "amenity" -> Icons.Filled.Place
        "shop" -> Icons.Filled.ShoppingCart
        "tourism" -> Icons.Filled.Attractions
        "highway" -> Icons.Filled.Route
        "building" -> Icons.Filled.Business
        "place" -> Icons.Filled.LocationCity
        "railway" -> Icons.Filled.Train
        "aeroway" -> Icons.Filled.Flight
        "leisure" -> Icons.Filled.Park
        "natural" -> Icons.Filled.Forest
        "office" -> Icons.Filled.Work
        "boundary" -> Icons.Filled.Map
        else -> Icons.Filled.LocationOn
    }
}

private fun getCategoryColor(category: String): Color {
    return when (category.lowercase()) {
        "amenity" -> Color(0xFFE65100)
        "shop" -> Color(0xFF6A1B9A)
        "tourism" -> Color(0xFF00838F)
        "highway" -> Color(0xFF1565C0)
        "building" -> Color(0xFF37474F)
        "place" -> ElectricBlue
        "railway" -> Color(0xFFC62828)
        "aeroway" -> Color(0xFF0277BD)
        "leisure" -> Color(0xFF2E7D32)
        "natural" -> Color(0xFF33691E)
        "office" -> Color(0xFF4527A0)
        else -> Color(0xFF546E7A)
    }
}