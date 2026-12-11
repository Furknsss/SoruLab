package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.theme.*
import com.example.util.StudioImageAndPdfEngine
import com.example.viewmodel.MainNavTab
import com.example.viewmodel.PoolAvailabilityCheck
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun FloatingCircularBottomNav(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val borderPaintColor = Color(0xFFE2E8F0)
                    onDrawBehind {
                        drawLine(
                            color = borderPaintColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainNavTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val tabTitle = when (tab) {
                        MainNavTab.ANA_SAYFA -> "Ana Sayfa"
                        MainNavTab.SORU_PRATIGI -> "Pratik"
                        MainNavTab.DENEMELER -> "Denemeler"
                        MainNavTab.ISTATISTIKLERIM -> "İstatistik"
                    }
                    val activeScale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
                        label = "nav_tab_scale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer {
                                        scaleX = activeScale
                                        scaleY = activeScale
                                    }
                                    .clip(CircleShape)
                                    .background(Color(0xFF2563EB))
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = CircleShape,
                                        ambientColor = Color(0xFF2563EB).copy(alpha = 0.35f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                BottomNavTabIcon(tab = tab, isSelected = true)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = Color(0xFF2563EB),
                                maxLines = 1
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BottomNavTabIcon(tab = tab, isSelected = false)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = Color(0xFF94A3B8),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavTabIcon(
    tab: MainNavTab,
    isSelected: Boolean
) {
    val tint = if (isSelected) Color.White else Color(0xFF94A3B8)
    Canvas(
        modifier = Modifier.size(if (isSelected) 22.dp else 24.dp)
    ) {
        val w = size.width
        val h = size.height
        val strokeWidth = 2.dp.toPx()

        when (tab) {
            MainNavTab.ANA_SAYFA -> {
                val housePath = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.90f, h * 0.44f)
                    lineTo(w * 0.82f, h * 0.88f)
                    lineTo(w * 0.18f, h * 0.88f)
                    lineTo(w * 0.10f, h * 0.44f)
                    close()
                }
                if (isSelected) {
                    drawPath(path = housePath, color = tint)
                    drawRoundRect(
                        color = Color(0xFF2563EB),
                        topLeft = Offset(w * 0.40f, h * 0.54f),
                        size = Size(w * 0.20f, h * 0.34f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                } else {
                    drawPath(
                        path = housePath,
                        color = tint,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.40f, h * 0.54f),
                        size = Size(w * 0.20f, h * 0.34f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        style = Stroke(width = strokeWidth * 0.8f)
                    )
                }
            }

            MainNavTab.SORU_PRATIGI -> {
                val handlePath = Path().apply {
                    moveTo(w * 0.36f, h * 0.22f)
                    cubicTo(w * 0.36f, h * 0.10f, w * 0.64f, h * 0.10f, w * 0.64f, h * 0.22f)
                }
                drawPath(
                    path = handlePath,
                    color = tint,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.64f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = if (isSelected) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = strokeWidth)
                )
                if (isSelected) {
                    drawLine(
                        color = Color(0xFF2563EB),
                        start = Offset(w * 0.14f, h * 0.48f),
                        end = Offset(w * 0.86f, h * 0.48f),
                        strokeWidth = strokeWidth
                    )
                    drawRoundRect(
                        color = Color(0xFF2563EB),
                        topLeft = Offset(w * 0.42f, h * 0.42f),
                        size = Size(w * 0.16f, h * 0.14f),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                } else {
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.14f, h * 0.48f),
                        end = Offset(w * 0.86f, h * 0.48f),
                        strokeWidth = strokeWidth * 0.8f
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.42f, h * 0.42f),
                        size = Size(w * 0.16f, h * 0.14f),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                        style = Stroke(width = strokeWidth * 0.8f)
                    )
                }
            }

            MainNavTab.DENEMELER -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.36f, h * 0.10f),
                    size = Size(w * 0.28f, h * 0.14f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = if (isSelected) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = strokeWidth)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.72f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = if (isSelected) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = strokeWidth)
                )
                val lineTint = if (isSelected) Color(0xFF2563EB) else tint
                drawLine(
                    color = lineTint,
                    start = Offset(w * 0.32f, h * 0.42f),
                    end = Offset(w * 0.68f, h * 0.42f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = lineTint,
                    start = Offset(w * 0.32f, h * 0.58f),
                    end = Offset(w * 0.68f, h * 0.58f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = lineTint,
                    start = Offset(w * 0.32f, h * 0.72f),
                    end = Offset(w * 0.52f, h * 0.72f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }

            MainNavTab.ISTATISTIKLERIM -> {
                if (isSelected) {
                    drawArc(
                        color = tint,
                        startAngle = 15f,
                        sweepAngle = 250f,
                        useCenter = true,
                        topLeft = Offset(w * 0.12f, h * 0.14f),
                        size = Size(w * 0.76f, h * 0.76f)
                    )
                    drawArc(
                        color = tint,
                        startAngle = -80f,
                        sweepAngle = 75f,
                        useCenter = true,
                        topLeft = Offset(w * 0.20f, h * 0.08f),
                        size = Size(w * 0.76f, h * 0.76f)
                    )
                } else {
                    drawArc(
                        color = tint,
                        startAngle = 20f,
                        sweepAngle = 245f,
                        useCenter = false,
                        topLeft = Offset(w * 0.12f, h * 0.14f),
                        size = Size(w * 0.76f, h * 0.76f),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = tint,
                        startAngle = -75f,
                        sweepAngle = 70f,
                        useCenter = true,
                        topLeft = Offset(w * 0.22f, h * 0.08f),
                        size = Size(w * 0.72f, h * 0.72f),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnaSayfaScreen(
    userName: String,
    userEmail: String = "",
    allTestResults: List<TestResultRecord> = emptyList(),
    recentResult: TestResultRecord?,
    totalSolvedTests: Int,
    customQuestionsCount: Int,
    onInspectRecentResult: (TestResultRecord) -> Unit,
    onStartDefaultTest: () -> Unit,
    onNavigateTab: (MainNavTab) -> Unit,
    onOpenPdfCropper: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onSignOut: () -> Unit,
    onResetAllUserData: () -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("tr-TR")) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var initialProfileTab by remember { mutableIntStateOf(0) }

    val totalCorrectCount = remember(allTestResults) {
        allTestResults.sumOf { it.correctCount }
    }
    val totalSolvedQuestions = remember(allTestResults) {
        allTestResults.sumOf { it.correctCount + it.wrongCount + it.emptyCount + it.ungradedCount }
    }

    val nowMillis = remember { System.currentTimeMillis() }
    val streakDays = remember(allTestResults, nowMillis) {
        StatsInsights.currentStreakDays(allTestResults, nowMillis)
    }
    val overallAccuracyPercent = remember(allTestResults) {
        val graded = allTestResults.sumOf { it.correctCount + it.wrongCount + it.emptyCount }
        if (graded > 0) {
            ((allTestResults.sumOf { it.correctCount }.toFloat() / graded.toFloat()) * 100f)
                .roundToInt().coerceIn(0, 100)
        } else {
            null
        }
    }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            in 18..22 -> "İyi akşamlar"
            else -> "İyi geceler"
        }
    }
    val heroSubtitle = when {
        totalSolvedTests == 0 -> "İlk testini çözerek serini başlat"
        streakDays >= 7 -> "$streakDays gündür durmuyorsun — müthiş bir istikrar!"
        streakDays > 1 -> "$streakDays günlük serin var, ritmi bozma!"
        streakDays == 1 -> "Serin başladı, bugün de devam ettir!"
        else -> "Bugün küçük bir testle serini başlat"
    }

    val initials = remember(userName) {
        val parts = userName.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> "KE"
        }
    }

    val firstName = remember(userName) {
        userName.trim().split(" ").firstOrNull()?.takeIf { it.isNotBlank() } ?: "Ken"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF1F5FB), Color(0xFFF8FAFD))
                )
            )
            .testTag("ana_sayfa_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Header Bar: Left Brand Identity + Right User Chip with Initials & Online Status
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8))
                                )
                            )
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(13.dp),
                                ambientColor = Color(0xFF2563EB).copy(alpha = 0.35f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = "SoruLab",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SoruLab",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                ),
                                color = Color(0xFF0F172A)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFEFF6FF),
                                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                            ) {
                                Text(
                                    text = "YKS 2026",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFF2563EB),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "AKILLI HAZIRLIK SİSTEMİ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color(0xFF64748B)
                        )
                    }
                }

                // Right Profile Chip Button (Matches Google Stitch Spec)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            initialProfileTab = 0
                            showProfileSheet = true
                        }
                        .testTag("profile_header_button"),
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = firstName,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Soru Havuzu",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color(0xFF64748B)
                            )
                        }

                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    ),
                                    color = Color.White
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // 2. Premium Midnight Blue Hero Card (Google Stitch Spec)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1528))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0B1528),
                                    Color(0xFF132A55),
                                    Color(0xFF183870)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
                        .drawWithCache {
                            val ringColor = Color(0xFF38BDF8).copy(alpha = 0.06f)
                            val accentGlow = Color(0xFF2563EB).copy(alpha = 0.15f)
                            onDrawBehind {
                                drawCircle(
                                    color = accentGlow,
                                    radius = size.width * 0.40f,
                                    center = Offset(size.width * 0.90f, size.height * 0.20f)
                                )
                                drawCircle(
                                    color = ringColor,
                                    radius = size.width * 0.28f,
                                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "HEDEF: İLK 5.000",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFF38BDF8)
                            )

                            Surface(
                                onClick = { onNavigateTab(MainNavTab.SORU_PRATIGI) },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "★",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (streakDays > 0) "$streakDays Gün Seri" else "Seriyi Başlat",
                                        color = Color(0xFFFDE68A),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$greeting, $firstName 👋",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = heroSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            HomeAccuracyRing(accuracyPercent = overallAccuracyPercent)
                        }

                        // Translucent Real Live Metrics Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0A162B).copy(alpha = 0.65f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                .padding(vertical = 14.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimatedHomeCounter(value = totalSolvedTests)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Çözülen Test",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimatedHomeCounter(value = totalSolvedQuestions)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Çözülen Soru",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimatedHomeCounter(value = customQuestionsCount)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Havuz Sorusu",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }

                        // Action Buttons: White primary button + glassy dark secondary button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onNavigateTab(MainNavTab.SORU_PRATIGI) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF0F172A)
                                ),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("hero_soru_pratigi_button")
                            ) {
                                Text(
                                    text = "Soru Pratiğine Başla",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = { onNavigateTab(MainNavTab.DENEMELER) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(48.dp)
                                    .testTag("hero_denemeler_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Assignment,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Denemeler",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Premium "SON ÇÖZÜLEN TEST" Section with 4-Pack Metrics (DOĞRU, YANLIŞ, BOŞ, NET)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF2563EB))
                        )
                        Text(
                            text = "SON ÇÖZÜLEN TEST",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.5.sp
                            ),
                            color = Color(0xFF0F172A)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                    ) {
                        Text(
                            text = if (totalSolvedTests > 0) "Toplam $totalSolvedTests Kayıt" else "Henüz Kayıt Yok",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = Color(0xFF2563EB),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                if (recentResult != null) {
                    val recentDateStr = remember(recentResult) {
                        val millis = recentResult.createdAt?.toDate()?.time
                        if (millis != null) dateFormat.format(Date(millis)) else "Tarih yok"
                    }
                    val recentDurationStr = remember(recentResult) {
                        val totalSecs = recentResult.durationSeconds
                        if (totalSecs > 0) {
                            val m = totalSecs / 60
                            val s = totalSecs % 60
                            if (m > 0) "$m dk $s sn sürmüş" else "$s sn sürmüş"
                        } else {
                            ""
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFEFF6FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = Color(0xFFEFF6FF),
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                                            ) {
                                                Text(
                                                    text = "${recentResult.examType} • ${recentResult.subjectName}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    ),
                                                    color = Color(0xFF2563EB),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }

                                            val isGoodScore = recentResult.accuracyPercent >= 50
                                            Surface(
                                                color = if (isGoodScore) Color(0xFFF0FDF4) else Color(0xFFFEF2F2),
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isGoodScore) Color(0xFFBBF7D0) else Color(0xFFFECACA)
                                                )
                                            ) {
                                                Text(
                                                    text = "%${recentResult.accuracyPercent} Başarı",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    ),
                                                    color = if (isGoodScore) Color(0xFF16A34A) else Color(0xFFDC2626),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = recentResult.testTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            ),
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = Color(0xFF64748B),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = recentDateStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF64748B),
                                                fontSize = 11.5.sp
                                            )
                                            if (recentDurationStr.isNotBlank()) {
                                                Text(
                                                    text = "•  $recentDurationStr",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF64748B),
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = { onInspectRecentResult(recentResult) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2563EB),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("sonucu_incele_button")
                                ) {
                                    Text(
                                        text = "Sonuç",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    )
                                }
                            }

                            // 4-Pack Metrics Row (DOĞRU, YANLIŞ, BOŞ, NET)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // DOĞRU
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF0FDF4))
                                        .border(1.dp, Color(0xFFDCFCE7), RoundedCornerShape(14.dp))
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "DOĞRU",
                                            color = Color(0xFF16A34A),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${recentResult.correctCount}",
                                            color = Color(0xFF16A34A),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                // YANLIŞ
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFFEF2F2))
                                        .border(1.dp, Color(0xFFFEE2E2), RoundedCornerShape(14.dp))
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "YANLIŞ",
                                            color = Color(0xFFDC2626),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${recentResult.wrongCount}",
                                            color = Color(0xFFDC2626),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                // BOŞ
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "BOŞ",
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${recentResult.emptyCount}",
                                            color = Color(0xFF64748B),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                // NET
                                val isNetPositive = recentResult.netScore >= 0
                                val netColor = if (isNetPositive) Color(0xFF2563EB) else Color(0xFFDC2626)
                                val netBg = if (isNetPositive) Color(0xFFEFF6FF) else Color(0xFFFEF2F2)
                                val netBorder = if (isNetPositive) Color(0xFFDBEAFE) else Color(0xFFFEE2E2)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(netBg)
                                        .border(1.dp, netBorder, RoundedCornerShape(14.dp))
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "NET",
                                            color = netColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", recentResult.netScore),
                                            color = netColor,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            // Doğru/Yanlış/Boş dağılım çubuğu
                            val gradedTotal = recentResult.correctCount +
                                recentResult.wrongCount + recentResult.emptyCount
                            if (gradedTotal > 0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    val segments = listOf(
                                        recentResult.correctCount to Color(0xFF10B981),
                                        recentResult.wrongCount to Color(0xFFEF4444),
                                        recentResult.emptyCount to Color(0xFF94A3B8)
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
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFEFF6FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Henüz Test Kaydı Yok",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "İlk testini çözerek analizini burada gör",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Button(
                                onClick = onStartDefaultTest,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("siradaki_odev_button")
                            ) {
                                Text(
                                    text = "Teste Başla",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. "HIZLI ERİŞİM" Grid (Bento Cards Matching Google Stitch Design)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF2563EB))
                        )
                        Text(
                            text = "HIZLI ERİŞİM",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                letterSpacing = 0.5.sp
                            ),
                            color = Color(0xFF0F172A)
                        )
                    }

                    Text(
                        text = "Tüm Modüller",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = Color(0xFF64748B)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StitchQuickBentoCard(
                        title = "Soru Pratiği",
                        subtitle = "TYT & AYT Konu Bazlı",
                        badgeText = "Tüm Dersler",
                        tintColor = Color(0xFF2563EB),
                        tintBg = Color(0xFFEFF6FF),
                        badgeBorder = Color(0xFFDBEAFE),
                        icon = Icons.Outlined.PhoneAndroid,
                        onClick = { onNavigateTab(MainNavTab.SORU_PRATIGI) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_soru_pratigi")
                    )
                    StitchQuickBentoCard(
                        title = "Denemeler",
                        subtitle = "Genel ve Branş Deneme",
                        badgeText = "TYT • AYT",
                        tintColor = Color(0xFF9333EA),
                        tintBg = Color(0xFFFAF5FF),
                        badgeBorder = Color(0xFFE9D5FF),
                        icon = Icons.Outlined.Article,
                        onClick = { onNavigateTab(MainNavTab.DENEMELER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_denemeler")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StitchQuickBentoCard(
                        title = "Soru Kumbaram",
                        subtitle = "$customQuestionsCount Özel Soru",
                        badgeText = "Soru Havuzu",
                        tintColor = Color(0xFF059669),
                        tintBg = Color(0xFFECFDF5),
                        badgeBorder = Color(0xFFA7F3D0),
                        icon = Icons.Outlined.CollectionsBookmark,
                        onClick = onOpenPdfCropper,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_soru_kumbaram")
                    )
                    StitchQuickBentoCard(
                        title = "SoruLab AI",
                        subtitle = "Canlı Soru Çözücü",
                        badgeText = "AI Asistan",
                        tintColor = Color(0xFFD97706),
                        tintBg = Color(0xFFFFFBEB),
                        badgeBorder = Color(0xFFFDE68A),
                        icon = Icons.Filled.AutoAwesome,
                        onClick = onOpenAiAssistant,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_ai_solver")
                    )
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileCenterBottomSheet(
            userName = userName,
            userEmail = userEmail,
            initials = initials,
            initialTab = initialProfileTab,
            totalSolvedTests = totalSolvedTests,
            totalSolvedQuestions = totalSolvedQuestions,
            totalCorrectCount = totalCorrectCount,
            customQuestionsCount = customQuestionsCount,
            allTestResults = allTestResults,
            onOpenSoruHavuzu = {
                showProfileSheet = false
                onOpenPdfCropper()
            },
            onResetAllUserData = {
                showProfileSheet = false
                onResetAllUserData()
            },
            onDismiss = { showProfileSheet = false },
            onSignOut = {
                showProfileSheet = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun AnimatedHomeCounter(value: Int) {
    val animated by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "home_counter"
    )
    Text(
        text = animated.roundToInt().toString(),
        style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp
        ),
        color = Color.White
    )
}

@Composable
private fun HomeAccuracyRing(accuracyPercent: Int?) {
    val animated by animateFloatAsState(
        targetValue = (accuracyPercent ?: 0) / 100f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "home_accuracy_ring"
    )
    Box(
        modifier = Modifier
            .size(68.dp)
            .testTag("home_accuracy_ring"),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = { animated },
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF38BDF8),
            trackColor = Color.White.copy(alpha = 0.18f),
            strokeWidth = 6.dp
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = accuracyPercent?.let { "%$it" } ?: "—",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = "doğruluk",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun StitchQuickBentoCard(
    title: String,
    subtitle: String,
    badgeText: String,
    tintColor: Color,
    tintBg: Color,
    badgeBorder: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(tintColor, tintColor.copy(alpha = 0.72f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Surface(
                    color = tintBg,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, badgeBorder)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        ),
                        color = tintColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                ),
                color = Color(0xFF0F172A)
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp
                ),
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Aç",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = tintColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileCenterBottomSheet(
    userName: String,
    userEmail: String,
    initials: String,
    initialTab: Int,
    totalSolvedTests: Int,
    totalSolvedQuestions: Int,
    totalCorrectCount: Int,
    customQuestionsCount: Int,
    allTestResults: List<TestResultRecord>,
    onOpenSoruHavuzu: () -> Unit,
    onResetAllUserData: () -> Unit = {},
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(initialTab) }
    var selectedTrack by remember { mutableStateOf("Sayısal (MF)") }
    val settingsContext = LocalContext.current
    val settingsPrefs = remember(settingsContext) {
        settingsContext.getSharedPreferences("sorulab_settings_prefs", android.content.Context.MODE_PRIVATE)
    }
    var defaultFullPageMode by remember { mutableStateOf(settingsPrefs.getBoolean(SETTING_DEFAULT_FULL_PAGE, true)) }
    var autoOpenResultDrawer by remember { mutableStateOf(settingsPrefs.getBoolean(SETTING_AUTO_RESULT_DRAWER, true)) }
    var smartShapeEnabled by remember { mutableStateOf(settingsPrefs.getBoolean(SETTING_SMART_SHAPE, true)) }
    var showResetAllDataConfirm by remember { mutableStateOf(false) }

    if (showResetAllDataConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetAllDataConfirm = false },
            title = { Text("Tüm veriler sıfırlansın mı?") },
            text = {
                Text("Tüm test sonuçlarınız, soru havuzunuz ve bulut kopyalarınız kalıcı olarak silinecek. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetAllDataConfirm = false
                        onResetAllUserData()
                    }
                ) { Text("Evet, sıfırla") }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDataConfirm = false }) { Text("Vazgeç") }
            }
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Student Identity Header inside Sheet
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A))
                                )
                            )
                            .border(2.dp, Color(0xFFBFDBFE), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = userEmail.ifBlank { "Bulut Oturumu Aktif" },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Kapat",
                        tint = Color(0xFF475569)
                    )
                }
            }

            // 4-Tab Switcher: Profil | Soru Havuzu | Başarılarım | Ayarlar
            val tabs = listOf(
                Triple("Profil", Icons.Filled.Person, 0),
                Triple("Soru Havuzu", Icons.Filled.AutoStories, 3),
                Triple("Başarılarım", Icons.Filled.EmojiEvents, 1),
                Triple("Ayarlar", Icons.Filled.Settings, 2)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF1F5F9))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { (label, icon, idx) ->
                    val active = selectedTabIndex == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFF1D4ED8) else Color.Transparent)
                            .clickable {
                                if (idx == 3) {
                                    onOpenSoruHavuzu()
                                } else {
                                    selectedTabIndex = idx
                                }
                            }
                            .testTag("profile_sheet_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color.White else Color(0xFF475569),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = if (active) Color.White else Color(0xFF475569),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            when (selectedTabIndex) {
                0 -> {
                    // PROFİL SEKME İÇERİĞİ
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Direct Launch Card for Soru Havuzu & PDF AI Studio inside Profile
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSoruHavuzu() }
                                .testTag("profile_open_soru_havuzu_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF0F2557), Color(0xFF1D4ED8))
                                        )
                                    )
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF2563EB).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoStories,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Soru Havuzu",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = "PDF yükle, otomatik kırp ve yayın logosuyla havuza ekle ($customQuestionsCount soru)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Öğrenci Hesap Özeti",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0F172A)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ProfileStatChip("Çözülen Test", "$totalSolvedTests")
                                    ProfileStatChip("Toplam Soru", "$totalSolvedQuestions")
                                    ProfileStatChip("Toplam Doğru", "$totalCorrectCount")
                                    ProfileStatChip("Soru Havuzu", "$customQuestionsCount")
                                }
                            }
                        }

                        Text(
                            text = "Hedef YKS Alanı",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF0F172A)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Sayısal (MF)", "Eşit Ağırlık (TM)", "Sözel (TS)").forEach { track ->
                                val isSel = selectedTrack == track
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedTrack = track },
                                    label = { Text(track) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedButton(
                            onClick = { showResetAllDataConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF475569)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("reset_all_data_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tüm Test & Havuz Verilerini Sıfırla",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A)
                            )
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, SoruLabCoralRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                tint = SoruLabCoralRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Oturumu Kapat",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SoruLabCoralRed
                            )
                        }
                    }
                }

                1 -> {
                    // BAŞARILARIM SEKME İÇERİĞİ (100% Gerçek Veriye Dayalı Rozetler)
                    val highAccuracyUnlocked = allTestResults.any { it.accuracyPercent >= 80 }
                    val badges = listOf(
                        AchievementBadgeItem(
                            title = "İlk Adım",
                            description = "İlk gerçek konu testini veya denemeni tamamla ($totalSolvedTests/1)",
                            isUnlocked = totalSolvedTests >= 1,
                            color = Color(0xFF1D4ED8)
                        ),
                        AchievementBadgeItem(
                            title = "Soru Havuzu Mimarı",
                            description = "Soru Havuzu'na kendi kaynağından soru ekle ($customQuestionsCount/1)",
                            isUnlocked = customQuestionsCount >= 1,
                            color = Color(0xFF0D9488)
                        ),
                        AchievementBadgeItem(
                            title = "Keskin Nişancı",
                            description = "Bir testte %80 ve üzeri doğruluk oranına ulaş",
                            isUnlocked = highAccuracyUnlocked,
                            color = Color(0xFF16A34A)
                        ),
                        AchievementBadgeItem(
                            title = "Kamp Disiplini",
                            description = "Toplam 5 farklı testi tamamla ($totalSolvedTests/5)",
                            isUnlocked = totalSolvedTests >= 5,
                            color = Color(0xFF7C3AED)
                        ),
                        AchievementBadgeItem(
                            title = "Derece Adayı",
                            description = "Toplam 50 doğru soruya ulaş ($totalCorrectCount/50)",
                            isUnlocked = totalCorrectCount >= 50,
                            color = Color(0xFFD97706)
                        )
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        badges.forEach { badge ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (badge.isUnlocked) badge.color.copy(alpha = 0.08f) else Color(0xFFF8FAFC)
                                    )
                                    .border(
                                        1.dp,
                                        if (badge.isUnlocked) badge.color.copy(alpha = 0.35f) else Color(0xFFE2E8F0),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (badge.isUnlocked) badge.color else Color(0xFFCBD5E1)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (badge.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = badge.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF0F172A)
                                        )
                                        Text(
                                            text = badge.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF475569)
                                        )
                                    }
                                }

                                Surface(
                                    color = if (badge.isUnlocked) Color(0xFFDCFCE7) else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (badge.isUnlocked) "Kazanıldı" else "Kilitli",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (badge.isUnlocked) Color(0xFF15803D) else Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // AYARLAR SEKME İÇERİĞİ
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsToggleItem(
                            title = "Tam Sayfa Yaprak Test Görünümü",
                            subtitle = "Testleri varsayılan olarak çift sütunlu tam sayfa tahta modunda başlat",
                            checked = defaultFullPageMode,
                            onCheckedChange = {
                                defaultFullPageMode = it
                                settingsPrefs.edit().putBoolean(SETTING_DEFAULT_FULL_PAGE, it).apply()
                            }
                        )
                        SettingsToggleItem(
                            title = "Akıllı Geometrik Şekil Düzeltme",
                            subtitle = "Çözüm tahtasında çizilen doğru ve dikdörtgenleri otomatik hizala",
                            checked = smartShapeEnabled,
                            onCheckedChange = {
                                smartShapeEnabled = it
                                settingsPrefs.edit().putBoolean(SETTING_SMART_SHAPE, it).apply()
                            }
                        )
                        SettingsToggleItem(
                            title = "Test Sonunda Otomatik Sonuç Çekmecesi",
                            subtitle = "Testi bitirince doğru/yanlış analiz çekmecesini otomatik aç",
                            checked = autoOpenResultDrawer,
                            onCheckedChange = {
                                autoOpenResultDrawer = it
                                settingsPrefs.edit().putBoolean(SETTING_AUTO_RESULT_DRAWER, it).apply()
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class AchievementBadgeItem(
    val title: String,
    val description: String,
    val isUnlocked: Boolean,
    val color: Color
)

@Composable
private fun ProfileStatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = Color(0xFF1D4ED8)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF64748B)
        )
    }
}

