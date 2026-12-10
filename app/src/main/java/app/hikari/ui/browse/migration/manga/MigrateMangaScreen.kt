package app.hikari.ui.browse.migration.manga

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hikari.domain.manga.model.Manga
import app.hikari.feature.migration.config.MigrationConfigScreen
import app.hikari.i18n.MR
import app.hikari.icons.materialsymbols.MaterialSymbols
import app.hikari.icons.materialsymbols.automirroredrounded.ArrowForward
import app.hikari.icons.materialsymbols.automirroredrounded.Sort
import app.hikari.icons.materialsymbols.rounded.FlipToBack
import app.hikari.icons.materialsymbols.rounded.Search
import app.hikari.icons.materialsymbols.rounded.SelectAll
import app.hikari.presentation.components.AppBar
import app.hikari.presentation.components.AppBarActions
import app.hikari.presentation.components.DropdownMenu
import app.hikari.presentation.components.RadioMenuItem
import app.hikari.presentation.components.SearchToolbar
import app.hikari.presentation.core.components.FastScrollLazyColumn
import app.hikari.presentation.core.components.Pill
import app.hikari.presentation.core.components.material.Scaffold
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.core.screens.EmptyScreen
import app.hikari.presentation.core.screens.LoadingScreen
import app.hikari.presentation.core.util.selectedBackground
import app.hikari.presentation.core.util.shouldExpandFAB
import app.hikari.presentation.manga.components.BaseMangaListItem
import app.hikari.presentation.util.Screen
import app.hikari.ui.manga.MangaScreen
import app.hikari.util.system.toast
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.collectLatest

