package app.hikari.domain.release.model

import io.kotest.matchers.comparables.shouldBeEqualComparingTo
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReleaseVersionTest {

    @Test
    fun `parse handles v prefix, prerelease, and build metadata`() {
        ReleaseVersion.parse("v0.0.8") shouldBe ReleaseVersion(core = listOf(0, 0, 8))
        ReleaseVersion.parse("V1.2.3+meta") shouldBe ReleaseVersion(core = listOf(1, 2, 3))
        ReleaseVersion.parse("v0.0.8-beta.1") shouldBe ReleaseVersion(
            core = listOf(0, 0, 8),
            prerelease = listOf("beta", "1"),
        )
        ReleaseVersion.parse("0.0.8-123") shouldBe ReleaseVersion(
            core = listOf(0, 0, 8),
            prerelease = listOf("123"),
        )
        ReleaseVersion.parse("") shouldBe null
        ReleaseVersion.parse("invalid") shouldBe null
    }

    @Test
    fun `stable release ranks above matching prerelease and debug versions`() {
        val stable = ReleaseVersion.parse("v0.0.8")!!
        val beta1 = ReleaseVersion.parse("v0.0.8-beta.1")!!
        val debug = ReleaseVersion.parse("0.0.8-123")!!

        stable shouldBeGreaterThan beta1
        beta1 shouldBeLessThan stable
        stable shouldBeGreaterThan debug
        stable shouldBeEqualComparingTo ReleaseVersion.parse("0.0.8")!!
    }

    @Test
    fun `prerelease identifiers compare numerically and lexicographically`() {
        val alpha1 = ReleaseVersion.parse("0.0.8-alpha.1")!!
        val beta1 = ReleaseVersion.parse("0.0.8-beta.1")!!
        val beta2 = ReleaseVersion.parse("0.0.8-beta.2")!!
        val beta10 = ReleaseVersion.parse("0.0.8-beta.10")!!

        alpha1 shouldBeLessThan beta1
        beta1 shouldBeLessThan beta2
        beta2 shouldBeLessThan beta10
    }
}
