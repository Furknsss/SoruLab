package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.TwinDiagramSpec
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Textbook-grade rich math typography (ÜçDörtBeş All Star / Photomath standard).
 *
 * Converts LaTeX / plain math notation (`x^2`, `a_{n+1}`, `\frac{a}{b}`, `\sqrt{x}`,
 * `\alpha`, `\beta`, `\theta`, `\pi`, `<=`, `>=`, `!=`, `->`, Roman numeral premise
 * lines `I.`, `II.`, `III.`) into crisp [AnnotatedString] with real superscripts,
 * subscripts, bold premise markers, clean fraction formatting, and mathematical Unicode.
 */
@Composable
fun TwinMathRichText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF1E293B),
    fontSize: TextUnit = 14.5.sp,
    lineHeight: TextUnit = 21.sp,
    fontWeight: FontWeight = FontWeight.Medium
) {
    val annotated = remember(text, fontSize, color) {
        buildTwinMathAnnotatedString(
            raw = text,
            baseFontSize = fontSize,
            primaryColor = color
        )
    }
    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight
    )
}

/**
 * High-DPI anti-aliased scientific & geometric diagram card (GeoGebra + 345 All Star standard).
 *
 * Renders nothing (`Spacer(Modifier.height(0.dp))`) when [TwinDiagramSpec.parse] returns `null`.
 */
