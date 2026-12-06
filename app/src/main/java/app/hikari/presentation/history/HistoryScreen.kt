package app.hikari.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import app.hikari.app.di.appGraph
import app.hikari.domain.history.model.HistoryWithRelations
import app.hikari.domain.ui.UiPreferences
import app.hikari.i18n.MR
import app.hikari.icons.materialsymbols.MaterialSymbols
import app.hikari.icons.materialsymbols.rounded.DeleteSweep
import app.hikari.icons.materialsymbols.rounded.Share
import app.hikari.presentation.components.AppBar
import app.hikari.presentation.components.AppBarActions
import app.hikari.presentation.components.AppBarTitle
import app.hikari.presentation.components.SearchToolbar
import app.hikari.presentation.components.relativeDateText
import app.hikari.presentation.core.components.FastScrollLazyColumn
import app.hikari.presentation.core.components.ListGroupHeader
import app.hikari.presentation.core.components.material.Scaffold
import app.hikari.presentation.core.components.material.padding
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.core.screens.EmptyScreen
import app.hikari.presentation.core.screens.LoadingScreen
import app.hikari.presentation.core.util.collectAsState
import app.hikari.presentation.history.components.HistoryItem
import app.hikari.presentation.theme.HikariPreviewTheme
import app.hikari.presentation.util.rememberIs24HourSystem
import app.hikari.ui.history.HistoryDateFilter
import app.hikari.ui.history.HistoryFilter
import app.hikari.ui.history.HistoryViewModel
import kotlinx.datetime.LocalDate

@Composable
fun HistoryScreen(
    state: HistoryViewModel.State,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String?) -> Unit,
    onSelectDateFilter: (HistoryDateFilter) -> Unit,
    onToggleLibraryOnly: () -> Unit,
    onClickCover: (mangaId: Long) -> Unit,
    onClickResume: (mangaId: Long, chapterId: Long) -> Unit,
    onClickFavorite: (mangaId: Long) -> Unit,
    onDialogChange: (HistoryViewModel.Dialog?) -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            Column {
                SearchToolbar(
                    titleContent = { AppBarTitle(stringResource(MR.strings.history)) },
                    searchQuery = state.searchQuery,
                    onChangeSearchQuery = onSearchQueryChange,
                    actions = {
                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_export_history),
                                    icon = MaterialSymbols.Rounded.Share,
                                    onClick = {
                                        onDialogChange(HistoryViewModel.Dialog.Export)
                                    },
                                ),
                                AppBar.Action(
                                    title = stringResource(MR.strings.pref_clear_history),
                                    icon = MaterialSymbols.Rounded.DeleteSweep,
                                    onClick = {
                                        onDialogChange(HistoryViewModel.Dialog.DeleteAll)
                                    },
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )

                if (state.showFilters) {
                    HistoryFilterChipsRow(
                        filter = state.filter,
                        onSelectDateFilter = onSelectDateFilter,
                        onToggleLibraryOnly = onToggleLibraryOnly,
                    )
                    HorizontalDivider()
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        state.list.let {
            if (it == null) {
                LoadingScreen(Modifier.padding(contentPadding))
            } else if (it.isEmpty()) {
                val msg = if (!state.searchQuery.isNullOrEmpty() || state.filter.isActive) {
                    MR.strings.no_results_found
                } else {
                    MR.strings.information_no_recent_manga
                }
                EmptyScreen(
                    stringRes = msg,
                    modifier = Modifier.padding(contentPadding),
                )
            } else {
                HistoryScreenContent(
                    history = it,
                    contentPadding = contentPadding,
                    onClickCover = { history -> onClickCover(history.mangaId) },
                    onClickResume = { history -> onClickResume(history.mangaId, history.chapterId) },
                    onClickDelete = { item -> onDialogChange(HistoryViewModel.Dialog.Delete(item)) },
                    onClickFavorite = { history -> onClickFavorite(history.mangaId) },
                )
            }
        }
    }
}

