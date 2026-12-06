package app.hikari.domain.chapter.model

import app.hikari.core.common.preference.TriState
import app.hikari.data.download.DownloadManager
import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.chapter.service.getChapterSort
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.manga.model.applyFilter
import app.hikari.domain.manga.model.downloadedFilter
import app.hikari.source.local.isLocal
import app.hikari.ui.manga.ChapterList

/**
 * Applies the view filters to the list of chapters obtained from the database.
 * @return an observable of the list of chapters filtered and sorted.
 */
fun List<Chapter>.applyFilters(manga: Manga, downloadManager: DownloadManager): List<Chapter> {
    val isLocalManga = manga.isLocal()
    val unreadFilter = manga.unreadFilter
    val downloadedFilter = manga.downloadedFilter
    val bookmarkedFilter = manga.bookmarkedFilter
    val notedFilter = manga.notedFilter

    return filter { chapter -> applyFilter(unreadFilter) { !chapter.read } }
        .filter { chapter -> applyFilter(bookmarkedFilter) { chapter.bookmark } }
        .filter { chapter -> applyFilter(notedFilter) { !chapter.bookmarkNote.isNullOrBlank() } }
        .filter { chapter ->
            applyFilter(downloadedFilter) {
                val downloaded = downloadManager.isChapterDownloaded(
                    chapter.name,
                    chapter.scanlator,
                    chapter.url,
                    manga.title,
                    manga.source,
                )
                downloaded || isLocalManga
            }
        }
        .sortedWith(getChapterSort(manga))
}

/**
 * Applies the view filters to the list of chapters obtained from the database.
 * @return an observable of the list of chapters filtered and sorted.
 */
fun List<ChapterList.Item>.applyFilters(manga: Manga): Sequence<ChapterList.Item> =
    applyFilters(manga, manga.downloadedFilter)

internal fun List<ChapterList.Item>.applyFilters(
    manga: Manga,
    downloadedFilter: TriState,
): Sequence<ChapterList.Item> {
    val isLocalManga = manga.isLocal()
    val unreadFilter = manga.unreadFilter
    val bookmarkedFilter = manga.bookmarkedFilter
    val notedFilter = manga.notedFilter
    return asSequence()
        .filter { (chapter) -> applyFilter(unreadFilter) { !chapter.read } }
        .filter { (chapter) -> applyFilter(bookmarkedFilter) { chapter.bookmark } }
        .filter { (chapter) -> applyFilter(notedFilter) { !chapter.bookmarkNote.isNullOrBlank() } }
        .filter { applyFilter(downloadedFilter) { it.isDownloaded || isLocalManga } }
        .sortedWith { (chapter1), (chapter2) -> getChapterSort(manga).invoke(chapter1, chapter2) }
}
