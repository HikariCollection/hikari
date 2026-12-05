package app.hikari.ui.reader.model

import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.chapter.model.bookmarkNote
import app.hikari.domain.chapter.model.withBookmarkNote
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReaderChapterListFilterTest {
    private val first = item(1, "Prologue", 1.0)
    private val skipped = item(2, "The crossing", 2.25, skipped = true)
    private val current = item(3, "Arrival", 3.0, skipped = true, current = true, read = true)
    private val items = listOf(first, skipped, current)

    @Test
    fun `skipped chapters are hidden by default except for the current chapter`() {
        filterAndSortReaderChapters(items, "", ReaderChapterListFilter.ALL, false, false) shouldBe
            listOf(first, current)
        filterAndSortReaderChapters(items, "", ReaderChapterListFilter.ALL, true, true) shouldBe
            listOf(current, skipped, first)
    }

    @Test
    fun `filters combine with the selected chapter scope`() {
        filterAndSortReaderChapters(items, "", ReaderChapterListFilter.UNREAD, true, false) shouldBe
            listOf(first, skipped)
        filterAndSortReaderChapters(items, "", ReaderChapterListFilter.BOOKMARKED, true, false) shouldBe
            listOf(skipped)
        filterAndSortReaderChapters(items, "", ReaderChapterListFilter.BOOKMARKED, false, false) shouldBe
            emptyList()
    }

    @Test
    fun `search matches title number scanlator and note without regard to case`() {
        for (query in listOf(" CROSSING ", "2.25", "TEAM B", "reread")) {
            filterAndSortReaderChapters(items, query, ReaderChapterListFilter.ALL, true, false) shouldBe
                listOf(skipped)
        }
    }

    @Test
    fun `chapter jumps resume unread progress bounded by the target page count`() {
        chapterListStartPage(first.chapter.copy(lastPageRead = 6), 10) shouldBe 6
        chapterListStartPage(first.chapter.copy(lastPageRead = 6), 4) shouldBe 3
        chapterListStartPage(first.chapter.copy(lastPageRead = -1), 4) shouldBe 0
        chapterListStartPage(current.chapter.copy(lastPageRead = 6), 10) shouldBe 0
    }

    @Test
    fun `applyBookmarkNote sets note and bookmarks unbookmarked chapters`() {
        val updated = applyBookmarkNote(first.chapter, "Key scene")

        updated.bookmark shouldBe true
        updated.bookmarkNote shouldBe "Key scene"
    }

    @Test
    fun `applyBookmarkNote clears note while preserving bookmark state`() {
        val cleared = applyBookmarkNote(skipped.chapter, "  ")

        cleared.bookmark shouldBe true
        cleared.bookmarkNote shouldBe null
        filterAndSortReaderChapters(
            listOf(skipped.copy(chapter = cleared)),
            query = "reread",
            filter = ReaderChapterListFilter.BOOKMARKED,
            includeSkipped = true,
            descending = false,
        ) shouldBe emptyList()
    }

    private fun item(
        id: Long,
        title: String,
        number: Double,
        skipped: Boolean = false,
        current: Boolean = false,
        read: Boolean = false,
    ): ReaderChapterListItem {
        val chapter = Chapter.create().copy(id = id, name = title, chapterNumber = number, read = read)
        val entry = if (id == 2L) {
            chapter.copy(scanlator = "Team B", bookmark = true, memo = chapter.withBookmarkNote("Reread this"))
        } else {
            chapter
        }
        return ReaderChapterListItem(entry, isCurrent = current, isDownloaded = false, isSkippedByReader = skipped)
    }
}
