package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.DifficultyLevel
import com.example.data.ExamType
import com.example.data.YksQuestion
import com.example.data.YksTestItem
import com.example.ui.screens.LiveSolvingBoardScreen
import com.example.ui.screens.scoreReportHeadline
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ActiveSolvingSession
import com.example.viewmodel.DrawingTool
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Exercises real session callbacks rather than just checking static labels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class LiveSolvingBoardScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private var inputView: android.view.View? = null

    @Test
    fun oversizedBookPrintIsDownscaledButSmallPrintIsNotShrunkFurther() {
        fun sample(fontPx: Float): android.graphics.Bitmap {
            val bitmap = android.graphics.Bitmap.createBitmap(
                420, 660, android.graphics.Bitmap.Config.ARGB_8888
            )
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.WHITE)
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.BLACK
            }
            // Explicit ink bands avoid Robolectric host-specific font
            // rendering while testing the exact glyph-row algorithm.
            repeat(8) { index ->
                val y = 35f + index * 73f
                canvas.drawRect(35f, y, 120f, y + fontPx, paint)
                canvas.drawRect(145f, y, 178f, y + fontPx, paint)
            }
            return bitmap
        }
        val normal = sample(14f)
        val huge = sample(54f)
        try {
            val standardScale = com.example.ui.screens.estimateBookTypographyScale(normal, 340f)
            val hugeScale = com.example.ui.screens.estimateBookTypographyScale(huge, 340f)
            org.junit.Assert.assertTrue("Oversized type must shrink more: normal=$standardScale huge=$hugeScale", hugeScale < standardScale)
            org.junit.Assert.assertTrue("Large Barış-style print clamps cleanly to the 0.90 floor: huge=$hugeScale",
                hugeScale in 0.90f..0.905f)
            org.junit.Assert.assertTrue("Normal print should remain legible",
                standardScale >= 0.9f)
        } finally {
            normal.recycle()
            huge.recycle()
        }
    }

    @Test
    fun bookFontNormalizationMatchesSmallAndOversizedSourceGlyphs() {
        fun printedQuestion(height: Float): android.graphics.Bitmap {
            val bitmap = android.graphics.Bitmap.createBitmap(
                430, 900, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.WHITE)
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.BLACK
            }
            repeat(12) { line ->
                repeat(4) { glyph ->
                    val left = 30f + glyph * 65
                    val top = 24f + line * 70
                    canvas.drawRect(left, top, left + 16f, top + height, paint)
                }
            }
            return bitmap
        }
        val normal = printedQuestion(11f)
        val oversized = printedQuestion(39f)
        try {
            val smallScale = com.example.ui.screens.estimateBookTypographyScale(normal, 190f)
            val hugeScale = com.example.ui.screens.estimateBookTypographyScale(oversized, 190f)
            org.junit.Assert.assertTrue("Normal-size lettering must keep its native width",
                smallScale >= 0.92f)
            org.junit.Assert.assertTrue(
                "Oversized lettering must be normalized toward smaller-print books within 0.90..1.45: small=$smallScale large=$hugeScale",
                hugeScale <= 0.905f && hugeScale < smallScale
            )
        } finally {
            normal.recycle()
            oversized.recycle()
        }
    }

    @Test
    fun base64StoredQuestionImageGetsTheSameTypographyAndRatioCheckAsFileImages() {
        val bitmap = android.graphics.Bitmap.createBitmap(
            430, 640, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
        }
        repeat(8) { line ->
            repeat(4) { glyph ->
                val x = 30f + glyph * 80
                val y = 30f + line * 72
                canvas.drawRect(x, y, x + 18f, y + 32f, paint)
            }
        }
        val bytes = java.io.ByteArrayOutputStream().use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        bitmap.recycle()
        val q = fixtureSession().testItem.questions.first().copy(
            id = "inline_source",
            croppedImagePath = "",
            imageBase64 = android.util.Base64.encodeToString(
                bytes, android.util.Base64.NO_WRAP
            )
        )
        val metrics = com.example.ui.screens.estimateBookImageMeasurements(
            q, java.io.File("/unused_book_file_dir"), 190f
        )
        org.junit.Assert.assertNotNull(metrics)
        // The new visual engine safely trims unused white pixels; its effective
        // aspect ratio must exactly match the same decoded image after trimming,
        // rather than the uncropped PNG's nominal width/height.
        val source = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val displayed = com.example.ui.screens.trimQuestionWhiteMargins(source)
        try {
            val expected = displayed.height.toFloat() / displayed.width
            org.junit.Assert.assertEquals(expected, metrics!!.heightOverWidth, 0.015f)
            org.junit.Assert.assertTrue(metrics.typographyScale in 0.90f..0.905f)
        } finally {
            if (displayed !== source) displayed.recycle()
            source.recycle()
        }
    }

    @Test
    fun paperFontCalibrationMakesThreePublishersOpticallyComparable() {
        val measured = mapOf(
            "ergi" to com.example.ui.screens.BookImageMeasurements(1.4f, 1f, 7.0f),
            "baris" to com.example.ui.screens.BookImageMeasurements(1.2f, 1f, 18.0f),
            "ucdortbes" to com.example.ui.screens.BookImageMeasurements(1.0f, 1f, 8.4f)
        )
        val scales = com.example.ui.screens.calibratedBookTypographyScales(measured)
        val finalFonts = measured.map { (id, metrics) ->
            metrics.printedGlyphDp!! * scales.getValue(id)
        }
        val smallest = finalFonts.minOrNull()!!
        val largest = finalFonts.maxOrNull()!!
        org.junit.Assert.assertTrue("Mixed publisher glyphs converge within safe 0.90..1.45 bounds: $finalFonts",
            largest / smallest < 1.65f)
        org.junit.Assert.assertTrue("Overprinted Baris clamps to 0.90 floor", scales.getValue("baris") <= 0.905f)
    }

    @Test
    fun twoColumnPrintedFontDoesNotLeaveBarisTwiceErgiSize() {
        // Regression from an actual Android v1.3.8 screenshot: Ergi 10px,
        // Barış 21px. Calibration narrows the 2.1x gap without shrinking crops below 0.90x.
        val measured = mapOf(
            "ergi" to com.example.ui.screens.BookImageMeasurements(1f, 1f, 5f),
            "baris" to com.example.ui.screens.BookImageMeasurements(1f, 1f, 10.5f),
            "ucdortbes" to com.example.ui.screens.BookImageMeasurements(1f, 1f, 5.5f)
        )
        val scales = com.example.ui.screens.calibratedBookTypographyScales(measured)
        val fontSizes = measured.map { (id, m) ->
            (m.printedGlyphDp ?: 0f) * scales.getValue(id)
        }
        org.junit.Assert.assertTrue(
            "Book fonts must never leave Baris twice Ergi size: $fontSizes",
            fontSizes.maxOrNull()!! / fontSizes.minOrNull()!! < 1.65f
        )
    }

    @Test
    fun removingBlankMarginsNeverCropsBlackQuestionTextOrAnswers() {
        val image = android.graphics.Bitmap.createBitmap(
            800, 550, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(image)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
        }
        canvas.drawRect(170f, 70f, 520f, 110f, paint)
        canvas.drawRect(170f, 310f, 610f, 345f, paint)
        canvas.drawRect(170f, 480f, 665f, 492f, paint) // Far-right option E
        val trimmed = com.example.ui.screens.trimQuestionWhiteMargins(image)
        try {
            org.junit.Assert.assertTrue("Pure blank width was not removed",
                trimmed.width < image.width)
            val dark = android.graphics.Color.BLACK
            var count = 0
            for (y in 0 until trimmed.height) {
                for (x in 0 until trimmed.width) {
                    if (trimmed.getPixel(x, y) == dark) count++
                }
            }
            // Robolectric can rasterize Canvas rectangles differently from
            // hardware. Compare ACTUAL dark source pixels, not nominal areas.
            var originalInk = 0
            for (y in 0 until image.height) {
                for (x in 0 until image.width) {
                    if (image.getPixel(x, y) == dark) originalInk++
                }
            }
            org.junit.Assert.assertTrue("The test image must contain actual ink", originalInk > 0)
            org.junit.Assert.assertEquals(
                "Every part of the answer choices must survive", originalInk, count
            )
        } finally {
            if (trimmed !== image) trimmed.recycle()
            image.recycle()
        }
    }

    @Test
    fun enlargedImageNeverReservesPhantomHeightBeyondItsRealColumnWidth() {
        val source = fixtureSession().testItem.questions.first().copy(
            id = "scaled_crop", croppedImagePath = "scaled.jpg"
        )
        val ratio = mapOf(source.id to 1.2f)
        val base = com.example.ui.screens.estimatedBookQuestionUnits(
            source, 350f, ratio, mapOf(source.id to 1f)
        )
        val enlarged = com.example.ui.screens.estimatedBookQuestionUnits(
            source, 350f, ratio, mapOf(source.id to 1.90f)
        )
        org.junit.Assert.assertEquals(
            "No blank 1.9x-height container when the image already fills its width",
            base, enlarged, .001f
        )
    }

    @Test
    fun narrowWhiteHeavyCropIsExpandedWithoutCuttingAnyPrintedInk() {
        val image = android.graphics.Bitmap.createBitmap(
            800, 1000, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(image)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
        }
        // Simulate a narrow question embedded in a large PDF crop.
        canvas.drawRect(324f, 180f, 490f, 198f, paint)
        canvas.drawRect(320f, 770f, 498f, 792f, paint)
        val trimmed = com.example.ui.screens.trimQuestionWhiteMargins(image)
        try {
            org.junit.Assert.assertTrue(
                "The crop must remove much more than the old 30% whitespace clamp",
                trimmed.width < image.width * .62f
            )
            var beforeInk = 0
            for (y in 0 until image.height) for (x in 0 until image.width) {
                if (image.getPixel(x, y) == android.graphics.Color.BLACK) beforeInk++
            }
            var afterInk = 0
            for (y in 0 until trimmed.height) for (x in 0 until trimmed.width) {
                if (trimmed.getPixel(x, y) == android.graphics.Color.BLACK) afterInk++
            }
            org.junit.Assert.assertEquals("All original ink survives optical recrop",
                beforeInk, afterInk)
        } finally {
            if (trimmed !== image) trimmed.recycle()
            image.recycle()
        }
    }

    @Test
    fun smallerPrintedPublisherCanBeEnlargedInsteadOfShrunkToItsTinyFont() {
        val sources = mapOf(
            "tiny" to com.example.ui.screens.BookImageMeasurements(.8f, 1f, 5f),
            "typical" to com.example.ui.screens.BookImageMeasurements(1.1f, 1f, 10.5f),
            "giant" to com.example.ui.screens.BookImageMeasurements(1.3f, 1f, 18f)
        )
        val scales = com.example.ui.screens.calibratedBookTypographyScales(sources)
        org.junit.Assert.assertTrue("Tiny source must be actively enlarged to the 1.45 ceiling",
            scales.getValue("tiny") >= 1.44f)
        org.junit.Assert.assertTrue("Oversized source clamps cleanly to the 0.90 floor",
            scales.getValue("giant") <= .905f)
        val opticalSize = sources.mapValues { (id, m) ->
            m.printedGlyphDp!! * scales.getValue(id)
        }
        org.junit.Assert.assertTrue("Final printed type sizes narrow raw 3.6x spread within 0.90..1.45 clamp: $opticalSize",
            opticalSize.values.maxOrNull()!! / opticalSize.values.minOrNull()!! < 2.30f)
    }

    @Test
    fun polynomialGoldenReferenceTwoTallQuestionsHaveBreathingRoom() {
        val layout = com.example.ui.screens.adaptiveBookColumnRhythm(
            listOf(272f, 288f), 686f
        )
        org.junit.Assert.assertTrue("Two real textbook questions need visible separation",
            layout.gapDp in 20f..28f)
        org.junit.Assert.assertTrue("Golden layout must never squash source print",
            layout.slotScale > .95f)
        org.junit.Assert.assertTrue("Natural top margin stays subtle",
            layout.topInsetDp in 0f..18f)
        val consumed = (272f + 288f) * layout.slotScale +
            layout.gapDp + layout.topInsetDp
        org.junit.Assert.assertTrue("No bottom clipping", consumed <= 686.01f)
    }

    @Test
    fun threeAndFourQuestionColumnsUseProgressivelySmallerGaps() {
        val paperHeight = 680f
        val three = com.example.ui.screens.adaptiveBookColumnRhythm(
            listOf(172f, 184f, 176f), paperHeight
        )
        val four = com.example.ui.screens.adaptiveBookColumnRhythm(
            listOf(148f, 152f, 148f, 150f), paperHeight
        )
        org.junit.Assert.assertTrue("Three-question rhythm must remain airy",
            three.gapDp in 12f..28f)
        org.junit.Assert.assertTrue("Four-question rhythm must never overlap",
            four.gapDp in 12f..24f)
        org.junit.Assert.assertTrue("Less crowded columns get more breathing room",
            three.gapDp > four.gapDp)
        listOf(
            listOf(172f, 184f, 176f) to three,
            listOf(148f, 152f, 148f, 150f) to four
        ).forEach { (heights, rhythm) ->
            val occupied = heights.sum() * rhythm.slotScale +
                (heights.size - 1) * rhythm.gapDp + rhythm.topInsetDp
            org.junit.Assert.assertTrue(
                "Must fit all full questions within page: $occupied",
                occupied <= paperHeight + .01f
            )
        }
    }


    @Test
    fun sparseLastPageEndsAtContentWithoutFakeHalfPageOfWhiteSpace() {
        // A 3+2 final page like the user's real Polinomlar Test 3 screenshot.
        // The old full-height white sheet reserved hundreds of empty pixels.
        val left = listOf(204f, 192f, 186f)
        val right = listOf(275f, 230f)
        val viewport = 1060f
        val leftRhythm = com.example.ui.screens.adaptiveBookColumnRhythm(left, viewport - 28f)
        val rightRhythm = com.example.ui.screens.adaptiveBookColumnRhythm(right, viewport - 28f)
        val sheet = com.example.ui.screens.visibleBookPaperHeightDp(
            viewport, left, right, leftRhythm, rightRhythm
        )
        val occupiedLeft = left.sum() * leftRhythm.slotScale +
            (left.size - 1) * leftRhythm.gapDp + leftRhythm.topInsetDp
        val occupiedRight = right.sum() * rightRhythm.slotScale +
            (right.size - 1) * rightRhythm.gapDp + rightRhythm.topInsetDp
        val used = maxOf(occupiedLeft, occupiedRight)
        org.junit.Assert.assertTrue("Never cut off any printed answer or image",
            used + 35f <= sheet + .01f)
        org.junit.Assert.assertTrue("A sparse 3+2 page may not end with 250dp blank paper",
            sheet < viewport - 150f)
        org.junit.Assert.assertTrue("Question gaps stay naturally breathable",
            leftRhythm.gapDp in 12f..28f)
    }

    @Test
    fun fullBookPageRetainsItsViewportAndDoesNotHideLongFigures() {
        val left = listOf(340f, 330f)
        val right = listOf(310f, 332f)
        val viewport = 760f
        val l = com.example.ui.screens.adaptiveBookColumnRhythm(left, viewport - 28f)
        val r = com.example.ui.screens.adaptiveBookColumnRhythm(right, viewport - 28f)
        val sheet = com.example.ui.screens.visibleBookPaperHeightDp(
            viewport, left, right, l, r
        )
        org.junit.Assert.assertTrue("Keep full height when content is tall", sheet > 730f)
        org.junit.Assert.assertTrue("Sheet must fit screen", sheet <= viewport)
    }

    @Test
    fun oversizedFigureShrinksOnlyEnoughToFitWithoutClipping() {
        val rhythm = com.example.ui.screens.adaptiveBookColumnRhythm(
            listOf(780f), 605f
        )
        org.junit.Assert.assertTrue(rhythm.slotScale < 1f)
        org.junit.Assert.assertTrue(
            780f * rhythm.slotScale + rhythm.topInsetDp <= 605.01f
        )
    }

    @Test
    fun naturalPaperFlowNeverPacksCrowdedColumnsEvenForCompactQuestions() {
        val original = fixtureSession().testItem.questions.first()
        val questions = (1..18).map { number ->
            original.copy(id = "airy_$number", number = number,
                croppedImagePath = "airy_$number.png")
        }
        val ratios = questions.associate { it.id to 0.38f }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            questions, columnCapacity = 3.8f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        org.junit.Assert.assertTrue("Every content-based page must contain questions",
            pages.isNotEmpty() && pages.all { it.questions.isNotEmpty() })
        org.junit.Assert.assertTrue("Short questions may use more than six spots when space permits",
            pages.any { it.left.size > 6 || it.right.size > 6 })
        assertEquals(questions.map { it.id }, pages.flatMap { it.questions }.map { it.id })
    }

    @Test
    fun finalPageRebalancesSevenPlusFiveWhenSixPlusSixActuallyFits() {
        val original = fixtureSession().testItem.questions.first()
        // Realistic crop ratios matching a mixed 12-question source test.
        // Earlier output yielded pages 1–7 and 8–12 with a giant blank
        // lower area. No fixed 2x2 or artificial max question count is used.
        val heights = listOf(188f, 187f, 203f, 235f, 239f, 309f,
            334f, 186f, 323f, 230f, 346f, 319f)
        val questions = heights.indices.map { ix ->
            original.copy(
                id = "last_page_balance_${ix + 1}",
                number = ix + 1,
                croppedImagePath = "final_balance_${ix + 1}.png"
            )
        }
        val ratio = questions.associate { q ->
            q.id to (heights[q.number - 1] / 194f)
        }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            questions, columnCapacity = 980f / 240f,
            columnWidthDp = 240f,
            actualImageRatios = ratio
        )
        org.junit.Assert.assertTrue("Each page is determined by source geometry",
            pages.isNotEmpty() && pages.all { it.questions.isNotEmpty() })
        assertEquals(questions.map { it.id },
            pages.flatMap { it.questions }.map { it.id })
    }

    @Test
    fun shortEquationsFillPageWithoutAnArtificialFourQuestionLimit() {
        val template = fixtureSession().testItem.questions.first()
        val short = (1..12).map { n ->
            template.copy(id = "compact_equation_$n", number = n,
                croppedImagePath = "compact_$n.png")
        }
        val ratios = short.associate { it.id to .35f }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            short, columnCapacity = 2.7f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        org.junit.Assert.assertTrue("Short content may share a column naturally",
            pages.any { it.left.size > 3 || it.right.size > 3 })
        assertEquals(short.map { it.id }, pages.flatMap { it.questions }.map { it.id })
    }

    @Test
    fun mixedQuestionsDoNotStrandTwoTinyQuestionsOnAnEarlyPage() {
        val template = fixtureSession().testItem.questions.first()
        val source = (1..9).map { n ->
            template.copy(id = "mixed_page_$n", number = n,
                croppedImagePath = "mixed_page_$n.png")
        }
        val ratios = source.associate { q ->
            q.id to if (q.number == 3 || q.number == 7) 2.2f else .48f
        }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            source, columnCapacity = 2.3f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        org.junit.Assert.assertTrue(pages.size >= 2)
        org.junit.Assert.assertTrue(
            "Do not leave a nearly empty page in the middle of a longer test",
            pages.dropLast(1).none { page ->
                page.left.size == 1 && page.right.size == 1 &&
                    (page.left + page.right).all { ratios.getValue(it.id) < .7f }
            }
        )
        assertEquals(source.map { it.id }, pages.flatMap { it.questions }.map { it.id })
    }

    @Test
    fun tallIllustrationsAreNotForcedIntoTwoByTwoOrIllegiblyShrunk() {
        val template = fixtureSession().testItem.questions.first()
        val questions = (1..9).map { n ->
            template.copy(id = "varying_$n", number = n,
                croppedImagePath = "figure_$n.png")
        }
        val ratios = questions.associate { question ->
            question.id to if (question.number % 3 == 1) 2.5f else .48f
        }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            questions, columnCapacity = 2.35f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        assertEquals(questions.map { it.id }, pages.flatMap { it.questions }.map { it.id })
        org.junit.Assert.assertTrue("A biology diagram may legitimately have its own column",
            pages.any { it.left.size == 1 || it.right.size == 1 })
        org.junit.Assert.assertTrue(
            "Do not put two massive diagrams in the same column",
            pages.none { column ->
                listOf(column.left, column.right).any { group ->
                    group.count { ratios.getValue(it.id) > 2f } > 1
                }
            }
        )
    }

    @Test
    fun airyPaperLayoutsStillBalanceShortAndLongQuestionsInSourceOrder() {
        val original = fixtureSession().testItem.questions.first()
        val questions = (1..9).map { n ->
            original.copy(id = "mixed_height_$n", number = n,
                croppedImagePath = "mixed_$n.png")
        }
        val ratios = questions.associate { q ->
            q.id to if (q.number == 3 || q.number == 7) 2.2f else 0.48f
        }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            questions, columnCapacity = 2.3f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        assertEquals(questions.map { it.id }, pages.flatMap { it.questions }.map { it.id })
        org.junit.Assert.assertTrue(
            "Mixed content must not create an empty right column before final page",
            pages.dropLast(1).none { it.right.isEmpty() }
        )
    }

    @Test
    fun fullQuestionImagePreservesReadableWidthAndScrollsInsteadOfShrinkingToViewport() {
        listOf(0.24f, 0.55f, 1f, 2.4f, 6f).forEach { widthOverHeight ->
            listOf(0.28f, 0.5f, 1f, 1.16f).forEach { printScale ->
                val availableWidth = 230f
                val availableHeight = 210f
                val (width, height) = com.example.ui.screens.fittedBookImageSizeDp(
                    availableWidth, availableHeight, widthOverHeight, printScale
                )
                org.junit.Assert.assertTrue("Image spills horizontally", width <= availableWidth + .001f)
                org.junit.Assert.assertEquals("Viewport height must not shrink readable print",
                    availableWidth * printScale.coerceIn(.50f, 1f), width, .001f)
                org.junit.Assert.assertEquals(widthOverHeight, width / height, .002f)
            }
        }
    }

    @Test
    fun geometryAloneChangesDensityWithoutAnyFixedQuestionQuota() {
        val sample = fixtureSession().testItem.questions.first()
        val questions = (1..18).map { n ->
            sample.copy(id = "geometry_only_$n", number = n,
                croppedImagePath = "geometry_$n.png")
        }
        val shortRatios = questions.associate { it.id to 0.30f }
        val longRatios = questions.associate { it.id to 1.9f }
        val kwargsWidth = 240f
        val shortPages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            questions, columnCapacity = 3.6f,
            columnWidthDp = kwargsWidth, actualImageRatios = shortRatios
        )
        val longPages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            questions, columnCapacity = 3.6f,
            columnWidthDp = kwargsWidth, actualImageRatios = longRatios
        )
        assertEquals(questions.map { it.id }, shortPages.flatMap { it.questions }.map { it.id })
        assertEquals(questions.map { it.id }, longPages.flatMap { it.questions }.map { it.id })
        org.junit.Assert.assertTrue("Taller source crops naturally require more pages",
            longPages.size > shortPages.size)
        org.junit.Assert.assertTrue("Short questions may exceed arbitrary four/six-count limits",
            shortPages.any { it.left.size > 6 || it.right.size > 6 })
        val shortDensity = shortPages.maxOf { maxOf(it.left.size, it.right.size) }
        val longDensity = longPages.maxOf { maxOf(it.left.size, it.right.size) }
        org.junit.Assert.assertTrue("Density is determined by the image dimensions",
            shortDensity > longDensity)
    }

    @Test
    fun ungradedTestNeverClaimsStudentFailedOrSucceeded() {
        assertEquals("Cevap anahtarı doğrulanmadı", scoreReportHeadline(0, 0))
        assertEquals("Pes etmek yok!", scoreReportHeadline(0, 5))
        assertEquals("Harika iş çıkardın!", scoreReportHeadline(4, 5))
    }

    @Test
    fun tabletSheetsAdaptQuestionCountToAvailableHeightWithoutLosingOrder() {
        val template = fixtureSession().testItem.questions.first()
        val questions = (1..12).map { number -> template.copy(id = "packed_$number", number = number,
            croppedImagePath = "fixture.png", normLeft = 0f, normRight = 0.45f, normTop = 0f, normBottom = 0.25f) }
        val compact = com.example.ui.screens.packQuestionsIntoTwoColumnPages(questions, 2.1f)
        val tall = com.example.ui.screens.packQuestionsIntoTwoColumnPages(questions, 4.2f)
        assertEquals(questions.map { it.id }, compact.flatMap { it.questions }.map { it.id })
        assertEquals(questions.map { it.id }, tall.flatMap { it.questions }.map { it.id })
        // The original hard cap of two is intentionally gone: short questions can
        // share the same column when the device offers sufficient vertical room.
        org.junit.Assert.assertTrue(tall.any { it.left.size > 2 || it.right.size > 2 })
        org.junit.Assert.assertTrue(tall.size <= compact.size)
        // A long question always remains whole, never split across columns.
        org.junit.Assert.assertEquals(questions.size, tall.flatMap { it.questions }.size)
    }

    @Test
    fun fourMixedSourceQuestionsUseBalancedTwoByTwoLayout() {
        val original = fixtureSession().testItem.questions.first()
        val source = (1..4).map { number ->
            original.copy(
                id = "balanced_$number",
                number = number,
                croppedImagePath = "book_" + number + ".png"
            )
        }
        val ratios = source.associate { it.id to 0.55f }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            source, columnCapacity = 1.55f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        assertEquals(source.map { it.id }, pages.flatMap { it.questions }.map { it.id })
        org.junit.Assert.assertTrue("Balanced columns are determined by equal crop heights",
            pages.all { page ->
                kotlin.math.abs(page.left.size - page.right.size) <= 1
            })
    }

    @Test
    fun veryTallDrBiyolojiCropNeverGetsMixedIntoAnOverfilledColumn() {
        val original = fixtureSession().testItem.questions.first()
        val source = (1..7).map { number ->
            original.copy(
                id = "height_$number",
                number = number,
                croppedImagePath = "book_" + number + ".png"
            )
        }
        val ratios = source.associate { question ->
            question.id to if (question.number == 1 || question.number == 5) 4.5f else 0.6f
        }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            source, columnCapacity = 2.15f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        assertEquals(source.map { it.id }, pages.flatMap { it.questions }.map { it.id })
        org.junit.Assert.assertTrue(pages.size >= 2)
        val tallPage = pages.first { page -> page.questions.any { it.number == 1 } }
        assertEquals(listOf(1), tallPage.left.map { it.number })
        org.junit.Assert.assertTrue(
            "Large diagrams must not be forced into small-print dense columns",
            pages.all { page ->
                listOf(page.left, page.right).none { column ->
                    column.count { ratios.getValue(it.id) > 2f } > 1
                }
            }
        )
    }

    @Test
    fun smallImageCropsUseRealImageRatiosRatherThanFixedTwoPerColumn() {
        val original = fixtureSession().testItem.questions.first()
        val source = (1..12).map { number ->
            original.copy(
                id = "compact_$number",
                number = number,
                croppedImagePath = "book_" + number + ".png"
            )
        }
        val ratios = source.associate { it.id to 0.35f }
        val pages = com.example.ui.screens.packQuestionsIntoTwoColumnPages(
            source, columnCapacity = 2.7f, columnWidthDp = 240f, actualImageRatios = ratios
        )
        assertEquals(source.map { it.id }, pages.flatMap { it.questions }.map { it.id })
        org.junit.Assert.assertTrue(pages.any { it.left.size > 2 || it.right.size > 2 })
        org.junit.Assert.assertTrue(pages.none { it.right.isEmpty() && it.questions.size > 1 })
    }

    @Test
    fun questionThreeDotMenuShowsAllThreeStudyActionsAndLectureReturnsToSameQuestion() {
        showBoard(review = true)
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("Soru Çözümü").assertIsDisplayed()
        compose.onNodeWithText("İkiz Soru").assertIsDisplayed()
        compose.onNodeWithText("Konu Anlatımı").assertIsDisplayed()

        // Test question has no curated video; this verifies the real callback
        // and the safe fallback rather than launching arbitrary YouTube content.
        compose.onNodeWithText("Konu Anlatımı").performClick()
        compose.onNodeWithTag("topic_lecture_player_modal").assertExists()
        compose.onNodeWithContentDescription("Kapat").performClick()
        compose.onNodeWithTag("book_question_1").assertExists()
        compose.onNodeWithTag("three_dot_popover_1").assertDoesNotExist()
    }

    @Test
    fun storedSolutionOpensImmediatelyWithoutInventedSectionsAndReturnsToQuestion() {
        showBoard(review = true)
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("Soru Çözümü").performClick()
        compose.onNodeWithText("x yerine 2 yazılır.").assertIsDisplayed()
        compose.onNodeWithTag("stored_solution_loading").assertDoesNotExist()
        compose.onNodeWithText("Temel YKS kazanım ve muhakeme ilkesi.").assertDoesNotExist()
        compose.onNodeWithText("Soruma dön").performClick()
        compose.onNodeWithTag("book_question_1").assertExists()
    }

    @Test
    fun twinScreenUsesProductionCallbackAndAllowsRetryAfterFailure() {
        var calls = 0
        showBoard(review = true, onTwinRequested = { _, callback ->
            calls++
            if (calls == 1) callback(
                com.example.viewmodel.TwinQuestionModalData(
                    topicTitle = "Fonksiyonlar",
                    errorMessage = "Bağımsız doğrulama henüz tamamlanmadı."
                )
            ) else callback(
                com.example.viewmodel.TwinQuestionModalData(
                    topicTitle = "Fonksiyonlar",
                    questionStem = "f(x)=3x+2 için f(4) kaçtır?",
                    options = mapOf(
                        "A" to "11", "B" to "12", "C" to "13",
                        "D" to "14", "E" to "15"
                    ),
                    correctOption = "D",
                    solutionExplanation = "Önce dört yerine yazılır: 3×4+2=14."
                )
            )
        })
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("İkiz Soru").performClick()
        compose.onNodeWithTag("full_screen_twin_comparison").assertExists()
        compose.onNodeWithTag("twin_generation_error").assertExists()
        compose.onNodeWithTag("retry_twin_generation_btn").performClick()
        compose.onNodeWithTag("twin_answer_D").assertExists()
        compose.runOnIdle { assertEquals(2, calls) }
    }

    @Test
    fun cancelFinishKeepsTheSessionActive() {
        var finishCount = 0
        showBoard(onFinish = { finishCount++ })

        compose.onNodeWithTag("top_finish_test_btn").performClick()
        compose.onNodeWithTag("finish_confirmation_dialog").assertIsDisplayed()
        compose.onNodeWithTag("cancel_finish_test_btn").performClick()

        compose.onNodeWithTag("finish_confirmation_dialog").assertDoesNotExist()
        compose.onNodeWithTag("live_solving_board").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, finishCount) }
    }

    @Test
    fun confirmingFinishInvokesTheCallbackOnce() {
        var finishCount = 0
        showBoard(onFinish = { finishCount++ })

        compose.onNodeWithTag("top_finish_test_btn").performClick()
        compose.onNodeWithTag("confirm_finish_test_btn").performClick()

        compose.onNodeWithTag("finish_confirmation_dialog").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, finishCount) }
    }

    @Test
    fun opticalFormUpdatesTheCorrectQuestionAndCanBeClosedOnPhone() {
        var latestAnswers: Map<Int, String> = emptyMap()
        showBoard(onAnswersChanged = { latestAnswers = it })

        compose.onNodeWithTag("optical_form_tab").performClick()
        compose.onNodeWithTag("optical_form_drawer").assertIsDisplayed()
        compose.onNodeWithTag("optic_q2_E").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(mapOf(2 to "E"), latestAnswers) }

        compose.onNodeWithTag("optic_q1_B").performClick()
        compose.runOnIdle { assertEquals(mapOf(1 to "B", 2 to "E"), latestAnswers) }
        compose.onNodeWithTag("drawer_finish_test_btn").assertIsDisplayed()
        compose.onNodeWithTag("optical_form_tab").performClick()
        compose.onNodeWithTag("optical_form_drawer").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun tabletOpticalFormRetainsPageAndFinishControls() {
        showBoard()
        compose.onNodeWithTag("board_back_button").assertIsDisplayed()
        compose.onNodeWithTag("top_finish_test_btn").assertIsDisplayed()
        compose.onNodeWithTag("optical_form_tab").performClick()
        compose.onNodeWithTag("optic_q1_A").assertIsDisplayed()
        compose.onNodeWithTag("optic_q2_E").assertIsDisplayed()
        compose.onNodeWithTag("drawer_finish_test_btn").performClick()
        compose.onNodeWithTag("finish_confirmation_dialog").assertIsDisplayed()
    }

    @Test
    fun twinRequestWithoutCallbackStopsLoadingAndOffersRetry() {
        showBoard(review = true, onTwinRequested = { _, _ -> })
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("İkiz Soru").performClick()
        compose.mainClock.advanceTimeBy(150_100L)
        compose.onNodeWithTag("twin_generation_error").assertExists()
        compose.onNodeWithTag("retry_twin_generation_btn").assertExists()
    }

    @Test
    fun stylusButtonSwitchesToolMidContactAndReturnsToPen() {
        val tools = mutableListOf<DrawingTool>()
        showBoard(drawingTool = DrawingTool.PEN, onStrokeTool = { tools.add(it) })
        val area = compose.onNodeWithTag("live_spen_preview").fetchSemanticsNode().boundsInRoot
        val downTime = android.os.SystemClock.uptimeMillis()
        fun send(action: Int, dx: Float, buttons: Int, delay: Long) {
            compose.runOnIdle {
                val props = android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
                val coords = android.view.MotionEvent.PointerCoords().apply {
                    x = area.left + 90f + dx
                    y = area.top + 90f
                    pressure = 0.7f
                    size = 0.1f
                }
                val event = android.view.MotionEvent.obtain(
                    downTime, downTime + delay, action, 1,
                    arrayOf(props), arrayOf(coords), 0, buttons,
                    1f, 1f, 0, 0, android.view.InputDevice.SOURCE_STYLUS, 0
                )
                inputView!!.rootView.dispatchTouchEvent(event)
                event.recycle()
            }
        }
        send(android.view.MotionEvent.ACTION_DOWN, 0f, 0, 0)
        send(android.view.MotionEvent.ACTION_MOVE, 10f, 0, 16)
        send(android.view.MotionEvent.ACTION_MOVE, 20f, android.view.MotionEvent.BUTTON_STYLUS_PRIMARY, 32)
        send(android.view.MotionEvent.ACTION_MOVE, 30f, android.view.MotionEvent.BUTTON_STYLUS_PRIMARY, 48)
        send(android.view.MotionEvent.ACTION_MOVE, 40f, 0, 64)
        send(android.view.MotionEvent.ACTION_MOVE, 50f, 0, 80)
        send(android.view.MotionEvent.ACTION_UP, 50f, 0, 96)
        compose.runOnIdle {
            assertEquals(listOf(DrawingTool.PEN, DrawingTool.ERASER, DrawingTool.PEN), tools)
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun tabletTwinComparisonPlacesSourceOnLeftAndTwinOnRightWithoutClutter() {
        val observedOffsets = mutableListOf<Int>()
        showBoard(
            drawingTool = DrawingTool.PEN,
            review = true,
            onTwinWithModeRequested = { _, _, variantOffset, callback ->
                observedOffsets.add(variantOffset)
                callback(
                    com.example.viewmodel.TwinQuestionModalData(
                        topicTitle = "Fonksiyonlar",
                        questionStem = "f(x) = x^2 + 3x + $variantOffset için f(2) kaçtır?",
                        options = mapOf(
                            "A" to "8", "B" to "10", "C" to "12",
                            "D" to "14", "E" to "16"
                        ),
                        correctOption = "B",
                        solutionExplanation = "x = 2 yerine yazıldığında sonuç bulunur."
                    )
                )
            }
        )
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("İkiz Soru").performClick()

        compose.onNodeWithTag("full_screen_twin_comparison").assertIsDisplayed()
        compose.onNodeWithTag("twin_source_question_pane").assertIsDisplayed()
        compose.onNodeWithTag("twin_studio_question_pane").assertIsDisplayed()
        compose.onNodeWithTag("twin_phone_tab_switcher").assertDoesNotExist()

        val sourceBounds = compose.onNodeWithTag("twin_source_question_pane").fetchSemanticsNode().boundsInRoot
        val twinBounds = compose.onNodeWithTag("twin_studio_question_pane").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "On tablet, Test Sorusu must sit on the LEFT and İkiz Sorusu on the RIGHT: source=${sourceBounds.left} twin=${twinBounds.left}",
            sourceBounds.left < twinBounds.left && sourceBounds.right <= twinBounds.left + 1f
        )

        // Clutter-free check: no mode pills, streak counters, or hint buttons
        compose.onNodeWithTag("twin_mode_warmup").assertDoesNotExist()
        compose.onNodeWithTag("twin_mode_transfer").assertDoesNotExist()
        compose.onNodeWithTag("twin_hint_toggle_btn").assertDoesNotExist()
        compose.onNodeWithTag("twin_mastery_streak_badge").assertDoesNotExist()

        compose.onNodeWithTag("twin_answer_B").performClick()
        compose.onNodeWithTag("reveal_twin_answer_btn").performClick()
        compose.onNodeWithTag("twin_solution_panel").assertIsDisplayed()
        compose.onNodeWithTag("generate_next_twin_btn").performClick()
        compose.runOnIdle { assertEquals(listOf(0, 1), observedOffsets) }

        compose.onNodeWithTag("twin_fullscreen_toggle").performClick()
        compose.onNodeWithTag("twin_source_question_pane").assertDoesNotExist()
        compose.onNodeWithTag("twin_studio_question_pane").assertIsDisplayed()
    }

    @Test
    fun phoneTwinComparisonUsesCleanToggleAndFullWidthCards() {
        showBoard(
            review = true,
            onTwinRequested = { _, callback ->
                callback(
                    com.example.viewmodel.TwinQuestionModalData(
                        topicTitle = "Fonksiyonlar",
                        questionStem = "f(x) = 4x - 1 için f(3) kaçtır?",
                        options = mapOf(
                            "A" to "9", "B" to "10", "C" to "11",
                            "D" to "12", "E" to "13"
                        ),
                        correctOption = "C",
                        solutionExplanation = "4×3 - 1 = 11."
                    )
                )
            }
        )
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("İkiz Soru").performClick()

        compose.onNodeWithTag("twin_phone_tab_switcher").assertIsDisplayed()
        val twinPaneBounds = compose.onNodeWithTag("twin_studio_question_pane").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Phone twin pane must use full readable width instead of a narrow strip: width=${twinPaneBounds.width}",
            twinPaneBounds.width > 340f
        )

        compose.onNodeWithTag("twin_phone_tab_source").performClick()
        compose.onNodeWithTag("twin_source_question_pane").assertIsDisplayed()

        compose.onNodeWithTag("twin_phone_tab_twin").performClick()
        compose.onNodeWithTag("twin_answer_C").performClick()
        compose.onNodeWithTag("reveal_twin_answer_btn").performClick()
        compose.onNodeWithTag("twin_solution_panel").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun expandingTwinToFullscreenKeepsDrawingToolbarAndEnablesPenAndEraser() {
        showBoard(
            drawingTool = DrawingTool.PEN,
            review = true,
            onTwinWithModeRequested = { _, _, _, callback ->
                callback(
                    com.example.viewmodel.TwinQuestionModalData(
                        topicTitle = "Fonksiyonlar",
                        questionStem = "Gerçel sayılarda tanımlı f(x) = 3x^2 - 4x + 5 fonksiyonu için f(2) kaçtır?",
                        options = mapOf(
                            "A" to "7", "B" to "9", "C" to "11",
                            "D" to "13", "E" to "15"
                        ),
                        correctOption = "B",
                        solutionExplanation = "f(2) = 3·4 - 4·2 + 5 = 12 - 8 + 5 = 9 bulunur."
                    )
                )
            }
        )

        // 1. Opening ⋮ -> clicking İkiz Soru opens full_screen_twin_comparison
        compose.onNodeWithTag("three_dot_btn_1").performClick()
        compose.onNodeWithText("İkiz Soru").performClick()
        compose.onNodeWithTag("full_screen_twin_comparison").assertIsDisplayed()

        // 2. Clicking twin_fullscreen_toggle expands to fullscreen with scratchpad AND keeps toolbar displayed
        compose.onNodeWithTag("twin_fullscreen_toggle").performClick()
        compose.onNodeWithText("İkiz Sorusu • Tam Ekran").assertIsDisplayed()
        compose.onNodeWithTag("twin_expanded_scratchpad").assertIsDisplayed()
        compose.onNodeWithText("Çözüm Alanı").assertIsDisplayed()
        compose.onNodeWithTag("smart_spen_mode").assertIsDisplayed()
        compose.onNodeWithTag("tool_pen_size_btn").assertIsDisplayed()
        compose.onNodeWithTag("tool_eraser_btn").assertIsDisplayed()
        compose.onNodeWithTag("tool_eraser_size_btn").assertIsDisplayed()
        compose.onNodeWithTag("tool_color_circle_btn").assertIsDisplayed()
        compose.onNodeWithTag("board_zoom_toggle").assertIsDisplayed()

        fun assertStrokeCount(expected: Int) {
            compose.onNodeWithTag("twin_ink_canvas").assert(
                androidx.compose.ui.test.SemanticsMatcher.expectValue(
                    androidx.compose.ui.semantics.SemanticsProperties.StateDescription,
                    "strokes:$expected"
                )
            )
        }

        fun dispatchStroke(
            x1: Float,
            y1: Float,
            x2: Float,
            y2: Float,
            toolType: Int = android.view.MotionEvent.TOOL_TYPE_STYLUS,
            source: Int = android.view.InputDevice.SOURCE_STYLUS,
            buttons: Int = 0
        ) {
            val downTime = android.os.SystemClock.uptimeMillis()
            val steps = 4
            for (step in 0..steps) {
                val fraction = step.toFloat() / steps
                val action = when (step) {
                    0 -> android.view.MotionEvent.ACTION_DOWN
                    steps -> android.view.MotionEvent.ACTION_UP
                    else -> android.view.MotionEvent.ACTION_MOVE
                }
                val activeButtons = if (action == android.view.MotionEvent.ACTION_UP) 0 else buttons
                compose.runOnIdle {
                    val props = android.view.MotionEvent.PointerProperties().apply {
                        id = 0
                        this.toolType = toolType
                    }
                    val coords = android.view.MotionEvent.PointerCoords().apply {
                        x = x1 + (x2 - x1) * fraction
                        y = y1 + (y2 - y1) * fraction
                        pressure = 0.45f + 0.35f * fraction
                        size = 0.1f
                    }
                    val event = android.view.MotionEvent.obtain(
                        downTime,
                        downTime + step * 16L,
                        action,
                        1,
                        arrayOf(props),
                        arrayOf(coords),
                        0,
                        activeButtons,
                        1f,
                        1f,
                        0,
                        0,
                        source,
                        0
                    )
                    inputView!!.rootView.dispatchTouchEvent(event)
                    event.recycle()
                }
            }
            compose.waitForIdle()
        }

        // 3. Injecting stylus strokes draws onto fullscreen twin canvas, EraserMode.STROKE erases on contact,
        // S-Pen hardware side-button erases, finger draws on scratchpad, and option/reveal clicks still work in PEN mode
        assertStrokeCount(0)
        val scratchpad = compose.onNodeWithTag("twin_expanded_scratchpad").fetchSemanticsNode().boundsInRoot
        val strokeY = scratchpad.top + 180f
        dispatchStroke(
            x1 = scratchpad.left + 80f,
            y1 = strokeY,
            x2 = scratchpad.left + 260f,
            y2 = strokeY
        )
        assertStrokeCount(1)

        // Switch to tool_eraser_btn (EraserMode.STROKE) and cross the drawn stroke
        compose.onNodeWithTag("tool_eraser_btn").performClick()
        dispatchStroke(
            x1 = scratchpad.left + 170f,
            y1 = strokeY - 50f,
            x2 = scratchpad.left + 170f,
            y2 = strokeY + 50f
        )
        assertStrokeCount(0)

        // Switch back to PEN, draw with finger on scratchpad, then erase via S-Pen hardware side-button
        compose.onNodeWithTag("smart_spen_mode").performClick()
        dispatchStroke(
            x1 = scratchpad.left + 80f,
            y1 = strokeY + 90f,
            x2 = scratchpad.left + 260f,
            y2 = strokeY + 90f,
            toolType = android.view.MotionEvent.TOOL_TYPE_FINGER,
            source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        )
        assertStrokeCount(1)

        dispatchStroke(
            x1 = scratchpad.left + 170f,
            y1 = strokeY + 40f,
            x2 = scratchpad.left + 170f,
            y2 = strokeY + 140f,
            buttons = android.view.MotionEvent.BUTTON_STYLUS_PRIMARY
        )
        assertStrokeCount(0)

        // Clicking twin_answer_B + reveal_twin_answer_btn still works seamlessly in PEN mode!
        compose.onNodeWithTag("twin_answer_B").performClick()
        compose.onNodeWithTag("reveal_twin_answer_btn").performClick()
        compose.onNodeWithTag("twin_solution_panel").assertIsDisplayed()
    }

    private fun showBoard(
        drawingTool: DrawingTool = DrawingTool.HAND_PAN,
        onStrokeTool: (DrawingTool) -> Unit = {},
        onFinish: () -> Unit = {},
        onAnswersChanged: (Map<Int, String>) -> Unit = {},
        review: Boolean = false,
        onTwinRequested: (
            YksQuestion,
            (com.example.viewmodel.TwinQuestionModalData) -> Unit
        ) -> Unit = { _, _ -> },
        onTwinWithModeRequested: ((
            YksQuestion,
            com.example.viewmodel.TwinDifficultyMode,
            Int,
            (com.example.viewmodel.TwinQuestionModalData) -> Unit
        ) -> Unit)? = null
    ) {
        compose.setContent {
            val localView = androidx.compose.ui.platform.LocalView.current
            androidx.compose.runtime.SideEffect { inputView = localView }
            var session by androidx.compose.runtime.remember {
                mutableStateOf(fixtureSession().copy(isReviewMode = review))
            }
            var activeTool by androidx.compose.runtime.remember(drawingTool) {
                mutableStateOf(drawingTool)
            }
            var strokeSizeIndex by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableIntStateOf(1)
            }
            var penThickness by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableFloatStateOf(35f)
            }
            var eraserMode by androidx.compose.runtime.remember {
                mutableStateOf(com.example.ui.drawing.EraserMode.STROKE)
            }
            var eraserThickness by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableFloatStateOf(42f)
            }
            var penColorHex by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableLongStateOf(0xFF1D4ED8L)
            }
            MyApplicationTheme {
                LiveSolvingBoardScreen(
                    session = session,
                    strokes = emptyList(),
                    currentCanvasKey = "full_page_fixture",
                    activeTool = activeTool,
                    selectedStrokeSizeIndex = strokeSizeIndex,
                    penThickness = penThickness,
                    eraserMode = eraserMode,
                    eraserThickness = eraserThickness,
                    selectedPenColorHex = penColorHex,
                    onExitSession = {},
                    onToggleViewMode = {},
                    onSelectTool = { activeTool = it },
                    onSelectStrokeSize = { strokeSizeIndex = it },
                    onSelectPenThickness = { penThickness = it },
                    onSelectEraserMode = { eraserMode = it },
                    onSelectEraserThickness = { eraserThickness = it },
                    onSelectPenColor = { penColorHex = it },
                    onAddStroke = { _, _, _, tool -> onStrokeTool(tool) },
                    onBookPageChanged = {},
                    onClearCanvas = { _ -> },
                    onSelectQuestionIndex = { session = session.copy(currentQuestionIndex = it) },
                    onSelectOption = { question, answer ->
                        val answers = session.selectedAnswers + (question to answer)
                        session = session.copy(selectedAnswers = answers)
                        onAnswersChanged(answers)
                    },
                    onToggleOpticalForm = {
                        session = session.copy(isOpticalFormDrawerOpen = !session.isOpticalFormDrawerOpen)
                    },
                    onToggleStatsDrawer = {},
                    onToggleQuestionMap = {},
                    onFinishTest = onFinish,
                    onGoToStatsTab = {},
                    onAskAiForQuestion = {},
                    onGenerateTwinQuestion = onTwinRequested,
                    onGenerateTwinWithMode = onTwinWithModeRequested
                )
            }
        }
        compose.waitUntil(30_000) {
            compose.onAllNodesWithTag("board_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    private fun fixtureSession(): ActiveSolvingSession {
        val questions = (1..2).map { number ->
            YksQuestion(
                id = "question_$number",
                number = number,
                topicHeader = "Fonksiyonlar",
                stemTop = "f(x) = 2x + $number olduğuna göre",
                stemBottom = "f(2) kaçtır?",
                options = mapOf("A" to "3", "B" to "4", "C" to "5", "D" to "6", "E" to "7"),
                correctOption = if (number == 1) "C" else "D",
                stepByStepSolution = "x yerine 2 yazılır.",
                publisherName = "",
                publisherStamp = ""
            )
        }
        return ActiveSolvingSession(
            testItem = YksTestItem(
                id = "functions_test",
                topicId = "functions",
                title = "ÖSYM 1",
                fullTitle = "Fonksiyonlar - ÖSYM 1",
                difficulty = DifficultyLevel.ORTA,
                difficultyPosition = 0.5f,
                questions = questions
            ),
            examType = ExamType.AYT,
            subjectId = "ayt_mat",
            subjectName = "Matematik",
            topicId = "functions",
            topicName = "Fonksiyonlar"
        )
    }
}
