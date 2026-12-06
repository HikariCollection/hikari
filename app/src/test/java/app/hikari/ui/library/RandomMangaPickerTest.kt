package app.hikari.ui.library

import app.hikari.core.common.preference.TriState
import app.hikari.domain.library.model.LibraryManga
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.manga.model.applyFilter
import app.hikari.source.model.SManga
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test
import kotlin.random.Random

class RandomMangaPickerTest {

    private fun item(
        id: Long,
        totalChapters: Long = 10L,
        readCount: Long = 0L,
        downloadCount: Int = 0,
        isLocal: Boolean = false,
        status: Long = 0L,
        notes: String = "",
    ): LibraryItem {
        val libraryManga = LibraryManga(
            manga = Manga.create().copy(id = id, title = "Manga $id", status = status, notes = notes),
            categories = listOf(1L),
            totalChapters = totalChapters,
            readCount = readCount,
            bookmarkCount = 0L,
            latestUpload = null,
            chapterFetchedAt = null,
            lastRead = null,
        )
        return LibraryItem(
            libraryManga = libraryManga,
            downloadCount = downloadCount,
            unreadCount = libraryManga.unreadCount,
            isLocal = isLocal,
            sourceName = "Source",
            sourceLanguage = "en",
            badges = LibraryItem.Badges(downloadCount, libraryManga.unreadCount, isLocal, "en"),
        )
    }

    @Test
    fun `filterRandomCandidates deduplicates across categories and applies status filters`() {
        val unreadUnstarted = item(id = 1L, totalChapters = 10L, readCount = 0L)
        val unreadStarted = item(id = 2L, totalChapters = 10L, readCount = 4L)
        val completed = item(id = 3L, totalChapters = 10L, readCount = 10L)
        val duplicate = item(id = 2L, totalChapters = 10L, readCount = 4L)

        val allItems = listOf(unreadUnstarted, unreadStarted, completed, duplicate)

        filterRandomCandidates(allItems, RandomMangaFilter()).map { it.id } shouldContainExactly listOf(1L, 2L, 3L)
        filterRandomCandidates(
            allItems,
            RandomMangaFilter(unreadOnly = true),
        ).map { it.id } shouldContainExactly listOf(1L, 2L)
        filterRandomCandidates(
            allItems,
            RandomMangaFilter(startedOnly = true),
        ).map { it.id } shouldContainExactly listOf(2L, 3L)
        filterRandomCandidates(
            allItems,
            RandomMangaFilter(unreadOnly = true, startedOnly = true),
        ).map { it.id } shouldContainExactly listOf(2L)
    }

    @Test
    fun `pickRandomCandidate handles empty, single, and non-repeating rerolls`() {
        pickRandomCandidate(emptyList()).shouldBeNull()

        val sole = item(id = 1L)
        pickRandomCandidate(listOf(sole), excludeMangaId = 1L) shouldBe sole

        val two = listOf(item(id = 1L), item(id = 2L))
        val random = Random(42)
        repeat(20) {
            pickRandomCandidate(two, excludeMangaId = 1L, random = random)?.id shouldBe 2L
            pickRandomCandidate(two, excludeMangaId = 2L, random = random)?.id shouldBe 1L
        }

        val three = listOf(item(id = 1L), item(id = 2L), item(id = 3L))
        repeat(20) {
            pickRandomCandidate(three, excludeMangaId = 2L, random = random)?.id shouldNotBe 2L
        }
    }

    @Test
    fun `filterRandomCandidates applies downloaded, completed, and not-started filters`() {
        val downloaded = item(id = 1L, downloadCount = 2)
        val localCompleted = item(id = 2L, isLocal = true, status = SManga.COMPLETED.toLong(), readCount = 5L)
        val startedOngoing = item(id = 3L, status = SManga.ONGOING.toLong(), readCount = 3L)

        val allItems = listOf(downloaded, localCompleted, startedOngoing)

        filterRandomCandidates(
            allItems,
            RandomMangaFilter(downloadedOnly = true),
        ).map { it.id } shouldContainExactly listOf(1L, 2L)
        filterRandomCandidates(
            allItems,
            RandomMangaFilter(completedOnly = true),
        ).map { it.id } shouldContainExactly listOf(2L)
        filterRandomCandidates(
            allItems,
            RandomMangaFilter(notStartedOnly = true),
        ).map { it.id } shouldContainExactly listOf(1L)
    }

    @Test
    fun `startedOnly and notStartedOnly toggles are mutually exclusive`() {
        val started = RandomMangaFilter().toggleStartedOnly()
        started.startedOnly shouldBe true
        started.notStartedOnly shouldBe false

        val notStarted = started.toggleNotStartedOnly()
        notStarted.startedOnly shouldBe false
        notStarted.notStartedOnly shouldBe true

        val backToStarted = notStarted.toggleStartedOnly()
        backToStarted.startedOnly shouldBe true
        backToStarted.notStartedOnly shouldBe false
    }

    @Test
    fun `LibraryManga hasNotes filters blank, whitespace, and non-blank notes`() {
        val emptyNotes = item(id = 1L, notes = "").libraryManga
        val blankNotes = item(id = 2L, notes = "   ").libraryManga
        val withNotes = item(id = 3L, notes = "Check spin-off").libraryManga

        emptyNotes.hasNotes shouldBe false
        blankNotes.hasNotes shouldBe false
        withNotes.hasNotes shouldBe true

        val items = listOf(emptyNotes, blankNotes, withNotes)
        items.filter { applyFilter(TriState.DISABLED) { it.hasNotes } }.map { it.id } shouldContainExactly
            listOf(1L, 2L, 3L)
        items.filter { applyFilter(TriState.ENABLED_IS) { it.hasNotes } }.map { it.id } shouldContainExactly
            listOf(3L)
        items.filter { applyFilter(TriState.ENABLED_NOT) { it.hasNotes } }.map { it.id } shouldContainExactly
            listOf(1L, 2L)
    }
}
