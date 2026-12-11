package com.example.util

import com.example.data.YksQuestion
import org.junit.Assert.*
import org.junit.Test

class TabletReviewTest {
    private fun question(n: Int, verified: Boolean = true) = YksQuestion(
        id = "q$n", number = n, stemTop = "?", stemBottom = "",
        options = mapOf("A" to "a", "B" to "b"), correctOption = "A",
        answerKeyVerified = verified, stepByStepSolution = ""
    )

    @Test fun retryUsesOnlyVerifiedWrongAndBlankItemsInOriginalOrder() {
        val questions = (1..5).map { question(it, it < 4) }
        val items = retryItems(questions, mapOf(1 to "A", 2 to "B", 4 to "B"))
        assertEquals(listOf("q2", "q3"), items.map { it.id })
        assertEquals(listOf(1, 2), items.map { it.number })
        assertEquals(2, questions[1].number)
    }

    @Test fun invalidKeysAreNeverScored() {
        val q = question(1).copy(correctOption = "?")
        assertEquals(AnswerOutcome.UNGRADED, answerOutcome(q, mapOf(1 to "A")))
        assertEquals(AnswerOutcome.CORRECT, answerOutcome(question(1), mapOf(1 to " a ")))
    }

    @Test fun netLossExcludesUnverifiedAndIncludesWrongPenalty() {
        val counts = ProgressCounts(correct = 2, wrong = 4, blank = 1, ungraded = 3)
        assertEquals(6.0, counts.recoverableNet, 0.0001)
        assertEquals(counts.graded.toDouble(), counts.net!! + counts.recoverableNet, 0.0001)
    }

    @Test fun separatesExamHistoryFromRetries() {
        assertTrue(isExamAttempt("deneme_v147_TYT"))
        assertTrue(isExamAttempt("mock_42"))
        assertFalse(isExamAttempt("retry_42"))
    }
}
