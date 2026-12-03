package app.hikari.ui.browse.source.globalsearch

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import app.hikari.core.common.i18n.pluralStringResource
import app.hikari.core.common.i18n.stringResource
import app.hikari.i18n.MR
import app.hikari.presentation.browse.GlobalSearchScreen
import app.hikari.presentation.core.screens.LoadingScreen
import app.hikari.presentation.util.Screen
import app.hikari.ui.browse.source.browse.BrowseSourceScreen
import app.hikari.ui.manga.MangaScreen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.collectLatest

class GlobalSearchScreen(
    val searchQuery: String = "",
    private val extensionFilter: String? = null,
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow

        val viewModel =
            assistedMetroViewModel<GlobalSearchViewModel, GlobalSearchViewModel.Factory> {
                create(initialQuery = searchQuery, initialExtensionFilter = extensionFilter)
            }
        val state by viewModel.state.collectAsState()
        var showSingleLoadingScreen by remember {
            mutableStateOf(searchQuery.isNotEmpty() && !extensionFilter.isNullOrEmpty() && state.total == 1)
        }

        if (showSingleLoadingScreen) {
            LoadingScreen()

            LaunchedEffect(state.items) {
                when (val result = state.items.values.singleOrNull()) {
                    SearchItemResult.Loading -> return@LaunchedEffect
                    is SearchItemResult.Success -> {
                        val manga = result.result.singleOrNull()
                        if (manga != null) {
                            navigator.replace(MangaScreen(manga.id, true))
                        } else {
                            // Backoff to result screen
                            showSingleLoadingScreen = false
                        }
                    }
                    else -> showSingleLoadingScreen = false
                }
            }
        } else {
            val context = LocalContext.current
            val haptic = LocalHapticFeedback.current
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        is GlobalSearchViewModel.Event.MangaHidden -> {
                            val result = snackbarHostState.showSnackbar(
                                message = context.pluralStringResource(MR.plurals.manga_hidden, 1, 1),
                                actionLabel = context.stringResource(MR.strings.action_undo),
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.unhideMangaItem(event.manga)
                            }
                        }
                        is GlobalSearchViewModel.Event.MangaUnhidden -> {
                            val result = snackbarHostState.showSnackbar(
                                message = context.pluralStringResource(MR.plurals.manga_unhidden, 1, 1),
                                actionLabel = context.stringResource(MR.strings.action_undo),
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.hideMangaItem(event.manga)
                            }
                        }
                    }
                }
            }

            GlobalSearchScreen(
                state = state,
                navigateUp = navigator::pop,
                onChangeSearchQuery = viewModel::updateSearchQuery,
                onSearch = { viewModel.search() },
                getManga = { viewModel.getManga(it) },
                onChangeSearchFilter = viewModel::setSourceFilter,
                onToggleResults = viewModel::toggleFilterResults,
                onToggleShowHidden = viewModel::toggleShowHiddenItems,
                onClickSource = {
                    navigator.push(BrowseSourceScreen(it.id, state.searchQuery))
                },
                onClickItem = { navigator.push(MangaScreen(it.id, true)) },
                onLongClickItem = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleHideManga(it)
                },
                snackbarHostState = snackbarHostState,
            )
        }
    }
}
