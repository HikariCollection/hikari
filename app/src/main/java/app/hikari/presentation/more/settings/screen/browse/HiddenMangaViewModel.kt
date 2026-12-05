package app.hikari.presentation.more.settings.screen.browse

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hikari.domain.manga.interactor.GetHiddenManga
import app.hikari.domain.manga.interactor.HideManga
import app.hikari.domain.manga.interactor.NetworkToLocalManga
import app.hikari.domain.manga.interactor.UnhideManga
import app.hikari.domain.manga.model.HiddenManga
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.source.service.SourceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HiddenMangaViewModel(
    getHiddenManga: GetHiddenManga,
    private val hideManga: HideManga,
    private val unhideManga: UnhideManga,
    private val networkToLocalManga: NetworkToLocalManga,
    private val sourceManager: SourceManager,
) : ViewModel() {

    private val searchQuery = MutableStateFlow<String?>(null)
    private val selectedSourceId = MutableStateFlow<Long?>(null)
    private val sort = MutableStateFlow(HiddenMangaSort.RECENT)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val showUnhideAllDialog = MutableStateFlow(false)

    private val _events = Channel<Event>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state: StateFlow<HiddenMangaScreenState> = combine(
        getHiddenManga.subscribeAll(),
        combine(searchQuery, selectedSourceId, sort, ::Triple),
        selectedIds,
        showUnhideAllDialog,
    ) { hiddenList, (query, sourceId, currentSort), selection, unhideAllDialog ->
        val items = hiddenList.map { hidden ->
            HiddenMangaItem(
                hiddenManga = hidden,
                sourceName = sourceManager.getOrStub(hidden.sourceId).name,
            )
        }
        val availableSources = buildHiddenMangaSourceFilters(items)
        val effectiveSourceId = sourceId?.takeIf { id -> availableSources.any { it.sourceId == id } }
        val filteredItems = filterAndSortHiddenManga(
            items = items,
            selectedSourceId = effectiveSourceId,
            query = query,
            sort = currentSort,
        )
        val validSelection = selection.intersect(filteredItems.mapTo(mutableSetOf()) { it.hiddenManga.id })
        HiddenMangaScreenState.Success(
            items = filteredItems,
            totalCount = items.size,
            availableSources = availableSources,
            selectedSourceId = effectiveSourceId,
            sort = currentSort,
            searchQuery = query,
            selectedIds = validSelection,
            showUnhideAllDialog = unhideAllDialog,
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), HiddenMangaScreenState.Loading)

    fun updateSearchQuery(query: String?) {
        searchQuery.value = query
    }

    fun selectSource(sourceId: Long?) {
        selectedSourceId.value = sourceId
    }

    fun setSort(newSort: HiddenMangaSort) {
        sort.value = newSort
    }

    fun toggleSelection(id: Long) {
        selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun selectAll() {
        val currentState = state.value as? HiddenMangaScreenState.Success ?: return
        selectedIds.value = currentState.items.mapTo(mutableSetOf()) { it.hiddenManga.id }
    }

    fun invertSelection() {
        val currentState = state.value as? HiddenMangaScreenState.Success ?: return
        selectedIds.update { invertHiddenMangaSelection(currentState.items, it) }
    }

    fun openManga(hidden: HiddenManga) {
        viewModelScope.launch(Dispatchers.IO) {
            val local = networkToLocalManga(
                Manga.create().copy(
                    source = hidden.sourceId,
                    url = hidden.url,
                    title = hidden.title,
                    thumbnailUrl = hidden.thumbnailUrl,
                ),
            )
            _events.send(Event.OpenManga(local.id))
        }
    }

    fun unhide(id: Long) {
        val currentState = state.value as? HiddenMangaScreenState.Success ?: return
        val removed = currentState.items.map { it.hiddenManga }.filter { it.id == id }
        viewModelScope.launch(Dispatchers.IO) {
            unhideManga.awaitByIds(setOf(id))
            selectedIds.update { it - id }
            if (removed.isNotEmpty()) {
                _events.send(Event.Unhidden(removed))
            }
        }
    }

    fun unhideSelected() {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        val currentState = state.value as? HiddenMangaScreenState.Success ?: return
        val removed = currentState.items.map { it.hiddenManga }.filter { it.id in ids }
        clearSelection()
        viewModelScope.launch(Dispatchers.IO) {
            unhideManga.awaitByIds(ids)
            if (removed.isNotEmpty()) {
                _events.send(Event.Unhidden(removed))
            }
        }
    }

    fun showUnhideAllConfirmDialog() {
        showUnhideAllDialog.value = true
    }

    fun dismissUnhideAllConfirmDialog() {
        showUnhideAllDialog.value = false
    }

    fun unhideAll() {
        val currentState = state.value as? HiddenMangaScreenState.Success ?: return
        val removed = currentState.items.map { it.hiddenManga }
        val ids = removed.mapTo(mutableSetOf()) { it.id }
        dismissUnhideAllConfirmDialog()
        clearSelection()
        viewModelScope.launch(Dispatchers.IO) {
            unhideManga.awaitByIds(ids)
            if (removed.isNotEmpty()) {
                _events.send(Event.Unhidden(removed))
            }
        }
    }

    fun undoUnhide(items: List<HiddenManga>) {
        if (items.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            hideManga.awaitItems(items)
        }
    }

    sealed interface Event {
        data class OpenManga(val mangaId: Long) : Event
        data class Unhidden(val items: List<HiddenManga>) : Event
    }
}

enum class HiddenMangaSort {
    RECENT,
    OLDEST,
    TITLE,
}

@Immutable
data class HiddenMangaSourceFilter(
    val sourceId: Long,
    val sourceName: String,
    val count: Int,
)

@Immutable
data class HiddenMangaItem(
    val hiddenManga: HiddenManga,
    val sourceName: String,
)

sealed interface HiddenMangaScreenState {
    @Immutable
    data object Loading : HiddenMangaScreenState

    @Immutable
    data class Success(
        val items: List<HiddenMangaItem>,
        val totalCount: Int,
        val availableSources: List<HiddenMangaSourceFilter>,
        val selectedSourceId: Long?,
        val sort: HiddenMangaSort,
        val searchQuery: String?,
        val selectedIds: Set<Long>,
        val showUnhideAllDialog: Boolean,
    ) : HiddenMangaScreenState {
        val selectionMode: Boolean get() = selectedIds.isNotEmpty()
    }
}

internal fun buildHiddenMangaSourceFilters(items: List<HiddenMangaItem>): List<HiddenMangaSourceFilter> {
    return items
        .groupBy { it.hiddenManga.sourceId }
        .map { (sourceId, group) ->
            HiddenMangaSourceFilter(
                sourceId = sourceId,
                sourceName = group.first().sourceName,
                count = group.size,
            )
        }
        .sortedBy { it.sourceName.lowercase() }
}

internal fun invertHiddenMangaSelection(items: List<HiddenMangaItem>, selectedIds: Set<Long>): Set<Long> =
    items.mapTo(mutableSetOf()) { it.hiddenManga.id } - selectedIds

internal fun filterAndSortHiddenManga(
    items: List<HiddenMangaItem>,
    selectedSourceId: Long?,
    query: String?,
    sort: HiddenMangaSort,
): List<HiddenMangaItem> {
    val normalizedQuery = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val filtered = items.filter { item ->
        val matchesSource = selectedSourceId == null || item.hiddenManga.sourceId == selectedSourceId
        val matchesQuery = normalizedQuery == null ||
            item.hiddenManga.title.lowercase().contains(normalizedQuery) ||
            item.sourceName.lowercase().contains(normalizedQuery)
        matchesSource && matchesQuery
    }
    return when (sort) {
        HiddenMangaSort.RECENT -> filtered.sortedByDescending { it.hiddenManga.createdAt }
        HiddenMangaSort.OLDEST -> filtered.sortedBy { it.hiddenManga.createdAt }
        HiddenMangaSort.TITLE -> filtered.sortedWith(
            compareBy<HiddenMangaItem> { it.hiddenManga.title.lowercase() }
                .thenByDescending { it.hiddenManga.createdAt },
        )
    }
}
