package com.example.viewmodel

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

/**
 * A small, bounded and renderer-independent diagram language for generated twins.
 *
 * Every coordinate is relative to the question figure (0..1). No remote SVG/HTML,
 * arbitrary code, external image URL, or PDF is accepted from an AI response.
 * Unsupported visual formats fail closed rather than displaying an invented figure.
 *
 * This validator proves the *drawing payload* is renderable, not that the geometry
 * is mathematically true. A separate blind question/diagram review is mandatory.
 */
internal data class TwinDiagramLine(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val arrow: Boolean = false,
    val dashed: Boolean = false,
    val tickCount: Int = 0
)

internal data class TwinDiagramCircle(
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val dashed: Boolean = false,
    val fillHex: String = ""
)

internal data class TwinDiagramLabel(
    val x: Float,
    val y: Float,
    val text: String
)

internal data class TwinDiagramCurve(
    val points: List<Pair<Float, Float>>,
    val dashed: Boolean = false
)

internal data class TwinDiagramPolygon(
    val points: List<Pair<Float, Float>>,
    val fillHex: String = ""
)

internal data class TwinDiagramArc(
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val startDeg: Float,
    val sweepDeg: Float
)

internal data class TwinDiagramRightAngle(
    val vx: Float,
    val vy: Float,
    val ax: Float,
    val ay: Float,
    val bx: Float,
    val by: Float
)

