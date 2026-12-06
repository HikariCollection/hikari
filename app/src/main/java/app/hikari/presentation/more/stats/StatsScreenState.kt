package app.hikari.presentation.more.stats

import androidx.compose.runtime.Immutable
import app.hikari.presentation.more.stats.data.StatsData

sealed interface StatsScreenState {
    @Immutable
    data object Loading : StatsScreenState

    @Immutable
    data class Success(
        val overview: StatsData.Overview,
        val titles: StatsData.Titles,
        val chapters: StatsData.Chapters,
        val bookmarksAndNotes: StatsData.BookmarksAndNotes,
        val trackers: StatsData.Trackers,
        val activity: StatsData.Activity,
        val breakdown: StatsData.Breakdown,
    ) : StatsScreenState
}
