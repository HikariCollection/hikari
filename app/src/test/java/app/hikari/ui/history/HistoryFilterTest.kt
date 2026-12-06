package app.hikari.ui.history

import app.hikari.domain.history.model.HistoryWithRelations
import app.hikari.domain.manga.model.MangaCover
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class HistoryFilterTest {

    private val timeZone = TimeZone.UTC
    private val today = LocalDate(2026, 12, 6)

    private fun entry(
        id: Long,
        daysAgo: Int? = 0,
        favorite: Boolean = false,
    ): HistoryWithRelations {
        val readAt: Instant? = daysAgo?.let {
            today.minus(it, DateTimeUnit.DAY).atTime(12, 0).toInstant(timeZone)
        }
        return HistoryWithRelations(
            id = id,
            chapterId = id * 10,
            mangaId = id * 100,
            title = "Manga $id",
            chapterNumber = id.toDouble(),
            readAt = readAt,
            readDuration = 1_000L,
            coverData = MangaCover(
                mangaId = id * 100,
                sourceId = 1L,
                isMangaFavorite = favorite,
                url = null,
                lastModified = null,
            ),
        )
    }

    @Test
    fun `date filters enforce inclusive calendar-day windows and null readAt rules`() {
        val todayEntry = entry(1L, daysAgo = 0)
        val sixDaysAgo = entry(2L, daysAgo = 6)
        val sevenDaysAgo = entry(3L, daysAgo = 7)
        val twentyNineDaysAgo = entry(4L, daysAgo = 29)
        val thirtyDaysAgo = entry(5L, daysAgo = 30)
        val unreadTimestamp = entry(6L, daysAgo = null)
        val items = listOf(todayEntry, sixDaysAgo, sevenDaysAgo, twentyNineDaysAgo, thirtyDaysAgo, unreadTimestamp)

        filterHistoryEntries(items, HistoryFilter(HistoryDateFilter.ALL), today, timeZone)
            .map { it.id } shouldContainExactly listOf(1L, 2L, 3L, 4L, 5L, 6L)

        filterHistoryEntries(items, HistoryFilter(HistoryDateFilter.TODAY), today, timeZone)
            .map { it.id } shouldContainExactly listOf(1L)

        filterHistoryEntries(items, HistoryFilter(HistoryDateFilter.LAST_7_DAYS), today, timeZone)
            .map { it.id } shouldContainExactly listOf(1L, 2L)

        filterHistoryEntries(items, HistoryFilter(HistoryDateFilter.LAST_30_DAYS), today, timeZone)
            .map { it.id } shouldContainExactly listOf(1L, 2L, 3L, 4L)
    }

    @Test
    fun `libraryOnly combines with date filters and reports isActive`() {
        HistoryFilter().isActive shouldBe false
        HistoryFilter(HistoryDateFilter.TODAY).isActive shouldBe true
        HistoryFilter(libraryOnly = true).isActive shouldBe true

        val favToday = entry(1L, daysAgo = 0, favorite = true)
        val nonFavToday = entry(2L, daysAgo = 0, favorite = false)
        val favOld = entry(3L, daysAgo = 10, favorite = true)
        val items = listOf(favToday, nonFavToday, favOld)

        filterHistoryEntries(
            items,
            HistoryFilter(dateFilter = HistoryDateFilter.LAST_7_DAYS, libraryOnly = true),
            today,
            timeZone,
        ).map { it.id } shouldContainExactly listOf(1L)
    }
}
