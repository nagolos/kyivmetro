package io.github.nagolos.kyivmetro.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.nagolos.kyivmetro.data.KyivMetroData
import io.github.nagolos.kyivmetro.domain.MetroRouteFinder
import io.github.nagolos.kyivmetro.model.MetroLine
import io.github.nagolos.kyivmetro.model.MetroMapData
import io.github.nagolos.kyivmetro.settings.AppLanguage
import io.github.nagolos.kyivmetro.settings.ProvideAppLanguage
import io.github.nagolos.kyivmetro.ui.theme.KyivMetroTheme
import kotlinx.coroutines.launch

@Composable
fun MetroMapScreen(
    modifier: Modifier = Modifier,
    mapData: MetroMapData = KyivMetroData.mapData,
    selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    onLanguageSelected: (AppLanguage) -> Unit = {},
    initialOriginLine: MetroLine = MetroLine.RED,
    initialOriginStationId: String? = null,
    initialDestinationLine: MetroLine = MetroLine.RED,
    initialDestinationStationId: String? = null,
    initialDrawerValue: DrawerValue = DrawerValue.Closed,
    initialNavigationPanelVisible: Boolean = true
) {
    var originLineName by rememberSaveable { mutableStateOf(initialOriginLine.name) }
    var originStationId by rememberSaveable { mutableStateOf(initialOriginStationId) }
    var destinationLineName by rememberSaveable { mutableStateOf(initialDestinationLine.name) }
    var destinationStationId by rememberSaveable { mutableStateOf(initialDestinationStationId) }
    var isNavigationPanelVisible by rememberSaveable {
        mutableStateOf(initialNavigationPanelVisible)
    }
    var autoHideSuspended by remember { mutableStateOf(false) }

    val originLine = remember(originLineName) { MetroLine.valueOf(originLineName) }
    val destinationLine = remember(destinationLineName) { MetroLine.valueOf(destinationLineName) }

    val originStations = remember(mapData, originLine) {
        mapData.stationsForLine(originLine)
    }
    val destinationStations = remember(mapData, destinationLine) {
        mapData.stationsForLine(destinationLine)
    }

    val originStation = remember(mapData, originStationId) {
        originStationId?.let { mapData.stationsById[it] }
    }
    val destinationStation = remember(mapData, destinationStationId) {
        destinationStationId?.let { mapData.stationsById[it] }
    }

    val activeRoute = remember(mapData, originStationId, destinationStationId) {
        val fromId = originStationId
        val toId = destinationStationId
        if (fromId != null && toId != null) {
            MetroRouteFinder.findRoute(mapData, fromId, toId)
        } else {
            null
        }
    }

    val drawerState = rememberDrawerState(initialValue = initialDrawerValue)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        modifier = modifier,
        drawerContent = {
            SettingsDrawerSheet(
                drawerState = drawerState,
                selectedLanguage = selectedLanguage,
                onLanguageSelected = onLanguageSelected,
                onCloseClick = {
                    coroutineScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                MetroTopBar(
                    originStation = originStation,
                    destinationStation = destinationStation,
                    onMenuClick = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    isNavigationPanelHidden = !isNavigationPanelVisible,
                    onTitleBarClick = {
                        if (!isNavigationPanelVisible) {
                            isNavigationPanelVisible = true
                            autoHideSuspended = true
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(innerPadding)
            ) {
                AnimatedVisibility(
                    visible = isNavigationPanelVisible,
                    enter = expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(animationSpec = tween(150)),
                    exit = shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeOut(animationSpec = tween(120))
                ) {
                    MetroInputSection(
                        originLine = originLine,
                        originStation = originStation,
                        originStations = originStations,
                        onOriginLineSelected = { newLine ->
                            originLineName = newLine.name
                            if (originStation?.line != newLine) {
                                originStationId = null
                            }
                        },
                        onOriginStationSelected = { station ->
                            originStationId = station.id
                            autoHideSuspended = false
                        },
                        destinationLine = destinationLine,
                        destinationStation = destinationStation,
                        destinationStations = destinationStations,
                        onDestinationLineSelected = { newLine ->
                            destinationLineName = newLine.name
                            if (destinationStation?.line != newLine) {
                                destinationStationId = null
                            }
                        },
                        onDestinationStationSelected = { station ->
                            destinationStationId = station.id
                            autoHideSuspended = false
                        }
                    )
                }

                MetroMapView(
                    mapData = mapData,
                    originStationId = originStationId,
                    destinationStationId = destinationStationId,
                    activeRoute = activeRoute,
                    autoHideEnabled = isNavigationPanelVisible && !autoHideSuspended,
                    onUserCameraTransform = {
                        autoHideSuspended = false
                    },
                    onRequestHideNavigationPanel = {
                        isNavigationPanelVisible = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview(name = "Kyiv Metro Map (Light)", showBackground = true, showSystemUi = true)
@Composable
fun MetroMapScreenPreview() {
    KyivMetroTheme(dynamicColor = false) {
        MetroMapScreen()
    }
}

@Preview(name = "Kyiv Metro Route (Light)", showBackground = true, showSystemUi = true)
@Composable
fun MetroMapScreenRoutePreview() {
    KyivMetroTheme(dynamicColor = false) {
        MetroMapScreen(
            initialOriginLine = MetroLine.RED,
            initialOriginStationId = "universytet",
            initialDestinationLine = MetroLine.GREEN,
            initialDestinationStationId = "pecherska"
        )
    }
}

@Preview(name = "Kyiv Metro Panel Hidden", showBackground = true, showSystemUi = true)
@Composable
fun MetroMapScreenPanelHiddenPreview() {
    KyivMetroTheme(dynamicColor = false) {
        MetroMapScreen(
            initialOriginLine = MetroLine.RED,
            initialOriginStationId = "universytet",
            initialDestinationLine = MetroLine.GREEN,
            initialDestinationStationId = "pecherska",
            initialNavigationPanelVisible = false
        )
    }
}

@Preview(name = "Kyiv Metro Settings Open", showBackground = true, showSystemUi = true)
@Composable
fun MetroMapScreenSettingsOpenPreview() {
    KyivMetroTheme(dynamicColor = false) {
        MetroMapScreen(
            initialDrawerValue = DrawerValue.Open
        )
    }
}

@Preview(name = "Kyiv Metro Ukrainian", showBackground = true, showSystemUi = true, locale = "uk")
@Composable
fun MetroMapScreenUkrainianPreview() {
    ProvideAppLanguage(language = AppLanguage.UKRAINIAN) {
        KyivMetroTheme(dynamicColor = false) {
            MetroMapScreen(
                selectedLanguage = AppLanguage.UKRAINIAN,
                initialOriginLine = MetroLine.RED,
                initialOriginStationId = "universytet",
                initialDestinationLine = MetroLine.GREEN,
                initialDestinationStationId = "pecherska"
            )
        }
    }
}

@Preview(
    name = "Kyiv Metro Map (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MetroMapScreenDarkPreview() {
    KyivMetroTheme(dynamicColor = false) {
        MetroMapScreen()
    }
}
