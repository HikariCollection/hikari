package app.hikari.ui.browse.source.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import app.hikari.core.common.Constants
import app.hikari.core.common.i18n.pluralStringResource
import app.hikari.core.common.i18n.stringResource
import app.hikari.domain.source.model.StubSource
import app.hikari.feature.migration.dialog.MigrateMangaDialog
import app.hikari.i18n.MR
import app.hikari.icons.materialsymbols.MaterialSymbols
import app.hikari.icons.materialsymbols.rounded.FilterList
import app.hikari.icons.materialsymbols.rounded.Verified
import app.hikari.icons.materialsymbols.roundedfilled.Favorite
import app.hikari.icons.materialsymbols.roundedfilled.Visibility
import app.hikari.icons.materialsymbols.roundedfilled.VisibilityOff
import app.hikari.presentation.browse.BrowseSourceContent
import app.hikari.presentation.browse.MissingSourceScreen
import app.hikari.presentation.browse.components.BrowseSourceBottomBar
import app.hikari.presentation.browse.components.BrowseSourceToolbar
import app.hikari.presentation.browse.components.RemoveMangaDialog
import app.hikari.presentation.browse.components.RemoveMangasDialog
import app.hikari.presentation.category.components.ChangeCategoryDialog
import app.hikari.presentation.core.components.material.Scaffold
import app.hikari.presentation.core.components.material.padding
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.core.screens.LoadingScreen
import app.hikari.presentation.core.util.collectAsLazyPagingItems
import app.hikari.presentation.manga.DuplicateMangaDialog
import app.hikari.presentation.more.settings.screen.browse.HiddenMangaScreen
import app.hikari.presentation.util.AssistContentScreen
import app.hikari.presentation.util.Screen
import app.hikari.source.local.LocalSource
import app.hikari.source.online.HttpSource
import app.hikari.ui.browse.extension.details.SourcePreferencesScreen
import app.hikari.ui.browse.source.browse.BrowseSourceViewModel.Listing
import app.hikari.ui.category.CategoryScreen
import app.hikari.ui.manga.MangaScreen
import app.hikari.ui.webview.WebViewScreen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow

