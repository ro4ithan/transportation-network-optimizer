package com.example.transportation_optimizer.data

import com.example.transportation_optimizer.model.*
import kotlin.math.*
import kotlin.random.Random

/**
 * Generates realistic sample data for all features.
 * Simulates data from US-TransportationMode, Collecty, GTFS,
 * Sioux Falls Network, and Smart Mobility datasets.
 */
object SampleDataGenerator {

    // ============================================
    // Sioux Falls Transportation Network
    // ============================================

    fun generateSiouxFallsNetwork(): TransportNetwork {
        val nodes = listOf(
            NetworkNode("1", "Node 1", -96.7313, 43.5460),
            NetworkNode("2", "Node 2", -96.7213, 43.5510),
            NetworkNode("3", "Node 3", -96.7113, 43.5560),
            NetworkNode("4", "Node 4", -96.7363, 43.5410),
            NetworkNode("5", "Node 5", -96.7263, 43.5360),
            NetworkNode("6", "Node 6", -96.7163, 43.5310),
            NetworkNode("7", "Node 7", -96.7063, 43.5460),
            NetworkNode("8", "Node 8", -96.6963, 43.5510),
            NetworkNode("9", "Node 9", -96.7363, 43.5260),
            NetworkNode("10", "Node 10", -96.7263, 43.5210),
            NetworkNode("11", "Node 11", -96.7163, 43.5160),
            NetworkNode("12", "Node 12", -96.7063, 43.5260),
            NetworkNode("13", "Node 13", -96.6963, 43.5310),
            NetworkNode("14", "Node 14", -96.7413, 43.5560),
            NetworkNode("15", "Node 15", -96.6863, 43.5460),
            NetworkNode("16", "Node 16", -96.6863, 43.5260),
            NetworkNode("17", "Node 17", -96.7013, 43.5160),
            NetworkNode("18", "Node 18", -96.7213, 43.5060),
            NetworkNode("19", "Node 19", -96.7113, 43.5060),
            NetworkNode("20", "Node 20", -96.7013, 43.5060),
            NetworkNode("21", "Node 21", -96.7413, 43.5360),
            NetworkNode("22", "Node 22", -96.6863, 43.5160),
            NetworkNode("23", "Node 23", -96.7313, 43.5560),
            NetworkNode("24", "Node 24", -96.6963, 43.5160)
        )

        val edgeData = listOf(
            Triple("1", "2", 6.0), Triple("1", "4", 4.0),
            Triple("2", "3", 4.0), Triple("2", "5", 5.0),
            Triple("3", "7", 4.0), Triple("3", "14", 5.0),
            Triple("4", "5", 2.0), Triple("4", "9", 5.0),
            Triple("4", "21", 3.0), Triple("5", "6", 3.0),
            Triple("5", "10", 4.0), Triple("6", "7", 3.0),
            Triple("6", "11", 5.0), Triple("7", "8", 2.0),
            Triple("7", "12", 4.0), Triple("8", "13", 3.0),
            Triple("8", "15", 4.0), Triple("9", "10", 3.0),
            Triple("9", "21", 4.0), Triple("10", "11", 5.0),
            Triple("10", "18", 4.0), Triple("11", "12", 6.0),
            Triple("11", "17", 3.0), Triple("12", "13", 3.0),
            Triple("12", "16", 4.0), Triple("13", "15", 5.0),
            Triple("13", "16", 3.0), Triple("14", "23", 4.0),
            Triple("15", "16", 5.0), Triple("15", "22", 3.0),
            Triple("16", "22", 4.0), Triple("16", "24", 3.0),
            Triple("17", "18", 2.0), Triple("17", "19", 3.0),
            Triple("17", "24", 4.0), Triple("18", "19", 2.0),
            Triple("19", "20", 4.0), Triple("20", "24", 3.0)
        )

        val edges = edgeData.mapIndexed { idx, (from, to, dist) ->
            val capacity = Random.nextDouble(1000.0, 5000.0)
            val flow = Random.nextDouble(0.0, capacity * 0.9)
            NetworkEdge(
                id = "e$idx",
                fromNode = from,
                toNode = to,
                distance = dist,
                capacity = capacity,
                freeFlowTime = dist / 50.0 * 60.0,
                currentFlow = flow,
                speedLimit = listOf(30.0, 40.0, 50.0, 60.0).random(),
                lanes = listOf(1, 2, 3).random()
            )
        }

        return TransportNetwork(
            name = "Sioux Falls Network",
            nodes = nodes,
            edges = edges,
            metadata = mapOf(
                "source" to "Transportation Networks Library",
                "type" to "Urban Road Network"
            )
        )
    }