@Composable
private fun SettingsToggleItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF0F172A)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun StatMiniPill(label: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = SoruLabSlateMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = SoruLabInkBlack
        )
    }
}

@Composable
fun SoruPratigiScreen(
    selectedExamType: ExamType,
    selectedTopic: YksTopic?,
    selectedTestLevel: TopicTestLevel,
    currentLevelTests: List<YksTestItem>,
    dialogTestPair: Pair<YksTopic, YksTestItem>?,
    isTestCompleted: (YksTestItem) -> Boolean,
    onCheckPoolAvailability: (YksTopic, TopicTestLevel) -> PoolAvailabilityCheck,
    onSelectExamType: (ExamType) -> Unit,
    onSelectTopic: (YksTopic) -> Unit,
    onCloseTopic: () -> Unit,
    onSelectTestLevel: (TopicTestLevel) -> Unit,
    onTestClicked: (YksTopic, YksTestItem) -> Unit,
    onDismissDialog: () -> Unit,
    onStartTestAction: (YksTopic, YksTestItem, Boolean, Boolean) -> Unit,
    onDeleteTest: (YksTopic, YksTestItem) -> Unit = { _, _ -> },
    onOpenAiAssistant: () -> Unit,
    onOpenPdfCropper: () -> Unit = {}
) {
    if (selectedTopic != null) {
        BackHandler { onCloseTopic() }
        TopicTestsDetailView(
            topic = selectedTopic,
            selectedTestLevel = selectedTestLevel,
            currentLevelTests = currentLevelTests,
            isTestCompleted = isTestCompleted,
            onCheckPoolAvailability = { onCheckPoolAvailability(selectedTopic, selectedTestLevel) },
            onBack = onCloseTopic,
            onSelectTestLevel = onSelectTestLevel,
            onTestClicked = { test -> onTestClicked(selectedTopic, test) },
            onStartTestImmediately = { test ->
                onStartTestAction(selectedTopic, test, false, false)
            },
            onDeleteTest = { test ->
                onDeleteTest(selectedTopic, test)
            },
            onOpenAiAssistant = onOpenAiAssistant,
            onOpenPdfCropper = onOpenPdfCropper
        )
    } else {
        val subjects = remember(selectedExamType) {
            SoruLabCatalog.allSubjects.filter { it.examType == selectedExamType }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF3F6FA))
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Header ("Soru Pratiği" with blue play-book icon) + Centered TYT / AYT Pill Switcher
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3F6FA))
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        // Blue Play-Book Icon matching the screenshot
                        Canvas(modifier = Modifier.size(24.dp)) {
                            val w = size.width
                            val h = size.height
                            drawRoundRect(
                                color = Color(0xFF426CE0),
                                topLeft = Offset(w * 0.12f, h * 0.06f),
                                size = Size(w * 0.76f, h * 0.78f),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            // White play triangle inside book
                            val playPath = Path().apply {
                                moveTo(w * 0.40f, h * 0.28f)
                                lineTo(w * 0.66f, h * 0.44f)
                                lineTo(w * 0.40f, h * 0.60f)
                                close()
                            }
                            drawPath(path = playPath, color = Color.White)
                            // Bottom book pages curve/line
                            drawLine(
                                color = Color(0xFF426CE0),
                                start = Offset(w * 0.16f, h * 0.92f),
                                end = Offset(w * 0.86f, h * 0.92f),
                                strokeWidth = 2.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Soru Pratiği",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFF475569)
                        )
                    }

                    // Centered Pill TYT / AYT Switcher
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .width(330.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFE9EEF5))
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExamType.entries.forEach { type ->
                                val active = selectedExamType == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                        if (active) Color(0xFF2563EB) else Color.Transparent
                                        )
                                        .clickable { onSelectExamType(type) }
                                        .testTag("exam_toggle_${type.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 15.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (active) Color.White else Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }
                }

                // Subject rows: Subject name on left + full-width colored line + horizontal LazyRow of minimalist white cards
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("soru_pratigi_subjects_list"),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    items(
                        items = subjects,
                        key = { it.id },
                        contentType = { "subject_row" }
                    ) { subject ->
                        val accentColor = when (subject.name) {
                            "Matematik" -> Color(0xFFF97316)
                            "Fizik" -> Color(0xFF16A34A)
                            "Kimya" -> Color(0xFF7C3AED)
                            "Biyoloji" -> Color(0xFF9333EA)
                            else -> Color(subject.accentColorHex)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF475569)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(2.2.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(accentColor)
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(
                                    items = subject.topics,
                                    key = { it.id },
                                    contentType = { "topic_card" }
                                ) { topic ->
                                    TopicLandscapeCard(
                                        topic = topic,
                                        onClick = { onSelectTopic(topic) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-Right Floating Action Buttons matching the screenshot ("?" orange circle + "All Star Asistan" pill + blue/purple paper-plane circle)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable { onOpenPdfCropper() },
                    shape = CircleShape,
                    color = Color(0xFFE67E35),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "?",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .offset(x = 12.dp)
                            .clickable { onOpenAiAssistant() },
                        shape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 12.dp, bottomEnd = 12.dp),
                        color = Color.White,
                        shadowElevation = 5.dp
                    ) {
                        Text(
                            text = "All Star Asistan",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(start = 16.dp, end = 22.dp, top = 8.dp, bottom = 8.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF5D6CE8), Color(0xFF4756DC))
                                )
                            )
                            .clickable { onOpenAiAssistant() },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val w = size.width
                            val h = size.height
                            val planePath = Path().apply {
                                moveTo(w * 0.12f, h * 0.46f)
                                lineTo(w * 0.88f, h * 0.14f)
                                lineTo(w * 0.62f, h * 0.88f)
                                lineTo(w * 0.46f, h * 0.56f)
                                close()
                            }
                            drawPath(
                                path = planePath,
                                color = Color.White,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(w * 0.46f, h * 0.56f),
                                end = Offset(w * 0.88f, h * 0.14f),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }

    if (dialogTestPair != null) {
        val (topic, testItem) = dialogTestPair
        val isSolved = isTestCompleted(testItem)
        Dialog(onDismissRequest = onDismissDialog) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFBFD)),
                elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 700.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        SubjectFormulaBadge(
                            iconType = topic.iconType,
                            badgeColor = Color(topic.badgeColorHex)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = topic.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color(0xFF334155),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = testItem.fullTitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val difficultyStars = when (testItem.difficulty) {
                        DifficultyLevel.KOLAY -> 1
                        DifficultyLevel.ORTA -> 2
                        DifficultyLevel.OSYM -> 3
                        DifficultyLevel.ZOR -> 4
                        DifficultyLevel.COK_ZOR -> 5
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(5) { idx ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (idx < difficultyStars) Color(0xFF1D72E8) else Color(0xFFCBD5E1),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = Color(testItem.difficulty.colorHex).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${testItem.questions.size} Soru • Zorluk: ${testItem.difficulty.label} ($difficultyStars/5 ★)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF1E293B),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Soru Önizlemesi",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A),
                        modifier = Modifier.align(Alignment.Start)
                    )
                    testItem.questions.take(3).forEach { question ->
                        val questionBitmap = StudioImageAndPdfEngine.rememberCachedBitmap(question.croppedImagePath)
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${question.number}. Soru${if (question.answerKeyVerified) "" else " • Cevap anahtarı doğrulanmadı"}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (question.answerKeyVerified) Color(0xFF334155) else Color(0xFFB45309)
                                )
                                if (questionBitmap != null) {
                                    Image(
                                        bitmap = questionBitmap.asImageBitmap(),
                                        contentDescription = "${question.number}. soru önizlemesi",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 150.dp)
                                    )
                                } else {
                                    Text(
                                        text = listOf(question.stemTop, question.stemBottom)
                                            .filter { it.isNotBlank() }
                                            .joinToString("\n")
                                            .ifBlank { "Soru metni mevcut değil." },
                                        color = Color(0xFF475569),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (testItem.questions.size > 3) {
                        Text(
                            text = "ve ${testItem.questions.size - 3} soru daha",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF64748B),
                            modifier = Modifier.align(Alignment.Start)
                        )
                    }

                    if (isSolved) {
                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                onStartTestAction(topic, testItem, false, false)
                            },
                            modifier = Modifier
                                .width(220.dp)
                                .height(44.dp)
                                .testTag("dialog_tekrar_coz"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D72E8),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tekrar Çöz",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                onStartTestAction(topic, testItem, true, false)
                            },
                            modifier = Modifier
                                .width(240.dp)
                                .height(44.dp)
                                .testTag("dialog_sonuclari_goruntule"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D72E8),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sonucu Göster",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                onStartTestAction(topic, testItem, false, true)
                            },
                            modifier = Modifier
                                .width(220.dp)
                                .height(44.dp)
                                .testTag("dialog_optik_forma_gir"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D72E8),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Optik Forma Gir",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                onStartTestAction(topic, testItem, false, false)
                            },
                            modifier = Modifier
                                .width(220.dp)
                                .height(46.dp)
                                .testTag("dialog_teste_basla"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D72E8),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Teste Başla",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                onStartTestAction(topic, testItem, false, true)
                            },
                            modifier = Modifier
                                .width(220.dp)
                                .height(44.dp)
                                .testTag("dialog_optik_forma_gir"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF334155),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Optik Forma Gir",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectFormulaBadge(
    iconType: String,
    badgeColor: Color
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(badgeColor),
        contentAlignment = Alignment.Center
    ) {
        val symbolText = when (iconType) {
            "math" -> "√x"
            "angle" -> "△"
            "vector" -> "∿"
            "flask" -> "⚛"
            "bio" -> "🧬"
            else -> "|A|"
        }
        Text(
            text = symbolText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp
            ),
            color = Color.White
        )
    }
}

