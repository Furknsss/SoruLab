package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExamType
import com.example.data.SoruLabCatalog
import com.example.data.StatsInsights
import com.example.data.StatsRange
import com.example.data.StatsTrendPoint
import com.example.data.StatsWeakTopic
import com.example.data.TestResultRecord
import com.example.data.YksQuestion
import com.example.data.YksTopic
import com.example.ui.theme.*
import com.example.viewmodel.AiChatMessage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun IstatistiklerimScreen(
    testResults: List<TestResultRecord>,
    customQuestionsCount: Int,
    onInspectResult: (TestResultRecord) -> Unit,
    onStartTwinTest: (YksTopic) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedExam by remember { mutableStateOf(ExamType.TYT) }
    var selectedRange by remember { mutableStateOf(StatsRange.ALL) }
    var topicSort by remember { mutableStateOf(StatsTopicSort.QUESTION_COUNT) }
    var recentSort by remember { mutableStateOf(StatsRecentSort.NEWEST) }
    var selectedTrendIndex by remember { mutableStateOf<Int?>(null) }
    val nowMillis = remember { System.currentTimeMillis() }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var expandedTopicId by remember(selectedExam, selectedSubjectId) { mutableStateOf<String?>(null) }
    val solvedResults = remember(testResults) { testResults.filter { it.isSolvedAttempt } }
    val examResults = remember(solvedResults, selectedExam) {
        solvedResults.filter { it.examType.equals(selectedExam.name, ignoreCase = true) }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MIN_VALUE }
    }
    val subjects = remember(selectedExam) {
        SoruLabCatalog.allSubjects.filter { it.examType == selectedExam }
    }
    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId } ?: subjects.firstOrNull()
    val rangeResults = remember(examResults, selectedRange, nowMillis) {
        StatsInsights.inRange(examResults, selectedRange, nowMillis)
    }
    val subjectStats = remember(rangeResults, subjects) {
        subjects.map { subject ->
            val attempts = rangeResults.filter { result ->
                result.subjectId == subject.id ||
                    (result.subjectId.isBlank() && result.subjectName.equals(subject.name, ignoreCase = true))
            }
            SubjectRealStat(
                subject = subject,
                solvedTestsCount = attempts.size,
                correctCount = attempts.sumOf { it.correctCount },
                wrongCount = attempts.sumOf { it.wrongCount },
                emptyCount = attempts.sumOf { it.emptyCount },
                ungradedCount = attempts.sumOf { it.ungradedCount }
            )
        }
    }
    val selectedSubjectStat = subjectStats.firstOrNull { it.subject.id == selectedSubject?.id }
    val topicStats = remember(rangeResults, selectedSubject?.id, topicSort) {
        val topicResults = rangeResults.filter { result ->
            selectedSubject != null &&
                (result.subjectId == selectedSubject.id ||
                    (result.subjectId.isBlank() && result.subjectName.equals(selectedSubject.name, ignoreCase = true))) &&
                result.topicName.isNotBlank()
        }
        topicResults
            .groupBy { it.topicId.ifBlank { it.topicName } }
            .map { (topicId, attempts) ->
                TopicRealStat(
                    id = topicId,
                    topicName = attempts.first().topicName,
                    solvedTestsCount = attempts.size,
                    correctCount = attempts.sumOf { it.correctCount },
                    wrongCount = attempts.sumOf { it.wrongCount },
                    emptyCount = attempts.sumOf { it.emptyCount },
                    ungradedCount = attempts.sumOf { it.ungradedCount }
                )
            }
            .let { stats ->
                when (topicSort) {
                    StatsTopicSort.QUESTION_COUNT ->
                        stats.sortedWith(compareByDescending<TopicRealStat> { it.questionCount }.thenBy { it.topicName })
                    StatsTopicSort.LOWEST_ACCURACY ->
                        stats.sortedWith(
                            compareBy<TopicRealStat> { it.accuracyPercent ?: Int.MAX_VALUE }
                                .thenByDescending { it.questionCount }
                        )
                    StatsTopicSort.NAME -> stats.sortedBy { it.topicName.lowercase() }
                }
            }
    }
    val totalCorrect = rangeResults.sumOf { it.correctCount }
    val totalWrong = rangeResults.sumOf { it.wrongCount }
    val totalEmpty = rangeResults.sumOf { it.emptyCount }
    val totalUngraded = rangeResults.sumOf { it.ungradedCount }
    val totalQuestions = totalCorrect + totalWrong + totalEmpty + totalUngraded
    val totalGradedQuestions = totalCorrect + totalWrong + totalEmpty
    val totalNet = (totalCorrect - totalWrong * 0.25)
        .takeIf { totalGradedQuestions > 0 }
    val totalAccuracy = accuracyRatio(totalCorrect, totalWrong, totalEmpty)
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("tr-TR")) }
    val trendPoints = remember(rangeResults) { StatsInsights.trend(rangeResults) }
    val averageDurationSeconds = remember(rangeResults) { StatsInsights.averageDurationSeconds(rangeResults) }
    val secondsPerQuestion = remember(rangeResults) { StatsInsights.secondsPerQuestion(rangeResults) }
    val activityLast7 = remember(examResults, nowMillis) {
        StatsInsights.activityInLastDays(examResults, days = 7, nowMillis = nowMillis)
    }
    val weakestTopics = remember(rangeResults, selectedSubject?.id) {
        StatsInsights.weakestTopics(rangeResults, subjectId = selectedSubject?.id)
    }
    val displayedResults = remember(rangeResults, recentSort) {
        when (recentSort) {
            StatsRecentSort.NEWEST -> rangeResults
            StatsRecentSort.NET_DESC -> rangeResults.sortedByDescending { it.netScore }
            StatsRecentSort.ACCURACY_DESC -> rangeResults.sortedByDescending { it.accuracyPercent }
        }
    }
    val reportText = remember(
        selectedExam, selectedRange, rangeResults.size, totalQuestions, totalNet,
        totalAccuracy, totalCorrect, totalWrong, totalEmpty, weakestTopics
    ) {
        buildString {
            appendLine("SoruLab Performans Raporu")
            appendLine("${selectedExam.name} • Aralık: ${selectedRange.label}")
            appendLine("Test: ${rangeResults.size} • Soru: $totalQuestions")
            appendLine("Net: ${totalNet?.let { String.format(Locale.forLanguageTag("tr-TR"), "%.2f", it) } ?: "—"}")
            appendLine("Doğruluk: %${totalAccuracy}")
            appendLine("Doğru: $totalCorrect • Yanlış: $totalWrong • Boş: $totalEmpty")
            weakestTopics.firstOrNull()?.let { weak ->
                appendLine("Geliştirilmesi gereken konu: ${weak.topicName} (%${weak.accuracyPercent ?: 0} doğruluk)")
            }
        }.trim()
    }
    val shareReport: () -> Unit = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SoruLab Performans Raporum")
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        context.startActivity(Intent.createChooser(intent, "Raporu paylaş"))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SoruLabBackground)
            .testTag("istatistiklerim_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(10.dp, RoundedCornerShape(17.dp), ambientColor = SoruLabCobaltBlue.copy(alpha = 0.18f))
                        .clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(listOf(SoruLabRoyalBlue, SoruLabCobaltBlue))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Insights,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "PERFORMANS MERKEZİ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = SoruLabRoyalBlue
                    )
                    Text(
                        text = "İstatistiklerim",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SoruLabInkBlack
                    )
                    Text(
                        text = "Gelişimini verilerle takip et",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoruLabSlateMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoruLabSurface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("stats_share_report_button")
                ) {
                    IconButton(onClick = shareReport) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Performans raporunu paylaş",
                            tint = SoruLabCobaltBlue
                        )
                    }
                }
            }
        }

        item {
            ExamTypeSelector(
                selectedExam = selectedExam,
                onSelect = { exam ->
                    selectedExam = exam
                    selectedSubjectId = null
                    selectedTrendIndex = null
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsRange.entries.forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = {
                            selectedRange = range
                            selectedTrendIndex = null
                            expandedTopicId = null
                        },
                        label = { Text(range.label) },
                        modifier = Modifier.testTag("stats_range_${range.name}")
                    )
                }
            }
        }

        item {
            StatsOverviewCard(
                exam = selectedExam,
                testCount = rangeResults.size,
                questionCount = totalQuestions,
                accuracy = totalAccuracy.takeIf { totalGradedQuestions > 0 },
                correct = totalCorrect,
                wrong = totalWrong,
                empty = totalEmpty,
                ungraded = totalUngraded,
                net = totalNet,
                questionPoolCount = customQuestionsCount,
                averageDurationSeconds = averageDurationSeconds,
                secondsPerQuestion = secondsPerQuestion,
                activityTests = activityLast7.first,
                activityQuestions = activityLast7.second
            )
        }

        if (totalUngraded > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_ungraded_warning")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "$totalUngraded sorunun cevap anahtarı doğrulanmadı; bu sorular net ve doğruluk hesabına dahil edilmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF92400E)
                        )
                    }
                }
            }
        }

        item {
            StatsTrendCard(
                points = trendPoints,
                selectedIndex = selectedTrendIndex,
                onSelectPoint = { selectedTrendIndex = it },
                dateFormat = dateFormat
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Ders Başarıları",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SoruLabInkBlack
                        )
                        Text(
                            text = "Ders seçerek konu analizini aç",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoruLabSlateMuted
                        )
                    }
                    Text(
                        text = "${subjects.size} DERS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SoruLabRoyalBlue
                    )
                }
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    subjectStats.forEach { stat ->
                        SubjectPerformanceCard(
                            stat = stat,
                            selected = stat.subject.id == selectedSubject?.id,
                            onClick = { selectedSubjectId = stat.subject.id }
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedSubject?.name ?: "Konu Analizi",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = SoruLabInkBlack
                        )
                        Text(
                            text = "${selectedSubjectStat?.solvedTestsCount ?: 0} test • ${selectedSubjectStat?.questionCount ?: 0} soru",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoruLabSlateMuted
                        )
                    }
                    Text(
                        text = selectedSubjectStat?.accuracyPercent?.let { "%$it" } ?: "—",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = SoruLabCobaltBlue
                    )
                }

                if (selectedSubjectStat != null && selectedSubjectStat.solvedTestsCount > 0) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SoruLabSurface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SoruLabBorderLight, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryValue("Doğru", "${selectedSubjectStat.correctCount}", SoruLabEmerald)
                            SummaryValue("Yanlış", "${selectedSubjectStat.wrongCount}", SoruLabCoralRed)
                            SummaryValue("Boş", "${selectedSubjectStat.emptyCount}", SoruLabSlateMuted)
                            SummaryValue(
                                "Net",
                                if (selectedSubjectStat.correctCount + selectedSubjectStat.wrongCount + selectedSubjectStat.emptyCount > 0) {
                                    String.format(Locale.forLanguageTag("tr-TR"), "%.2f", selectedSubjectStat.net)
                                } else {
                                    "—"
                                },
                                SoruLabCobaltBlue
                            )
                        }
                    }
                }

                Text(
                    text = "Konu Başarıları",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SoruLabInkBlack
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatsTopicSort.entries.forEach { sort ->
                        FilterChip(
                            selected = topicSort == sort,
                            onClick = { topicSort = sort },
                            label = { Text(sort.label) },
                            modifier = Modifier.testTag("stats_topic_sort_${sort.name}")
                        )
                    }
                }
                if (topicStats.isEmpty()) {
                    EmptyStatsMessage("Bu derste henüz tamamlanmış test bulunmuyor.")
                } else {
                    topicStats.forEach { stat ->
                        TopicAccordionCard(
                            stat = stat,
                            expanded = expandedTopicId == stat.id,
                            onClick = {
                                expandedTopicId = if (expandedTopicId == stat.id) null else stat.id
                            }
                        )
                    }
                }
            }
        }

        if (weakestTopics.isNotEmpty()) {
            item {
                StatsWeakestTopicsCard(
                    weakTopics = weakestTopics,
                    subjectName = selectedSubject?.name.orEmpty(),
                    onStartTwinTest = onStartTwinTest
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Son Testler",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = SoruLabInkBlack
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatsRecentSort.entries.forEach { sort ->
                        FilterChip(
                            selected = recentSort == sort,
                            onClick = { recentSort = sort },
                            label = { Text(sort.label) },
                            modifier = Modifier.testTag("stats_recent_sort_${sort.name}")
                        )
                    }
                }
            }
        }

        if (displayedResults.isEmpty()) {
            item {
                EmptyStatsMessage(
                    if (examResults.isEmpty()) {
                        "${selectedExam.name} için henüz tamamlanmış test yok."
                    } else {
                        "Seçili zaman aralığında tamamlanmış test bulunmuyor. Aralığı genişletmeyi deneyin."
                    }
                )
            }
        } else {
            items(displayedResults, key = { "stats_result_card_${it.id}" }) { res ->
                val dateStr = res.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Tarih bilgisi yok"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectResult(res) }
                        .testTag("stats_result_card_${res.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SoruLabSurface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SoruLabBorderLight, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(SoruLabSkyTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = SoruLabRoyalBlue,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${res.examType} • ${res.subjectName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SoruLabCobaltBlue
                            )
                            Text(
                                text = res.testTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SoruLabInkBlack
                            )
                            Text(
                                text = "$dateStr\n${res.correctCount} doğru  •  ${res.wrongCount} yanlış  •  ${String.format(Locale.forLanguageTag("tr-TR"), "%.2f", res.netScore)} net",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoruLabSlateMuted,
                                maxLines = 2
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Sonucu incele",
                            tint = SoruLabSlateMuted
                        )
                    }
                }
            }
        }
    }
}

