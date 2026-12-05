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

internal fun formatActivityBucketDate(date: LocalDate, pattern: String, locale: Locale): String =
    DateTimeFormatter.ofPattern(pattern, locale)
        .withDecimalStyle(DecimalStyle.of(locale))
        .format(date.toJavaLocalDate())
