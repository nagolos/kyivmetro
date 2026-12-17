package io.github.nagolos.kyivmetro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nagolos.kyivmetro.R
import io.github.nagolos.kyivmetro.model.MetroStation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetroTopBar(
    originStation: MetroStation?,
    destinationStation: MetroStation?,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    isNavigationPanelHidden: Boolean = false,
    onTitleBarClick: () -> Unit = {}
) {
    val openSettingsDesc = stringResource(R.string.cd_open_settings)
    val showPanelLabel = stringResource(R.string.cd_show_navigation_panel)
    val iconColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val barModifier = if (isNavigationPanelHidden) {
        Modifier.clickable(
            onClickLabel = showPanelLabel,
            onClick = onTitleBarClick
        )
    } else {
        Modifier
    }

    Column(modifier = modifier.fillMaxWidth()) {
        TopAppBar(
            modifier = barModifier,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            navigationIcon = {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.semantics { contentDescription = openSettingsDesc }
                ) {
                    SandwichMenuGlyph(color = iconColor)
                }
            },
            actions = {
                if (isNavigationPanelHidden) {
                    ExpandChevronGlyph(
                        color = mutedColor,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            },
            title = {
                if (originStation == null && destinationStation == null) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val originName = originStation?.let { stringResource(it.nameRes) }
                    val destinationName = destinationStation?.let { stringResource(it.nameRes) }
                    val routeTitle = buildAnnotatedString {
                        if (originStation != null && originName != null) {
                            withStyle(SpanStyle(color = originStation.line.color)) {
                                append("\u25CF ")
                            }
                            append(originName)
                        } else {
                            withStyle(SpanStyle(color = mutedColor)) {
                                append("\u2026")
                            }
                        }

                        withStyle(SpanStyle(color = mutedColor)) {
                            append("  \u2192  ")
                        }

                        if (destinationStation != null && destinationName != null) {
                            withStyle(SpanStyle(color = destinationStation.line.color)) {
                                append("\u25CF ")
                            }
                            append(destinationName)
                        } else {
                            withStyle(SpanStyle(color = mutedColor)) {
                                append("\u2026")
                            }
                        }
                    }

                    Text(
                        text = routeTitle,
                        style = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
        )
        if (isNavigationPanelHidden) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun SandwichMenuGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val left = size.width * 0.14f
        val right = size.width * 0.86f
        val ys = floatArrayOf(size.height * 0.25f, size.height * 0.50f, size.height * 0.75f)
        for (y in ys) {
            drawLine(
                color = color,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ExpandChevronGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.20f, size.height * 0.34f)
            lineTo(size.width * 0.50f, size.height * 0.66f)
            lineTo(size.width * 0.80f, size.height * 0.34f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
