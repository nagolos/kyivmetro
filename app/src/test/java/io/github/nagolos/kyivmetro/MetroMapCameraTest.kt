package io.github.nagolos.kyivmetro

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import io.github.nagolos.kyivmetro.data.KyivMetroData
import io.github.nagolos.kyivmetro.domain.MetroRouteFinder
import io.github.nagolos.kyivmetro.model.MapCoordinate
import io.github.nagolos.kyivmetro.ui.AUTO_FIT_MAX_ZOOM
import io.github.nagolos.kyivmetro.ui.HIGHLIGHTED_LABEL_MAX_FONT_SP
import io.github.nagolos.kyivmetro.ui.HIGHLIGHTED_LABEL_MIN_FONT_SP
import io.github.nagolos.kyivmetro.ui.MAX_ZOOM
import io.github.nagolos.kyivmetro.ui.MIN_ZOOM
import io.github.nagolos.kyivmetro.ui.MapCameraState
import io.github.nagolos.kyivmetro.ui.REGULAR_LABEL_MAX_FONT_SP
import io.github.nagolos.kyivmetro.ui.REGULAR_LABEL_MIN_FONT_SP
import io.github.nagolos.kyivmetro.ui.calculateAutoFitCamera
import io.github.nagolos.kyivmetro.ui.calculateLabelFontSizeSp
import io.github.nagolos.kyivmetro.ui.calculateMapFitScale
import io.github.nagolos.kyivmetro.ui.clampMapPan
import io.github.nagolos.kyivmetro.ui.shouldAutoHideNavigationPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroMapCameraTest {

    private val mapData = KyivMetroData.mapData
    private val portraitViewport = IntSize(1080, 1320)

    private fun projectToScreen(
        coord: MapCoordinate,
        camera: MapCameraState,
        viewportSize: IntSize
    ): Offset {
        val bounds = mapData.bounds
        val fitScale = calculateMapFitScale(bounds, viewportSize)
        val totalScale = fitScale * camera.zoom
        return Offset(
            x = viewportSize.width / 2f + (coord.x - bounds.centerX) * totalScale + camera.pan.x,
            y = viewportSize.height / 2f + (coord.y - bounds.centerY) * totalScale + camera.pan.y
        )
    }

    private fun assertInsideViewportWithMargin(
        stationId: String,
        camera: MapCameraState,
        viewportSize: IntSize,
        marginPx: Float = 40f
    ) {
        val station = mapData.stationsById.getValue(stationId)
        val screen = projectToScreen(station.position, camera, viewportSize)
        assertTrue(
            "Expected $stationId x=${screen.x} within [$marginPx, ${viewportSize.width - marginPx}]",
            screen.x >= marginPx && screen.x <= viewportSize.width - marginPx
        )
        assertTrue(
            "Expected $stationId y=${screen.y} within [$marginPx, ${viewportSize.height - marginPx}]",
            screen.y >= marginPx && screen.y <= viewportSize.height - marginPx
        )
    }

    @Test
    fun midRangeRoute_zoomsInAndFitsAllRouteStations() {
        val route = MetroRouteFinder.findRoute(mapData, "universytet", "pecherska")
        val camera = calculateAutoFitCamera(
            mapData = mapData,
            originStationId = "universytet",
            destinationStationId = "pecherska",
            activeRoute = route,
            viewportSize = portraitViewport
        )
        assertNotNull(camera)
        assertTrue("Expected zoom > 1.5f, got ${camera!!.zoom}", camera.zoom > 1.5f)
        for (stationId in route!!.stationIds) {
            assertInsideViewportWithMargin(stationId, camera, portraitViewport)
        }
    }

    @Test
    fun fullSpanRoute_zoomsOutToMinZoomAndFitsBothStations() {
        val route = MetroRouteFinder.findRoute(mapData, "akademmistechko", "lisova")
        val camera = calculateAutoFitCamera(
            mapData = mapData,
            originStationId = "akademmistechko",
            destinationStationId = "lisova",
            activeRoute = route,
            viewportSize = portraitViewport
        )
        assertNotNull(camera)
        assertEquals(MIN_ZOOM, camera!!.zoom, 0.001f)
        assertInsideViewportWithMargin("akademmistechko", camera, portraitViewport)
        assertInsideViewportWithMargin("lisova", camera, portraitViewport)
    }

    @Test
    fun extremeCornerPairs_zoomInAndKeepBothStationsWithinMargins() {
        val cornerPairs = listOf(
            "akademmistechko" to "zhytomyrska",
            "boryspilska" to "chervonyi_khutir",
            "heroiv_dnipra" to "minska",
            "ipodrom" to "teremky"
        )
        for ((fromId, toId) in cornerPairs) {
            val route = MetroRouteFinder.findRoute(mapData, fromId, toId)
            val camera = calculateAutoFitCamera(
                mapData = mapData,
                originStationId = fromId,
                destinationStationId = toId,
                activeRoute = route,
                viewportSize = portraitViewport
            )
            assertNotNull(camera)
            assertTrue("Expected zoom > 1.5f for $fromId -> $toId", camera!!.zoom > 1.5f)
            assertInsideViewportWithMargin(fromId, camera, portraitViewport)
            assertInsideViewportWithMargin(toId, camera, portraitViewport)
        }
    }

    @Test
    fun sameStation_zoomsToAutoFitMaxAndFitsInViewport() {
        val route = MetroRouteFinder.findRoute(mapData, "lisova", "lisova")
        val camera = calculateAutoFitCamera(
            mapData = mapData,
            originStationId = "lisova",
            destinationStationId = "lisova",
            activeRoute = route,
            viewportSize = portraitViewport
        )
        assertNotNull(camera)
        assertEquals(AUTO_FIT_MAX_ZOOM, camera!!.zoom, 0.001f)
        assertInsideViewportWithMargin("lisova", camera, portraitViewport)
    }

    @Test
    fun landscapeViewport_fitsRouteVerticallyWithinMargins() {
        val landscapeViewport = IntSize(1920, 520)
        val route = MetroRouteFinder.findRoute(mapData, "universytet", "pecherska")
        val camera = calculateAutoFitCamera(
            mapData = mapData,
            originStationId = "universytet",
            destinationStationId = "pecherska",
            activeRoute = route,
            viewportSize = landscapeViewport
        )
        assertNotNull(camera)
        assertTrue(camera!!.zoom > 1.5f)
        assertInsideViewportWithMargin("universytet", camera, landscapeViewport)
        assertInsideViewportWithMargin("pecherska", camera, landscapeViewport)
    }

    @Test
    fun invalidStationOrZeroViewport_returnsNull() {
        assertNull(
            calculateAutoFitCamera(
                mapData = mapData,
                originStationId = "unknown",
                destinationStationId = "pecherska",
                activeRoute = null,
                viewportSize = portraitViewport
            )
        )
        assertNull(
            calculateAutoFitCamera(
                mapData = mapData,
                originStationId = "universytet",
                destinationStationId = "pecherska",
                activeRoute = null,
                viewportSize = IntSize.Zero
            )
        )
    }

    @Test
    fun clampMapPan_returnsZeroAtMinZoom() {
        val clamped = clampMapPan(
            pan = Offset(250f, -180f),
            zoom = MIN_ZOOM,
            mapBounds = mapData.bounds,
            viewportSize = portraitViewport
        )
        assertEquals(Offset.Zero, clamped)
    }

    @Test
    fun labelFontSize_clampsToMinAndMaxAndScalesMonotonicallyWithZoom() {
        assertEquals(
            REGULAR_LABEL_MIN_FONT_SP,
            calculateLabelFontSizeSp(MIN_ZOOM, REGULAR_LABEL_MIN_FONT_SP, REGULAR_LABEL_MAX_FONT_SP),
            0.001f
        )
        assertEquals(
            REGULAR_LABEL_MIN_FONT_SP,
            calculateLabelFontSizeSp(0.5f, REGULAR_LABEL_MIN_FONT_SP, REGULAR_LABEL_MAX_FONT_SP),
            0.001f
        )
        assertEquals(
            HIGHLIGHTED_LABEL_MIN_FONT_SP,
            calculateLabelFontSizeSp(MIN_ZOOM, HIGHLIGHTED_LABEL_MIN_FONT_SP, HIGHLIGHTED_LABEL_MAX_FONT_SP),
            0.001f
        )
        assertEquals(
            REGULAR_LABEL_MAX_FONT_SP,
            calculateLabelFontSizeSp(MAX_ZOOM, REGULAR_LABEL_MIN_FONT_SP, REGULAR_LABEL_MAX_FONT_SP),
            0.001f
        )
        assertEquals(
            REGULAR_LABEL_MAX_FONT_SP,
            calculateLabelFontSizeSp(6.0f, REGULAR_LABEL_MIN_FONT_SP, REGULAR_LABEL_MAX_FONT_SP),
            0.001f
        )
        assertEquals(
            HIGHLIGHTED_LABEL_MAX_FONT_SP,
            calculateLabelFontSizeSp(MAX_ZOOM, HIGHLIGHTED_LABEL_MIN_FONT_SP, HIGHLIGHTED_LABEL_MAX_FONT_SP),
            0.001f
        )

        val zoomSteps = listOf(1.0f, 1.8f, 2.75f, 3.8f, MAX_ZOOM)
        val regularSizes = zoomSteps.map {
            calculateLabelFontSizeSp(it, REGULAR_LABEL_MIN_FONT_SP, REGULAR_LABEL_MAX_FONT_SP)
        }
        val highlightedSizes = zoomSteps.map {
            calculateLabelFontSizeSp(it, HIGHLIGHTED_LABEL_MIN_FONT_SP, HIGHLIGHTED_LABEL_MAX_FONT_SP)
        }

        for (i in 0 until zoomSteps.lastIndex) {
            assertTrue(regularSizes[i] < regularSizes[i + 1])
            assertTrue(highlightedSizes[i] < highlightedSizes[i + 1])
        }
        for (i in zoomSteps.indices) {
            assertTrue(highlightedSizes[i] >= regularSizes[i])
        }
        assertTrue(highlightedSizes.last() > regularSizes.last())
    }

    @Test
    fun shouldAutoHideNavigationPanel_returnsFalseAtMinZoomEvenForFullSpanStations() {
        assertFalse(
            shouldAutoHideNavigationPanel(
                mapData = mapData,
                originStationId = "akademmistechko",
                destinationStationId = "lisova",
                camera = MapCameraState(zoom = MIN_ZOOM, pan = Offset.Zero),
                viewportSize = portraitViewport
            )
        )
    }

    @Test
    fun shouldAutoHideNavigationPanel_returnsFalseWhenZoomedWithoutSelectedStations() {
        assertFalse(
            shouldAutoHideNavigationPanel(
                mapData = mapData,
                originStationId = null,
                destinationStationId = null,
                camera = MapCameraState(zoom = 3.0f, pan = Offset.Zero),
                viewportSize = portraitViewport
            )
        )
    }

    @Test
    fun shouldAutoHideNavigationPanel_returnsFalseWhenAutoFittedStationsFitInView() {
        val route = MetroRouteFinder.findRoute(mapData, "universytet", "pecherska")
        val camera = calculateAutoFitCamera(
            mapData = mapData,
            originStationId = "universytet",
            destinationStationId = "pecherska",
            activeRoute = route,
            viewportSize = portraitViewport
        )!!
        assertFalse(
            shouldAutoHideNavigationPanel(
                mapData = mapData,
                originStationId = "universytet",
                destinationStationId = "pecherska",
                camera = camera,
                viewportSize = portraitViewport
            )
        )
    }

    @Test
    fun shouldAutoHideNavigationPanel_returnsTrueWhenZoomedAndStationsExceedViewport() {
        assertTrue(
            shouldAutoHideNavigationPanel(
                mapData = mapData,
                originStationId = "akademmistechko",
                destinationStationId = "lisova",
                camera = MapCameraState(zoom = 2.0f, pan = Offset.Zero),
                viewportSize = portraitViewport
            )
        )

        val pannedCamera = MapCameraState(
            zoom = 3.0f,
            pan = Offset(x = -900f, y = -900f)
        )
        assertTrue(
            shouldAutoHideNavigationPanel(
                mapData = mapData,
                originStationId = "universytet",
                destinationStationId = "pecherska",
                camera = pannedCamera,
                viewportSize = portraitViewport
            )
        )
    }

    @Test
    fun shouldAutoHideNavigationPanel_returnsFalseForZeroViewport() {
        assertFalse(
            shouldAutoHideNavigationPanel(
                mapData = mapData,
                originStationId = "akademmistechko",
                destinationStationId = "lisova",
                camera = MapCameraState(zoom = 3.0f, pan = Offset.Zero),
                viewportSize = IntSize.Zero
            )
        )
    }
}
