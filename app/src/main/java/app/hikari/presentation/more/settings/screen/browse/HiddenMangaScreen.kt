package app.hikari.presentation.more.settings.screen.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hikari.core.common.i18n.pluralStringResource
import app.hikari.core.common.i18n.stringResource
import app.hikari.domain.manga.model.HiddenManga
import app.hikari.i18n.MR
import app.hikari.icons.materialsymbols.MaterialSymbols
import app.hikari.icons.materialsymbols.rounded.FlipToBack
import app.hikari.icons.materialsymbols.rounded.SelectAll
import app.hikari.icons.materialsymbols.rounded.SortByAlpha
import app.hikari.icons.materialsymbols.roundedfilled.Visibility
import app.hikari.presentation.components.AppBar
import app.hikari.presentation.components.AppBarActions
import app.hikari.presentation.components.AppBarTitle
import app.hikari.presentation.components.DropdownMenu
import app.hikari.presentation.components.RadioMenuItem
import app.hikari.presentation.components.SearchToolbar
import app.hikari.presentation.core.components.FastScrollLazyColumn
import app.hikari.presentation.core.components.material.Scaffold
import app.hikari.presentation.core.components.material.padding
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.core.screens.EmptyScreen
import app.hikari.presentation.core.screens.LoadingScreen
import app.hikari.presentation.core.util.plus
import app.hikari.presentation.core.util.selectedBackground
import app.hikari.presentation.manga.components.DotSeparatorText
import app.hikari.presentation.manga.components.MangaCover
import app.hikari.presentation.util.Screen
import app.hikari.presentation.util.relativeTimeSpanString
import app.hikari.ui.manga.MangaScreen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest
import app.hikari.domain.manga.model.MangaCover as MangaCoverModel

class HiddenMangaScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val viewModel = metroViewModel<HiddenMangaViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(Unit) {
            viewModel.events.collectLatest { event ->
                when (event) {
                    is HiddenMangaViewModel.Event.OpenManga -> {
                        navigator.push(MangaScreen(event.mangaId, fromSource = true))
                    }
                    is HiddenMangaViewModel.Event.Unhidden -> {
                        val result = snackbarHostState.showSnackbar(
                            message = context.pluralStringResource(
                                MR.plurals.manga_unhidden,
                                event.items.size,
                                event.items.size,
                            ),
                            actionLabel = context.stringResource(MR.strings.action_undo),
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoUnhide(event.items)
                        }
                    }
                }
            }
        }

        when (val current = state) {
            is HiddenMangaScreenState.Loading -> LoadingScreen()
            is HiddenMangaScreenState.Success -> {
                HiddenMangaContentScreen(
                    state = current,
                    snackbarHostState = snackbarHostState,
                    onClickItem = viewModel::openManga,
                    onClickUnhide = viewModel::unhide,
                    onToggleSelection = viewModel::toggleSelection,
                    onClearSelection = viewModel::clearSelection,
                    onSelectAll = viewModel::selectAll,
                    onInvertSelection = viewModel::invertSelection,
                    onUnhideSelected = viewModel::unhideSelected,
                    onSelectSource = viewModel::selectSource,
                    onSelectSort = viewModel::setSort,
                    onShowUnhideAllDialog = viewModel::showUnhideAllConfirmDialog,
                    onDismissUnhideAllDialog = viewModel::dismissUnhideAllConfirmDialog,
                    onConfirmUnhideAll = viewModel::unhideAll,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    navigateUp = navigator::pop,
                )
            }
        }
    }
}

