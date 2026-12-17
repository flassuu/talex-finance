package io.github.flassuu.talex.feature.categories

import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.sort.thenComparing
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import java.util.Locale

internal enum class CategorySort(val key: String) {
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc"),
    UNNECESSARY_FIRST("unnecessary_first"),
    ;

    companion object {
        fun fromKey(key: String?): CategorySort? = entries.firstOrNull { it.key == key }
    }
}

internal data class CategoryGroupData(
    val parent: Category,
    val children: List<Category>,
)

/**
 * Groups stay intact (Expense then Income, parent then children); the selected
 * sort orders parents and children inside those groups. Unnecessary first
 * promotes a parent group when either the parent or any child is marked, and
 * orders children with unnecessary ones first.
 */
internal fun categoryGroups(
    categories: List<Category>,
    kind: CategoryKind,
    sortKey: String = CategorySort.NAME_ASC.key,
    locale: Locale = Locale.getDefault(),
): List<CategoryGroupData> {
    val collator = localeCollator(locale)
    val ofKind = categories.filter { it.kind == kind }
    val childrenByParent = ofKind.filter { it.parentId != null }.groupBy { it.parentId }
    val itemComparator = categoryComparator(sortKey, collator)
    val parentComparator = when (sortKey) {
        CategorySort.UNNECESSARY_FIRST.key -> {
            val byName = collatorComparator<CategoryGroupData>(collator) { it.parent.name }
            Comparator<CategoryGroupData> { left, right ->
                val leftMarked = left.parent.unnecessary || left.children.any { it.unnecessary }
                val rightMarked = right.parent.unnecessary || right.children.any { it.unnecessary }
                when {
                    leftMarked == rightMarked -> 0
                    leftMarked -> -1
                    else -> 1
                }
            }
                .thenComparing(byName)
                .thenBy { it.parent.id }
        }

        else -> {
            val byName = when (sortKey) {
                CategorySort.NAME_DESC.key -> collatorComparator<Category>(
                    collator = collator,
                    descending = true,
                    selector = { it.name },
                )
                else -> collatorComparator<Category>(collator) { it.name }
            }
            Comparator<CategoryGroupData> { left, right ->
                byName.compare(left.parent, right.parent)
            }.thenBy { it.parent.id }
        }
    }
    return ofKind.filter { it.parentId == null }
        .map { parent ->
            CategoryGroupData(
                parent = parent,
                children = childrenByParent[parent.id].orEmpty().sortedWith(itemComparator),
            )
        }
        .sortedWith(parentComparator)
}

private fun categoryComparator(sortKey: String, collator: java.text.Collator): Comparator<Category> =
    when (sortKey) {
        CategorySort.NAME_DESC.key -> collatorComparator<Category>(
            collator = collator,
            descending = true,
            selector = { it.name },
        ).thenBy { it.id }

        CategorySort.UNNECESSARY_FIRST.key -> Comparator<Category> { left, right ->
            when {
                left.unnecessary == right.unnecessary -> 0
                left.unnecessary -> -1
                else -> 1
            }
        }
            .thenComparing(collatorComparator<Category>(collator) { it.name })
            .thenBy { it.id }

        else -> collatorComparator<Category>(collator) { it.name }.thenBy { it.id }
    }
