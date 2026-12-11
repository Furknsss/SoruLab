package com.example.data

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsInsightsTest {

    private val nowMillis = 1_800_000_000_000L
    private val dayMillis = 24L * 60L * 60L * 1000L

    private fun record(
        daysAgo: Long,
        subjectId: String = "tyt_mat",
        topicId: String = "temel_kavramlar",
        topicName: String = "Temel Kavramlar",
        correct: Int = 8,
        wrong: Int = 2,
        empty: Int = 2,
        ungraded: Int = 0,
        durationSeconds: Int = 600,
        solved: Boolean = true
    ): TestResultRecord = TestResultRecord(
        id = "r_${daysAgo}_$topicId",
        userId = "u1",
        examType = "TYT",
        subjectId = subjectId,
        subjectName = "Matematik",
        topicId = topicId,
        topicName = topicName,
        testId = "test_$topicId",
        testTitle = "Test $topicName",
        correctCount = correct,
        wrongCount = wrong,
        emptyCount = empty,
        ungradedCount = ungraded,
        durationSeconds = durationSeconds,
        answersMapJson = if (solved) "{}" else "{\"_status\":\"GENERATED\"}",
        createdAt = Timestamp((nowMillis - daysAgo * dayMillis) / 1000L, 0)
    )

    @Test
    fun inRangeKeepsOnlyRecentAndDropsUndatedWhenRanged() {
        val results = listOf(
            record(daysAgo = 3),
            record(daysAgo = 40),
            TestResultRecord(id = "undated", correctCount = 1)
        )
        assertEquals(1, StatsInsights.inRange(results, StatsRange.LAST_7, nowMillis).size)
        assertEquals(2, StatsInsights.inRange(results, StatsRange.LAST_90, nowMillis).size)
        assertEquals(3, StatsInsights.inRange(results, StatsRange.ALL, nowMillis).size)
    }

    @Test
    fun trendIsChronologicalWithNetAndAccuracy() {
        val points = StatsInsights.trend(
            listOf(
                record(daysAgo = 1, correct = 6, wrong = 4, empty = 2),
                record(daysAgo = 5, correct = 10, wrong = 0, empty = 2)
            )
        )
        assertEquals(2, points.size)
        assertTrue(points[0].epochMillis < points[1].epochMillis)
        assertEquals(83, points[0].accuracyPercent)
        assertEquals(10.0, points[0].net, 0.001)
    }

    @Test
    fun weakestTopicsRequiresMinimumGradedQuestionsAndSortsByAccuracy() {
        val results = listOf(
            // %50 doğruluk, 14 derecelendirilen soru
            record(daysAgo = 1, topicId = "zayif", topicName = "Zayıf Konu", correct = 7, wrong = 5, empty = 2),
            // %90 doğruluk
            record(daysAgo = 2, topicId = "iyi", topicName = "İyi Konu", correct = 9, wrong = 1, empty = 0),
            // %0 ama yalnızca 4 soru -> eşik altı, listeye girmemeli
            record(daysAgo = 3, topicId = "az", topicName = "Az Soru", correct = 0, wrong = 4, empty = 0)
        )
        val weakest = StatsInsights.weakestTopics(results, subjectId = "tyt_mat", minGradedQuestions = 10)

        assertEquals(listOf("Zayıf Konu", "İyi Konu"), weakest.map { it.topicName })
        assertEquals(50, weakest.first().accuracyPercent)
    }

    @Test
    fun durationAveragesIgnoreZeroDurations() {
        val results = listOf(
            record(daysAgo = 1, durationSeconds = 600, correct = 8, wrong = 2, empty = 2),
            record(daysAgo = 2, durationSeconds = 0, correct = 8, wrong = 2, empty = 2),
            record(daysAgo = 3, durationSeconds = 300, correct = 8, wrong = 2, empty = 2)
        )
        assertEquals(450.0, StatsInsights.averageDurationSeconds(results)!!, 0.001)
        // 900 sn / 36 soru
        assertEquals(25.0, StatsInsights.secondsPerQuestion(results)!!, 0.001)
    }

    @Test
    fun emptyInputYieldsNullDurationsAndNoTrend() {
        assertTrue(StatsInsights.trend(emptyList()).isEmpty())
        assertNull(StatsInsights.averageDurationSeconds(emptyList()))
        assertNull(StatsInsights.secondsPerQuestion(emptyList()))
        assertTrue(StatsInsights.weakestTopics(emptyList()).isEmpty())
    }

    @Test
    fun activityCountsOnlyLastDays() {
        val results = listOf(
            record(daysAgo = 1),
            record(daysAgo = 3),
            record(daysAgo = 20)
        )
        val (tests, questions) = StatsInsights.activityInLastDays(results, days = 7, nowMillis = nowMillis)
        assertEquals(2, tests)
        assertEquals(24, questions)
    }

    @Test
    fun streakCountsConsecutiveDaysIncludingToday() {
        val results = listOf(
            record(daysAgo = 0),
            record(daysAgo = 1),
            record(daysAgo = 2),
            record(daysAgo = 5)
        )
        assertEquals(3, StatsInsights.currentStreakDays(results, nowMillis))
    }

    @Test
    fun streakContinuesFromYesterdayButNotFromOlderGap() {
        val fromYesterday = listOf(record(daysAgo = 1), record(daysAgo = 2))
        assertEquals(2, StatsInsights.currentStreakDays(fromYesterday, nowMillis))

        val stale = listOf(record(daysAgo = 3), record(daysAgo = 4))
        assertEquals(0, StatsInsights.currentStreakDays(stale, nowMillis))
    }
}
