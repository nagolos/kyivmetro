package io.github.nagolos.kyivmetro

import io.github.nagolos.kyivmetro.data.KyivMetroData
import io.github.nagolos.kyivmetro.domain.MetroRouteFinder
import io.github.nagolos.kyivmetro.model.MapCoordinate
import io.github.nagolos.kyivmetro.model.MetroLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroRouteFinderTest {

    private val mapData = KyivMetroData.mapData

    @Test
    fun sameStation_returnsSingleStationWithNoSegments() {
        val route = MetroRouteFinder.findRoute(mapData, "universytet", "universytet")
        assertNotNull(route)
        assertEquals(listOf("universytet"), route!!.stationIds)
        assertTrue(route.branchSegments.isEmpty())
        assertTrue(route.transfers.isEmpty())
    }

    @Test
    fun sameLineForwardAndReverse_produceReversedStations() {
        val forward = MetroRouteFinder.findRoute(mapData, "vokzalna", "khreshchatyk")
        val reverse = MetroRouteFinder.findRoute(mapData, "khreshchatyk", "vokzalna")

        assertNotNull(forward)
        assertNotNull(reverse)
        assertEquals(
            listOf("vokzalna", "universytet", "teatralna", "khreshchatyk"),
            forward!!.stationIds
        )
        assertEquals(forward.stationIds.asReversed(), reverse!!.stationIds)
        assertEquals(1, forward.branchSegments.size)
        assertEquals(MetroLine.RED, forward.branchSegments.single().line)
        assertTrue(forward.transfers.isEmpty())
    }

    @Test
    fun blueAndGreenSegments_preserveUnnamedBendCoordinates() {
        val blueRoute = MetroRouteFinder.findRoute(
            mapData,
            "ploshcha_ukrainskykh_heroiv",
            "olimpiiska"
        )
        assertNotNull(blueRoute)
        assertEquals(
            listOf(
                MapCoordinate(505f, 522f),
                MapCoordinate(476f, 551f),
                MapCoordinate(476f, 574f)
            ),
            blueRoute!!.branchSegments.single().points
        )

        val greenRoute = MetroRouteFinder.findRoute(
            mapData,
            "palats_sportu",
            "klovska"
        )
        assertNotNull(greenRoute)
        assertEquals(
            listOf(
                MapCoordinate(534f, 522f),
                MapCoordinate(566f, 554f),
                MapCoordinate(566f, 574f)
            ),
            greenRoute!!.branchSegments.single().points
        )
    }

    @Test
    fun crossLineRoutes_traverseAllThreeInterchanges() {
        val redToGreen = MetroRouteFinder.findRoute(mapData, "universytet", "pecherska")
        assertNotNull(redToGreen)
        assertEquals(1, redToGreen!!.transfers.size)
        assertEquals(
            listOf("universytet", "teatralna", "zoloti_vorota", "palats_sportu", "klovska", "pecherska"),
            redToGreen.stationIds
        )
        assertEquals(listOf(MetroLine.RED, MetroLine.GREEN), redToGreen.branchSegments.map { it.line })

        val redToBlue = MetroRouteFinder.findRoute(mapData, "vokzalna", "obolon")
        assertNotNull(redToBlue)
        assertEquals(1, redToBlue!!.transfers.size)
        assertTrue("khreshchatyk" in redToBlue.stationIds)
        assertTrue("maidan_nezalezhnosti" in redToBlue.stationIds)

        val blueToGreen = MetroRouteFinder.findRoute(mapData, "olimpiiska", "klovska")
        assertNotNull(blueToGreen)
        assertEquals(1, blueToGreen!!.transfers.size)
        assertEquals(
            listOf("olimpiiska", "ploshcha_ukrainskykh_heroiv", "palats_sportu", "klovska"),
            blueToGreen.stationIds
        )
        assertEquals(listOf(MetroLine.BLUE, MetroLine.GREEN), blueToGreen.branchSegments.map { it.line })
    }

    @Test
    fun unknownStationId_returnsNull() {
        assertNull(MetroRouteFinder.findRoute(mapData, "unknown_station", "universytet"))
        assertNull(MetroRouteFinder.findRoute(mapData, "universytet", "unknown_station"))
    }
}
