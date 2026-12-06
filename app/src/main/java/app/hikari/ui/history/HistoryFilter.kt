package app.hikari.ui.history

import androidx.compose.runtime.Immutable
import app.hikari.domain.history.model.HistoryWithRelations
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

enum class HistoryDateFilter {
    ALL,
    TODAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
}

@Immutable
data class HistoryFilter(
    val dateFilter: HistoryDateFilter = HistoryDateFilter.ALL,
    val libraryOnly: Boolean = false,
) {
    val isActive: Boolean
        get() = dateFilter != HistoryDateFilter.ALL || libraryOnly
}

internal fun filterHistoryEntries(
    items: List<HistoryWithRelations>,
    filter: HistoryFilter,
    today: LocalDate,
    timeZone: TimeZone,
): List<HistoryWithRelations> {
    if (!filter.isActive) return items

    val minDate = when (filter.dateFilter) {
        HistoryDateFilter.ALL -> null
        HistoryDateFilter.TODAY -> today
        HistoryDateFilter.LAST_7_DAYS -> today.minus(6, DateTimeUnit.DAY)
        HistoryDateFilter.LAST_30_DAYS -> today.minus(29, DateTimeUnit.DAY)
    }

    return items.filter { item ->
        val matchesLibrary = !filter.libraryOnly || item.coverData.isMangaFavorite
        val matchesDate = if (minDate == null) {
            true
        } else {
            val readDate = item.readAt?.toLocalDateTime(timeZone)?.date
            readDate != null && readDate >= minDate
        }
        matchesLibrary && matchesDate
    }
}
