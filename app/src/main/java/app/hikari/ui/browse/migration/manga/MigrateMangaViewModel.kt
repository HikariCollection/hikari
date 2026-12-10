package app.hikari.ui.browse.migration.manga

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hikari.core.common.util.system.logcat
import app.hikari.core.common.utils.mutate
import app.hikari.domain.manga.interactor.GetFavorites
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.source.service.SourceManager
import app.hikari.source.Source
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class MigrateMangaViewModel(
    @Assisted private val sourceId: Long,
    private val sourceManager: SourceManager,
    private val getFavorites: GetFavorites,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(sourceId: Long): MigrateMangaViewModel
    }

    private val _events: Channel<MigrationMangaEvent> = Channel()
    val events: Flow<MigrationMangaEvent> = _events.receiveAsFlow()

    private val source = viewModelScope.async { sourceManager.getOrStub(sourceId) }

    private val selection = MutableStateFlow(emptySet<Long>())
    private val searchQuery = MutableStateFlow<String?>(null)
    private val sort = MutableStateFlow(MigrateMangaSort.TITLE_ASC)

    private val favorites = getFavorites.subscribe(sourceId)
        .catch {
            logcat(LogPriority.ERROR, it)
            _events.send(MigrationMangaEvent.FailedFetchingFavorites)
            emit(listOf())
        }

    val state: StateFlow<State> = combine(
        favorites,
        selection,
        searchQuery,
        sort,
    ) { allFavorites, currentSelection, query, currentSort ->
        val filteredTitles = allFavorites.filterAndSortForMigration(query, currentSort)
        val validSelection = pruneMigrationSelection(allFavorites, currentSelection)
        State(
            source = source.await(),
            selection = validSelection,
            totalCount = allFavorites.size,
            searchQuery = query,
            sort = currentSort,
            titleList = filteredTitles,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun toggleSelection(item: Manga) {
        selection.update { selection ->
            selection.mutate { list ->
                if (!list.remove(item.id)) list.add(item.id)
            }
        }
    }

    fun selectAll() {
        val visibleTitles = state.value.titles
        selection.update { selectAllVisibleMigrationManga(visibleTitles, it) }
    }

    fun invertSelection() {
        val visibleTitles = state.value.titles
        selection.update { invertVisibleMigrationSelection(visibleTitles, it) }
    }

    fun clearSelection() {
        selection.update { emptySet() }
    }

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
    }

    fun setSort(newSort: MigrateMangaSort) {
        sort.update { newSort }
    }

    @Immutable
    data class State(
        val source: Source? = null,
        val selection: Set<Long> = emptySet(),
        val totalCount: Int = 0,
        val searchQuery: String? = null,
        val sort: MigrateMangaSort = MigrateMangaSort.TITLE_ASC,
        private val titleList: List<Manga>? = null,
    ) {

        val titles: List<Manga>
            get() = titleList ?: listOf()

        val isLoading: Boolean
            get() = source == null || titleList == null

        val isEmpty: Boolean
            get() = totalCount == 0

        val hasNoSearchResults: Boolean
            get() = totalCount > 0 && titles.isEmpty()

        val selectionMode = selection.isNotEmpty()
    }
}

sealed interface MigrationMangaEvent {
    data object FailedFetchingFavorites : MigrationMangaEvent
}