internal data class TwinDiagramSpec(
    val kind: String,
    val lines: List<TwinDiagramLine>,
    val circles: List<TwinDiagramCircle>,
    val labels: List<TwinDiagramLabel>,
    val curves: List<TwinDiagramCurve> = emptyList(),
    val polygons: List<TwinDiagramPolygon> = emptyList(),
    val arcs: List<TwinDiagramArc> = emptyList(),
    val rightAngles: List<TwinDiagramRightAngle> = emptyList()
) {
    companion object {
        private val kinds = setOf(
            "triangle",
            "circle",
            "graph",
            "vectors",
            "schematic",
            "table",
            "flowchart",
            "timeline",
            "polygon",
            "coordinate",
            "venn",
            "numberline",
            "optics",
            "circuit"
        )
        private val hexColorRegex = Regex("""^#?(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$""")

        fun supports(kind: String): Boolean = kind.trim().lowercase(Locale.ROOT) in kinds

        fun parse(raw: String): TwinDiagramSpec? = runCatching {
            if (raw.length !in 20..16000) return null
            val json = JSONObject(raw)
            val kind = json.optString("kind").trim().lowercase(Locale.ROOT)
            if (!supports(kind)) return null

            fun finite01(v: Double): Float {
                require(v.isFinite() && v in 0.0..1.0)
                return v.toFloat()
            }

            fun coordinate(o: JSONObject, key: String): Float =
                finite01(o.getDouble(key))

            fun array(name: String, max: Int): JSONArray {
                val a = json.optJSONArray(name) ?: JSONArray()
                require(a.length() <= max)
                return a
            }

            fun optionalHex(o: JSONObject, key: String = "fillHex"): String {
                val hex = o.optString(key, "").trim()
                if (hex.isEmpty()) return ""
                require(hexColorRegex.matches(hex))
                return if (hex.startsWith("#")) hex else "#$hex"
            }

            val linesArray = array("lines", 36)
            val lines = (0 until linesArray.length()).map { index ->
                val item = linesArray.getJSONObject(index)
                val x1 = coordinate(item, "x1")
                val y1 = coordinate(item, "y1")
                val x2 = coordinate(item, "x2")
                val y2 = coordinate(item, "y2")
                require(hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()) > .025)
                val ticks = item.optInt("ticks", item.optInt("tickCount", 0))
                require(ticks in 0..3)
                TwinDiagramLine(
                    x1 = x1,
                    y1 = y1,
                    x2 = x2,
                    y2 = y2,
                    arrow = item.optBoolean("arrow", false),
                    dashed = item.optBoolean("dashed", false),
                    tickCount = ticks
                )
            }

            val circlesArray = array("circles", 14)
            val circles = (0 until circlesArray.length()).map { index ->
                val item = circlesArray.getJSONObject(index)
                val cx = coordinate(item, "cx")
                val cy = coordinate(item, "cy")
                val radius = item.getDouble("radius")
                require(radius.isFinite() && radius in 0.015..0.42)
                require(cx - radius >= 0 && cx + radius <= 1)
                require(cy - radius >= 0 && cy + radius <= 1)
                TwinDiagramCircle(
                    cx = cx,
                    cy = cy,
                    radius = radius.toFloat(),
                    dashed = item.optBoolean("dashed", false),
                    fillHex = optionalHex(item)
                )
            }

            val labelsArray = array("labels", 28)
            val labels = (0 until labelsArray.length()).map { index ->
                val item = labelsArray.getJSONObject(index)
                val text = item.getString("text").trim()
                require(text.isNotBlank() && text.length <= 28)
                require(!text.any { it.isISOControl() })
                TwinDiagramLabel(coordinate(item, "x"), coordinate(item, "y"), text)
            }

            val curveArray = array("paths", 10)
            val curves = (0 until curveArray.length()).map { index ->
                val item = curveArray.getJSONObject(index)
                val pointsArray = item.getJSONArray("points")
                require(pointsArray.length() in 3..64)
                val points = (0 until pointsArray.length()).map { position ->
                    val point = pointsArray.getJSONObject(position)
                    coordinate(point, "x") to coordinate(point, "y")
                }
                // A curve must not be an array of repeated / invisible points.
                require(points.zipWithNext().count { (a, b) ->
                    hypot(
                        (a.first - b.first).toDouble(),
                        (a.second - b.second).toDouble()
                    ) > .004
                } >= 2)
                TwinDiagramCurve(
                    points = points,
                    dashed = item.optBoolean("dashed", false)
                )
            }

            val polygonsArray = array("polygons", 12)
            val polygons = (0 until polygonsArray.length()).map { index ->
                val item = polygonsArray.getJSONObject(index)
                val pointsArray = item.getJSONArray("points")
                require(pointsArray.length() in 3..24)
                val points = (0 until pointsArray.length()).map { position ->
                    val point = pointsArray.getJSONObject(position)
                    coordinate(point, "x") to coordinate(point, "y")
                }
                val closedPairs = points.zipWithNext() + (points.last() to points.first())
                require(closedPairs.count { (a, b) ->
                    hypot(
                        (a.first - b.first).toDouble(),
                        (a.second - b.second).toDouble()
                    ) > .015
                } >= 3)
                TwinDiagramPolygon(
                    points = points,
                    fillHex = optionalHex(item)
                )
            }

            val arcsArray = array("arcs", 16)
            val arcs = (0 until arcsArray.length()).map { index ->
                val item = arcsArray.getJSONObject(index)
                val cx = coordinate(item, "cx")
                val cy = coordinate(item, "cy")
                val radius = item.getDouble("radius")
                val startDeg = item.getDouble("startDeg")
                val sweepDeg = item.getDouble("sweepDeg")
                require(radius.isFinite() && radius in 0.01..0.48)
                require(startDeg.isFinite() && startDeg in -720.0..720.0)
                require(sweepDeg.isFinite() && sweepDeg in -360.0..360.0 && abs(sweepDeg) >= 1.0)
                TwinDiagramArc(
                    cx = cx,
                    cy = cy,
                    radius = radius.toFloat(),
                    startDeg = startDeg.toFloat(),
                    sweepDeg = sweepDeg.toFloat()
                )
            }

            val rightAnglesArray = array("rightAngles", 12)
            val rightAngles = (0 until rightAnglesArray.length()).map { index ->
                val item = rightAnglesArray.getJSONObject(index)
                val vx = coordinate(item, "vx")
                val vy = coordinate(item, "vy")
                val ax = coordinate(item, "ax")
                val ay = coordinate(item, "ay")
                val bx = coordinate(item, "bx")
                val by = coordinate(item, "by")
                require(hypot((ax - vx).toDouble(), (ay - vy).toDouble()) > .015)
                require(hypot((bx - vx).toDouble(), (by - vy).toDouble()) > .015)
                TwinDiagramRightAngle(vx, vy, ax, ay, bx, by)
            }

            require(lines.size + circles.size + curves.size + polygons.size + arcs.size >= 1)
            require(labels.isNotEmpty())
            when (kind) {
                "triangle" -> require(lines.size >= 3 || polygons.any { it.points.size == 3 })
                "circle" -> require(circles.isNotEmpty())
                "graph" -> require(lines.size >= 2)
                "vectors" -> require(lines.any { it.arrow })
                "schematic" -> require(lines.size + circles.size + curves.size + polygons.size >= 2)
                "table" -> require(lines.size >= 4 && labels.size >= 4)
                "flowchart" -> require(
                    lines.size >= 2 && labels.size >= 2 && lines.any { it.arrow }
                )
                "timeline" -> require(lines.isNotEmpty() && labels.size >= 2)
                "polygon" -> require(lines.size >= 3 || polygons.isNotEmpty())
                "coordinate" -> require(lines.size >= 2)
                "venn" -> require(circles.size >= 2 && labels.size >= 2)
                "numberline" -> require(lines.isNotEmpty() && labels.size >= 2)
                "optics" -> require(lines.size >= 2)
                "circuit" -> require(lines.size >= 3)
            }
            TwinDiagramSpec(
                kind = kind,
                lines = lines,
                circles = circles,
                labels = labels,
                curves = curves,
                polygons = polygons,
                arcs = arcs,
                rightAngles = rightAngles
            )
        }.getOrNull()
    }
}
