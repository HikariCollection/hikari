package app.hikari.presentation.manga

import app.hikari.ui.manga.ChapterList

internal fun findChapterScrollTargetIndex(
    items: List<ChapterList>,
    sortDescending: Boolean,
): Int? {
    val unreadIndex = if (sortDescending) {
        items.indexOfLast { it is ChapterList.Item && !it.chapter.read }
    } else {
        items.indexOfFirst { it is ChapterList.Item && !it.chapter.read }
    }
    if (unreadIndex >= 0) return unreadIndex

    val readIndex = if (sortDescending) {
        items.indexOfFirst { it is ChapterList.Item }
    } else {
        items.indexOfLast { it is ChapterList.Item }
    }
    return readIndex.takeIf { it >= 0 }
}