private enum class StatsTopicSort(val label: String) {
    QUESTION_COUNT("Soru Sayısı"),
    LOWEST_ACCURACY("Düşük Doğruluk"),
    NAME("İsim")
}

private enum class StatsRecentSort(val label: String) {
    NEWEST("Tarih"),
    NET_DESC("Net"),
    ACCURACY_DESC("Doğruluk")
}

private data class SubjectRealStat(
    val subject: com.example.data.YksSubject,
    val solvedTestsCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val ungradedCount: Int
) {
    val questionCount: Int
        get() = correctCount + wrongCount + emptyCount + ungradedCount

    val net: Double
        get() = correctCount - wrongCount * 0.25

    val accuracyPercent: Int?
        get() = accuracyRatio(correctCount, wrongCount, emptyCount)
            .takeIf { correctCount + wrongCount + emptyCount > 0 }
}

private data class TopicRealStat(
    val id: String,
    val topicName: String,
    val solvedTestsCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val ungradedCount: Int
) {
    val questionCount: Int
        get() = correctCount + wrongCount + emptyCount + ungradedCount

    val gradedQuestionCount: Int
        get() = correctCount + wrongCount + emptyCount

    val net: Double
        get() = correctCount - wrongCount * 0.25

    val accuracyPercent: Int?
        get() = accuracyRatio(correctCount, wrongCount, emptyCount).takeIf { gradedQuestionCount > 0 }
}