data class BrowseSourceScreen(
    val sourceId: Long,
    private val listingQuery: String?,
) : Screen(), AssistContentScreen {

    private var assistUrl: String? = null

    override fun onProvideAssistUrl() = assistUrl

    @Composable
    override fun Content() {
        val viewModel =
            assistedMetroViewModel<BrowseSourceViewModel, BrowseSourceViewModel.Factory> {
                create(sourceId = sourceId, listingQuery = listingQuery)
            }
        val state by viewModel.state.collectAsState()

        val navigator = LocalNavigator.currentOrThrow
        val navigateUp: () -> Unit = {
            when {
                !state.isUserQuery && state.toolbarQuery != null -> viewModel.setToolbarQuery(null)
                else -> navigator.pop()
            }
        }

        val source = state.source
        if (source == null) {
            LoadingScreen()
            return
        }

        if (source is StubSource) {
            MissingSourceScreen(
                source = source,
                navigateUp = navigateUp,
            )
            return
        }

        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val uriHandler = LocalUriHandler.current
        val snackbarHostState = remember { SnackbarHostState() }
        val showHiddenItems by viewModel.showHiddenItems.collectAsState()
        val hiddenMangaUrls by viewModel.hiddenMangaUrls.collectAsState()
        val mangaList = viewModel.mangaPagerFlowFlow.collectAsLazyPagingItems()

        val onHelpClick = { uriHandler.openUri(LocalSource.HELP_URL) }
        val onWebViewClick = f@{
            val httpSource = source as? HttpSource ?: return@f
            navigator.push(
                WebViewScreen(
                    url = httpSource.getHomeUrl(),
                    initialTitle = httpSource.name,
                    sourceId = httpSource.id,
                ),
            )
        }

        LaunchedEffect(source) {
            assistUrl = (source as? HttpSource)?.getHomeUrl()
        }

        LaunchedEffect(Unit) {
            viewModel.events.collectLatest { event ->
                when (event) {
                    is BrowseSourceViewModel.Event.MangaHidden -> {
                        val result = snackbarHostState.showSnackbar(
                            message = context.pluralStringResource(
                                MR.plurals.manga_hidden,
                                event.mangaList.size,
                                event.mangaList.size,
                            ),
                            actionLabel = context.stringResource(MR.strings.action_undo),
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.unhideManga(event.mangaList)
                        }
                    }
                }
            }
        }

        BackHandler(enabled = state.selectionMode) {
            viewModel.clearSelection()
        }

        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .pointerInput(Unit) {},
                ) {
                    BrowseSourceToolbar(
                        searchQuery = state.toolbarQuery,
                        onSearchQueryChange = viewModel::setToolbarQuery,
                        source = source,
                        displayMode = viewModel.displayMode,
                        onDisplayModeChange = { viewModel.displayMode = it },
                        navigateUp = navigateUp,
                        onWebViewClick = onWebViewClick,
                        onHelpClick = onHelpClick,
                        onSettingsClick = { navigator.push(SourcePreferencesScreen(sourceId)) },
                        onOpenHiddenMangaClick = { navigator.push(HiddenMangaScreen()) },
                        onSearch = viewModel::search,
                        selectedCount = state.selection.size,
                        onClickUnselectAll = viewModel::clearSelection,
                        onClickSelectAll = {
                            viewModel.selectAll(mangaList.itemSnapshotList.items.map { it.value })
                        },
                        onClickInvertSelection = {
                            viewModel.invertSelection(mangaList.itemSnapshotList.items.map { it.value })
                        },
                    )

                    if (!state.selectionMode) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = MaterialTheme.padding.small),
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                        ) {
                            FilterChip(
                                selected = state.listing == Listing.Popular,
                                onClick = {
                                    viewModel.resetFilters()
                                    viewModel.setListing(Listing.Popular)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MaterialSymbols.RoundedFilled.Favorite,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(FilterChipDefaults.IconSize),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(MR.strings.popular))
                                },
                            )
                            if (source.supportsLatest) {
                                FilterChip(
                                    selected = state.listing == Listing.Latest,
                                    onClick = {
                                        viewModel.resetFilters()
                                        viewModel.setListing(Listing.Latest)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = MaterialSymbols.Rounded.Verified,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(FilterChipDefaults.IconSize),
                                        )
                                    },
                                    label = {
                                        Text(text = stringResource(MR.strings.latest))
                                    },
                                )
                            }
                            FilterChip(
                                selected = state.listing is Listing.Search,
                                onClick = viewModel::openFilterSheet,
                                leadingIcon = {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(FilterChipDefaults.IconSize),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(MR.strings.action_filter))
                                },
                            )
                            FilterChip(
                                selected = showHiddenItems,
                                onClick = { viewModel.setShowHiddenItems(!showHiddenItems) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (showHiddenItems) {
                                            MaterialSymbols.RoundedFilled.Visibility
                                        } else {
                                            MaterialSymbols.RoundedFilled.VisibilityOff
                                        },
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(FilterChipDefaults.IconSize),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(MR.strings.action_show_hidden))
                                },
                            )
                        }
                    }

                    HorizontalDivider()
                }
            },
            bottomBar = {
                BrowseSourceBottomBar(
                    visible = state.selectionMode,
                    allFavorite = state.selection.isNotEmpty() && state.selection.values.all { it.favorite },
                    allHidden = state.selection.isNotEmpty() && state.selection.values.all {
                        it.url in hiddenMangaUrls
                    },
                    onFavoriteClicked = viewModel::favoriteSelection,
                    onHideClicked = viewModel::hideOrUnhideSelection,
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { paddingValues ->
            BrowseSourceContent(
                source = source,
                mangaList = mangaList,
                columns = viewModel.getColumnsPreference(LocalConfiguration.current.orientation),
                displayMode = viewModel.displayMode,
                snackbarHostState = snackbarHostState,
                contentPadding = paddingValues,
                onWebViewClick = onWebViewClick,
                onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
                onLocalSourceHelpClick = onHelpClick,
                onMangaClick = { manga ->
                    if (state.selectionMode) {
                        viewModel.toggleSelection(manga)
                    } else {
                        navigator.push(MangaScreen(manga.id, true))
                    }
                },
                onMangaLongClick = { manga ->
                    viewModel.toggleSelection(manga)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                selectedMangaIds = state.selection.keys,
                hiddenMangaUrls = hiddenMangaUrls,
            )
        }

        val onDismissRequest = { viewModel.setDialog(null) }
        when (val dialog = state.dialog) {
            is BrowseSourceViewModel.Dialog.Filter -> {
                SourceFilterDialog(
                    onDismissRequest = onDismissRequest,
                    filters = state.filters,
                    onReset = viewModel::resetFilters,
                    onFilter = { viewModel.search(filters = state.filters) },
                    onUpdate = viewModel::setFilters,
                    showHiddenItems = showHiddenItems,
                    onShowHiddenItemsChange = viewModel::setShowHiddenItems,
                )
            }
            is BrowseSourceViewModel.Dialog.AddDuplicateManga -> {
                DuplicateMangaDialog(
                    duplicates = dialog.duplicates,
                    onDismissRequest = onDismissRequest,
                    onConfirm = { viewModel.addFavorite(dialog.manga) },
                    onOpenManga = { navigator.push(MangaScreen(it.id)) },
                    onMigrate = { viewModel.setDialog(BrowseSourceViewModel.Dialog.Migrate(dialog.manga, it)) },
                )
            }

            is BrowseSourceViewModel.Dialog.Migrate -> {
                MigrateMangaDialog(
                    current = dialog.current,
                    target = dialog.target,
                    // Initiated from the context of [dialog.target] so we show [dialog.current].
                    onClickTitle = { navigator.push(MangaScreen(dialog.current.id)) },
                    onDismissRequest = onDismissRequest,
                )
            }
            is BrowseSourceViewModel.Dialog.RemoveManga -> {
                RemoveMangaDialog(
                    onDismissRequest = onDismissRequest,
                    onConfirm = {
                        viewModel.changeMangaFavorite(dialog.manga)
                    },
                    mangaToRemove = dialog.manga,
                )
            }
            is BrowseSourceViewModel.Dialog.RemoveMangas -> {
                RemoveMangasDialog(
                    onDismissRequest = onDismissRequest,
                    onConfirm = {
                        viewModel.removeMangas(dialog.mangaList)
                    },
                    count = dialog.mangaList.size,
                )
            }
            is BrowseSourceViewModel.Dialog.ChangeMangaCategory -> {
                ChangeCategoryDialog(
                    initialSelection = dialog.initialSelection,
                    onDismissRequest = onDismissRequest,
                    onEditCategories = { navigator.push(CategoryScreen()) },
                    onConfirm = { include, _ ->
                        viewModel.changeMangaFavorite(dialog.manga)
                        viewModel.moveMangaToCategories(dialog.manga, include)
                    },
                )
            }
            is BrowseSourceViewModel.Dialog.ChangeMangaCategories -> {
                ChangeCategoryDialog(
                    initialSelection = dialog.initialSelection,
                    onDismissRequest = onDismissRequest,
                    onEditCategories = { navigator.push(CategoryScreen()) },
                    onConfirm = { include, _ ->
                        viewModel.addFavorites(dialog.mangaList, include)
                    },
                )
            }
            else -> {}
        }

        LaunchedEffect(Unit) {
            queryEvent.receiveAsFlow()
                .collectLatest {
                    when (it) {
                        is SearchType.Genre -> viewModel.searchGenre(it.txt)
                        is SearchType.Text -> viewModel.search(it.txt)
                    }
                }
        }
    }

    suspend fun search(query: String) = queryEvent.send(SearchType.Text(query))
    suspend fun searchGenre(name: String) = queryEvent.send(SearchType.Genre(name))

    companion object {
        private val queryEvent = Channel<SearchType>()
    }

    sealed class SearchType(val txt: String) {
        class Text(txt: String) : SearchType(txt)
        class Genre(txt: String) : SearchType(txt)
    }
}