data class MigrateMangaScreen(
    private val sourceId: Long,
) : Screen() {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val viewModel =
            assistedMetroViewModel<MigrateMangaViewModel, MigrateMangaViewModel.Factory> { create(sourceId = sourceId) }

        val state by viewModel.state.collectAsStateWithLifecycle()

        if (state.isLoading) {
            LoadingScreen()
            return
        }

        BackHandler(enabled = state.searchQuery != null || state.selectionMode) {
            if (state.searchQuery != null) {
                viewModel.updateSearchQuery(null)
            } else {
                viewModel.clearSelection()
            }
        }

        val lazyListState = rememberLazyListState()

        Scaffold(
            topBar = { scrollBehavior ->
                MigrateMangaToolbar(
                    sourceName = state.source!!.name,
                    totalCount = state.totalCount,
                    selectedCount = state.selection.size,
                    searchQuery = state.searchQuery,
                    sort = state.sort,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onSelectSort = viewModel::setSort,
                    onSelectAll = viewModel::selectAll,
                    onInvertSelection = viewModel::invertSelection,
                    onClearSelection = viewModel::clearSelection,
                    navigateUp = navigator::pop,
                    scrollBehavior = scrollBehavior,
                )
            },
            floatingActionButton = {
                SmallExtendedFloatingActionButton(
                    text = { Text(text = stringResource(MR.strings.migrationConfigScreen_continueButtonText)) },
                    icon = {
                        Icon(imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward, contentDescription = null)
                    },
                    onClick = {
                        val selection = state.selection
                        viewModel.clearSelection()
                        navigator.push(MigrationConfigScreen(selection))
                    },
                    expanded = lazyListState.shouldExpandFAB(),
                    modifier = Modifier.animateFloatingActionButton(
                        visible = state.selectionMode,
                        alignment = Alignment.BottomEnd,
                    ),
                )
            },
        ) { contentPadding ->
            if (state.isEmpty) {
                EmptyScreen(
                    stringRes = MR.strings.empty_screen,
                    modifier = Modifier.padding(contentPadding),
                )
                return@Scaffold
            }

            if (state.hasNoSearchResults) {
                EmptyScreen(
                    stringRes = MR.strings.no_results_found,
                    modifier = Modifier.padding(contentPadding),
                )
                return@Scaffold
            }

            MigrateMangaContent(
                lazyListState = lazyListState,
                contentPadding = contentPadding,
                state = state,
                onClickItem = viewModel::toggleSelection,
                onClickCover = { navigator.push(MangaScreen(it.id)) },
            )
        }

        LaunchedEffect(Unit) {
            viewModel.events.collectLatest { event ->
                when (event) {
                    MigrationMangaEvent.FailedFetchingFavorites -> {
                        context.toast(MR.strings.internal_error)
                    }
                }
            }
        }
    }

    @Composable
    private fun MigrateMangaToolbar(
        sourceName: String,
        totalCount: Int,
        selectedCount: Int,
        searchQuery: String?,
        sort: MigrateMangaSort,
        onSearchQueryChange: (String?) -> Unit,
        onSelectSort: (MigrateMangaSort) -> Unit,
        onSelectAll: () -> Unit,
        onInvertSelection: () -> Unit,
        onClearSelection: () -> Unit,
        navigateUp: () -> Unit,
        scrollBehavior: TopAppBarScrollBehavior,
    ) {
        val selectionMode = selectedCount > 0
        if (searchQuery == null && selectionMode) {
            AppBar(
                title = null,
                actionModeCounter = selectedCount,
                onCancelActionMode = onClearSelection,
                actionModeActions = {
                    AppBarActions(
                        listOf(
                            AppBar.Action(
                                title = stringResource(MR.strings.action_search),
                                icon = MaterialSymbols.Rounded.Search,
                                onClick = { onSearchQueryChange("") },
                            ),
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
                        ),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
            return
        }

        var sortMenuExpanded by remember { mutableStateOf(false) }
        val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
        SearchToolbar(
            titleContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = sourceName,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, false),
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (totalCount > 0) {
                        Pill(
                            text = "$totalCount",
                            modifier = Modifier.padding(start = 4.dp),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = pillAlpha),
                            fontSize = 14.sp,
                        )
                    }
                }
            },
            searchQuery = searchQuery,
            onChangeSearchQuery = onSearchQueryChange,
            searchEnabled = totalCount > 0 || searchQuery != null,
            navigateUp = navigateUp,
            actions = {
                if (selectionMode) {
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
                        ),
                    )
                } else if (totalCount > 0) {
                    AppBarActions(
                        buildList {
                            if (searchQuery == null) {
                                add(
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_all),
                                        icon = MaterialSymbols.Rounded.SelectAll,
                                        onClick = onSelectAll,
                                    ),
                                )
                            }
                            add(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_sort),
                                    icon = MaterialSymbols.AutoMirroredRounded.Sort,
                                    onClick = { sortMenuExpanded = true },
                                ),
                            )
                        },
                    )
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        listOf(
                            MigrateMangaSort.TITLE_ASC to MR.strings.sort_title,
                            MigrateMangaSort.TITLE_DESC to MR.strings.sort_title_desc,
                            MigrateMangaSort.DATE_ADDED_NEWEST to MR.strings.sort_date_added_newest,
                            MigrateMangaSort.DATE_ADDED_OLDEST to MR.strings.sort_date_added_oldest,
                        ).forEach { (option, labelRes) ->
                            RadioMenuItem(
                                text = { Text(text = stringResource(labelRes)) },
                                isChecked = sort == option,
                                onClick = {
                                    onSelectSort(option)
                                    sortMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            },
            scrollBehavior = scrollBehavior,
        )
    }

    @Composable
    private fun MigrateMangaContent(
        lazyListState: LazyListState,
        contentPadding: PaddingValues,
        state: MigrateMangaViewModel.State,
        onClickItem: (Manga) -> Unit,
        onClickCover: (Manga) -> Unit,
    ) {
        FastScrollLazyColumn(
            state = lazyListState,
            contentPadding = contentPadding,
        ) {
            items(
                items = state.titles,
                key = { it.id },
            ) { manga ->
                MigrateMangaItem(
                    manga = manga,
                    isSelected = manga.id in state.selection,
                    onClickItem = onClickItem,
                    onClickCover = onClickCover,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    @Composable
    private fun MigrateMangaItem(
        manga: Manga,
        isSelected: Boolean,
        onClickItem: (Manga) -> Unit,
        onClickCover: (Manga) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        BaseMangaListItem(
            modifier = modifier.selectedBackground(isSelected),
            manga = manga,
            onClickItem = { onClickItem(manga) },
            onClickCover = { onClickCover(manga) },
        )
    }
}
