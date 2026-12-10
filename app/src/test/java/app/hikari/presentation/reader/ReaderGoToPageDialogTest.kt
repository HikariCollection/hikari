package app.hikari.presentation.reader

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class ReaderGoToPageDialogTest {

    @Test
    fun `parsePageJumpIndex parses valid 1-based page numbers to 0-based indices`() {
        parsePageJumpIndex("1", totalPages = 24) shouldBe 0
        parsePageJumpIndex("24", totalPages = 24) shouldBe 23
        parsePageJumpIndex("  12  ", totalPages = 24) shouldBe 11
    }

    @Test
    fun `parsePageJumpIndex rejects out-of-range and non-numeric inputs`() {
        parsePageJumpIndex("", totalPages = 24) shouldBe null
        parsePageJumpIndex("   ", totalPages = 24) shouldBe null
        parsePageJumpIndex("0", totalPages = 24) shouldBe null
        parsePageJumpIndex("-3", totalPages = 24) shouldBe null
        parsePageJumpIndex("25", totalPages = 24) shouldBe null
        parsePageJumpIndex("12a", totalPages = 24) shouldBe null
        parsePageJumpIndex("999999999999", totalPages = 24) shouldBe null
        parsePageJumpIndex("1", totalPages = 0) shouldBe null
    }
}
