package io.github.nagolos.kyivmetro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.nagolos.kyivmetro.R
import io.github.nagolos.kyivmetro.settings.AppLanguage
import io.github.nagolos.kyivmetro.ui.theme.KyivMetroTheme

private const val PROJECT_PAGE_URL = "https://github.com/nagolos/kyivmetro"

@Composable
fun SettingsDrawerSheet(
    drawerState: DrawerState,
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val closeSettingsDesc = stringResource(R.string.cd_close_settings)
    val openProjectPageDesc = stringResource(R.string.cd_open_project_page)
    val uriHandler = LocalUriHandler.current
    val iconColor = MaterialTheme.colorScheme.onSurface

    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.semantics { contentDescription = closeSettingsDesc }
            ) {
                CloseGlyph(color = iconColor)
            }
        }

        HorizontalDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                AppLanguage.entries.forEach { option ->
                    val isSelected = option == selectedLanguage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                onClick = { onLanguageSelected(option) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (option == AppLanguage.SYSTEM) {
                                Text(
                                    text = stringResource(R.string.language_system_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClickLabel = openProjectPageDesc) {
                    runCatching { uriHandler.openUri(PROJECT_PAGE_URL) }
                }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_project_page),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = PROJECT_PAGE_URL,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            OpenInNewGlyph(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CloseGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        val inset = size.minDimension * 0.2f
        val start = inset
        val end = size.minDimension - inset
        drawLine(
            color = color,
            start = Offset(start, start),
            end = Offset(end, end),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(end, start),
            end = Offset(start, end),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun OpenInNewGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val strokeWidth = 1.8.dp.toPx()
        val strokeStyle = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val boxPath = Path().apply {
            moveTo(size.width * 0.52f, size.height * 0.22f)
            lineTo(size.width * 0.20f, size.height * 0.22f)
            lineTo(size.width * 0.20f, size.height * 0.80f)
            lineTo(size.width * 0.78f, size.height * 0.80f)
            lineTo(size.width * 0.78f, size.height * 0.48f)
        }
        drawPath(path = boxPath, color = color, style = strokeStyle)

        drawLine(
            color = color,
            start = Offset(size.width * 0.48f, size.height * 0.52f),
            end = Offset(size.width * 0.82f, size.height * 0.18f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val arrowHeadPath = Path().apply {
            moveTo(size.width * 0.60f, size.height * 0.18f)
            lineTo(size.width * 0.82f, size.height * 0.18f)
            lineTo(size.width * 0.82f, size.height * 0.40f)
        }
        drawPath(path = arrowHeadPath, color = color, style = strokeStyle)
    }
}

@Preview(name = "Settings Drawer", showBackground = true)
@Composable
private fun SettingsDrawerSheetPreview() {
    KyivMetroTheme(dynamicColor = false) {
        SettingsDrawerSheet(
            drawerState = rememberDrawerState(initialValue = DrawerValue.Open),
            selectedLanguage = AppLanguage.SYSTEM,
            onLanguageSelected = {},
            onCloseClick = {}
        )
    }
}
