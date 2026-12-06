package app.hikari.ui.updates

import app.hikari.data.download.model.Download
import app.hikari.domain.manga.model.MangaCover
import app.hikari.domain.updates.model.UpdatesWithRelations
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

@Execution(ExecutionMode.CONCURRENT)
class UpdatesSearchTest {

    @Test
    fun `matchesSearchQuery matches null, blank, title, chapter name, and scanlator`() {
        val update = sampleUpdate(
            mangaTitle = "Dandadan",
            chapterName = "Chapter 145: Alien Invasion",
            scanlator = "Hikari Scans",
        )

        update.matchesSearchQuery(null) shouldBe true
        update.matchesSearchQuery("") shouldBe true
        update.matchesSearchQuery("   ") shouldBe true
        update.matchesSearchQuery("danda") shouldBe true
        update.matchesSearchQuery("  INVASION  ") shouldBe true
        update.matchesSearchQuery("hikari") shouldBe true
        update.matchesSearchQuery("nonexistent") shouldBe false
    }

    @Test
    fun `matchesSearchQuery handles null scanlator without failing`() {
        val update = sampleUpdate(
            mangaTitle = "Solo Leveling",
            chapterName = "Chapter 10",
            scanlator = null,
        )

        update.matchesSearchQuery("solo") shouldBe true
        update.matchesSearchQuery("scanlator") shouldBe false
    }

    @Test
    fun `filterBySearchQuery preserves order and returns empty when no items match`() {
        val first = sampleItem(
            chapterId = 1L,
            mangaTitle = "One Piece",
            chapterName = "Chapter 1100",
            scanlator = "TCB",
        )
        val second = sampleItem(
            chapterId = 2L,
            mangaTitle = "Sakamoto Days",
            chapterName = "Chapter 150",
            scanlator = "Hikari",
        )
        val third = sampleItem(
            chapterId = 3L,
            mangaTitle = "Blue Box",
            chapterName = "Chapter 130",
            scanlator = "TCB",
        )
        val items = listOf(first, second, third)

        items.filterBySearchQuery(null).shouldContainExactly(first, second, third)
        items.filterBySearchQuery("  tcb ").shouldContainExactly(first, third)
        items.filterBySearchQuery("150").shouldContainExactly(second)
        items.filterBySearchQuery("missing").shouldBeEmpty()
    }

    private fun sampleItem(
        chapterId: Long,
        mangaTitle: String,
        chapterName: String,
        scanlator: String?,
    ): UpdatesItem = UpdatesItem(
        update = sampleUpdate(
            chapterId = chapterId,
            mangaTitle = mangaTitle,
            chapterName = chapterName,
            scanlator = scanlator,
        ),
        downloadStateProvider = { Download.State.NOT_DOWNLOADED },
        downloadProgressProvider = { 0 },
    )

    private fun sampleUpdate(
        chapterId: Long = 1L,
        mangaTitle: String,
        chapterName: String,
        scanlator: String?,
    ): UpdatesWithRelations = UpdatesWithRelations(
        mangaId = 10L,
        mangaTitle = mangaTitle,
        chapterId = chapterId,
        chapterName = chapterName,
        scanlator = scanlator,
        chapterUrl = "/chapter/$chapterId",
        read = false,
        bookmark = false,
        lastPageRead = 0,
        sourceId = 1L,
        dateFetch = Instant.fromEpochMilliseconds(1_000L),
        coverData = MangaCover(
            mangaId = 10L,
            sourceId = 1L,
            isMangaFavorite = true,
            url = null,
            lastModified = null,
        ),
    )
}
