package io.github.nagolos.kyivmetro

import io.github.nagolos.kyivmetro.data.KyivMetroData
import io.github.nagolos.kyivmetro.model.MapCoordinate
import io.github.nagolos.kyivmetro.model.MetroLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class KyivMetroDataTest {

    private val mapData = KyivMetroData.mapData

    @Test
    fun branchesAndStationCounts_matchKyivMetro() {
        assertEquals(3, mapData.branches.size)
        assertEquals(18, mapData.stationsForLine(MetroLine.RED).size)
        assertEquals(18, mapData.stationsForLine(MetroLine.BLUE).size)
        assertEquals(16, mapData.stationsForLine(MetroLine.GREEN).size)
        assertEquals(52, mapData.stations.size)
    }

    @Test
    fun allStationIds_areUnique() {
        val uniqueIds = mapData.stations.map { it.id }.toSet()
        assertEquals(mapData.stations.size, uniqueIds.size)
    }

    @Test
    fun branches_preserveSchematicBendVerticesAndOctilinearSegments() {
        val redBends = mapData.branches.first { it.line == MetroLine.RED }.points.filter { it.stationId == null }
        val blueBends = mapData.branches.first { it.line == MetroLine.BLUE }.points.filter { it.stationId == null }
        val greenBends = mapData.branches.first { it.line == MetroLine.GREEN }.points.filter { it.stationId == null }

        assertEquals(4, redBends.size)
        assertEquals(4, blueBends.size)
        assertEquals(6, greenBends.size)
        assertTrue(blueBends.any { it.position == MapCoordinate(476f, 551f) })
        assertTrue(greenBends.any { it.position == MapCoordinate(566f, 554f) })

        for (branch in mapData.branches) {
            for ((a, b) in branch.points.zipWithNext()) {
                val dx = abs(b.position.x - a.position.x)
                val dy = abs(b.position.y - a.position.y)
                assertTrue(
                    "Non-octilinear segment on ${branch.line}: ${a.position} -> ${b.position}",
                    dx == 0f || dy == 0f || dx == dy
                )
            }
        }
    }

    @Test
    fun transfers_referenceValidStationsOnDistinctLines() {
        assertEquals(3, mapData.transfers.size)
        for (transfer in mapData.transfers) {
            val fromStation = mapData.stationsById[transfer.fromStationId]
            val toStation = mapData.stationsById[transfer.toStationId]
            assertNotNull(fromStation)
            assertNotNull(toStation)
            assertNotEquals(fromStation!!.line, toStation!!.line)
        }
    }

    @Test
    fun bounds_matchNormalizedMapCoordinates() {
        val bounds = mapData.bounds
        assertEquals(81f, bounds.minX, 0.001f)
        assertEquals(913f, bounds.maxX, 0.001f)
        assertEquals(72f, bounds.minY, 0.001f)
        assertEquals(829f, bounds.maxY, 0.001f)
        assertTrue(bounds.width > 0f && bounds.height > 0f)
    }
}
