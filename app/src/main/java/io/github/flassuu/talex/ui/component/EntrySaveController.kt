package io.github.flassuu.talex.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Bridges the entry form and the dock's centre button: while a form is open and
 * has enough data to save, the dock's add button turns into a confirmation check
 * and saves the form when tapped. The form owns the state; the shell only reads
 * [ready] and forwards [save].
 */
class EntrySaveController {
    var ready by mutableStateOf(false)
        private set

    private var action: (() -> Unit)? = null

    fun bind(ready: Boolean, save: (() -> Unit)?) {
        this.ready = ready
        action = save
    }

    fun save() {
        action?.invoke()
    }

    fun clear() {
        ready = false
        action = null
    }
}

val LocalEntrySaveController = staticCompositionLocalOf<EntrySaveController?> { null }
