package app.hikari.ui.download

import app.hikari.data.download.model.Download
import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.manga.model.Manga
import app.hikari.source.online.HttpSource
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class DownloadQueueFilterTest {

    @Test
    fun `matchesSearchQuery matches null, blank, manga title, chapter name, and source name`() {
        val download = sampleDownload(
            mangaTitle = "Dandadan",
            chapterName = "Chapter 145: Alien Invasion",
            sourceId = 1L,
            sourceName = "MangaDex",
        )

        download.matchesSearchQuery(null) shouldBe true
        download.matchesSearchQuery("") shouldBe true
        download.matchesSearchQuery("   ") shouldBe true
        download.matchesSearchQuery("danda") shouldBe true
        download.matchesSearchQuery("  INVASION  ") shouldBe true
        download.matchesSearchQuery("dex") shouldBe true
        download.matchesSearchQuery("nonexistent") shouldBe false
    }

    @Test
    fun `toFilteredQueueSections groups matching downloads by source and handles empty results`() {
        val sourceA = mockSource(1L, "Source Alpha")
        val sourceB = mockSource(2L, "Source Beta")
        val first = sampleDownload(10L, "One Piece", "Chapter 1100", sourceA)
        val second = sampleDownload(11L, "Sakamoto Days", "Chapter 150", sourceB)
        val third = sampleDownload(12L, "Blue Box", "Chapter 130", sourceA)
        val queue = listOf(first, second, third)

        val unfiltered = queue.toFilteredQueueSections(null)
        unfiltered shouldHaveSize 2
        unfiltered[0].id shouldBe 1L
        unfiltered[0].downloads.shouldContainExactly(first, third)
        unfiltered[1].id shouldBe 2L
        unfiltered[1].downloads.shouldContainExactly(second)

        val bySource = queue.toFilteredQueueSections("  alpha ")
        bySource shouldHaveSize 1
        bySource[0].downloads.shouldContainExactly(first, third)

        val byChapter = queue.toFilteredQueueSections("150")
        byChapter shouldHaveSize 1
        byChapter[0].downloads.shouldContainExactly(second)

        queue.toFilteredQueueSections("missing").shouldBeEmpty()
    }

    private fun mockSource(id: Long, name: String): HttpSource = mockk<HttpSource> {
        every { this@mockk.id } returns id
        every { this@mockk.name } returns name
    }

    private fun sampleDownload(
        chapterId: Long = 1L,
        mangaTitle: String,
        chapterName: String,
        sourceId: Long,
        sourceName: String,
    ): Download = sampleDownload(
        chapterId = chapterId,
        mangaTitle = mangaTitle,
        chapterName = chapterName,
        source = mockSource(sourceId, sourceName),
    )

    private fun sampleDownload(
        chapterId: Long,
        mangaTitle: String,
        chapterName: String,
        source: HttpSource,
    ): Download = Download(
        source = source,
        manga = Manga.create().copy(id = 100L, source = source.id, title = mangaTitle),
        chapter = Chapter.create().copy(id = chapterId, mangaId = 100L, name = chapterName, url = "/c/$chapterId"),
    )
}
