package com.example.transportation_optimizer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SentimentService {

    // ============================================
    // 📱 Fetch Reddit Traffic Posts
    // ============================================

    suspend fun getTrafficPosts(
        city: String = ApiConfig.DefaultLocation.CITY,
        limit: Int = 25
    ): List<RedditPost> = withContext(Dispatchers.IO) {
        val query = java.net.URLEncoder.encode("$city traffic", "UTF-8")
        val url = "${ApiConfig.BaseUrls.REDDIT}search.json" +
                "?q=$query&sort=new&limit=$limit&restrict_sr=false"

        try {
            val response = fetchJson(url)
            val posts = response.getJSONObject("data").getJSONArray("children")

            (0 until posts.length()).map { i ->
                val post = posts.getJSONObject(i).getJSONObject("data")

                val title = post.optString("title", "")
                val selftext = post.optString("selftext", "")
                val fullText = "$title $selftext"

                RedditPost(
                    title = title,
                    text = selftext,
                    subreddit = post.optString("subreddit", ""),
                    score = post.optInt("score", 0),
                    numComments = post.optInt("num_comments", 0),
                    createdUtc = post.optLong("created_utc", 0L),
                    sentiment = analyzeSentiment(fullText),
                    url = "https://reddit.com${post.optString("permalink", "")}"
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🔍 Fetch Subreddit Posts
    // ============================================

    suspend fun getSubredditPosts(
        subreddit: String = "traffic",
        limit: Int = 25
    ): List<RedditPost> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BaseUrls.REDDIT}r/$subreddit/new.json?limit=$limit"

        try {
            val response = fetchJson(url)
            val posts = response.getJSONObject("data").getJSONArray("children")

            (0 until posts.length()).map { i ->
                val post = posts.getJSONObject(i).getJSONObject("data")

                val title = post.optString("title", "")
                val selftext = post.optString("selftext", "")
                val fullText = "$title $selftext"

                RedditPost(
                    title = title,
                    text = selftext,
                    subreddit = post.optString("subreddit", ""),
                    score = post.optInt("score", 0),
                    numComments = post.optInt("num_comments", 0),
                    createdUtc = post.optLong("created_utc", 0L),
                    sentiment = analyzeSentiment(fullText),
                    url = "https://reddit.com${post.optString("permalink", "")}"
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ============================================
    // 🧠 Sentiment Analysis (Keyword-based NLP)
    // ============================================

    fun analyzeSentiment(text: String): SentimentResult {
        val lowerText = text.lowercase()

        val positiveWords = listOf(
            "good", "great", "excellent", "smooth", "clear", "fast",
            "improved", "better", "fixed", "open", "flowing", "easy",
            "love", "nice", "perfect", "wonderful", "amazing", "free",
            "quick", "efficient", "safe", "clean", "reliable", "on time"
        )

        val negativeWords = listOf(
            "bad", "terrible", "awful", "stuck", "congestion", "delay",
            "accident", "crash", "closed", "blocked", "slow", "worst",
            "hate", "horrible", "dangerous", "unsafe", "broken", "mess",
            "traffic jam", "gridlock", "construction", "detour", "backed up",
            "nightmare", "frustrated", "angry", "late", "cancelled"
        )

        val veryNegativeWords = listOf(
            "fatal", "death", "killed", "destroyed", "catastrophe",
            "disaster", "emergency", "severe", "critical", "collapsed"
        )

        val veryPositiveWords = listOf(
            "outstanding", "fantastic", "incredible", "revolutionary",
            "breakthrough", "transformed", "best ever", "record"
        )

        var score = 0.0
        var positiveCount = 0
        var negativeCount = 0

        veryPositiveWords.forEach { word ->
            if (lowerText.contains(word)) { score += 2.0; positiveCount++ }
        }
        positiveWords.forEach { word ->
            if (lowerText.contains(word)) { score += 1.0; positiveCount++ }
        }
        negativeWords.forEach { word ->
            if (lowerText.contains(word)) { score -= 1.0; negativeCount++ }
        }
        veryNegativeWords.forEach { word ->
            if (lowerText.contains(word)) { score -= 2.0; negativeCount++ }
        }

        val totalWords = lowerText.split("\\s+".toRegex()).size
        val normalizedScore = if (totalWords > 0) {
            (score / totalWords * 10).coerceIn(-1.0, 1.0)
        } else 0.0

        val sentiment = when {
            normalizedScore > 0.5 -> SentimentType.VERY_POSITIVE
            normalizedScore > 0.1 -> SentimentType.POSITIVE
            normalizedScore < -0.5 -> SentimentType.VERY_NEGATIVE
            normalizedScore < -0.1 -> SentimentType.NEGATIVE
            else -> SentimentType.NEUTRAL
        }

        return SentimentResult(
            score = normalizedScore,
            type = sentiment,
            positiveCount = positiveCount,
            negativeCount = negativeCount,
            keywords = extractKeywords(lowerText)
        )
    }

    // ============================================
    // 🏷️ Extract Traffic Keywords
    // ============================================

    private fun extractKeywords(text: String): List<String> {
        val trafficKeywords = listOf(
            "traffic", "congestion", "accident", "construction", "delay",
            "road work", "closure", "detour", "rush hour", "commute",
            "highway", "interstate", "freeway", "intersection", "signal",
            "speed limit", "parking", "transit", "bus", "train", "subway",
            "bike lane", "pedestrian", "crosswalk", "bridge", "tunnel"
        )

        return trafficKeywords.filter { text.contains(it) }
    }

    // ============================================
    // 📊 Aggregate Sentiment Analysis
    // ============================================

    fun aggregateSentiment(posts: List<RedditPost>): Map<String, Any> {
        if (posts.isEmpty()) return mapOf(
            "averageScore" to 0.0,
            "overallSentiment" to "No Data",
            "totalPosts" to 0
        )

        val avgScore = posts.map { it.sentiment.score }.average()
        val sentimentCounts = posts.groupBy { it.sentiment.type }

        val topKeywords = posts
            .flatMap { it.sentiment.keywords }
            .groupBy { it }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { "${it.key} (${it.value})" }

        val overallSentiment = when {
            avgScore > 0.3 -> "Positive 😊"
            avgScore > 0.0 -> "Slightly Positive 🙂"
            avgScore > -0.3 -> "Slightly Negative 😐"
            else -> "Negative 😟"
        }

        return mapOf(
            "averageScore" to avgScore,
            "overallSentiment" to overallSentiment,
            "totalPosts" to posts.size,
            "veryPositive" to (sentimentCounts[SentimentType.VERY_POSITIVE]?.size ?: 0),
            "positive" to (sentimentCounts[SentimentType.POSITIVE]?.size ?: 0),
            "neutral" to (sentimentCounts[SentimentType.NEUTRAL]?.size ?: 0),
            "negative" to (sentimentCounts[SentimentType.NEGATIVE]?.size ?: 0),
            "veryNegative" to (sentimentCounts[SentimentType.VERY_NEGATIVE]?.size ?: 0),
            "topKeywords" to topKeywords
        )
    }

    // ============================================
    // 🛠️ HTTP Helper & Data Classes
    // ============================================

    private fun fetchJson(urlString: String): JSONObject {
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
// 📦 Data Models for Sentiment
// ============================================

data class RedditPost(
    val title: String,
    val text: String,
    val subreddit: String,
    val score: Int,
    val numComments: Int,
    val createdUtc: Long,
    val sentiment: SentimentResult,
    val url: String
)

data class SentimentResult(
    val score: Double,
    val type: SentimentType,
    val positiveCount: Int,
    val negativeCount: Int,
    val keywords: List<String>
)

enum class SentimentType {
    VERY_POSITIVE, POSITIVE, NEUTRAL, NEGATIVE, VERY_NEGATIVE
}