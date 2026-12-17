package io.github.flassuu.talex.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.flassuu.talex.R

/**
 * A tonal drop-down used everywhere instead of a raw [DropdownMenu] (8.8). The
 * corner radius and container match the segmented surfaces.
 */
@Composable
fun TalexMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = content,
    )
}

/**
 * A compact overflow (three-dot) button. The icon is right-aligned inside a
 * 40 dp touch target so its right edge sits flush with the row's trailing
 * padding, mirroring the leading text inset.
 */
@Composable
fun TalexMoreMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bleedRight: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .offset(x = bleedRight)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = stringResource(R.string.more_actions),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * A dialogs container with the expressive corner and tonal surface (8.8). The
 * dialog spans the window minus a dock-like horizontal inset so forms have room
 * to breathe instead of being squeezed into the platform default width.
 */
@Composable
fun TalexDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    DisposableEffect(Unit) {
        DialogLayer.enter()
        onDispose { DialogLayer.exit() }
    }
    // When the calculator opens above a dialog, lift the dialog window by the
    // part of its content the panel would cover, capped to the free space
    // above and below so the dialog never leaves the screen.
    val calculator = LocalCalculatorController.current
    val calculatorOpen = calculator?.visible == true
    val panelHeightPx = calculator?.panelHeightPx ?: 0
    var dialogHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val systemInsetPx = with(density) { 96.dp.toPx() }
    val gapPx = with(density) { 24.dp.toPx() }
    val liftPx = remember(calculatorOpen, panelHeightPx, dialogHeightPx, screenHeightPx) {
        if (!calculatorOpen || panelHeightPx <= 0 || dialogHeightPx <= 0) {
            0f
        } else {
            val containerHeight = (screenHeightPx - systemInsetPx).coerceAtLeast(1f)
            val centeredTop = ((containerHeight - dialogHeightPx) / 2f).coerceAtLeast(0f)
            val dialogBottom = centeredTop + dialogHeightPx
            val panelTop = containerHeight - panelHeightPx - gapPx
            (dialogBottom - panelTop).coerceIn(0f, centeredTop)
        }
    }
    val lift by animateDpAsState(
        targetValue = with(density) { liftPx.toDp() },
        animationSpec = tween(durationMillis = 220),
        label = "dialogCalculatorLift",
    )
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = lift * 2)
            .onSizeChanged { dialogHeightPx = it.height },
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    )
}
