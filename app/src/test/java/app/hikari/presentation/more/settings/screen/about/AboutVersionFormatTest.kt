package app.hikari.presentation.more.settings.screen.about

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class AboutVersionFormatTest {

    @Test
    fun `formats stable release channel from versionName`() {
        formatVersionName(
            isDebug = false,
            versionName = "0.0.8",
            commitSha = "abc1234",
            formattedBuildTime = null,
        ) shouldBe "Stable v0.0.8"

        formatVersionName(
            isDebug = false,
            versionName = "0.0.8",
            commitSha = "abc1234",
            formattedBuildTime = "2026-12-06",
        ) shouldBe "Stable v0.0.8 (2026-12-06)"
    }

    @Test
    fun `formats debug channel`() {
        formatVersionName(
            isDebug = true,
            versionName = "0.0.8",
            commitSha = "abc1234",
            formattedBuildTime = "2026-12-06",
        ) shouldBe "Debug abc1234 (2026-12-06)"

        formatVersionName(
            isDebug = true,
            versionName = "0.0.8",
            commitSha = "abc1234",
            formattedBuildTime = null,
        ) shouldBe "Debug abc1234"
    }
}
