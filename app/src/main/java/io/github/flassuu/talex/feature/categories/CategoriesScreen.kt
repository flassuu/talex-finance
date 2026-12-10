package io.github.flassuu.talex.feature.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.CategoryIcon
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.ui.component.TalexMoreMenuButton
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.usecase.CreateCategoryInput
import io.github.flassuu.talex.domain.usecase.CreateCategoryUseCase
import io.github.flassuu.talex.domain.usecase.RenameCategoryUseCase
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.categoryIconVector
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.ListSortOption
import io.github.flassuu.talex.ui.component.SortMenuButton
import io.github.flassuu.talex.ui.component.rememberListSort
import io.github.flassuu.talex.ui.component.labelRes
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.component.vector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val createCategory: CreateCategoryUseCase,
    private val renameCategory: RenameCategoryUseCase,
    private val colorPreferences: CategoryColorPreferences,
    private val undoBus: UndoBus,
) : ViewModel() {

    data class FormState(
        val id: String? = null,
        val kind: CategoryKind = CategoryKind.EXPENSE,
        val name: String = "",
        val parentId: String? = null,
        val parentName: String? = null,
        val color: Long = CategoryColorPreferences.random(),
        val icon: String? = null,
        val error: AppError? = null,
    )

    data class Message(val error: AppError, val categoryId: String?)

    private data class Local(
        val form: FormState? = null,
        val message: Message? = null,
    )

    data class UiState(
        val categories: List<Category> = emptyList(),
        val form: FormState? = null,
        val message: Message? = null,
        val parents: List<Category> = emptyList(),
        val colors: Map<String, Long> = emptyMap(),
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<UiState> = combine(
        categoryRepository.observeCategories(),
        local,
        colorPreferences.colors,
    ) { categories, l, colors ->
        val form = l.form
        val parents = if (form == null) {
            emptyList()
        } else {
            categories.filter {
                it.kind == form.kind && it.parentId == null && !it.archived && it.id != form.id &&
                    !(form.id != null && it.parentId == form.id)
            }
        }
        val resolvedColors = categories.associate {
            it.id to (colors[it.id] ?: colorPreferences.defaultFor(it.id))
        }
        UiState(categories, form, l.message, parents, resolvedColors)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun openCreate(kind: CategoryKind, parent: Category? = null) {
        local.value = Local(
            form = FormState(
                kind = kind,
                parentId = parent?.id,
                parentName = parent?.name,
                color = CategoryColorPreferences.random(),
            ),
        )
    }

    fun openEdit(category: Category) {
        local.value = Local(
            form = FormState(
                id = category.id,
                kind = category.kind,
                name = category.name,
                parentId = category.parentId,
                color = colorPreferences.colors.value[category.id]
                    ?: colorPreferences.defaultFor(category.id),
                icon = category.icon,
            ),
        )
    }

    fun closeForm() = local.update { it.copy(form = null) }

    fun onNameChange(value: String) = local.update { l ->
        l.form?.let { l.copy(form = it.copy(name = value, error = null)) } ?: l
    }

    fun onParentChange(id: String?) = local.update { l ->
        val form = l.form ?: return@update l
        val parent = uiState.value.parents.firstOrNull { it.id == id }
        l.copy(form = form.copy(parentId = parent?.id, parentName = parent?.name))
    }

    fun onColorChange(value: Long) = local.update { l ->
        l.form?.let { l.copy(form = it.copy(color = value)) } ?: l
    }

    fun onIconChange(key: String?) = local.update { l ->
        l.form?.let { l.copy(form = it.copy(icon = key)) } ?: l
    }

    fun save() {
        val form = local.value.form ?: return
        viewModelScope.launch {
            if (form.id == null) {
                when (val result = createCategory(
                    CreateCategoryInput(form.kind, form.name, form.parentId),
                )) {
                    is Outcome.Success -> {
                        colorPreferences.set(result.value.id, form.color)
                        categoryRepository.setIcon(result.value.id, form.icon)
                        local.update { it.copy(form = null, message = null) }
                    }

                    is Outcome.Failure -> local.update { l ->
                        l.form?.let { l.copy(form = it.copy(error = result.error)) } ?: l
                    }
                }
            } else {
                val parentResult = categoryRepository.updateParent(form.id, form.parentId)
                if (parentResult is Outcome.Failure) {
                    local.update { l ->
                        l.form?.let { l.copy(form = it.copy(error = parentResult.error)) } ?: l
                    }
                    return@launch
                }
                when (val result = renameCategory(form.id, form.name)) {
                    is Outcome.Success -> {
                        colorPreferences.set(form.id, form.color)
                        categoryRepository.setIcon(form.id, form.icon)
                        local.update { it.copy(form = null, message = null) }
                    }

                    is Outcome.Failure -> local.update { l ->
                        l.form?.let { l.copy(form = it.copy(error = result.error)) } ?: l
                    }
                }
            }
        }
    }

    fun setArchived(category: Category, archived: Boolean) {
        viewModelScope.launch {
            when (val result = categoryRepository.setArchived(category.id, archived)) {
                is Outcome.Success -> local.update { it.copy(message = null) }
                is Outcome.Failure -> local.update { it.copy(message = Message(result.error, null)) }
            }
        }
    }

    fun setUnnecessary(category: Category, unnecessary: Boolean) {
        viewModelScope.launch {
            when (val result = categoryRepository.setUnnecessary(category.id, unnecessary)) {
                is Outcome.Success -> local.update { it.copy(message = null) }
                is Outcome.Failure -> local.update { it.copy(message = Message(result.error, null)) }
            }
        }
    }

    fun delete(category: Category) {
        viewModelScope.launch {
            when (val result = categoryRepository.delete(category.id)) {
                is Outcome.Success -> {
                    undoBus.post(R.string.undo_deleted_category) { categoryRepository.undoDelete() }
                    local.update { it.copy(message = null) }
                }

                is Outcome.Failure -> local.update {
                    it.copy(message = Message(result.error, category.id))
                }
            }
        }
    }

    fun clearMessage() = local.update { it.copy(message = null) }
}

@Composable
fun CategoriesScreen(
    onViewTransactions: (String) -> Unit,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { message ->
        when (message.error) {
            AppError.CATEGORY_IN_USE -> stringResource(R.string.error_category_in_use)
            AppError.CATEGORY_HAS_CHILDREN -> stringResource(R.string.error_category_has_children)
            else -> errorMessage(message.error)
        }
    }
    val viewTransactionsLabel = stringResource(R.string.view_transactions)
    val sort = rememberListSort("categories", CategorySortOptions, CategorySort.NAME_ASC.key)

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val result = snackbarHostState.showTalexSnackbar(
            message = messageText ?: "",
            actionLabel = if (message.error == AppError.CATEGORY_IN_USE) viewTransactionsLabel else null,
        )
        if (result == SnackbarResult.ActionPerformed) {
            message.categoryId?.let(onViewTransactions)
        }
        viewModel.clearMessage()
    }

    TalexScreen(
        title = stringResource(R.string.categories_title),
        actions = { SortMenuButton(sort) },
        snackbarHost = { TalexSnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = dockContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SectionHeader(
                    title = stringResource(R.string.expense_section),
                    onAdd = { viewModel.openCreate(CategoryKind.EXPENSE) },
                )
            }
            items(categoryGroups(state.categories, CategoryKind.EXPENSE, sort.key), key = { it.parent.id }) { group ->
                CategoryGroup(
                    group = group,
                    colors = state.colors,
                    onEdit = { viewModel.openEdit(it) },
                    onAddChild = { viewModel.openCreate(it.kind, it) },
                    onArchive = { viewModel.setArchived(it, !it.archived) },
                    onToggleUnnecessary = { viewModel.setUnnecessary(it, !it.unnecessary) },
                    onDelete = { viewModel.delete(it) },
                )
            }
            item {
                SectionHeader(
                    title = stringResource(R.string.income_section),
                    onAdd = { viewModel.openCreate(CategoryKind.INCOME) },
                )
            }
            items(categoryGroups(state.categories, CategoryKind.INCOME, sort.key), key = { it.parent.id }) { group ->
                CategoryGroup(
                    group = group,
                    colors = state.colors,
                    onEdit = { viewModel.openEdit(it) },
                    onAddChild = { viewModel.openCreate(it.kind, it) },
                    onArchive = { viewModel.setArchived(it, !it.archived) },
                    onToggleUnnecessary = { viewModel.setUnnecessary(it, !it.unnecessary) },
                    onDelete = { viewModel.delete(it) },
                )
            }
        }
    }

    state.form?.let { form ->
        CategoryDialog(
            form = form,
            parents = state.parents,
            colors = state.colors,
            onDismiss = viewModel::closeForm,
            onNameChange = viewModel::onNameChange,
            onParentChange = viewModel::onParentChange,
            onColorChange = viewModel::onColorChange,
            onIconChange = viewModel::onIconChange,
            onConfirm = viewModel::save,
        )
    }
}

