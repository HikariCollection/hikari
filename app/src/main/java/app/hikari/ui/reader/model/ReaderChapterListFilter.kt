package app.hikari.ui.reader.model

import androidx.compose.runtime.Immutable
import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.chapter.model.bookmarkNote
import app.hikari.domain.chapter.model.withBookmarkNote
import app.hikari.presentation.util.formatChapterNumber

internal enum class ReaderChapterListFilter {
    ALL,
    UNREAD,
    BOOKMARKED,
}

@Immutable
internal data class ReaderChapterListItem(
    val chapter: Chapter,
    val isCurrent: Boolean,
    val isDownloaded: Boolean,
    val isSkippedByReader: Boolean,
)

internal fun filterAndSortReaderChapters(
    items: List<ReaderChapterListItem>,
    query: String,
    filter: ReaderChapterListFilter,
    includeSkipped: Boolean,
    descending: Boolean,
): List<ReaderChapterListItem> {
    val search = query.trim()
    val filtered = items.filter { item ->
        val chapter = item.chapter
        (includeSkipped || !item.isSkippedByReader || item.isCurrent) &&
            when (filter) {
                ReaderChapterListFilter.ALL -> true
                ReaderChapterListFilter.UNREAD -> !chapter.read
                ReaderChapterListFilter.BOOKMARKED -> chapter.bookmark
            } &&
            (
                search.isEmpty() || chapter.name.contains(search, ignoreCase = true) ||
                    (chapter.isRecognizedNumber && formatChapterNumber(chapter.chapterNumber).contains(search)) ||
                    chapter.scanlator?.contains(search, ignoreCase = true) == true ||
                    chapter.bookmarkNote?.contains(search, ignoreCase = true) == true
                )
    }
    return if (descending) filtered.asReversed() else filtered
}

internal fun chapterListStartPage(chapter: Chapter, pageCount: Int): Int {
    return if (chapter.read) 0 else chapter.lastPageRead.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
}

internal fun applyBookmarkNote(chapter: Chapter, note: String?): Chapter {
    return chapter.copy(
        bookmark = chapter.bookmark || !note.isNullOrBlank(),
        memo = chapter.withBookmarkNote(note),
    )
}