private fun accuracyRatio(correct: Int, wrong: Int, empty: Int): Int {
    val total = correct + wrong + empty
    return if (total == 0) 0 else ((correct.toFloat() / total) * 100).toInt().coerceIn(0, 100)
}

@Composable
private fun StatsOverviewCard(
    exam: ExamType,
    testCount: Int,
    questionCount: Int,
    accuracy: Int?,
    correct: Int,
    wrong: Int,
    empty: Int,
    ungraded: Int,
    net: Double?,
    questionPoolCount: Int,
    averageDurationSeconds: Double? = null,
    secondsPerQuestion: Double? = null,
    activityTests: Int = 0,
    activityQuestions: Int = 0
) {
    val shape = RoundedCornerShape(24.dp)
    val animatedNet by animateFloatAsState(
        targetValue = (net ?: 0.0).toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "stats_overview_net"
    )
    val animatedAccuracy by animateFloatAsState(
        targetValue = (accuracy ?: 0) / 100f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "stats_overview_accuracy"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = SoruLabRoyalBlue.copy(alpha = 0.18f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF101B3C), Color(0xFF1D4ED8))))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 58.dp, y = (-72).dp)
                .size(190.dp)
                .background(Color.White.copy(alpha = 0.055f), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 26.dp, y = 52.dp)
                .size(112.dp)
                .background(Color.White.copy(alpha = 0.045f), CircleShape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoGraph,
                            contentDescription = null,
                            tint = Color(0xFFBFDBFE),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${exam.name} • GENEL PERFORMANS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = Color(0xFFBFDBFE)
                        )
                    }
                    Text(
                        text = net?.let { String.format(Locale.forLanguageTag("tr-TR"), "%.2f", animatedNet) } ?: "—",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "NET PUAN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = "$testCount test  •  $questionCount soru",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { animatedAccuracy },
                        modifier = Modifier.fillMaxSize(),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        strokeWidth = 6.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = accuracy?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "doğruluk",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
            StatsDistributionBar(
                correct = correct,
                wrong = wrong,
                empty = empty,
                ungraded = ungraded,
                dark = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryValue("Doğru", "$correct", Color(0xFF6EE7B7), modifier = Modifier.weight(1f), inverse = true)
                SummaryValue("Yanlış", "$wrong", Color(0xFFFCA5A5), modifier = Modifier.weight(1f), inverse = true)
                SummaryValue("Boş", "$empty", Color.White, modifier = Modifier.weight(1f), inverse = true)
                SummaryValue("Bekleyen", "$ungraded", Color(0xFFFDE68A), modifier = Modifier.weight(1f), inverse = true)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Soru havuzunda $questionPoolCount soru",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Ort. ${formatStatsDuration(averageDurationSeconds)}" +
                        secondsPerQuestion?.let { " • Soru başı ${formatStatsDuration(it)}" }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
            Text(
                text = "Son 7 gün: $activityTests test • $activityQuestions soru",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFBFDBFE)
            )
        }
    }
}