    // ============================================
    // GTFS Transit Data
    // ============================================

    fun generateGTFSData(): Triple<List<GTFSStop>, List<GTFSRoute>, List<GTFSStopTime>> {
        val stops = listOf(
            GTFSStop("S1", "Central Station", 43.5460, -96.7313),
            GTFSStop("S2", "Market Square", 43.5510, -96.7213),
            GTFSStop("S3", "University Campus", 43.5560, -96.7113),
            GTFSStop("S4", "City Hospital", 43.5410, -96.7363),
            GTFSStop("S5", "Shopping Mall", 43.5360, -96.7263),
            GTFSStop("S6", "Industrial Park", 43.5310, -96.7163),
            GTFSStop("S7", "Riverside Park", 43.5460, -96.7063),
            GTFSStop("S8", "Airport Terminal", 43.5510, -96.6963),
            GTFSStop("S9", "Sports Arena", 43.5260, -96.7363),
            GTFSStop("S10", "Tech Hub", 43.5210, -96.7263),
            GTFSStop("S11", "Old Town", 43.5160, -96.7163),
            GTFSStop("S12", "Convention Center", 43.5260, -96.7063),
            GTFSStop("S13", "Lakeside", 43.5310, -96.6963),
            GTFSStop("S14", "North Terminal", 43.5560, -96.7413),
            GTFSStop("S15", "East Gate", 43.5460, -96.6863),
            GTFSStop("S16", "South Plaza", 43.5060, -96.7213)
        )

        val routes = listOf(
            GTFSRoute("R1", "1", "Central - Airport Express", 3, "FF4444"),
            GTFSRoute("R2", "2", "University Loop", 3, "4444FF"),
            GTFSRoute("R3", "3", "South Connector", 3, "44BB44"),
            GTFSRoute("R4", "T1", "Downtown Tram", 0, "FF8800"),
            GTFSRoute("R5", "4", "Industrial Route", 3, "8844FF"),
            GTFSRoute("R6", "5", "Lakeside Shuttle", 3, "44BBBB")
        )

        val stopTimes = mutableListOf<GTFSStopTime>()

        // Route 1: Central → Market → Riverside → Airport
        val r1Stops = listOf("S1", "S2", "S7", "S8")
        val r1Times = listOf("06:00", "06:12", "06:28", "06:40")
        for (hour in 6..22) {
            val tripId = "T1_$hour"
            r1Stops.forEachIndexed { idx, stopId ->
                val baseMin = r1Times[idx].split(":")[1].toInt()
                val time = "%02d:%02d:00".format(hour, baseMin)
                stopTimes.add(GTFSStopTime(tripId, time, time, stopId, idx + 1))
            }
        }

        // Route 2: University → Central → Hospital → Sports
        val r2Stops = listOf("S3", "S2", "S1", "S4", "S9")
        val r2Times = listOf("06:00", "06:10", "06:18", "06:30", "06:42")
        for (hour in 6..22) {
            val tripId = "T2_$hour"
            r2Stops.forEachIndexed { idx, stopId ->
                val baseMin = r2Times[idx].split(":")[1].toInt()
                val time = "%02d:%02d:00".format(hour, baseMin)
                stopTimes.add(GTFSStopTime(tripId, time, time, stopId, idx + 1))
            }
        }

        // Route 3: South Plaza → Tech Hub → Old Town → Convention Center
        val r3Stops = listOf("S16", "S10", "S11", "S12")
        val r3Times = listOf("06:05", "06:18", "06:30", "06:45")
        for (hour in 6..22) {
            val tripId = "T3_$hour"
            r3Stops.forEachIndexed { idx, stopId ->
                val baseMin = r3Times[idx].split(":")[1].toInt()
                val time = "%02d:%02d:00".format(hour, baseMin)
                stopTimes.add(GTFSStopTime(tripId, time, time, stopId, idx + 1))
            }
        }

        // Route 4: Downtown Tram - Central → Market → Shopping Mall → Industrial
        val r4Stops = listOf("S1", "S2", "S5", "S6")
        val r4Times = listOf("06:00", "06:08", "06:20", "06:32")
        for (hour in 6..23) {
            val tripId = "T4_$hour"
            r4Stops.forEachIndexed { idx, stopId ->
                val baseMin = r4Times[idx].split(":")[1].toInt()
                val time = "%02d:%02d:00".format(hour, baseMin)
                stopTimes.add(GTFSStopTime(tripId, time, time, stopId, idx + 1))
            }
        }

        // Route 5: Industrial → Lakeside → East Gate → Airport
        val r5Stops = listOf("S6", "S13", "S15", "S8")
        val r5Times = listOf("06:10", "06:22", "06:35", "06:48")
        for (hour in 6..21) {
            val tripId = "T5_$hour"
            r5Stops.forEachIndexed { idx, stopId ->
                val baseMin = r5Times[idx].split(":")[1].toInt()
                val time = "%02d:%02d:00".format(hour, baseMin)
                stopTimes.add(GTFSStopTime(tripId, time, time, stopId, idx + 1))
            }
        }

        // Route 6: Lakeside Shuttle - Lakeside → Convention → Riverside → East Gate
        val r6Stops = listOf("S13", "S12", "S7", "S15")
        val r6Times = listOf("06:00", "06:15", "06:28", "06:40")
        for (hour in 7..20) {
            val tripId = "T6_$hour"
            r6Stops.forEachIndexed { idx, stopId ->
                val baseMin = r6Times[idx].split(":")[1].toInt()
                val time = "%02d:%02d:00".format(hour, baseMin)
                stopTimes.add(GTFSStopTime(tripId, time, time, stopId, idx + 1))
            }
        }

        return Triple(stops, routes, stopTimes)
    }

