package app.hikari.presentation.more.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.hikari.i18n.MR
import app.hikari.i18n.StringResource
import app.hikari.icons.materialsymbols.MaterialSymbols
import app.hikari.icons.materialsymbols.rounded.CollectionsBookmark
import app.hikari.icons.materialsymbols.rounded.LocalLibrary
import app.hikari.icons.materialsymbols.rounded.Schedule
import app.hikari.presentation.core.components.SectionCard
import app.hikari.presentation.core.components.material.padding
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.more.stats.components.ActivityStatsSection
import app.hikari.presentation.more.stats.components.BreakdownStatsSection
import app.hikari.presentation.more.stats.components.StatsItem
import app.hikari.presentation.more.stats.components.StatsOverviewItem
import app.hikari.presentation.more.stats.data.StatsData
import app.hikari.presentation.util.toDurationString
import app.hikari.source.model.SManga
import java.util.Locale
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun StatsScreenContent(
    state: StatsScreenState.Success,
    paddingValues: PaddingValues,
) {
    LazyColumn(
        contentPadding = paddingValues,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item {
            OverviewSection(state.overview)
        }
        item {
            TitlesStats(state.titles)
        }
        item {
            ChapterStats(state.chapters)
        }
        item {
            BookmarksAndNotesStats(state.bookmarksAndNotes)
        }
        item {
            TrackerStats(state.trackers)
        }
        item {
            ActivityStatsSection(state.activity)
        }
        if (state.breakdown.statuses.isNotEmpty()) {
            item {
                val statusItems = state.breakdown.statuses.map { item ->
                    StatsData.BreakdownItem(
                        label = stringResource(statusLabelRes(item.status)),
                        count = item.count,
                        fraction = item.fraction,
                    )
                }
                BreakdownStatsSection(
                    titleRes = MR.strings.status,
                    items = statusItems,
                )
            }
        }
        if (state.breakdown.topSources.isNotEmpty()) {
            item {
                BreakdownStatsSection(
                    titleRes = MR.strings.label_top_sources_section,
                    items = state.breakdown.topSources,
                )
            }
        }
        if (state.breakdown.topGenres.isNotEmpty()) {
            item {
                BreakdownStatsSection(
                    titleRes = MR.strings.label_top_genres_section,
                    items = state.breakdown.topGenres,
                )
            }
        }
    }
}

@Composable
private fun LazyItemScope.OverviewSection(
    data: StatsData.Overview,
) {
    val none = stringResource(MR.strings.none)
    val context = LocalContext.current
    val readDurationString = remember(data.totalReadDuration) {
        data.totalReadDuration
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }
    SectionCard(MR.strings.label_overview_section) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsOverviewItem(
                title = data.libraryMangaCount.toString(),
                subtitle = stringResource(MR.strings.in_library),
                icon = MaterialSymbols.Rounded.CollectionsBookmark,
            )
            StatsOverviewItem(
                title = readDurationString,
                subtitle = stringResource(MR.strings.label_read_duration),
                icon = MaterialSymbols.Rounded.Schedule,
            )
            StatsOverviewItem(
                title = data.completedMangaCount.toString(),
                subtitle = stringResource(MR.strings.label_completed_titles),
                icon = MaterialSymbols.Rounded.LocalLibrary,
            )
        }
    }
}

@Composable
private fun LazyItemScope.TitlesStats(
    data: StatsData.Titles,
) {
    SectionCard(MR.strings.label_titles_section) {
        Row {
            StatsItem(
                data.globalUpdateItemCount.toString(),
                stringResource(MR.strings.label_titles_in_global_update),
            )
            StatsItem(
                data.startedMangaCount.toString(),
                stringResource(MR.strings.label_started),
            )
            StatsItem(
                data.localMangaCount.toString(),
                stringResource(MR.strings.label_local),
            )
        }
    }
}

@Composable
private fun LazyItemScope.ChapterStats(
    data: StatsData.Chapters,
) {
    SectionCard(MR.strings.chapters) {
        Row {
            StatsItem(
                data.totalChapterCount.toString(),
                stringResource(MR.strings.label_total_chapters),
            )
            StatsItem(
                data.readChapterCount.toString(),
                stringResource(MR.strings.label_read_chapters),
            )
            StatsItem(
                data.downloadCount.toString(),
                stringResource(MR.strings.label_downloaded),
            )
        }
    }
}

@Composable
private fun LazyItemScope.BookmarksAndNotesStats(
    data: StatsData.BookmarksAndNotes,
) {
    SectionCard(MR.strings.label_bookmarks_and_notes) {
        Row {
            StatsItem(
                data.bookmarkedChaptersCount.toString(),
                stringResource(MR.strings.bookmarks_filter_bookmarks),
            )
            StatsItem(
                data.chapterNotesCount.toString(),
                stringResource(MR.strings.bookmarks_filter_chapter_notes),
            )
            StatsItem(
                data.seriesNotesCount.toString(),
                stringResource(MR.strings.bookmarks_filter_manga_notes),
            )
        }
    }
}

private fun statusLabelRes(status: Long): StringResource = when (status.toInt()) {
    SManga.ONGOING -> MR.strings.ongoing
    SManga.COMPLETED -> MR.strings.completed
    SManga.LICENSED -> MR.strings.licensed
    SManga.PUBLISHING_FINISHED -> MR.strings.publishing_finished
    SManga.CANCELLED -> MR.strings.cancelled
    SManga.ON_HIATUS -> MR.strings.on_hiatus
    else -> MR.strings.unknown
}

@Composable
private fun LazyItemScope.TrackerStats(
    data: StatsData.Trackers,
) {
    val notApplicable = stringResource(MR.strings.not_applicable)
    val meanScoreStr = remember(data.trackedTitleCount, data.meanScore) {
        if (data.trackedTitleCount > 0 && !data.meanScore.isNaN()) {
            // All other numbers are localized in English
            "%.2f ★".format(Locale.ENGLISH, data.meanScore)
        } else {
            notApplicable
        }
    }
    SectionCard(MR.strings.label_tracker_section) {
        Row {
            StatsItem(
                data.trackedTitleCount.toString(),
                stringResource(MR.strings.label_tracked_titles),
            )
            StatsItem(
                meanScoreStr,
                stringResource(MR.strings.label_mean_score),
            )
            StatsItem(
                data.trackerCount.toString(),
                stringResource(MR.strings.label_used),
            )
        }
    }
}
