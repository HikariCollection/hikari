package app.hikari.presentation.manga

import app.hikari.core.common.preference.TriState
import app.hikari.data.download.model.Download
import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.chapter.model.applyFilters
import app.hikari.domain.chapter.model.withBookmarkNote
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.manga.model.chaptersFiltered
import app.hikari.ui.manga.ChapterList
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ChapterListEnhancementsTest {

    private fun chapterItem(
        id: Long,
        read: Boolean = false,
        note: String? = null,
    ): ChapterList.Item {
        val base = Chapter.create().copy(id = id, name = "Chapter $id", chapterNumber = id.toDouble(), read = read)
        val chapter = if (note != null) base.copy(memo = base.withBookmarkNote(note)) else base
        return ChapterList.Item(chapter = chapter, downloadState = Download.State.NOT_DOWNLOADED)
    }

    @Test
    fun `findChapterScrollTargetIndex finds next unread respecting sort order and missing gaps`() {
        val descending = listOf(
            chapterItem(5L, read = false),
            ChapterList.MissingCount("gap", 1),
            chapterItem(3L, read = false),
            chapterItem(2L, read = true),
            chapterItem(1L, read = true),
        )
        findChapterScrollTargetIndex(descending, sortDescending = true) shouldBe 2

        val ascending = descending.asReversed()
        findChapterScrollTargetIndex(ascending, sortDescending = false) shouldBe 2
    }

    @Test
    fun `findChapterScrollTargetIndex falls back to last read when all chapters are read`() {
        val allReadDesc = listOf(
            ChapterList.MissingCount("gap", 1),
            chapterItem(3L, read = true),
            chapterItem(2L, read = true),
        )
        findChapterScrollTargetIndex(allReadDesc, sortDescending = true) shouldBe 1

        val allReadAsc = listOf(
            chapterItem(2L, read = true),
            chapterItem(3L, read = true),
            ChapterList.MissingCount("gap", 1),
        )
        findChapterScrollTargetIndex(allReadAsc, sortDescending = false) shouldBe 1

        findChapterScrollTargetIndex(emptyList(), sortDescending = true).shouldBeNull()
        findChapterScrollTargetIndex(listOf(ChapterList.MissingCount("gap", 2)), sortDescending = false).shouldBeNull()
    }

    @Test
    fun `Manga notedFilter and applyFilters handle tri-state chapter note filtering`() {
        val noted = chapterItem(1L, note = "Important panel")
        val plain = chapterItem(2L, note = null)
        val blank = chapterItem(3L, note = "   ")
        val items = listOf(noted, plain, blank)

        val defaultManga = Manga.create().copy(chapterFlags = Manga.CHAPTER_SORT_ASC)
        defaultManga.notedFilter shouldBe TriState.DISABLED
        defaultManga.chaptersFiltered(TriState.DISABLED) shouldBe false
        items.applyFilters(defaultManga, TriState.DISABLED).map { it.id }.toList() shouldBe listOf(1L, 2L, 3L)

        val notedOnly = defaultManga.copy(chapterFlags = Manga.CHAPTER_SORT_ASC or Manga.CHAPTER_SHOW_NOTED)
        notedOnly.notedFilter shouldBe TriState.ENABLED_IS
        notedOnly.chaptersFiltered(TriState.DISABLED) shouldBe true
        items.applyFilters(notedOnly, TriState.DISABLED).map { it.id }.toList() shouldBe listOf(1L)

        val withoutNotes = defaultManga.copy(chapterFlags = Manga.CHAPTER_SORT_ASC or Manga.CHAPTER_SHOW_NOT_NOTED)
        withoutNotes.notedFilter shouldBe TriState.ENABLED_NOT
        withoutNotes.chaptersFiltered(TriState.DISABLED) shouldBe true
        items.applyFilters(withoutNotes, TriState.DISABLED).map { it.id }.toList() shouldBe listOf(2L, 3L)
    }
}