    // ============================================
    // Transport Mode Sensor Data
    // (Simulates US-TransportationMode / Collecty)
    // ============================================

    fun generateSensorData(durationSeconds: Int = 300): List<SensorReading> {
        val readings = mutableListOf<SensorReading>()
        val startTime = System.currentTimeMillis()

        // Simulate a journey: walk → bus → walk → car
        val segments = listOf(
            Pair("WALKING", 60),
            Pair("BUS", 120),
            Pair("WALKING", 40),
            Pair("CAR", 80)
        )

        var elapsed = 0
        for ((mode, duration) in segments) {
            for (t in 0 until duration) {
                val timestamp = startTime + (elapsed + t) * 1000L
                val (accel, speed) = when (mode) {
                    "WALKING" -> Pair(
                        floatArrayOf(
                            Random.nextFloat() * 4f - 2f + sin(t * 0.5f).toFloat() * 3f,
                            Random.nextFloat() * 2f - 1f,
                            9.81f + Random.nextFloat() * 2f - 1f + cos(t * 0.5f).toFloat() * 2f
                        ),
                        1.2f + Random.nextFloat() * 0.8f
                    )
                    "BUS" -> Pair(
                        floatArrayOf(
                            Random.nextFloat() * 1.5f - 0.75f,
                            Random.nextFloat() * 1f - 0.5f,
                            9.81f + Random.nextFloat() * 0.8f - 0.4f
                        ),
                        8f + Random.nextFloat() * 6f
                    )
                    "CAR" -> Pair(
                        floatArrayOf(
                            Random.nextFloat() * 1f - 0.5f,
                            Random.nextFloat() * 0.8f - 0.4f,
                            9.81f + Random.nextFloat() * 0.5f - 0.25f
                        ),
                        12f + Random.nextFloat() * 8f
                    )
                    else -> Pair(
                        floatArrayOf(0f, 0f, 9.81f),
                        0f
                    )
                }

                readings.add(
                    SensorReading(
                        timestamp = timestamp,
                        accX = accel[0],
                        accY = accel[1],
                        accZ = accel[2],
                        gyroX = Random.nextFloat() * 0.5f - 0.25f,
                        gyroY = Random.nextFloat() * 0.5f - 0.25f,
                        gyroZ = Random.nextFloat() * 0.5f - 0.25f,
                        speed = speed,
                        latitude = 43.5460 + Random.nextDouble() * 0.01,
                        longitude = -96.7313 + Random.nextDouble() * 0.01,
                        accuracy = Random.nextFloat() * 10f + 3f,
                        label = mode
                    )
                )
            }
            elapsed += duration
        }

        return readings
    }

