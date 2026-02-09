package com.example.transportation_optimizer.network

import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object NominatimService {

    // ============================================
    // 🔍 Search Place by Name (Geocoding)
    // ============================================

    suspend fun searchPlace(
        query: String,
        limit: Int = 5
    ): List<GeocodingResult> = withContext(Dispatchers.IO) {
        val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
        val url = "${ApiConfig.BaseUrls.NOMINATIM}search" +
                "?q=$encodedQuery&format=json&limit=$limit&addressdetails=1"

        try {
            val response = fetchJsonArray(url)

            (0 until response.length()).map { i ->
                val place = response.getJSONObject(i)
                val address = place.optJSONObject("address")

                GeocodingResult(
                    name = place.optString("display_name", "Unknown"),
                    latitude = place.getDouble("lat"),
                    longitude = place.getDouble("lon"),
                    type = place.optString("type", ""),
                    category = place.optString("class", ""),
                    city = address?.optString("city", "")
                        ?: address?.optString("town", "")
                        ?: address?.optString("village", "") ?: "",
                    state = address?.optString("state", "") ?: "",
                    country = address?.optString("country", "") ?: "",
                    postcode = address?.optString("postcode", "") ?: ""
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 📍 Reverse Geocoding (Lat/Lon → Address)
    // ============================================

    suspend fun reverseGeocode(
        lat: Double,
        lon: Double
    ): GeocodingResult? = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.NOMINATIM}reverse" +
                "?lat=$lat&lon=$lon&format=json&addressdetails=1"

        try {
            val place = fetchJsonObject(url)
            val address = place.optJSONObject("address")

            GeocodingResult(
                name = place.optString("display_name", "Unknown"),
                latitude = lat,
                longitude = lon,
                type = place.optString("type", ""),
                category = place.optString("class", ""),
                city = address?.optString("city", "")
                    ?: address?.optString("town", "")
                    ?: address?.optString("village", "") ?: "",
                state = address?.optString("state", "") ?: "",
                country = address?.optString("country", "") ?: "",
                postcode = address?.optString("postcode", "") ?: ""
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 🏢 Search Nearby Places by Type
    // ============================================

    suspend fun searchNearby(
        lat: Double,
        lon: Double,
        type: String, // e.g., "restaurant", "hospital", "school"
        radius: Double = 0.01 // ~1km in degrees
    ): List<GeocodingResult> = withContext(Dispatchers.IO) {
        val bbox = "${lon - radius},${lat - radius},${lon + radius},${lat + radius}"
        val encodedType = java.net.URLEncoder.encode(type, "UTF-8")
        val url = "${ApiConfig.BaseUrls.NOMINATIM}search" +
                "?q=$encodedType&format=json&limit=20&addressdetails=1" +
                "&viewbox=$bbox&bounded=1"

        try {
            val response = fetchJsonArray(url)

            (0 until response.length()).map { i ->
                val place = response.getJSONObject(i)
                val address = place.optJSONObject("address")

                GeocodingResult(
                    name = place.optString("display_name", "Unknown"),
                    latitude = place.getDouble("lat"),
                    longitude = place.getDouble("lon"),
                    type = place.optString("type", ""),
                    category = place.optString("class", ""),
                    city = address?.optString("city", "")
                        ?: address?.optString("town", "")
                        ?: address?.optString("village", "") ?: "",
                    state = address?.optString("state", "") ?: "",
                    country = address?.optString("country", "") ?: "",
                    postcode = address?.optString("postcode", "") ?: ""
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 📏 Calculate Distance Between Two Points
    // ============================================

    fun calculateDistance(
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

    // ============================================
    // 🛠️ HTTP Helpers
    // ============================================

    private fun fetchJsonArray(urlString: String): JSONArray {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = (ApiConfig.Limits.CONNECT_TIMEOUT_SECONDS * 1000).toInt()
        connection.readTimeout = (ApiConfig.Limits.REQUEST_TIMEOUT_SECONDS * 1000).toInt()
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "TransportOptimizer/1.0 (Android)")

        return try {
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = connection.inputStream.bufferedReader().readText()
                JSONArray(responseText)
            } else {
                val errorText = connection.errorStream?.bufferedReader()?.readText() ?: "Unknown error"
                throw Exception("HTTP $responseCode: $errorText")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchJsonObject(urlString: String): JSONObject {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = (ApiConfig.Limits.CONNECT_TIMEOUT_SECONDS * 1000).toInt()
        connection.readTimeout = (ApiConfig.Limits.REQUEST_TIMEOUT_SECONDS * 1000).toInt()
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "TransportOptimizer/1.0 (Android)")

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

// ============================================
// 📦 Geocoding Data Model
// ============================================

data class GeocodingResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val type: String = "",
    val category: String = "",
    val city: String = "",
    val state: String = "",
    val country: String = "",
    val postcode: String = ""
)