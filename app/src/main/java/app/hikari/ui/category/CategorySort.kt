package app.hikari.ui.category

import app.hikari.domain.category.model.Category
import app.hikari.domain.library.model.LibraryManga

enum class CategorySortOption {
    NAME_ASC,
    NAME_DESC,
    COUNT_DESC,
    COUNT_ASC,
}

internal fun countLibraryMangaByCategory(libraryManga: List<LibraryManga>): Map<Long, Int> {
    if (libraryManga.isEmpty()) return emptyMap()
    val counts = HashMap<Long, Int>()
    for (item in libraryManga) {
        for (categoryId in item.categories.distinct()) {
            counts[categoryId] = (counts[categoryId] ?: 0) + 1
        }
    }
    return counts
}

internal fun sortCategories(
    categories: List<Category>,
    mangaCounts: Map<Long, Int>,
    option: CategorySortOption,
): List<Category> {
    return when (option) {
        CategorySortOption.NAME_ASC -> categories.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { it.name },
        )
        CategorySortOption.NAME_DESC -> categories.sortedWith(
            compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name },
        )
        CategorySortOption.COUNT_DESC -> categories.sortedWith(
            compareByDescending<Category> { mangaCounts[it.id] ?: 0 }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
        )
        CategorySortOption.COUNT_ASC -> categories.sortedWith(
            compareBy<Category> { mangaCounts[it.id] ?: 0 }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
        )
    }
}
