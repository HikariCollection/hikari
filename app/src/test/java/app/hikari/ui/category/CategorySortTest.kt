package app.hikari.ui.category

import app.hikari.domain.category.model.Category
import app.hikari.domain.library.model.LibraryManga
import app.hikari.domain.manga.model.Manga
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class CategorySortTest {

    @Test
    fun `countLibraryMangaByCategory counts distinct category memberships per manga`() {
        val library = listOf(
            sampleLibraryManga(id = 1L, categories = listOf(10L, 20L, 10L)),
            sampleLibraryManga(id = 2L, categories = listOf(20L)),
            sampleLibraryManga(id = 3L, categories = emptyList()),
        )

        countLibraryMangaByCategory(library) shouldBe mapOf(
            10L to 1,
            20L to 2,
        )
    }

    @Test
    fun `sortCategories handles all four sort modes and name tie-breaking`() {
        val action = Category(id = 1L, name = "Action", order = 0L, flags = 0L)
        val romance = Category(id = 2L, name = "romance", order = 1L, flags = 0L)
        val comedy = Category(id = 3L, name = "Comedy", order = 2L, flags = 0L)
        val sciFi = Category(id = 4L, name = "Sci-Fi", order = 3L, flags = 0L)
        val categories = listOf(romance, sciFi, action, comedy)
        val counts = mapOf(
            1L to 5,
            2L to 2,
            3L to 5,
        )

        sortCategories(categories, counts, CategorySortOption.NAME_ASC)
            .shouldContainExactly(action, comedy, romance, sciFi)

        sortCategories(categories, counts, CategorySortOption.NAME_DESC)
            .shouldContainExactly(sciFi, romance, comedy, action)

        sortCategories(categories, counts, CategorySortOption.COUNT_DESC)
            .shouldContainExactly(action, comedy, romance, sciFi)

        sortCategories(categories, counts, CategorySortOption.COUNT_ASC)
            .shouldContainExactly(sciFi, romance, action, comedy)
    }

    private fun sampleLibraryManga(
        id: Long,
        categories: List<Long>,
    ): LibraryManga = LibraryManga(
        manga = Manga.create().copy(id = id, title = "Title $id"),
        categories = categories,
        totalChapters = 10L,
        readCount = 0L,
        bookmarkCount = 0L,
        latestUpload = null,
        chapterFetchedAt = null,
        lastRead = null,
    )
}
