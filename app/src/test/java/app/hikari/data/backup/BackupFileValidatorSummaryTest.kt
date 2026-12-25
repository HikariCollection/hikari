package app.hikari.data.backup

import app.hikari.core.common.extensions.JsonObjectEmptyBytes
import app.hikari.data.backup.models.Backup
import app.hikari.data.backup.models.BackupCategory
import app.hikari.data.backup.models.BackupExtensionStore
import app.hikari.data.backup.models.BackupHiddenManga
import app.hikari.data.backup.models.BackupPreference
import app.hikari.data.backup.models.BackupSource
import app.hikari.data.backup.models.BackupSourcePreferences
import app.hikari.data.backup.models.BooleanPreferenceValue
import app.hikari.data.backup.models.StringPreferenceValue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BackupFileValidatorSummaryTest {

    @Test
    fun `hasBookmarkNote returns false for empty or missing note JSON`() {
        hasBookmarkNote(ByteArray(0)) shouldBe false
        hasBookmarkNote(JsonObjectEmptyBytes) shouldBe false
        hasBookmarkNote("""{"other":"value"}""".encodeToByteArray()) shouldBe false
        hasBookmarkNote("""{"bookmark_note":"   "}""".encodeToByteArray()) shouldBe false
        hasBookmarkNote("""{"bookmark_note":""}""".encodeToByteArray()) shouldBe false
        hasBookmarkNote("""{"bookmark_note":{}}""".encodeToByteArray()) shouldBe false
        hasBookmarkNote("""{"bookmark_note":[]}""".encodeToByteArray()) shouldBe false
        hasBookmarkNote("not-json".encodeToByteArray()) shouldBe false
    }

    @Test
    fun `hasBookmarkNote returns true for non-blank bookmark note`() {
        hasBookmarkNote("""{"bookmark_note":"Favorite chapter"}""".encodeToByteArray()) shouldBe true
        hasBookmarkNote("""{"other":1,"bookmark_note":" Re-read "}""".encodeToByteArray()) shouldBe true
    }

    @Test
    fun `buildBackupSummary aggregates backup metadata and streamed entry counts`() {
        val backup = Backup(
            backupManga = emptyList(),
            backupCategories = listOf(
                BackupCategory(name = "Reading", order = 0),
                BackupCategory(name = "Completed", order = 1),
            ),
            backupSources = listOf(
                BackupSource(name = "Source One", sourceId = 1L),
                BackupSource(name = "Source Two", sourceId = 2L),
                BackupSource(name = "Source Three", sourceId = 3L),
            ),
            backupPreferences = listOf(
                BackupPreference("pref_one", BooleanPreferenceValue(true)),
                BackupPreference("pref_two", StringPreferenceValue("value")),
            ),
            backupSourcePreferences = listOf(
                BackupSourcePreferences(
                    sourceKey = "source_1",
                    prefs = listOf(
                        BackupPreference("lang", StringPreferenceValue("en")),
                        BackupPreference("quality", StringPreferenceValue("high")),
                    ),
                ),
                BackupSourcePreferences(
                    sourceKey = "source_2",
                    prefs = listOf(BackupPreference("safe", BooleanPreferenceValue(true))),
                ),
            ),
            backupExtensionStores = listOf(
                BackupExtensionStore(
                    indexUrl = "https://example.org/index.min.json",
                    name = "Example Store",
                    badgeLabel = null,
                    signingKey = "key",
                    contactWebsite = "https://example.org",
                    contactDiscord = null,
                    isLegacy = false,
                    extensionListUrl = null,
                ),
            ),
            backupHiddenManga = listOf(
                BackupHiddenManga(
                    source = 1L,
                    url = "/manga/hidden",
                    title = "Hidden Title",
                    thumbnailUrl = null,
                    createdAt = 1_700_000_000_000L,
                ),
            ),
        )

        val summary = buildBackupSummary(
            backup = backup,
            libraryEntries = 42,
            nonLibraryEntries = 5,
            chapters = 310,
            bookmarkedChapters = 14,
            notesCount = 7,
        )

        summary shouldBe BackupFileValidator.BackupSummary(
            libraryEntries = 42,
            nonLibraryEntries = 5,
            chapters = 310,
            bookmarkedChapters = 14,
            notesCount = 7,
            categories = 2,
            hiddenManga = 1,
            sources = 3,
            appSettings = 2,
            sourceSettings = 3,
            extensionStores = 1,
        )
        summary.isEmpty shouldBe false
    }

    @Test
    fun `buildBackupSummary marks empty backup as empty`() {
        val emptyBackup = Backup(backupManga = emptyList())

        val summary = buildBackupSummary(
            backup = emptyBackup,
            libraryEntries = 0,
            nonLibraryEntries = 0,
            chapters = 0,
            bookmarkedChapters = 0,
            notesCount = 0,
        )

        summary shouldBe BackupFileValidator.BackupSummary(
            libraryEntries = 0,
            nonLibraryEntries = 0,
            chapters = 0,
            bookmarkedChapters = 0,
            notesCount = 0,
            categories = 0,
            hiddenManga = 0,
            sources = 0,
            appSettings = 0,
            sourceSettings = 0,
            extensionStores = 0,
        )
        summary.isEmpty shouldBe true
    }
}
