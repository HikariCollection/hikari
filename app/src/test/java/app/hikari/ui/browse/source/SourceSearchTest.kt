package app.hikari.ui.browse.source

import app.hikari.domain.source.model.Source
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class SourceSearchTest {

    private val displayNameLookup: (String) -> String = { lang ->
        when (lang) {
            "en" -> "English"
            "ja" -> "Japanese"
            "all" -> "Multi"
            else -> ""
        }
    }

    @Test
    fun `matchesSourceSearch matches null, blank, name, lang code, display name, and id`() {
        val source = Source(
            id = 123456789L,
            lang = "ja",
            name = "Shonen Jump+",
            supportsLatest = true,
            isStub = false,
        )

        source.matchesSourceSearch(null, displayNameLookup) shouldBe true
        source.matchesSourceSearch("", displayNameLookup) shouldBe true
        source.matchesSourceSearch("   ", displayNameLookup) shouldBe true
        source.matchesSourceSearch("  jump ", displayNameLookup) shouldBe true
        source.matchesSourceSearch("JA", displayNameLookup) shouldBe true
        source.matchesSourceSearch("japanese", displayNameLookup) shouldBe true
        source.matchesSourceSearch("4567", displayNameLookup) shouldBe true
        source.matchesSourceSearch("mangadex", displayNameLookup) shouldBe false
    }

    @Test
    fun `matchesSourceSearch handles empty lang and name`() {
        val stubSource = Source(
            id = 9988L,
            lang = "",
            name = "",
            supportsLatest = false,
            isStub = true,
        )

        stubSource.matchesSourceSearch("9988", displayNameLookup) shouldBe true
        stubSource.matchesSourceSearch("english", displayNameLookup) shouldBe false
    }
}
