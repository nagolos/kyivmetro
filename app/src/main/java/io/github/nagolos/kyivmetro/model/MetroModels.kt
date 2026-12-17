package io.github.nagolos.kyivmetro.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.nagolos.kyivmetro.R

enum class MetroLine(
    val color: Color,
    @param:StringRes val labelRes: Int
) {
    RED(Color(0xFFE57373), R.string.line_red),
    GREEN(Color(0xFF81C784), R.string.line_green),
    BLUE(Color(0xFF2196F3), R.string.line_blue)
}

enum class LabelPlacement {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

data class MapCoordinate(
    val x: Float,
    val y: Float
)

data class MetroStation(
    val id: String,
    @param:StringRes val nameRes: Int,
    val line: MetroLine,
    val position: MapCoordinate,
    val labelPlacement: LabelPlacement = LabelPlacement.RIGHT
)

data class BranchPoint(
    val position: MapCoordinate,
    val stationId: String? = null
)

data class MetroBranch(
    val line: MetroLine,
    val points: List<BranchPoint>
)

data class MetroTransfer(
    val fromStationId: String,
    val toStationId: String,
    val from: MapCoordinate,
    val to: MapCoordinate
)

data class MapBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
) {
    val width: Float get() = maxX - minX
    val height: Float get() = maxY - minY
    val centerX: Float get() = (minX + maxX) / 2f
    val centerY: Float get() = (minY + maxY) / 2f
}

data class MetroMapData(
    val branches: List<MetroBranch>,
    val stations: List<MetroStation>,
    val transfers: List<MetroTransfer>
) {
    val stationsById: Map<String, MetroStation> = stations.associateBy { it.id }

    val transferStationIds: Set<String> = transfers
        .flatMap { listOf(it.fromStationId, it.toStationId) }
        .toSet()

    fun stationsForLine(line: MetroLine): List<MetroStation> =
        stations.filter { it.line == line }

    val bounds: MapBounds by lazy {
        val allCoords = buildList {
            branches.forEach { branch ->
                branch.points.forEach { add(it.position) }
            }
            transfers.forEach { transfer ->
                add(transfer.from)
                add(transfer.to)
            }
        }
        if (allCoords.isEmpty()) {
            MapBounds(0f, 0f, 0f, 0f)
        } else {
            MapBounds(
                minX = allCoords.minOf { it.x },
                maxX = allCoords.maxOf { it.x },
                minY = allCoords.minOf { it.y },
                maxY = allCoords.maxOf { it.y }
            )
        }
    }
}

data class RouteBranchSegment(
    val line: MetroLine,
    val points: List<MapCoordinate>
)

data class MetroRoute(
    val stationIds: List<String>,
    val branchSegments: List<RouteBranchSegment>,
    val transfers: List<MetroTransfer>
)