    // ============================================
    // Traffic Data (Smart Mobility Dataset)
    // ============================================

    fun generateTrafficData(hours: Int = 24): List<TrafficDataPoint> {
        val dataPoints = mutableListOf<TrafficDataPoint>()
        val segments = listOf(
            "Main St", "Highway 29", "I-90 East", "I-90 West",
            "Minnesota Ave", "Western Ave", "41st St", "Louise Ave",
            "Cliff Ave", "Sycamore Ave", "12th St", "Russell St"
        )

        for (hour in 0 until hours) {
            for (segment in segments) {
                // Realistic traffic pattern: peaks at 8am and 5pm
                val peakFactor = when {
                    hour in 7..9 -> 0.85 + Random.nextDouble() * 0.15
                    hour in 16..18 -> 0.9 + Random.nextDouble() * 0.1
                    hour in 11..13 -> 0.6 + Random.nextDouble() * 0.15
                    hour in 0..5 -> 0.1 + Random.nextDouble() * 0.1
                    else -> 0.4 + Random.nextDouble() * 0.2
                }

                val isHighway = segment.startsWith("I-") || segment.startsWith("Highway")
                val baseSpeed = if (isHighway) 65.0 else 35.0
                val baseVolume = if (isHighway) 3000.0 else 1200.0

                val volume = (baseVolume * peakFactor).toInt()
                val congestionFactor = (peakFactor * peakFactor).coerceIn(0.0, 1.0)
                val speed = baseSpeed * (1.0 - congestionFactor * 0.6)

                val density = if (speed > 0) volume.toDouble() / speed else 0.0

                dataPoints.add(
                    TrafficDataPoint(
                        timestamp = System.currentTimeMillis() - (hours - hour) * 3600000L,
                        segmentId = segment.replace(" ", "_").lowercase(),
                        segmentName = segment,
                        volume = volume,
                        averageSpeed = speed,
                        density = density,
                        congestionLevel = when {
                            congestionFactor > 0.75 -> CongestionLevel.SEVERE
                            congestionFactor > 0.55 -> CongestionLevel.HEAVY
                            congestionFactor > 0.35 -> CongestionLevel.MODERATE
                            congestionFactor > 0.15 -> CongestionLevel.LIGHT
                            else -> CongestionLevel.FREE_FLOW
                        },
                        travelTime = if (speed > 0) 60.0 / speed * 5.0 else 999.0,
                        hour = hour
                    )
                )
            }
        }

        return dataPoints
    }

    // ============================================
    // Delivery / VRP Locations
    // ============================================

    fun generateDeliveryLocations(count: Int = 15): List<Location> {
        val baseLocations = listOf(
            Location("depot", "Distribution Center", 43.5460, -96.7313, 0.0),
            Location("loc1", "Downtown Office", 43.5510, -96.7213, 50.0),
            Location("loc2", "University Library", 43.5560, -96.7113, 30.0),
            Location("loc3", "City Hospital", 43.5410, -96.7363, 80.0),
            Location("loc4", "Shopping Mall", 43.5360, -96.7263, 45.0),
            Location("loc5", "Tech Park", 43.5310, -96.7163, 60.0),
            Location("loc6", "Riverside Cafe", 43.5460, -96.7063, 25.0),
            Location("loc7", "Airport Hotel", 43.5510, -96.6963, 70.0),
            Location("loc8", "Sports Complex", 43.5260, -96.7363, 40.0),
            Location("loc9", "Research Lab", 43.5210, -96.7263, 55.0),
            Location("loc10", "Community Center", 43.5160, -96.7163, 35.0),
            Location("loc11", "Convention Hall", 43.5260, -96.7063, 65.0),
            Location("loc12", "Lakeside Resort", 43.5310, -96.6963, 90.0),
            Location("loc13", "North Station", 43.5560, -96.7413, 20.0),
            Location("loc14", "East Market", 43.5460, -96.6863, 75.0),
            Location("loc15", "South Warehouse", 43.5060, -96.7213, 100.0)
        )

        return baseLocations.take(count.coerceAtMost(baseLocations.size))
    }