private data class CategoryGroupData(
    val parent: Category,
    val children: List<Category>,
)

private fun categoryGroups(
    categories: List<Category>,
    kind: CategoryKind,
    sortKey: String = CategorySort.NAME_ASC.key,
): List<CategoryGroupData> {
    val ofKind = categories.filter { it.kind == kind }
    val childrenByParent = ofKind.filter { it.parentId != null }.groupBy { it.parentId }
    val comparator = CategorySort.comparator(sortKey)
    return ofKind.filter { it.parentId == null }
        .sortedWith(comparator)
        .map { parent ->
            CategoryGroupData(
                parent = parent,
                children = childrenByParent[parent.id].orEmpty().sortedWith(comparator),
            )
        }
}

@Composable
private fun CategoryGroup(
    group: CategoryGroupData,
    colors: Map<String, Long>,
    onEdit: (Category) -> Unit,
    onAddChild: (Category) -> Unit,
    onArchive: (Category) -> Unit,
    onToggleUnnecessary: (Category) -> Unit,
    onDelete: (Category) -> Unit,
) {
    val rows = buildList {
        add(group.parent)
        addAll(group.children)
    }
    val parentColor = colors[group.parent.id]?.let { Color(it) }
        ?: MaterialTheme.colorScheme.primary
    TalexSegmentedGroup {
        rows.forEachIndexed { index, category ->
            CategoryRow(
                category = category,
                color = if (index == 0) {
                    parentColor
                } else {
                    parentColor.copy(alpha = (0.55f + index * 0.12f).coerceAtMost(1f))
                },
                depth = if (index == 0) 0 else 1,
                index = index,
                count = rows.size,
                onEdit = { onEdit(category) },
                onAddChild = { onAddChild(category) },
                onArchive = { onArchive(category) },
                onToggleUnnecessary = { onToggleUnnecessary(category) },
                onDelete = { onDelete(category) },
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onAdd) {
            Icon(imageVector = Icons.Outlined.Add, contentDescription = stringResource(R.string.add_category))
        }
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    color: Color,
    depth: Int,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onAddChild: () -> Unit,
    onArchive: () -> Unit,
    onToggleUnnecessary: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (depth > 0) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp).size(16.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(color),
                contentAlignment = Alignment.Center,
            ) {
                categoryIconVector(category.icon)?.let { glyph ->
                    Icon(
                        imageVector = glyph,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryDisplayName(category),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (category.archived) {
                    Text(
                        text = stringResource(R.string.category_archived_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (category.unnecessary) {
                    Text(
                        text = stringResource(R.string.category_unnecessary_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Box {
                TalexMoreMenuButton(onClick = { menuOpen = true })
                TalexMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit_action)) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    },
                )
                if (depth == 0 && !category.archived) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_subcategory)) },
                        onClick = {
                            menuOpen = false
                            onAddChild()
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (category.archived) R.string.unarchive_action else R.string.archive_action,
                            ),
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onArchive()
                    },
                )
                if (category.kind == CategoryKind.EXPENSE) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (category.unnecessary) {
                                        R.string.mark_not_unnecessary
                                    } else {
                                        R.string.mark_unnecessary
                                    },
                                ),
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onToggleUnnecessary()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete_action)) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
                }
            }
        }
    }
}

