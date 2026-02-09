package com.example.transportation_optimizer.algorithm

import com.example.transportation_optimizer.model.*
import java.util.PriorityQueue

/**
 * Graph algorithms for transportation network analysis.
 * Implements Dijkstra, Betweenness Centrality, and Traffic Assignment.
 */
class NetworkAnalyzer {

    // ============================================
    // Dijkstra's Shortest Path
    // ============================================

    fun dijkstra(
        network: TransportNetwork,
        sourceId: String,
        targetId: String? = null
    ): Map<String, Pair<Double, List<String>>> {
        val adjacency = buildAdjacencyList(network)
        val distances = mutableMapOf<String, Double>()
        val previous = mutableMapOf<String, String?>()
        val visited = mutableSetOf<String>()

        for (node in network.nodes) {
            distances[node.id] = Double.MAX_VALUE
            previous[node.id] = null
        }
        distances[sourceId] = 0.0

        val pq = PriorityQueue<Pair<String, Double>>(compareBy { it.second })
        pq.add(Pair(sourceId, 0.0))

        while (pq.isNotEmpty()) {
            val (current, dist) = pq.poll() ?: break
            if (current in visited) continue
            visited.add(current)

            if (current == targetId) break

            adjacency[current]?.forEach { (neighbor, weight) ->
                val newDist = dist + weight
                if (newDist < (distances[neighbor] ?: Double.MAX_VALUE)) {
                    distances[neighbor] = newDist
                    previous[neighbor] = current
                    pq.add(Pair(neighbor, newDist))
                }
            }
        }

        // Reconstruct paths
        val results = mutableMapOf<String, Pair<Double, List<String>>>()
        for (node in network.nodes) {
            val path = reconstructPath(previous, sourceId, node.id)
            results[node.id] = Pair(distances[node.id] ?: Double.MAX_VALUE, path)
        }
        return results
    }

    private fun reconstructPath(
        previous: Map<String, String?>,
        source: String,
        target: String
    ): List<String> {
        val path = mutableListOf<String>()
        var current: String? = target
        while (current != null) {
            path.add(0, current)
            if (current == source) break
            current = previous[current]
        }
        return if (path.firstOrNull() == source) path else emptyList()
    }

    // ============================================
    // Betweenness Centrality
    // ============================================

    fun betweennessCentrality(network: TransportNetwork): Map<String, Double> {
        val centrality = mutableMapOf<String, Double>()
        network.nodes.forEach { centrality[it.id] = 0.0 }

        for (source in network.nodes) {
            val results = dijkstra(network, source.id)
            for (target in network.nodes) {
                if (source.id == target.id) continue
                val path = results[target.id]?.second ?: continue
                // Each intermediate node gets credit
                for (i in 1 until path.size - 1) {
                    centrality[path[i]] = (centrality[path[i]] ?: 0.0) + 1.0
                }
            }
        }

        // Normalize
        val n = network.nodes.size
        val normFactor = if (n > 2) ((n - 1) * (n - 2)).toDouble() else 1.0
        centrality.forEach { (k, v) -> centrality[k] = v / normFactor }

        return centrality
    }

    // ============================================
    // Network Statistics
    // ============================================

    fun calculateNetworkStats(network: TransportNetwork): Map<String, Any> {
        val adjacency = buildAdjacencyList(network)
        val degrees = network.nodes.map { node ->
            adjacency[node.id]?.size ?: 0
        }

        val totalCapacity = network.edges.sumOf { it.capacity }
        val totalDistance = network.edges.sumOf { it.distance }
        val avgDegree = if (degrees.isNotEmpty()) degrees.average() else 0.0

        return mapOf(
            "nodeCount" to network.nodes.size,
            "edgeCount" to network.edges.size,
            "avgDegree" to "%.2f".format(avgDegree),
            "maxDegree" to (degrees.maxOrNull() ?: 0),
            "totalCapacity" to "%.1f".format(totalCapacity),
            "totalDistance" to "%.1f km".format(totalDistance),
            "density" to "%.4f".format(
                if (network.nodes.size > 1)
                    network.edges.size.toDouble() / (network.nodes.size * (network.nodes.size - 1))
                else 0.0
            ),
            "isConnected" to isConnected(network)
        )
    }

    fun isConnected(network: TransportNetwork): Boolean {
        if (network.nodes.isEmpty()) return true
        val visited = mutableSetOf<String>()
        val adjacency = buildAdjacencyList(network)
        val queue = ArrayDeque<String>()
        queue.add(network.nodes.first().id)
        visited.add(network.nodes.first().id)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            adjacency[current]?.forEach { (neighbor, _) ->
                if (neighbor !in visited) {
                    visited.add(neighbor)
                    queue.add(neighbor)
                }
            }
        }
        return visited.size == network.nodes.size
    }

    // ============================================
    // Traffic Assignment (BPR Function)
    // ============================================

    fun calculateTravelTime(edge: NetworkEdge): Double {
        // Bureau of Public Roads (BPR) function
        // t = t0 * (1 + alpha * (flow/capacity)^beta)
        val alpha = 0.15
        val beta = 4.0
        val ratio = if (edge.capacity > 0) edge.currentFlow / edge.capacity else 0.0
        return edge.freeFlowTime * (1 + alpha * Math.pow(ratio, beta))
    }

    fun getCongestionLevel(edge: NetworkEdge): CongestionLevel {
        val ratio = if (edge.capacity > 0) edge.currentFlow / edge.capacity else 0.0
        return when {
            ratio < 0.3 -> CongestionLevel.FREE_FLOW
            ratio < 0.6 -> CongestionLevel.LIGHT
            ratio < 0.8 -> CongestionLevel.MODERATE
            ratio < 1.0 -> CongestionLevel.HEAVY
            else -> CongestionLevel.SEVERE
        }
    }

    // ============================================
    // Helper: Build Adjacency List
    // ============================================

    private fun buildAdjacencyList(
        network: TransportNetwork
    ): Map<String, List<Pair<String, Double>>> {
        val adj = mutableMapOf<String, MutableList<Pair<String, Double>>>()
        for (node in network.nodes) {
            adj[node.id] = mutableListOf()
        }
        for (edge in network.edges) {
            adj.getOrPut(edge.fromNode) { mutableListOf() }
                .add(Pair(edge.toNode, edge.distance))
            // Undirected
            adj.getOrPut(edge.toNode) { mutableListOf() }
                .add(Pair(edge.fromNode, edge.distance))
        }
        return adj
    }
}