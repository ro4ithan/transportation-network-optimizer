package com.example.transportation_optimizer.sensor

import com.example.transportation_optimizer.model.*
import kotlin.math.*

/**
 * Detects transportation mode from sensor data using feature extraction
 * and a rule-based classifier (mimics ML classification).
 * Works with US-TransportationMode and Collecty dataset formats.
 */
class TransportModeDetector {

    private val windowSize = 50 // Number of readings per window
    private val readingBuffer = mutableListOf<SensorReading>()

    fun addReading(reading: SensorReading): TransportModeResult? {
        readingBuffer.add(reading)
        if (readingBuffer.size >= windowSize) {
            val result = classifyWindow(readingBuffer.toList())
            readingBuffer.clear()
            return result
        }
        return null
    }

    fun classifyWindow(readings: List<SensorReading>): TransportModeResult {
        val features = extractFeatures(readings)
        return classify(features, readings)
    }

    // ============================================
    // Feature Extraction
    // ============================================

    data class SensorFeatures(
        val accMagnitudeMean: Double,
        val accMagnitudeStd: Double,
        val accMagnitudeMax: Double,
        val accMagnitudeMin: Double,
        val accMagnitudeRange: Double,
        val gyroMagnitudeMean: Double,
        val gyroMagnitudeStd: Double,
        val speedMean: Double,
        val speedMax: Double,
        val speedStd: Double,
        val jerkMean: Double,
        val energy: Double,
        val dominantFrequency: Double,
        val stepFrequency: Double
    )

    private fun extractFeatures(readings: List<SensorReading>): SensorFeatures {
        // Accelerometer magnitude
        val accMagnitudes = readings.map {
            sqrt((it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ).toDouble())
        }

        // Gyroscope magnitude
        val gyroMagnitudes = readings.map {
            sqrt((it.gyroX * it.gyroX + it.gyroY * it.gyroY + it.gyroZ * it.gyroZ).toDouble())
        }

        // Speed
        val speeds = readings.map { it.speed.toDouble() }

        // Jerk (derivative of acceleration)
        val jerks = if (accMagnitudes.size > 1) {
            accMagnitudes.zipWithNext { a, b -> abs(b - a) }
        } else listOf(0.0)

        // Energy (sum of squared magnitudes)
        val energy = accMagnitudes.sumOf { it * it } / accMagnitudes.size

        // Simple dominant frequency estimation using zero-crossing rate
        val meanAcc = accMagnitudes.average()
        val zeroCrossings = accMagnitudes.zipWithNext().count {
            (it.first - meanAcc) * (it.second - meanAcc) < 0
        }
        val dominantFreq = zeroCrossings.toDouble() / (2.0 * accMagnitudes.size) * 50.0

        // Step frequency (for walking detection)
        val stepFreq = estimateStepFrequency(accMagnitudes)

        return SensorFeatures(
            accMagnitudeMean = accMagnitudes.average(),
            accMagnitudeStd = standardDeviation(accMagnitudes),
            accMagnitudeMax = accMagnitudes.maxOrNull() ?: 0.0,
            accMagnitudeMin = accMagnitudes.minOrNull() ?: 0.0,
            accMagnitudeRange = (accMagnitudes.maxOrNull() ?: 0.0) - (accMagnitudes.minOrNull() ?: 0.0),
            gyroMagnitudeMean = gyroMagnitudes.average(),
            gyroMagnitudeStd = standardDeviation(gyroMagnitudes),
            speedMean = speeds.average(),
            speedMax = speeds.maxOrNull() ?: 0.0,
            speedStd = standardDeviation(speeds),
            jerkMean = jerks.average(),
            energy = energy,
            dominantFrequency = dominantFreq,
            stepFrequency = stepFreq
        )
    }

    private fun estimateStepFrequency(magnitudes: List<Double>): Double {
        if (magnitudes.size < 10) return 0.0
        val mean = magnitudes.average()
        var peaks = 0
        for (i in 1 until magnitudes.size - 1) {
            if (magnitudes[i] > mean && magnitudes[i] > magnitudes[i - 1] && magnitudes[i] > magnitudes[i + 1]) {
                peaks++
            }
        }
        return peaks.toDouble() / magnitudes.size * 50.0 // Assuming 50Hz sampling
    }

    // ============================================
    // Classification (Rule-based + Scoring)
    // ============================================

