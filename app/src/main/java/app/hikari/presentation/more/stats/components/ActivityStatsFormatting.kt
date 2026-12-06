package app.hikari.presentation.more.stats.components

import app.hikari.presentation.more.stats.data.StatsData.DailyReadingBucket
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

internal fun resolveInitialBucketIndex(buckets: List<DailyReadingBucket>): Int =
    buckets.indexOfLast { it.durationMs > 0L }.takeIf { it >= 0 } ?: buckets.lastIndex

internal fun clampBucketIndex(index: Int, count: Int): Int = if (count > 0) index.coerceIn(0, count - 1) else -1

internal data class ActivityPeriodSummary(
    val totalDurationMs: Long,
    val totalChaptersRead: Int,
    val dailyAverageDurationMs: Long,
)

internal fun summarizeActivityPeriod(buckets: List<DailyReadingBucket>, windowDays: Int): ActivityPeriodSummary {
    val totalDurationMs = buckets.sumOf { it.durationMs }
    val totalChaptersRead = buckets.sumOf { it.chaptersRead }
    val averageDurationMs = if (windowDays > 0) totalDurationMs / windowDays else 0L
    return ActivityPeriodSummary(
        totalDurationMs = totalDurationMs,
        totalChaptersRead = totalChaptersRead,
        dailyAverageDurationMs = averageDurationMs,
    )
}

internal fun formatActivityBucketDate(date: LocalDate, pattern: String, locale: Locale): String =
    DateTimeFormatter.ofPattern(pattern, locale)
        .withDecimalStyle(DecimalStyle.of(locale))
        .format(date.toJavaLocalDate())
