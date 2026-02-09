package com.example.transportation_optimizer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.transportation_optimizer.algorithm.NetworkAnalyzer
import com.example.transportation_optimizer.algorithm.RouteOptimizer
import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.navigation.NavigationEngine
import com.example.transportation_optimizer.network.*
import com.example.transportation_optimizer.repository.DashboardData
import com.example.transportation_optimizer.repository.TransportRepository
import com.example.transportation_optimizer.sensor.TransportModeDetector
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainViewModel(application: Application) : AndroidViewModel(application) {

    // ====
    // Core Services
    // ====

    private val optimizer = RouteOptimizer()
    private val analyzer = NetworkAnalyzer()
    private val modeDetector = TransportModeDetector()
    val navigationEngine = NavigationEngine(application.applicationContext)

    // ====
    // 📍 Current Location State
    // ====

    private val _currentLat = MutableStateFlow(43.6532)
    val currentLat: StateFlow<Double> = _currentLat.asStateFlow()

    private val _currentLon = MutableStateFlow(-79.3832)
    val currentLon: StateFlow<Double> = _currentLon.asStateFlow()

    private val _currentSpeed = MutableStateFlow(0.0)
    val currentSpeed: StateFlow<Double> = _currentSpeed.asStateFlow()

    private val _currentBearing = MutableStateFlow(0.0)
    val currentBearing: StateFlow<Double> = _currentBearing.asStateFlow()

    private val _gpsAccuracy = MutableStateFlow(0f)
    val gpsAccuracy: StateFlow<Float> = _gpsAccuracy.asStateFlow()

    private val _locationPermissionGranted = MutableStateFlow(false)
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted.asStateFlow()

    private val _currentLocationName = MutableStateFlow("Locating...")
    val currentLocationName: StateFlow<String> = _currentLocationName.asStateFlow()

    private val _currentCity = MutableStateFlow("Toronto")
    val currentCity: StateFlow<String> = _currentCity.asStateFlow()

    // ====
    // 🔍 Search State
    // ====

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<GeocodingResult>>(emptyList())
    val searchResults: StateFlow<List<GeocodingResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<GeocodingResult>>(emptyList())
    val recentSearches: StateFlow<List<GeocodingResult>> = _recentSearches.asStateFlow()

    private val _selectedDestination = MutableStateFlow<GeocodingResult?>(null)
    val selectedDestination: StateFlow<GeocodingResult?> = _selectedDestination.asStateFlow()

    private val _savedHome = MutableStateFlow<GeocodingResult?>(null)
    val savedHome: StateFlow<GeocodingResult?> = _savedHome.asStateFlow()

    private val _savedWork = MutableStateFlow<GeocodingResult?>(null)
    val savedWork: StateFlow<GeocodingResult?> = _savedWork.asStateFlow()

    private var searchJob: Job? = null

    // ====
    // 🗺️ Route Planning State
    // ====

    data class PlannedRoute(
        val mode: TransportMode,
        val routeResult: RouteResult?,
        val distance: Double,
        val duration: Double,
        val trafficDelay: Double = 0.0,
        val co2Grams: Double = 0.0
    )

    private val _plannedRoutes = MutableStateFlow<List<PlannedRoute>>(emptyList())
    val plannedRoutes: StateFlow<List<PlannedRoute>> = _plannedRoutes.asStateFlow()

    private val _selectedRouteIndex = MutableStateFlow(0)
    val selectedRouteIndex: StateFlow<Int> = _selectedRouteIndex.asStateFlow()

    private val _isLoadingRoutes = MutableStateFlow(false)
    val isLoadingRoutes: StateFlow<Boolean> = _isLoadingRoutes.asStateFlow()

    private val _routePlanError = MutableStateFlow<String?>(null)
    val routePlanError: StateFlow<String?> = _routePlanError.asStateFlow()

    // ====
    // 🧭 Navigation State
    // ====

    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    private val _isTTSEnabled = MutableStateFlow(true)
    val isTTSEnabled: StateFlow<Boolean> = _isTTSEnabled.asStateFlow()

    private val _activeNavigationMode = MutableStateFlow<TransportMode?>(null)
    val activeNavigationMode: StateFlow<TransportMode?> = _activeNavigationMode.asStateFlow()

    // ====
    // 🚦 Traffic State
    // ====

    private val _trafficData = MutableStateFlow<List<TrafficDataPoint>>(emptyList())
    val trafficData: StateFlow<List<TrafficDataPoint>> = _trafficData.asStateFlow()

    private val _trafficIncidents = MutableStateFlow<List<Map<String, String>>>(emptyList())
    val trafficIncidents: StateFlow<List<Map<String, String>>> = _trafficIncidents.asStateFlow()

    private val _isLoadingTraffic = MutableStateFlow(false)
    val isLoadingTraffic: StateFlow<Boolean> = _isLoadingTraffic.asStateFlow()

    // ====
    // 🚌 Transit State
    // ====

    private val _nearbyStops = MutableStateFlow<List<GTFSStop>>(emptyList())
    val nearbyStops: StateFlow<List<GTFSStop>> = _nearbyStops.asStateFlow()

    private val _transitRoutes = MutableStateFlow<List<GTFSRoute>>(emptyList())
    val transitRoutes: StateFlow<List<GTFSRoute>> = _transitRoutes.asStateFlow()

    private val _transitCoverage = MutableStateFlow<Map<String, Any>>(emptyMap())
    val transitCoverage: StateFlow<Map<String, Any>> = _transitCoverage.asStateFlow()

    private val _stopDepartures = MutableStateFlow<List<GTFSStopTime>>(emptyList())
    val stopDepartures: StateFlow<List<GTFSStopTime>> = _stopDepartures.asStateFlow()

    private val _selectedStop = MutableStateFlow<GTFSStop?>(null)
    val selectedStop: StateFlow<GTFSStop?> = _selectedStop.asStateFlow()

    private val _isLoadingTransit = MutableStateFlow(false)
    val isLoadingTransit: StateFlow<Boolean> = _isLoadingTransit.asStateFlow()

    private val _favoriteStops = MutableStateFlow<List<GTFSStop>>(emptyList())
    val favoriteStops: StateFlow<List<GTFSStop>> = _favoriteStops.asStateFlow()

    // ====
    // 🌤️ Weather State
    // ====

    private val _weather = MutableStateFlow<WeatherCondition?>(null)
    val weather: StateFlow<WeatherCondition?> = _weather.asStateFlow()

    private val _weatherForecast = MutableStateFlow<List<WeatherCondition>>(emptyList())
    val weatherForecast: StateFlow<List<WeatherCondition>> = _weatherForecast.asStateFlow()

    private val _weatherImpact = MutableStateFlow(1.0)
    val weatherImpact: StateFlow<Double> = _weatherImpact.asStateFlow()

    private val _destinationWeather = MutableStateFlow<WeatherCondition?>(null)
    val destinationWeather: StateFlow<WeatherCondition?> = _destinationWeather.asStateFlow()

    private val _isLoadingWeather = MutableStateFlow(false)
    val isLoadingWeather: StateFlow<Boolean> = _isLoadingWeather.asStateFlow()

    // ====
    // 📱 Transport Mode Detection State
    // ====

    private val _detectedMode = MutableStateFlow(TransportModeResult(TransportMode.STATIONARY, 0f))
    val detectedMode: StateFlow<TransportModeResult> = _detectedMode.asStateFlow()

    private val _sensorReadings = MutableStateFlow<List<SensorReading>>(emptyList())
    val sensorReadings: StateFlow<List<SensorReading>> = _sensorReadings.asStateFlow()

    private val _isModeDetectionActive = MutableStateFlow(false)
    val isModeDetectionActive: StateFlow<Boolean> = _isModeDetectionActive.asStateFlow()

    private var modeDetectionJob: Job? = null

    // ====
    // 📊 Trip Log & Analytics State
    // ====

    data class TripEntry(
        val startTime: Long,
        val endTime: Long,
        val mode: TransportMode,
        val distanceKm: Double,
        val durationMinutes: Double,
        val co2Grams: Double
    )

    private val _tripLog = MutableStateFlow<List<TripEntry>>(emptyList())
    val tripLog: StateFlow<List<TripEntry>> = _tripLog.asStateFlow()

    private val _currentTrip = MutableStateFlow<TripEntry?>(null)
    val currentTrip: StateFlow<TripEntry?> = _currentTrip.asStateFlow()

    private val _totalDistanceByMode = MutableStateFlow<Map<TransportMode, Double>>(emptyMap())
    val totalDistanceByMode: StateFlow<Map<TransportMode, Double>> = _totalDistanceByMode.asStateFlow()

    private val _totalTrips = MutableStateFlow(0)
    val totalTrips: StateFlow<Int> = _totalTrips.asStateFlow()

    private val _totalCO2Saved = MutableStateFlow(0.0)
    val totalCO2Saved: StateFlow<Double> = _totalCO2Saved.asStateFlow()

    private val _totalDistanceKm = MutableStateFlow(0.0)
    val totalDistanceKm: StateFlow<Double> = _totalDistanceKm.asStateFlow()

    private val _routesOptimized = MutableStateFlow(0)
    val routesOptimized: StateFlow<Int> = _routesOptimized.asStateFlow()

    private val _timeSavedMinutes = MutableStateFlow(0.0)
    val timeSavedMinutes: StateFlow<Double> = _timeSavedMinutes.asStateFlow()

    private val _weeklyDistances = MutableStateFlow<List<Double>>(List(7) { 0.0 })
    val weeklyDistances: StateFlow<List<Double>> = _weeklyDistances.asStateFlow()

    // ====
    // 📊 Sentiment State
    // ====

    private val _sentimentPosts = MutableStateFlow<List<RedditPost>>(emptyList())
    val sentimentPosts: StateFlow<List<RedditPost>> = _sentimentPosts.asStateFlow()

    private val _sentimentAnalysis = MutableStateFlow<Map<String, Any>>(emptyMap())
    val sentimentAnalysis: StateFlow<Map<String, Any>> = _sentimentAnalysis.asStateFlow()

    private val _isLoadingSentiment = MutableStateFlow(false)
    val isLoadingSentiment: StateFlow<Boolean> = _isLoadingSentiment.asStateFlow()

    // ====
    // 🏙️ Network Analysis State
    // ====

    private val _transportNetwork = MutableStateFlow<TransportNetwork?>(null)
    val transportNetwork: StateFlow<TransportNetwork?> = _transportNetwork.asStateFlow()

    private val _networkMetrics = MutableStateFlow<Map<String, Any>>(emptyMap())
    val networkMetrics: StateFlow<Map<String, Any>> = _networkMetrics.asStateFlow()

    private val _networkNodes = MutableStateFlow<List<NetworkNode>>(emptyList())
    val networkNodes: StateFlow<List<NetworkNode>> = _networkNodes.asStateFlow()

    private val _networkEdges = MutableStateFlow<List<NetworkEdge>>(emptyList())
    val networkEdges: StateFlow<List<NetworkEdge>> = _networkEdges.asStateFlow()

    private val _shortestPath = MutableStateFlow<List<String>>(emptyList())
    val shortestPath: StateFlow<List<String>> = _shortestPath.asStateFlow()

    private val _shortestDistance = MutableStateFlow(0.0)
    val shortestDistance: StateFlow<Double> = _shortestDistance.asStateFlow()

    private val _networkCentrality = MutableStateFlow<Map<String, Double>>(emptyMap())
    val networkCentrality: StateFlow<Map<String, Double>> = _networkCentrality.asStateFlow()

    // ====
    // 🗺️ Route Optimization State (TSP/VRP)
    // ====

    private val _locations = MutableStateFlow<List<Location>>(emptyList())
    val locations: StateFlow<List<Location>> = _locations.asStateFlow()

    private val _optimizedRoute = MutableStateFlow<Route?>(null)
    val optimizedRoute: StateFlow<Route?> = _optimizedRoute.asStateFlow()

    private val _vrpSolution = MutableStateFlow<VRPSolution?>(null)
    val vrpSolution: StateFlow<VRPSolution?> = _vrpSolution.asStateFlow()

    private val _routeResult = MutableStateFlow<RouteResult?>(null)
    val routeResult: StateFlow<RouteResult?> = _routeResult.asStateFlow()

    // ====
    // 🏠 Dashboard State
    // ====

    private val _dashboardStats = MutableStateFlow(DashboardStats())
    val dashboardStats: StateFlow<DashboardStats> = _dashboardStats.asStateFlow()

    private val _dashboardData = MutableStateFlow<DashboardData?>(null)
    val dashboardData: StateFlow<DashboardData?> = _dashboardData.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    // ====
    // 🚌 GTFS & Route History (for RouteScreen compatibility)
    // ====

    private val _gtfsStops = MutableStateFlow<List<GTFSStop>>(emptyList())
    val gtfsStops: StateFlow<List<GTFSStop>> = _gtfsStops.asStateFlow()

    private val _gtfsRoutes = MutableStateFlow<List<GTFSRoute>>(emptyList())
    val gtfsRoutes: StateFlow<List<GTFSRoute>> = _gtfsRoutes.asStateFlow()

    private val _routeHistory = MutableStateFlow<List<RoutePerformance>>(emptyList())
    val routeHistory: StateFlow<List<RoutePerformance>> = _routeHistory.asStateFlow()

    // ====
    // ⚙️ Settings State
    // ====

    private val _useMetricUnits = MutableStateFlow(true)
    val useMetricUnits: StateFlow<Boolean> = _useMetricUnits.asStateFlow()

    private val _ttsSpeed = MutableStateFlow(0.9f)
    val ttsSpeed: StateFlow<Float> = _ttsSpeed.asStateFlow()

    private val _defaultTransportMode = MutableStateFlow(TransportMode.CAR)
    val defaultTransportMode: StateFlow<TransportMode> = _defaultTransportMode.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // ====================================================================
    // ACTIONS
    // ====================================================================

    // ====
    // 📍 Location Actions
    // ====

    fun onLocationPermissionResult(granted: Boolean) {
        _locationPermissionGranted.value = granted
        if (granted) {
            reverseGeocodeCurrentLocation()
        }
    }

    fun updateLocation(lat: Double, lon: Double, speed: Float = 0f, bearing: Float = 0f, accuracy: Float = 0f) {
        _currentLat.value = lat
        _currentLon.value = lon
        _currentSpeed.value = speed.toDouble()
        _currentBearing.value = bearing.toDouble()
        _gpsAccuracy.value = accuracy

        // Update navigation engine if navigating
        if (_navigationState.value.isNavigating) {
            navigationEngine.updateLocation(lat, lon)
        }

        // Feed sensor data for mode detection if active
        if (_isModeDetectionActive.value) {
            val reading = SensorReading(
                timestamp = System.currentTimeMillis(),
                accX = 0f, accY = 0f, accZ = 9.8f,
                speed = speed,
                latitude = lat,
                longitude = lon,
                accuracy = accuracy
            )
            processSensorReading(reading)
        }
    }

    private fun reverseGeocodeCurrentLocation() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val result = TransportRepository.reverseGeocode(_currentLat.value, _currentLon.value)
                if (result != null) {
                    _currentLocationName.value = result.name.split(",").firstOrNull() ?: result.name
                    if (result.city.isNotBlank()) {
                        _currentCity.value = result.city
                    }
                }
            } catch (_: Exception) {
                // Keep default values
            }
        }
    }

    // ====
    // 🔍 Search Actions
    // ====

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.length >= 3) {
            searchJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                delay(300) // debounce
                _isSearching.value = true
                try {
                    _searchResults.value = TransportRepository.searchPlace(query)
                } catch (_: Exception) {
                    _searchResults.value = emptyList()
                } finally {
                    _isSearching.value = false
                }
            }
        } else {
            _searchResults.value = emptyList()
        }
    }

    fun selectDestination(result: GeocodingResult) {
        _selectedDestination.value = result
        // Add to recent searches (keep last 10, no duplicates)
        val current = _recentSearches.value.toMutableList()
        current.removeAll { it.latitude == result.latitude && it.longitude == result.longitude }
        current.add(0, result)
        _recentSearches.value = current.take(10)
    }

    fun clearDestination() {
        _selectedDestination.value = null
        _plannedRoutes.value = emptyList()
        _routePlanError.value = null
        _destinationWeather.value = null
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
        _searchQuery.value = ""
    }

    fun saveAsHome(result: GeocodingResult) {
        _savedHome.value = result
    }

    fun saveAsWork(result: GeocodingResult) {
        _savedWork.value = result
    }

    // ====
    // 🗺️ Route Planning Actions
    // ====

    fun planRoutes() {
        val dest = _selectedDestination.value ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoadingRoutes.value = true
            _routePlanError.value = null
            try {
                val startLat = _currentLat.value
                val startLon = _currentLon.value
                val endLat = dest.latitude
                val endLon = dest.longitude

                // Get driving route from OSRM
                val driveResult = TransportRepository.getRoute(startLat, startLon, endLat, endLon)

                // Calculate straight-line distance as fallback
                val straightDist = optimizer.haversineDistance(startLat, startLon, endLat, endLon)

                val routes = mutableListOf<PlannedRoute>()

                // Drive
                if (driveResult != null) {
                    routes.add(
                        PlannedRoute(
                            mode = TransportMode.CAR,
                            routeResult = driveResult,
                            distance = driveResult.totalDistance,
                            duration = driveResult.totalTime,
                            trafficDelay = driveResult.trafficDelay,
                            co2Grams = driveResult.totalDistance * 120.0 // ~120g CO2/km for car
                        )
                    )
                }

                // Walk (~5 km/h)
                val walkDist = driveResult?.totalDistance ?: straightDist
                val walkDuration = walkDist / 5.0 * 60.0
                routes.add(
                    PlannedRoute(
                        mode = TransportMode.WALKING,
                        routeResult = driveResult, // same path, different speed
                        distance = walkDist,
                        duration = walkDuration,
                        co2Grams = 0.0
                    )
                )

                // Cycle (~15 km/h)
                val cycleDist = driveResult?.totalDistance ?: straightDist
                val cycleDuration = cycleDist / 15.0 * 60.0
                routes.add(
                    PlannedRoute(
                        mode = TransportMode.CYCLING,
                        routeResult = driveResult,
                        distance = cycleDist,
                        duration = cycleDuration,
                        co2Grams = 0.0
                    )
                )

                // Transit (~25 km/h avg with stops)
                val transitDist = driveResult?.totalDistance ?: straightDist
                val transitDuration = transitDist / 25.0 * 60.0 + 10.0 // +10 min for waiting
                routes.add(
                    PlannedRoute(
                        mode = TransportMode.BUS,
                        routeResult = driveResult,
                        distance = transitDist,
                        duration = transitDuration,
                        co2Grams = transitDist * 50.0 // ~50g CO2/km for bus
                    )
                )

                _plannedRoutes.value = routes
                _routesOptimized.value = _routesOptimized.value + 1
            } catch (e: Exception) {
                _routePlanError.value = "Failed to plan routes: ${e.message}"
            } finally {
                _isLoadingRoutes.value = false
            }
        }
    }

    fun selectRoute(index: Int) {
        _selectedRouteIndex.value = index
    }

    // ====
    // 🧭 Navigation Actions
    // ====

    fun startNavigation(plannedRoute: PlannedRoute) {
        val routeResult = plannedRoute.routeResult ?: return
        _activeNavigationMode.value = plannedRoute.mode

        // Build a Route object from the RouteResult waypoints
        val waypoints = routeResult.waypoints
        val navLocations = waypoints.mapIndexed { idx, wp ->
            Location(
                id = "nav_$idx",
                name = wp.streetName.ifBlank { "Waypoint $idx" },
                latitude = wp.lat,
                longitude = wp.lon
            )
        }

        if (navLocations.size >= 2) {
            val route = optimizer.generateRouteWithInstructions(navLocations)
            navigationEngine.startNavigation(route)

            // Set up navigation state callback
            navigationEngine.onNavigationUpdate = { state ->
                _navigationState.value = state
                if (state.status == NavigationStatus.ARRIVED) {
                    onTripCompleted(plannedRoute)
                }
            }
            navigationEngine.onRouteRecalculated = { newRoute ->
                _navigationState.value = _navigationState.value.copy(currentRoute = newRoute)
            }

            _navigationState.value = NavigationState(
                isNavigating = true,
                currentRoute = route,
                status = NavigationStatus.NAVIGATING,
                currentInstruction = route.segments.firstOrNull()?.instruction ?: "Proceed to route",
                distanceRemaining = route.totalDistance,
                estimatedTimeRemaining = route.totalTime,
                currentLat = _currentLat.value,
                currentLon = _currentLon.value
            )

            // Start trip tracking
            _currentTrip.value = TripEntry(
                startTime = System.currentTimeMillis(),
                endTime = 0L,
                mode = plannedRoute.mode,
                distanceKm = 0.0,
                durationMinutes = 0.0,
                co2Grams = 0.0
            )
        }
    }

    fun startSimulatedNavigation(ttsEnabled: Boolean, autoReroute: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _navigationState.value = NavigationState(
                isNavigating = true,
                status = NavigationStatus.NAVIGATING,
                currentInstruction = "Head north on Main Street",
                distanceRemaining = 12.5,
                estimatedTimeArrival = 18.0,
                currentSpeed = 45.0,
                distanceToNextTurn = 350.0,
                currentBearing = 15.0,
                progress = 0.15f,
                currentLat = 43.6532,
                currentLon = -79.3832,
                upcomingWaypoints = listOf(
                    NavigationWaypoint(43.6545, -79.3830, "Turn right onto Queen St", "Queen Street", 350.0, "right"),
                    NavigationWaypoint(43.6560, -79.3810, "Continue straight", "University Ave", 800.0, "straight"),
                    NavigationWaypoint(43.6580, -79.3790, "Turn left onto College St", "College Street", 1200.0, "left"),
                    NavigationWaypoint(43.6590, -79.3770, "Arrive at destination", "Destination", 1500.0, "arrive")
                )
            )
        }
    }

    fun stopNavigation() {
        navigationEngine.stopNavigation()
        val trip = _currentTrip.value
        if (trip != null) {
            val completed = trip.copy(
                endTime = System.currentTimeMillis(),
                durationMinutes = ((System.currentTimeMillis() - trip.startTime) / 60000.0)
            )
            val log = _tripLog.value.toMutableList()
            log.add(0, completed)
            _tripLog.value = log
            _currentTrip.value = null
            recalculateAnalytics()
        }
        _navigationState.value = NavigationState()
        _activeNavigationMode.value = null
    }

    fun simulateOffRoute() {
        _navigationState.value = _navigationState.value.copy(
            status = NavigationStatus.OFF_ROUTE,
            currentInstruction = "Recalculating route...",
            currentLat = _navigationState.value.currentLat + 0.002,
            currentLon = _navigationState.value.currentLon + 0.003
        )
        viewModelScope.launch (kotlinx.coroutines.Dispatchers.IO){
            delay(2000)
            _navigationState.value = _navigationState.value.copy(
                status = NavigationStatus.REROUTING,
                currentInstruction = "New route found. Turn right in 200m"
            )
            delay(2000)
            _navigationState.value = _navigationState.value.copy(
                status = NavigationStatus.NAVIGATING,
                currentInstruction = "Turn right onto King Street"
            )
        }
    }

    fun loadDemoNavigation() {
        _navigationState.value = NavigationState(
            isNavigating = true,
            status = NavigationStatus.NAVIGATING,
            currentInstruction = "Head east on Bloor Street",
            distanceRemaining = 8.3,
            estimatedTimeArrival = 12.0,
            currentSpeed = 38.0,
            distanceToNextTurn = 200.0,
            currentBearing = 90.0,
            progress = 0.35f,
            currentLat = 43.6677,
            currentLon = -79.3948,
            upcomingWaypoints = listOf(
                NavigationWaypoint(43.6680, -79.3900, "Turn right onto Yonge St", "Yonge Street", 200.0, "right"),
                NavigationWaypoint(43.6650, -79.3870, "Continue on Dundas St", "Dundas Street", 600.0, "straight"),
                NavigationWaypoint(43.6530, -79.3830, "Arrive at Union Station", "Union Station", 2000.0, "arrive")
            )
        )
    }

    private fun onTripCompleted(plannedRoute: PlannedRoute) {
        val trip = _currentTrip.value ?: return
        val completed = trip.copy(
            endTime = System.currentTimeMillis(),
            distanceKm = plannedRoute.distance,
            durationMinutes = plannedRoute.duration,
            co2Grams = plannedRoute.co2Grams
        )
        val log = _tripLog.value.toMutableList()
        log.add(0, completed)
        _tripLog.value = log
        _currentTrip.value = null
        recalculateAnalytics()
    }

    private fun recalculateAnalytics() {
        val trips = _tripLog.value
        _totalTrips.value = trips.size
        _totalDistanceKm.value = trips.sumOf { it.distanceKm }

        // CO2 saved = what car would emit minus what was actually emitted
        val carCO2 = trips.sumOf { it.distanceKm * 120.0 }
        val actualCO2 = trips.sumOf { it.co2Grams }
        _totalCO2Saved.value = (carCO2 - actualCO2).coerceAtLeast(0.0)

        _totalDistanceByMode.value = trips.groupBy { it.mode }
            .mapValues { entry -> entry.value.sumOf { it.distanceKm } }

        // Simple weekly distances (last 7 entries mapped to days)
        val weekly = MutableList(7) { 0.0 }
        trips.take(7).forEachIndexed { idx, trip ->
            if (idx < 7) weekly[idx] = trip.distanceKm
        }
        _weeklyDistances.value = weekly
    }

    // ====
    // 🚌 Transit Actions
    // ====

    fun loadTransitData() {
        viewModelScope.launch (kotlinx.coroutines.Dispatchers.IO){
            _isLoadingTransit.value = true
            try {
                _nearbyStops.value = TransportRepository.getNearbyStops(_currentLat.value, _currentLon.value)
                _transitRoutes.value = TransportRepository.getTransitRoutes(_currentLat.value, _currentLon.value)
                _transitCoverage.value = TransportRepository.getTransitCoverage(_currentLat.value, _currentLon.value)
                _gtfsStops.value = _nearbyStops.value
                _gtfsRoutes.value = _transitRoutes.value
            } catch (e: Exception) {
                _errorMessage.value = "Transit Error: ${e.message}"
            } finally {
                _isLoadingTransit.value = false
            }
        }
    }

    fun selectTransitStop(stop: GTFSStop) {
        _selectedStop.value = stop
        viewModelScope.launch (kotlinx.coroutines.Dispatchers.IO){
            try {
                _stopDepartures.value = TransportRepository.getStopDepartures(stop.stopId)
            } catch (_: Exception) {
                _stopDepartures.value = emptyList()
            }
        }
    }

    fun toggleFavoriteStop(stop: GTFSStop) {
        val current = _favoriteStops.value.toMutableList()
        val existing = current.find { it.stopId == stop.stopId }
        if (existing != null) {
            current.remove(existing)
        } else {
            current.add(stop)
        }
        _favoriteStops.value = current
    }

    fun getDistanceToStop(stop: GTFSStop): Double {
        return optimizer.haversineDistance(
            _currentLat.value, _currentLon.value,
            stop.latitude, stop.longitude
        )
    }

    fun getRouteTypeLabel(type: Int): String {
        return TransportRepository.getRouteTypeLabel(type)
    }

    // ====
    // 🌤️ Weather Actions
    // ====

    fun loadWeather() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoadingWeather.value = true
            try {
                val w = TransportRepository.getCurrentWeather(_currentLat.value, _currentLon.value)
                _weather.value = w
                _weatherImpact.value = w?.let { TransportRepository.getWeatherImpact(it) } ?: 1.0
                _weatherForecast.value = TransportRepository.getWeatherForecast(_currentLat.value, _currentLon.value)
            } catch (e: Exception) {
                _errorMessage.value = "Weather Error: ${e.message}"
            } finally {
                _isLoadingWeather.value = false
            }
        }
    }

    fun loadDestinationWeather(lat: Double, lon: Double) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                _destinationWeather.value = TransportRepository.getCurrentWeather(lat, lon)
            } catch (_: Exception) {
                _destinationWeather.value = null
            }
        }
    }

    fun getWeatherTravelImpact(): String {
        val w = _weather.value ?: return "No weather data"
        val impact = _weatherImpact.value
        return when {
            impact >= 1.5 -> "⚠️ Severe weather — add ${((impact - 1.0) * 100).roundToInt()}% to travel time"
            impact >= 1.2 -> "🌧️ Weather may slow travel — add ${((impact - 1.0) * 100).roundToInt()}% to travel time"
            impact >= 1.1 -> "☁️ Minor weather impact — add ${((impact - 1.0) * 100).roundToInt()}% to travel time"
            else -> "✅ Good conditions for travel"
        }
    }

    // ====
    // 🚦 Traffic Actions
    // ====

    fun loadTrafficData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoadingTraffic.value = true
            try {
                _trafficData.value = TransportRepository.getTrafficFlow(_currentLat.value, _currentLon.value)
                _trafficIncidents.value = TransportRepository.getTrafficIncidents(_currentLat.value, _currentLon.value)
            } catch (e: Exception) {
                _errorMessage.value = "Traffic Error: ${e.message}"
            } finally {
                _isLoadingTraffic.value = false
            }
        }
    }

    fun refreshTrafficData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoadingTraffic.value = true
            try {
                loadTrafficData()
                _gtfsStops.value = _nearbyStops.value
                _gtfsRoutes.value = _transitRoutes.value
                _routeHistory.value = listOf(
                    RoutePerformance(System.currentTimeMillis(), "R-001", 45.0, 12.3, 2.1, 32.5, 8, 3.0, 4.2),
                    RoutePerformance(System.currentTimeMillis(), "R-002", 38.0, 9.8, 1.7, 28.0, 6, 1.5, 3.1),
                    RoutePerformance(System.currentTimeMillis(), "R-003", 52.0, 15.6, 2.8, 35.0, 10, 5.0, 5.6),
                    RoutePerformance(System.currentTimeMillis(), "R-004", 29.0, 7.2, 1.2, 25.0, 5, 0.5, 2.3),
                    RoutePerformance(System.currentTimeMillis(), "R-005", 61.0, 18.4, 3.3, 30.0, 12, 7.0, 6.8)
                )
                _statusMessage.value = "Traffic data refreshed ✓"
            } catch (e: Exception) {
                _statusMessage.value = "Error: ${e.message}"
            } finally {
                _isLoadingTraffic.value = false
            }
        }
    }

    // ====
    // 📱 Transport Mode Detection Actions
    // ====

    fun startModeDetection() {
        _isModeDetectionActive.value = true
        modeDetector.reset()
    }

    fun stopModeDetection() {
        _isModeDetectionActive.value = false
        modeDetectionJob?.cancel()
        modeDetectionJob = null
    }

    fun processSensorReading(reading: SensorReading) {
        // Add to buffer for display
        val readings = _sensorReadings.value.toMutableList()
        readings.add(reading)
        if (readings.size > 200) {
            readings.removeAt(0)
        }
        _sensorReadings.value = readings

        // Feed to detector
        val result = modeDetector.addReading(reading)
        if (result != null) {
            _detectedMode.value = result
            _dashboardStats.value = _dashboardStats.value.copy(
                currentTransportMode = result.mode
            )
        }
    }

    fun loadSampleSensorData() {
        val now = System.currentTimeMillis()
        _sensorReadings.value = (0 until 50).map { i ->
            SensorReading(
                timestamp = now + i * 1000L,
                accX = (-2..2).random().toFloat() + Math.random().toFloat(),
                accY = (-1..1).random().toFloat() + Math.random().toFloat(),
                accZ = 9.8f + (-1..1).random().toFloat() * 0.5f,
                gyroX = Math.random().toFloat() * 0.5f,
                gyroY = Math.random().toFloat() * 0.5f,
                gyroZ = Math.random().toFloat() * 0.5f,
                speed = (0..30).random().toFloat(),
                latitude = 43.6532 + Math.random() * 0.01,
                longitude = -79.3832 + Math.random() * 0.01,
                accuracy = (5..20).random().toFloat(),
                label = "sample"
            )
        }
    }

    fun updateDetectedMode(result: TransportModeResult) {
        _detectedMode.value = result
        _dashboardStats.value = _dashboardStats.value.copy(
            currentTransportMode = result.mode
        )
    }

    // ====
    // 📊 Sentiment Actions
    // ====

    fun loadSentiment(city: String = _currentCity.value) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoadingSentiment.value = true
            try {
                val posts = TransportRepository.getTrafficSentiment(city)
                _sentimentPosts.value = posts
                _sentimentAnalysis.value = TransportRepository.aggregateSentiment(posts)
            } catch (e: Exception) {
                _errorMessage.value = "Sentiment Error: ${e.message}"
            } finally {
                _isLoadingSentiment.value = false
            }
        }
    }

    // ====
    // 🏠 Dashboard Actions
    // ====

    fun loadAllData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            _statusMessage.value = "Loading datasets..."
            try {
                _statusMessage.value = "Loading dashboard..."
                loadDashboard()
                _statusMessage.value = "Loading traffic data..."
                loadTrafficData()
                _statusMessage.value = "Loading weather..."
                loadWeather()
                _statusMessage.value = "Loading transit..."
                loadTransitData()
                _statusMessage.value = "All data loaded ✓"
                delay(2000)
                _statusMessage.value = ""
            } catch (e: Exception) {
                _statusMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadDashboard() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val data = TransportRepository.getDashboardData(
                    _currentLat.value, _currentLon.value, _currentCity.value
                )
                _dashboardData.value = data
                _trafficData.value = data.traffic
                _weather.value = data.weather
                _weatherImpact.value = data.weatherImpact
                _trafficIncidents.value = data.incidents

                _dashboardStats.value = DashboardStats(
                    totalRoutesOptimized = _routesOptimized.value,
                    totalDistanceSaved = _timeSavedMinutes.value,
                    currentTransportMode = _detectedMode.value.mode,
                    activeVehicles = 0,
                    networkNodes = _transportNetwork.value?.nodes?.size ?: 0,
                    networkEdges = _transportNetwork.value?.edges?.size ?: 0,
                    avgCongestion = data.traffic.firstOrNull()?.congestionLevel ?: CongestionLevel.FREE_FLOW,
                    transitRoutes = _transitRoutes.value.size
                )
            } catch (e: Exception) {
                _errorMessage.value = "Dashboard: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ====
    // 🗺️ Route Optimization Actions (TSP/VRP)
    // ====

    fun loadSampleLocations() {
        _locations.value = listOf(
            Location("loc1", "Depot", 43.6532, -79.3832, 0.0, LocationType.DEPOT),
            Location("loc2", "Stop A", 43.6612, -79.3952, 15.0, LocationType.STOP),
            Location("loc3", "Stop B", 43.6452, -79.3742, 20.0, LocationType.STOP),
            Location("loc4", "Stop C", 43.6702, -79.3862, 10.0, LocationType.STOP),
            Location("loc5", "Stop D", 43.6382, -79.3992, 25.0, LocationType.STOP),
            Location("loc6", "Stop E", 43.6562, -79.4102, 18.0, LocationType.STOP),
            Location("loc7", "Stop F", 43.6492, -79.3652, 12.0, LocationType.STOP),
            Location("loc8", "Stop G", 43.6672, -79.4012, 22.0, LocationType.STOP),
            Location("loc9", "Stop H", 43.6412, -79.3802, 16.0, LocationType.STOP),
            Location("loc10", "Stop I", 43.6582, -79.3712, 14.0, LocationType.STOP)
        )
    }

    fun optimizeTSP() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                val locs = _locations.value
                if (locs.size < 2) {
                    _errorMessage.value = "Need at least 2 locations"
                    return@launch
                }
                val (orderedLocs, totalDist) = optimizer.solveTSPNearestNeighbor(locs)
                _optimizedRoute.value = optimizer.generateRouteWithInstructions(orderedLocs)
                _dashboardStats.value = _dashboardStats.value.copy(
                    totalRoutesOptimized = _dashboardStats.value.totalRoutesOptimized + 1,
                    totalDistanceSaved = _dashboardStats.value.totalDistanceSaved + (totalDist * 0.15)
                )
            } catch (e: Exception) {
                _errorMessage.value = "TSP Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun optimizeVRP(vehicleCount: Int = 3) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                val locs = _locations.value
                if (locs.size < 2) {
                    _errorMessage.value = "Need at least 2 locations"
                    return@launch
                }
                val depot = locs.first()
                val vehicles = (1..vehicleCount).map { i ->
                    Vehicle(
                        id = "v$i",
                        name = "Vehicle $i",
                        capacity = 100.0,
                        depotLocation = depot
                    )
                }
                val deliveries = locs.drop(1).mapIndexed { idx, loc ->
                    Delivery(
                        id = "d${idx + 1}",
                        location = loc,
                        demand = loc.demand.coerceAtLeast(10.0)
                    )
                }
                _vrpSolution.value = optimizer.solveVRP(vehicles, deliveries, depot)
            } catch (e: Exception) {
                _errorMessage.value = "VRP Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun getOSRMRoute(startLat: Double, startLon: Double, endLat: Double, endLon: Double) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                _routeResult.value = TransportRepository.getRoute(startLat, startLon, endLat, endLon)
            } catch (e: Exception) {
                _errorMessage.value = "Route Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ====
    // 🏙️ Network Analysis Actions
    // ====

    fun loadNetwork(networkName: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                val network = when (networkName) {
                    "Sioux Falls" -> TransportRepository.getSiouxFallsNetwork()
                    "Chicago Sketch" -> TransportRepository.getChicagoNetwork()
                    "Anaheim" -> TransportRepository.getAnaheimNetwork()
                    else -> null
                }
                if (network != null) {
                    _transportNetwork.value = network
                    analyzeNetwork(network)
                } else {
                    _errorMessage.value = "Failed to load $networkName network"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Network load failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun analyzeNetwork(network: TransportNetwork) {
        _networkNodes.value = network.nodes
        _networkEdges.value = network.edges

        val stats = analyzer.calculateNetworkStats(network)
        val centrality = analyzer.betweennessCentrality(network)
        val topNodes = centrality.entries.sortedByDescending { it.value }.take(5)

        _networkMetrics.value = stats + mapOf(
            "topCentralNodes" to topNodes.map { "${it.key}: ${"%.4f".format(it.value)}" },
            "isConnected" to analyzer.isConnected(network),
            "metadata" to network.metadata
        )

        _dashboardStats.value = _dashboardStats.value.copy(
            networkNodes = network.nodes.size,
            networkEdges = network.edges.size
        )
    }

    fun findShortestPath(from: String, to: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                val network = _transportNetwork.value
                if (network != null) {
                    val results = analyzer.dijkstra(network, from, to)
                    val targetResult = results[to]
                    if (targetResult != null && targetResult.second.isNotEmpty()) {
                        _shortestPath.value = targetResult.second
                        _shortestDistance.value = targetResult.first
                        _statusMessage.value = "Path found: ${targetResult.second.size} nodes, ${"%.2f".format(targetResult.first)} km"
                    } else {
                        _shortestPath.value = emptyList()
                        _shortestDistance.value = 0.0
                        _statusMessage.value = "No path found between $from and $to"
                    }
                } else {
                    _statusMessage.value = "Load a network first"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Path Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun analyzeConnectivity() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                val network = _transportNetwork.value
                if (network != null) {
                    val connected = analyzer.isConnected(network)
                    _statusMessage.value = if (connected)
                        "✓ Network is fully connected"
                    else "⚠ Network has disconnected components"
                } else {
                    _statusMessage.value = "Load a network first"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Connectivity Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun calculateCentrality() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                val network = _transportNetwork.value
                if (network != null) {
                    _networkCentrality.value = analyzer.betweennessCentrality(network)
                    _statusMessage.value = "Centrality calculated for ${network.nodes.size} nodes"
                } else {
                    _statusMessage.value = "Load a network first"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Centrality Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ====
    // 🔍 Search Actions (legacy compatibility)
    // ====

    fun searchPlace(query: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isLoading.value = true
            try {
                _searchResults.value = TransportRepository.searchPlace(query)
            } catch (e: Exception) {
                _errorMessage.value = "Search Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ====
    // ⚙️ Settings Actions
    // ====

    fun setUseMetricUnits(metric: Boolean) {
        _useMetricUnits.value = metric
    }

    fun setTTSEnabled(enabled: Boolean) {
        _isTTSEnabled.value = enabled
    }

    fun setTTSSpeed(speed: Float) {
        _ttsSpeed.value = speed
    }

    fun setDefaultTransportMode(mode: TransportMode) {
        _defaultTransportMode.value = mode
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
    }

    fun clearTripHistory() {
        _tripLog.value = emptyList()
        _totalTrips.value = 0
        _totalDistanceKm.value = 0.0
        _totalCO2Saved.value = 0.0
        _totalDistanceByMode.value = emptyMap()
        _weeklyDistances.value = List(7) { 0.0 }
    }

    // ====
    // 🛠️ Utility Functions
    // ====

    fun formatDistance(km: Double): String {
        return if (_useMetricUnits.value) {
            if (km < 1.0) "${(km * 1000).roundToInt()} m"
            else "%.1f km".format(km)
        } else {
            val miles = km * 0.621371
            if (miles < 0.1) "${(miles * 5280).roundToInt()} ft"
            else "%.1f mi".format(miles)
        }
    }

    fun formatDuration(minutes: Double): String {
        return when {
            minutes < 1.0 -> "< 1 min"
            minutes < 60.0 -> "${minutes.roundToInt()} min"
            else -> {
                val hours = (minutes / 60).toInt()
                val mins = (minutes % 60).roundToInt()
                if (mins == 0) "${hours}h" else "${hours}h ${mins}m"
            }
        }
    }

    fun formatSpeed(kmh: Double): String {
        return if (_useMetricUnits.value) {
            "${kmh.roundToInt()} km/h"
        } else {
            "${(kmh * 0.621371).roundToInt()} mph"
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    // ====
    // Lifecycle
    // ====

    override fun onCleared() {
        super.onCleared()
        navigationEngine.shutdown()
        modeDetectionJob?.cancel()
        searchJob?.cancel()
    }
}