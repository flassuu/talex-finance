package io.github.flassuu.talex.core.undo

import androidx.annotation.StringRes
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A single app-level channel for "deleted, undo?" messages. Deletions happen on
 * screens that may close immediately afterwards (an entry form, for example), so
 * the snackbar and its undo action live in the shell above the navigation stack
 * instead of the screen that started the deletion.
 *
 * The action calls a repository directly; repositories are singletons, so it
 * stays valid after the originating ViewModel is gone.
 */
@Singleton
class UndoBus @Inject constructor() {

    data class Event(
        @StringRes val messageRes: Int,
        val undo: suspend () -> Unit,
        val nonce: Long = System.nanoTime(),
    )

    private val _events = MutableSharedFlow<Event>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val events: SharedFlow<Event> = _events.asSharedFlow()

    fun post(@StringRes messageRes: Int, undo: suspend () -> Unit) {
        _events.tryEmit(Event(messageRes = messageRes, undo = undo))
    }
}
