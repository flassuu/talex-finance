package io.github.flassuu.talex.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.ui.navigation.LocalDockScrollState

/**
 * Shows a message immediately, replacing the current one instead of queueing a
 * second snackbar behind it. Messages with an action (for example Undo) use the
 * longer duration so the timer at the bottom has time to run down.
 */
suspend fun SnackbarHostState.showTalexSnackbar(
    message: String,
    actionLabel: String? = null,
    withDismissAction: Boolean = false,
    duration: SnackbarDuration = if (actionLabel == null) {
        SnackbarDuration.Short
    } else {
        SnackbarDuration.Long
    },
): SnackbarResult {
    currentSnackbarData?.dismiss()
    return showSnackbar(message, actionLabel, withDismissAction, duration)
}

/**
 * The app snackbar: a tonal card the width of the dialogs, sitting just above
 * the floating dock, swipe-dismissible and with a thin timer bar on its bottom
 * edge that drains before it disappears.
 *
 * Every host shares the same bottom offset: the navigation bar inset plus a
 * fixed gap above the dock, following the dock down when it hides on scroll.
 * Passing [bottomPadding] overrides it for the rare special case.
 */
@Composable
fun TalexSnackbarHost(
    hostState: SnackbarHostState,
    bottomPadding: Dp? = null,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockVisible = LocalDockScrollState.current?.visible ?: true
    val adaptiveBottom by animateDpAsState(
        targetValue = if (dockVisible) navBottom + 88.dp else navBottom + 20.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "snackbarBottom",
    )
    SnackbarHost(
        hostState = hostState,
        modifier = Modifier.padding(
            start = 16.dp,
            end = 16.dp,
            bottom = bottomPadding ?: adaptiveBottom,
        ),
    ) { data ->
        key(data) {
            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = { value ->
                    if (value != SwipeToDismissBoxValue.Settled) {
                        data.dismiss()
                        true
                    } else {
                        false
                    }
                },
            )
            SwipeToDismissBox(
                state = dismissState,
                enableDismissFromStartToEnd = true,
                enableDismissFromEndToStart = true,
                backgroundContent = {},
                modifier = Modifier.fillMaxWidth(),
            ) {
                TalexSnackbar(data)
            }
        }
    }
}

@Composable
private fun TalexSnackbar(data: SnackbarData) {
    val durationMillis = when (data.visuals.duration) {
        SnackbarDuration.Short -> 4_000
        SnackbarDuration.Long -> 10_000
        SnackbarDuration.Indefinite -> null
    }
    val progress = remember(data) { Animatable(1f) }
    LaunchedEffect(data, durationMillis) {
        if (durationMillis != null) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing),
            )
        }
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                )
                data.visuals.actionLabel?.let { label ->
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = label,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (data.visuals.withDismissAction) {
                    IconButton(onClick = { data.dismiss() }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (durationMillis != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    )
                }
            }
        }
    }
}
