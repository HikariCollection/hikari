package app.hikari.presentation.more.stats.components

import app.hikari.presentation.more.stats.data.StatsData.DailyReadingBucket
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test
import java.util.Locale

class ActivityStatsFormattingTest {

    private val date = LocalDate(2026, 4, 13)
    private val inactive = DailyReadingBucket(date, 0L, 0)

    @Test
    fun `empty chart has no selection`() {
        resolveInitialBucketIndex(emptyList()) shouldBe -1
        clampBucketIndex(4, 0) shouldBe -1
    }

    @Test
    fun `inactive chart selects last day`() {
        resolveInitialBucketIndex(listOf(inactive, inactive)) shouldBe 1
    }

    @Test
    fun `chart selects most recent active day`() {
        val active = inactive.copy(durationMs = 3L)
        resolveInitialBucketIndex(listOf(active, inactive, active, inactive)) shouldBe 2
    }

    @Test
    fun `restored selection stays within visible range`() {
        clampBucketIndex(-2, 7) shouldBe 0
        clampBucketIndex(4, 7) shouldBe 4
        clampBucketIndex(28, 7) shouldBe 6
    }

    @Test
    fun `date follows locale pattern order and punctuation`() {
        formatActivityBucketDate(date, "MM/dd", Locale.US) shouldBe "04/13"
        formatActivityBucketDate(date, "dd.MM", Locale.GERMANY) shouldBe "13.04"
    }

    @Test
    fun `summarizeActivityPeriod totals duration, chapters, and averages over full window`() {
        val empty = summarizeActivityPeriod(emptyList(), windowDays = 7)
        empty shouldBe ActivityPeriodSummary(0L, 0, 0L)

        val buckets = listOf(
            DailyReadingBucket(date, durationMs = 70_000L, chaptersRead = 3),
            DailyReadingBucket(date, durationMs = 0L, chaptersRead = 0),
            DailyReadingBucket(date, durationMs = 140_000L, chaptersRead = 5),
        )
        summarizeActivityPeriod(buckets, windowDays = 7) shouldBe ActivityPeriodSummary(
            totalDurationMs = 210_000L,
            totalChaptersRead = 8,
            dailyAverageDurationMs = 30_000L,
        )
        summarizeActivityPeriod(buckets, windowDays = 30) shouldBe ActivityPeriodSummary(
            totalDurationMs = 210_000L,
            totalChaptersRead = 8,
            dailyAverageDurationMs = 7_000L,
        )
    }
}
