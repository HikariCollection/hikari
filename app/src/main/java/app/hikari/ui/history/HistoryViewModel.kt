package app.hikari.ui.history

import android.app.Application
import android.net.Uri
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hikari.core.common.preference.CheckboxState
import app.hikari.core.common.preference.mapAsCheckboxState
import app.hikari.core.common.util.lang.SubscriberGate
import app.hikari.core.common.util.system.logcat
import app.hikari.core.metro.AppCoroutineScope
import app.hikari.core.util.insertSeparators
import app.hikari.domain.category.interactor.GetCategories
import app.hikari.domain.category.interactor.SetMangaCategories
import app.hikari.domain.category.model.Category
import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.history.interactor.ExportHistory
import app.hikari.domain.history.interactor.GetHistory
import app.hikari.domain.history.interactor.GetNextChapters
import app.hikari.domain.history.interactor.RemoveHistory
import app.hikari.domain.history.model.HistoryWithRelations
import app.hikari.domain.library.service.LibraryPreferences
import app.hikari.domain.manga.interactor.GetDuplicateLibraryManga
import app.hikari.domain.manga.interactor.GetManga
import app.hikari.domain.manga.interactor.UpdateManga
import app.hikari.domain.manga.model.Manga
import app.hikari.domain.manga.model.MangaWithChapterCount
import app.hikari.domain.source.service.SourceManager
import app.hikari.domain.track.interactor.AddTracks
import app.hikari.presentation.history.HistoryUiModel
import app.hikari.presentation.history.components.HistoryExportFormat
import app.hikari.util.lang.toLocalDate
import app.hikari.util.storage.getUriCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import logcat.LogPriority
import java.io.File
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HistoryViewModel(
    private val context: Application,
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val addTracks: AddTracks,
    private val exportHistory: ExportHistory,
    private val getCategories: GetCategories,
    private val getDuplicateLibraryManga: GetDuplicateLibraryManga,
    private val getHistory: GetHistory,
    private val getManga: GetManga,
    private val getNextChapters: GetNextChapters,
    private val libraryPreferences: LibraryPreferences,
    private val removeHistory: RemoveHistory,
    private val setMangaCategories: SetMangaCategories,
    private val updateManga: UpdateManga,
    private val sourceManager: SourceManager,
) : ViewModel() {

    private val subscriberGate = SubscriberGate()

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    private val _events: Channel<Event> = Channel(Channel.UNLIMITED)
    val events: Flow<Event> = _events.receiveAsFlow()

    private val searchQuery = MutableStateFlow<String?>(null)
    private val filter = MutableStateFlow(HistoryFilter())

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val rawHistory = searchQuery
        .flatMapLatest { query ->
            getHistory.subscribe(query ?: "")
                .distinctUntilChanged()
                .catch { error ->
                    logcat(LogPriority.ERROR, error)
                    _events.send(Event.InternalError)
                }
        }
        .stateIn(viewModelScope + subscriberGate, SharingStarted.Eagerly, emptyList())

    private val history = combine(rawHistory, filter) { items, currentFilter ->
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.now().toLocalDateTime(timeZone).date
        filterHistoryEntries(items, currentFilter, today, timeZone).toHistoryUiModels()
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope + subscriberGate, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<State> = combine(
        searchQuery,
        rawHistory,
        history,
        filter,
        dialog,
    ) { searchQuery, rawItems, history, currentFilter, dialog ->
        State(
            searchQuery = searchQuery,
            filter = currentFilter,
            showFilters = rawItems.isNotEmpty() || currentFilter.isActive || !searchQuery.isNullOrEmpty(),
            list = history,
            dialog = dialog,
        )
    }
        .stateIn(viewModelScope + subscriberGate, subscriberGate.whileSubscribed(5.seconds), State())

    private fun List<HistoryWithRelations>.toHistoryUiModels(): List<HistoryUiModel> {
        return map { HistoryUiModel.Item(it) }
            .insertSeparators { before, after ->
                val beforeDate = before?.item?.readAt?.toLocalDate()
                val afterDate = after?.item?.readAt?.toLocalDate()
                when {
                    beforeDate != afterDate && afterDate != null -> HistoryUiModel.Header(afterDate)
                    // Return null to avoid adding a separator between two items.
                    else -> null
                }
            }
    }

    suspend fun getNextChapter(): Chapter? {
        return getNextChapters.await(onlyUnread = false).firstOrNull()
    }

    fun getNextChapterForManga(mangaId: Long, chapterId: Long) {
        viewModelScope.launch {
            sendNextChapterEvent(getNextChapters.await(mangaId, chapterId, onlyUnread = false))
        }
    }

    private suspend fun sendNextChapterEvent(chapters: List<Chapter>) {
        val chapter = chapters.firstOrNull()
        _events.send(Event.OpenChapter(chapter))
    }

    fun removeFromHistory(history: HistoryWithRelations) {
        viewModelScope.launch {
            removeHistory.await(history)
        }
    }

    fun removeAllFromHistory(mangaId: Long) {
        viewModelScope.launch {
            removeHistory.await(mangaId)
        }
    }

    fun removeAllHistory() {
        viewModelScope.launch {
            val result = removeHistory.awaitAll()
            if (!result) return@launch
            _events.send(Event.HistoryCleared)
        }
    }

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
    }

    fun selectDateFilter(dateFilter: HistoryDateFilter) {
        filter.update { it.copy(dateFilter = dateFilter) }
    }

    fun toggleLibraryOnly() {
        filter.update { it.copy(libraryOnly = !it.libraryOnly) }
    }

    fun setDialog(dialog: Dialog?) {
        this.dialog.update { dialog }
    }

    /**
     * Get user categories.
     *
     * @return List of categories, not including the default category
     */
    suspend fun getCategories(): List<Category> {
        return getCategories.await().filterNot { it.isSystemCategory }
    }

    private fun moveMangaToCategory(mangaId: Long, categories: Category?) {
        val categoryIds = listOfNotNull(categories).map { it.id }
        moveMangaToCategory(mangaId, categoryIds)
    }

    private fun moveMangaToCategory(mangaId: Long, categoryIds: List<Long>) {
        viewModelScope.launch {
            setMangaCategories.await(mangaId, categoryIds)
        }
    }

    fun moveMangaToCategoriesAndAddToLibrary(manga: Manga, categories: List<Long>) {
        moveMangaToCategory(manga.id, categories)
        if (manga.favorite) return

        viewModelScope.launch {
            updateManga.awaitUpdateFavorite(manga.id, true)
        }
    }

    private suspend fun getMangaCategoryIds(manga: Manga): List<Long> {
        return getCategories.await(manga.id)
            .map { it.id }
    }

    fun addFavorite(mangaId: Long) {
        viewModelScope.launch {
            val manga = getManga.await(mangaId) ?: return@launch

            val duplicates = getDuplicateLibraryManga(manga)
            if (duplicates.isNotEmpty()) {
                dialog.update { Dialog.DuplicateManga(manga, duplicates) }
                return@launch
            }

            addFavorite(manga)
        }
    }

    fun addFavorite(manga: Manga) {
        viewModelScope.launch {
            // Move to default category if applicable
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }

            when {
                // Default category set
                defaultCategory != null -> {
                    val result = updateManga.awaitUpdateFavorite(manga.id, true)
                    if (!result) return@launch
                    moveMangaToCategory(manga.id, defaultCategory)
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0L || categories.isEmpty() -> {
                    val result = updateManga.awaitUpdateFavorite(manga.id, true)
                    if (!result) return@launch
                    moveMangaToCategory(manga.id, null)
                }

                // Choose a category
                else -> showChangeCategoryDialog(manga)
            }

            // Sync with tracking services if applicable
            appScope.launch { addTracks.bindEnhancedTrackers(manga, sourceManager.getOrStub(manga.source)) }
        }
    }

    fun showMigrateDialog(target: Manga, current: Manga) {
        dialog.update { Dialog.Migrate(target = target, current = current) }
    }

    fun showChangeCategoryDialog(manga: Manga) {
        viewModelScope.launch {
            val categories = getCategories()
            val selection = getMangaCategoryIds(manga)
            dialog.update {
                Dialog.ChangeCategory(
                    manga = manga,
                    initialSelection = categories.mapAsCheckboxState { it.id in selection },
                )
            }
        }
    }

    fun exportHistory(format: HistoryExportFormat) {
        viewModelScope.launch(Dispatchers.IO) {
            val items = exportHistory.getItems()
            if (items.isEmpty()) {
                _events.send(Event.ExportEmpty)
                return@launch
            }
            val (content, extension, mimeType) = when (format) {
                HistoryExportFormat.CSV -> Triple(
                    exportHistory.toCsv(items),
                    "csv",
                    "text/csv",
                )
                HistoryExportFormat.JSON -> Triple(
                    exportHistory.toJson(items),
                    "json",
                    "application/json",
                )
            }
            val filename = "hikari_history_${Clock.System.now().toEpochMilliseconds()}.$extension"
            val exportDir = File(context.cacheDir, "history_exports").apply { mkdirs() }
            val file = File(exportDir, filename)
            file.writeText(content)
            val uri = file.getUriCompat(context)
            _events.send(Event.ShareFile(uri, mimeType))
        }
    }

    @Immutable
    data class State(
        val searchQuery: String? = null,
        val filter: HistoryFilter = HistoryFilter(),
        val showFilters: Boolean = false,
        val list: List<HistoryUiModel>? = null,
        val dialog: Dialog? = null,
    )

    sealed interface Dialog {
        data object DeleteAll : Dialog
        data object Export : Dialog
        data class Delete(val history: HistoryWithRelations) : Dialog
        data class DuplicateManga(val manga: Manga, val duplicates: List<MangaWithChapterCount>) : Dialog
        data class ChangeCategory(
            val manga: Manga,
            val initialSelection: List<CheckboxState<Category>>,
        ) : Dialog
        data class Migrate(val target: Manga, val current: Manga) : Dialog
    }

    sealed interface Event {
        data class OpenChapter(val chapter: Chapter?) : Event
        data class ShareFile(val uri: Uri, val mimeType: String) : Event
        data object ExportEmpty : Event
        data object InternalError : Event
        data object HistoryCleared : Event
    }
}
