package io.github.flassuu.talex.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import kotlinx.coroutines.delay

/** One action inside a [TalexActionsCapsule]. */
data class TalexCapsuleAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

/**
 * A top-bar action set that stays quiet: a plain three-dot button until tapped,
 * then a tonal capsule with the actions that folds back on its own after five
 * seconds. Used by the entry form and the account detail so their chrome is the
 * same.
 */
@Composable
fun TalexActionsCapsule(
    actions: List<TalexCapsuleAction>,
    modifier: Modifier = Modifier,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = LocalTalexHaptics.current

    fun setExpanded(value: Boolean) {
        if (expanded != value) {
            expanded = value
            onExpandedChange(value)
        }
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            delay(5_000)
            setExpanded(false)
        }
    }

    val capsule by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "actionsCapsule",
    )
    val dotsRotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 0f,
        animationSpec = tween(180),
        label = "actionsCapsuleDots",
    )

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(capsule),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions.forEach { action ->
                    IconButton(
                        onClick = {
                            haptics?.perform(Feel.Tap)
                            setExpanded(false)
                            action.onClick()
                        },
                        enabled = action.enabled,
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.contentDescription,
                        )
                    }
                }
            }
        }
        IconButton(
            onClick = {
                haptics?.perform(Feel.Tap)
                setExpanded(!expanded)
            },
        ) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = stringResource(
                    if (expanded) R.string.entry_actions_collapse
                    else R.string.entry_actions_expand,
                ),
                modifier = Modifier.rotate(dotsRotation),
            )
        }
    }
}