@Composable
fun TwinScientificDiagramCard(
    diagramJson: String,
    modifier: Modifier = Modifier
) {
    val diagram = remember(diagramJson) { TwinDiagramSpec.parse(diagramJson) }
    if (diagram == null) {
        Spacer(Modifier.height(0.dp))
        return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(236.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFCFDFF),
        border = BorderStroke(1.dp, Color(0xFFDCE4F0))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val widthPx = size.width
            val heightPx = size.height
            if (widthPx <= 8f || heightPx <= 8f) return@Canvas

            val pad = 14.dp.toPx()
            val unit = minOf(widthPx - 2f * pad, heightPx - 2f * pad).coerceAtLeast(1f)
            val offsetX = (widthPx - unit) / 2f
            val offsetY = (heightPx - unit) / 2f
            fun point(x: Float, y: Float) = Offset(offsetX + x * unit, offsetY + y * unit)

            val navyInk = Color(0xFF172554)
            val curveBlue = Color(0xFF1D4ED8)
            val helperSlate = Color(0xFF475569)
            val baseStroke = 2.15.dp.toPx()
            val helperDash = PathEffect.dashPathEffect(
                floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                0f
            )

            // 1. Subtle coordinate grid when kind is graph or coordinate
            if (diagram.kind == "graph" || diagram.kind == "coordinate") {
                val minorGridColor = Color(0xFFEDF2F9)
                val majorGridColor = Color(0xFFDCE5F2)
                for (step in 0..10) {
                    val f = step / 10f
                    val gx = offsetX + f * unit
                    val gy = offsetY + f * unit
                    val col = if (step == 5) majorGridColor else minorGridColor
                    val w = if (step == 5) 1.15.dp.toPx() else 0.85.dp.toPx()
                    drawLine(col, Offset(gx, offsetY), Offset(gx, offsetY + unit), strokeWidth = w)
                    drawLine(col, Offset(offsetX, gy), Offset(offsetX + unit, gy), strokeWidth = w)
                }
            }

            // 2. Shaded polygons with soft pastel fill
            val vennPastels = listOf(
                Color(0xFFDBEAFE).copy(alpha = 0.45f),
                Color(0xFFFEF3C7).copy(alpha = 0.45f),
                Color(0xFFDCFCE7).copy(alpha = 0.45f)
            )
            if (diagram.polygons.isNotEmpty()) {
                diagram.polygons.forEach { polygon ->
                    val path = Path()
                    polygon.points.forEachIndexed { idx, (px, py) ->
                        val p = point(px, py)
                        if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    path.close()
                    val fill = parseSafeComposeHexColor(
                        hex = polygon.fillHex,
                        defaultColor = Color(0xFFE8F1FF).copy(alpha = 0.65f)
                    )
                    drawPath(path = path, color = fill)
                    drawPath(
                        path = path,
                        color = navyInk.copy(alpha = 0.35f),
                        style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
                    )
                }
            } else if (diagram.kind == "triangle" && diagram.lines.size >= 3) {
                extractClosedTriangleVertices(diagram)?.let { triPts ->
                    val path = Path().apply {
                        val p0 = point(triPts[0].first, triPts[0].second)
                        val p1 = point(triPts[1].first, triPts[1].second)
                        val p2 = point(triPts[2].first, triPts[2].second)
                        moveTo(p0.x, p0.y)
                        lineTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        close()
                    }
                    drawPath(path, Color(0xFFEEF5FF).copy(alpha = 0.55f))
                }
            }

            // 3. Circles (with Venn pastel fills or optional fillHex + center mark)
            diagram.circles.forEachIndexed { index, circle ->
                val center = point(circle.cx, circle.cy)
                val radiusPx = circle.radius * unit
                val fillColor = when {
                    circle.fillHex.isNotBlank() -> parseSafeComposeHexColor(
                        circle.fillHex,
                        Color(0xFFEAF2FF).copy(alpha = 0.45f)
                    )
                    diagram.kind == "venn" -> vennPastels[index % vennPastels.size]
                    diagram.kind == "circle" && diagram.circles.size == 1 ->
                        Color(0xFFF0F6FF).copy(alpha = 0.42f)
                    else -> Color.Transparent
                }
                if (fillColor != Color.Transparent) {
                    drawCircle(color = fillColor, radius = radiusPx, center = center)
                }
                drawCircle(
                    color = navyInk,
                    radius = radiusPx,
                    center = center,
                    style = Stroke(
                        width = baseStroke,
                        pathEffect = if (circle.dashed) helperDash else null
                    )
                )
                if (diagram.kind == "circle" && diagram.circles.size == 1) {
                    drawCircle(color = navyInk, radius = 2.2.dp.toPx(), center = center)
                }
            }

            // 4. Angle arcs (pastel sector highlight + crisp arc stroke)
            diagram.arcs.forEach { arc ->
                val center = point(arc.cx, arc.cy)
                val rPx = arc.radius * unit
                val topLeft = Offset(center.x - rPx, center.y - rPx)
                val arcSize = Size(rPx * 2f, rPx * 2f)
                drawArc(
                    color = Color(0xFFFEF3C7).copy(alpha = 0.62f),
                    startAngle = arc.startDeg,
                    sweepAngle = arc.sweepDeg,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawArc(
                    color = Color(0xFFD97706),
                    startAngle = arc.startDeg,
                    sweepAngle = arc.sweepDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 5. Right-angle `∟` squares with classic Turkish textbook center dot
            diagram.rightAngles.forEach { ra ->
                drawRightAngleMarker(
                    v = point(ra.vx, ra.vy),
                    a = point(ra.ax, ra.ay),
                    b = point(ra.bx, ra.by),
                    ink = navyInk
                )
            }

            // 6. Smooth anti-aliased nonlinear curves
            diagram.curves.forEach { curve ->
                val screenPts = curve.points.map { (cx, cy) -> point(cx, cy) }
                val path = buildCatmullRomCurvePath(screenPts)
                val strokeColor = if (diagram.kind == "graph" || diagram.kind == "coordinate") {
                    curveBlue
                } else {
                    navyInk
                }
                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (curve.dashed) helperDash else null
                    )
                )
            }

            // 7. Lines, dashed helper lines, equal-side tick marks, and arrowheads
            diagram.lines.forEach { line ->
                val from = point(line.x1, line.y1)
                val to = point(line.x2, line.y2)
                val lineColor = if (line.dashed) helperSlate else navyInk
                val lineWidth = if (line.dashed) 1.65.dp.toPx() else baseStroke
                drawLine(
                    color = lineColor,
                    start = from,
                    end = to,
                    strokeWidth = lineWidth,
                    cap = StrokeCap.Round,
                    pathEffect = if (line.dashed) helperDash else null
                )
                if (line.tickCount > 0) {
                    drawSegmentTickMarks(from, to, line.tickCount, navyInk)
                }
                if (line.arrow) {
                    drawCrispArrowHead(from, to, lineColor)
                }
            }

            // Number-line tick marks along primary axis when kind == "numberline"
            if (diagram.kind == "numberline" && diagram.lines.isNotEmpty()) {
                val mainAxis = diagram.lines.first()
                val a = point(mainAxis.x1, mainAxis.y1)
                val b = point(mainAxis.x2, mainAxis.y2)
                diagram.labels.forEach { lbl ->
                    val lx = offsetX + lbl.x * unit
                    if (lx in min(a.x, b.x)..max(a.x, b.x)) {
                        val axisY = a.y + (b.y - a.y) *
                            ((lx - a.x) / (b.x - a.x).let { if (kotlin.math.abs(it) < 1e-4f) 1f else it })
                                .coerceIn(0f, 1f)
                        drawLine(
                            color = navyInk,
                            start = Offset(lx, axisY - 4.5.dp.toPx()),
                            end = Offset(lx, axisY + 4.5.dp.toPx()),
                            strokeWidth = 1.7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // 8. Collision-avoiding pill-backed text labels
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(15, 23, 42)
                textAlign = Paint.Align.CENTER
                textSize = 12.8.sp.toPx()
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val formattedLabels = diagram.labels.map { lbl ->
                val cleanText = formatDiagramLabelText(lbl.text)
                val pos = point(lbl.x, lbl.y)
                val textWidth = max(labelPaint.measureText(cleanText), 10.dp.toPx())
                val textHeight = labelPaint.descent() - labelPaint.ascent()
                DiagramLabelBox(
                    text = cleanText,
                    cx = pos.x,
                    cy = pos.y,
                    width = textWidth + 9.dp.toPx(),
                    height = textHeight + 5.dp.toPx()
                )
            }
            val resolvedLabels = resolveDiagramLabelCollisions(
                boxes = formattedLabels,
                canvasWidth = widthPx,
                canvasHeight = heightPx,
                margin = 3.dp.toPx()
            )
            resolvedLabels.forEach { box ->
                val pillTopLeft = Offset(box.cx - box.width / 2f, box.cy - box.height / 2f)
                val pillSize = Size(box.width, box.height)
                val pillRadius = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx())
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.90f),
                    topLeft = pillTopLeft,
                    size = pillSize,
                    cornerRadius = pillRadius
                )
                drawRoundRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = pillTopLeft,
                    size = pillSize,
                    cornerRadius = pillRadius,
                    style = Stroke(width = 0.85.dp.toPx())
                )
                drawContext.canvas.nativeCanvas.drawText(
                    box.text,
                    box.cx,
                    box.cy - (labelPaint.ascent() + labelPaint.descent()) / 2f,
                    labelPaint
                )
            }
        }
    }
}

internal data class DiagramLabelBox(
    val text: String,
    val cx: Float,
    val cy: Float,
    val width: Float,
    val height: Float
)

internal fun resolveDiagramLabelCollisions(
    boxes: List<DiagramLabelBox>,
    canvasWidth: Float,
    canvasHeight: Float,
    margin: Float = 4f
): List<DiagramLabelBox> {
    if (boxes.isEmpty()) return emptyList()
    val xs = FloatArray(boxes.size) { i ->
        val halfW = boxes[i].width / 2f
        boxes[i].cx.coerceIn(
            min(halfW + margin, canvasWidth / 2f),
            max(canvasWidth - halfW - margin, canvasWidth / 2f)
        )
    }
    val ys = FloatArray(boxes.size) { i ->
        val halfH = boxes[i].height / 2f
        boxes[i].cy.coerceIn(
            min(halfH + margin, canvasHeight / 2f),
            max(canvasHeight - halfH - margin, canvasHeight / 2f)
        )
    }

    repeat(10) {
        for (i in boxes.indices) {
            for (j in i + 1 until boxes.size) {
                val minDx = (boxes[i].width + boxes[j].width) / 2f + 2f
                val minDy = (boxes[i].height + boxes[j].height) / 2f + 2f
                val dx = xs[j] - xs[i]
                val dy = ys[j] - ys[i]
                val overlapX = minDx - kotlin.math.abs(dx)
                val overlapY = minDy - kotlin.math.abs(dy)
                if (overlapX > 0f && overlapY > 0f) {
                    if (overlapX < overlapY) {
                        val dir = if (dx >= 0f) 1f else -1f
                        val push = overlapX * 0.52f
                        xs[i] -= dir * push
                        xs[j] += dir * push
                    } else {
                        val dir = if (dy >= 0f) 1f else -1f
                        val push = overlapY * 0.52f
                        ys[i] -= dir * push
                        ys[j] += dir * push
                    }
                }
            }
        }
        for (i in boxes.indices) {
            val halfW = boxes[i].width / 2f
            val halfH = boxes[i].height / 2f
            xs[i] = xs[i].coerceIn(
                min(halfW + margin, canvasWidth / 2f),
                max(canvasWidth - halfW - margin, canvasWidth / 2f)
            )
            ys[i] = ys[i].coerceIn(
                min(halfH + margin, canvasHeight / 2f),
                max(canvasHeight - halfH - margin, canvasHeight / 2f)
            )
        }
    }

    return boxes.mapIndexed { idx, b ->
        b.copy(cx = xs[idx], cy = ys[idx])
    }
}

private fun DrawScope.drawRightAngleMarker(
    v: Offset,
    a: Offset,
    b: Offset,
    ink: Color
) {
    val daX = a.x - v.x
    val daY = a.y - v.y
    val dbX = b.x - v.x
    val dbY = b.y - v.y
    val lenA = hypot(daX.toDouble(), daY.toDouble()).toFloat()
    val lenB = hypot(dbX.toDouble(), dbY.toDouble()).toFloat()
    if (lenA < 2f || lenB < 2f) return
    val sq = minOf(13.dp.toPx(), lenA * 0.26f, lenB * 0.26f).coerceAtLeast(6.dp.toPx())
    val uxA = daX / lenA
    val uyA = daY / lenA
    val uxB = dbX / lenB
    val uyB = dbY / lenB

    val p1 = Offset(v.x + uxA * sq, v.y + uyA * sq)
    val corner = Offset(v.x + (uxA + uxB) * sq, v.y + (uyA + uyB) * sq)
    val p2 = Offset(v.x + uxB * sq, v.y + uyB * sq)

    val fillPath = Path().apply {
        moveTo(v.x, v.y)
        lineTo(p1.x, p1.y)
        lineTo(corner.x, corner.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(fillPath, Color(0xFFE0E7FF).copy(alpha = 0.68f))

    val strokePath = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(corner.x, corner.y)
        lineTo(p2.x, p2.y)
    }
    drawPath(
        path = strokePath,
        color = ink,
        style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter)
    )
    val dotCenter = Offset(
        v.x + (uxA + uxB) * (sq * 0.48f),
        v.y + (uyA + uyB) * (sq * 0.48f)
    )
    drawCircle(color = ink, radius = 1.55.dp.toPx(), center = dotCenter)
}

private fun DrawScope.drawCrispArrowHead(from: Offset, to: Offset, color: Color) {
    val theta = atan2(to.y - from.y, to.x - from.x)
    val wing = 9.5.dp.toPx()
    val halfAngle = 0.46f
    val left = Offset(
        to.x - wing * cos(theta - halfAngle),
        to.y - wing * sin(theta - halfAngle)
    )
    val right = Offset(
        to.x - wing * cos(theta + halfAngle),
        to.y - wing * sin(theta + halfAngle)
    )
    val head = Path().apply {
        moveTo(to.x, to.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(head, color = color)
    drawPath(head, color = color, style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawSegmentTickMarks(
    from: Offset,
    to: Offset,
    count: Int,
    color: Color
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (len < 12f) return
    val ux = dx / len
    val uy = dy / len
    val nx = -uy
    val ny = ux
    val midX = (from.x + to.x) * 0.5f
    val midY = (from.y + to.y) * 0.5f
    val spacing = 3.6.dp.toPx()
    val halfTick = 4.5.dp.toPx()
    val startShift = -(count - 1) * 0.5f * spacing
    for (i in 0 until count) {
        val shift = startShift + i * spacing
        val cx = midX + ux * shift
        val cy = midY + uy * shift
        drawLine(
            color = color,
            start = Offset(cx - nx * halfTick, cy - ny * halfTick),
            end = Offset(cx + nx * halfTick, cy + ny * halfTick),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun buildCatmullRomCurvePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path
    if (points.size == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]
        val cp1x = p1.x + (p2.x - p0.x) / 6f
        val cp1y = p1.y + (p2.y - p0.y) / 6f
        val cp2x = p2.x - (p3.x - p1.x) / 6f
        val cp2y = p2.y - (p3.y - p1.y) / 6f
        path.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
    }
    return path
}

private fun extractClosedTriangleVertices(diagram: TwinDiagramSpec): List<Pair<Float, Float>>? {
    if (diagram.lines.size < 3) return null
    val rawPts = diagram.lines.take(3).flatMap {
        listOf(it.x1 to it.y1, it.x2 to it.y2)
    }
    val clusters = mutableListOf<Pair<Float, Float>>()
    for (pt in rawPts) {
        if (clusters.none { c ->
                hypot((c.first - pt.first).toDouble(), (c.second - pt.second).toDouble()) < 0.025
            }
        ) {
            clusters += pt
        }
    }
    return clusters.takeIf { it.size == 3 }
}

private fun parseSafeComposeHexColor(hex: String, defaultColor: Color): Color {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.isEmpty()) return defaultColor
    return runCatching {
        when (cleaned.length) {
            6 -> {
                val rgb = cleaned.toLong(16)
                Color(
                    red = ((rgb shr 16) and 0xFF) / 255f,
                    green = ((rgb shr 8) and 0xFF) / 255f,
                    blue = (rgb and 0xFF) / 255f,
                    alpha = 0.62f
                )
            }
            8 -> {
                val argb = cleaned.toLong(16)
                Color(
                    alpha = ((argb shr 24) and 0xFF) / 255f,
                    red = ((argb shr 16) and 0xFF) / 255f,
                    green = ((argb shr 8) and 0xFF) / 255f,
                    blue = (argb and 0xFF) / 255f
                )
            }
            else -> defaultColor
        }
    }.getOrDefault(defaultColor)
}

// =============================================================================
// RICH MATH PARSER & ANNOTATED STRING BUILDER
// =============================================================================

private val latexSymbolReplacements = listOf(
    "\\alpha" to "α",
    "\\beta" to "β",
    "\\gamma" to "γ",
    "\\delta" to "δ",
    "\\Delta" to "Δ",
    "\\epsilon" to "ε",
    "\\theta" to "θ",
    "\\lambda" to "λ",
    "\\mu" to "μ",
    "\\pi" to "π",
    "\\sigma" to "σ",
    "\\phi" to "φ",
    "\\omega" to "ω",
    "\\Omega" to "Ω",
    "\\cdot" to "·",
    "\\times" to "×",
    "\\div" to "÷",
    "\\pm" to "±",
    "\\mp" to "∓",
    "\\leq" to "≤",
    "\\le" to "≤",
    "\\geq" to "≥",
    "\\ge" to "≥",
    "\\neq" to "≠",
    "\\ne" to "≠",
    "\\approx" to "≈",
    "\\equiv" to "≡",
    "\\infty" to "∞",
    "\\rightarrow" to "→",
    "\\to" to "→",
    "\\Rightarrow" to "⇒",
    "\\leftrightarrow" to "↔",
    "\\in" to "∈",
    "\\notin" to "∉",
    "\\subseteq" to "⊆",
    "\\subset" to "⊂",
    "\\cup" to "∪",
    "\\cap" to "∩",
    "\\emptyset" to "∅",
    "\\perp" to "⊥",
    "\\parallel" to "∥",
    "\\angle" to "∠",
    "\\triangle" to "△",
    "\\int" to "∫",
    "\\sum" to "∑",
    "\\degree" to "°",
    "^\\circ" to "°"
)

private val inlineDollarMathRegex = Regex("""\$([^\$\n]+)\$""")
private val romanPremiseLineRegex = Regex("""(?m)(?:^|\n)(\s*)(I{1,3}|IV|V)(\.)(\s+)""")
private val inlineRomanPremiseRegex = Regex("""(\s)(I{1,3}|IV|V)(\.\s+)(?=[A-ZÇĞİÖŞÜ0-9(\[])""")
private val negativeEmphasisRegex = Regex(
    """\b(yanlıştır|olamaz|değildir|kesinlikle|her\s+zaman)\b""",
    RegexOption.IGNORE_CASE
)

internal fun formatDiagramLabelText(raw: String): String {
    var s = normalizeMathSymbolsAndStructures(raw)
        .replace(FRAC_START_MARKER.toString(), "")
        .replace(FRAC_MID_MARKER.toString(), "/")
        .replace(FRAC_END_MARKER.toString(), "")
    s = s.replace(Regex("""\^\{?2\}?"""), "²")
        .replace(Regex("""\^\{?3\}?"""), "³")
        .replace(Regex("""_\{?0\}?"""), "₀")
        .replace(Regex("""_\{?1\}?"""), "₁")
        .replace(Regex("""_\{?2\}?"""), "₂")
        .replace(Regex("""_\{?3\}?"""), "₃")
    return s
}

private fun extractBalancedBraceGroup(source: String, openBraceIndex: Int): Pair<String, Int>? {
    if (openBraceIndex !in source.indices || source[openBraceIndex] != '{') return null
    var depth = 0
    val sb = StringBuilder()
    for (i in openBraceIndex until source.length) {
        val ch = source[i]
        if (ch == '{') {
            if (depth > 0) sb.append(ch)
            depth++
        } else if (ch == '}') {
            depth--
            if (depth == 0) return sb.toString() to (i + 1)
            sb.append(ch)
        } else {
            sb.append(ch)
        }
    }
    return null
}

private const val FRAC_START_MARKER = '\uFFF9'
private const val FRAC_MID_MARKER = '\uFFFA'
private const val FRAC_END_MARKER = '\uFFFB'

private fun replaceLatexFractionsAndRoots(input: String): String {
    var current = input
    repeat(4) {
        val sb = StringBuilder(current.length)
        var i = 0
        var changed = false
        while (i < current.length) {
            if (current.startsWith("\\frac", i) || current.startsWith("\\dfrac", i)) {
                val cmdLen = if (current.startsWith("\\dfrac", i)) 6 else 5
                var cursor = i + cmdLen
                while (cursor < current.length && current[cursor] == ' ') cursor++
                val numGroup = extractBalancedBraceGroup(current, cursor)
                if (numGroup != null) {
                    var denCursor = numGroup.second
                    while (denCursor < current.length && current[denCursor] == ' ') denCursor++
                    val denGroup = extractBalancedBraceGroup(current, denCursor)
                    if (denGroup != null) {
                        val num = numGroup.first.trim()
                        val den = denGroup.first.trim()
                        val numWrapped = if (needsFractionParens(num)) "($num)" else num
                        val denWrapped = if (needsFractionParens(den)) "($den)" else den
                        sb.append(FRAC_START_MARKER)
                            .append(numWrapped)
                            .append(FRAC_MID_MARKER)
                            .append(denWrapped)
                            .append(FRAC_END_MARKER)
                        i = denGroup.second
                        changed = true
                        continue
                    }
                }
            } else if (current.startsWith("\\sqrt", i)) {
                var cursor = i + 5
                var rootSymbol = "√"
                if (cursor < current.length && current[cursor] == '[') {
                    val closeBracket = current.indexOf(']', cursor + 1)
                    if (closeBracket > cursor) {
                        val rootDeg = current.substring(cursor + 1, closeBracket).trim()
                        rootSymbol = when (rootDeg) {
                            "3" -> "∛"
                            "4" -> "∜"
                            else -> "${rootDeg}√"
                        }
                        cursor = closeBracket + 1
                    }
                }
                while (cursor < current.length && current[cursor] == ' ') cursor++
                val radGroup = extractBalancedBraceGroup(current, cursor)
                if (radGroup != null) {
                    val rad = radGroup.first.trim()
                    val wrapped = if (needsRadicalParens(rad)) "$rootSymbol($rad)" else "$rootSymbol$rad"
                    sb.append(wrapped)
                    i = radGroup.second
                    changed = true
                    continue
                }
            }
            sb.append(current[i])
            i++
        }
        current = sb.toString()
        if (!changed) return current
    }
    return current
}

private fun needsFractionParens(expr: String): Boolean =
    expr.length > 1 && expr.any { it == '+' || it == '-' || it == ' ' } &&
        !(expr.startsWith("(") && expr.endsWith(")"))

private fun needsRadicalParens(expr: String): Boolean =
    expr.any { it == '+' || it == '-' || it == '/' || it == ' ' } &&
        !(expr.startsWith("(") && expr.endsWith(")"))

private fun normalizeMathSymbolsAndStructures(raw: String): String {
    if (raw.isEmpty()) return raw
    var s = raw
        .replace("\\(", "")
        .replace("\\)", "")
        .replace("\\[", "")
        .replace("\\]", "")
        .replace("\\left(", "(")
        .replace("\\right)", ")")
        .replace("\\left[", "[")
        .replace("\\right]", "]")
        .replace("\\left|", "|")
        .replace("\\right|", "|")
    s = inlineDollarMathRegex.replace(s) { it.groupValues[1] }
    s = replaceLatexFractionsAndRoots(s)
    // Sort longer commands first (e.g. \subseteq before \subset, \notin before \in)
    for ((cmd, sym) in latexSymbolReplacements.sortedByDescending { it.first.length }) {
        if (s.contains(cmd)) {
            s = s.replace(cmd, sym)
        }
    }
    s = s.replace("<->", "↔")
        .replace("->", "→")
        .replace("=>", "⇒")
        .replace("<=", "≤")
        .replace(">=", "≥")
        .replace("!=", "≠")
    return s
}

internal fun buildTwinMathAnnotatedString(
    raw: String,
    baseFontSize: TextUnit = 14.5.sp,
    primaryColor: Color = Color(0xFF1E293B)
): AnnotatedString {
    if (raw.isEmpty()) return AnnotatedString("")
    val normalized = normalizeMathSymbolsAndStructures(raw)
    val scriptFontSize = baseFontSize * 0.74f
    val superStyle = SpanStyle(
        baselineShift = BaselineShift.Superscript,
        fontSize = scriptFontSize,
        fontWeight = FontWeight.SemiBold
    )
    val subStyle = SpanStyle(
        baselineShift = BaselineShift.Subscript,
        fontSize = scriptFontSize,
        fontWeight = FontWeight.SemiBold
    )
    val fractionNumStyle = SpanStyle(
        baselineShift = BaselineShift(0.16f),
        fontSize = baseFontSize * 0.85f,
        fontWeight = FontWeight.SemiBold
    )
    val fractionDenStyle = SpanStyle(
        baselineShift = BaselineShift(-0.10f),
        fontSize = baseFontSize * 0.85f,
        fontWeight = FontWeight.SemiBold
    )
    val fractionSlashStyle = SpanStyle(
        fontWeight = FontWeight.Bold,
        color = primaryColor.copy(alpha = 0.90f)
    )

    data class StyleRange(val start: Int, val end: Int, val style: SpanStyle)
    val spans = mutableListOf<StyleRange>()
    val plainOut = StringBuilder(normalized.length)
    val fracNumStarts = ArrayDeque<Int>()
    val fracDenStarts = ArrayDeque<Int>()

    var i = 0
    while (i < normalized.length) {
        val ch = normalized[i]
        if (ch == FRAC_START_MARKER) {
            fracNumStarts.addLast(plainOut.length)
            i++
            continue
        }
        if (ch == FRAC_MID_MARKER) {
            val numStart = fracNumStarts.removeLastOrNull()
            if (numStart != null && plainOut.length > numStart) {
                spans += StyleRange(numStart, plainOut.length, fractionNumStyle)
            }
            val slashPos = plainOut.length
            plainOut.append('/')
            spans += StyleRange(slashPos, slashPos + 1, fractionSlashStyle)
            fracDenStarts.addLast(plainOut.length)
            i++
            continue
        }
        if (ch == FRAC_END_MARKER) {
            val denStart = fracDenStarts.removeLastOrNull()
            if (denStart != null && plainOut.length > denStart) {
                spans += StyleRange(denStart, plainOut.length, fractionDenStyle)
            }
            i++
            continue
        }
        if ((ch == '^' || ch == '_') && plainOut.isNotEmpty() && isMathBaseChar(plainOut.last())) {
            val isSuper = ch == '^'
            val style = if (isSuper) superStyle else subStyle
            if (i + 1 < normalized.length && normalized[i + 1] == '{') {
                val braced = extractBalancedBraceGroup(normalized, i + 1)
                if (braced != null && braced.first.isNotEmpty()) {
                    val cleanInner = braced.first
                        .replace(FRAC_START_MARKER.toString(), "")
                        .replace(FRAC_MID_MARKER.toString(), "/")
                        .replace(FRAC_END_MARKER.toString(), "")
                    val startOut = plainOut.length
                    plainOut.append(cleanInner)
                    spans += StyleRange(startOut, plainOut.length, style)
                    i = braced.second
                    continue
                }
            } else if (i + 1 < normalized.length) {
                val tokenEnd = scanUnbracedScriptToken(normalized, i + 1, isSuper)
                if (tokenEnd > i + 1) {
                    val token = normalized.substring(i + 1, tokenEnd)
                    val startOut = plainOut.length
                    plainOut.append(token)
                    spans += StyleRange(startOut, plainOut.length, style)
                    i = tokenEnd
                    continue
                }
            }
        }
        plainOut.append(ch)
        i++
    }

    val finalText = plainOut.toString()
    val premiseStyle = SpanStyle(
        fontWeight = FontWeight.ExtraBold,
        color = Color(0xFF1E3A8A)
    )
    romanPremiseLineRegex.findAll(finalText).forEach { match ->
        val romanRange = match.groups[2]?.range
        val dotRange = match.groups[3]?.range
        if (romanRange != null && dotRange != null) {
            spans += StyleRange(romanRange.first, dotRange.last + 1, premiseStyle)
        }
    }
    inlineRomanPremiseRegex.findAll(finalText).forEach { match ->
        val romanRange = match.groups[2]?.range
        if (romanRange != null) {
            spans += StyleRange(romanRange.first, romanRange.last + 2, premiseStyle)
        }
    }
    val emphasisStyle = SpanStyle(
        fontWeight = FontWeight.ExtraBold,
        textDecoration = TextDecoration.Underline
    )
    negativeEmphasisRegex.findAll(finalText).forEach { match ->
        spans += StyleRange(match.range.first, match.range.last + 1, emphasisStyle)
    }

    return buildAnnotatedString {
        append(finalText)
        for (span in spans) {
            if (span.start in 0 until span.end && span.end <= finalText.length) {
                addStyle(span.style, span.start, span.end)
            }
        }
    }
}

private fun isMathBaseChar(c: Char): Boolean =
    c.isLetterOrDigit() || c == ')' || c == ']' || c == '|'

private fun scanUnbracedScriptToken(s: String, start: Int, isSuper: Boolean): Int {
    if (start >= s.length) return start
    var idx = start
    if (isSuper && (s[idx] == '+' || s[idx] == '-')) {
        if (idx + 1 < s.length && s[idx + 1].isDigit()) {
            idx++
            while (idx < s.length && s[idx].isDigit()) idx++
            return idx
        }
        // Handle H^+ or OH^- ion charge superscripts
        if (idx + 1 >= s.length || !s[idx + 1].isLetterOrDigit()) {
            return idx + 1
        }
    }
    if (s[idx].isDigit()) {
        while (idx < s.length && s[idx].isDigit()) idx++
        return idx
    }
    if (s[idx].isLetter()) {
        // Avoid turning snake_case words like `twin_answer_btn` into subscripts:
        // only subscript a single math index letter (`n`, `k`, `i`, `j`, `x`, `A`, `B`, `0`)
        // when NOT followed by multiple letters!
        var endLetters = idx
        while (endLetters < s.length && (s[endLetters].isLetterOrDigit() || s[endLetters] == '_')) {
            endLetters++
        }
        val runLen = endLetters - idx
        return if (runLen == 1) idx + 1 else start
    }
    return start
}
