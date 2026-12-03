package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.core.navigation.RouteKeys
import io.github.flassuu.talex.data.preferences.NavZone
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.NavDestination
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.segmentShape

@Composable
fun NavigationSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val setup = state.navigationSetup

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_navigation_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onBack = onBack,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = DockClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_navigation_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ZoneSection(
                title = stringResource(R.string.settings_nav_zone_dock),
                zone = NavZone.DOCK,
                routes = setup.dock,
                onMove = { route, delta -> viewModel.moveNavigation(NavZone.DOCK, route, delta) },
                onMoveTo = viewModel::moveNavigationToZone,
            )
            ZoneSection(
                title = stringResource(R.string.settings_nav_zone_fab),
                zone = NavZone.FAB,
                routes = setup.fab,
                onMove = { route, delta -> viewModel.moveNavigation(NavZone.FAB, route, delta) },
                onMoveTo = viewModel::moveNavigationToZone,
            )
            ZoneSection(
                title = stringResource(R.string.settings_nav_zone_hidden),
                zone = NavZone.HIDDEN,
                routes = setup.hidden,
                onMove = { route, delta -> viewModel.moveNavigation(NavZone.HIDDEN, route, delta) },
                onMoveTo = viewModel::moveNavigationToZone,
            )
        }
    }
}

@Composable
private fun ZoneSection(
    title: String,
    zone: NavZone,
    routes: List<String>,
    onMove: (String, Int) -> Unit,
    onMoveTo: (String, NavZone) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (routes.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_nav_zone_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            TalexSegmentedGroup {
                routes.forEachIndexed { index, route ->
                    val destination = NavDestination.fromRoute(route) ?: return@forEachIndexed
                    NavRow(
                        destination = destination,
                        zone = zone,
                        index = index,
                        count = routes.size,
                        canMoveUp = index > 0,
                        canMoveDown = index < routes.lastIndex,
                        onMove = { delta -> onMove(route, delta) },
                        onMoveTo = { target -> onMoveTo(route, target) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavRow(
    destination: NavDestination,
    zone: NavZone,
    index: Int,
    count: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onMoveTo: (NavZone) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val label = stringResource(destination.labelRes)
    val density = LocalDensity.current
    val dragThreshold = with(density) { 36.dp.toPx() }
    var dragAccum by remember(destination.route) { mutableFloatStateOf(0f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .heightIn(min = 52.dp)
            .pointerInput(destination.route) {
                detectDragGestures(
                    onDragEnd = { dragAccum = 0f },
                    onDragCancel = { dragAccum = 0f },
                    onDrag = { change, drag ->
                        change.consume()
                        dragAccum += drag.y
                        if (dragAccum >= dragThreshold) {
                            onMove(1)
                            dragAccum = 0f
                        } else if (dragAccum <= -dragThreshold) {
                            onMove(-1)
                            dragAccum = 0f
                        }
                    },
                )
            }
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = stringResource(R.string.settings_navigation_move_up) +
                    ": " + label,
            )
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = stringResource(R.string.settings_navigation_move_down) +
                    ": " + label,
            )
        }
        IconButton(onClick = { menuOpen = true }) {
            Icon(
                imageVector = Icons.Outlined.DragHandle,
                contentDescription = stringResource(R.string.settings_navigation_move_zone) +
                    ": " + label,
            )
        }
        TalexMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            NavZone.entries.filter { it != zone }.forEach { target ->
                val blocked = target == NavZone.HIDDEN && destination.route == RouteKeys.SETTINGS
                DropdownMenuItem(
                    text = { Text(zoneLabel(target)) },
                    enabled = !blocked,
                    onClick = {
                        menuOpen = false
                        onMoveTo(target)
                    },
                )
            }
        }
    }
}

@Composable
private fun zoneLabel(zone: NavZone): String = stringResource(
    when (zone) {
        NavZone.DOCK -> R.string.settings_nav_zone_dock
        NavZone.FAB -> R.string.settings_nav_zone_fab
        NavZone.HIDDEN -> R.string.settings_nav_zone_hidden
    },
)
