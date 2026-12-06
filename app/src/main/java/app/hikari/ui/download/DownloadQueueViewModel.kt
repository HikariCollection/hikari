package app.hikari.ui.download

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hikari.data.download.DownloadManager
import app.hikari.data.download.model.Download
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class DownloadQueueViewModel(
    private val downloadManager: DownloadManager,
) : ViewModel() {

    private val searchQuery = MutableStateFlow<String?>(null)
    private val showCancelAllDialog = MutableStateFlow(false)

    private val failedCount = downloadManager.queueState
        .flatMapLatest { queue ->
            if (queue.isEmpty()) {
                flowOf(0)
            } else {
                combine(queue.map(Download::statusFlow)) { states ->
                    states.count { it == Download.State.ERROR }
                }
            }
        }
        .distinctUntilChanged()

    val state: StateFlow<DownloadQueueState> = combine(
        downloadManager.queueState,
        searchQuery,
        failedCount,
        showCancelAllDialog,
    ) { queue, query, failed, showCancelDialog ->
        DownloadQueueState(
            sections = queue.toFilteredQueueSections(query),
            totalCount = queue.size,
            failedCount = failed,
            searchQuery = query,
            showCancelAllDialog = showCancelDialog,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), DownloadQueueState())

    val isDownloaderRunning = downloadManager.isDownloaderRunning
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), false)

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
    }

    fun showCancelAllDialog() {
        showCancelAllDialog.update { true }
    }

    fun dismissCancelAllDialog() {
        showCancelAllDialog.update { false }
    }

    fun startDownloads() {
        downloadManager.startDownloads()
    }

    fun pauseDownloads() {
        viewModelScope.launch { downloadManager.pauseDownloads() }
    }

    fun clearQueue() {
        dismissCancelAllDialog()
        viewModelScope.launch { downloadManager.clearQueue() }
    }

    fun retry(download: Download) {
        viewModelScope.launch { downloadManager.retryDownloads(listOf(download)) }
    }

    fun retryFailed() {
        viewModelScope.launch { downloadManager.retryFailedDownloads() }
    }

    fun clearFailed() {
        viewModelScope.launch { downloadManager.clearFailedDownloads() }
    }

    fun reorder(downloads: List<Download>) {
        viewModelScope.launch { downloadManager.reorderQueue(downloads) }
    }

    fun cancel(downloads: List<Download>) {
        viewModelScope.launch { downloadManager.cancelQueuedDownloads(downloads) }
    }

    /**
     * Moves [download] to the top or bottom of its section.
     */
    fun move(download: Download, toTop: Boolean) {
        reorder(
            downloadManager.queueState.value
                .groupBy { it.source }
                .values
                .flatMap { sectionDownloads ->
                    if (download in sectionDownloads) {
                        val others = sectionDownloads - download
                        if (toTop) listOf(download) + others else others + download
                    } else {
                        sectionDownloads
                    }
                },
        )
    }

    /**
     * Moves all the downloads of the manga of [download] to the top or bottom of the queue.
     */
    fun moveSeries(download: Download, toTop: Boolean) {
        val (selectedSeries, otherSeries) = downloadManager.queueState.value
            .partition { it.manga.id == download.manga.id }
        reorder(if (toTop) selectedSeries + otherSeries else otherSeries + selectedSeries)
    }

    fun cancelSeries(download: Download) {
        val allDownloadsForSeries = downloadManager.queueState.value
            .filter { it.manga.id == download.manga.id }
        if (allDownloadsForSeries.isNotEmpty()) {
            cancel(allDownloadsForSeries)
        }
    }

    /**
     * Sorts the downloads of every section by [selector].
     */
    fun <R : Comparable<R>> reorderQueue(selector: (Download) -> R?, reverse: Boolean = false) {
        reorder(
            downloadManager.queueState.value
                .groupBy { it.source }
                .values
                .flatMap { sectionDownloads ->
                    sectionDownloads.sortedBy(selector).let { if (reverse) it.reversed() else it }
                },
        )
    }
}

@Immutable
data class DownloadQueueState(
    val sections: List<DownloadQueueSection> = emptyList(),
    val totalCount: Int = 0,
    val failedCount: Int = 0,
    val searchQuery: String? = null,
    val showCancelAllDialog: Boolean = false,
)

/**
 * Downloads of the queue from one source.
 */
@Immutable
data class DownloadQueueSection(
    val id: Long,
    val name: String,
    val downloads: List<Download>,
)
