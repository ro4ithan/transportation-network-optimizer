package com.example.transportation_optimizer.network

import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object OSRMService {

    // ============================================
    // 🗺️ Route Between Two Points
    // ============================================

    suspend fun getRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
        profile: String = "driving" // driving, walking, cycling
    ): RouteResult? = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.OSRM}route/v1/$profile/" +
                "$startLon,$startLat;$endLon,$endLat" +
                "?overview=full&steps=true&geometries=geojson"

        try {
            val response = fetchJson(url)
            if (response.getString("code") != "Ok") return@withContext null

            val route = response.getJSONArray("routes").getJSONObject(0)
            val distance = route.getDouble("distance") / 1000.0 // meters to km
            val duration = route.getDouble("duration") / 60.0   // seconds to minutes

            val waypoints = mutableListOf<NavigationWaypoint>()
            val legs = route.getJSONArray("legs")

            for (l in 0 until legs.length()) {
                val steps = legs.getJSONObject(l).getJSONArray("steps")
                for (s in 0 until steps.length()) {
                    val step = steps.getJSONObject(s)
                    val maneuver = step.getJSONObject("maneuver")
                    val location = maneuver.getJSONArray("location")

                    waypoints.add(
                        NavigationWaypoint(
                            lat = location.getDouble(1),
                            lon = location.getDouble(0),
                            instruction = buildInstruction(
                                maneuver.optString("type", ""),
                                maneuver.optString("modifier", ""),
                                step.optString("name", "")
                            ),
                            distance = step.getDouble("distance") / 1000.0,
                            turnType = maneuver.optString("type", "STRAIGHT"),
                            streetName = step.optString("name", "")
                        )
                    )
                }
            }

            RouteResult(
                totalDistance = distance,
                totalTime = duration,
                waypoints = waypoints
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 📊 Distance Matrix (for TSP/VRP)
    // ============================================

    suspend fun getDistanceMatrix(
        locations: List<Location>,
        profile: String = "driving"
    ): Array<DoubleArray>? = withContext(Dispatchers.IO) {
        if (locations.size < 2) return@withContext null

        val coordinates = locations.joinToString(";") { "${it.longitude},${it.latitude}" }
        val url = "${ApiConfig.BaseUrls.OSRM}table/v1/$profile/$coordinates" +
                "?annotations=distance,duration"

        try {
            val response = fetchJson(url)
            if (response.getString("code") != "Ok") return@withContext null

            val distances = response.getJSONArray("distances")
            val n = locations.size
            val matrix = Array(n) { DoubleArray(n) }

            for (i in 0 until n) {
                val row = distances.getJSONArray(i)
                for (j in 0 until n) {
                    matrix[i][j] = row.getDouble(j) / 1000.0 // meters to km
                }
            }

            matrix
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // ⏱️ Duration Matrix
    // ============================================

    suspend fun getDurationMatrix(
        locations: List<Location>,
        profile: String = "driving"
    ): Array<DoubleArray>? = withContext(Dispatchers.IO) {
        if (locations.size < 2) return@withContext null

        val coordinates = locations.joinToString(";") { "${it.longitude},${it.latitude}" }
        val url = "${ApiConfig.BaseUrls.OSRM}table/v1/$profile/$coordinates" +
                "?annotations=duration"

        try {
            val response = fetchJson(url)
            if (response.getString("code") != "Ok") return@withContext null

            val durations = response.getJSONArray("durations")
            val n = locations.size
            val matrix = Array(n) { DoubleArray(n) }

            for (i in 0 until n) {
                val row = durations.getJSONArray(i)
                for (j in 0 until n) {
                    matrix[i][j] = row.getDouble(j) / 60.0 // seconds to minutes
                }
            }

            matrix
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 🚗 Multi-Stop Route (Optimized Order)
    // ============================================

    suspend fun getOptimizedTrip(
        locations: List<Location>,
        profile: String = "driving",
        roundTrip: Boolean = true
    ): RouteResult? = withContext(Dispatchers.IO) {
        if (locations.size < 2) return@withContext null

        val coordinates = locations.joinToString(";") { "${it.longitude},${it.latitude}" }
        val url = "${ApiConfig.BaseUrls.OSRM}trip/v1/$profile/$coordinates" +
                "?overview=full&steps=true&geometries=geojson" +
                "&roundtrip=$roundTrip" +
                "&source=first"

        try {
            val response = fetchJson(url)
            if (response.getString("code") != "Ok") return@withContext null

            val trips = response.getJSONArray("trips")
            if (trips.length() == 0) return@withContext null

            val trip = trips.getJSONObject(0)
            val distance = trip.getDouble("distance") / 1000.0
            val duration = trip.getDouble("duration") / 60.0

            val waypoints = mutableListOf<NavigationWaypoint>()
            val legs = trip.getJSONArray("legs")

            for (l in 0 until legs.length()) {
                val steps = legs.getJSONObject(l).getJSONArray("steps")
                for (s in 0 until steps.length()) {
                    val step = steps.getJSONObject(s)
                    val maneuver = step.getJSONObject("maneuver")
                    val location = maneuver.getJSONArray("location")

                    waypoints.add(
                        NavigationWaypoint(
                            lat = location.getDouble(1),
                            lon = location.getDouble(0),
                            instruction = buildInstruction(
                                maneuver.optString("type", ""),
                                maneuver.optString("modifier", ""),
                                step.optString("name", "")
                            ),
                            distance = step.getDouble("distance") / 1000.0,
                            turnType = maneuver.optString("type", "STRAIGHT"),
                            streetName = step.optString("name", "")
                        )
                    )
                }
            }

            // Get optimized order
            val waypointOrder = response.getJSONArray("waypoints")
            val optimizedOrder = (0 until waypointOrder.length()).map { i ->
                waypointOrder.getJSONObject(i).getInt("waypoint_index")
            }

            RouteResult(
                totalDistance = distance,
                totalTime = duration,
                waypoints = waypoints
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 📍 Nearest Road Point
    // ============================================

    suspend fun getNearestRoad(
        lat: Double,
        lon: Double
    ): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.OSRM}nearest/v1/driving/$lon,$lat?number=1"

        try {
            val response = fetchJson(url)
            if (response.getString("code") != "Ok") return@withContext null

            val waypoint = response.getJSONArray("waypoints").getJSONObject(0)
            val location = waypoint.getJSONArray("location")

            Pair(location.getDouble(1), location.getDouble(0)) // lat, lon
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 🛠️ Helpers
    // ============================================

    private fun buildInstruction(type: String, modifier: String, street: String): String {
        val streetPart = if (street.isNotEmpty()) " onto $street" else ""
        return when (type) {
            "depart" -> "Start$streetPart"
            "arrive" -> "Arrive at destination$streetPart"
            "turn" -> "${modifier.replaceFirstChar { it.uppercase() }} turn$streetPart"
            "continue" -> "Continue$streetPart"
            "merge" -> "Merge$streetPart"
            "fork" -> "Take the ${modifier}$streetPart"
            "roundabout" -> "Enter roundabout, exit$streetPart"
            "rotary" -> "Enter rotary, exit$streetPart"
            "end of road" -> "At end of road, turn ${modifier}$streetPart"
            "new name" -> "Continue$streetPart"
            "ramp" -> "Take ramp$streetPart"
            else -> "Continue$streetPart"
        }
    }

    private fun fetchJson(urlString: String): JSONObject {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = (ApiConfig.Limits.CONNECT_TIMEOUT_SECONDS * 1000).toInt()
        connection.readTimeout = (ApiConfig.Limits.REQUEST_TIMEOUT_SECONDS * 1000).toInt()
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "TransportOptimizer/1.0")

        return try {
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = connection.inputStream.bufferedReader().readText()
                JSONObject(responseText)
            } else {
                val errorText = connection.errorStream?.bufferedReader()?.readText() ?: "Unknown error"
                throw Exception("HTTP $responseCode: $errorText")
            }
        } finally {
            connection.disconnect()
        }
    }
}