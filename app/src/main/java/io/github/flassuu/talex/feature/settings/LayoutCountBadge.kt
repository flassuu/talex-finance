package io.github.flassuu.talex.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * The section counter pill shared by the layout editors. With [limit] it shows
 * `count/limit`; [alertKey] increments when the user tries to exceed the limit,
 * bouncing the pill and blinking it red.
 */
@Composable
internal fun LayoutCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
    limit: Int? = null,
    alertKey: Int = 0,
) {
    var flashing by remember { mutableStateOf(false) }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(alertKey) {
        if (alertKey <= 0) return@LaunchedEffect
        flashing = true
        bounce.snapTo(1f)
        bounce.animateTo(1.28f, tween(durationMillis = 90))
        bounce.animateTo(0.94f, tween(durationMillis = 80))
        bounce.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 500f))
        delay(110)
        flashing = false
        delay(90)
        flashing = true
        delay(140)
        flashing = false
    }
    val background by animateColorAsState(
        targetValue = if (flashing) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(durationMillis = 80),
        label = "layoutCountBackground",
    )
    val content by animateColorAsState(
        targetValue = if (flashing) {
            MaterialTheme.colorScheme.onError
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 80),
        label = "layoutCountContent",
    )
    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = bounce.value
            scaleY = bounce.value
        },
        shape = CircleShape,
        color = background,
    ) {
        Text(
            text = if (limit != null) "$count/$limit" else count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}
