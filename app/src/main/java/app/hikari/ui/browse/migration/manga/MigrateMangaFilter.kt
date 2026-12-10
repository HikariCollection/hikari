package app.hikari.ui.browse.migration.manga

import app.hikari.domain.manga.model.Manga

enum class MigrateMangaSort {
    TITLE_ASC,
    TITLE_DESC,
    DATE_ADDED_NEWEST,
    DATE_ADDED_OLDEST,
}

internal fun Manga.matchesMigrationSearch(query: String?): Boolean {
    val trimmed = query?.trim()
    if (trimmed.isNullOrEmpty()) return true
    return title.contains(trimmed, ignoreCase = true) ||
        author?.contains(trimmed, ignoreCase = true) == true ||
        artist?.contains(trimmed, ignoreCase = true) == true ||
        genre?.any { it.contains(trimmed, ignoreCase = true) } == true
}

internal fun List<Manga>.filterAndSortForMigration(
    query: String?,
    sort: MigrateMangaSort,
): List<Manga> {
    val filtered = if (query.isNullOrBlank()) {
        this
    } else {
        filter { it.matchesMigrationSearch(query) }
    }
    return when (sort) {
        MigrateMangaSort.TITLE_ASC -> filtered.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { it.title },
        )
        MigrateMangaSort.TITLE_DESC -> filtered.sortedWith(
            compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title },
        )
        MigrateMangaSort.DATE_ADDED_NEWEST -> filtered.sortedWith(
            compareBy<Manga, Long?>(nullsLast(reverseOrder())) { it.favoriteAt?.toEpochMilliseconds() }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title },
        )
        MigrateMangaSort.DATE_ADDED_OLDEST -> filtered.sortedWith(
            compareBy<Manga, Long?>(nullsLast()) { it.favoriteAt?.toEpochMilliseconds() }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title },
        )
    }
}

internal fun pruneMigrationSelection(
    allFavorites: List<Manga>,
    selectedIds: Set<Long>,
): Set<Long> {
    if (selectedIds.isEmpty()) return emptySet()
    val validIds = allFavorites.mapTo(HashSet()) { it.id }
    return selectedIds.filterTo(HashSet()) { it in validIds }
}

internal fun selectAllVisibleMigrationManga(
    visibleTitles: List<Manga>,
    selectedIds: Set<Long>,
): Set<Long> = selectedIds + visibleTitles.map { it.id }

internal fun invertVisibleMigrationSelection(
    visibleTitles: List<Manga>,
    selectedIds: Set<Long>,
): Set<Long> {
    val result = selectedIds.toHashSet()
    for (manga in visibleTitles) {
        if (!result.remove(manga.id)) {
            result.add(manga.id)
        }
    }
    return result
}