@Composable
private fun TopicLandscapeCard(
    topic: YksTopic,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(150.dp)
            .height(115.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("topic_card_${topic.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val watermarkColor = Color(0xFF334155).copy(alpha = 0.06f)
                    onDrawBehind {
                        val gridSize = 68.dp.toPx()
                        val cx = size.width - 36.dp.toPx()
                        val cy = size.height - 34.dp.toPx()
                        val half = gridSize * 0.5f
                        val q = gridSize * 0.25f
                        val s = 6.dp.toPx()
                        val sw = 2.6.dp.toPx()

                        drawContext.canvas.save()
                        drawContext.canvas.translate(cx, cy)
                        drawContext.canvas.rotate(-16f)

                        // Cross divider lines
                        drawLine(
                            color = watermarkColor,
                            start = Offset(-half, 0f),
                            end = Offset(half, 0f),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = watermarkColor,
                            start = Offset(0f, -half),
                            end = Offset(0f, half),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )

                        // Top-left: '+'
                        drawLine(
                            color = watermarkColor,
                            start = Offset(-q - s, -q),
                            end = Offset(-q + s, -q),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = watermarkColor,
                            start = Offset(-q, -q - s),
                            end = Offset(-q, -q + s),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )

                        // Top-right: '-'
                        drawLine(
                            color = watermarkColor,
                            start = Offset(q - s, -q),
                            end = Offset(q + s, -q),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )

                        // Bottom-left: '×'
                        val d = s * 0.75f
                        drawLine(
                            color = watermarkColor,
                            start = Offset(-q - d, q - d),
                            end = Offset(-q + d, q + d),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = watermarkColor,
                            start = Offset(-q + d, q - d),
                            end = Offset(-q - d, q + d),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )

                        // Bottom-right: '='
                        drawLine(
                            color = watermarkColor,
                            start = Offset(q - s, q - 3.dp.toPx()),
                            end = Offset(q + s, q - 3.dp.toPx()),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = watermarkColor,
                            start = Offset(q - s, q + 3.dp.toPx()),
                            end = Offset(q + s, q + 3.dp.toPx()),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )

                        drawContext.canvas.restore()
                    }
                }
                .padding(start = 18.dp, end = 16.dp, top = 20.dp, bottom = 16.dp)
        ) {
            Text(
                text = topic.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp
                ),
                color = Color(0xFF475569),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
    }
}

