package com.example.transportation_optimizer.network

import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object TransitlandService {

    // ============================================
    // 🚏 Get Nearby Transit Stops
    // ============================================

    suspend fun getNearbyStops(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE,
        radius: Int = 2000 // meters
    ): List<GTFSStop> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.TRANSITLAND}rest/stops" +
                "?lat=$lat&lon=$lon&radius=$radius&limit=50"

        try {
            val response = fetchJson(url)
            val stops = response.getJSONArray("stops")

            (0 until stops.length()).map { i ->
                val stop = stops.getJSONObject(i)
                val geometry = stop.getJSONObject("geometry")
                val coords = geometry.getJSONArray("coordinates")

                GTFSStop(
                    stopId = stop.optString("stop_id", "stop_$i"),
                    stopName = stop.optString("stop_name", "Stop $i"),
                    latitude = coords.getDouble(1),
                    longitude = coords.getDouble(0),
                    locationType = stop.optInt("location_type", 0)
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🚌 Get Transit Routes
    // ============================================

    suspend fun getRoutes(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE,
        radius: Int = 5000
    ): List<GTFSRoute> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.TRANSITLAND}rest/routes" +
                "?lat=$lat&lon=$lon&radius=$radius&limit=50"

        try {
            val response = fetchJson(url)
            val routes = response.getJSONArray("routes")

            (0 until routes.length()).map { i ->
                val route = routes.getJSONObject(i)

                GTFSRoute(
                    routeId = route.optString("route_id", "route_$i"),
                    routeShortName = route.optString("route_short_name", "$i"),
                    routeLongName = route.optString("route_long_name", "Route $i"),
                    routeType = route.optInt("route_type", 3),
                    routeColor = route.optString("route_color", "4444FF")
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🕐 Get Stop Departures (Schedule)
    // ============================================

    suspend fun getStopDepartures(
        stopId: String
    ): List<GTFSStopTime> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.TRANSITLAND}rest/stops/$stopId/departures"

        try {
            val response = fetchJson(url)
            val departures = response.getJSONArray("departures")

            (0 until departures.length()).map { i ->
                val dep = departures.getJSONObject(i)

                GTFSStopTime(
                    tripId = dep.optString("trip_id", "trip_$i"),
                    arrivalTime = dep.optString("arrival_time", "00:00:00"),
                    departureTime = dep.optString("departure_time", "00:00:00"),
                    stopId = stopId,
                    stopSequence = dep.optInt("stop_sequence", i + 1)
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🔍 Search Operators (Transit Agencies)
    // ============================================

    suspend fun getOperators(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE,
        radius: Int = 10000
    ): List<Map<String, String>> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.TRANSITLAND}rest/operators" +
                "?lat=$lat&lon=$lon&radius=$radius&limit=20"

        try {
            val response = fetchJson(url)
            val operators = response.getJSONArray("operators")

            (0 until operators.length()).map { i ->
                val op = operators.getJSONObject(i)
                mapOf(
                    "id" to op.optString("onestop_id", ""),
                    "name" to op.optString("name", "Unknown"),
                    "shortName" to op.optString("short_name", ""),
                    "website" to op.optString("website", ""),
                    "feedCount" to op.optInt("feeds_count", 0).toString()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🚊 Get Route Type Label
    // ============================================

    fun getRouteTypeLabel(routeType: Int): String {
        return when (routeType) {
            0 -> "🚊 Tram/Light Rail"
            1 -> "🚇 Subway/Metro"
            2 -> "🚂 Rail"
            3 -> "🚌 Bus"
            4 -> "⛴️ Ferry"
            5 -> "🚋 Cable Tram"
            6 -> "🚡 Aerial Lift"
            7 -> "🚞 Funicular"
            11 -> "🚎 Trolleybus"
            12 -> "🚝 Monorail"
            else -> "🚍 Transit"
        }
    }

    // ============================================
    // 📊 Analyze Transit Coverage
    // ============================================

    suspend fun analyzeTransitCoverage(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE
    ): Map<String, Any> {
        val stops = getNearbyStops(lat, lon, 3000)
        val routes = getRoutes(lat, lon, 5000)

        val routesByType = routes.groupBy { it.routeType }
        val busCount = routesByType[3]?.size ?: 0
        val tramCount = routesByType[0]?.size ?: 0
        val trolleyCount = routesByType[11]?.size ?: 0
        val subwayCount = routesByType[1]?.size ?: 0
        val railCount = routesByType[2]?.size ?: 0

        val coverageScore = when {
            stops.size > 40 && routes.size > 15 -> "Excellent"
            stops.size > 20 && routes.size > 8 -> "Good"
            stops.size > 10 && routes.size > 4 -> "Moderate"
            stops.size > 3 -> "Limited"
            else -> "Poor"
        }

        return mapOf(
            "totalStops" to stops.size,
            "totalRoutes" to routes.size,
            "busRoutes" to busCount,
            "tramRoutes" to tramCount,
            "trolleyRoutes" to trolleyCount,
            "subwayRoutes" to subwayCount,
            "railRoutes" to railCount,
            "coverageScore" to coverageScore,
            "stops" to stops,
            "routes" to routes
        )
    }

    // ============================================
    // 🛠️ HTTP Helper
    // ============================================

    private fun fetchJson(urlString: String): JSONObject {
        val separator = if (urlString.contains("?")) "&" else "?"
        val authenticatedUrl = "${urlString}${separator}apikey=${ApiConfig.TRANSITLAND_API_KEY}"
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