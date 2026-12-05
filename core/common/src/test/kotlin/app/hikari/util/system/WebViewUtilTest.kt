package app.hikari.util.system

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WebViewUtilTest {

    @Test
    fun `prefers chrome over settings and youtube tv`() {
        val installed = setOf(
            "com.android.chrome",
            "com.android.settings",
            "com.google.android.youtube.tv",
        )

        assertEquals(
            "com.android.chrome",
            WebViewUtil.resolveSpoofedPackageName { it in installed },
        )
    }

    @Test
    fun `falls back through settings then youtube tv`() {
        assertEquals(
            "com.android.settings",
            WebViewUtil.resolveSpoofedPackageName { it == "com.android.settings" },
        )
        assertEquals(
            "com.google.android.youtube.tv",
            WebViewUtil.resolveSpoofedPackageName { it == "com.google.android.youtube.tv" },
        )
    }

    @Test
    fun `falls back to android when no candidate package is installed`() {
        assertEquals(
            "android",
            WebViewUtil.resolveSpoofedPackageName { false },
        )
    }
}
