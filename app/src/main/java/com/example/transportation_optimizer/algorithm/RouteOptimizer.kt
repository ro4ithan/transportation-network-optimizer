package com.example.transportation_optimizer.algorithm

import com.example.transportation_optimizer.model.*
import kotlin.math.*

/**
 * Native Kotlin implementation of TSP and VRP optimization algorithms.
 * No external libraries needed — all implemented from scratch.
 */
class RouteOptimizer {

    // ============================================
    // Distance Calculation (Haversine Formula)
    // ============================================

    fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }

    fun buildDistanceMatrix(locations: List<Location>): Array<DoubleArray> {
        val n = locations.size
        val matrix = Array(n) { DoubleArray(n) }
        for (i in 0 until n) {
            for (j in 0 until n) {
                matrix[i][j] = if (i == j) 0.0
                else haversineDistance(
                    locations[i].latitude, locations[i].longitude,
                    locations[j].latitude, locations[j].longitude
                )
            }
        }
        return matrix
    }

    // ============================================
    // TSP: Nearest Neighbor Heuristic
    // ============================================

    fun solveTSPNearestNeighbor(locations: List<Location>): Pair<List<Location>, Double> {
        if (locations.size <= 2) return Pair(locations, 0.0)

        val distMatrix = buildDistanceMatrix(locations)
        val n = locations.size
        val visited = BooleanArray(n)
        val tour = mutableListOf<Int>()

        // Start from first location
        var current = 0
        visited[current] = true
        tour.add(current)

        repeat(n - 1) {
            var nearest = -1
            var nearestDist = Double.MAX_VALUE
            for (j in 0 until n) {
                if (!visited[j] && distMatrix[current][j] < nearestDist) {
                    nearest = j
                    nearestDist = distMatrix[current][j]
                }
            }
            if (nearest != -1) {
                visited[nearest] = true
                tour.add(nearest)
                current = nearest
            }
        }

        // Apply 2-opt improvement
        val improvedTour = apply2Opt(tour, distMatrix)

        val totalDist = calculateTourDistance(improvedTour, distMatrix)
        val orderedLocations = improvedTour.map { locations[it] }
        return Pair(orderedLocations, totalDist)
    }

    // ============================================
    // TSP: 2-Opt Local Search Improvement
    // ============================================

    private fun apply2Opt(tour: MutableList<Int>, distMatrix: Array<DoubleArray>): MutableList<Int> {
        val n = tour.size
        var improved = true
        var iterations = 0
        val maxIterations = 1000

        while (improved && iterations < maxIterations) {
            improved = false
            iterations++
            for (i in 0 until n - 1) {
                for (j in i + 2 until n) {
                    val d1 = distMatrix[tour[i]][tour[i + 1]] +
                            distMatrix[tour[j]][tour[(j + 1) % n]]
                    val d2 = distMatrix[tour[i]][tour[j]] +
                            distMatrix[tour[i + 1]][tour[(j + 1) % n]]
                    if (d2 < d1 - 1e-10) {
                        // Reverse the segment between i+1 and j
                        var left = i + 1
                        var right = j
                        while (left < right) {
                            val temp = tour[left]
                            tour[left] = tour[right]
                            tour[right] = temp
                            left++
                            right--
                        }
                        improved = true
                    }
                }
            }
        }
        return tour
    }

    private fun calculateTourDistance(tour: List<Int>, distMatrix: Array<DoubleArray>): Double {
        var total = 0.0
        for (i in 0 until tour.size - 1) {
            total += distMatrix[tour[i]][tour[i + 1]]
        }
        // Add return to start
        total += distMatrix[tour.last()][tour.first()]
        return total
    }

    // ============================================
    // VRP: Clarke-Wright Savings Algorithm
    // ============================================

    fun solveVRP(
        vehicles: List<Vehicle>,
        deliveries: List<Delivery>,
        depot: Location
    ): VRPSolution {
        if (deliveries.isEmpty()) return VRPSolution(emptyList(), 0.0, 0.0)

        val allLocations = listOf(depot) + deliveries.map { it.location }
        val distMatrix = buildDistanceMatrix(allLocations)

        // Calculate savings: s(i,j) = d(0,i) + d(0,j) - d(i,j)
        data class Saving(val i: Int, val j: Int, val value: Double)

        val savings = mutableListOf<Saving>()
        for (i in 1..deliveries.size) {
            for (j in i + 1..deliveries.size) {
                val s = distMatrix[0][i] + distMatrix[0][j] - distMatrix[i][j]
                savings.add(Saving(i, j, s))
            }
        }
        savings.sortByDescending { it.value }

        // Initialize: each delivery in its own route
        val routes = deliveries.indices.map { mutableListOf(it + 1) }.toMutableList()
        val routeOf = IntArray(deliveries.size + 1) { if (it > 0) it - 1 else -1 }

        for (saving in savings) {
            val routeI = routeOf[saving.i]
            val routeJ = routeOf[saving.j]

            if (routeI == routeJ || routeI == -1 || routeJ == -1) continue
            if (routeI >= routes.size || routeJ >= routes.size) continue

            val rI = routes[routeI]
            val rJ = routes[routeJ]

            // Check if i is at end of its route and j is at start of its route (or vice versa)
            val iAtEnd = rI.lastOrNull() == saving.i
            val jAtStart = rJ.firstOrNull() == saving.j

            if (!iAtEnd && rI.firstOrNull() != saving.i) continue
            if (!jAtStart && rJ.lastOrNull() != saving.j) continue

            // Check capacity
            val combinedDemand = rI.sumOf { deliveries[it - 1].demand } +
                    rJ.sumOf { deliveries[it - 1].demand }

            val vehicleCapacity = vehicles.firstOrNull()?.capacity ?: Double.MAX_VALUE
            if (combinedDemand > vehicleCapacity) continue

            // Merge routes
            val merged = if (iAtEnd && jAtStart) {
                (rI + rJ).toMutableList()
            } else if (rI.firstOrNull() == saving.i && rJ.lastOrNull() == saving.j) {
                (rJ + rI).toMutableList()
            } else if (iAtEnd && rJ.lastOrNull() == saving.j) {
                (rI + rJ.reversed()).toMutableList()
            } else {
                (rI.reversed() + rJ).toMutableList()
            }

            val newRouteIdx = routeI
            routes[newRouteIdx] = merged
            for (node in merged) {
                routeOf[node] = newRouteIdx
            }
            // Mark old route as empty
            if (routeJ < routes.size) {
                routes[routeJ] = mutableListOf()
            }
        }

        // Build solution
        val vehicleRoutes = mutableListOf<VehicleRoute>()
        var vehicleIdx = 0
        var totalDist = 0.0

        for (route in routes.filter { it.isNotEmpty() }) {
            val vehicle = if (vehicleIdx < vehicles.size) vehicles[vehicleIdx]
            else vehicles.last()

            val stops = listOf(depot) + route.map { allLocations[it] } + listOf(depot)
            var routeDist = 0.0
            for (i in 0 until stops.size - 1) {
                routeDist += haversineDistance(
                    stops[i].latitude, stops[i].longitude,
                    stops[i + 1].latitude, stops[i + 1].longitude
                )
            }

            val routeDeliveries = route.map { deliveries[it - 1] }
            val totalLoad = routeDeliveries.sumOf { it.demand }

            vehicleRoutes.add(
                VehicleRoute(
                    vehicle = vehicle,
                    stops = stops,
                    deliveries = routeDeliveries,
                    totalDistance = routeDist,
                    totalLoad = totalLoad
                )
            )
            totalDist += routeDist
            vehicleIdx++
        }

        return VRPSolution(
            routes = vehicleRoutes,
            totalDistance = totalDist,
            totalTime = totalDist / 40.0 * 60.0 // Estimate: 40 km/h avg speed
        )
    }

    // ============================================
    // Generate Route Segments with Instructions
    // ============================================

    fun generateRouteWithInstructions(locations: List<Location>): Route {
        val segments = mutableListOf<RouteSegment>()
        var totalDist = 0.0

        for (i in 0 until locations.size - 1) {
            val from = locations[i]
            val to = locations[i + 1]
            val dist = haversineDistance(from.latitude, from.longitude, to.latitude, to.longitude)
            val bearing = calculateBearing(from.latitude, from.longitude, to.latitude, to.longitude)
            val instruction = generateInstruction(
                from, to, dist, bearing,
                if (i > 0) calculateBearing(
                    locations[i - 1].latitude, locations[i - 1].longitude,
                    from.latitude, from.longitude
                ) else bearing
            )

            segments.add(
                RouteSegment(
                    from = from,
                    to = to,
                    distance = dist,
                    duration = dist / 40.0 * 60.0,
                    instruction = instruction,
                    bearing = bearing
                )
            )
            totalDist += dist
        }

        return Route(
            id = "route_${System.currentTimeMillis()}",
            name = "Optimized Route",
            locations = locations,
            totalDistance = totalDist,
            totalTime = totalDist / 40.0 * 60.0,
            segments = segments
        )
    }

    fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(Math.toRadians(lat2))
        val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
                sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    private fun generateInstruction(
        from: Location, to: Location, distance: Double,
        bearing: Double, previousBearing: Double
    ): String {
        val turn = ((bearing - previousBearing + 360) % 360)
        val distStr = if (distance < 1) "${(distance * 1000).toInt()} meters"
        else "%.1f kilometers".format(distance)

        val direction = when {
            turn < 30 || turn > 330 -> "Continue straight"
            turn in 30.0..60.0 -> "Turn slightly right"
            turn in 60.0..120.0 -> "Turn right"
            turn in 120.0..150.0 -> "Turn sharply right"
            turn in 150.0..210.0 -> "Make a U-turn"
            turn in 210.0..240.0 -> "Turn sharply left"
            turn in 240.0..300.0 -> "Turn left"
            turn in 300.0..330.0 -> "Turn slightly left"
            else -> "Continue"
        }

        return "$direction toward ${to.name} for $distStr"
    }
}