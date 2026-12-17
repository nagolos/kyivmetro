package io.github.nagolos.kyivmetro.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nagolos.kyivmetro.R
import io.github.nagolos.kyivmetro.model.LabelPlacement
import io.github.nagolos.kyivmetro.model.MapBounds
import io.github.nagolos.kyivmetro.model.MapCoordinate
import io.github.nagolos.kyivmetro.model.MetroMapData
import io.github.nagolos.kyivmetro.model.MetroRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sqrt

internal const val MIN_ZOOM = 1f
internal const val MAX_ZOOM = 5f
internal const val AUTO_FIT_MAX_ZOOM = 3.2f
internal const val REGULAR_LABEL_MIN_FONT_SP = 9f
internal const val REGULAR_LABEL_MAX_FONT_SP = 18f
internal const val HIGHLIGHTED_LABEL_MIN_FONT_SP = 12f
internal const val HIGHLIGHTED_LABEL_MAX_FONT_SP = 36f
private const val DOUBLE_TAP_ZOOM = 2.5f
private const val ZOOM_ACTIVE_THRESHOLD = MIN_ZOOM + 0.01f
private const val STATION_FIT_EDGE_MARGIN_PX = 16f
private const val AUTO_FIT_VIEWPORT_FRACTION = 0.70f
private const val AUTO_FIT_ANIMATION_MS = 420
private const val LOGICAL_PADDING_X = 95f
private const val LOGICAL_PADDING_Y = 65f
private val TRANSFER_COLOR = Color(0xFFCE93D8)

internal fun calculateLabelFontSizeSp(
    zoom: Float,
    minFontSp: Float,
    maxFontSp: Float
): Float {
    val zoomRange = (MAX_ZOOM - MIN_ZOOM).coerceAtLeast(0.001f)
    val fraction = ((zoom - MIN_ZOOM) / zoomRange).coerceIn(0f, 1f)
    return minFontSp + (maxFontSp - minFontSp) * fraction
}

internal data class MapCameraState(
    val zoom: Float = MIN_ZOOM,
    val pan: Offset = Offset.Zero
)

internal fun calculateMapFitScale(
    mapBounds: MapBounds,
    viewportSize: IntSize
): Float {
    if (viewportSize.width <= 0 || viewportSize.height <= 0) return 1f
    val paddedWidth = (mapBounds.width + LOGICAL_PADDING_X * 2f).coerceAtLeast(1f)
    val paddedHeight = (mapBounds.height + LOGICAL_PADDING_Y * 2f).coerceAtLeast(1f)
    return min(viewportSize.width / paddedWidth, viewportSize.height / paddedHeight)
}

internal fun clampMapPan(
    pan: Offset,
    zoom: Float,
    mapBounds: MapBounds,
    viewportSize: IntSize
): Offset {
    if (viewportSize.width <= 0 || viewportSize.height <= 0 || zoom <= MIN_ZOOM) {
        return Offset.Zero
    }
    val fitScale = calculateMapFitScale(mapBounds, viewportSize)
    val totalScale = fitScale * zoom
    val paddedWidth = (mapBounds.width + LOGICAL_PADDING_X * 2f).coerceAtLeast(1f)
    val paddedHeight = (mapBounds.height + LOGICAL_PADDING_Y * 2f).coerceAtLeast(1f)
    val maxPanX = ((paddedWidth * totalScale - viewportSize.width) / 2f).coerceAtLeast(0f)
    val maxPanY = ((paddedHeight * totalScale - viewportSize.height) / 2f).coerceAtLeast(0f)
    return Offset(
        x = pan.x.coerceIn(-maxPanX, maxPanX),
        y = pan.y.coerceIn(-maxPanY, maxPanY)
    )
}

