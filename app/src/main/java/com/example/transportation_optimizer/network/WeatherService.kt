package com.example.transportation_optimizer.network

import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object WeatherService {

    // ============================================
    // 🌤️ Current Weather
    // ============================================

    suspend fun getCurrentWeather(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE
    ): WeatherCondition? = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.OPENWEATHER}weather" +
                "?lat=$lat&lon=$lon" +
                "&appid=${ApiConfig.OPENWEATHER_API_KEY}" +
                "&units=metric"

        try {
            val response = fetchJson(url)
            val main = response.getJSONObject("main")
            val wind = response.getJSONObject("wind")
            val weather = response.getJSONArray("weather").getJSONObject(0)
            val visibility = response.optDouble("visibility", 10000.0) / 1000.0

            val weatherId = weather.getInt("id")
            val weatherType = mapWeatherType(weatherId)
            val precipitation = response.optJSONObject("rain")?.optDouble("1h", 0.0)
                ?: response.optJSONObject("snow")?.optDouble("1h", 0.0)
                ?: 0.0

            WeatherCondition(
                timestamp = System.currentTimeMillis(),
                temperature = main.getDouble("temp"),
                humidity = main.getDouble("humidity"),
                windSpeed = wind.getDouble("speed") * 3.6, // m/s to km/h
                visibility = visibility,
                precipitation = precipitation,
                condition = weatherType,
                roadSurfaceCondition = mapRoadCondition(weatherType, main.getDouble("temp"))
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 📅 5-Day Forecast (3-hour intervals)
    // ============================================

    suspend fun getForecast(
        lat: Double = ApiConfig.DefaultLocation.LATITUDE,
        lon: Double = ApiConfig.DefaultLocation.LONGITUDE
    ): List<WeatherCondition> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.OPENWEATHER}forecast" +
                "?lat=$lat&lon=$lon" +
                "&appid=${ApiConfig.OPENWEATHER_API_KEY}" +
                "&units=metric"

        try {
            val response = fetchJson(url)
            val list = response.getJSONArray("list")

            (0 until list.length()).map { i ->
                val item = list.getJSONObject(i)
                val main = item.getJSONObject("main")
                val wind = item.getJSONObject("wind")
                val weather = item.getJSONArray("weather").getJSONObject(0)
                val visibility = item.optDouble("visibility", 10000.0) / 1000.0

                val weatherId = weather.getInt("id")
                val weatherType = mapWeatherType(weatherId)
                val precipitation = item.optJSONObject("rain")?.optDouble("3h", 0.0)
                    ?: item.optJSONObject("snow")?.optDouble("3h", 0.0)
                    ?: 0.0

                WeatherCondition(
                    timestamp = item.getLong("dt") * 1000L,
                    temperature = main.getDouble("temp"),
                    humidity = main.getDouble("humidity"),
                    windSpeed = wind.getDouble("speed") * 3.6,
                    visibility = visibility,
                    precipitation = precipitation,
                    condition = weatherType,
                    roadSurfaceCondition = mapRoadCondition(weatherType, main.getDouble("temp"))
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🌡️ Weather Impact on Traffic Score
    // ============================================

    fun calculateWeatherImpact(weather: WeatherCondition): Double {
        var impact = 1.0

        impact *= when {
            weather.temperature < -10 -> 0.6
            weather.temperature < 0 -> 0.75
            weather.temperature > 40 -> 0.85
            else -> 1.0
        }

        impact *= when (weather.condition) {
            WeatherType.CLEAR -> 1.0
            WeatherType.CLOUDY -> 0.95
            WeatherType.DRIZZLE -> 0.85
            WeatherType.RAIN -> 0.7
            WeatherType.HEAVY_RAIN -> 0.4
            WeatherType.SNOW -> 0.35
            WeatherType.SLEET -> 0.4
            WeatherType.FOG -> 0.5
            WeatherType.WIND -> 0.6
            WeatherType.HAIL -> 0.25
            WeatherType.SNOWY -> 0.35
            WeatherType.STORM -> 0.2
        }

        impact *= when {
            weather.windSpeed > 80 -> 0.3
            weather.windSpeed > 50 -> 0.6
            weather.windSpeed > 30 -> 0.8
            else -> 1.0
        }

        impact *= when {
            weather.visibility < 0.5 -> 0.3
            weather.visibility < 1.0 -> 0.5
            weather.visibility < 3.0 -> 0.7
            weather.visibility < 5.0 -> 0.85
            else -> 1.0
        }

        impact *= when (weather.roadSurfaceCondition) {
            RoadCondition.DRY -> 1.0
            RoadCondition.WET -> 0.8
            RoadCondition.ICY -> 0.3
            RoadCondition.FLOODED -> 0.1
            RoadCondition.SNOW_COVERED -> 0.35
            RoadCondition.SNOWY -> 0.4
        }

        return impact.coerceIn(0.0, 1.0)
    }

    // ============================================
    // 🗺️ Map OpenWeatherMap codes to our types
    // ============================================

    private fun mapWeatherType(weatherId: Int): WeatherType {
        return when (weatherId) {
            in 200..232 -> WeatherType.STORM
            in 300..311 -> WeatherType.DRIZZLE
            in 312..321 -> WeatherType.DRIZZLE
            in 500..501 -> WeatherType.RAIN
            502, 503, 504 -> WeatherType.HEAVY_RAIN
            511 -> WeatherType.SLEET
            in 520..531 -> WeatherType.HEAVY_RAIN
            in 600..601 -> WeatherType.SNOW
            602 -> WeatherType.SNOW
            611, 612, 613 -> WeatherType.SLEET
            in 615..622 -> WeatherType.SNOW
            in 701..741 -> WeatherType.FOG
            751, 761, 762 -> WeatherType.WIND
            771 -> WeatherType.WIND
            781 -> WeatherType.STORM
            800 -> WeatherType.CLEAR
            in 801..804 -> WeatherType.CLOUDY
            else -> WeatherType.CLEAR
        }
    }

    private fun mapRoadCondition(weather: WeatherType, temp: Double): RoadCondition {
        return when {
            weather == WeatherType.SNOW && temp < 0 -> RoadCondition.ICY
            weather == WeatherType.SNOW -> RoadCondition.SNOW_COVERED
            weather == WeatherType.SLEET && temp < 0 -> RoadCondition.ICY
            weather == WeatherType.SLEET -> RoadCondition.SNOWY
            weather == WeatherType.HAIL -> RoadCondition.WET
            weather == WeatherType.STORM -> RoadCondition.FLOODED
            weather == WeatherType.HEAVY_RAIN -> RoadCondition.WET
            weather == WeatherType.RAIN -> RoadCondition.WET
            weather == WeatherType.DRIZZLE -> RoadCondition.WET
            weather == WeatherType.FOG && temp < 2 -> RoadCondition.ICY
            weather == WeatherType.WIND -> RoadCondition.DRY
            else -> RoadCondition.DRY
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