@Composable
private fun ExamTypeSelector(selectedExam: ExamType, onSelect: (ExamType) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = SoruLabSurface,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, SoruLabBorderLight.copy(alpha = 0.8f), RoundedCornerShape(17.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ExamType.values().forEach { exam ->
                val selected = exam == selectedExam
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(listOf(SoruLabRoyalBlue, SoruLabCobaltBlue))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelect(exam) }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                    }
                    Text(
                        text = exam.name,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) Color.White else SoruLabSlateMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectPerformanceCard(
    stat: SubjectRealStat,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(stat.subject.accentColorHex)
    val animatedAccuracy by animateFloatAsState(
        targetValue = (stat.accuracyPercent ?: 0) / 100f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "subject_accuracy_${stat.subject.id}"
    )
    Card(
        modifier = Modifier
            .width(138.dp)
            .clickable(onClick = onClick)
            .testTag("stats_subject_${stat.subject.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.07f) else SoruLabSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accent.copy(alpha = 0.72f) else SoruLabBorderLight,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = stat.subject.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SoruLabInkBlack,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.size(50.dp),
                        color = accent.copy(alpha = 0.13f),
                        strokeWidth = 5.dp
                    )
                    CircularProgressIndicator(
                        progress = { animatedAccuracy },
                        modifier = Modifier.size(50.dp),
                        color = if (stat.accuracyPercent != null) accent else SoruLabBorderLight,
                        strokeWidth = 5.dp
                    )
                    Text(
                        text = stat.accuracyPercent?.let { "$it%" } ?: "—",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = SoruLabInkBlack
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${stat.solvedTestsCount}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SoruLabInkBlack
                    )
                    Text(
                        text = "tamamlanan test",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = SoruLabSlateMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryValue(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    inverse: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (inverse) Color.White.copy(alpha = 0.72f) else SoruLabSlateMuted
        )
    }
}

@Composable
private fun EmptyStatsMessage(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SoruLabSurface
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = SoruLabSlateMuted,
            modifier = Modifier
                .border(1.dp, SoruLabBorderLight, RoundedCornerShape(14.dp))
                .padding(16.dp)
        )
    }
}

