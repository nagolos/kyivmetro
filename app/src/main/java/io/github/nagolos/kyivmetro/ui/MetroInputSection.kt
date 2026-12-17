package io.github.nagolos.kyivmetro.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.nagolos.kyivmetro.R
import io.github.nagolos.kyivmetro.model.MetroLine
import io.github.nagolos.kyivmetro.model.MetroStation

@Composable
fun MetroInputSection(
    originLine: MetroLine,
    originStation: MetroStation?,
    originStations: List<MetroStation>,
    onOriginLineSelected: (MetroLine) -> Unit,
    onOriginStationSelected: (MetroStation) -> Unit,
    destinationLine: MetroLine,
    destinationStation: MetroStation?,
    destinationStations: List<MetroStation>,
    onDestinationLineSelected: (MetroLine) -> Unit,
    onDestinationStationSelected: (MetroStation) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 592.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StationSelectorRow(
                    label = stringResource(R.string.label_from),
                    selectedLine = originLine,
                    selectedStation = originStation,
                    stations = originStations,
                    onLineSelected = onOriginLineSelected,
                    onStationSelected = onOriginStationSelected
                )
                StationSelectorRow(
                    label = stringResource(R.string.label_to),
                    selectedLine = destinationLine,
                    selectedStation = destinationStation,
                    stations = destinationStations,
                    onLineSelected = onDestinationLineSelected,
                    onStationSelected = onDestinationStationSelected
                )
            }
        }
    }
}

@Composable
private fun StationSelectorRow(
    label: String,
    selectedLine: MetroLine,
    selectedStation: MetroStation?,
    stations: List<MetroStation>,
    onLineSelected: (MetroLine) -> Unit,
    onStationSelected: (MetroStation) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LineColorDropdown(
            selectedLine = selectedLine,
            rowLabel = label,
            onLineSelected = onLineSelected
        )
        StationDropdown(
            label = label,
            selectedLine = selectedLine,
            selectedStation = selectedStation,
            stations = stations,
            onStationSelected = onStationSelected,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LineColorDropdown(
    selectedLine: MetroLine,
    rowLabel: String,
    onLineSelected: (MetroLine) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val baseDescription = stringResource(R.string.cd_select_line_color)
    val selectedLineName = stringResource(selectedLine.labelRes)
    val accessibilityLabel = "$rowLabel: $baseDescription ($selectedLineName)"

    val cornerRadius by animateSelectorCornerRadius(expanded)
    val containerColor by animateSelectorContainerColor(expanded)
    val contentColor = selectorContentColor(expanded)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .width(78.dp)
                .defaultMinSize(minHeight = 56.dp)
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .semantics { contentDescription = accessibilityLabel },
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = selectorBorder(expanded)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LineColorDot(color = selectedLine.color, size = 20.dp)
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            }
        }

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            matchAnchorWidth = false,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            MetroLine.entries.forEach { line ->
                ExpressiveMenuItem(
                    label = stringResource(line.labelRes),
                    dotColor = line.color,
                    dotSize = 14.dp,
                    selected = line == selectedLine,
                    onClick = {
                        onLineSelected(line)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationDropdown(
    label: String,
    selectedLine: MetroLine,
    selectedStation: MetroStation?,
    stations: List<MetroStation>,
    onStationSelected: (MetroStation) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val stationText = selectedStation?.let { stringResource(it.nameRes) }
    val placeholderText = stringResource(R.string.placeholder_select_station)
    val accessibilityLabel = "$label: ${stationText ?: placeholderText}"

    val cornerRadius by animateSelectorCornerRadius(expanded)
    val containerColor by animateSelectorContainerColor(expanded)
    val contentColor = selectorContentColor(expanded)
    val labelColor = if (expanded) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .semantics(mergeDescendants = true) {
                    contentDescription = accessibilityLabel
                },
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = selectorBorder(expanded)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clearAndSetSemantics {}
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stationText ?: placeholderText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (stationText != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (stationText != null) contentColor else labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            }
        }

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            stations.forEach { station ->
                ExpressiveMenuItem(
                    label = stringResource(station.nameRes),
                    dotColor = selectedLine.color,
                    dotSize = 10.dp,
                    selected = station.id == selectedStation?.id,
                    onClick = {
                        onStationSelected(station)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ExpressiveMenuItem(
    label: String,
    dotColor: Color,
    dotSize: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val itemModifier = Modifier
        .padding(horizontal = 6.dp, vertical = 2.dp)
        .clip(RoundedCornerShape(12.dp))
        .then(
            if (selected) {
                Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
            } else {
                Modifier
            }
        )
    val itemTextColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        leadingIcon = {
            LineColorDot(color = dotColor, size = dotSize)
        },
        trailingIcon = if (selected) {
            { CheckmarkGlyph(color = itemTextColor) }
        } else {
            null
        },
        colors = MenuDefaults.itemColors(textColor = itemTextColor),
        modifier = itemModifier,
        onClick = onClick
    )
}

@Composable
private fun animateSelectorCornerRadius(expanded: Boolean) =
    animateDpAsState(
        targetValue = if (expanded) 12.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "selectorCornerRadius"
    )

@Composable
private fun animateSelectorContainerColor(expanded: Boolean) =
    animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "selectorContainerColor"
    )

@Composable
private fun selectorContentColor(expanded: Boolean): Color =
    if (expanded) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

@Composable
private fun selectorBorder(expanded: Boolean): BorderStroke? =
    if (expanded) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

@Composable
private fun LineColorDot(
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    Canvas(modifier = modifier.size(size)) {
        val strokePx = 1.dp.toPx()
        val radius = (this.size.minDimension - strokePx) / 2f
        drawCircle(color = color, radius = radius)
        drawCircle(
            color = borderColor,
            radius = radius,
            style = Stroke(width = strokePx)
        )
    }
}

@Composable
private fun CheckmarkGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.20f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.80f, size.height * 0.28f)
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