private fun shade(color: Color, amount: Float): Color = Color(
    red = color.red + (1f - color.red) * amount,
    green = color.green + (1f - color.green) * amount,
    blue = color.blue + (1f - color.blue) * amount,
    alpha = 1f,
)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CategoryDialog(
    form: CategoriesViewModel.FormState,
    parents: List<Category>,
    colors: Map<String, Long>,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onParentChange: (String?) -> Unit,
    onColorChange: (Long) -> Unit,
    onIconChange: (String?) -> Unit,
    onConfirm: () -> Unit,
) {
    var parentQuery by remember { mutableStateOf(form.parentName.orEmpty()) }
    var parentFocused by remember { mutableStateOf(false) }
    val filteredParents = remember(parentQuery, parents) {
        if (parentQuery.isBlank()) parents else parents.filter {
            it.name.contains(parentQuery.trim(), ignoreCase = true)
        }
    }
    val parentColor = form.parentId?.let { colors[it] }?.let { Color(it) }
    val swatches = parentColor?.let { base -> List(6) { i -> shade(base, 0.14f * i) } }
        ?: io.github.flassuu.talex.core.appearance.SeedColor.entries.map { Color(it.argb) }

    TalexDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (form.id == null) R.string.add_category else R.string.edit_category,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TalexTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.category_name_label),
                    singleLine = true,
                    isError = form.error == AppError.NAME_REQUIRED || form.error == AppError.NAME_TOO_LONG,
                    modifier = Modifier.fillMaxWidth(),
                )
                TalexTextField(
                    value = parentQuery,
                    onValueChange = { parentQuery = it },
                    label = stringResource(R.string.category_parent_optional),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    onFocusChanged = { parentFocused = it },
                )
                if (parentFocused) {
                    val count = 1 + filteredParents.size
                    TalexSegmentedGroup(
                        modifier = Modifier
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        SegmentedListItem(
                            title = stringResource(R.string.category_parent_none),
                            index = 0,
                            count = count,
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(6.dp),
                                        ),
                                )
                            },
                            trailingContent = if (form.parentId == null) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                            } else {
                                null
                            },
                            showChevron = false,
                            onClick = {
                                onParentChange(null)
                                parentQuery = ""
                                parentFocused = false
                            },
                        )
                        filteredParents.forEachIndexed { index, parent ->
                            SegmentedListItem(
                                title = parent.name,
                                index = index + 1,
                                count = count,
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(colors[parent.id] ?: 0xFFBDBDBD)),
                                    )
                                },
                                trailingContent = if (form.parentId == parent.id) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                                } else {
                                    null
                                },
                                showChevron = false,
                                onClick = {
                                    onParentChange(parent.id)
                                    parentQuery = parent.name
                                    parentFocused = false
                                },
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.category_color_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ColorPalette(
                    swatches = swatches,
                    selected = form.color,
                    onSelect = onColorChange,
                )
                Text(
                    text = stringResource(R.string.category_icon_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CategoryIconPicker(
                    selected = form.icon,
                    accent = Color(form.color),
                    onSelect = onIconChange,
                )
                form.error?.let { error ->
                    Text(
                        text = errorMessage(error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.save_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
    )
}

@Composable
private fun ColorPalette(
    swatches: List<Color>,
    selected: Long,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        swatches.chunked(6).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { candidate ->
                    val active = selected == candidate.toArgb().toLong()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(candidate)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelect(candidate.toArgb().toLong()) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = contrastOn(candidate),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                repeat(6 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun contrastOn(color: Color): Color =
    if (color.luminance() > 0.5f) Color(0xE6000000) else Color(0xE6FFFFFF)

/** A compact grid of the curated category icons plus a "no icon" choice. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CategoryIconPicker(
    selected: String?,
    accent: Color,
    onSelect: (String?) -> Unit,
) {
    val size = 44.dp
    val border = MaterialTheme.colorScheme.outlineVariant
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val noneActive = selected == null
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (noneActive) {
                        accent.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                )
                .border(
                    width = if (noneActive) 2.dp else 1.dp,
                    color = if (noneActive) accent else border,
                    shape = RoundedCornerShape(12.dp),
                )
                .clickable { onSelect(null) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.category_icon_none),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        CategoryIcon.entries.forEach { icon ->
            val active = selected == icon.key
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (active) {
                            accent.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    )
                    .border(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) accent else border,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelect(if (active) null else icon.key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon.vector,
                    contentDescription = stringResource(icon.labelRes),
                    tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private enum class CategorySort(val key: String) {
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc"),
    UNNECESSARY_FIRST("unnecessary_first"),
    ;

    companion object {
        fun comparator(key: String): Comparator<Category> = when (key) {
            NAME_DESC.key -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
            UNNECESSARY_FIRST.key -> compareByDescending<Category> { it.unnecessary }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            else -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
    }
}

private val CategorySortOptions = listOf(
    ListSortOption(CategorySort.NAME_ASC.key, R.string.sort_name_asc),
    ListSortOption(CategorySort.NAME_DESC.key, R.string.sort_name_desc),
    ListSortOption(CategorySort.UNNECESSARY_FIRST.key, R.string.sort_unnecessary_first),
)
