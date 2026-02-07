package com.example.transportation_optimizer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.transportation_optimizer.algorithm.NetworkAnalyzer
import com.example.transportation_optimizer.algorithm.RouteOptimizer
import com.example.transportation_optimizer.data.SampleDataGenerator
import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    // ============================================
    // Dashboard State
    // ============================================
    private val _dashboardStats = MutableStateFlow(DashboardStats())
    val dashboardStats: StateFlow<DashboardStats> = _dashboardStats.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // ============================================
    // Network State
    // ============================================
    private val _network = MutableStateFlow<TransportNetwork?>(null)
    val network: StateFlow<TransportNetwork?> = _network.asStateFlow()

    private val _shortestPath = MutableStateFlow<List<String>>(emptyList())
    val shortestPath: StateFlow<List<String>> = _shortestPath.asStateFlow()

    private val _shortestDistance = MutableStateFlow(0.0)
    val shortestDistance: StateFlow<Double> = _shortestDistance.asStateFlow()

    private val _networkCentrality = MutableStateFlow<Map<String, Double>>(emptyMap())
    val networkCentrality: StateFlow<Map<String, Double>> = _networkCentrality.asStateFlow()

    // ============================================
    // Route Optimization State
    // ============================================
    private val _optimizedRoute = MutableStateFlow<List<Location>>(emptyList())
    val optimizedRoute: StateFlow<List<Location>> = _optimizedRoute.asStateFlow()

    private val _optimizedDistance = MutableStateFlow(0.0)
    val optimizedDistance: StateFlow<Double> = _optimizedDistance.asStateFlow()

    private val _vrpSolution = MutableStateFlow<VRPSolution?>(null)
    val vrpSolution: StateFlow<VRPSolution?> = _vrpSolution.asStateFlow()

    private val _deliveryLocations = MutableStateFlow<List<Location>>(emptyList())
    val deliveryLocations: StateFlow<List<Location>> = _deliveryLocations.asStateFlow()

    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val vehicles: StateFlow<List<Vehicle>> = _vehicles.asStateFlow()

    // ============================================
    // Transit State
    // ============================================
    private val _gtfsStops = MutableStateFlow<List<GTFSStop>>(emptyList())
    val gtfsStops: StateFlow<List<GTFSStop>> = _gtfsStops.asStateFlow()

    private val _gtfsRoutes = MutableStateFlow<List<GTFSRoute>>(emptyList())
    val gtfsRoutes: StateFlow<List<GTFSRoute>> = _gtfsRoutes.asStateFlow()

    private val _gtfsStopTimes = MutableStateFlow<List<GTFSStopTime>>(emptyList())
    val gtfsStopTimes: StateFlow<List<GTFSStopTime>> = _gtfsStopTimes.asStateFlow()

    // ============================================
    // Traffic State
    // ============================================
    private val _trafficData = MutableStateFlow<List<TrafficDataPoint>>(emptyList())
    val trafficData: StateFlow<List<TrafficDataPoint>> = _trafficData.asStateFlow()

    // ============================================
    // Transport Mode Detection State
    // ============================================
    private val _sensorReadings = MutableStateFlow<List<SensorReading>>(emptyList())
    val sensorReadings: StateFlow<List<SensorReading>> = _sensorReadings.asStateFlow()

    private val _detectedMode = MutableStateFlow<TransportModeResult?>(null)
    val detectedMode: StateFlow<TransportModeResult?> = _detectedMode.asStateFlow()

    // ============================================
    // Navigation State
    // ============================================
    private val _navigationWaypoints = MutableStateFlow<List<NavigationWaypoint>>(emptyList())
    val navigationWaypoints: StateFlow<List<NavigationWaypoint>> = _navigationWaypoints.asStateFlow()

    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    // ============================================
    // Route History
    // ============================================
    private val _routeHistory = MutableStateFlow<List<RoutePerformance>>(emptyList())
    val routeHistory: StateFlow<List<RoutePerformance>> = _routeHistory.asStateFlow()

    // ============================================
    // Status Messages
    // ============================================
    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val optimizer = RouteOptimizer()
    private val analyzer = NetworkAnalyzer()

    init {
        loadAllData()
    }

    // ============================================
    // Load Sample Data (called from UI refresh button)
    // ============================================
    fun loadSampleData() {
        loadAllData()
    }

    fun loadAllData() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Loading datasets..."

            try {
                // Load network
                val net = SampleDataGenerator.generateSiouxFallsNetwork()
                _network.value = net

                // Load GTFS
                val (stops, routes, stopTimes) = SampleDataGenerator.generateGTFSData()
                _gtfsStops.value = stops
                _gtfsRoutes.value = routes
                _gtfsStopTimes.value = stopTimes

                // Load traffic
                _trafficData.value = SampleDataGenerator.generateTrafficData()

                // Load delivery locations & vehicles
                _deliveryLocations.value = SampleDataGenerator.generateDeliveryLocations()
                _vehicles.value = SampleDataGenerator.generateVehicleFleet()

                // Load sensor data
                _sensorReadings.value = SampleDataGenerator.generateSensorData()

                // Load navigation
                _navigationWaypoints.value = SampleDataGenerator.generateNavigationRoute()

                // Load history
                _routeHistory.value = SampleDataGenerator.generateRouteHistory()

                // Update dashboard
                _dashboardStats.value = DashboardStats(
                    totalRoutesOptimized = 0,
                    totalDistanceSaved = 0.0,
                    currentTransportMode = TransportMode.STATIONARY,
                    activeVehicles = _vehicles.value.size,
                    networkNodes = net.nodes.size,
                    networkEdges = net.edges.size,
                    avgCongestion = CongestionLevel.MODERATE,
                    transitRoutes = routes.size
                )

                _statusMessage.value = "All datasets loaded successfully!"
            } catch (e: Exception) {
                _statusMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ============================================
    // Route Optimization Actions
    // ============================================

    fun optimizeTSP() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Running TSP optimization..."

            try {
                val locations = _deliveryLocations.value
                if (locations.isEmpty()) {
                    _statusMessage.value = "No locations to optimize"
                    return@launch
                }

                val result = optimizer.solveTSPNearestNeighbor(locations)
                _optimizedRoute.value = result.first
                _optimizedDistance.value = result.second

                _dashboardStats.value = _dashboardStats.value.copy(
                    totalRoutesOptimized = _dashboardStats.value.totalRoutesOptimized + 1,
                    totalDistanceSaved = _dashboardStats.value.totalDistanceSaved +
                            (result.second * 0.15)
                )

                _statusMessage.value = "TSP optimized! Distance: ${"%.2f".format(result.second)} km"
            } catch (e: Exception) {
                _statusMessage.value = "TSP Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun solveVRP() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Solving Vehicle Routing Problem..."

            try {
                val locations = _deliveryLocations.value
                val vehicleList = _vehicles.value

                if (locations.isEmpty() || vehicleList.isEmpty()) {
                    _statusMessage.value = "Need locations and vehicles for VRP"
                    return@launch
                }

                val deliveries = locations.drop(1).mapIndexed { idx, loc ->
                    Delivery(
                        id = "d$idx",
                        location = loc,
                        demand = loc.demand,
                        priority = if (idx % 3 == 0) 2 else 1
                    )
                }

                val depot = locations.first()
                val solution = optimizer.solveVRP(vehicleList, deliveries, depot)
                _vrpSolution.value = solution

                _dashboardStats.value = _dashboardStats.value.copy(
                    totalRoutesOptimized = _dashboardStats.value.totalRoutesOptimized + vehicleList.size
                )

                _statusMessage.value = "VRP solved! ${solution.routes.size} routes, " +
                        "Total: ${"%.2f".format(solution.totalDistance)} km"
            } catch (e: Exception) {
                _statusMessage.value = "VRP Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ============================================
    // Network Analysis Actions
    // ============================================

    fun findShortestPath(fromId: String, toId: String) {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Finding shortest path..."

            try {
                val net = _network.value ?: return@launch
                val allPaths = analyzer.dijkstra(net, fromId, toId)
                val distance = allPaths[toId]?.first ?: 0.0
                val path = allPaths[toId]?.second ?: emptyList()

                if (path.isNotEmpty()) {
                    _shortestPath.value = path
                    _shortestDistance.value = distance
                    _statusMessage.value = "Path found: ${path.size} nodes, ${"%.2f".format(distance)} km"
                } else {
                    _shortestPath.value = emptyList()
                    _shortestDistance.value = 0.0
                    _statusMessage.value = "No path found between $fromId and $toId"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Path Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun calculateCentrality() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Calculating network centrality..."

            try {
                val net = _network.value ?: return@launch
                val centrality = analyzer.betweennessCentrality(net)
                _networkCentrality.value = centrality

                _statusMessage.value = "Centrality calculated for ${centrality.size} nodes"
            } catch (e: Exception) {
                _statusMessage.value = "Centrality Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun analyzeConnectivity() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            try {
                val net = _network.value ?: return@launch
                val connected = analyzer.isConnected(net)
                _statusMessage.value = if (connected) {
                    "Network is fully connected ✓"
                } else {
                    "Network has disconnected components ✗"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Connectivity Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ============================================
    // Transport Mode Detection Actions
    // ============================================

    fun detectTransportMode() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Detecting transport mode..."

            try {
                val readings = _sensorReadings.value
                if (readings.isEmpty()) {
                    _statusMessage.value = "No sensor data available"
                    return@launch
                }

                val recentReadings = readings.takeLast(50)
                val result = classifyFromReadings(recentReadings)
                _detectedMode.value = result

                _dashboardStats.value = _dashboardStats.value.copy(
                    currentTransportMode = result.mode
                )

                _statusMessage.value = "Detected: ${result.mode} (${(result.confidence * 100).toInt()}%)"
            } catch (e: Exception) {
                _statusMessage.value = "Detection Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun classifyFromReadings(readings: List<SensorReading>): TransportModeResult {
        val avgSpeed = readings.map { it.speed }.average().toFloat()
        val avgAccMagnitude = readings.map {
            kotlin.math.sqrt((it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ).toDouble())
        }.average().toFloat()

        val accVariance = readings.map {
            val mag = kotlin.math.sqrt((it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ).toDouble())
            mag * mag
        }.average() - (avgAccMagnitude * avgAccMagnitude).toDouble()

        return when {
            avgSpeed < 0.5f -> TransportModeResult(
                TransportMode.STATIONARY, 0.95f,
                mapOf(TransportMode.STATIONARY to 0.95f, TransportMode.WALKING to 0.05f)
            )
            avgSpeed < 2.5f && accVariance > 2.0 -> TransportModeResult(
                TransportMode.WALKING, 0.85f,
                mapOf(TransportMode.WALKING to 0.85f, TransportMode.CYCLING to 0.1f, TransportMode.STATIONARY to 0.05f)
            )
            avgSpeed < 7f && accVariance > 1.5 -> TransportModeResult(
                TransportMode.CYCLING, 0.8f,
                mapOf(TransportMode.CYCLING to 0.8f, TransportMode.WALKING to 0.1f, TransportMode.BUS to 0.1f)
            )
            avgSpeed < 15f && accVariance < 2.0 -> TransportModeResult(
                TransportMode.BUS, 0.75f,
                mapOf(TransportMode.BUS to 0.75f, TransportMode.CAR to 0.15f, TransportMode.TRAIN to 0.1f)
            )
            avgSpeed >= 15f && accVariance < 1.0 -> TransportModeResult(
                TransportMode.CAR, 0.85f,
                mapOf(TransportMode.CAR to 0.85f, TransportMode.BUS to 0.1f, TransportMode.TRAIN to 0.05f)
            )
            else -> TransportModeResult(
                TransportMode.UNKNOWN, 0.5f,
                mapOf(TransportMode.UNKNOWN to 0.5f, TransportMode.CAR to 0.25f, TransportMode.BUS to 0.25f)
            )
        }
    }

    // ============================================
    // Traffic Actions
    // ============================================

    fun refreshTrafficData() {
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true
            _statusMessage.value = "Refreshing traffic data..."

            _trafficData.value = SampleDataGenerator.generateTrafficData()

            val currentHourData = _trafficData.value.filter {
                it.hour == java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            }
            val avgCongestion = if (currentHourData.isNotEmpty()) {
                val avgLevel = currentHourData.map { it.congestionLevel.ordinal }.average()
                CongestionLevel.entries[avgLevel.toInt().coerceIn(0, CongestionLevel.entries.size - 1)]
            } else CongestionLevel.FREE_FLOW

            _dashboardStats.value = _dashboardStats.value.copy(avgCongestion = avgCongestion)
            _statusMessage.value = "Traffic data refreshed!"
            _isLoading.value = false
        }
    }

    fun clearStatus() {
        _statusMessage.value = ""
    }
}