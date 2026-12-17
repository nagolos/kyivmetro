package io.github.nagolos.kyivmetro.domain

import io.github.nagolos.kyivmetro.model.MapCoordinate
import io.github.nagolos.kyivmetro.model.MetroLine
import io.github.nagolos.kyivmetro.model.MetroMapData
import io.github.nagolos.kyivmetro.model.MetroRoute
import io.github.nagolos.kyivmetro.model.MetroTransfer
import io.github.nagolos.kyivmetro.model.RouteBranchSegment
import java.util.PriorityQueue

/**
 * Finds the shortest path between two stations in [MetroMapData],
 * preserving unnamed branch bend vertices for accurate polyline rendering.
 */
object MetroRouteFinder {

    private sealed interface RouteEdge {
        val targetId: String
        val cost: Int

        data class Branch(
            override val targetId: String,
            val line: MetroLine,
            val points: List<MapCoordinate>,
            override val cost: Int = 1
        ) : RouteEdge

        data class Transfer(
            override val targetId: String,
            val transfer: MetroTransfer,
            override val cost: Int = 2
        ) : RouteEdge
    }

    private data class NodeCost(
        val stationId: String,
        val cost: Int
    ) : Comparable<NodeCost> {
        override fun compareTo(other: NodeCost): Int = cost.compareTo(other.cost)
    }

    fun findRoute(
        mapData: MetroMapData,
        startStationId: String,
        endStationId: String
    ): MetroRoute? {
        if (startStationId !in mapData.stationsById || endStationId !in mapData.stationsById) {
            return null
        }
        if (startStationId == endStationId) {
            return MetroRoute(
                stationIds = listOf(startStationId),
                branchSegments = emptyList(),
                transfers = emptyList()
            )
        }

        val adjacency = buildAdjacency(mapData)
        val distances = HashMap<String, Int>(mapData.stations.size).apply {
            put(startStationId, 0)
        }
        val previous = HashMap<String, Pair<String, RouteEdge>>(mapData.stations.size)
        val queue = PriorityQueue<NodeCost>().apply {
            add(NodeCost(startStationId, 0))
        }

        while (queue.isNotEmpty()) {
            val current = queue.poll() ?: break
            val bestKnown = distances[current.stationId] ?: Int.MAX_VALUE
            if (current.cost > bestKnown) continue
            if (current.stationId == endStationId) break

            for (edge in adjacency[current.stationId].orEmpty()) {
                val nextCost = current.cost + edge.cost
                val existingCost = distances[edge.targetId] ?: Int.MAX_VALUE
                if (nextCost < existingCost) {
                    distances[edge.targetId] = nextCost
                    previous[edge.targetId] = current.stationId to edge
                    queue.add(NodeCost(edge.targetId, nextCost))
                }
            }
        }

        if (endStationId !in previous) return null

        val edges = ArrayList<RouteEdge>()
        var cursor = endStationId
        while (cursor != startStationId) {
            val (prevStationId, edge) = previous[cursor] ?: return null
            edges.add(edge)
            cursor = prevStationId
        }
        edges.reverse()

        val stationIds = ArrayList<String>(edges.size + 1).apply {
            add(startStationId)
            edges.forEach { add(it.targetId) }
        }

        val branchSegments = mutableListOf<RouteBranchSegment>()
        val transfers = mutableListOf<MetroTransfer>()

        var activeLine: MetroLine? = null
        var activePoints = mutableListOf<MapCoordinate>()

        fun flushSegment() {
            val line = activeLine
            if (line != null && activePoints.isNotEmpty()) {
                branchSegments.add(RouteBranchSegment(line = line, points = activePoints.toList()))
            }
            activeLine = null
            activePoints = mutableListOf()
        }

        for (edge in edges) {
            when (edge) {
                is RouteEdge.Branch -> {
                    if (activeLine != edge.line) {
                        flushSegment()
                        activeLine = edge.line
                    }
                    for (point in edge.points) {
                        if (activePoints.lastOrNull() != point) {
                            activePoints.add(point)
                        }
                    }
                }
                is RouteEdge.Transfer -> {
                    flushSegment()
                    transfers.add(edge.transfer)
                }
            }
        }
        flushSegment()

        return MetroRoute(
            stationIds = stationIds,
            branchSegments = branchSegments,
            transfers = transfers
        )
    }

    private fun buildAdjacency(mapData: MetroMapData): Map<String, List<RouteEdge>> {
        val adjacency = HashMap<String, MutableList<RouteEdge>>(mapData.stations.size)

        fun addEdge(from: String, edge: RouteEdge) {
            adjacency.getOrPut(from) { mutableListOf() }.add(edge)
        }

        for (branch in mapData.branches) {
            val namedIndices = branch.points.indices.filter { branch.points[it].stationId != null }
            for (i in 0 until namedIndices.lastIndex) {
                val idxA = namedIndices[i]
                val idxB = namedIndices[i + 1]
                val idA = branch.points[idxA].stationId ?: continue
                val idB = branch.points[idxB].stationId ?: continue
                val segmentCoords = branch.points.subList(idxA, idxB + 1).map { it.position }

                addEdge(
                    idA,
                    RouteEdge.Branch(
                        targetId = idB,
                        line = branch.line,
                        points = segmentCoords
                    )
                )
                addEdge(
                    idB,
                    RouteEdge.Branch(
                        targetId = idA,
                        line = branch.line,
                        points = segmentCoords.asReversed()
                    )
                )
            }
        }

        for (transfer in mapData.transfers) {
            if (transfer.fromStationId in mapData.stationsById &&
                transfer.toStationId in mapData.stationsById
            ) {
                addEdge(
                    transfer.fromStationId,
                    RouteEdge.Transfer(targetId = transfer.toStationId, transfer = transfer)
                )
                addEdge(
                    transfer.toStationId,
                    RouteEdge.Transfer(targetId = transfer.fromStationId, transfer = transfer)
                )
            }
        }

        return adjacency
    }
}