internal fun calculateAutoFitCamera(
    mapData: MetroMapData,
    originStationId: String,
    destinationStationId: String,
    activeRoute: MetroRoute?,
    viewportSize: IntSize
): MapCameraState? {
    if (viewportSize.width <= 0 || viewportSize.height <= 0) return null
    val origin = mapData.stationsById[originStationId] ?: return null
    val destination = mapData.stationsById[destinationStationId] ?: return null

    val targetCoords = buildList {
        add(origin.position)
        add(destination.position)
        activeRoute?.branchSegments?.forEach { segment ->
            addAll(segment.points)
        }
        activeRoute?.transfers?.forEach { transfer ->
            add(transfer.from)
            add(transfer.to)
        }
    }

    val minX = targetCoords.minOf { it.x }
    val maxX = targetCoords.maxOf { it.x }
    val minY = targetCoords.minOf { it.y }
    val maxY = targetCoords.maxOf { it.y }
    val targetWidth = maxX - minX
    val targetHeight = maxY - minY
    val targetCenterX = (minX + maxX) / 2f
    val targetCenterY = (minY + maxY) / 2f

    val mapBounds = mapData.bounds
    val fitScale = calculateMapFitScale(mapBounds, viewportSize)
    if (fitScale <= 0f) return null

    val usableWidth = viewportSize.width * AUTO_FIT_VIEWPORT_FRACTION
    val usableHeight = viewportSize.height * AUTO_FIT_VIEWPORT_FRACTION

    val desiredTotalScale = when {
        targetWidth <= 1f && targetHeight <= 1f -> fitScale * AUTO_FIT_MAX_ZOOM
        targetWidth <= 1f -> usableHeight / targetHeight
        targetHeight <= 1f -> usableWidth / targetWidth
        else -> min(usableWidth / targetWidth, usableHeight / targetHeight)
    }

    val targetZoom = (desiredTotalScale / fitScale).coerceIn(MIN_ZOOM, AUTO_FIT_MAX_ZOOM)
    val totalScale = fitScale * targetZoom
    val rawPan = Offset(
        x = -(targetCenterX - mapBounds.centerX) * totalScale,
        y = -(targetCenterY - mapBounds.centerY) * totalScale
    )
    val clampedPan = clampMapPan(rawPan, targetZoom, mapBounds, viewportSize)
    return MapCameraState(zoom = targetZoom, pan = clampedPan)
}

internal fun shouldAutoHideNavigationPanel(
    mapData: MetroMapData,
    originStationId: String?,
    destinationStationId: String?,
    camera: MapCameraState,
    viewportSize: IntSize,
    edgeMarginPx: Float = STATION_FIT_EDGE_MARGIN_PX
): Boolean {
    if (viewportSize.width <= 0 || viewportSize.height <= 0) return false
    if (camera.zoom <= ZOOM_ACTIVE_THRESHOLD) return false

    val selectedStations = listOfNotNull(
        originStationId?.let { mapData.stationsById[it] },
        destinationStationId?.let { mapData.stationsById[it] }
    )
    if (selectedStations.isEmpty()) return false

    val bounds = mapData.bounds
    val fitScale = calculateMapFitScale(bounds, viewportSize)
    val totalScale = fitScale * camera.zoom
    val centerX = viewportSize.width / 2f
    val centerY = viewportSize.height / 2f
    val minX = edgeMarginPx
    val maxX = viewportSize.width - edgeMarginPx
    val minY = edgeMarginPx
    val maxY = viewportSize.height - edgeMarginPx

    return selectedStations.any { station ->
        val sx = centerX + (station.position.x - bounds.centerX) * totalScale + camera.pan.x
        val sy = centerY + (station.position.y - bounds.centerY) * totalScale + camera.pan.y
        sx < minX || sx > maxX || sy < minY || sy > maxY
    }
}

