package com.example.transportation_optimizer.repository

import com.example.transportation_optimizer.model.*
import com.example.transportation_optimizer.network.*

object TransportRepository {

    // ============================================
    // 🚦 Traffic
    // ============================================

    suspend fun getTrafficFlow(lat: Double, lon: Double): List<TrafficDataPoint> {
        return TomTomService.getTrafficFlow(lat, lon)
    }

    suspend fun getTrafficIncidents(lat: Double, lon: Double): List<Map<String, String>> {
        return TomTomService.getTrafficIncidents(lat, lon)
    }

    // ============================================
    // 🗺️ Routing
    // ============================================

    suspend fun getRoute(
        startLat: Double, startLon: Double,
        endLat: Double, endLon: Double,
        useOSRM: Boolean = true
    ): RouteResult? {
        return if (useOSRM) {
            OSRMService.getRoute(startLat, startLon, endLat, endLon)
        } else {
            TomTomService.calculateRoute(startLat, startLon, endLat, endLon)
        }
    }

    suspend fun getOptimizedTrip(locations: List<Location>): RouteResult? {
        return OSRMService.getOptimizedTrip(locations)
    }

    suspend fun getDistanceMatrix(locations: List<Location>): Array<DoubleArray>? {
        return OSRMService.getDistanceMatrix(locations)
    }

    suspend fun getDurationMatrix(locations: List<Location>): Array<DoubleArray>? {
        return OSRMService.getDurationMatrix(locations)
    }

    // ============================================
    // 🌤️ Weather
    // ============================================

    suspend fun getCurrentWeather(lat: Double, lon: Double): WeatherCondition? {
        return WeatherService.getCurrentWeather(lat, lon)
    }

    suspend fun getWeatherForecast(lat: Double, lon: Double): List<WeatherCondition> {
        return WeatherService.getForecast(lat, lon)
    }

    fun getWeatherImpact(weather: WeatherCondition): Double {
        return WeatherService.calculateWeatherImpact(weather)
    }

    // ============================================
    // 🚌 Transit
    // ============================================

    suspend fun getNearbyStops(lat: Double, lon: Double): List<GTFSStop> {
        return TransitlandService.getNearbyStops(lat, lon)
    }

    suspend fun getTransitRoutes(lat: Double, lon: Double): List<GTFSRoute> {
        return TransitlandService.getRoutes(lat, lon)
    }

    suspend fun getStopDepartures(stopId: String): List<GTFSStopTime> {
        return TransitlandService.getStopDepartures(stopId)
    }

    suspend fun getTransitCoverage(lat: Double, lon: Double): Map<String, Any> {
        return TransitlandService.analyzeTransitCoverage(lat, lon)
    }

    fun getRouteTypeLabel(type: Int): String {
        return TransitlandService.getRouteTypeLabel(type)
    }

    // ============================================
    // 📱 Sentiment
    // ============================================

    suspend fun getTrafficSentiment(city: String): List<RedditPost> {
        return SentimentService.getTrafficPosts(city)
    }

    suspend fun getSubredditPosts(subreddit: String): List<RedditPost> {
        return SentimentService.getSubredditPosts(subreddit)
    }

    fun aggregateSentiment(posts: List<RedditPost>): Map<String, Any> {
        return SentimentService.aggregateSentiment(posts)
    }

    // ============================================
    // 🏙️ Transport Networks
    // ============================================

    suspend fun getSiouxFallsNetwork(): TransportNetwork? {
        return GitHubDataService.getSiouxFallsNetwork()
    }

    suspend fun getChicagoNetwork(): TransportNetwork? {
        return GitHubDataService.getChicagoSketchNetwork()
    }

    suspend fun getAnaheimNetwork(): TransportNetwork? {
        return GitHubDataService.getAnaheimNetwork()
    }

    fun getAvailableNetworks(): List<Map<String, String>> {
        return GitHubDataService.getAvailableNetworks()
    }

    // ============================================
    // 🔍 Geocoding
    // ============================================

    suspend fun searchPlace(query: String): List<GeocodingResult> {
        return NominatimService.searchPlace(query)
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): GeocodingResult? {
        return NominatimService.reverseGeocode(lat, lon)
    }

    suspend fun searchNearby(lat: Double, lon: Double, type: String): List<GeocodingResult> {
        return NominatimService.searchNearby(lat, lon, type)
    }

    // ============================================
    // 🔍 TomTom Search
    // ============================================

    suspend fun searchTomTom(query: String): List<SearchResult> {
        return TomTomService.searchPlace(query)
    }

    // ============================================
    // 📊 Dashboard — Combined Data
    // ============================================

    suspend fun getDashboardData(lat: Double, lon: Double, city: String): DashboardData {
        val traffic = getTrafficFlow(lat, lon)
        val weather = getCurrentWeather(lat, lon)
        val incidents = getTrafficIncidents(lat, lon)
        val transitCoverage = getTransitCoverage(lat, lon)
        val sentiment = getTrafficSentiment(city)
        val sentimentAnalysis = aggregateSentiment(sentiment)

        val weatherImpact = weather?.let { getWeatherImpact(it) } ?: 1.0

        return DashboardData(
            traffic = traffic,
            weather = weather,
            incidents = incidents,
            transitCoverage = transitCoverage,
            sentimentAnalysis = sentimentAnalysis,
            weatherImpact = weatherImpact,
            lastUpdated = System.currentTimeMillis()
        )
    }
}

// ============================================
// 📦 Dashboard Data Model
// ============================================

data class DashboardData(
    val traffic: List<TrafficDataPoint>,
    val weather: WeatherCondition?,
    val incidents: List<Map<String, String>>,
    val transitCoverage: Map<String, Any>,
    val sentimentAnalysis: Map<String, Any>,
    val weatherImpact: Double,
    val lastUpdated: Long
)