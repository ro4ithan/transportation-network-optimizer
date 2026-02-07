# 🚀 Transportation Network Optimizer

> **A comprehensive Android application for transportation network analysis, route optimization, and real-time transport mode detection built entirely in Kotlin.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-purple.svg)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-API%2024+-green.svg)](https://developer.android.com/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-blue.svg)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Architecture](#architecture)
- [Datasets](#datasets)
- [Algorithms](#algorithms)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Screenshots](#screenshots)
- [Getting Started](#getting-started)
- [How It Works](#how-it-works)
- [Future Enhancements](#future-enhancements)
- [Contributors](#contributors)

---

## 🔍 Overview

**Transportation Network Optimizer** is an Android application that demonstrates the power of Kotlin in solving complex transportation and logistics problems. The app implements core optimization algorithms natively in Kotlin — including the **Traveling Salesperson Problem (TSP)** and **Vehicle Routing Problem (VRP)** — along with real-time transport mode detection using device sensor data, network graph analysis, public transit analytics, and traffic monitoring.

This project showcases how Kotlin's modern language features, coroutines, and Jetpack Compose UI framework can be leveraged to build production-grade transportation optimization solutions entirely on-device, without relying on external optimization libraries.

---

## ✨ Features

### 🗺️ Route Optimization

- **TSP Solver** — Nearest Neighbor heuristic with 2-Opt local search improvement
- **VRP Solver** — Clarke-Wright Savings Algorithm for multi-vehicle fleet routing
- **Multi-stop optimization** with demand-based constraints
- Visual display of optimized routes, distances, and vehicle assignments

### 🌐 Network Analysis

- **Dijkstra's Shortest Path** — Find optimal paths between any two nodes
- **Betweenness Centrality** — Identify critical nodes/hubs in the transportation network
- **Connectivity Analysis** — Verify if the network is fully connected
- Built on the **Sioux Falls transportation network** (24 nodes, 76 edges)

### 🚶 Transport Mode Detection

- Classifies transport mode from sensor data: **Walking, Cycling, Bus, Car, Train, Stationary**
- Uses accelerometer, gyroscope, and magnetometer readings
- Speed and acceleration variance-based classification algorithm
- Confidence scores and probability distributions for each mode

### 📍 Real-Time Tracking

- Device GPS location tracking
- Navigation waypoint system
- Route progress monitoring
- _(Text-to-Speech navigation and auto route recalculation — planned)_

### 🚦 Traffic Analytics

- Real-time traffic data visualization
- Congestion level monitoring (Free Flow → Light → Moderate → Heavy → Severe)
- Hourly traffic pattern analysis
- Road segment speed and vehicle count tracking

### 🚌 Public Transit Analysis

- GTFS-based transit data (stops, routes, schedules)
- Stop time analysis
- Route coverage metrics

### 📊 Dashboard

- Unified dashboard with key metrics
- Total routes optimized & distance saved
- Active vehicles, network nodes/edges
- Current transport mode & congestion level
- Animated counters and real-time status updates

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────┐
│                   UI Layer                       │
│          (Jetpack Compose + Material3)           │
│                                                  │
│  ┌──────────┐ ┌──────────┐ ┌──────────────────┐ │
│  │  Home    │ │ Optimize │ │    Network       │ │
│  │  Screen  │ │  Screen  │ │    Screen        │ │
│  └──────────┘ └──────────┘ └──────────────────┘ │
│  ┌──────────┐ ┌──────────┐                      │
│  │ Tracking │ │ Traffic  │                      │
│  │  Screen  │ │  Screen  │                      │
│  └──────────┘ └──────────┘                      │
├─────────────────────────────────────────────────┤
│               ViewModel Layer                    │
│            (MainViewModel.kt)                    │
│     State Management + Business Logic            │
├─────────────────────────────────────────────────┤
│              Algorithm Layer                     │
│  ┌─────────────────┐ ┌───────────────────────┐  │
│  │ RouteOptimizer   │ │  NetworkAnalyzer      │  │
│  │ • TSP (NN+2-Opt)│ │  • Dijkstra           │  │
│  │ • VRP (C-W)     │ │  • Betweenness        │  │
│  └─────────────────┘ │  • Connectivity        │  │
│  ┌─────────────────┐ └───────────────────────┘  │
│  │ TransportMode   │ ┌───────────────────────┐  │
│  │ Detector        │ │  NavigationEngine     │  │
│  └─────────────────┘ └───────────────────────┘  │
├─────────────────────────────────────────────────┤
│                Data Layer                        │
│         (SampleDataGenerator.kt)                 │
│   Simulated datasets based on real-world data    │
└─────────────────────────────────────────────────┘
```

---

## 📊 Datasets

This application integrates data modeled after the following real-world transportation datasets:

| Dataset                             | Description                                                                | Usage in App                                             |
| ----------------------------------- | -------------------------------------------------------------------------- | -------------------------------------------------------- |
| **US-TransportationMode**           | Sensor data (accelerometer, magnetometer, gyroscope) from 13+ mobile users | Transport mode detection & classification                |
| **Collecty**                        | Multimodal transport data from 8 transport modes                           | Multi-modal classification (Car, Bus, Walk, Bike, Train) |
| **Transportation Networks Library** | Standardized networks including Sioux Falls                                | Network graph analysis (24 nodes, 76 edges)              |
| **Public Transit Network Analysis** | Public transport network data (bus, tram, trolley)                         | Transit stop and route analysis                          |
| **Smart Mobility Traffic Dataset**  | Vehicle count, speed, congestion data                                      | Traffic analytics and congestion monitoring              |
| **Tranet_data**                     | General transportation network datasets                                    | Network research and analysis                            |
| **GTFS Data**                       | General Transit Feed Specification                                         | Public transit schedules, stops, and routes              |

> **Note:** The app uses a `SampleDataGenerator` that produces realistic data modeled after these datasets, allowing the app to run standalone without requiring external data files.

---

## ⚙️ Algorithms

### Traveling Salesperson Problem (TSP)

```
Algorithm: Nearest Neighbor + 2-Opt Improvement
1. Start from first location
2. Greedily visit nearest unvisited location
3. Apply 2-Opt swaps to improve the tour
4. Repeat until no improvement found
Time Complexity: O(n²) for NN, O(n²) per 2-Opt iteration
```

### Vehicle Routing Problem (VRP)

```
Algorithm: Clarke-Wright Savings Algorithm
1. Initialize: Each customer gets their own route
2. Calculate savings for merging route pairs
3. Sort savings in descending order
4. Merge routes respecting vehicle capacity constraints
5. Assign routes to vehicles
Time Complexity: O(n² log n)
```

### Shortest Path

```
Algorithm: Dijkstra's Algorithm
- Priority queue-based implementation
- Returns shortest distance + full path
Time Complexity: O((V + E) log V)
```

### Betweenness Centrality

```
Algorithm: Brandes' Algorithm
- Counts shortest paths through each node
- Identifies critical network hubs
Time Complexity: O(V × E)
```

### Transport Mode Classification

```
Algorithm: Rule-based Sensor Fusion
Features: Average speed, acceleration magnitude, acceleration variance
Modes: Stationary, Walking, Cycling, Bus, Car, Train
Output: Mode + confidence score + probability distribution
```

---

## 🛠️ Tech Stack

| Technology                    | Purpose                      |
| ----------------------------- | ---------------------------- |
| **Kotlin 2.0.21**             | Primary language             |
| **Jetpack Compose**           | Declarative UI framework     |
| **Material3 (Material You)**  | Modern UI design system      |
| **Kotlin Coroutines**         | Asynchronous programming     |
| **StateFlow**                 | Reactive state management    |
| **ViewModel**                 | Lifecycle-aware state holder |
| **Android Location Services** | GPS tracking                 |
| **Kotlin Serialization**      | Data parsing                 |

> **Why native Kotlin algorithms?** Google OR-Tools is JVM-only and not compatible with Android. All optimization algorithms (TSP, VRP, Dijkstra, Centrality) are implemented natively in Kotlin, providing full Android compatibility and demonstrating deep understanding of the underlying algorithms.

---

## 📁 Project Structure

```
app/src/main/java/com/example/transportation_optimizer/
│
├── MainActivity.kt                    # App entry point
│
├── model/
│   └── TransportModels.kt            # All data classes & enums
│
├── algorithm/
│   ├── RouteOptimizer.kt             # TSP + VRP solvers
│   └── NetworkAnalyzer.kt            # Dijkstra, Centrality, Connectivity
│
├── sensor/
│   └── TransportModeDetector.kt      # Sensor-based mode detection
│
├── navigation/
│   └── NavigationEngine.kt           # Navigation & route tracking
│
├── data/
│   └── SampleDataGenerator.kt        # Dataset simulation (8 generators)
│
├── viewmodel/
│   └── MainViewModel.kt              # Central state management
│
└── ui/
    ├── theme/
    │   ├── Color.kt                   # Color palette
    │   ├── Theme.kt                   # Material3 theme
    │   └── Type.kt                    # Typography
    │
    ├── components/
    │   └── CommonComponents.kt        # Reusable UI components
    │
    ├── navigation/
    │   └── AppNavigation.kt           # Bottom nav + screen routing
    │
    └── screens/
        ├── HomeScreen.kt              # Dashboard overview
        ├── OptimizeScreen.kt          # TSP & VRP optimization
        ├── NetworkScreen.kt           # Graph analysis
        ├── TrackingScreen.kt          # Real-time tracking
        └── TrafficScreen.kt           # Traffic analytics
```

---

## 🚀 Getting Started

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17+
- Android SDK API 24+ (Android 7.0)
- Kotlin 2.0.21

### Installation

1. **Clone the repository**

   ```bash
   git clone https://github.com/yourusername/transportation-network-optimizer.git
   cd transportation-network-optimizer
   ```

2. **Open in Android Studio**

   - File → Open → Select the project directory

3. **Sync Gradle**

   - Android Studio will automatically prompt to sync
   - Click "Sync Now" if prompted

4. **Run the app**
   - Select an emulator or connected device
   - Click ▶️ Run or press `Shift+F10`

### Minimum Requirements

- **compileSdk:** 35
- **minSdk:** 24
- **targetSdk:** 35

---

## 🔄 How It Works

### 1. Data Loading

On app launch, `MainViewModel` calls `loadAllData()` which triggers `SampleDataGenerator` to produce realistic datasets modeled after real-world transportation data sources.

### 2. Route Optimization

- User navigates to **Optimize** screen
- Taps **"Run TSP"** → Nearest Neighbor + 2-Opt finds optimal tour
- Taps **"Solve VRP"** → Clarke-Wright assigns deliveries to vehicles respecting capacity
- Results show optimized routes, distances, and vehicle assignments

### 3. Network Analysis

- User navigates to **Network** screen
- Selects source and destination nodes from the Sioux Falls network
- **Shortest Path** → Dijkstra computes optimal route
- **Centrality** → Identifies most critical network hubs
- **Connectivity** → Verifies network integrity

### 4. Transport Mode Detection

- User navigates to **Tracking** screen
- Taps **"Detect Mode"** → Analyzes recent sensor readings
- Classifies mode with confidence score (e.g., "Walking — 85%")

### 5. Traffic Monitoring

- User navigates to **Traffic** screen
- Views real-time congestion levels across road segments
- Hourly traffic patterns and vehicle counts displayed

---

## 🔮 Future Enhancements

- [ ] **Text-to-Speech Navigation** — Turn-by-turn voice instructions
- [ ] **Auto Route Recalculation** — Detect off-course and reroute
- [ ] **Live GPS Integration** — Real-time device location tracking
- [ ] **Weather & Social Sentiment** — Smart Mobility dataset integration
- [ ] **Time Window Constraints** — Delivery scheduling optimization
- [ ] **Map Visualization** — OSMDroid/Google Maps integration
- [ ] **Kotlin Multiplatform** — Share core logic with iOS
- [ ] **Ktor Backend** — REST API for fleet management
- [ ] **gRPC Communication** — High-performance data transfer
- [ ] **Real GTFS Feed Parsing** — Live transit data integration

---

## 👥 Contributors

| Name     | Role      |
| -------- | --------- |
| Rohithan | Developer |

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## 📚 References

- [US-TransportationMode Dataset](https://github.com/topics/transportation-mode-detection)
- [Transportation Networks Library](https://github.com/bstabler/TransportationNetworks)
- [GTFS Specification](https://gtfs.org/)
- [Sioux Falls Network](https://github.com/bstabler/TransportationNetworks/tree/master/SiouxFalls)
- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Clarke-Wright Savings Algorithm](https://en.wikipedia.org/wiki/Clarke%E2%80%93Wright_savings_algorithm)

---

<p align="center">
  Built with ❤️ in Kotlin
</p>