@Composable
private fun TopicAccordionCard(
    stat: TopicRealStat,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (stat.accuracyPercent ?: 0) / 100f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "topic_accuracy_${stat.id}"
    )
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SoruLabSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SoruLabBorderLight, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stat.topicName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SoruLabInkBlack
                    )
                    Text(
                        text = "${stat.solvedTestsCount} test • ${stat.questionCount} soru",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoruLabSlateMuted
                    )
                }
                Text(
                    text = stat.accuracyPercent?.let { "%$it" } ?: "—",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SoruLabCobaltBlue
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Konuyu daralt" else "Konu ayrıntısını aç",
                    tint = SoruLabSlateMuted,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = SoruLabCobaltBlue,
                trackColor = SoruLabSurfaceVariant
            )
            AnimatedVisibility(visible = expanded) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = SoruLabBorderLight)
                    Spacer(modifier = Modifier.height(10.dp))
                    StatsDistributionBar(
                        correct = stat.correctCount,
                        wrong = stat.wrongCount,
                        empty = stat.emptyCount,
                        ungraded = stat.ungradedCount
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SummaryValue("Doğru", "${stat.correctCount}", SoruLabEmerald)
                        SummaryValue("Yanlış", "${stat.wrongCount}", SoruLabCoralRed)
                        SummaryValue("Boş", "${stat.emptyCount}", SoruLabSlateMuted)
                        SummaryValue(
                            "Net",
                            if (stat.gradedQuestionCount > 0) {
                                String.format(Locale.forLanguageTag("tr-TR"), "%.2f", stat.net)
                            } else {
                                "—"
                            },
                            SoruLabCobaltBlue
                        )
                    }
                }
            }
        }
    }
}

private fun formatStatsDuration(seconds: Double?): String {
    if (seconds == null || !seconds.isFinite() || seconds <= 0) return "—"
    val total = (seconds + 0.5).toInt()
    val minutes = total / 60
    val secs = total % 60
    return when {
        minutes == 0 -> "$secs sn"
        secs == 0 -> "$minutes dk"
        else -> "$minutes dk $secs sn"
    }
}

