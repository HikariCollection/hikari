package app.hikari.ui.browse.source.globalsearch

import androidx.lifecycle.viewModelScope
import app.hikari.domain.manga.interactor.GetHiddenManga
import app.hikari.domain.manga.interactor.GetManga
import app.hikari.domain.manga.interactor.HideManga
import app.hikari.domain.manga.interactor.NetworkToLocalManga
import app.hikari.domain.manga.interactor.UnhideManga
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.source.service.SourceManager
import app.hikari.domain.source.service.SourcePreferences
import app.hikari.extension.ExtensionManager
import app.hikari.source.Source
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@AssistedInject
class GlobalSearchViewModel(
    @Assisted initialQuery: String,
    @Assisted initialExtensionFilter: String?,
    sourcePreferences: SourcePreferences,
    sourceManager: SourceManager,
    extensionManager: ExtensionManager,
    networkToLocalManga: NetworkToLocalManga,
    getManga: GetManga,
    getHiddenManga: GetHiddenManga,
    private val hideManga: HideManga,
    private val unhideManga: UnhideManga,
    preferences: SourcePreferences,
) : SearchViewModel(
    initialState = State(searchQuery = initialQuery),
    sourcePreferences = sourcePreferences,
    sourceManager = sourceManager,
    extensionManager = extensionManager,
    networkToLocalManga = networkToLocalManga,
    getManga = getManga,
    preferences = preferences,
    getHiddenManga = getHiddenManga,
) {

    private val _events = Channel<Event>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(initialQuery: String, initialExtensionFilter: String?): GlobalSearchViewModel
    }

    init {
        extensionFilter = initialExtensionFilter
        if (initialQuery.isNotBlank() || !initialExtensionFilter.isNullOrBlank()) {
            if (extensionFilter != null) {
                // we're going to use custom extension filter instead
                setSourceFilter(SourceFilter.All)
            }
            search()
        }
    }

    override suspend fun getEnabledSources(): List<Source> {
        return super.getEnabledSources()
            .filter { state.value.sourceFilter != SourceFilter.PinnedOnly || "${it.id}" in pinnedSources }
    }

    fun toggleHideManga(manga: Manga) {
        val isHidden = (manga.source to manga.url) in state.value.hiddenKeys
        viewModelScope.launch(Dispatchers.IO) {
            if (isHidden) {
                unhideManga.await(manga.source, manga.url)
                _events.send(Event.MangaUnhidden(manga))
            } else {
                hideManga.await(manga)
                _events.send(Event.MangaHidden(manga))
            }
        }
    }

    fun hideMangaItem(manga: Manga) {
        viewModelScope.launch(Dispatchers.IO) {
            hideManga.await(manga)
        }
    }

    fun unhideMangaItem(manga: Manga) {
        viewModelScope.launch(Dispatchers.IO) {
            unhideManga.await(manga.source, manga.url)
        }
    }

    sealed interface Event {
        data class MangaHidden(val manga: Manga) : Event
        data class MangaUnhidden(val manga: Manga) : Event
    }
}
