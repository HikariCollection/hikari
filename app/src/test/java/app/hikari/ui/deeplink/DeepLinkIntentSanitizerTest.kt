package app.hikari.ui.deeplink

import android.content.Intent
import app.hikari.core.common.Constants
import app.hikari.ui.main.MainActivity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeepLinkIntentSanitizerTest {

    @Test
    fun `allows ACTION_SEARCH with search query`() {
        val result = sanitizeDeepLink(
            action = Intent.ACTION_SEARCH,
            searchQuery = "Solo Leveling",
            extraText = "ignored",
            hikariQuery = null,
            hikariFilter = null,
        )

        assertEquals(SanitizedDeepLink(action = Intent.ACTION_SEARCH, query = "Solo Leveling"), result)
    }

    @Test
    fun `allows Google voice search action falling back to EXTRA_TEXT`() {
        val result = sanitizeDeepLink(
            action = GOOGLE_SEARCH_ACTION,
            searchQuery = "   ",
            extraText = "Frieren",
            hikariQuery = null,
            hikariFilter = null,
        )

        assertEquals(SanitizedDeepLink(action = GOOGLE_SEARCH_ACTION, query = "Frieren"), result)
    }

    @Test
    fun `allows ACTION_SEND with non-blank text`() {
        val result = sanitizeDeepLink(
            action = Intent.ACTION_SEND,
            searchQuery = "ignored",
            extraText = "Berserk",
            hikariQuery = null,
            hikariFilter = null,
        )

        assertEquals(SanitizedDeepLink(action = Intent.ACTION_SEND, query = "Berserk"), result)
    }

    @Test
    fun `rejects search and send intents when query is missing or blank`() {
        assertNull(
            sanitizeDeepLink(
                action = Intent.ACTION_SEARCH,
                searchQuery = "",
                extraText = "  ",
                hikariQuery = null,
                hikariFilter = null,
            ),
        )
        assertNull(
            sanitizeDeepLink(
                action = Intent.ACTION_SEND,
                searchQuery = "ignored",
                extraText = null,
                hikariQuery = null,
                hikariFilter = null,
            ),
        )
    }

    @Test
    fun `allows hikari search intent with query and optional filter`() {
        val result = sanitizeDeepLink(
            action = MainActivity.INTENT_SEARCH,
            searchQuery = null,
            extraText = null,
            hikariQuery = "Dandadan",
            hikariFilter = "MangaDex",
        )

        assertEquals(
            SanitizedDeepLink(
                action = MainActivity.INTENT_SEARCH,
                query = "Dandadan",
                filter = "MangaDex",
            ),
            result,
        )
    }

    @Test
    fun `allows APPLICATION_PREFERENCES without extras`() {
        val result = sanitizeDeepLink(
            action = Intent.ACTION_APPLICATION_PREFERENCES,
            searchQuery = "ignored",
            extraText = "ignored",
            hikariQuery = "ignored",
            hikariFilter = "ignored",
        )

        assertEquals(SanitizedDeepLink(action = Intent.ACTION_APPLICATION_PREFERENCES), result)
    }

    @Test
    fun `rejects internal shortcuts and unadvertised actions`() {
        assertNull(
            sanitizeDeepLink(
                action = Constants.SHORTCUT_MANGA,
                searchQuery = "x",
                extraText = "x",
                hikariQuery = "x",
                hikariFilter = "x",
            ),
        )
        assertNull(
            sanitizeDeepLink(
                action = Intent.ACTION_VIEW,
                searchQuery = "x",
                extraText = "x",
                hikariQuery = "x",
                hikariFilter = "x",
            ),
        )
        assertNull(
            sanitizeDeepLink(
                action = null,
                searchQuery = "x",
                extraText = "x",
                hikariQuery = "x",
                hikariFilter = "x",
            ),
        )
    }
}
