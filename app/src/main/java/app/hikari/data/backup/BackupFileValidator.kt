package app.hikari.data.backup

import android.net.Uri
import androidx.compose.runtime.Immutable
import app.hikari.core.common.extensions.JsonObjectEmptyBytes
import app.hikari.core.common.extensions.toJsonObject
import app.hikari.data.backup.models.Backup
import app.hikari.data.backup.models.BackupTracking
import app.hikari.data.track.TrackerManager
import app.hikari.domain.source.service.SourceManager
import dev.zacsweers.metro.Inject
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.protobuf.ProtoNumber

@Inject
class BackupFileValidator(
    private val sourceManager: SourceManager,
    private val trackerManager: TrackerManager,
    private val backupDecoder: BackupDecoder,
) {

    /**
     * Checks for critical backup file data and collects a summary of its contents.
     *
     * @return Missing sources, missing trackers, and decoded backup contents summary.
     */
    suspend fun validate(uri: Uri): Results {
        val trackerIds = mutableSetOf<Int>()
        var libraryEntries = 0
        var nonLibraryEntries = 0
        var chapters = 0
        var bookmarkedChapters = 0
        var notesCount = 0

        val backup = try {
            backupDecoder.decodeMetadata(uri, PreviewManga.serializer()) { manga ->
                if (manga.favorite) {
                    libraryEntries++
                } else {
                    nonLibraryEntries++
                }
                if (manga.notes.isNotBlank()) {
                    notesCount++
                }
                chapters += manga.chapters.size
                manga.chapters.forEach { chapter ->
                    if (chapter.bookmark) {
                        bookmarkedChapters++
                    }
                    if (hasBookmarkNote(chapter.memo)) {
                        notesCount++
                    }
                }
                manga.tracking.mapTo(trackerIds) { it.syncId }
            }.backup
        } catch (e: Exception) {
            throw IllegalStateException(e)
        }

        val sources = backup.backupSources.associate { it.sourceId to it.name }
        val missingSources = sources
            .filterKeys { sourceManager.get(it) == null }
            .map { (id, name) ->
                // Some backups store the id as the name, and sources without a stub were backed up with no name
                if (name.isBlank() || name.toLongOrNull() != null) {
                    sourceManager.getOrStub(id).toString()
                } else {
                    name
                }
            }
            .distinct()
            .sorted()

        val missingTrackers = trackerIds
            .mapNotNull { trackerManager.get(it.toLong()) }
            .filter { !it.isLoggedIn }
            .map { it.name }
            .sorted()

        val summary = buildBackupSummary(
            backup = backup,
            libraryEntries = libraryEntries,
            nonLibraryEntries = nonLibraryEntries,
            chapters = chapters,
            bookmarkedChapters = bookmarkedChapters,
            notesCount = notesCount,
        )

        return Results(missingSources, missingTrackers, summary)
    }

    data class Results(
        val missingSources: List<String>,
        val missingTrackers: List<String>,
        val summary: BackupSummary,
    )

    @Immutable
    data class BackupSummary(
        val libraryEntries: Int,
        val nonLibraryEntries: Int,
        val chapters: Int,
        val bookmarkedChapters: Int,
        val notesCount: Int,
        val categories: Int,
        val hiddenManga: Int,
        val sources: Int,
        val appSettings: Int,
        val sourceSettings: Int,
        val extensionStores: Int,
    ) {
        val isEmpty: Boolean
            get() = libraryEntries == 0 &&
                nonLibraryEntries == 0 &&
                chapters == 0 &&
                bookmarkedChapters == 0 &&
                notesCount == 0 &&
                categories == 0 &&
                hiddenManga == 0 &&
                sources == 0 &&
                appSettings == 0 &&
                sourceSettings == 0 &&
                extensionStores == 0
    }

    // Only the fields validation and summary read, so decoding skips the rest of each entry
    @Serializable
    private class PreviewManga(
        @ProtoNumber(16) val chapters: List<PreviewChapter> = emptyList(),
        @ProtoNumber(18) val tracking: List<BackupTracking> = emptyList(),
        @ProtoNumber(100) val favorite: Boolean = true,
        @ProtoNumber(110) val notes: String = "",
    )

    @Serializable
    private class PreviewChapter(
        @ProtoNumber(5) val bookmark: Boolean = false,
        @ProtoNumber(13) val memo: ByteArray = JsonObjectEmptyBytes,
    )
}

private const val BOOKMARK_NOTE_KEY = "bookmark_note"

internal fun hasBookmarkNote(memoBytes: ByteArray): Boolean {
    if (memoBytes.isEmpty() || memoBytes.contentEquals(JsonObjectEmptyBytes)) return false
    val note = (memoBytes.toJsonObject()[BOOKMARK_NOTE_KEY] as? JsonPrimitive)?.contentOrNull
    return !note.isNullOrBlank()
}

internal fun buildBackupSummary(
    backup: Backup,
    libraryEntries: Int,
    nonLibraryEntries: Int,
    chapters: Int,
    bookmarkedChapters: Int,
    notesCount: Int,
): BackupFileValidator.BackupSummary = BackupFileValidator.BackupSummary(
    libraryEntries = libraryEntries,
    nonLibraryEntries = nonLibraryEntries,
    chapters = chapters,
    bookmarkedChapters = bookmarkedChapters,
    notesCount = notesCount,
    categories = backup.backupCategories.size,
    hiddenManga = backup.backupHiddenManga.size,
    sources = backup.backupSources.size,
    appSettings = backup.backupPreferences.size,
    sourceSettings = backup.backupSourcePreferences.sumOf { it.prefs.size },
    extensionStores = backup.backupExtensionStores.size,
)