@Composable
private fun TopicTestsDetailView(
    topic: YksTopic,
    selectedTestLevel: TopicTestLevel,
    currentLevelTests: List<YksTestItem>,
    isTestCompleted: (YksTestItem) -> Boolean,
    onCheckPoolAvailability: () -> PoolAvailabilityCheck,
    onBack: () -> Unit,
    onSelectTestLevel: (TopicTestLevel) -> Unit,
    onTestClicked: (YksTestItem) -> Unit,
    onStartTestImmediately: (YksTestItem) -> Unit,
    onDeleteTest: (YksTestItem) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenPdfCropper: () -> Unit
) {
    // Automatically open the proportional semicircle wheel on the left when entering any topic
    var isWheelExpanded by remember(topic.id) { mutableStateOf(true) }
    var showAiGeneratorModal by remember { mutableStateOf(false) }

    val wheelProgress by animateFloatAsState(
        targetValue = if (isWheelExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = 140,
            easing = FastOutSlowInEasing
        ),
        label = "wheel_dynamic_spring_anim"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Back + SubjectFormulaBadge + Topic Name ONLY (no redundant level badge on top-right!) + "Oluştur" button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("topic_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color(0xFF475569)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    SubjectFormulaBadge(
                        iconType = topic.iconType,
                        badgeColor = Color(topic.badgeColorHex)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = topic.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Top-Right "Test / Soru Üret" Button
                Button(
                    onClick = { showAiGeneratorModal = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1D63DC),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("topic_detail_olustur_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Test / Soru Üret",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Main rounded white card container with left two-tone vertical accent strip & proportional semicircle wheel
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.4.dp, Color(0xFFCFD8E6), RoundedCornerShape(20.dp))
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left vertical two-tone indicator bar + Interactive Pull Tab
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .fillMaxHeight()
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        if (dragAmount > 6f && !isWheelExpanded) {
                                            isWheelExpanded = true
                                        } else if (dragAmount < -6f && isWheelExpanded) {
                                            isWheelExpanded = false
                                        }
                                    }
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { isWheelExpanded = !isWheelExpanded }
                                .testTag("left_level_wheel_strip"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(7.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 24.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(105.dp)
                                        .clip(RoundedCornerShape(topEnd = 4.dp))
                                        .background(Color(0xFFD98A16))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(105.dp)
                                        .clip(RoundedCornerShape(bottomEnd = 4.dp))
                                        .background(Color(0xFF0E8AC8))
                                )
                            }

                            if (wheelProgress < 0.35f) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 5.dp)
                                        .width(20.dp)
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                                        .background(Color(selectedTestLevel.wedgeColorHex))
                                        .border(
                                            width = 1.2.dp,
                                            color = Color.White,
                                            shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Seviye Çarkı",
                                        tint = Color(selectedTestLevel.textColorHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (currentLevelTests.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFFEFF6FF))
                                        .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = Color(0xFF1D63DC),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "${topic.name} • ${selectedTestLevel.displayTitle}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    ),
                                    color = Color(0xFF0F172A),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = if (selectedTestLevel == TopicTestLevel.IKIZ) {
                                        "Bu seviyede henüz oluşturulmuş bir İkiz test yok. Sağ üstteki 'Test / Soru Üret' butonuna bastığında bu konuda daha önce yanlış yaptığın veya boş bıraktığın gerçek sorular kontrol edilerek İkiz Test oluşturulur."
                                    } else {
                                        "Bu seviyede henüz test oluşturulmadı (${selectedTestLevel.poolDistributionLabel}). Sağ üstteki 'Test / Soru Üret' butonuna basarak soru havuzundaki gerçek sorularla test oluşturabilirsin."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF475569),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = { showAiGeneratorModal = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1D63DC),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("empty_state_olustur_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Test / Soru Üret")
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("topic_tests_list"),
                                contentPadding = PaddingValues(start = 6.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = currentLevelTests,
                                    key = { it.id },
                                    contentType = { "test_row" }
                                ) { testItem ->
                                    val solved = isTestCompleted(testItem)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                            .clickable { onTestClicked(testItem) }
                                            .padding(vertical = 12.dp, horizontal = 10.dp)
                                            .testTag("test_row_${testItem.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (solved) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF16A34A)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = "Çözüldü",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(32.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                                        contentDescription = "Çözülmedi",
                                                        tint = Color(0xFF94A3B8),
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = testItem.fullTitle,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontSize = 15.2.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = Color(0xFF0F172A),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${testItem.questions.size} soru • ${testItem.difficulty.label}${if (solved) " • Çözüldü" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF64748B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            DifficultyMeterBar(position = testItem.difficultyPosition)

                                            // Şık Kırmızı/Gri Çöp Kutusu (Sil) İkonu - "Çöz" butonunun hemen SOLUNDA
                                            Surface(
                                                onClick = { onDeleteTest(testItem) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFFEF2F2),
                                                border = BorderStroke(1.dp, Color(0xFFFECACA)),
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("delete_test_btn_${testItem.id}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Delete,
                                                        contentDescription = "Testi Sil",
                                                        tint = Color(0xFFDC2626),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = { onStartTestImmediately(testItem) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF1E3A8A),
                                                modifier = Modifier.testTag("solve_test_btn_${testItem.id}")
                                            ) {
                                                Text(
                                                    text = "Çöz",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Proportional Semicircle (180°) Radial Level Wheel ("Çark") Overlay
                    if (wheelProgress > 0.01f) {
                        RadialLevelWheelOverlay(
                            selectedLevel = selectedTestLevel,
                            animProgress = wheelProgress,
                            onSelectLevel = { level ->
                                onSelectTestLevel(level)
                                isWheelExpanded = false
                            },
                            onDismiss = { isWheelExpanded = false }
                        )
                    }
                }
            }
        }

        // Bottom-right circular AI Assistant Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 26.dp, bottom = 26.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))
                    )
                )
                .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                .clickable { onOpenAiAssistant() }
                .testTag("topic_ai_assistant_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "SoruLab AI",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        // Strict 0-Hallucination Test Generator Dialog (Never recomposes poolCheck mid-generation!)
        if (showAiGeneratorModal) {
            val poolCheck = remember(topic.id, selectedTestLevel, showAiGeneratorModal) {
                onCheckPoolAvailability()
            }
            val nextTestNo = remember(topic.id, selectedTestLevel, showAiGeneratorModal) {
                currentLevelTests.size + 1
            }
            SoruLabAiTestGeneratorDialog(
                topic = topic,
                level = selectedTestLevel,
                nextTestNumber = nextTestNo,
                poolCheck = poolCheck,
                onDismiss = {
                    showAiGeneratorModal = false
                },
                onStartGeneratedTest = { createdTest ->
                    showAiGeneratorModal = false
                    onStartTestImmediately(createdTest)
                },
                onGoToPdfStudio = {
                    showAiGeneratorModal = false
                    onOpenPdfCropper()
                }
            )
        }
    }
}

/**
 * Proportional Semicircle (`180°`) Radial Level Wheel ("Çark")
 * - True 180-degree semicircle (`startAngleDeg = -90f`, `totalSweepDeg = 180f`)
 * - Compact, balanced size (`baseInnerRadius = 134.dp`, `outerRingOuter = 146.dp`)
 * - Outer frame ONLY (no "HATA" or "TEST" text on the outer ring!)
 */
@Composable
private fun RadialLevelWheelOverlay(
    selectedLevel: TopicTestLevel,
    animProgress: Float,
    onSelectLevel: (TopicTestLevel) -> Unit,
    onDismiss: () -> Unit
) {
    val levels = TopicTestLevel.entries
    val wheelLabels = levels.map { it.wheelLabel }
    val startAngleDeg = -90f
    val totalSweepDeg = 180f
    val sliceSweepDeg = totalSweepDeg / levels.size.toFloat()
    val density = LocalDensity.current

    val textPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = with(density) { 10.8.sp.toPx() }
            letterSpacing = 0.03f
        }
    }

    val safeAlpha = animProgress.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.06f * safeAlpha))
            .testTag("radial_level_wheel_overlay")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(levels) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (dragAmount < -10f) {
                            onDismiss()
                        }
                    }
                }
                .pointerInput(levels) {
                    detectTapGestures { tapOffset ->
                        val centerX = 0f
                        val centerY = size.height * 0.50f
                        val dx = tapOffset.x - centerX
                        val dy = tapOffset.y - centerY
                        val dist = hypot(dx, dy)
                        val maxTapRadius = 156.dp.toPx()

                        if (dx >= 0f && dist in 14.dp.toPx()..maxTapRadius) {
                            val angleRad = atan2(dy, dx)
                            val angleDeg = (angleRad * 180f / PI.toFloat())
                            if (angleDeg in startAngleDeg..(startAngleDeg + totalSweepDeg)) {
                                val idx = ((angleDeg - startAngleDeg) / sliceSweepDeg)
                                    .toInt()
                                    .coerceIn(0, levels.lastIndex)
                                levels.getOrNull(idx)?.let(onSelectLevel)
                            } else {
                                onDismiss()
                            }
                        } else {
                            onDismiss()
                        }
                    }
                }
        ) {
            val centerX = 0f
            val centerY = size.height * 0.50f

            // Compact, proportional semicircle scaling from the left edge
            val radialScale = (0.20f + 0.80f * animProgress).coerceAtLeast(0.05f)
            val baseInnerRadius = 132.dp.toPx() * radialScale
            val selectedBoostPx = 5.dp.toPx() * safeAlpha
            val outerRingInner = (136.dp.toPx() + 2.dp.toPx() * safeAlpha) * radialScale
            val outerRingOuter = (145.dp.toPx() + 2.dp.toPx() * safeAlpha) * radialScale

            // True 180-degree semicircle (-90° to +90°)
            val dynamicTotalSweep = totalSweepDeg
            val dynamicStartAngle = -90f
            val dynamicSliceSweep = dynamicTotalSweep / levels.size.toFloat() // 30° each

            // Crisp white semicircle backing rim
            val backingRadius = outerRingOuter + 4.dp.toPx() * radialScale
            drawArc(
                color = Color(0xFFF1F5F9).copy(alpha = safeAlpha),
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(centerX - backingRadius, centerY - backingRadius),
                size = Size(backingRadius * 2f, backingRadius * 2f)
            )

            // 1. Draw the 6 equal 30° semicircle slices
            levels.forEachIndexed { index, level ->
                val sliceStart = dynamicStartAngle + index * dynamicSliceSweep
                val isSelected = level == selectedLevel
                val sliceRadius = if (isSelected) baseInnerRadius + selectedBoostPx else baseInnerRadius
                val sliceTopLeft = Offset(centerX - sliceRadius, centerY - sliceRadius)
                val sliceSize = Size(sliceRadius * 2f, sliceRadius * 2f)

                drawArc(
                    color = Color(level.wedgeColorHex).copy(alpha = safeAlpha),
                    startAngle = sliceStart,
                    sweepAngle = dynamicSliceSweep,
                    useCenter = true,
                    topLeft = sliceTopLeft,
                    size = sliceSize
                )

                if (isSelected) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.92f * safeAlpha),
                        startAngle = sliceStart + 0.8f,
                        sweepAngle = (dynamicSliceSweep - 1.6f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = sliceTopLeft,
                        size = sliceSize,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Radial white divider line
                val rad = sliceStart * (PI.toFloat() / 180f)
                drawLine(
                    color = Color(0xFFF1F5F9).copy(alpha = safeAlpha),
                    start = Offset(centerX, centerY),
                    end = Offset(
                        centerX + cos(rad) * sliceRadius,
                        centerY + sin(rad) * sliceRadius
                    ),
                    strokeWidth = 2.4.dp.toPx()
                )
            }

            // Center pivot hub on the left edge
            val hubRadius = 16.dp.toPx() * radialScale
            drawCircle(
                color = Color.White.copy(alpha = safeAlpha),
                radius = hubRadius,
                center = Offset(centerX, centerY)
            )
            drawCircle(
                color = Color(selectedLevel.wedgeColorHex).copy(alpha = safeAlpha),
                radius = hubRadius * 0.56f,
                center = Offset(centerX, centerY)
            )

            // 2. Clean two-tone outer border frame ONLY (no "HATA" or "TEST" text!)
            val ringRadiusMid = (outerRingInner + outerRingOuter) / 2f
            val ringThickness = (outerRingOuter - outerRingInner).coerceAtLeast(2f)
            val ringTopLeft = Offset(centerX - ringRadiusMid, centerY - ringRadiusMid)
            val ringSize = Size(ringRadiusMid * 2f, ringRadiusMid * 2f)

            // Top 90° outer border frame (Amber)
            drawArc(
                color = Color(0xFFD98A16).copy(alpha = safeAlpha),
                startAngle = -90f,
                sweepAngle = 89.2f,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = ringThickness, cap = StrokeCap.Butt)
            )

            // Bottom 90° outer border frame (Cyan-Blue)
            drawArc(
                color = Color(0xFF0E8AC8).copy(alpha = safeAlpha),
                startAngle = 0.8f,
                sweepAngle = 89.2f,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = ringThickness, cap = StrokeCap.Butt)
            )

            // 3. Draw rotated slice labels inside the 6 wedges at 1:1 native pixel resolution
            if (safeAlpha > 0.25f) {
                val nativeCanvas = drawContext.canvas.nativeCanvas
                val textAlphaInt = (safeAlpha * 255).toInt().coerceIn(0, 255)
                val fontOffset = (textPaint.descent() + textPaint.ascent()) / 2f

                levels.forEachIndexed { index, level ->
                    val isSelected = level == selectedLevel
                    val midAngleDeg = dynamicStartAngle + (index + 0.5f) * dynamicSliceSweep
                    val midAngleRad = midAngleDeg * (PI.toFloat() / 180f)
                    val labelRadius = (if (isSelected) baseInnerRadius + selectedBoostPx else baseInnerRadius) * 0.61f
                    val tx = centerX + cos(midAngleRad) * labelRadius
                    val ty = centerY + sin(midAngleRad) * labelRadius

                    textPaint.color = Color(level.textColorHex).toArgb()
                    textPaint.alpha = textAlphaInt
                    nativeCanvas.save()
                    nativeCanvas.translate(tx, ty)
                    nativeCanvas.rotate(midAngleDeg)
                    nativeCanvas.drawText(wheelLabels[index], 0f, -fontOffset, textPaint)
                    nativeCanvas.restore()
                }
            }
        }
        Text(
            text = "HATA",
            color = Color(0xFFD98A16),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 84.dp, y = (-150).dp)
        )
        Text(
            text = "TEST",
            color = Color(0xFF0E8AC8),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 84.dp, y = 150.dp)
        )
    }
}