    // ============================================
    // Vehicle Fleet for VRP
    // ============================================

    fun generateVehicleFleet(count: Int = 3): List<Vehicle> {
        val types = listOf(
            Triple("Van", 200.0, 150.0),
            Triple("Truck", 500.0, 300.0),
            Triple("Bike", 50.0, 80.0)
        )

        return (1..count).map { i ->
            val (type, capacity, range) = types[(i - 1) % types.size]
            Vehicle(
                id = "v$i",
                name = "$type #$i",
                capacity = capacity,
                maxRange = range,
                costPerKm = when (type) {
                    "Truck" -> 2.5
                    "Van" -> 1.5
                    else -> 0.5
                },
                currentLocation = Location(
                    "depot", "Distribution Center", 43.5460, -96.7313, 0.0
                ),
                type = type
            )
        }
    }

    // ============================================
    // Navigation Waypoints
    // ============================================

    fun generateNavigationRoute(): List<NavigationWaypoint> {
        return listOf(
            NavigationWaypoint(
                latitude = 43.5460, longitude = -96.7313,
                instruction = "Start at Distribution Center. Head east on Main Street.",
                distanceToNext = 0.8, turnType = "START",
                streetName = "Main Street"
            ),
            NavigationWaypoint(
                latitude = 43.5475, longitude = -96.7250,
                instruction = "Turn right onto Minnesota Avenue.",
                distanceToNext = 0.5, turnType = "RIGHT",
                streetName = "Minnesota Avenue"
            ),
            NavigationWaypoint(
                latitude = 43.5510, longitude = -96.7230,
                instruction = "Continue straight through the intersection.",
                distanceToNext = 0.6, turnType = "STRAIGHT",
                streetName = "Minnesota Avenue"
            ),
            NavigationWaypoint(
                latitude = 43.5530, longitude = -96.7200,
                instruction = "Turn left onto 12th Street.",
                distanceToNext = 0.4, turnType = "LEFT",
                streetName = "12th Street"
            ),
            NavigationWaypoint(
                latitude = 43.5545, longitude = -96.7150,
                instruction = "Turn right onto Phillips Avenue.",
                distanceToNext = 0.7, turnType = "RIGHT",
                streetName = "Phillips Avenue"
            ),
            NavigationWaypoint(
                latitude = 43.5560, longitude = -96.7113,
                instruction = "Arrive at University Campus on your left.",
                distanceToNext = 0.0, turnType = "ARRIVE",
                streetName = "Phillips Avenue"
            )
        )
    }

    // ============================================
    // Historical Route Performance Data
    // ============================================

    fun generateRouteHistory(days: Int = 30): List<RoutePerformance> {
        return (0 until days).map { day ->
            val dayOfWeek = day % 7
            val isWeekend = dayOfWeek >= 5
            val baseDuration = if (isWeekend) 25.0 else 35.0
            val baseDistance = 12.5

            RoutePerformance(
                date = System.currentTimeMillis() - (days - day) * 86400000L,
                routeId = "main_route",
                duration = baseDuration + Random.nextDouble() * 15.0 - 5.0,
                distance = baseDistance + Random.nextDouble() * 2.0 - 1.0,
                fuelConsumption = (baseDistance * 0.08) + Random.nextDouble() * 0.5,
                averageSpeed = baseDistance / (baseDuration / 60.0) + Random.nextDouble() * 5.0 - 2.5,
                stops = Random.nextInt(3, 8),
                delaysMinutes = if (isWeekend) Random.nextDouble() * 3.0 else Random.nextDouble() * 10.0,
                co2Emissions = (baseDistance * 0.12) + Random.nextDouble() * 0.3
            )
        }
    }
}