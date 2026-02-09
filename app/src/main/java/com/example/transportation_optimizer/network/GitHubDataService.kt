package com.example.transportation_optimizer.network

import com.example.transportation_optimizer.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object GitHubDataService {

    // ============================================
    // 🏙️ Sioux Falls Network (Classic OR benchmark)
    // ============================================

    suspend fun getSiouxFallsNetwork(): TransportNetwork? = withContext(Dispatchers.IO) {
        val nodesUrl = "${ApiConfig.BaseUrls.GITHUB_RAW}bstabler/TransportationNetworks/master/SiouxFalls/SiouxFalls_node.tntp"
        val linksUrl = "${ApiConfig.BaseUrls.GITHUB_RAW}bstabler/TransportationNetworks/master/SiouxFalls/SiouxFalls_net.tntp"

        try {
            val nodesText = fetchText(nodesUrl)
            val linksText = fetchText(linksUrl)

            val nodes = parseNodes(nodesText)
            val links = parseLinks(linksText)

            TransportNetwork(
                name = "Sioux Falls",
                nodes = nodes,
                edges = links,
                metadata = mapOf(
                    "source" to "Transportation Networks Library (GitHub)",
                    "type" to "Urban Road Network",
                    "benchmark" to "Classic Traffic Assignment",
                    "nodes" to nodes.size.toString(),
                    "links" to links.size.toString()
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 🏙️ Chicago Sketch Network
    // ============================================

    suspend fun getChicagoSketchNetwork(): TransportNetwork? = withContext(Dispatchers.IO) {
        val nodesUrl = "${ApiConfig.BaseUrls.GITHUB_RAW}bstabler/TransportationNetworks/master/ChicagoSketch/ChicagoSketch_node.tntp"
        val linksUrl = "${ApiConfig.BaseUrls.GITHUB_RAW}bstabler/TransportationNetworks/master/ChicagoSketch/ChicagoSketch_net.tntp"

        try {
            val nodesText = fetchText(nodesUrl)
            val linksText = fetchText(linksUrl)

            val nodes = parseNodes(nodesText)
            val links = parseLinks(linksText)

            TransportNetwork(
                name = "Chicago Sketch",
                nodes = nodes,
                edges = links,
                metadata = mapOf(
                    "source" to "Transportation Networks Library (GitHub)",
                    "type" to "Urban Road Network",
                    "benchmark" to "Large-scale Traffic Assignment",
                    "nodes" to nodes.size.toString(),
                    "links" to links.size.toString()
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 🏙️ Anaheim Network
    // ============================================

    suspend fun getAnaheimNetwork(): TransportNetwork? = withContext(Dispatchers.IO) {
        val nodesUrl = "${ApiConfig.BaseUrls.GITHUB_RAW}bstabler/TransportationNetworks/master/Anaheim/Anaheim_node.tntp"
        val linksUrl = "${ApiConfig.BaseUrls.GITHUB_RAW}bstabler/TransportationNetworks/master/Anaheim/Anaheim_net.tntp"

        try {
            val nodesText = fetchText(nodesUrl)
            val linksText = fetchText(linksUrl)

            val nodes = parseNodes(nodesText)
            val links = parseLinks(linksText)

            TransportNetwork(
                name = "Anaheim",
                nodes = nodes,
                edges = links,
                metadata = mapOf(
                    "source" to "Transportation Networks Library (GitHub)",
                    "type" to "Urban Road Network",
                    "nodes" to nodes.size.toString(),
                    "links" to links.size.toString()
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================
    // 📋 Get Available Networks List
    // ============================================

    fun getAvailableNetworks(): List<Map<String, String>> {
        return listOf(
            mapOf(
                "name" to "Sioux Falls",
                "nodes" to "24",
                "links" to "76",
                "description" to "Classic benchmark network for traffic assignment",
                "difficulty" to "Small"
            ),
            mapOf(
                "name" to "Chicago Sketch",
                "nodes" to "933",
                "links" to "2950",
                "description" to "Medium-scale urban network",
                "difficulty" to "Medium"
            ),
            mapOf(
                "name" to "Anaheim",
                "nodes" to "416",
                "links" to "914",
                "description" to "California urban road network",
                "difficulty" to "Medium"
            )
        )
    }

    // ============================================
    // 🔧 TNTP File Parsers
    // ============================================

    private fun parseNodes(text: String): List<NetworkNode> {
        val nodes = mutableListOf<NetworkNode>()
        var dataStarted = false

        text.lines().forEach { line ->
            val trimmed = line.trim()

            if (trimmed.isEmpty() || trimmed.startsWith("~") || trimmed.startsWith("<")) {
                if (trimmed.startsWith("~")) dataStarted = true
                return@forEach
            }

            if (dataStarted) {
                val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                if (parts.size >= 3) {
                    try {
                        nodes.add(
                            NetworkNode(
                                id = parts[0],
                                x = parts[1].toDouble(),
                                y = parts[2].toDouble(),
                                name = "Node ${parts[0]}"
                            )
                        )
                    } catch (e: NumberFormatException) {
                        // Skip malformed lines
                    }
                }
            }
        }

        // If no ~ header found, try parsing all numeric lines
        if (nodes.isEmpty()) {
            text.lines().forEach { line ->
                val parts = line.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
                if (parts.size >= 3) {
                    try {
                        parts[0].toInt() // Verify first column is a number
                        nodes.add(
                            NetworkNode(
                                id = parts[0],
                                x = parts[1].toDouble(),
                                y = parts[2].toDouble(),
                                name = "Node ${parts[0]}"
                            )
                        )
                    } catch (e: NumberFormatException) {
                        // Skip non-numeric lines
                    }
                }
            }
        }

        return nodes
    }

    private fun parseLinks(text: String): List<NetworkEdge> {
        val links = mutableListOf<NetworkEdge>()
        var dataStarted = false

        text.lines().forEach { line ->
            val trimmed = line.trim()

            if (trimmed.isEmpty() || trimmed.startsWith("<") || trimmed.startsWith("~")) {
                if (trimmed.startsWith("~")) dataStarted = true
                return@forEach
            }

            if (dataStarted) {
                // TNTP format: init_node  term_node  capacity  length  free_flow_time  ...
                val parts = trimmed.split("\\s+".toRegex())
                    .filter { it.isNotEmpty() }
                    .map { it.replace(";", "") }

                if (parts.size >= 5) {
                    try {
                        links.add(
                            NetworkEdge(
                                id = "${parts[0]}_${parts[1]}",
                                fromNode = parts[0],
                                toNode = parts[1],
                                capacity = parts[2].toDouble(),
                                distance = parts[3].toDouble(),
                                freeFlowTime = parts[4].toDouble(),
                                speedLimit = if (parts[4].toDouble() > 0) {
                                    parts[3].toDouble() / parts[4].toDouble() * 60.0
                                } else 0.0
                            )
                        )
                    } catch (e: NumberFormatException) {
                        // Skip malformed lines
                    }
                }
            }
        }

        return links
    }

    // ============================================
    // 🛠️ HTTP Helper
    // ============================================

    private fun fetchText(urlString: String): String {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = (ApiConfig.Limits.CONNECT_TIMEOUT_SECONDS * 1000).toInt()
        connection.readTimeout = (ApiConfig.Limits.REQUEST_TIMEOUT_SECONDS * 1000).toInt()
        connection.setRequestProperty("User-Agent", "TransportOptimizer/1.0")

        return try {
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().readText()
            } else {
                throw Exception("HTTP $responseCode")
            }
        } finally {
            connection.disconnect()
        }
    }
}

// ============================================
// 📦 Network Data Models
// ============================================