@Composable
private fun HiddenMangaContentScreen(
    state: HiddenMangaScreenState.Success,
    snackbarHostState: SnackbarHostState,
    onClickItem: (HiddenManga) -> Unit,
    onClickUnhide: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    onUnhideSelected: () -> Unit,
    onSelectSource: (Long?) -> Unit,
    onSelectSort: (HiddenMangaSort) -> Unit,
    onShowUnhideAllDialog: () -> Unit,
    onDismissUnhideAllDialog: () -> Unit,
    onConfirmUnhideAll: () -> Unit,
    onSearchQueryChange: (String?) -> Unit,
    navigateUp: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = state.selectionMode) {
        onClearSelection()
    }

    Scaffold(
        topBar = { scrollBehavior ->
            Column {
                if (state.selectionMode) {
                    AppBar(
                        titleContent = { Text(text = "${state.selectedIds.size}") },
                        actions = {
                            AppBarActions(
                                listOf(
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_all),
                                        icon = MaterialSymbols.Rounded.SelectAll,
                                        onClick = onSelectAll,
                                    ),
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_inverse),
                                        icon = MaterialSymbols.Rounded.FlipToBack,
                                        onClick = onInvertSelection,
                                    ),
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_unhide),
                                        icon = MaterialSymbols.RoundedFilled.Visibility,
                                        onClick = onUnhideSelected,
                                    ),
                                ),
                            )
                        },
                        isActionMode = true,
                        onCancelActionMode = onClearSelection,
                    )
                } else {
                    SearchToolbar(
                        titleContent = { AppBarTitle(stringResource(MR.strings.pref_hidden_manga)) },
                        searchQuery = state.searchQuery,
                        onChangeSearchQuery = onSearchQueryChange,
                        placeholderText = stringResource(MR.strings.search_hidden_manga),
                        navigateUp = navigateUp,
                        actions = {
                            if (state.totalCount > 0) {
                                Box {
                                    AppBarActions(
                                        listOf(
                                            AppBar.Action(
                                                title = stringResource(MR.strings.action_sort),
                                                icon = MaterialSymbols.Rounded.SortByAlpha,
                                                onClick = { sortMenuExpanded = true },
                                            ),
                                        ),
                                    )
                                    DropdownMenu(
                                        expanded = sortMenuExpanded,
                                        onDismissRequest = { sortMenuExpanded = false },
                                    ) {
                                        RadioMenuItem(
                                            text = { Text(stringResource(MR.strings.sort_recent)) },
                                            isChecked = state.sort == HiddenMangaSort.RECENT,
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSelectSort(HiddenMangaSort.RECENT)
                                            },
                                        )
                                        RadioMenuItem(
                                            text = { Text(stringResource(MR.strings.sort_oldest)) },
                                            isChecked = state.sort == HiddenMangaSort.OLDEST,
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSelectSort(HiddenMangaSort.OLDEST)
                                            },
                                        )
                                        RadioMenuItem(
                                            text = { Text(stringResource(MR.strings.sort_title)) },
                                            isChecked = state.sort == HiddenMangaSort.TITLE,
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSelectSort(HiddenMangaSort.TITLE)
                                            },
                                        )
                                    }
                                }
                                if (state.items.isNotEmpty()) {
                                    AppBarActions(
                                        listOf(
                                            AppBar.OverflowAction(
                                                title = stringResource(MR.strings.action_unhide_all),
                                                onClick = onShowUnhideAllDialog,
                                            ),
                                        ),
                                    )
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }

                if (!state.selectionMode && state.availableSources.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = MaterialTheme.padding.small),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    ) {
                        FilterChip(
                            selected = state.selectedSourceId == null,
                            onClick = { onSelectSource(null) },
                            label = { Text("${stringResource(MR.strings.all)} (${state.totalCount})") },
                        )
                        state.availableSources.forEach { source ->
                            FilterChip(
                                selected = state.selectedSourceId == source.sourceId,
                                onClick = {
                                    onSelectSource(
                                        if (state.selectedSourceId == source.sourceId) null else source.sourceId,
                                    )
                                },
                                label = { Text("${source.sourceName} (${source.count})") },
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        if (state.items.isEmpty()) {
            EmptyScreen(
                stringRes = if (state.totalCount == 0) MR.strings.empty_hidden_manga else MR.strings.no_results_found,
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        FastScrollLazyColumn(
            contentPadding = paddingValues + PaddingValues(vertical = 8.dp),
        ) {
            items(
                items = state.items,
                key = { it.hiddenManga.id },
            ) { item ->
                val isSelected = item.hiddenManga.id in state.selectedIds
                HiddenMangaRow(
                    item = item,
                    isSelected = isSelected,
                    onClick = {
                        if (state.selectionMode) {
                            onToggleSelection(item.hiddenManga.id)
                        } else {
                            onClickItem(item.hiddenManga)
                        }
                    },
                    onLongClick = {
                        onToggleSelection(item.hiddenManga.id)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onClickUnhide = { onClickUnhide(item.hiddenManga.id) },
                )
            }
        }
    }

    if (state.showUnhideAllDialog) {
        AlertDialog(
            onDismissRequest = onDismissUnhideAllDialog,
            dismissButton = {
                TextButton(onClick = onDismissUnhideAllDialog) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmUnhideAll) {
                    Text(text = stringResource(MR.strings.action_unhide))
                }
            },
            title = {
                Text(text = stringResource(MR.strings.action_unhide_all))
            },
            text = {
                Text(text = stringResource(MR.strings.are_you_sure))
            },
        )
    }
}

@Composable
private fun HiddenMangaRow(
    item: HiddenMangaItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickUnhide: () -> Unit,
) {
    val hidden = item.hiddenManga
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectedBackground(isSelected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = MaterialTheme.padding.medium, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        MangaCover.Book(
            data = MangaCoverModel(
                mangaId = 0L,
                sourceId = hidden.sourceId,
                isMangaFavorite = false,
                url = hidden.thumbnailUrl,
                lastModified = null,
            ),
            modifier = Modifier.height(56.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = hidden.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            ProvideTextStyle(
                value = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.sourceName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    DotSeparatorText()
                    Text(
                        text = relativeTimeSpanString(hidden.createdAt.toEpochMilliseconds()),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(onClick = onClickUnhide) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.Visibility,
                contentDescription = stringResource(MR.strings.action_unhide),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
