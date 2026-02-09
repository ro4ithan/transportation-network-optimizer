package com.example.transportation_optimizer.network

import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object TomTomService {

    // ============================================
    // 🚦 Traffic Flow Data
    // ============================================

    suspend fun getTrafficFlow(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE,
        radius: Int = 5000
    ): List<TrafficDataPoint> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.TOMTOM_TRAFFIC}flowSegmentData/absolute/10/json" +
                "?key=${ApiConfig.TOMTOM_API_KEY}" +
                "&point=$lat,$lon" +
                "&unit=KMPH"

        try {
            val response = fetchJson(url)
            val flowData = response.getJSONObject("flowSegmentData")

            val speed = flowData.getDouble("currentSpeed")
            val freeFlow = flowData.getDouble("freeFlowSpeed")
            val confidence = flowData.getDouble("confidence")
            val roadClosure = flowData.optBoolean("roadClosure", false)

            val congestionRatio = if (freeFlow > 0) speed / freeFlow else 1.0

            listOf(
                TrafficDataPoint(
                    timestamp = System.currentTimeMillis(),
                    segmentId = "tomtom_${lat}_${lon}",
                    segmentName = flowData.optString("frc", "Road Segment"),
                    volume = (confidence * 1000).toInt(),
                    averageSpeed = speed,
                    density = if (speed > 0) 1000.0 / speed else 0.0,
                    congestionLevel = when {
                        roadClosure -> CongestionLevel.SEVERE
                        congestionRatio < 0.25 -> CongestionLevel.SEVERE
                        congestionRatio < 0.5 -> CongestionLevel.HEAVY
                        congestionRatio < 0.7 -> CongestionLevel.MODERATE
                        congestionRatio < 0.9 -> CongestionLevel.LIGHT
                        else -> CongestionLevel.FREE_FLOW
                    },
                    travelTime = if (speed > 0) 60.0 / speed * 5.0 else 999.0,
                    hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🚨 Traffic Incidents
    // ============================================

    suspend fun getTrafficIncidents(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE,
        radius: Double = 0.05
    ): List<Map<String, String>> = withContext(Dispatchers.IO) {
        val bbox = "${lon - radius},${lat - radius},${lon + radius},${lat + radius}"
        val url = "${ApiConfig.BaseUrls.TOMTOM_TRAFFIC}incidentDetails" +
                "?key=${ApiConfig.TOMTOM_API_KEY}" +
                "&bbox=$bbox" +
                "&fields={incidents{type,geometry{type,coordinates},properties{iconCategory,magnitudeOfDelay,events{description},from,to}}}"

        try {
            val response = fetchJson(url)
            val incidents = response.optJSONArray("incidents") ?: return@withContext emptyList()

            (0 until incidents.length()).map { i ->
                val incident = incidents.getJSONObject(i)
                val props = incident.getJSONObject("properties")
                val events = props.optJSONArray("events")
                val description = if (events != null && events.length() > 0) {
                    events.getJSONObject(0).optString("description", "Unknown incident")
                } else "Unknown incident"

                mapOf(
                    "type" to incident.optString("type", "UNKNOWN"),
                    "description" to description,
                    "from" to props.optString("from", ""),
                    "to" to props.optString("to", ""),
                    "delay" to props.optInt("magnitudeOfDelay", 0).toString(),
                    "severity" to props.optInt("iconCategory", 0).toString()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🗺️ Route Calculation
    // ============================================

    suspend fun calculateRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
        travelMode: String = "car"
    ): RouteResult? = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.TOMTOM_ROUTING}calculateRoute/" +
                "$startLat,$startLon:$endLat,$endLon/json" +
                "?key=${ApiConfig.TOMTOM_API_KEY}" +
                "&travelMode=$travelMode" +
                "&traffic=true" +
                "&routeRepresentation=polyline" +
                "&instructionsType=text"

        try {
            val response = fetchJson(url)
            val routes = response.getJSONArray("routes")
            if (routes.length() == 0) return@withContext null

            val route = routes.getJSONObject(0)
            val summary = route.getJSONObject("summary")
            val legs = route.getJSONArray("legs")

            val waypoints = mutableListOf<NavigationWaypoint>()

            for (l in 0 until legs.length()) {
                val leg = legs.getJSONObject(l)
                val points = leg.getJSONArray("points")
                val instructions = leg.optJSONArray("instructions")

                if (instructions != null) {
                    for (j in 0 until instructions.length()) {
                        val inst = instructions.getJSONObject(j)
                        val point = inst.getJSONObject("point")
                        waypoints.add(
                            NavigationWaypoint(
                                lat = point.getDouble("latitude"),
                                lon = point.getDouble("longitude"),
                                instruction = inst.optString("message", "Continue"),
                                distance = inst.optDouble("routeOffsetInMeters", 0.0) / 1000.0,
                                turnType = inst.optString("maneuver", "STRAIGHT"),
                                streetName = inst.optString("street", "")
                            )
                        )
                    }
                }
            }

            RouteResult(
                totalDistance = summary.getDouble("lengthInMeters") / 1000.0,
                totalTime = summary.getDouble("travelTimeInSeconds") / 60.0,
                trafficDelay = summary.optDouble("trafficDelayInSeconds", 0.0) / 60.0,
                waypoints = waypoints,
                departureTime = summary.optString("departureTime", ""),
                arrivalTime = summary.optString("arrivalTime", "")
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 🔍 Search / Geocode
    // ============================================

    suspend fun searchPlace(query: String): List<SearchResult> = withContext(Dispatchers.IO) {
        val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
        val url = "${ApiConfig.BaseUrls.TOMTOM_SEARCH}search/$encodedQuery.json" +
                "?key=${ApiConfig.TOMTOM_API_KEY}" +
                "&limit=5" +
                "&countrySet=${ApiConfig.DefaultLocation.COUNTRY}"

        try {
            val response = fetchJson(url)
            val results = response.getJSONArray("results")

            (0 until results.length()).map { i ->
                val result = results.getJSONObject(i)
                val address = result.getJSONObject("address")
                val position = result.getJSONObject("position")

                SearchResult(
                    name = address.optString("freeformAddress", "Unknown"),
                    latitude = position.getDouble("lat"),
                    longitude = position.getDouble("lon"),
                    category = result.optJSONObject("poi")?.optString("name", "") ?: "",
                    address = address.optString("freeformAddress", "")
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🛠️ HTTP Helper
    // ============================================

    private fun fetchJson(urlString: String): JSONObject {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = (ApiConfig.Limits.CONNECT_TIMEOUT_SECONDS * 1000).toInt()
        connection.readTimeout = (ApiConfig.Limits.REQUEST_TIMEOUT_SECONDS * 1000).toInt()
        connection.setRequestProperty("Accept", "application/json")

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