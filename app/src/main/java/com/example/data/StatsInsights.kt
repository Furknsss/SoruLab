package com.example.data

import java.util.Calendar

/** Zaman aralığı filtresi seçenekleri (İstatistikler ekranı). */
enum class StatsRange(val label: String, val days: Int?) {
    LAST_7("7 Gün", 7),
    LAST_30("30 Gün", 30),
    LAST_90("90 Gün", 90),
    ALL("Tümü", null)
}

/** Trend grafiğinde tek test noktası. */
data class StatsTrendPoint(
    val epochMillis: Long,
    val net: Double,
    val accuracyPercent: Int?,
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val subjectName: String,
    val testTitle: String
)

/** Zayıf konu kartı için özet. */
data class StatsWeakTopic(
    val topicId: String,
    val topicName: String,
    val subjectId: String,
    val subjectName: String,
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val ungradedCount: Int
) {
    val gradedQuestionCount: Int get() = correctCount + wrongCount + emptyCount
    val questionCount: Int get() = gradedQuestionCount + ungradedCount
    val net: Double get() = correctCount - wrongCount * 0.25
    val accuracyPercent: Int?
        get() = if (gradedQuestionCount == 0) null else
            ((correctCount.toFloat() / gradedQuestionCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

object StatsInsights {

    fun epochMillis(record: TestResultRecord): Long? =
        record.createdAt?.seconds?.let { it * 1000L }

    /**
     * [range] dışındaki kayıtları eler. Tarihi olmayan kayıtlar yalnızca
     * "Tümü" aralığında kalır; aralıklı görünümlerde bilinmeyen tarihli
     * kayıtlar yanıltıcı olmaması için dışarıda bırakılır.
     */
    fun inRange(
        results: List<TestResultRecord>,
        range: StatsRange,
        nowMillis: Long
    ): List<TestResultRecord> {
        val days = range.days ?: return results
        val cutoff = nowMillis - days * 24L * 60L * 60L * 1000L
        return results.filter { record ->
            val millis = epochMillis(record) ?: return@filter false
            millis >= cutoff && millis <= nowMillis + 24L * 60L * 60L * 1000L
        }
    }

    /** Kronolojik artan trend noktaları (tarihsiz kayıtlar hariç). */
    fun trend(results: List<TestResultRecord>): List<StatsTrendPoint> =
        results.mapNotNull { record ->
            val millis = epochMillis(record) ?: return@mapNotNull null
            StatsTrendPoint(
                epochMillis = millis,
                net = record.netScore,
                accuracyPercent = record.accuracyPercent.takeIf {
                    record.correctCount + record.wrongCount + record.emptyCount > 0
                },
                correctCount = record.correctCount,
                wrongCount = record.wrongCount,
                emptyCount = record.emptyCount,
                subjectName = record.subjectName,
                testTitle = record.testTitle
            )
        }.sortedBy { it.epochMillis }

    /** Ortalama test süresi (saniye). Süresi 0 olan kayıtlar ortalamaya katılmaz. */
    fun averageDurationSeconds(results: List<TestResultRecord>): Double? {
        val durations = results.map { it.durationSeconds }.filter { it > 0 }
        return durations.takeIf { it.isNotEmpty() }?.average()
    }

    /** Soru başına ortalama süre (derecelendirilen + boş sorular üzerinden). */
    fun secondsPerQuestion(results: List<TestResultRecord>): Double? {
        val totalSeconds = results.sumOf { it.durationSeconds.coerceAtLeast(0) }
        val totalQuestions = results.sumOf {
            (it.correctCount + it.wrongCount + it.emptyCount).coerceAtLeast(0)
        }
        if (totalSeconds <= 0 || totalQuestions <= 0) return null
        return totalSeconds.toDouble() / totalQuestions.toDouble()
    }

    /**
     * En düşük doğruluklu konular. [minGradedQuestions] altında kalan konular
     * istatistiksel olarak anlamlı sayılmadığı için listeye alınmaz.
     */
    fun weakestTopics(
        results: List<TestResultRecord>,
        subjectId: String? = null,
        minGradedQuestions: Int = 10,
        limit: Int = 3
    ): List<StatsWeakTopic> {
        val scoped = if (subjectId.isNullOrBlank()) {
            results
        } else {
            results.filter { it.subjectId.equals(subjectId, ignoreCase = true) }
        }
        return scoped
            .filter { it.isSolvedAttempt }
            .groupBy { it.topicId.ifBlank { it.topicName } }
            .mapNotNull { (topicId, attempts) ->
                val first = attempts.firstOrNull() ?: return@mapNotNull null
                val weak = StatsWeakTopic(
                    topicId = topicId,
                    topicName = first.topicName,
                    subjectId = first.subjectId,
                    subjectName = first.subjectName,
                    correctCount = attempts.sumOf { it.correctCount },
                    wrongCount = attempts.sumOf { it.wrongCount },
                    emptyCount = attempts.sumOf { it.emptyCount },
                    ungradedCount = attempts.sumOf { it.ungradedCount }
                )
                weak.takeIf { it.gradedQuestionCount >= minGradedQuestions && it.accuracyPercent != null }
            }
            .sortedWith(
                compareBy<StatsWeakTopic> { it.accuracyPercent ?: Int.MAX_VALUE }
                    .thenByDescending { it.wrongCount }
                    .thenBy { it.topicName.lowercase() }
            )
            .take(limit.coerceAtLeast(0))
    }

    /** Son [days] gündeki (test sayısı, soru sayısı) çifti. */
    fun activityInLastDays(
        results: List<TestResultRecord>,
        days: Int,
        nowMillis: Long
    ): Pair<Int, Int> {
        val recent = inRange(results, StatsRange.ALL, nowMillis).filter { record ->
            val millis = epochMillis(record) ?: return@filter false
            millis >= nowMillis - days * 24L * 60L * 60L * 1000L
        }
        val questions = recent.sumOf {
            it.correctCount + it.wrongCount + it.emptyCount + it.ungradedCount
        }
        return recent.size to questions
    }

    /**
     * Üst üste test çözülen gün sayısı (bugün veya dün içeren seri).
     * Bugün de dün de test yoksa seri 0'dır. (API 24 uyumu için Calendar kullanır.)
     */
    fun currentStreakDays(
        results: List<TestResultRecord>,
        nowMillis: Long
    ): Int {
        fun dayKey(millis: Long): Int {
            val cal = Calendar.getInstance()
            cal.timeInMillis = millis
            return cal.get(Calendar.YEAR) * 400 + cal.get(Calendar.DAY_OF_YEAR)
        }

        val daysWithTests = results.mapNotNull { record ->
            epochMillis(record)?.let { dayKey(it) }
        }.toSet()
        if (daysWithTests.isEmpty()) return 0

        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        var cursorKey = dayKey(nowMillis)
        if (cursorKey !in daysWithTests) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cursorKey = dayKey(cal.timeInMillis)
            if (cursorKey !in daysWithTests) return 0
        }
        var streak = 0
        while (cursorKey in daysWithTests) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cursorKey = dayKey(cal.timeInMillis)
        }
        return streak
    }
}
