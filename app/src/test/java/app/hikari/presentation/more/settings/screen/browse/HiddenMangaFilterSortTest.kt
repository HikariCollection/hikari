package app.hikari.presentation.more.settings.screen.browse

import app.hikari.domain.manga.model.HiddenManga
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class HiddenMangaFilterSortTest {

    private val items = listOf(
        HiddenMangaItem(
            hiddenManga = HiddenManga(
                id = 1L,
                sourceId = 10L,
                url = "/a",
                title = "zeta Chronicle",
                thumbnailUrl = null,
                createdAt = Instant.fromEpochMilliseconds(3000L),
            ),
            sourceName = "MangaDex",
        ),
        HiddenMangaItem(
            hiddenManga = HiddenManga(
                id = 2L,
                sourceId = 20L,
                url = "/b",
                title = "Alpha Quest",
                thumbnailUrl = null,
                createdAt = Instant.fromEpochMilliseconds(1000L),
            ),
            sourceName = "Asura",
        ),
        HiddenMangaItem(
            hiddenManga = HiddenManga(
                id = 3L,
                sourceId = 10L,
                url = "/c",
                title = "Beta Tales",
                thumbnailUrl = null,
                createdAt = Instant.fromEpochMilliseconds(2000L),
            ),
            sourceName = "MangaDex",
        ),
    )

    @Test
    fun `invert selects all visible items when none are selected`() {
        invertHiddenMangaSelection(items, emptySet()) shouldBe setOf(1L, 2L, 3L)
    }

    @Test
    fun `invert clears a full selection`() {
        invertHiddenMangaSelection(items, setOf(1L, 2L, 3L)) shouldBe emptySet<Long>()
    }

    @Test
    fun `invert returns only unselected filtered items`() {
        invertHiddenMangaSelection(items.take(2), setOf(1L, 3L)) shouldBe setOf(2L)
    }

    @Test
    fun `buildHiddenMangaSourceFilters groups counts and sorts alphabetically`() {
        val filters = buildHiddenMangaSourceFilters(items)

        filters shouldBe listOf(
            HiddenMangaSourceFilter(sourceId = 20L, sourceName = "Asura", count = 1),
            HiddenMangaSourceFilter(sourceId = 10L, sourceName = "MangaDex", count = 2),
        )
    }

    @Test
    fun `filterAndSortHiddenManga filters by source and query`() {
        val bySource = filterAndSortHiddenManga(
            items = items,
            selectedSourceId = 10L,
            query = null,
            sort = HiddenMangaSort.RECENT,
        )
        bySource.map { it.hiddenManga.id } shouldBe listOf(1L, 3L)

        val byTitle = filterAndSortHiddenManga(
            items = items,
            selectedSourceId = null,
            query = "alpha",
            sort = HiddenMangaSort.RECENT,
        )
        byTitle.map { it.hiddenManga.id } shouldBe listOf(2L)

        val bySourceName = filterAndSortHiddenManga(
            items = items,
            selectedSourceId = null,
            query = "asura",
            sort = HiddenMangaSort.RECENT,
        )
        bySourceName.map { it.hiddenManga.id } shouldBe listOf(2L)
    }

    @Test
    fun `filterAndSortHiddenManga sorts by recent, oldest, and title`() {
        filterAndSortHiddenManga(items, null, null, HiddenMangaSort.RECENT)
            .map { it.hiddenManga.id } shouldBe listOf(1L, 3L, 2L)

        filterAndSortHiddenManga(items, null, null, HiddenMangaSort.OLDEST)
            .map { it.hiddenManga.id } shouldBe listOf(2L, 3L, 1L)

        filterAndSortHiddenManga(items, null, null, HiddenMangaSort.TITLE)
            .map { it.hiddenManga.id } shouldBe listOf(2L, 3L, 1L)
    }
}
