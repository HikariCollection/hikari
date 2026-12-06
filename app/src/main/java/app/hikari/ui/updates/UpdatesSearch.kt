package app.hikari.ui.updates

import androidx.compose.ui.util.fastFilter
import app.hikari.domain.updates.model.UpdatesWithRelations

internal fun UpdatesWithRelations.matchesSearchQuery(query: String?): Boolean {
    val trimmed = query?.trim()
    if (trimmed.isNullOrEmpty()) return true
    return mangaTitle.contains(trimmed, ignoreCase = true) ||
        chapterName.contains(trimmed, ignoreCase = true) ||
        scanlator?.contains(trimmed, ignoreCase = true) == true
}

internal fun List<UpdatesItem>.filterBySearchQuery(query: String?): List<UpdatesItem> {
    if (query.isNullOrBlank()) return this
    return fastFilter { it.update.matchesSearchQuery(query) }
}
