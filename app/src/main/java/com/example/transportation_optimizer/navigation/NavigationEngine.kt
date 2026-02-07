package com.example.transportation_optimizer.navigation

import android.content.Context
import android.speech.tts.TextToSpeech
import com.example.transportation_optimizer.algorithm.RouteOptimizer
import com.example.transportation_optimizer.model.*
import java.util.Locale

/**
 * Real-time navigation engine with:
 * - Text-to-Speech turn-by-turn directions
 * - Off-route detection and automatic recalculation
 * - Distance and ETA tracking
 */
class NavigationEngine(context: Context) {

    private val optimizer = RouteOptimizer()
    private var tts: TextToSpeech? = null
    private var isTTSReady = false

    private var currentRoute: Route? = null
    private var currentSegmentIndex = 0
    private var remainingLocations = listOf<Location>()

    // Off-route threshold in km
    private val offRouteThreshold = 0.05 // 50 meters

    // Distance thresholds for announcements
    private val announcementDistances = listOf(0.5, 0.2, 0.05) // km
    private val announcedDistances = mutableSetOf<Int>()

    var onNavigationUpdate: ((NavigationState) -> Unit)? = null
    var onRouteRecalculated: ((Route) -> Unit)? = null

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(0.9f)
                isTTSReady = true
            }
        }
    }

    // ============================================
    // Start Navigation
    // ============================================

    fun startNavigation(route: Route) {
        currentRoute = route
        currentSegmentIndex = 0
        remainingLocations = route.locations.toMutableList()
        announcedDistances.clear()

        speak("Navigation started. ${route.segments.firstOrNull()?.instruction ?: "Proceed to route."}")

        updateNavigationState()
    }

    // ============================================
    // Update Location (called from GPS)
    // ============================================

    fun updateLocation(latitude: Double, longitude: Double) {
        val route = currentRoute ?: return
        if (route.segments.isEmpty()) return

        val currentLoc = Location("current", "Current", latitude, longitude)

        // Check if we've reached the current target
        val currentSegment = route.segments.getOrNull(currentSegmentIndex) ?: return
        val distToTarget = optimizer.haversineDistance(
            latitude, longitude,
            currentSegment.to.latitude, currentSegment.to.longitude
        )

        // Reached waypoint
        if (distToTarget < 0.03) { // Within 30 meters
            currentSegmentIndex++
            announcedDistances.clear()

            if (currentSegmentIndex >= route.segments.size) {
                speak("You have arrived at your destination.")
                stopNavigation()
                return
            }

            val nextSegment = route.segments[currentSegmentIndex]
            speak(nextSegment.instruction)
        } else {
            // Check for upcoming turn announcements
            checkAnnouncements(distToTarget, currentSegment)
        }

        // Check if off-route
        val distToRoute = distanceToRouteSegment(latitude, longitude, currentSegment)
        if (distToRoute > offRouteThreshold) {
            handleOffRoute(currentLoc)
        }

        updateNavigationState(latitude, longitude, distToTarget)
    }

    // ============================================
    // Off-Route Detection & Recalculation
    // ============================================

    private fun handleOffRoute(currentLocation: Location) {
        speak("Recalculating route.")

        val route = currentRoute ?: return
        val remaining = route.locations.drop(currentSegmentIndex + 1)
        if (remaining.isEmpty()) return

        val newLocations = listOf(currentLocation) + remaining
        val (optimized, _) = optimizer.solveTSPNearestNeighbor(newLocations)
        val newRoute = optimizer.generateRouteWithInstructions(optimized)

        currentRoute = newRoute
        currentSegmentIndex = 0
        announcedDistances.clear()

        onRouteRecalculated?.invoke(newRoute)

        if (newRoute.segments.isNotEmpty()) {
            speak(newRoute.segments[0].instruction)
        }
    }

    private fun distanceToRouteSegment(
        lat: Double, lon: Double, segment: RouteSegment
    ): Double {
        // Simplified: distance to the line between from and to
        val dToFrom = optimizer.haversineDistance(lat, lon, segment.from.latitude, segment.from.longitude)
        val dToTo = optimizer.haversineDistance(lat, lon, segment.to.latitude, segment.to.longitude)
        val segLen = optimizer.haversineDistance(
            segment.from.latitude, segment.from.longitude,
            segment.to.latitude, segment.to.longitude
        )

        return if (segLen < 0.001) dToFrom
        else {
            // Perpendicular distance approximation
            val s = (dToFrom + dToTo + segLen) / 2
            val area = kotlin.math.sqrt(
                maxOf(0.0, s * (s - dToFrom) * (s - dToTo) * (s - segLen))
            )
            2 * area / segLen
        }
    }

    // ============================================
    // Announcements
    // ============================================

    private fun checkAnnouncements(distToTarget: Double, segment: RouteSegment) {
        for ((index, threshold) in announcementDistances.withIndex()) {
            if (distToTarget <= threshold && index !in announcedDistances) {
                announcedDistances.add(index)
                val distStr = if (threshold < 0.1) "${(threshold * 1000).toInt()} meters"
                else "%.1f kilometers".format(threshold)
                speak("In $distStr, ${segment.instruction}")
                break
            }
        }
    }

    // ============================================
    // Text-to-Speech
    // ============================================

    fun speak(text: String) {
        if (isTTSReady) {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "nav_${System.currentTimeMillis()}")
        }
    }

    // ============================================
    // Navigation State
    // ============================================

    private fun updateNavigationState(
        lat: Double = 0.0, lon: Double = 0.0, distToNext: Double = 0.0
    ) {
        val route = currentRoute ?: return
        val segment = route.segments.getOrNull(currentSegmentIndex)

        // Calculate remaining distance
        var remaining = distToNext
        for (i in (currentSegmentIndex + 1) until route.segments.size) {
            remaining += route.segments[i].distance
        }

        val state = NavigationState(
            isNavigating = true,
            currentRoute = route,
            currentSegmentIndex = currentSegmentIndex,
            currentLocation = if (lat != 0.0) Location("current", "Current", lat, lon) else null,
            distanceToNextTurn = distToNext,
            nextInstruction = segment?.instruction ?: "Arriving at destination",
            isOffRoute = false,
            estimatedTimeRemaining = remaining / 40.0 * 60.0,
            distanceRemaining = remaining
        )

        onNavigationUpdate?.invoke(state)
    }

    // ============================================
    // Stop & Cleanup
    // ============================================

    fun stopNavigation() {
        speak("Navigation ended.")
        currentRoute = null
        currentSegmentIndex = 0
        onNavigationUpdate?.invoke(NavigationState(isNavigating = false))
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}