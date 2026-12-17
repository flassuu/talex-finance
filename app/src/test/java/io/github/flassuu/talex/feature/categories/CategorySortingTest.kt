package io.github.flassuu.talex.feature.categories

import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class CategorySortingTest {
    private fun category(
        id: String,
        name: String,
        parentId: String? = null,
        unnecessary: Boolean = false,
        kind: CategoryKind = CategoryKind.EXPENSE,
    ) = Category(
        id = id,
        kind = kind,
        name = name,
        parentId = parentId,
        archived = false,
        unnecessary = unnecessary,
    )

    @Test
    fun unnecessaryFirstPromotesParentGroupWhenOnlyChildIsMarked() {
        val categories = listOf(
            category("plain", "Plain"),
            category("group", "Group"),
            category("child", "Child", parentId = "group", unnecessary = true),
            category("other-child", "Another", parentId = "group"),
        )
        val groups = categoryGroups(categories, CategoryKind.EXPENSE, CategorySort.UNNECESSARY_FIRST.key)
        assertEquals(listOf("group", "plain"), groups.map { it.parent.id })
        assertEquals(listOf("child", "other-child"), groups.first().children.map { it.id })
    }

    @Test
    fun nameDescendingSortsParentsAndChildrenInsideKind() {
        val categories = listOf(
            category("income", "Salary", kind = CategoryKind.INCOME),
            category("z", "Zebra"),
            category("a", "Äpfel"),
            category("a-child", "Banana", parentId = "z"),
            category("z-child", "Cherry", parentId = "z"),
        )
        val groups = categoryGroups(categories, CategoryKind.EXPENSE, CategorySort.NAME_DESC.key, Locale.GERMAN)
        assertEquals(listOf("z", "a"), groups.map { it.parent.id })
        assertEquals(listOf("z-child", "a-child"), groups.first().children.map { it.id })
    }
}
