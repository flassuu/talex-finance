package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings

/**
 * A shared draggable sheet with a handle, partial and full-height states, and
 * the app's tonal surface. Modelled on Tomato's license and language sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalexSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    fullHeight: Boolean = false,
    gesturesEnabled: Boolean = true,
    headerAction: (@Composable () -> Unit)? = null,
    headerContent: (@Composable () -> Unit)? = null,
    scrollable: Boolean = false,
    scrollHeight: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paddings = LocalTalexPaddings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Full-height sheets open straight to the expanded state: forcing a
        // fractional height on the content made the sheet re-measure against
        // itself and jitter forever while being dragged up.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = fullHeight || scrollable),
        sheetGesturesEnabled = gesturesEnabled,
        modifier = modifier,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = paddings.medium,
                    end = paddings.medium,
                    bottom = paddings.medium,
                ),
        ) {
            if (title != null || headerAction != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = paddings.small,
                            end = paddings.small,
                            top = paddings.small,
                            bottom = paddings.small,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    headerAction?.invoke()
                }
            }
            headerContent?.let { header ->
                header()
            }
            if (scrollable) {
                Column(
                    modifier = if (scrollHeight != null) {
                        Modifier.fillMaxWidth().heightIn(min = scrollHeight, max = scrollHeight)
                    } else {
                        Modifier.fillMaxWidth().heightIn(max = 520.dp)
                    }.verticalScroll(rememberScrollState()),
                    content = content,
                )
            } else {
                content()
            }
        }
    }
}

/** Standard inset used by sheet contents. */
val SheetContentPadding: PaddingValues
    @Composable get() {
        val paddings = LocalTalexPaddings.current
        return PaddingValues(horizontal = paddings.medium, vertical = paddings.small)
    }