@Composable
private fun StatsDistributionBar(
    correct: Int,
    wrong: Int,
    empty: Int,
    ungraded: Int,
    dark: Boolean = false
) {
    val total = correct + wrong + empty + ungraded
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(if (dark) Color.White.copy(alpha = 0.18f) else SoruLabSurfaceVariant)
    ) {
        if (total > 0) {
            Row(modifier = Modifier.fillMaxSize()) {
                val segments = listOf(
                    correct to Color(0xFF10B981),
                    wrong to Color(0xFFEF4444),
                    empty to Color(0xFF94A3B8),
                    ungraded to Color(0xFFF59E0B)
                )
                segments.forEach { (value, color) ->
                    if (value > 0) {
                        Box(
                            modifier = Modifier
                                .weight(value.toFloat())
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTrendCard(
    points: List<StatsTrendPoint>,
    selectedIndex: Int?,
    onSelectPoint: (Int) -> Unit,
    dateFormat: java.text.SimpleDateFormat
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SoruLabSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SoruLabBorderLight, RoundedCornerShape(20.dp))
            .testTag("stats_trend_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Gelişim Trendi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SoruLabInkBlack
                    )
                    Text(
                        text = "Net çizgisi ve doğruluk alanı",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoruLabSlateMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .size(14.dp, 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(SoruLabCobaltBlue)
                    )
                    Text("Net", style = MaterialTheme.typography.labelSmall, color = SoruLabSlateMuted)
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        Modifier
                            .size(14.dp, 10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFBAE6FD))
                    )
                    Text("Doğruluk", style = MaterialTheme.typography.labelSmall, color = SoruLabSlateMuted)
                }
            }

            if (points.size < 2) {
                EmptyStatsMessage("Trend grafiği için en az 2 tamamlanmış test gerekli. Bir test çözdüğünüzde grafik oluşacak.")
            } else {
                val effectiveSelected = (selectedIndex ?: points.lastIndex).coerceIn(0, points.lastIndex)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .testTag("stats_trend_canvas")
                        .pointerInput(points.size) {
                            detectTapGestures { offset ->
                                val pad = 14.dp.toPx()
                                val usable = (size.width - pad * 2).coerceAtLeast(1f)
                                val ratio = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                                val index = (ratio * (points.size - 1)).roundToInt()
                                onSelectPoint(index.coerceIn(0, points.lastIndex))
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val padX = 14.dp.toPx()
                    val top = 14.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val chartH = (h - top - bottomPad).coerceAtLeast(1f)
                    fun xFor(index: Int): Float =
                        if (points.size == 1) w / 2f else padX + (w - padX * 2) * index / (points.size - 1)

                    var lo = minOf(0.0, points.minOf { it.net })
                    var hi = maxOf(0.0, points.maxOf { it.net })
                    if (hi - lo < 1.0) {
                        hi += 1.0
                        lo -= 1.0
                    }
                    val span = (hi - lo).toFloat()
                    val loF = (lo - span * 0.12).toFloat()
                    val hiF = (hi + span * 0.12).toFloat()
                    fun yForNet(value: Double): Float =
                        top + chartH * (1f - ((value - loF) / (hiF - loF)).toFloat().coerceIn(0f, 1f))
                    fun yForAccuracy(value: Int?): Float =
                        top + chartH * (1f - ((value ?: 0) / 100f).coerceIn(0f, 1f))

                    for (i in 0..3) {
                        val y = top + chartH * i / 3f
                        drawLine(
                            color = SoruLabBorderLight.copy(alpha = 0.55f),
                            start = Offset(padX, y),
                            end = Offset(w - padX, y),
                            strokeWidth = 1f
                        )
                    }
                    if (loF < 0f && hiF > 0f) {
                        val zeroY = yForNet(0.0)
                        drawLine(
                            color = Color(0xFFEF4444).copy(alpha = 0.45f),
                            start = Offset(padX, zeroY),
                            end = Offset(w - padX, zeroY),
                            strokeWidth = 1.5f
                        )
                    }

                    val baseY = top + chartH
                    val areaPath = Path().apply {
                        moveTo(xFor(0), yForAccuracy(points[0].accuracyPercent))
                        for (i in 1 until points.size) {
                            lineTo(xFor(i), yForAccuracy(points[i].accuracyPercent))
                        }
                        lineTo(xFor(points.lastIndex), baseY)
                        lineTo(xFor(0), baseY)
                        close()
                    }
                    drawPath(areaPath, Color(0xFFBAE6FD).copy(alpha = 0.55f))

                    val accPath = Path().apply {
                        moveTo(xFor(0), yForAccuracy(points[0].accuracyPercent))
                        for (i in 1 until points.size) {
                            lineTo(xFor(i), yForAccuracy(points[i].accuracyPercent))
                        }
                    }
                    drawPath(accPath, Color(0xFF0284C7), style = Stroke(width = 2f))

                    val netPath = Path().apply {
                        moveTo(xFor(0), yForNet(points[0].net))
                        for (i in 1 until points.size) {
                            lineTo(xFor(i), yForNet(points[i].net))
                        }
                    }
                    drawPath(netPath, SoruLabCobaltBlue, style = Stroke(width = 3f))

                    points.forEachIndexed { index, point ->
                        val center = Offset(xFor(index), yForNet(point.net))
                        val isSelected = index == effectiveSelected
                        if (isSelected) {
                            drawCircle(
                                color = SoruLabCobaltBlue.copy(alpha = 0.22f),
                                radius = 13.dp.toPx(),
                                center = center
                            )
                        }
                        drawCircle(
                            color = Color.White,
                            radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = SoruLabCobaltBlue,
                            radius = if (isSelected) 4.dp.toPx() else 3.dp.toPx(),
                            center = center
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dateFormat.format(Date(points.first().epochMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = SoruLabSlateMuted
                    )
                    Text(
                        text = dateFormat.format(Date(points.last().epochMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = SoruLabSlateMuted
                    )
                }

                val selected = points[effectiveSelected]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoruLabSkyTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${dateFormat.format(Date(selected.epochMillis))} • ${selected.subjectName}" +
                            "\nNet ${String.format(Locale.forLanguageTag("tr-TR"), "%.2f", selected.net)}" +
                            " • %${selected.accuracyPercent ?: 0} doğruluk" +
                            " • ${selected.correctCount}D ${selected.wrongCount}Y ${selected.emptyCount}B",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SoruLabInkBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsWeakestTopicsCard(
    weakTopics: List<StatsWeakTopic>,
    subjectName: String,
    onStartTwinTest: (YksTopic) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SoruLabSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SoruLabBorderLight, RoundedCornerShape(20.dp))
            .testTag("stats_weakest_topics_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Geliştirilmesi Gereken Konular",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SoruLabInkBlack
                    )
                    if (subjectName.isNotBlank()) {
                        Text(
                            text = subjectName,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoruLabSlateMuted
                        )
                    }
                }
            }
            weakTopics.forEach { weak ->
                val accuracy = weak.accuracyPercent ?: 0
                val accuracyColor = when {
                    accuracy < 50 -> Color(0xFFDC2626)
                    accuracy < 70 -> Color(0xFFD97706)
                    else -> Color(0xFF059669)
                }
                val catalogTopic = SoruLabCatalog.resolveTopicFast(weak.topicId, weak.topicName)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SoruLabBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(accuracyColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "%$accuracy",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = accuracyColor
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = weak.topicName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = SoruLabInkBlack,
                                maxLines = 1
                            )
                            Text(
                                text = "${weak.correctCount}D • ${weak.wrongCount}Y • ${weak.emptyCount}B • " +
                                    "Net ${String.format(Locale.forLanguageTag("tr-TR"), "%.2f", weak.net)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoruLabSlateMuted
                            )
                        }
                        Button(
                            onClick = { catalogTopic?.let(onStartTwinTest) },
                            enabled = catalogTopic != null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SoruLabCobaltBlue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("stats_start_twin_${weak.topicId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("İkiz Test", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated Floating Assistant Chat Window ("SoruLab AI Asistan")
 * Opens with a dynamic spring pop-up & slide animation when clicking the AI button.
 */
@Composable
fun SoruLabAiAssistantDialog(
    visible: Boolean = true,
    focusedQuestion: YksQuestion?,
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onAskQuestionSolution: (YksQuestion, String) -> Unit,
    onSendFreeMessage: (String) -> Unit,
    onClearHistory: () -> Unit = {}
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Trigger entry animation smoothly on mount. On hide, keep the content
    // composed briefly so AnimatedVisibility's exit transition can finish
    // before the early return below removes it.
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            animateIn = true
        } else {
            delay(400L)
            animateIn = false
        }
    }

    LaunchedEffect(focusedQuestion, visible) {
        if (visible && focusedQuestion != null) {
            onAskQuestionSolution(focusedQuestion, "")
        }
    }

    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            delay(60L)
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val backdropAlpha by animateFloatAsState(
        targetValue = if (animateIn && visible) 0.48f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ai_chat_backdrop_alpha"
    )

    if (!visible && !animateIn) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(horizontal = 14.dp, vertical = 18.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = animateIn && visible,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight / 2 },
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = 320f
                )
            ) + scaleIn(
                initialScale = 0.86f,
                transformOrigin = TransformOrigin(0.85f, 0.95f),
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = 320f
                )
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight / 2 }
            ) + scaleOut(targetScale = 0.88f) + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.84f)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click inside chat window */ }
                    .testTag("ai_assistant_dialog"),
                color = SoruLabSurface,
                shadowElevation = 24.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Animated Assistant Window Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF0B132B),
                                        Color(0xFF1B3A9E),
                                        Color(0xFF2563EB)
                                    )
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "SoruLab AI Asistan",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 17.sp
                                            ),
                                            color = Color.White
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4ADE80))
                                        )
                                    }
                                    Text(
                                        text = if (focusedQuestion != null) {
                                            "${focusedQuestion.topicHeader} • Soru ${focusedQuestion.number} İnceleniyor"
                                        } else {
                                            "Canlı YKS Soru Çözüm & Akademik Sohbet Penceresi"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onClearHistory,
                                    modifier = Modifier.testTag("clear_ai_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = "Sohbeti Temizle",
                                        tint = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("close_ai_dialog_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Kapat",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Horizontal Scrollable Quick Assistant Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                if (focusedQuestion != null) {
                                    onAskQuestionSolution(focusedQuestion, "Bu soruyu en hızlı ÖSYM kısayoluyla nasıl çözerim?")
                                } else {
                                    onSendFreeMessage("TYT Matematik temel kavramlar ve tek-çift sayı sorularında en pratik ÖSYM kısayolları nelerdir?")
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = SoruLabCobaltBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("ÖSYM Kısayolu") }
                        )
                        AssistChip(
                            onClick = {
                                if (focusedQuestion != null) {
                                    onAskQuestionSolution(focusedQuestion, "Öncülleri tek tek inceleyip neden doğru veya yanlış olduğunu açıklar mısın?")
                                } else {
                                    onSendFreeMessage("AYT Fonksiyonlar ve Polinomlar konularında sınavda en çok çıkan soru kalıpları hangileridir?")
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Checklist,
                                    contentDescription = null,
                                    tint = SoruLabViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Adım Adım Öncül Analizi") }
                        )
                        AssistChip(
                            onClick = {
                                onSendFreeMessage("Bugün 3 saatlik verimli bir TYT-AYT soru çözüm rutini nasıl planlamalıyım?")
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = SoruLabEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Çalışma Planı Öner") }
                        )
                    }

                    HorizontalDivider(color = SoruLabBorderLight)

                    // Chat Conversation List
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFFF3F6FB))
                            .padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (!msg.isUser) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(SoruLabRoyalBlue, SoruLabCobaltBlue)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Surface(
                                    color = if (msg.isUser) SoruLabCobaltBlue else Color.White,
                                    shape = RoundedCornerShape(
                                        topStart = 20.dp,
                                        topEnd = 20.dp,
                                        bottomStart = if (msg.isUser) 20.dp else 4.dp,
                                        bottomEnd = if (msg.isUser) 4.dp else 20.dp
                                    ),
                                    shadowElevation = if (msg.isUser) 3.dp else 2.dp,
                                    modifier = Modifier
                                        .widthIn(max = 340.dp)
                                        .border(
                                            width = if (msg.isUser) 0.dp else 1.dp,
                                            color = if (msg.isUser) Color.Transparent else SoruLabBorderLight,
                                            shape = RoundedCornerShape(
                                                topStart = 20.dp,
                                                topEnd = 20.dp,
                                                bottomStart = if (msg.isUser) 20.dp else 4.dp,
                                                bottomEnd = if (msg.isUser) 4.dp else 20.dp
                                            )
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                        if (msg.attachedQuestionTitle != null) {
                                            Surface(
                                                color = if (msg.isUser) {
                                                    Color.White.copy(alpha = 0.2f)
                                                } else {
                                                    SoruLabSkyTint
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = msg.attachedQuestionTitle,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (msg.isUser) Color.White else SoruLabRoyalBlue,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                lineHeight = 20.sp
                                            ),
                                            color = if (msg.isUser) Color.White else SoruLabInkBlack
                                        )
                                    }
                                }
                            }
                        }

                        if (isLoading) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .border(1.dp, SoruLabBorderLight, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = SoruLabCobaltBlue,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "SoruLab AI yanıt yazıyor...",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = SoruLabCobaltBlue
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Chat Input Bar
                    Surface(
                        color = Color.White,
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        "SoruLab AI'ya sorunuzu yazın...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoruLabSlateMuted
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_chat_input"),
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 3
                            )
                            FloatingActionButton(
                                onClick = {
                                    if (inputText.isNotBlank() && !isLoading) {
                                        onSendFreeMessage(inputText)
                                        inputText = ""
                                    }
                                },
                                containerColor = SoruLabCobaltBlue,
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ai_chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Gönder",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