@Composable
fun MetroMapView(
    mapData: MetroMapData,
    originStationId: String?,
    destinationStationId: String?,
    activeRoute: MetroRoute?,
    modifier: Modifier = Modifier,
    autoHideEnabled: Boolean = false,
    onUserCameraTransform: () -> Unit = {},
    onRequestHideNavigationPanel: () -> Unit = {}
) {
    val mapBackgroundColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val labelTextColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()

    val stationNames = mapData.stations.associate { station ->
        station.id to stringResource(station.nameRes)
    }

    val regularLabelStyle = remember {
        TextStyle(
            fontSize = REGULAR_LABEL_MAX_FONT_SP.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = (REGULAR_LABEL_MAX_FONT_SP + 2f).sp
        )
    }
    val highlightedLabelStyle = remember {
        TextStyle(
            fontSize = HIGHLIGHTED_LABEL_MAX_FONT_SP.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (HIGHLIGHTED_LABEL_MAX_FONT_SP + 2f).sp
        )
    }

    val regularLayouts = remember(stationNames, regularLabelStyle) {
        stationNames.mapValues { (_, name) ->
            textMeasurer.measure(
                text = name,
                style = regularLabelStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }
    val highlightedLayouts = remember(stationNames, highlightedLabelStyle) {
        stationNames.mapValues { (_, name) ->
            textMeasurer.measure(
                text = name,
                style = highlightedLabelStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    val terminalStationIds = remember(mapData) {
        mapData.branches.flatMap { branch ->
            val namedIds = branch.points.mapNotNull { it.stationId }
            listOfNotNull(namedIds.firstOrNull(), namedIds.lastOrNull())
        }.toSet()
    }

    val selectedStationIds = remember(originStationId, destinationStationId) {
        setOfNotNull(originStationId, destinationStationId)
    }
    val routeStationIds = remember(activeRoute) {
        activeRoute?.stationIds?.toSet().orEmpty()
    }
    val hasActiveMultiRoute = activeRoute != null && activeRoute.stationIds.size >= 2

    val prioritizedStations = remember(
        mapData,
        selectedStationIds,
        routeStationIds,
        terminalStationIds
    ) {
        mapData.stations.sortedBy { station ->
            when {
                station.id in selectedStationIds -> 0
                station.id in routeStationIds -> 1
                station.id in mapData.transferStationIds || station.id in terminalStationIds -> 2
                else -> 3
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(mapBackgroundColor)
            .clipToBounds()
    ) {
        val compactHeight = maxHeight < 200.dp
        val viewportSize = IntSize(constraints.maxWidth, constraints.maxHeight)
        val coroutineScope = rememberCoroutineScope()

        val initialFit = remember {
            if (originStationId != null && destinationStationId != null &&
                viewportSize.width > 0 && viewportSize.height > 0
            ) {
                calculateAutoFitCamera(
                    mapData = mapData,
                    originStationId = originStationId,
                    destinationStationId = destinationStationId,
                    activeRoute = activeRoute,
                    viewportSize = viewportSize
                )
            } else {
                null
            }
        }

        var cameraZoom by remember { mutableFloatStateOf(initialFit?.zoom ?: MIN_ZOOM) }
        var cameraPan by remember { mutableStateOf(initialFit?.pan ?: Offset.Zero) }
        var cameraAnimJob by remember { mutableStateOf<Job?>(null) }
        var activeAnimToken by remember { mutableIntStateOf(0) }
        var isAutoFitAnimating by remember { mutableStateOf(false) }
        val currentOnUserCameraTransform by rememberUpdatedState(onUserCameraTransform)
        var lastAutoFittedPair by remember {
            mutableStateOf(
                if (initialFit != null && originStationId != null && destinationStationId != null) {
                    originStationId to destinationStationId
                } else {
                    null
                }
            )
        }

        LaunchedEffect(viewportSize, mapData) {
            if (viewportSize.width > 0 && viewportSize.height > 0) {
                cameraPan = clampMapPan(cameraPan, cameraZoom, mapData.bounds, viewportSize)
            }
        }

        LaunchedEffect(originStationId, destinationStationId, activeRoute, viewportSize, mapData) {
            if (originStationId == null || destinationStationId == null) {
                lastAutoFittedPair = null
                return@LaunchedEffect
            }
            if (viewportSize.width <= 0 || viewportSize.height <= 0) {
                return@LaunchedEffect
            }
            val currentPair = originStationId to destinationStationId
            if (currentPair == lastAutoFittedPair) {
                return@LaunchedEffect
            }

            val target = calculateAutoFitCamera(
                mapData = mapData,
                originStationId = originStationId,
                destinationStationId = destinationStationId,
                activeRoute = activeRoute,
                viewportSize = viewportSize
            ) ?: return@LaunchedEffect

            lastAutoFittedPair = currentPair
            val animToken = ++activeAnimToken
            cameraAnimJob?.cancel()
            isAutoFitAnimating = true

            val fitScale = calculateMapFitScale(mapData.bounds, viewportSize)
            val startZoom = cameraZoom
            val startPan = cameraPan
            val startFocus = if (fitScale > 0f && startZoom > 0f) {
                -startPan / (fitScale * startZoom)
            } else {
                Offset.Zero
            }
            val targetFocus = if (fitScale > 0f && target.zoom > 0f) {
                -target.pan / (fitScale * target.zoom)
            } else {
                Offset.Zero
            }

            cameraAnimJob = coroutineScope.launch {
                try {
                    animate(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = AUTO_FIT_ANIMATION_MS,
                            easing = FastOutSlowInEasing
                        )
                    ) { fraction, _ ->
                        val z = startZoom + (target.zoom - startZoom) * fraction
                        val fx = startFocus.x + (targetFocus.x - startFocus.x) * fraction
                        val fy = startFocus.y + (targetFocus.y - startFocus.y) * fraction
                        val rawPan = Offset(
                            x = -fx * fitScale * z,
                            y = -fy * fitScale * z
                        )
                        cameraZoom = z
                        cameraPan = clampMapPan(rawPan, z, mapData.bounds, viewportSize)
                    }
                } finally {
                    if (activeAnimToken == animToken) {
                        isAutoFitAnimating = false
                    }
                }
            }
        }

        LaunchedEffect(
            autoHideEnabled,
            isAutoFitAnimating,
            cameraZoom,
            cameraPan,
            viewportSize,
            originStationId,
            destinationStationId,
            mapData
        ) {
            if (autoHideEnabled && !isAutoFitAnimating) {
                if (shouldAutoHideNavigationPanel(
                        mapData = mapData,
                        originStationId = originStationId,
                        destinationStationId = destinationStationId,
                        camera = MapCameraState(cameraZoom, cameraPan),
                        viewportSize = viewportSize
                    )
                ) {
                    onRequestHideNavigationPanel()
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(mapData) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        activeAnimToken++
                        cameraAnimJob?.cancel()
                        isAutoFitAnimating = false
                        currentOnUserCameraTransform()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val newZoom = (cameraZoom * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                        val zoomChange = newZoom / cameraZoom
                        val rawPan =
                            (cameraPan + center - centroid) * zoomChange + centroid - center + pan
                        cameraZoom = newZoom
                        cameraPan = clampMapPan(rawPan, newZoom, mapData.bounds, size)
                    }
                }
                .pointerInput(mapData) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            activeAnimToken++
                            cameraAnimJob?.cancel()
                            isAutoFitAnimating = false
                            currentOnUserCameraTransform()
                            if (cameraZoom > 1.2f) {
                                cameraZoom = MIN_ZOOM
                                cameraPan = Offset.Zero
                            } else {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val newZoom = DOUBLE_TAP_ZOOM
                                val zoomChange = newZoom / cameraZoom
                                val rawPan =
                                    (cameraPan + center - tapOffset) * zoomChange + tapOffset - center
                                cameraZoom = newZoom
                                cameraPan = clampMapPan(rawPan, newZoom, mapData.bounds, size)
                            }
                        }
                    )
                }
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas

            val bounds = mapData.bounds
            val fitScale = calculateMapFitScale(
                bounds,
                IntSize(size.width.toInt(), size.height.toInt())
            )
            val totalScale = fitScale * cameraZoom
            val screenCenterX = size.width / 2f
            val screenCenterY = size.height / 2f

            fun toScreen(coord: MapCoordinate): Offset = Offset(
                x = screenCenterX + (coord.x - bounds.centerX) * totalScale + cameraPan.x,
                y = screenCenterY + (coord.y - bounds.centerY) * totalScale + cameraPan.y
            )

            val scaleBoost = sqrt(cameraZoom)
            val lineStrokePx = (4.5f * scaleBoost).dp.toPx()
            val routeCasingPx = (9.5f * scaleBoost).dp.toPx()
            val routeStrokePx = (6.5f * scaleBoost).dp.toPx()
            val transferCasingPx = (8f * scaleBoost).dp.toPx()
            val transferStrokePx = (4.5f * scaleBoost).dp.toPx()

            val regularDotRadius = (3.8f * scaleBoost).dp.toPx()
            val transferDotRadius = (4.8f * scaleBoost).dp.toPx()
            val routeDotRadius = (5.0f * scaleBoost).dp.toPx()
            val selectedHaloRadius = (11.5f * scaleBoost).dp.toPx()
            val selectedOuterRadius = (7.2f * scaleBoost).dp.toPx()
            val selectedRingRadius = (4.4f * scaleBoost).dp.toPx()
            val selectedCoreRadius = (2.4f * scaleBoost).dp.toPx()

            val dimLineAlpha = if (hasActiveMultiRoute) 0.28f else 1f
            val dimStationAlpha = if (hasActiveMultiRoute) 0.32f else 1f

            // 1. Metro lines
            for (branch in mapData.branches) {
                if (branch.points.size < 2) continue
                val path = buildPolylinePath(branch.points.map { toScreen(it.position) })
                drawPath(
                    path = path,
                    color = branch.line.color.copy(alpha = dimLineAlpha),
                    style = Stroke(
                        width = lineStrokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // 2. Transfer connectors
            for (transfer in mapData.transfers) {
                val isUsed = activeRoute?.transfers?.contains(transfer) == true
                val alpha = if (hasActiveMultiRoute && !isUsed) 0.28f else 1f
                val start = toScreen(transfer.from)
                val end = toScreen(transfer.to)
                drawLine(
                    color = mapBackgroundColor,
                    start = start,
                    end = end,
                    strokeWidth = transferCasingPx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TRANSFER_COLOR.copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = transferStrokePx,
                    cap = StrokeCap.Round
                )
            }

            // 3. Active route highlight
            if (hasActiveMultiRoute) {
                for (segment in activeRoute.branchSegments) {
                    if (segment.points.size < 2) continue
                    val path = buildPolylinePath(segment.points.map(::toScreen))
                    drawPath(
                        path = path,
                        color = mapBackgroundColor,
                        style = Stroke(
                            width = routeCasingPx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawPath(
                        path = path,
                        color = segment.line.color,
                        style = Stroke(
                            width = routeStrokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                for (transfer in activeRoute.transfers) {
                    val fromPos = mapData.stationsById[transfer.fromStationId]?.position
                    val toPos = mapData.stationsById[transfer.toStationId]?.position
                    val rawCoords = listOfNotNull(fromPos, transfer.from, transfer.to, toPos)
                    val dedupedCoords = deduplicateAdjacent(rawCoords)
                    if (dedupedCoords.size >= 2) {
                        val path = buildPolylinePath(dedupedCoords.map(::toScreen))
                        drawPath(
                            path = path,
                            color = mapBackgroundColor,
                            style = Stroke(
                                width = routeCasingPx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawPath(
                            path = path,
                            color = TRANSFER_COLOR,
                            style = Stroke(
                                width = routeStrokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            // 4. Station markers
            for (station in mapData.stations) {
                val center = toScreen(station.position)
                val isSelected = station.id in selectedStationIds
                val isOnRoute = station.id in routeStationIds
                val isTransfer = station.id in mapData.transferStationIds

                when {
                    isSelected -> {
                        drawCircle(
                            color = station.line.color.copy(alpha = 0.28f),
                            radius = selectedHaloRadius,
                            center = center
                        )
                        drawCircle(
                            color = station.line.color,
                            radius = selectedOuterRadius,
                            center = center
                        )
                        drawCircle(
                            color = mapBackgroundColor,
                            radius = selectedRingRadius,
                            center = center
                        )
                        drawCircle(
                            color = station.line.color,
                            radius = selectedCoreRadius,
                            center = center
                        )
                    }

                    isOnRoute -> {
                        drawCircle(
                            color = station.line.color,
                            radius = routeDotRadius,
                            center = center
                        )
                        drawCircle(
                            color = mapBackgroundColor,
                            radius = routeDotRadius * 0.52f,
                            center = center
                        )
                    }

                    else -> {
                        val dotRadius = if (isTransfer) transferDotRadius else regularDotRadius
                        drawCircle(
                            color = station.line.color.copy(alpha = dimStationAlpha),
                            radius = dotRadius,
                            center = center
                        )
                        drawCircle(
                            color = mapBackgroundColor,
                            radius = dotRadius * 0.52f,
                            center = center
                        )
                    }
                }
            }

            // 5. Station labels with collision avoidance
            val placedLabelRects = mutableListOf<Rect>()
            val labelGapPx = 4.dp.toPx()
            val collisionPadPx = 2.dp.toPx()
            val haloWidthPx = 2.dp.toPx()

            val regularFontSp = calculateLabelFontSizeSp(
                zoom = cameraZoom,
                minFontSp = REGULAR_LABEL_MIN_FONT_SP,
                maxFontSp = REGULAR_LABEL_MAX_FONT_SP
            )
            val highlightedFontSp = calculateLabelFontSizeSp(
                zoom = cameraZoom,
                minFontSp = HIGHLIGHTED_LABEL_MIN_FONT_SP,
                maxFontSp = HIGHLIGHTED_LABEL_MAX_FONT_SP
            )
            val regularTextScale = regularFontSp / REGULAR_LABEL_MAX_FONT_SP
            val highlightedTextScale = highlightedFontSp / HIGHLIGHTED_LABEL_MAX_FONT_SP

            for (station in prioritizedStations) {
                val isSelected = station.id in selectedStationIds
                val isOnRoute = station.id in routeStationIds
                val isTransfer = station.id in mapData.transferStationIds
                val useHighlighted = isSelected || isOnRoute

                val textLayout = if (useHighlighted) {
                    highlightedLayouts[station.id]
                } else {
                    regularLayouts[station.id]
                } ?: continue

                val textScale = if (useHighlighted) highlightedTextScale else regularTextScale
                val scaledWidth = textLayout.size.width * textScale
                val scaledHeight = textLayout.size.height * textScale

                val dotRadius = when {
                    isSelected -> selectedOuterRadius
                    isOnRoute -> routeDotRadius
                    isTransfer -> transferDotRadius
                    else -> regularDotRadius
                }

                val center = toScreen(station.position)
                val topLeft = computeLabelTopLeft(
                    stationCenter = center,
                    dotRadius = dotRadius,
                    textWidth = scaledWidth,
                    textHeight = scaledHeight,
                    placement = station.labelPlacement,
                    gap = labelGapPx
                )

                val labelRect = Rect(
                    left = topLeft.x - collisionPadPx,
                    top = topLeft.y - collisionPadPx,
                    right = topLeft.x + scaledWidth + collisionPadPx,
                    bottom = topLeft.y + scaledHeight + collisionPadPx
                )

                if (!isSelected && placedLabelRects.any { it.overlaps(labelRect) }) {
                    continue
                }
                placedLabelRects.add(labelRect)

                val textAlpha = if (hasActiveMultiRoute && !isOnRoute && !isSelected) 0.45f else 1f

                withTransform({
                    translate(left = topLeft.x, top = topLeft.y)
                    scale(scaleX = textScale, scaleY = textScale, pivot = Offset.Zero)
                }) {
                    drawText(
                        textLayoutResult = textLayout,
                        color = mapBackgroundColor,
                        topLeft = Offset.Zero,
                        drawStyle = Stroke(
                            width = haloWidthPx / textScale,
                            join = StrokeJoin.Round
                        )
                    )
                    drawText(
                        textLayoutResult = textLayout,
                        color = labelTextColor,
                        topLeft = Offset.Zero,
                        alpha = textAlpha,
                        drawStyle = Fill
                    )
                }
            }
        }

        MapControlsOverlay(
            horizontal = compactHeight,
            onZoomIn = {
                activeAnimToken++
                cameraAnimJob?.cancel()
                isAutoFitAnimating = false
                onUserCameraTransform()
                val newZoom = (cameraZoom * 1.4f).coerceIn(MIN_ZOOM, MAX_ZOOM)
                val zoomChange = newZoom / cameraZoom
                cameraZoom = newZoom
                cameraPan = clampMapPan(
                    cameraPan * zoomChange,
                    newZoom,
                    mapData.bounds,
                    viewportSize
                )
            },
            onZoomOut = {
                activeAnimToken++
                cameraAnimJob?.cancel()
                isAutoFitAnimating = false
                onUserCameraTransform()
                val newZoom = (cameraZoom / 1.4f).coerceIn(MIN_ZOOM, MAX_ZOOM)
                val zoomChange = newZoom / cameraZoom
                cameraZoom = newZoom
                cameraPan = clampMapPan(
                    cameraPan * zoomChange,
                    newZoom,
                    mapData.bounds,
                    viewportSize
                )
            },
            onResetView = {
                activeAnimToken++
                cameraAnimJob?.cancel()
                isAutoFitAnimating = false
                cameraZoom = MIN_ZOOM
                cameraPan = Offset.Zero
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        )
    }
}

@Composable
private fun MapControlsOverlay(
    horizontal: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val zoomInDesc = stringResource(R.string.cd_zoom_in)
    val zoomOutDesc = stringResource(R.string.cd_zoom_out)
    val resetDesc = stringResource(R.string.cd_reset_view)
    val iconColor = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        val controlsContent: @Composable (@Composable () -> Unit) -> Unit = { divider ->
            IconButton(
                onClick = onZoomIn,
                modifier = Modifier.semantics { contentDescription = zoomInDesc }
            ) {
                ZoomSymbolGlyph(isPlus = true, color = iconColor)
            }
            divider()
            IconButton(
                onClick = onZoomOut,
                modifier = Modifier.semantics { contentDescription = zoomOutDesc }
            ) {
                ZoomSymbolGlyph(isPlus = false, color = iconColor)
            }
            divider()
            IconButton(
                onClick = onResetView,
                modifier = Modifier.semantics { contentDescription = resetDesc }
            ) {
                ResetCenterGlyph(color = iconColor)
            }
        }

        if (horizontal) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                controlsContent { VerticalDivider(modifier = Modifier.height(32.dp)) }
            }
        } else {
            Column(
                modifier = Modifier.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                controlsContent { HorizontalDivider(modifier = Modifier.width(32.dp)) }
            }
        }
    }
}

@Composable
private fun ZoomSymbolGlyph(
    isPlus: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        val half = size.minDimension * 0.36f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawLine(
            color = color,
            start = Offset(center.x - half, center.y),
            end = Offset(center.x + half, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        if (isPlus) {
            drawLine(
                color = color,
                start = Offset(center.x, center.y - half),
                end = Offset(center.x, center.y + half),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ResetCenterGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val stroke = 1.8.dp.toPx()
        val radius = size.minDimension * 0.28f
        val center = Offset(size.width / 2f, size.height / 2f)
        val outer = size.minDimension * 0.46f
        val inner = size.minDimension * 0.34f

        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = color,
            radius = 1.6.dp.toPx(),
            center = center
        )
        drawCrosshairTicks(center, inner, outer, color, stroke)
    }
}

private fun DrawScope.drawCrosshairTicks(
    center: Offset,
    inner: Float,
    outer: Float,
    color: Color,
    strokeWidth: Float
) {
    drawLine(
        color = color,
        start = Offset(center.x, center.y - outer),
        end = Offset(center.x, center.y - inner),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x, center.y + inner),
        end = Offset(center.x, center.y + outer),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x - outer, center.y),
        end = Offset(center.x - inner, center.y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x + inner, center.y),
        end = Offset(center.x + outer, center.y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

private fun buildPolylinePath(points: List<Offset>): Path = Path().apply {
    if (points.isEmpty()) return@apply
    moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        lineTo(points[i].x, points[i].y)
    }
}

private fun deduplicateAdjacent(coords: List<MapCoordinate>): List<MapCoordinate> {
    if (coords.isEmpty()) return emptyList()
    val result = ArrayList<MapCoordinate>(coords.size)
    for (coord in coords) {
        if (result.lastOrNull() != coord) {
            result.add(coord)
        }
    }
    return result
}

private fun computeLabelTopLeft(
    stationCenter: Offset,
    dotRadius: Float,
    textWidth: Float,
    textHeight: Float,
    placement: LabelPlacement,
    gap: Float
): Offset {
    val diagOffset = (dotRadius + gap) * 0.72f
    return when (placement) {
        LabelPlacement.RIGHT -> Offset(
            x = stationCenter.x + dotRadius + gap,
            y = stationCenter.y - textHeight / 2f
        )

        LabelPlacement.LEFT -> Offset(
            x = stationCenter.x - dotRadius - gap - textWidth,
            y = stationCenter.y - textHeight / 2f
        )

        LabelPlacement.TOP -> Offset(
            x = stationCenter.x - textWidth / 2f,
            y = stationCenter.y - dotRadius - gap - textHeight
        )

        LabelPlacement.BOTTOM -> Offset(
            x = stationCenter.x - textWidth / 2f,
            y = stationCenter.y + dotRadius + gap
        )

        LabelPlacement.TOP_RIGHT -> Offset(
            x = stationCenter.x + diagOffset,
            y = stationCenter.y - diagOffset - textHeight
        )

        LabelPlacement.TOP_LEFT -> Offset(
            x = stationCenter.x - diagOffset - textWidth,
            y = stationCenter.y - diagOffset - textHeight
        )

        LabelPlacement.BOTTOM_RIGHT -> Offset(
            x = stationCenter.x + diagOffset,
            y = stationCenter.y + diagOffset
        )

        LabelPlacement.BOTTOM_LEFT -> Offset(
            x = stationCenter.x - diagOffset - textWidth,
            y = stationCenter.y + diagOffset
        )
    }
}
