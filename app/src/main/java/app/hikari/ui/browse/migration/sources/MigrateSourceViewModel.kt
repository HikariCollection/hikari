package app.hikari.ui.browse.migration.sources

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hikari.core.common.preference.getAndSet
import app.hikari.core.common.util.system.logcat
import app.hikari.domain.source.interactor.GetSourcesWithFavoriteCount
import app.hikari.domain.source.interactor.SetMigrateSorting
import app.hikari.domain.source.model.Source
import app.hikari.domain.source.service.SourcePreferences
import app.hikari.ui.browse.source.matchesSourceSearch
import app.hikari.util.system.LocaleHelper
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import logcat.LogPriority
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MigrateSourceViewModel(
    private val context: Application,
    private val preferences: SourcePreferences,
    private val getSourcesWithFavoriteCount: GetSourcesWithFavoriteCount,
) : ViewModel() {

    private val _channel = Channel<Event>(Int.MAX_VALUE)
    val channel = _channel.receiveAsFlow()

    val searchQuery: StateFlow<String?>
        field = MutableStateFlow(null)

    val state: StateFlow<State> = combine(
        getSourcesWithFavoriteCount.subscribe()
            .catch {
                logcat(LogPriority.ERROR, it)
                _channel.send(Event.FailedFetchingSourcesWithCount)
            },
        searchQuery.debounce { if (it.isNullOrEmpty()) Duration.ZERO else 0.25.seconds },
        preferences.migrationSortingMode.changes(),
        preferences.migrationSortingDirection.changes(),
    ) { sources, query, sortingMode, sortingDirection ->
        val filtered = if (query.isNullOrBlank()) {
            sources
        } else {
            sources.filter { (source, _) ->
                source.matchesSourceSearch(query) { lang -> LocaleHelper.getSourceDisplayName(lang, context) }
            }
        }
        State(
            isLoading = false,
            items = filtered,
            totalCount = sources.size,
            sortingMode = sortingMode,
            sortingDirection = sortingDirection,
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun search(query: String?) {
        searchQuery.value = query
    }

    fun toggleSortingMode() {
        preferences.migrationSortingMode.getAndSet { mode ->
            when (mode) {
                SetMigrateSorting.Mode.ALPHABETICAL -> SetMigrateSorting.Mode.TOTAL
                SetMigrateSorting.Mode.TOTAL -> SetMigrateSorting.Mode.ALPHABETICAL
            }
        }
    }

    fun toggleSortingDirection() {
        preferences.migrationSortingDirection.getAndSet { direction ->
            when (direction) {
                SetMigrateSorting.Direction.ASCENDING -> SetMigrateSorting.Direction.DESCENDING
                SetMigrateSorting.Direction.DESCENDING -> SetMigrateSorting.Direction.ASCENDING
            }
        }
    }

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val items: List<Pair<Source, Long>> = listOf(),
        val totalCount: Int = 0,
        val sortingMode: SetMigrateSorting.Mode = SetMigrateSorting.Mode.ALPHABETICAL,
        val sortingDirection: SetMigrateSorting.Direction = SetMigrateSorting.Direction.ASCENDING,
    ) {
        val isEmpty = totalCount == 0
        val hasNoSearchResults = totalCount > 0 && items.isEmpty()
    }

    sealed interface Event {
        data object FailedFetchingSourcesWithCount : Event
    }
}
