package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R

/**
 * The top-bar search pill. At [progress] = 0 it is a 46 dp circle with the
 * magnifier centred; at 1 it is a full pill with the query field and the same
 * icon at the trailing edge. The parent owns its position and width so the
 * bar can stretch out of the magnifier button.
 */
@Composable
fun TalexSearchBar(
    query: String,
    onQuery: (String) -> Unit,
    focusRequester: FocusRequester,
    expanded: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
    collapsedBackground: Boolean = true,
    onClickCollapsed: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val p = progress.coerceIn(0f, 1f)
    val backgroundAlpha = if (collapsedBackground) 1f else p.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = backgroundAlpha))
            .then(
                if (onClickCollapsed != null) {
                    Modifier.clickable(enabled = !expanded && p <= 0.05f, onClick = onClickCollapsed)
                } else {
                    Modifier
                },
            ),
    ) {
        if (expanded || p > 0.15f) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                enabled = expanded,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = ImeAction.Search,
                ),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 44.dp)
                    .focusRequester(focusRequester)
                    .graphicsLayer { alpha = p },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        val closeVisible = p > 0.5f
        val closeClickable = expanded && onClose != null
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = (3f + (8f - 3f) * p).dp)
                .size(40.dp)
                .graphicsLayer { rotationZ = 90f * p }
                .then(
                    if (closeClickable) {
                        Modifier.clickable(onClick = { onClose?.invoke() })
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { alpha = ((0.5f - p) * 4f).coerceIn(0f, 1f) },
            )
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = if (closeVisible) {
                    stringResource(R.string.search_close)
                } else {
                    null
                },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { alpha = ((p - 0.5f) * 4f).coerceIn(0f, 1f) },
            )
        }
    }
}
