package app.hikari.ui.browse.migration.manga

import app.hikari.domain.manga.model.Manga
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

@Execution(ExecutionMode.CONCURRENT)
class MigrateMangaFilterTest {

    @Test
    fun `matchesMigrationSearch matches null, blank, title, author, artist, and genres`() {
        val manga = sampleManga(
            id = 1L,
            title = "Witch Hat Atelier",
            author = "Kamome Shirahama",
            artist = "Shirahama Studio",
            genre = listOf("Fantasy", "Seinen"),
        )

        manga.matchesMigrationSearch(null) shouldBe true
        manga.matchesMigrationSearch("") shouldBe true
        manga.matchesMigrationSearch("   ") shouldBe true
        manga.matchesMigrationSearch("  atelier ") shouldBe true
        manga.matchesMigrationSearch("kamome") shouldBe true
        manga.matchesMigrationSearch("studio") shouldBe true
        manga.matchesMigrationSearch("seinen") shouldBe true
        manga.matchesMigrationSearch("sci-fi") shouldBe false
    }

    @Test
    fun `matchesMigrationSearch handles null metadata fields safely`() {
        val manga = sampleManga(
            id = 2L,
            title = "Chainsaw Man",
            author = null,
            artist = null,
            genre = null,
        )

        manga.matchesMigrationSearch("chainsaw") shouldBe true
        manga.matchesMigrationSearch("fujimoto") shouldBe false
    }

    @Test
    fun `filterAndSortForMigration supports all sort orders and null favoriteAt`() {
        val alphaOld = sampleManga(
            id = 1L,
            title = "Alpha",
            favoriteAt = Instant.fromEpochMilliseconds(1_000L),
        )
        val betaNew = sampleManga(
            id = 2L,
            title = "beta",
            favoriteAt = Instant.fromEpochMilliseconds(5_000L),
        )
        val gammaNull = sampleManga(
            id = 3L,
            title = "Gamma",
            favoriteAt = null,
        )
        val deltaMid = sampleManga(
            id = 4L,
            title = "Delta",
            favoriteAt = Instant.fromEpochMilliseconds(3_000L),
        )
        val all = listOf(gammaNull, betaNew, alphaOld, deltaMid)

        all.filterAndSortForMigration(null, MigrateMangaSort.TITLE_ASC)
            .shouldContainExactly(alphaOld, betaNew, deltaMid, gammaNull)

        all.filterAndSortForMigration(null, MigrateMangaSort.TITLE_DESC)
            .shouldContainExactly(gammaNull, deltaMid, betaNew, alphaOld)

        all.filterAndSortForMigration(null, MigrateMangaSort.DATE_ADDED_NEWEST)
            .shouldContainExactly(betaNew, deltaMid, alphaOld, gammaNull)

        all.filterAndSortForMigration(null, MigrateMangaSort.DATE_ADDED_OLDEST)
            .shouldContainExactly(alphaOld, deltaMid, betaNew, gammaNull)

        all.filterAndSortForMigration("missing", MigrateMangaSort.TITLE_ASC).shouldBeEmpty()
    }

    @Test
    fun `selection helpers prune missing ids and act on visible titles while keeping off-filter selections`() {
        val first = sampleManga(id = 1L, title = "One Piece")
        val second = sampleManga(id = 2L, title = "Dandadan")
        val third = sampleManga(id = 3L, title = "One Punch Man")
        val all = listOf(first, second, third)
        val visibleOne = listOf(first, third)

        pruneMigrationSelection(all, setOf(1L, 99L)) shouldBe setOf(1L)
        selectAllVisibleMigrationManga(visibleOne, setOf(2L)) shouldBe setOf(1L, 2L, 3L)
        invertVisibleMigrationSelection(visibleOne, setOf(1L, 2L)) shouldBe setOf(2L, 3L)
    }

    private fun sampleManga(
        id: Long,
        title: String,
        author: String? = null,
        artist: String? = null,
        genre: List<String>? = null,
        favoriteAt: Instant? = Instant.fromEpochMilliseconds(1_000L),
    ): Manga = Manga.create().copy(
        id = id,
        source = 10L,
        title = title,
        author = author,
        artist = artist,
        genre = genre,
        favoriteAt = favoriteAt,
    )
}
