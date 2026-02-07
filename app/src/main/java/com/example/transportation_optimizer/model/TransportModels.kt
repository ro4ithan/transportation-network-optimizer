@file:OptIn(kotlinx.serialization.InternalSerializationApi::class, kotlinx.serialization.ExperimentalSerializationApi::class)

package com.example.transportation_optimizer.model

import kotlinx.serialization.Serializable

// ============================================
// Core Transportation Models
// ============================================

@Serializable
data class Location(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val demand: Double = 0.0,
    val type: LocationType = LocationType.WAYPOINT
)

@Serializable
enum class LocationType {
    DEPOT, WAYPOINT, STOP, STATION, INTERSECTION
}

@Serializable
data class Route(
    val id: String,
    val name: String,
    val locations: List<Location>,
    val totalDistance: Double,
    val totalTime: Double,
    val transportMode: TransportMode = TransportMode.CAR,
    val segments: List<RouteSegment> = emptyList()
)

@Serializable
data class RouteSegment(
    val from: Location,
    val to: Location,
    val distance: Double,
    val duration: Double,
    val instruction: String = "",
    val bearing: Double = 0.0
)

// ============================================
// Transport Mode Detection
// ============================================

@Serializable
enum class TransportMode {
    WALKING, CYCLING, BUS, CAR, TRAIN, TRAM, SUBWAY, STATIONARY, UNKNOWN
}

@Serializable
data class SensorReading(
    val timestamp: Long,
    val accX: Float,
    val accY: Float,
    val accZ: Float,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val magX: Float = 0f,
    val magY: Float = 0f,
    val magZ: Float = 0f,
    val speed: Float = 0f,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0f,
    val label: String = ""
)

data class TransportModeResult(
    val mode: TransportMode,
    val confidence: Float,
    val allProbabilities: Map<TransportMode, Float> = emptyMap()
)

// ============================================
// Network Graph Models
// ============================================

@Serializable
data class NetworkNode(
    val id: String,
    val name: String,
    val x: Double,
    val y: Double,
    val type: String = "intersection"
)

@Serializable
data class NetworkEdge(
    val id: String,
    val fromNode: String,
    val toNode: String,
    val distance: Double,
    val capacity: Double = 0.0,
    val freeFlowTime: Double = 0.0,
    val currentFlow: Double = 0.0,
    val speedLimit: Double = 50.0,
    val lanes: Int = 1
)

@Serializable
data class TransportNetwork(
    val name: String,
    val nodes: List<NetworkNode>,
    val edges: List<NetworkEdge>,
    val metadata: Map<String, String> = emptyMap()
)

// ============================================
// GTFS Transit Models
// ============================================

@Serializable
data class GTFSStop(
    val stopId: String,
    val stopName: String,
    val latitude: Double,
    val longitude: Double,
    val locationType: Int = 0
)

@Serializable
data class GTFSRoute(
    val routeId: String,
    val routeShortName: String,
    val routeLongName: String,
    val routeType: Int,
    val routeColor: String = "0000FF"
)

@Serializable
data class GTFSTrip(
    val tripId: String,
    val routeId: String,
    val serviceId: String,
    val tripHeadsign: String = "",
    val directionId: Int = 0
)

@Serializable
data class GTFSStopTime(
    val tripId: String,
    val arrivalTime: String,
    val departureTime: String,
    val stopId: String,
    val stopSequence: Int
)

// ============================================
// Traffic Models
// ============================================

@Serializable
data class TrafficData(
    val edgeId: String,
    val timestamp: Long,
    val vehicleCount: Int,
    val averageSpeed: Double,
    val congestionLevel: CongestionLevel,
    val weatherCondition: String = "clear"
)

@Serializable
data class TrafficDataPoint(
    val timestamp: Long,
    val segmentId: String,
    val segmentName: String,
    val volume: Int,
    val averageSpeed: Double,
    val density: Double,
    val congestionLevel: CongestionLevel,
    val travelTime: Double,
    val hour: Int
)

@Serializable
enum class CongestionLevel {
    FREE_FLOW, LIGHT, MODERATE, HEAVY, SEVERE
}

// ============================================
// Vehicle Routing Problem (VRP)
// ============================================

@Serializable
data class Vehicle(
    val id: String,
    val name: String,
    val capacity: Double,
    val depotLocation: Location = Location("depot", "Depot", 0.0, 0.0),
    val maxDistance: Double = Double.MAX_VALUE,
    val maxRange: Double = Double.MAX_VALUE,
    val costPerKm: Double = 1.0,
    val currentLocation: Location = Location("depot", "Depot", 0.0, 0.0),
    val type: String = "Van"
)

@Serializable
data class Delivery(
    val id: String,
    val location: Location,
    val demand: Double,
    val timeWindowStart: Long = 0,
    val timeWindowEnd: Long = Long.MAX_VALUE,
    val priority: Int = 1
)

@Serializable
data class VRPSolution(
    val routes: List<VehicleRoute>,
    val totalDistance: Double,
    val totalTime: Double,
    val unservedDeliveries: List<Delivery> = emptyList()
)

@Serializable
data class VehicleRoute(
    val vehicle: Vehicle,
    val stops: List<Location>,
    val deliveries: List<Delivery>,
    val totalDistance: Double,
    val totalLoad: Double
)

// ============================================
// Navigation Models
// ============================================

data class NavigationWaypoint(
    val latitude: Double,
    val longitude: Double,
    val instruction: String,
    val distanceToNext: Double,
    val turnType: String,
    val streetName: String = ""
)

data class NavigationState(
    val isNavigating: Boolean = false,
    val currentRoute: Route? = null,
    val currentSegmentIndex: Int = 0,
    val currentLocation: Location? = null,
    val distanceToNextTurn: Double = 0.0,
    val nextInstruction: String = "",
    val isOffRoute: Boolean = false,
    val estimatedTimeRemaining: Double = 0.0,
    val distanceRemaining: Double = 0.0
)

// ============================================
// Route Performance / History
// ============================================

data class RoutePerformance(
    val date: Long,
    val routeId: String,
    val duration: Double,
    val distance: Double,
    val fuelConsumption: Double,
    val averageSpeed: Double,
    val stops: Int,
    val delaysMinutes: Double,
    val co2Emissions: Double
)

// ============================================
// Dashboard Stats
// ============================================

data class DashboardStats(
    val totalRoutesOptimized: Int = 0,
    val totalDistanceSaved: Double = 0.0,
    val currentTransportMode: TransportMode = TransportMode.STATIONARY,
    val activeVehicles: Int = 0,
    val networkNodes: Int = 0,
    val networkEdges: Int = 0,
    val avgCongestion: CongestionLevel = CongestionLevel.FREE_FLOW,
    val transitRoutes: Int = 0
)