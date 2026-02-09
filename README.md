# 🚀 Transportation Network Optimizer

> A unified, purpose-driven Android navigation & transportation optimization app — Google Maps meets Waze meets Citymapper.

Built with **Kotlin** + **Jetpack Compose** + **Material 3**, featuring real-time GPS navigation, multi-modal route planning, traffic monitoring, transit integration, AI-powered transport mode detection, and personal travel analytics.

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white)

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [APIs & Data Sources](#apis--data-sources)
- [Datasets](#datasets)
- [Algorithms](#algorithms)
- [Screens](#screens)
- [User Flow](#user-flow)
- [Setup & Installation](#setup--installation)
- [Configuration](#configuration)
- [Dependencies](#dependencies)
- [Permissions](#permissions)
- [Screenshots](#screenshots)
- [Contributing](#contributing)
- [License](#license)

---

## Overview

**Transportation Network Optimizer** is an Android application that transforms how users navigate and understand urban transportation. Unlike basic navigation apps, it combines:

- **Real-time GPS navigation** with turn-by-turn voice directions
- **Multi-modal route planning** across driving, walking, cycling, and public transit
- **Live traffic monitoring** with incident reporting and congestion visualization
- **AI-powered transport mode detection** using device accelerometer and gyroscope sensors
- **Personal travel analytics** with CO₂ emissions tracking
- **Community sentiment analysis** from social media data
- **Route optimization algorithms** (TSP & VRP) implemented natively in Kotlin

The app follows a destination-first design philosophy: **Search → Choose Route → Navigate → Arrive → Log Trip**.

---

## Features

### 🏠 Smart Home Dashboard

- Live OSMDroid map with real GPS location (blue dot)
- "Where do you want to go?" search bar
- Quick action chips: Home, Work, Recent places
- Live traffic overlay and weather card
- Nearby traffic incidents and transit options
- Passive transport mode detection running in background

### 🔍 Intelligent Search & Route Planning

- Full autocomplete search powered by Nominatim & TomTom APIs
- Recent search history with saved Home/Work locations
- Multi-modal route comparison:
  - 🚗 **Drive** — fastest, shortest, traffic-aware
  - 🚶 **Walk** — pedestrian-optimized
  - 🚲 **Cycle** — bike-friendly routes
  - 🚌 **Transit** — bus/subway with GTFS data
- Each route shows: distance, ETA, traffic delay, CO₂ estimate
- Side-by-side route comparison with map preview

### 🧭 Real-Time Navigation

- Full-screen map with live GPS tracking
- Turn-by-turn directions with Text-to-Speech (TTS)
- Real-time speed, ETA, and distance remaining
- Automatic rerouting on off-path detection
- Traffic alerts along your route
- Works for all transport modes
- Arrival detection with automatic trip logging

### 🚦 Live Traffic Monitoring

- Color-coded congestion map (green → yellow → orange → red)
- Real-time incidents: accidents, construction, road closures
- Traffic prediction and congestion statistics
- Powered by TomTom Traffic API

### 🚌 Transit Integration

- Nearby stops/stations from your GPS location
- Distance to each stop, available routes
- Next arrivals and departures (GTFS data via Transitland)
- Favorite stops for quick access

### 🏃 Transport Mode Detection

- Passive detection using accelerometer & gyroscope sensors
- Classifies: Stationary, Walking, Cycling, Bus, Car, Train, Tram, Subway
- Compatible with **US-TransportationMode** and **Collecty** dataset formats
- Live sensor data visualization
- Automatic trip logging with mode, distance, duration, CO₂
- Daily/weekly activity summaries

### 🌤️ Weather & Road Conditions

- Real-time weather at your GPS location (Open-Meteo API)
- Weather at your destination
- Road condition alerts: icy, wet, fog, snow
- Travel impact estimates ("Rain expected — add 10 min to your drive")
- Hourly forecast for travel planning

### 📊 Personal Travel Analytics

- Total distance by transport mode (pie chart)
- Routes optimized & time saved
- Carbon footprint tracking with CO₂ savings
- Weekly/monthly trend charts (Vico charts library)
- Peak travel times and most-used routes

### 💬 Community Sentiment

- Social media sentiment analysis for your area
- Community traffic reports along your route
- Keyword extraction and sentiment categorization
- Location-aware sentiment data

### ⚙️ Settings & Preferences

- Units toggle: km / mi
- TTS on/off with voice speed control
- Dark/Light mode support
- Default transport mode selection
- Trip history management
- Persistent preferences via DataStore

---

## Architecture

The app follows a clean **MVVM (Model-View-ViewModel)** architecture with a repository pattern:

```
┌─────────────────────────────────────────────────────┐
│                    UI Layer                          │
│  ┌──────────┐ ┌──────────┐ ┌──────────────────────┐ │
│  │ Screens  │ │Components│ │   Navigation Graph    │ │
│  └────┬─────┘ └────┬─────┘ └──────────┬───────────┘ │
│       └─────────────┴─────────────────┘              │
│                      │                               │
│              ┌───────▼───────┐                       │
│              │  ViewModels   │                       │
│              └───────┬───────┘                       │
├──────────────────────┼──────────────────────────────┤
│                Data Layer                            │
│              ┌───────▼───────┐                       │
│              │  Repository   │                       │
│              └───────┬───────┘                       │
│       ┌──────┬───────┼───────┬──────┐               │
│       ▼      ▼       ▼       ▼      ▼               │
│   ┌──────┐┌──────┐┌──────┐┌─────┐┌──────┐          │
│   │ OSRM ││TomTom││Nomin.││GTFS ││GitHub│          │
│   │  API ││ API  ││ API  ││ API ││ Data │          │
│   └──────┘└──────┘└──────┘└─────┘└──────┘          │
├─────────────────────────────────────────────────────┤
│              Domain Layer                            │
│  ┌────────────┐ ┌──────────────┐ ┌───────────────┐  │
│  │ Navigation │ │    Route     │ │   Network     │  │
│  │   Engine   │ │  Optimizer   │ │   Analyzer    │  │
│  └────────────┘ └──────────────┘ └───────────────┘  │
├─────────────────────────────────────────────────────┤
│              Sensor Layer                            │
│  ┌────────────────────┐ ┌─────────────────────────┐  │
│  │ TransportMode      │ │   Location Service      │  │
│  │ Detector           │ │   (GPS Tracking)        │  │
│  └────────────────────┘ └─────────────────────────┘  │
└─────────────────────────────────────────────────────┘
```

### Key Architecture Decisions

- **Single-activity architecture** with Jetpack Compose Navigation
- **Unified ViewModel** (`MainViewModel`) manages shared app state
- **Feature-specific ViewModels** for Traffic, Weather, Navigation, Route, Transit
- **Repository pattern** abstracts all API and data access
- **Native Kotlin algorithms** for TSP/VRP (no Google OR-Tools — not Android-compatible)
- **OSMDroid** for maps (free, no API key required)
- **DataStore** for persistent user preferences
- **KMP-ready architecture** — designed for future Kotlin Multiplatform expansion

---

## Tech Stack

| Category          | Technology                           |
| ----------------- | ------------------------------------ |
| **Language**      | Kotlin 2.0.21                        |
| **UI Framework**  | Jetpack Compose (BOM 2024.06.00)     |
| **Design System** | Material 3 with custom theming       |
| **Maps**          | OSMDroid 6.1.18 (free, no API key)   |
| **Navigation**    | Jetpack Navigation Compose 2.7.6     |
| **Location**      | Google Play Services Location 21.0.1 |
| **Networking**    | OkHttp 4.12.0 + Retrofit 2.9.0       |
| **Serialization** | Kotlin Serialization 1.6.2           |
| **Charts**        | Vico Compose M3 1.13.1               |
| **Preferences**   | DataStore Preferences 1.0.0          |
| **Permissions**   | Accompanist Permissions 0.32.0       |
| **CSV Parsing**   | kotlin-csv-jvm 1.9.3                 |
| **Coroutines**    | Kotlinx Coroutines Android 1.7.3     |
| **Min SDK**       | 26 (Android 8.0)                     |
| **Target SDK**    | 34 (Android 14)                      |

---

## Project Structure

```
app/src/main/java/com/example/transportation_optimizer/
│
├── algorithm/
│   ├── NetworkAnalyzer.kt              # Dijkstra, Betweenness Centrality, BPR traffic assignment
│   └── RouteOptimizer.kt               # TSP (Nearest Neighbor + 2-Opt), VRP (Clarke-Wright)
│
├── data/                                # Data generators (if needed)
│
├── model/
│   └── TransportModels.kt              # All data classes & enums
│
├── navigation/
│   └── NavigationEngine.kt             # TTS turn-by-turn, off-route detection, auto-reroute
│
├── network/
│   ├── ApiConfig.kt                    # API keys & base URLs
│   ├── GitHubDataService.kt            # Fetches transportation network datasets from GitHub
│   ├── NominatimService.kt             # Place search, geocoding, autocomplete (OpenStreetMap)
│   ├── OSRMService.kt                  # Routing, distance matrix, optimized multi-stop trips
│   ├── SentimentService.kt             # Community sentiment analysis (Reddit)
│   ├── TomTomService.kt                # Traffic flow, incidents, routing, place search
│   ├── TransitlandService.kt           # Transit stops, routes, GTFS schedules
│   └── WeatherService.kt              # Weather data at GPS coordinates (Open-Meteo)
│
├── repository/
│   └── TransportRepository.kt          # Unified data layer connecting all services
│
├── sensor/
│   └── TransportModeDetector.kt        # Accelerometer/gyroscope-based mode classification
│
├── service/
│   └── LocationService.kt              # Background GPS tracking foreground service
│
├── ui/
│   ├── components/
│   │   ├── CommonComponents.kt         # SearchBar, RouteCard, TrafficBadge, shared UI
│   │   └── MapComponent.kt             # Reusable OSMDroid MapView with live GPS blue dot
│   │
│   ├── navigation/
│   │   └── AppNavigation.kt            # Navigation graph with all routes
│   │
│   ├── screens/
│   │   ├── AnalyticsScreen.kt          # Personal travel stats, charts, CO₂ tracking
│   │   ├── DetectionScreen.kt          # Transport mode detection, trip log, activity summary
│   │   ├── HomeScreen.kt               # Dashboard with map, search, weather, traffic
│   │   ├── NavigationScreen.kt         # Full-screen turn-by-turn navigation
│   │   ├── RoutePlanningScreen.kt      # Multi-modal route comparison
│   │   ├── SearchScreen.kt             # Destination search with autocomplete
│   │   ├── SentimentScreen.kt          # Community sentiment for location/route
│   │   ├── SettingsScreen.kt           # App preferences and configuration
│   │   ├── TrafficScreen.kt            # Live traffic map with incidents
│   │   ├── TransitScreen.kt            # Nearby transit stops and departures
│   │   └── WeatherScreen.kt            # Weather conditions and travel impact
│   │
│   └── theme/
│       ├── Color.kt                    # Color palette
│       ├── Theme.kt                    # Material 3 theme configuration
│       └── Type.kt                     # Typography definitions
│
├── viewmodel/
│   └── MainViewModel.kt               # Unified app state, GPS, search, settings
│
│
└── MainActivity.kt                      # Entry point, permissions, theme setup
```

**Total: ~28 active files** across algorithm, model, network, repository, sensor, service, UI, and ViewModel layers.

---

## APIs & Data Sources

All APIs used are **free** with no paid tiers required:

| API                                           | Purpose                                      | Auth                | Rate Limit    |
| --------------------------------------------- | -------------------------------------------- | ------------------- | ------------- |
| **[OSRM](http://project-osrm.org/)**          | Routing, distance matrix, optimized trips    | None                | Unlimited     |
| **[TomTom](https://developer.tomtom.com/)**   | Traffic flow, incidents, place search        | API Key (free tier) | 2,500 req/day |
| **[Nominatim (OSM)](https://nominatim.org/)** | Place search, geocoding, autocomplete        | None                | 1 req/sec     |
| **[Open-Meteo](https://open-meteo.com/)**     | Weather at GPS coordinates                   | None                | Unlimited     |
| **[Transitland](https://www.transit.land/)**  | Transit stops, routes, GTFS schedules        | API Key (free)      | Generous      |
| **Device GPS**                                | Real-time user location                      | Built-in            | —             |
| **Device Sensors**                            | Accelerometer & gyroscope for mode detection | Built-in            | —             |

---

## Datasets

The app integrates and is compatible with the following transportation datasets:

| Dataset                                                                                   | Usage                                                         | Format        |
| ----------------------------------------------------------------------------------------- | ------------------------------------------------------------- | ------------- |
| **[US-TransportationMode](https://github.com/topics/transportation-mode-detection)**      | Transport mode classification training/validation             | Sensor CSV    |
| **[Collecty](https://github.com/topics/activity-recognition)**                            | Activity recognition dataset compatibility                    | Sensor CSV    |
| **[Transportation Networks Library](https://github.com/bstabler/TransportationNetworks)** | Network analysis (Sioux Falls, Chicago Sketch, Anaheim)       | TNTP format   |
| **GTFS Data**                                                                             | Public transit stops, routes, schedules (via Transitland API) | GTFS          |
| **Smart Mobility Traffic Data**                                                           | Combined traffic flow, weather, and sentiment analysis        | Real-time API |
| **Reddit Sentiment Data**                                                                 | Community traffic and transportation sentiment                | API (live)    |

---

## Algorithms

### 🗺️ Shortest Path — Dijkstra's Algorithm

- Finds optimal paths through transportation networks
- Used in network analysis and route optimization

### 📊 Network Analysis — Betweenness Centrality

- Identifies critical nodes and edges in transportation networks
- BPR (Bureau of Public Roads) traffic assignment function

### 🔄 Traveling Salesman Problem (TSP)

- **Nearest Neighbor** heuristic for initial solution
- **2-Opt improvement** for local optimization
- Optimizes multi-stop delivery/visit routes

### 🚚 Vehicle Routing Problem (VRP)

- **Clarke-Wright Savings Algorithm** for fleet optimization
- Supports time windows, capacity constraints, and priorities
- `DeliveryWithTimeWindow` and `TimeWindowVRPSolution` models

### 🏃 Transport Mode Classification

- Feature extraction from accelerometer and gyroscope data
- Statistical features: mean, std, magnitude, jerk, FFT energy
- Classifies 8 modes: Stationary, Walking, Cycling, Bus, Car, Train, Tram, Subway
- Real-time inference with confidence scores

---

## Screens

| Screen                | Tab         | Description                                             |
| --------------------- | ----------- | ------------------------------------------------------- |
| 🏠 **Home**           | Bottom Nav  | Dashboard with live map, search, weather, traffic cards |
| 🚦 **Traffic**        | Bottom Nav  | Real-time traffic map with color-coded congestion       |
| 🚌 **Transit**        | Bottom Nav  | Nearby stops, departures, favorite routes               |
| 🏃 **Activity**       | Bottom Nav  | Transport mode detection, trip log, daily stats         |
| 📊 **Analytics**      | Bottom Nav  | Travel statistics, CO₂ tracking, trend charts           |
| 🔍 **Search**         | From Home   | Destination search with autocomplete                    |
| 🗺️ **Route Planning** | From Search | Multi-modal route comparison                            |
| 🧭 **Navigation**     | From Route  | Full-screen turn-by-turn navigation                     |
| 🌤️ **Weather**        | From Home   | Weather conditions and travel impact                    |
| 💬 **Sentiment**      | From Home   | Community reports and sentiment analysis                |
| ⚙️ **Settings**       | From Home   | Preferences, units, TTS, theme                          |

---

## User Flow

```
Open App
  │
  ├── Location Permission Request
  │
  ▼
🏠 Home Screen (live map + GPS location)
  │
  ├── Tap Search Bar: "Where do you want to go?"
  │     │
  │     ▼
  │   🔍 Search Screen (autocomplete results)
  │     │
  │     ├── Pick destination
  │     │     │
  │     │     ▼
  │     │   🗺️ Route Planning Screen
  │     │     │
  │     │     ├── 🚗 Drive  │ 🚶 Walk  │ 🚲 Cycle  │ 🚌 Transit
  │     │     │   (time, distance, traffic delay, CO₂)
  │     │     │
  │     │     ├── Tap "Start Navigation"
  │     │     │     │
  │     │     │     ▼
  │     │     │   🧭 Navigation Screen
  │     │     │     │
  │     │     │     ├── Live GPS tracking (blue dot)
  │     │     │     ├── Voice: "In 200m, turn right..."
  │     │     │     ├── Auto-reroute if off-path
  │     │     │     ├── Speed, ETA, distance remaining
  │     │     │     │
  │     │     │     ▼
  │     │     │   ✅ Arrival → Trip saved to Analytics
  │
  ├── Bottom Nav: Traffic → 🚦 Live traffic map
  ├── Bottom Nav: Transit → 🚌 Nearby stops & departures
  ├── Bottom Nav: Activity → 🏃 Mode detection & trip log
  └── Bottom Nav: Analytics → 📊 Travel stats & CO₂ tracking

Background Services (always running):
  → Transport mode auto-detection (walking/driving/cycling/stationary)
  → Automatic trip logging
  → Traffic alerts on usual routes
```

---

## Setup & Installation

### Prerequisites

- **Android Studio** Hedgehog (2023.1.1) or later
- **JDK 8** or higher
- **Android SDK 34**
- Physical Android device recommended (for GPS & sensors)

### Steps

1. **Clone the repository**

   ```bash
   git clone https://github.com/YOUR_USERNAME/transportation-network-optimizer.git
   cd transportation-network-optimizer
   ```

2. **Open in Android Studio**
   - File → Open → Select the project directory

3. **Configure API Keys**

   Edit `app/src/main/java/com/example/transportation_optimizer/network/ApiConfig.kt`:

   ```kotlin
   object ApiConfig {
       const val TOMTOM_API_KEY = "YOUR_TOMTOM_API_KEY"
       const val TRANSITLAND_API_KEY = "YOUR_TRANSITLAND_API_KEY"
       // OSRM, Nominatim, Open-Meteo require no API keys
   }
   ```

4. **Get free API keys**
   - **TomTom**: [developer.tomtom.com](https://developer.tomtom.com/) (free tier: 2,500 req/day)
   - **Transitland**: [transit.land](https://www.transit.land/) (free)

5. **Sync Gradle & Build**

   ```bash
   ./gradlew assembleDebug
   ```

6. **Run on device**
   - Connect an Android device (API 26+) or use an emulator
   - Click ▶️ Run in Android Studio

> **Note:** For the best experience, use a physical device with GPS and motion sensors enabled.

---

## Configuration

### `settings.gradle.kts`

Ensure all required repositories are configured:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

### Important Notes

- **Compose BOM** must be `2024.06.00` (not `2024.01.00` — causes `CircularProgressIndicator` crash)
- **Package name** is `com.example.transportation_optimizer` (with underscore)
- **NavigationState** is NOT `@Serializable` (removed to fix constructor errors)
- **NavigationWaypoint** fields: `lat`, `lon`, `distance` (NOT `latitude`, `longitude`, `distanceToNext`)

---

## Dependencies

```kotlin
dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Compose (BOM 2024.06.00)
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.6")

    // Serialization & Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Location Services
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // Networking
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // Maps (OSMDroid — free, no API key)
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    // CSV Parsing
    implementation("com.github.doyaaaaken:kotlin-csv-jvm:1.9.3")

    // Charts
    implementation("com.patrykandpatrick.vico:compose-m3:1.13.1")

    // Permissions
    implementation("com.google.accompanist:accompanist-permissions:0.32.0")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.0.0")
}
```

---

## Permissions

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
```

---

## Screenshots

<!-- Add your screenshots here -->

|          Home Screen          |         Route Planning          |             Navigation             |
| :---------------------------: | :-----------------------------: | :--------------------------------: |
| ![Home](screenshots/home.png) | ![Route](screenshots/route.png) | ![Nav](screenshots/navigation.png) |

|               Traffic               |               Transit               |                Analytics                |
| :---------------------------------: | :---------------------------------: | :-------------------------------------: |
| ![Traffic](screenshots/traffic.png) | ![Transit](screenshots/transit.png) | ![Analytics](screenshots/analytics.png) |

---

## Contributing

Contributions are welcome! Please follow these steps:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Code Style

- Follow [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use Material 3 components and theming
- Ensure all screens use real GPS data (no hardcoded coordinates)
- Write meaningful commit messages

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## Acknowledgments

- [OSMDroid](https://github.com/osmdroid/osmdroid) — Free map rendering
- [OSRM](http://project-osrm.org/) — Open-source routing engine
- [TomTom Developer](https://developer.tomtom.com/) — Traffic and search APIs
- [Nominatim](https://nominatim.org/) — OpenStreetMap geocoding
- [Open-Meteo](https://open-meteo.com/) — Free weather API
- [Transitland](https://www.transit.land/) — Transit data platform
- [Transportation Networks](https://github.com/bstabler/TransportationNetworks) — Network datasets
- [Vico](https://github.com/patrykandpatrick/vico) — Compose charting library

---

<p align="center">
  Made with ❤️ using Kotlin & Jetpack Compose
</p>
