package io.github.flassuu.talex.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.ui.motion.shakeOnError
import kotlinx.coroutines.delay

/** Fixed badge width so every layout row's trailing icon can center on it. */
internal val LayoutCountBadgeWidth = 48.dp

/**
 * The section counter pill shared by the layout editors. With [limit] it shows
 * `count/limit`; [alertKey] increments when the user tries to exceed the limit,
 * flashing the pill red once and shaking it horizontally with a damped decay.
 */
@Composable
internal fun LayoutCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
    limit: Int? = null,
    alertKey: Int = 0,
) {
    var flashing by remember { mutableStateOf(false) }
    LaunchedEffect(alertKey) {
        if (alertKey <= 0) return@LaunchedEffect
        flashing = true
        delay(180)
        flashing = false
    }
    val background by animateColorAsState(
        targetValue = if (flashing) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(durationMillis = if (flashing) 60 else 480),
        label = "layoutCountBackground",
    )
    val content by animateColorAsState(
        targetValue = if (flashing) {
            MaterialTheme.colorScheme.onError
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = if (flashing) 60 else 480),
        label = "layoutCountContent",
    )
    Surface(
        modifier = modifier
            .width(LayoutCountBadgeWidth)
            .shakeOnError(
                trigger = if (alertKey > 0) alertKey else null,
                amplitude = 6.dp,
            ),
        shape = CircleShape,
        color = background,
    ) {
        Text(
            text = if (limit != null) "$count/$limit" else count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        )
    }
}
