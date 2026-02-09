package com.example.transportation_optimizer.network

object ApiConfig {
    // ============================================
    // 🔑 API Keys — Replace with your keys
    // ============================================
    const val TOMTOM_API_KEY = "U6eVetLmT6BNRiS9GRXCqglqdfSofaSO"
    const val OPENWEATHER_API_KEY = "e3e54f274b35a3798aa50e320859e2c2"
    const val TRANSITLAND_API_KEY = "r8YhUxgPyCydbpvZ0Hnlb9KupXsC6NuG"

    // ============================================
    // 🌐 Base URLs
    // ============================================
    object BaseUrls {
        const val TOMTOM_TRAFFIC = "https://api.tomtom.com/traffic/services/4/"
        const val TOMTOM_ROUTING = "https://api.tomtom.com/routing/1/"
        const val TOMTOM_SEARCH = "https://api.tomtom.com/search/2/"
        const val OPENWEATHER = "https://api.openweathermap.org/data/2.5/"
        const val OSRM = "https://router.project-osrm.org/"
        const val TRANSITLAND = "https://transit.land/api/v2/"
        const val NOMINATIM = "https://nominatim.openstreetmap.org/"
        const val REDDIT = "https://www.reddit.com/"
        const val GITHUB_RAW = "https://raw.githubusercontent.com/"
    }

    // ============================================
    // 📍 Default Location (Sioux Falls, SD)
    // ============================================
    object DefaultLocation {
        const val LATITUDE = 43.5460
        const val LONGITUDE = -96.7313
        const val CITY = "Sioux Falls"
        const val STATE = "SD"
        const val COUNTRY = "US"
    }

    // ============================================
    // ⚙️ API Limits & Timeouts
    // ============================================
    object Limits {
        const val TOMTOM_DAILY_LIMIT = 2500
        const val OPENWEATHER_DAILY_LIMIT = 1000
        const val TRANSITLAND_DAILY_LIMIT = 1000
        const val REQUEST_TIMEOUT_SECONDS = 30L
        const val CONNECT_TIMEOUT_SECONDS = 15L
        const val CACHE_DURATION_MINUTES = 5
    }
}