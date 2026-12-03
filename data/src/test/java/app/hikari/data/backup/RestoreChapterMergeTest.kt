package app.hikari.data.backup

import app.hikari.domain.chapter.model.Chapter
import app.hikari.domain.chapter.model.bookmarkNote
import app.hikari.domain.chapter.model.withBookmarkNote
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class RestoreChapterMergeTest {

    @Test
    fun `mergeRestoredChapterWithDb fills bookmark note when local note is absent`() {
        val backup = Chapter.create().let { base ->
            base.copy(
                url = "/ch/1",
                name = "Chapter 1",
                bookmark = true,
                memo = base.withBookmarkNote("Backup note"),
            )
        }
        val local = Chapter.create().copy(
            id = 42L,
            mangaId = 7L,
            url = "/ch/1",
            name = "Chapter 1",
            bookmark = false,
            dateFetch = Instant.fromEpochMilliseconds(1000L),
            sourceOrder = 3L,
        )

        val merged = mergeRestoredChapterWithDb(backup, local)

        merged.id shouldBe 42L
        merged.bookmark shouldBe true
        merged.bookmarkNote shouldBe "Backup note"
        merged.dateFetch shouldBe Instant.fromEpochMilliseconds(1000L)
        merged.sourceOrder shouldBe 3L
    }

    @Test
    fun `mergeRestoredChapterWithDb keeps local bookmark note when both exist`() {
        val backup = Chapter.create().let { base ->
            base.copy(
                url = "/ch/1",
                memo = base.withBookmarkNote("Backup note"),
            )
        }
        val local = Chapter.create().let { base ->
            base.copy(
                id = 42L,
                url = "/ch/1",
                memo = base.withBookmarkNote("Local note"),
            )
        }

        val merged = mergeRestoredChapterWithDb(backup, local)

        merged.bookmarkNote shouldBe "Local note"
    }

    @Test
    fun `mergeRestoredChapterWithDb preserves unrelated memo keys from both sides`() {
        val backup = Chapter.create().copy(
            url = "/ch/1",
            memo = buildJsonObject {
                put("backup_only", JsonPrimitive("from_backup"))
                put("shared", JsonPrimitive("backup_val"))
            },
        )
        val local = Chapter.create().copy(
            id = 42L,
            url = "/ch/1",
            memo = buildJsonObject {
                put("local_only", JsonPrimitive("from_local"))
                put("shared", JsonPrimitive("local_val"))
            },
        )

        val merged = mergeRestoredChapterWithDb(backup, local)

        merged.memo["backup_only"] shouldBe JsonPrimitive("from_backup")
        merged.memo["local_only"] shouldBe JsonPrimitive("from_local")
        merged.memo["shared"] shouldBe JsonPrimitive("local_val")
    }

    @Test
    fun `mergeDuplicateRestoredChapters preserves note from second copy and keeps first on conflict`() {
        val firstWithoutNote = Chapter.create().copy(
            url = "/ch/1",
            read = false,
            bookmark = false,
            lastPageRead = 4,
        )
        val secondWithNote = Chapter.create().let { base ->
            base.copy(
                url = "/ch/1",
                read = true,
                bookmark = true,
                lastPageRead = 12,
                memo = base.withBookmarkNote("Second copy note"),
            )
        }

        val merged = mergeDuplicateRestoredChapters(firstWithoutNote, secondWithNote)

        merged.read shouldBe true
        merged.bookmark shouldBe true
        merged.lastPageRead shouldBe 12
        merged.bookmarkNote shouldBe "Second copy note"

        val firstWithNote = Chapter.create().let { base ->
            base.copy(
                url = "/ch/1",
                memo = base.withBookmarkNote("First copy note"),
            )
        }
        val mergedConflict = mergeDuplicateRestoredChapters(firstWithNote, secondWithNote)
        mergedConflict.bookmarkNote shouldBe "First copy note"
    }
}