@Composable
private fun SoruLabAiTestGeneratorDialog(
    topic: YksTopic,
    level: TopicTestLevel,
    nextTestNumber: Int,
    poolCheck: PoolAvailabilityCheck,
    onDismiss: () -> Unit,
    onStartGeneratedTest: (YksTestItem) -> Unit,
    onGoToPdfStudio: () -> Unit
) {
    var isSetupPhase by remember(topic.id, level) { mutableStateOf(true) }
    var selectedDifficulties by remember(topic.id, level) {
        mutableStateOf(level.recommendedDifficultyLevels())
    }
    var selectedSourceFilter by remember(topic.id, level) {
        mutableStateOf(
            if (level == TopicTestLevel.IKIZ) QuestionSourceFilter.YANLIS_YAPTIKLARIM else QuestionSourceFilter.TUM_SORULAR
        )
    }

    val matchingDiffCount = remember(selectedDifficulties, selectedSourceFilter, poolCheck) {
        poolCheck.questionCountForSelection?.invoke(selectedDifficulties, selectedSourceFilter)
            ?: poolCheck.availableQuestionCount
    }
    val maxAvailableCount = matchingDiffCount.coerceAtLeast(0)
    val selectedQuestionCount = AUTOMATIC_TEST_QUESTION_COUNT
    val hasStandardTestPool = maxAvailableCount >= AUTOMATIC_TEST_QUESTION_COUNT
    var currentStep by remember { mutableIntStateOf(1) }
    var progressTarget by remember { mutableFloatStateOf(0.20f) }
    var createdTest by remember { mutableStateOf<YksTestItem?>(null) }
    var generationFailed by remember { mutableStateOf(false) }

    // Never show "Soru Bulunamadı" if a test was already created or if poolCheck.canGenerate is true!
    if ((!poolCheck.canGenerate || !hasStandardTestPool) && createdTest == null && currentStep <= 1) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                modifier = Modifier
                    .widthIn(max = 430.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .testTag("no_questions_found_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(SoruLabCoralLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SearchOff,
                            contentDescription = null,
                            tint = SoruLabCoralRed,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = poolCheck.reasonTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        ),
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        color = Color(level.wedgeColorHex).copy(alpha = 0.25f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${topic.name} - Test $nextTestNumber",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF0F172A),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (poolCheck.canGenerate && !hasStandardTestPool) {
                            "Bu filtrelerle 12 soruluk standart test oluşturmak için en az 12 görseli doğrulanmış soru gerekir. Şu an $maxAvailableCount soru bulundu."
                        } else {
                            poolCheck.reasonMessage
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("no_question_close_button")
                        ) {
                            Text(
                                text = "Kapat",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        if (level != TopicTestLevel.IKIZ) {
                            Button(
                                onClick = onGoToPdfStudio,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1D63DC),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("no_question_pdf_studio_button")
                            ) {
                                Text(
                                    text = "PDF'ten Soru Ekle",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // İNTERAKTİF TEST OLUŞTURMA PANELİ (5'li Zorluk Seçici + Akıllı Kaynak Filtresi + Esnek Soru Sayısı Slider/Seçici + Otomatik "[Konu Adı] - Test [X]" İsimlendirme)
    if (isSetupPhase) {
        val autoTestName = "${topic.name} - Test $nextTestNumber"

        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .testTag("interactive_test_builder_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "İnteraktif Test Oluşturucu",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Otomatik Ad: $autoTestName",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = Color(0xFF1D63DC)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Kapat",
                                tint = Color(0xFF64748B)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0))

                    // 1. 5'Lİ ZORLUK SEÇİCİ (Multi-Select Chips + Soru Sayısı)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "1. Zorluk Seviyeleri (Çoklu Seçim)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            ),
                            color = Color(0xFF1E293B)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DifficultyLevel.entries) { diff ->
                                val isSelected = diff in selectedDifficulties
                                val countForDiff = poolCheck.questionCountForDifficulty
                                    ?.invoke(diff, selectedSourceFilter)
                                    ?: poolCheck.countsByDifficulty[diff]
                                    ?: 0
                                val chipColor = Color(diff.colorHex)
                                Surface(
                                    onClick = {
                                        selectedDifficulties = if (isSelected && selectedDifficulties.size > 1) {
                                            selectedDifficulties - diff
                                        } else {
                                            selectedDifficulties + diff
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) chipColor.copy(alpha = 0.16f) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.3.dp,
                                        if (isSelected) chipColor else Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.testTag("diff_chip_${diff.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = chipColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = "${diff.label} ($countForDiff)",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontSize = 12.sp
                                            ),
                                            color = if (isSelected) chipColor else Color(0xFF475569)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. AKILLI KAYNAK FİLTRESİ
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "2. Akıllı Kaynak Filtresi",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            ),
                            color = Color(0xFF1E293B)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuestionSourceFilter.entries) { srcFilter ->
                                val isSel = selectedSourceFilter == srcFilter
                                val srcCount = poolCheck.questionCountForSelection
                                    ?.invoke(selectedDifficulties, srcFilter)
                                    ?: poolCheck.countsBySource[srcFilter]
                                    ?: poolCheck.availableQuestionCount
                                Surface(
                                    onClick = { selectedSourceFilter = srcFilter },
                                    shape = RoundedCornerShape(50),
                                    color = if (isSel) Color(0xFF1D63DC) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isSel) Color(0xFF1D63DC) else Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.testTag("source_chip_${srcFilter.name}")
                                ) {
                                    Text(
                                        text = "${srcFilter.label} ($srcCount)",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = if (isSel) Color.White else Color(0xFF334155),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. ESNEK SORU SAYISI SLIDER / SEÇİCİ (5, 10, 12, 16, 20 veya Maksimum)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. Standart Test Boyutu",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                ),
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                text = "$selectedQuestionCount Soru",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                ),
                                color = Color(0xFF1D63DC)
                            )
                        }

                        if (!hasStandardTestPool) {
                            Text(
                                text = "12 sorudan az bulunan havuzda test başlatılamaz. Kaynak veya zorluk filtresini değiştirin.",
                                color = Color(0xFFB91C1C),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Vazgeç", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { isSetupPhase = false },
                            enabled = hasStandardTestPool,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D63DC),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(46.dp)
                                .testTag("confirm_create_test_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Testi Oluştur",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 450),
        label = "ai_gen_progress"
    )

    val realCount = selectedQuestionCount.coerceIn(1, maxAvailableCount.coerceAtLeast(1))
    val step1Text = remember(topic, selectedSourceFilter, realCount) {
        "'${topic.name}' konusundan (${selectedSourceFilter.label}) $realCount gerçek soru seçiliyor..."
    }
    val step2Text = remember(topic, selectedDifficulties, realCount) {
        "Seçilen zorluklar (${selectedDifficulties.joinToString { it.label }}) öncelikli; gerekirse en yakın seviyelerle $realCount soru tamamlanıyor..."
    }
    val step3Text = remember(topic, nextTestNumber) {
        "${topic.name} - Test $nextTestNumber optik formu ve canlı çözüm tahtası hazırlanıyor..."
    }

    LaunchedEffect(isSetupPhase, topic.id, level, selectedDifficulties, selectedSourceFilter, realCount) {
        if (!isSetupPhase) {
            progressTarget = 0.36f
            delay(450L)
            currentStep = 2
            progressTarget = 0.74f
            delay(450L)
            currentStep = 3
            progressTarget = 1.0f
            delay(400L)
            if (createdTest == null && realCount > 0) {
                createdTest = poolCheck.onGenerateCustomTest?.invoke(
                    selectedDifficulties,
                    selectedSourceFilter,
                    realCount
                )?.takeIf { it.questions.isNotEmpty() }
                generationFailed = createdTest == null
            } else if (createdTest == null) {
                generationFailed = true
            }
            currentStep = 4
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .testTag("ai_test_generator_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val isDone = currentStep >= 4 && createdTest != null

                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isDone) Color(0xFFDCFCE7) else Color(0xFFEFF6FF)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDone) Color(0xFF16A34A) else Color(0xFF1D63DC),
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = when {
                        isDone -> "Test Oluşturuldu!"
                        generationFailed -> "Test Oluşturulamadı"
                        else -> "Gerçek Havuzdan Oluşturuluyor..."
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    ),
                    color = Color(0xFF0F172A)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (generationFailed) "Bu kriterlere uygun soru bulunamadı. Konu, zorluk veya kaynak filtresini değiştirip tekrar deneyin."
                    else "${topic.name} • ${level.displayTitle} Test-$nextTestNumber ($realCount Soru)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF1D63DC),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (isDone) Color(0xFF16A34A) else Color(0xFF1D63DC),
                    trackColor = Color(0xFFE2E8F0)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AiGenerationStepRow(
                        stepNumber = 1,
                        text = step1Text,
                        isCompleted = currentStep > 1,
                        isActive = currentStep == 1
                    )
                    AiGenerationStepRow(
                        stepNumber = 2,
                        text = step2Text,
                        isCompleted = currentStep > 2,
                        isActive = currentStep == 2
                    )
                    AiGenerationStepRow(
                        stepNumber = 3,
                        text = step3Text,
                        isCompleted = currentStep > 3,
                        isActive = currentStep == 3
                    )
                }

                if (isDone && createdTest != null) {
                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("ai_gen_listede_gor_button")
                        ) {
                            Text(
                                text = "Listede Gör",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Button(
                            onClick = {
                                createdTest
                                    ?.takeIf { it.questions.isNotEmpty() }
                                    ?.let(onStartGeneratedTest)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1D63DC),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("ai_gen_teste_basla_button")
                        ) {
                            Text(
                                text = "Teste Başla",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
                if (generationFailed) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kapat")
                        }
                        Button(
                            onClick = onGoToPdfStudio,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("PDF'ten Soru Ekle")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiGenerationStepRow(
    stepNumber: Int,
    text: String,
    isCompleted: Boolean,
    isActive: Boolean
) {
    val bgColor = when {
        isCompleted -> Color(0xFFF0FDF4)
        isActive -> Color(0xFFEFF6FF)
        else -> Color(0xFFF8FAFC)
    }
    val borderColor = when {
        isCompleted -> Color(0xFFBBF7D0)
        isActive -> Color(0xFFBFDBFE)
        else -> Color(0xFFE2E8F0)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCompleted -> Color(0xFF16A34A)
                        isActive -> Color(0xFF1D63DC)
                        else -> Color(0xFFCBD5E1)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Text(
                    text = "$stepNumber",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isActive || isCompleted) FontWeight.Medium else FontWeight.Normal,
                lineHeight = 17.sp
            ),
            color = if (isActive || isCompleted) Color(0xFF1E293B) else Color(0xFF94A3B8),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DifficultyMeterBar(position: Float) {
    val activeCategory = when {
        position < 0.36f -> 0
        position < 0.72f -> 1
        else -> 2
    }
    val fillColor = when {
        position < 0.36f -> Color(0xFF15803D)
        position < 0.66f -> Color(0xFFE67E22)
        else -> Color(0xFFDC2626)
    }
    val fillFraction = position.coerceIn(0.18f, 0.94f)

    Column(
        modifier = Modifier.width(110.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val pointerX = (fillFraction * size.width).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
            val pointerPath = Path().apply {
                moveTo(pointerX - 5.dp.toPx(), 1.dp.toPx())
                lineTo(pointerX + 5.dp.toPx(), 1.dp.toPx())
                lineTo(pointerX, 6.5.dp.toPx())
                close()
            }
            drawPath(pointerPath, color = Color(0xFF1E3A8A))

            val barTop = 9.dp.toPx()
            val barHeight = 8.5.dp.toPx()
            val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

            drawRoundRect(
                color = Color(0xFFE2E8F0),
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barHeight),
                cornerRadius = corner
            )

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, barTop),
                size = Size(pointerX, barHeight),
                cornerRadius = corner
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Kolay",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (activeCategory == 0) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (activeCategory == 0) Color(0xFF1E293B) else Color(0xFF94A3B8)
            )
            Text(
                text = "Orta",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (activeCategory == 1) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (activeCategory == 1) Color(0xFF1E293B) else Color(0xFF94A3B8)
            )
            Text(
                text = "Zor",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (activeCategory == 2) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (activeCategory == 2) Color(0xFF1E293B) else Color(0xFF94A3B8)
            )
        }
    }
}
