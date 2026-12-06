package app.hikari.ui.library

import androidx.compose.runtime.Immutable
import app.hikari.source.model.SManga
import kotlin.random.Random

@Immutable
data class RandomMangaFilter(
    val unreadOnly: Boolean = false,
    val startedOnly: Boolean = false,
    val notStartedOnly: Boolean = false,
    val downloadedOnly: Boolean = false,
    val completedOnly: Boolean = false,
    val allCategories: Boolean = false,
) {
    fun toggleStartedOnly(): RandomMangaFilter = copy(
        startedOnly = !startedOnly,
        notStartedOnly = if (!startedOnly) false else notStartedOnly,
    )

    fun toggleNotStartedOnly(): RandomMangaFilter = copy(
        notStartedOnly = !notStartedOnly,
        startedOnly = if (!notStartedOnly) false else startedOnly,
    )
}

internal fun filterRandomCandidates(
    items: List<LibraryItem>,
    filter: RandomMangaFilter,
): List<LibraryItem> {
    return items
        .asSequence()
        .distinctBy { it.id }
        .filter { item -> !filter.unreadOnly || item.libraryManga.unreadCount > 0L }
        .filter { item -> !filter.startedOnly || item.libraryManga.hasStarted }
        .filter { item -> !filter.notStartedOnly || !item.libraryManga.hasStarted }
        .filter { item -> !filter.downloadedOnly || item.isLocal || item.downloadCount > 0 }
        .filter { item -> !filter.completedOnly || item.libraryManga.manga.status.toInt() == SManga.COMPLETED }
        .toList()
}

internal fun pickRandomCandidate(
    candidates: List<LibraryItem>,
    excludeMangaId: Long? = null,
    random: Random = Random.Default,
): LibraryItem? {
    if (candidates.isEmpty()) return null
    if (candidates.size == 1) return candidates.first()

    val pool = if (excludeMangaId != null) {
        candidates.filterNot { it.id == excludeMangaId }.ifEmpty { candidates }
    } else {
        candidates
    }
    return pool.random(random)
}
