package app.hikari.ui.download

import app.hikari.data.download.model.Download

internal fun Download.matchesSearchQuery(query: String?): Boolean {
    val trimmed = query?.trim()
    if (trimmed.isNullOrEmpty()) return true
    return manga.title.contains(trimmed, ignoreCase = true) ||
        chapter.name.contains(trimmed, ignoreCase = true) ||
        source.name.contains(trimmed, ignoreCase = true)
}

internal fun List<Download>.toFilteredQueueSections(query: String?): List<DownloadQueueSection> {
    val filtered = if (query.isNullOrBlank()) {
        this
    } else {
        filter { it.matchesSearchQuery(query) }
    }
    return filtered
        .groupBy { it.source }
        .map { (source, downloads) -> DownloadQueueSection(source.id, source.name, downloads) }
}
