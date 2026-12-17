package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.TalexPaddings

/** Shared geometry and chrome for the Overview, Navigation and Fan editors. */
internal fun layoutRowShape(index: Int, count: Int): Shape = when {
    count <= 1 || index == count - 1 -> RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp,
    )

    else -> RoundedCornerShape(4.dp)
}

@Composable
internal fun LayoutEditorHint(text: String, paddings: TalexPaddings) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = paddings.small),
    )
}

@Composable
internal fun LayoutZoneHeader(
    title: String,
    count: Int,
    height: Dp,
    paddings: TalexPaddings,
    modifier: Modifier = Modifier,
    limit: Int? = null,
    alertKey: Int = 0,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp,
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = paddings.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            LayoutCountBadge(count = count, limit = limit, alertKey = alertKey)
        }
    }
}

@Composable
internal fun LayoutEmptyRow(
    text: String,
    height: Dp,
    paddings: TalexPaddings,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(height),
        shape = layoutRowShape(index = 0, count = 1),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = paddings.medium),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun LayoutResetButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.settings_layout_reset))
    }
}
