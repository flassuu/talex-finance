package io.github.flassuu.talex.ui.component

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Counts the open [TalexDialog] windows. The shell needs to know whether a
 * dialog is on screen: when the calculator opens from inside one, it has to go
 * above that dialog window, which means its own transparent window instead of
 * the in-window frosted overlay used on ordinary screens.
 */
object DialogLayer {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    internal fun enter() = _count.update { it + 1 }

    internal fun exit() = _count.update { (it - 1).coerceAtLeast(0) }
}