    private fun classify(features: SensorFeatures, readings: List<SensorReading>): TransportModeResult {
        val scores = mutableMapOf<TransportMode, Float>()

        // STATIONARY: very low acceleration variance and speed
        scores[TransportMode.STATIONARY] = when {
            features.accMagnitudeStd < 0.3 && features.speedMean < 0.5 -> 0.95f
            features.accMagnitudeStd < 0.5 && features.speedMean < 1.0 -> 0.7f
            features.accMagnitudeStd < 0.8 && features.speedMean < 0.5 -> 0.5f
            else -> 0.05f
        }

        // WALKING: rhythmic pattern, 1-2 Hz step frequency, low speed
        scores[TransportMode.WALKING] = when {
            features.stepFrequency in 1.5..2.5 && features.speedMean in 1.0..7.0
                    && features.accMagnitudeStd in 1.0..5.0 -> 0.9f
            features.stepFrequency in 1.0..3.0 && features.speedMean < 8.0
                    && features.accMagnitudeStd > 0.5 -> 0.6f
            features.speedMean in 1.0..7.0 && features.accMagnitudeStd in 0.5..6.0 -> 0.4f
            else -> 0.05f
        }

        // CYCLING: moderate speed, moderate vibration, some rhythm
        scores[TransportMode.CYCLING] = when {
            features.speedMean in 8.0..25.0 && features.accMagnitudeStd in 1.0..4.0
                    && features.gyroMagnitudeStd > 0.3 -> 0.85f
            features.speedMean in 5.0..30.0 && features.accMagnitudeStd in 0.5..5.0 -> 0.5f
            else -> 0.05f
        }

        // BUS: moderate speed, stop-and-go pattern, moderate vibration
        scores[TransportMode.BUS] = when {
            features.speedMean in 10.0..50.0 && features.speedStd > 5.0
                    && features.accMagnitudeStd in 0.3..2.0 && features.jerkMean > 0.1 -> 0.85f
            features.speedMean in 5.0..60.0 && features.speedStd > 3.0
                    && features.accMagnitudeStd < 3.0 -> 0.5f
            else -> 0.05f
        }

        // CAR: higher speed, smooth acceleration, low vibration
        scores[TransportMode.CAR] = when {
            features.speedMean in 20.0..120.0 && features.accMagnitudeStd in 0.2..1.5
                    && features.speedStd < 15.0 -> 0.85f
            features.speedMean in 10.0..150.0 && features.accMagnitudeStd < 2.0 -> 0.5f
            else -> 0.05f
        }

        // TRAIN: high speed, very smooth, low vibration, consistent
        scores[TransportMode.TRAIN] = when {
            features.speedMean > 40.0 && features.accMagnitudeStd < 0.8
                    && features.speedStd < 10.0 && features.gyroMagnitudeStd < 0.3 -> 0.9f
            features.speedMean > 30.0 && features.accMagnitudeStd < 1.2
                    && features.speedStd < 15.0 -> 0.55f
            else -> 0.05f
        }

        // TRAM: moderate speed, rail vibration pattern
        scores[TransportMode.TRAM] = when {
            features.speedMean in 10.0..50.0 && features.accMagnitudeStd in 0.3..1.5
                    && features.dominantFrequency in 3.0..8.0 -> 0.8f
            features.speedMean in 5.0..60.0 && features.accMagnitudeStd < 2.0 -> 0.35f
            else -> 0.05f
        }

        // SUBWAY: similar to train but underground (no GPS speed)
        scores[TransportMode.SUBWAY] = when {
            features.speedMean < 5.0 && features.accMagnitudeStd in 0.3..1.5
                    && features.gyroMagnitudeStd < 0.5 && features.energy > 10.0 -> 0.7f
            features.accMagnitudeStd in 0.2..1.5 && features.speedMean < 10.0 -> 0.3f
            else -> 0.05f
        }

        // Normalize scores
        val totalScore = scores.values.sum()
        val probabilities = scores.mapValues { it.value / totalScore }

        val bestMode = probabilities.maxByOrNull { it.value }
        return TransportModeResult(
            mode = bestMode?.key ?: TransportMode.UNKNOWN,
            confidence = bestMode?.value ?: 0f,
            allProbabilities = probabilities
        )
    }

    // ============================================
    // Utility Functions
    // ============================================

    private fun standardDeviation(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        val mean = values.average()
        val variance = values.sumOf { (it - mean).pow(2) } / (values.size - 1)
        return sqrt(variance)
    }

    fun reset() {
        readingBuffer.clear()
    }
}