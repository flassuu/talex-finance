package io.github.flassuu.talex.feature.labels

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.domain.model.Label
import io.github.flassuu.talex.domain.repository.LabelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LabelsViewModel @Inject constructor(
    private val labels: LabelRepository,
    private val undoBus: UndoBus,
) : ViewModel() {

    data class RenameState(
        val label: Label,
        val name: String,
        val icon: String? = label.icon,
        val error: AppError? = null,
        val busy: Boolean = false,
    )

    data class CreateState(
        val name: String = "",
        val icon: String? = null,
        val error: AppError? = null,
        val busy: Boolean = false,
    )

    data class UiMessage(
        val id: Long = System.nanoTime(),
        @StringRes val res: Int? = null,
        val error: AppError? = null,
    )

    data class UiState(
        val labels: List<Label> = emptyList(),
        val rename: RenameState? = null,
        val create: CreateState? = null,
        val delete: Label? = null,
        val message: UiMessage? = null,
        val loading: Boolean = false,
    )

    private data class LocalState(
        val rename: RenameState? = null,
        val create: CreateState? = null,
        val delete: Label? = null,
        val message: UiMessage? = null,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<UiState> = combine(labels.observeLabels(), local) { list, state ->
        UiState(list, state.rename, state.create, state.delete, state.message)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(loading = true),
    )

    fun startRename(label: Label) = local.update {
        it.copy(rename = RenameState(label = label, name = label.name))
    }

    fun startCreate() = local.update { it.copy(create = CreateState()) }

    fun onCreateNameChange(value: String) = local.update { state ->
        state.copy(create = state.create?.copy(name = value, error = null))
    }

    fun cancelCreate() = local.update { it.copy(create = null) }

    fun confirmCreate() {
        val create = local.value.create ?: return
        if (create.busy) return
        if (create.name.isBlank()) {
            local.update { it.copy(create = create.copy(error = AppError.NAME_REQUIRED)) }
            return
        }
        viewModelScope.launch {
            local.update { it.copy(create = create.copy(busy = true, error = null)) }
            when (val result = labels.findOrCreate(create.name)) {
                is Outcome.Success -> {
                    if (create.icon != null) labels.setIcon(result.value.id, create.icon)
                    local.update {
                        it.copy(create = null, message = UiMessage(res = R.string.label_created))
                    }
                }
                is Outcome.Failure -> local.update {
                    it.copy(create = create.copy(busy = false, error = result.error))
                }
            }
        }
    }

    fun onNameChange(value: String) = local.update { state ->
        state.copy(rename = state.rename?.copy(name = value, error = null))
    }

    fun onRenameIconChange(icon: String?) = local.update { state ->
        state.copy(rename = state.rename?.copy(icon = icon))
    }

    fun onCreateIconChange(icon: String?) = local.update { state ->
        state.copy(create = state.create?.copy(icon = icon))
    }

    fun cancelRename() = local.update { it.copy(rename = null) }

    fun confirmRename() {
        val rename = local.value.rename ?: return
        if (rename.busy) return
        if (rename.name.isBlank()) {
            local.update { it.copy(rename = rename.copy(error = AppError.NAME_REQUIRED)) }
            return
        }
        viewModelScope.launch {
            local.update { it.copy(rename = rename.copy(busy = true, error = null)) }
            when (val result = labels.rename(rename.label.id, rename.name)) {
                is Outcome.Success -> {
                    labels.setIcon(rename.label.id, rename.icon)
                    local.update {
                        it.copy(rename = null, message = UiMessage(res = R.string.label_renamed))
                    }
                }
                is Outcome.Failure -> local.update {
                    it.copy(rename = rename.copy(busy = false, error = result.error))
                }
            }
        }
    }

    fun requestDelete(label: Label) = local.update { it.copy(delete = label) }

    fun cancelDelete() = local.update { it.copy(delete = null) }

    fun confirmDelete() {
        val label = local.value.delete ?: return
        viewModelScope.launch {
            local.update { it.copy(delete = null) }
            when (val result = labels.delete(label.id)) {
                is Outcome.Success -> {
                    undoBus.post(R.string.undo_deleted_label) { labels.undoDelete() }
                    local.update { it.copy(message = null) }
                }

                is Outcome.Failure -> local.update {
                    it.copy(message = UiMessage(error = result.error))
                }
            }
        }
    }

    fun clearMessage() = local.update { it.copy(message = null) }
}
