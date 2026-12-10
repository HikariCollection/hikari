package app.hikari.ui.browse

import androidx.activity.compose.BackHandler
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hikari.R
import app.hikari.i18n.MR
import app.hikari.presentation.components.TabbedScreen
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.util.Tab
import app.hikari.presentation.util.rememberAnimatedVectorPainter
import app.hikari.ui.browse.extension.ExtensionsViewModel
import app.hikari.ui.browse.extension.extensionsTab
import app.hikari.ui.browse.migration.sources.MigrateSourceViewModel
import app.hikari.ui.browse.migration.sources.migrateSourceTab
import app.hikari.ui.browse.source.SourcesViewModel
import app.hikari.ui.browse.source.globalsearch.GlobalSearchScreen
import app.hikari.ui.browse.source.sourcesTab
import app.hikari.ui.main.MainActivity
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow

data object BrowseTab : Tab {

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_exit)
            return TabOptions(
                index = 3u,
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }

    override suspend fun onReselect(navigator: Navigator) {
        navigator.push(GlobalSearchScreen())
    }

    private val switchToExtensionTabChannel = Channel<Unit>(1, BufferOverflow.DROP_OLDEST)

    fun showExtension() {
        switchToExtensionTabChannel.trySend(Unit)
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current

        // Hoisted for each tab's search bar
        val sourcesViewModel = metroViewModel<SourcesViewModel>()
        val extensionsViewModel = metroViewModel<ExtensionsViewModel>()
        val migrateSourceViewModel = metroViewModel<MigrateSourceViewModel>()
        val sourcesSearchQuery by sourcesViewModel.searchQuery.collectAsStateWithLifecycle()
        val extensionsSearchQuery by extensionsViewModel.searchQuery.collectAsStateWithLifecycle()
        val migrateSearchQuery by migrateSourceViewModel.searchQuery.collectAsStateWithLifecycle()

        val tabs = listOf(
            sourcesTab(sourcesViewModel),
            extensionsTab(extensionsViewModel),
            migrateSourceTab(migrateSourceViewModel),
        )

        val state = rememberPagerState { tabs.size }
        val currentSearchQuery = when (state.currentPage) {
            0 -> sourcesSearchQuery
            1 -> extensionsSearchQuery
            else -> migrateSearchQuery
        }
        val onChangeSearchQuery: (String?) -> Unit = when (state.currentPage) {
            0 -> sourcesViewModel::search
            1 -> extensionsViewModel::search
            else -> migrateSourceViewModel::search
        }

        BackHandler(enabled = currentSearchQuery != null) {
            onChangeSearchQuery(null)
        }

        TabbedScreen(
            titleRes = MR.strings.browse,
            tabs = tabs,
            state = state,
            searchQuery = currentSearchQuery,
            onChangeSearchQuery = onChangeSearchQuery,
        )
        LaunchedEffect(Unit) {
            switchToExtensionTabChannel.receiveAsFlow()
                .collectLatest { state.scrollToPage(1) }
        }

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
        }
    }
}