@Composable
private fun HistoryScreenContent(
    history: List<HistoryUiModel>,
    contentPadding: PaddingValues,
    onClickCover: (HistoryWithRelations) -> Unit,
    onClickResume: (HistoryWithRelations) -> Unit,
    onClickDelete: (HistoryWithRelations) -> Unit,
    onClickFavorite: (HistoryWithRelations) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current
    val is24HourSystem = rememberIs24HourSystem()
    val timeFormat by remember { context.appGraph.uiPreferences.timeFormat }.collectAsState()
    val timeFormatter = remember(timeFormat, locale, is24HourSystem) {
        UiPreferences.timeFormat(timeFormat, locale.platformLocale, is24HourSystem)
    }

    FastScrollLazyColumn(
        contentPadding = contentPadding,
    ) {
        items(
            items = history,
            key = { "history-${it.hashCode()}" },
            contentType = {
                when (it) {
                    is HistoryUiModel.Header -> "header"
                    is HistoryUiModel.Item -> "item"
                }
            },
        ) { item ->
            when (item) {
                is HistoryUiModel.Header -> {
                    ListGroupHeader(
                        modifier = Modifier.animateItem(),
                        text = relativeDateText(item.date),
                    )
                }
                is HistoryUiModel.Item -> {
                    val value = item.item
                    HistoryItem(
                        modifier = Modifier.animateItem(),
                        history = value,
                        timeFormatter = timeFormatter,
                        onClickCover = { onClickCover(value) },
                        onClickResume = { onClickResume(value) },
                        onClickDelete = { onClickDelete(value) },
                        onClickFavorite = { onClickFavorite(value) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryFilterChipsRow(
    filter: HistoryFilter,
    onSelectDateFilter: (HistoryDateFilter) -> Unit,
    onToggleLibraryOnly: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item {
            FilterChip(
                selected = filter.dateFilter == HistoryDateFilter.ALL,
                onClick = { onSelectDateFilter(HistoryDateFilter.ALL) },
                label = { Text(text = stringResource(MR.strings.all)) },
            )
        }
        item {
            FilterChip(
                selected = filter.dateFilter == HistoryDateFilter.TODAY,
                onClick = { onSelectDateFilter(HistoryDateFilter.TODAY) },
                label = { Text(text = stringResource(MR.strings.relative_time_today)) },
            )
        }
        item {
            FilterChip(
                selected = filter.dateFilter == HistoryDateFilter.LAST_7_DAYS,
                onClick = { onSelectDateFilter(HistoryDateFilter.LAST_7_DAYS) },
                label = { Text(text = stringResource(MR.strings.label_last_7_days)) },
            )
        }
        item {
            FilterChip(
                selected = filter.dateFilter == HistoryDateFilter.LAST_30_DAYS,
                onClick = { onSelectDateFilter(HistoryDateFilter.LAST_30_DAYS) },
                label = { Text(text = stringResource(MR.strings.label_last_30_days)) },
            )
        }
        item {
            FilterChip(
                selected = filter.libraryOnly,
                onClick = onToggleLibraryOnly,
                label = { Text(text = stringResource(MR.strings.in_library)) },
            )
        }
    }
}

sealed interface HistoryUiModel {
    data class Header(val date: LocalDate) : HistoryUiModel
    data class Item(val item: HistoryWithRelations) : HistoryUiModel
}

@PreviewLightDark
@Composable
internal fun HistoryScreenPreviews(
    @PreviewParameter(HistoryviewModelStateProvider::class)
    historyState: HistoryViewModel.State,
) {
    HikariPreviewTheme {
        HistoryScreen(
            state = historyState,
            snackbarHostState = SnackbarHostState(),
            onSearchQueryChange = {},
            onSelectDateFilter = {},
            onToggleLibraryOnly = {},
            onClickCover = {},
            onClickResume = { _, _ -> run {} },
            onDialogChange = {},
            onClickFavorite = {},
        )
    }
}
