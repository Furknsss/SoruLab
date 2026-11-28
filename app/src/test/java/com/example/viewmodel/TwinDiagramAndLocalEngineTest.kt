package com.example.viewmodel

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import com.example.data.QuestionVisualType
import com.example.data.YksQuestion
import com.example.ui.components.DiagramLabelBox
import com.example.ui.components.TwinMathRichText
import com.example.ui.components.TwinScientificDiagramCard
import com.example.ui.components.buildTwinMathAnnotatedString
import com.example.ui.components.resolveDiagramLabelCollisions
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

class TwinLocalTemplateEngineTest {
    private val source = YksQuestion(
        id = "verified-fx-001",
        number = 1,
        stemTop = "Bir f(x)=2x+3 fonksiyonu için f(4) değeri kaçtır?",
        stemBottom = "",
        options = mapOf("A" to "9", "B" to "10", "C" to "11", "D" to "12", "E" to "13"),
        correctOption = "C",
        stepByStepSolution = "f(4)=2*4+3=11",
        topicHeader = "Fonksiyon Uygulamaları",
        answerKeyVerified = true
    )

    @Test fun producesOfflineTwinWithOneNewCorrectAnswer() {
        val twin = requireNotNull(TwinLocalTemplateEngine.generate(source))
        assertNull(twin.errorMessage)
        assertNotEquals(source.stemTop, twin.questionStem)
        assertEquals(5, twin.options.size)
        assertEquals(5, twin.options.values.distinct().size)
        assertNotNull(twin.options[twin.correctOption])
        assertTrue(twin.solutionExplanation.length > 40)
        assertTrue(twin.sourceDescription.contains("Cihazda"))
        assertTrue(twin.subSkillBadge.isNotBlank())
        assertTrue(twin.stepByStepCards.size >= 3)
        assertEquals(4, twin.distractorReasons.size)
    }

    @Test fun successiveFunctionTwinsChangeTheQuestion() {
        val stems = (0..3).map { variant ->
            requireNotNull(TwinLocalTemplateEngine.generate(source, variant)).questionStem
        }
        assertEquals(4, stems.distinct().size)
    }

    @Test fun requiresIndependentlyVerifiedSourceOption() {
        assertNull(TwinLocalTemplateEngine.generate(source.copy(answerKeyVerified = false)))
        assertNull(TwinLocalTemplateEngine.generate(source.copy(imageBase64 = "uninspected-figure")))
        assertNull(TwinLocalTemplateEngine.generate(source.copy(correctOption = "B")))
        assertNull(TwinLocalTemplateEngine.generate(source.copy(options = source.options + ("C" to "12"))))
    }

    @Test fun unknownOrExpandedWordingDoesNotProduceAnUnsafeTwin() {
        assertNull(TwinLocalTemplateEngine.generate(
            source.copy(stemTop = source.stemTop + " Ayrıca f(x) artan olmalıdır.")
        ))
        assertNull(TwinLocalTemplateEngine.generate(
            source.copy(stemTop = "Aşağıdaki grafiğe göre fonksiyonun sıfırı kaçtır?")
        ))
    }
}

class TwinParametricCatalogEngineTest {
    private fun verifiedQuestion(
        id: String,
        stem: String,
        options: Map<String, String>,
        correctOption: String,
        topic: String = "YKS Matematik"
    ) = YksQuestion(
        id = id,
        number = 1,
        stemTop = stem,
        stemBottom = "",
        options = options,
        correctOption = correctOption,
        stepByStepSolution = "Doğrulanmış çözüm",
        topicHeader = topic,
        answerKeyVerified = true,
        visualType = QuestionVisualType.NONE
    )

    private fun assertValidTwinAndDistinctVariants(source: YksQuestion) {
        val stems = (0..3).map { v ->
            val twin = requireNotNull(
                TwinLocalTemplateEngine.generate(source, v)
            ) { "Expected twin for ${source.id} variant=$v" }
            assertNull(twin.errorMessage)
            assertNotEquals(source.stemTop, twin.questionStem)
            assertEquals(5, twin.options.size)
            assertEquals(5, twin.options.values.distinct().size)
            assertNotNull(twin.options[twin.correctOption])
            assertEquals(4, twin.distractorReasons.size)
            assertFalse(twin.distractorReasons.containsKey(twin.correctOption))
            assertTrue(twin.stepByStepCards.size >= 3)
            assertTrue(twin.hintText.isNotBlank())
            assertTrue(twin.solutionExplanation.length > 40)
            twin.questionStem
        }
        assertEquals("Variants should produce distinct stems for ${source.id}", 4, stems.distinct().size)
        // Safety gates must reject unverified or image-backed mutations
        assertNull(TwinLocalTemplateEngine.generate(source.copy(answerKeyVerified = false)))
        assertNull(TwinLocalTemplateEngine.generate(source.copy(croppedImagePath = "scan.jpg")))
        assertNull(TwinLocalTemplateEngine.generate(source.copy(stemTop = source.stemTop + " Ek koşul x > 100.")))
    }

    @Test fun generatesVerifiedQuadraticVietaSumAndProductTwins() {
        val sumQ = verifiedQuestion(
            id = "vieta-sum-1",
            stem = "x^2 - 5x + 6 = 0 denkleminin kökleri x_1 ve x_2 olduğuna göre x_1 + x_2 değeri kaçtır?",
            options = mapOf("A" to "-6", "B" to "-5", "C" to "5", "D" to "6", "E" to "1"),
            correctOption = "C"
        )
        assertValidTwinAndDistinctVariants(sumQ)

        val prodQ = verifiedQuestion(
            id = "vieta-prod-1",
            stem = "x² + 4x - 12 = 0 denkleminin kökleri x₁ ve x₂'dir. Buna göre x₁·x₂ çarpımı kaçtır?",
            options = mapOf("A" to "-12", "B" to "-4", "C" to "4", "D" to "12", "E" to "8"),
            correctOption = "A"
        )
        assertValidTwinAndDistinctVariants(prodQ)
    }

    @Test fun generatesVerifiedArithmeticAndGeometricSequenceTwins() {
        val arithTerm = verifiedQuestion(
            id = "seq-arith-1",
            stem = "(a_n) bir aritmetik dizisinde a_1 = 4 ve ortak fark d = 3 olduğuna göre a_6 kaçtır?",
            options = mapOf("A" to "16", "B" to "19", "C" to "22", "D" to "25", "E" to "15"),
            correctOption = "B"
        )
        assertValidTwinAndDistinctVariants(arithTerm)

        val arithSum = verifiedQuestion(
            id = "seq-arith-sum-1",
            stem = "(a_n) aritmetik dizisinde a_1 = 2 ve d = 4 olduğuna göre ilk 6 teriminin toplamı kaçtır?",
            options = mapOf("A" to "60", "B" to "66", "C" to "72", "D" to "78", "E" to "84"),
            correctOption = "C"
        )
        assertValidTwinAndDistinctVariants(arithSum)

        val geomTerm = verifiedQuestion(
            id = "seq-geom-1",
            stem = "Pozitif terimli bir (a_n) geometrik dizisinde a_1 = 3 ve ortak çarpan r = 2 olduğuna göre a_4 kaçtır?",
            options = mapOf("A" to "12", "B" to "18", "C" to "24", "D" to "36", "E" to "48"),
            correctOption = "C"
        )
        assertValidTwinAndDistinctVariants(geomTerm)
    }

    @Test fun generatesVerifiedPolynomialRemainderAndDerivativeTwins() {
        val polyQ = verifiedQuestion(
            id = "poly-rem-1",
            stem = "P(x) = x^2 - 3x + 5 polinomunun x - 2 ile bölümünden kalan kaçtır?",
            options = mapOf("A" to "1", "B" to "3", "C" to "5", "D" to "7", "E" to "15"),
            correctOption = "B"
        )
        assertValidTwinAndDistinctVariants(polyQ)

        val derivQ = verifiedQuestion(
            id = "deriv-slope-1",
            stem = "f(x) = x^3 - 2x^2 + 5x - 1 fonksiyonunun grafiğine x = 2 apsisli noktasından çizilen teğetin eğimi kaçtır?",
            options = mapOf("A" to "5", "B" to "7", "C" to "9", "D" to "11", "E" to "13"),
            correctOption = "C"
        )
        assertValidTwinAndDistinctVariants(derivQ)
    }

    @Test fun generatesVerifiedLogarithmAndExponentialTwins() {
        val logQ = verifiedQuestion(
            id = "log-eq-1",
            stem = "log_2(3x + 4) = 4 denklemini sağlayan x değeri kaçtır?",
            options = mapOf("A" to "2", "B" to "3", "C" to "4", "D" to "5", "E" to "6"),
            correctOption = "C"
        )
        assertValidTwinAndDistinctVariants(logQ)

        val expQ = verifiedQuestion(
            id = "exp-eq-1",
            stem = "2^(2x + 1) = 32 denklemini sağlayan x değeri kaçtır?",
            options = mapOf("A" to "1", "B" to "2", "C" to "3", "D" to "4", "E" to "5"),
            correctOption = "B"
        )
        assertValidTwinAndDistinctVariants(expQ)
    }

    @Test fun generatesVerifiedPhysicsKinematicsAndNewtonTwins() {
        val kinQ = verifiedQuestion(
            id = "phys-kin-1",
            stem = "Doğrusal bir yolda sabit 10 m/s hızla hareket eden bir araç 6 saniyede kaç metre yol alır?",
            options = mapOf("A" to "16", "B" to "30", "C" to "50", "D" to "60", "E" to "70"),
            correctOption = "D",
            topic = "Doğrusal Hareket"
        )
        assertValidTwinAndDistinctVariants(kinQ)

        val newtonQ = verifiedQuestion(
            id = "phys-newton-1",
            stem = "Sürtünmesiz yatay düzlemde durmakta olan 5 kg kütleli bir cisme yatay 20 N büyüklüğünde net kuvvet uygulandığında cismin ivmesi kaç m/s^2 olur?",
            options = mapOf("A" to "2", "B" to "4", "C" to "5", "D" to "15", "E" to "100"),
            correctOption = "B",
            topic = "Newton'un Hareket Yasaları"
        )
        assertValidTwinAndDistinctVariants(newtonQ)
    }

    @Test fun generatesVerifiedChemistryMolarityMoleAndPhTwins() {
        val molQ = verifiedQuestion(
            id = "chem-molarity-1",
            stem = "6 mol çözünen madde içeren 3 litre sulu çözeltinin molar derişimi kaç M'dir?",
            options = mapOf("A" to "1", "B" to "2", "C" to "3", "D" to "9", "E" to "18"),
            correctOption = "B",
            topic = "Sıvı Çözeltiler"
        )
        assertValidTwinAndDistinctVariants(molQ)

        val acidPhQ = verifiedQuestion(
            id = "chem-ph-acid-1",
            stem = "25 °C'de 0,01 M HCl sulu çözeltisinin pH değeri kaçtır?",
            options = mapOf("A" to "1", "B" to "2", "C" to "3", "D" to "7", "E" to "12"),
            correctOption = "B",
            topic = "Asit-Baz Dengesi"
        )
        assertValidTwinAndDistinctVariants(acidPhQ)

        val basePhQ = verifiedQuestion(
            id = "chem-ph-base-1",
            stem = "25 °C'de 10^-2 M KOH sulu çözeltisinin pH değeri kaçtır?",
            options = mapOf("A" to "2", "B" to "7", "C" to "11", "D" to "12", "E" to "13"),
            correctOption = "D",
            topic = "Asit-Baz Dengesi"
        )
        val baseTwin = requireNotNull(TwinLocalTemplateEngine.generate(basePhQ, 0))
        val baseAns = baseTwin.options.getValue(baseTwin.correctOption).toInt()
        assertTrue("Strong base twin pH must stay basic (>7)", baseAns in 8..13)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwinDiagramSpecTest {
    private val triangle = """{"kind":"triangle",
        "lines":[
          {"x1":0.1,"y1":0.8,"x2":0.8,"y2":0.8},
          {"x1":0.8,"y1":0.8,"x2":0.2,"y2":0.2},
          {"x1":0.2,"y1":0.2,"x2":0.1,"y2":0.8}],
        "circles":[],
        "labels":[{"x":0.1,"y":0.9,"text":"A"}]}"""

    @Test fun acceptsBoundedTriangleAndRejectsMissingLabels() {
        assertEquals("triangle", TwinDiagramSpec.parse(triangle)?.kind)
        assertNull(TwinDiagramSpec.parse(triangle.replace("\"labels\":[{\"x\":0.1,\"y\":0.9,\"text\":\"A\"}]", "\"labels\":[]")))
    }

    @Test fun rejectsOffCanvasFractionsAndMissingArrows() {
        assertNull(TwinDiagramSpec.parse(triangle.replace("\"x2\":0.8", "\"x2\":1.8")))
        assertNull(TwinDiagramSpec.parse("""{"kind":"vectors",
          "lines":[{"x1":0.1,"y1":0.1,"x2":0.8,"y2":0.8}],
          "labels":[{"x":0.1,"y":0.1,"text":"F"}]}"""))
        assertNull(TwinDiagramSpec.parse("""{"kind":"unsupported","lines":[],"labels":[]}"""))
    }

    @Test fun parsesTablesFlowchartsAndTimelinesAcrossSubjects() {
        val table = """{"kind":"table",
            "lines":[
                {"x1":0.1,"y1":0.1,"x2":0.9,"y2":0.1},
                {"x1":0.1,"y1":0.5,"x2":0.9,"y2":0.5},
                {"x1":0.1,"y1":0.9,"x2":0.9,"y2":0.9},
                {"x1":0.1,"y1":0.1,"x2":0.1,"y2":0.9}],
            "labels":[
                {"x":0.3,"y":0.3,"text":"Deney"},
                {"x":0.7,"y":0.3,"text":"Sonuç"},
                {"x":0.3,"y":0.7,"text":"I"},
                {"x":0.7,"y":0.7,"text":"II"}]}"""
        val flow = """{"kind":"flowchart",
            "lines":[
                {"x1":0.2,"y1":0.2,"x2":0.5,"y2":0.5,"arrow":true},
                {"x1":0.5,"y1":0.5,"x2":0.8,"y2":0.8}],
            "labels":[
                {"x":0.1,"y":0.1,"text":"Başlangıç"},
                {"x":0.8,"y":0.9,"text":"Bitiş"}]}"""
        assertEquals("table", TwinDiagramSpec.parse(table)?.kind)
        assertEquals("flowchart", TwinDiagramSpec.parse(flow)?.kind)
        assertEquals("timeline", TwinDiagramSpec.parse(
            flow.replace("flowchart", "timeline")
        )?.kind)
        assertNull(TwinDiagramSpec.parse(
            flow.replace("\"arrow\":true", "\"arrow\":false")
        ))
    }

    @Test fun nonlinearGraphPathsAreValidated() {
        val graph = """{"kind":"graph",
            "lines":[{"x1":0.1,"y1":0.8,"x2":0.9,"y2":0.8},
                     {"x1":0.1,"y1":0.8,"x2":0.1,"y2":0.1}],
            "paths":[{"points":[
                {"x":0.2,"y":0.7},{"x":0.4,"y":0.4},{"x":0.6,"y":0.7}]}],
            "labels":[{"x":0.95,"y":0.8,"text":"x"}]}"""
        val parsed = requireNotNull(TwinDiagramSpec.parse(graph))
        assertEquals(1, parsed.curves.size)
        assertEquals(3, parsed.curves[0].points.size)
        assertNull(TwinDiagramSpec.parse(graph.replace("\"x\":0.4", "\"x\":1.8")))
        assertNull(TwinDiagramSpec.parse(graph.replace(
            """{"x":0.4,"y":0.4},{"x":0.6,"y":0.7}""",
            """{"x":0.2,"y":0.7},{"x":0.2,"y":0.7}"""
        )))
    }

    @Test fun supportsExtendedScientificKindsPolygonsArcsRightAnglesAndDashedLines() {
        listOf("polygon", "coordinate", "venn", "numberline", "optics", "circuit").forEach {
            assertTrue("Expected kind $it to be supported", TwinDiagramSpec.supports(it))
        }

        val geoJson = """{
            "kind":"polygon",
            "lines":[
                {"x1":0.2,"y1":0.8,"x2":0.8,"y2":0.8,"ticks":1},
                {"x1":0.2,"y1":0.8,"x2":0.2,"y2":0.3,"ticks":1},
                {"x1":0.2,"y1":0.3,"x2":0.8,"y2":0.8,"dashed":true}
            ],
            "polygons":[{"fillHex":"#DBEAFE","points":[
                {"x":0.2,"y":0.8},{"x":0.8,"y":0.8},{"x":0.2,"y":0.3}
            ]}],
            "arcs":[{"cx":0.8,"cy":0.8,"radius":0.09,"startDeg":180,"sweepDeg":40}],
            "rightAngles":[{"vx":0.2,"vy":0.8,"ax":0.8,"ay":0.8,"bx":0.2,"by":0.3}],
            "labels":[{"x":0.15,"y":0.85,"text":"A"},{"x":0.85,"y":0.85,"text":"B"}]
        }"""
        val spec = requireNotNull(TwinDiagramSpec.parse(geoJson))
        assertEquals("polygon", spec.kind)
        assertTrue(spec.lines[2].dashed)
        assertEquals(1, spec.lines[0].tickCount)
        assertEquals(1, spec.polygons.size)
        assertEquals("#DBEAFE", spec.polygons[0].fillHex)
        assertEquals(1, spec.arcs.size)
        assertEquals(1, spec.rightAngles.size)

        // Reject unsafe/malformed hex colors
        assertNull(TwinDiagramSpec.parse(geoJson.replace("#DBEAFE", "url(evil)")))

        val vennJson = """{
            "kind":"venn",
            "circles":[
                {"cx":0.38,"cy":0.5,"radius":0.24},
                {"cx":0.62,"cy":0.5,"radius":0.24}
            ],
            "labels":[{"x":0.28,"y":0.5,"text":"A"},{"x":0.72,"y":0.5,"text":"B"}]
        }"""
        assertEquals("venn", TwinDiagramSpec.parse(vennJson)?.kind)

        val opticsJson = """{
            "kind":"optics",
            "lines":[
                {"x1":0.5,"y1":0.15,"x2":0.5,"y2":0.85},
                {"x1":0.15,"y1":0.25,"x2":0.5,"y2":0.5,"arrow":true},
                {"x1":0.5,"y1":0.5,"x2":0.15,"y2":0.75,"arrow":true},
                {"x1":0.15,"y1":0.5,"x2":0.85,"y2":0.5,"dashed":true}
            ],
            "labels":[{"x":0.52,"y":0.12,"text":"Ayna"}]
        }"""
        assertEquals("optics", TwinDiagramSpec.parse(opticsJson)?.kind)
    }

    @Test fun qualityGateRejectsMissingDiagramAndWrongFamily() {
        val source = TwinSourceAnalysis(
            transcript = "ABC üçgeninde AB=5, AC=12 ve A açısı 90 derece. BC uzunluğu nedir?",
            subSkill = "Dik üçgende Pisagor bağıntısı",
            exactQuestionPattern = "İki dik kenardan hipotenüsü hesaplama",
            orderedSolutionOperations = "dik kenarları karele ve topla, karekök al, eş şıkkı bul",
            independentlySolvedOriginalOption = "C",
            legible = true,
            canWriteStandaloneTextTwin = false,
            requiresDiagram = true,
            diagramFamily = "triangle"
        )
        assertNull(TwinQuestionQualityGate.checkSource(source, "C"))
        val draft = TwinQuestionDraft(
            stem = "Yeni ABC dik üçgeninde AB=8 ve AC=15 santimetredir. BC uzunluğu kaçtır?",
            options = mapOf("A" to "16", "B" to "18", "C" to "15", "D" to "17", "E" to "20"),
            correctOption = "D",
            explanation = "Pisagor bağıntısından BC²=8²+15²=64+225=289 olduğundan BC=17.",
            transformationLog = "5 ve 12 olan dik kenarlar 8 ve 15 olarak değiştirildi.",
            originalPatternKept = "iki dik kenardan hipotenüs hesaplama",
            orderedOperationsKept = "kareleri topla ve sonuçtan karekök al",
            diagramJson = triangle
        )
        assertNull(TwinQuestionQualityGate.checkDraft(source, draft))
        assertNotNull(TwinQuestionQualityGate.checkDraft(source, draft.copy(diagramJson = "")))
        assertNotNull(TwinQuestionQualityGate.checkDraft(source, draft.copy(diagramJson = triangle.replace("triangle", "graph"))))
        val audit = TwinIndependentAudit(
            solvedOptionWithoutAnswerKey = "D",
            sameSpecificSubSkill = true, sameProblemArchitecture = true,
            sameOrderedReasoning = true, transformedMeaningfulParameters = true,
            independentOfUnavailableDiagram = true, singleUnambiguousAnswer = true,
            sufficientAndConsistentInformation = true, notSourceCopy = true,
            diagramMatchesQuestion = false
        )
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(draft, audit))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwinRightTriangleTemplateTest {
    private val source = YksQuestion(
        id = "verified-345-triangle",
        number = 1,
        stemTop = "ABC dik üçgeninde A açısı 90° ve AB=3 cm, AC=4 cm olduğuna göre BC kaç cm'dir?",
        stemBottom = "",
        options = mapOf("A" to "3", "B" to "4", "C" to "5", "D" to "6", "E" to "7"),
        correctOption = "C",
        stepByStepSolution = "Pisagor bağıntısı: BC=5",
        topicHeader = "Dik Üçgenler",
        answerKeyVerified = true,
        visualType = com.example.data.QuestionVisualType.GEOMETRY_TRIANGLE
    )

    @Test fun createsNewNativeFigureAndRecomputedUniqueAnswer() {
        val twin = requireNotNull(TwinRightTriangleTemplate.generate(source))
        assertNotEquals(source.stemTop, twin.questionStem)
        assertNull(twin.errorMessage)
        assertEquals(5, twin.options.values.distinct().size)
        val parsed = requireNotNull(TwinDiagramSpec.parse(twin.diagramJson))
        assertEquals("triangle", parsed.kind)
        assertEquals(1, parsed.rightAngles.size)
        assertEquals(1, parsed.polygons.size)
        val values = Regex("""AB=(\d+)\s*cm,\s*AC=(\d+)\s*cm""")
            .find(twin.questionStem) ?: error("Missing twin leg lengths")
        val a = values.groupValues[1].toInt()
        val b = values.groupValues[2].toInt()
        val c = twin.options.getValue(twin.correctOption).toInt()
        assertEquals(a * a + b * b, c * c)
    }

    @Test fun triangleTwinsRotateThroughDistinctComputedSides() {
        val stems = (0..3).map { variant ->
            requireNotNull(TwinRightTriangleTemplate.generate(source, variant)).questionStem
        }
        assertEquals(4, stems.distinct().size)
    }

    @Test fun rejectsFalseSourceAnswerOrUnknownWording() {
        assertNull(TwinRightTriangleTemplate.generate(source.copy(correctOption = "B")))
        assertNull(TwinRightTriangleTemplate.generate(source.copy(answerKeyVerified = false)))
        assertNull(TwinRightTriangleTemplate.generate(source.copy(croppedImagePath = "uninspected-source.png")))
        assertNull(TwinRightTriangleTemplate.generate(
            source.copy(stemTop = "Şekildeki üçgende bir açı bilinmiyor.")
        ))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwinMathAndDiagramRendererTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun convertsLatexSuperscriptsSubscriptsFractionsSymbolsAndPremises() {
        val input = "I. x^2 + a_{n+1} <= \\frac{3}{5}\nII. \\sqrt{x+1} != \\alpha + \\theta -> \\pi"
        val annotated = buildTwinMathAnnotatedString(input)
        assertTrue(annotated.text.contains("x2"))
        assertTrue(annotated.text.contains("an+1"))
        assertTrue(annotated.text.contains("3/5"))
        assertTrue(annotated.text.contains("√(x+1)"))
        assertTrue(annotated.text.contains("≤"))
        assertTrue(annotated.text.contains("≠"))
        assertTrue(annotated.text.contains("α"))
        assertTrue(annotated.text.contains("θ"))
        assertTrue(annotated.text.contains("π"))
        assertTrue(annotated.text.contains("→"))

        assertTrue(annotated.spanStyles.any { it.item.baselineShift == BaselineShift.Superscript })
        assertTrue(annotated.spanStyles.any { it.item.baselineShift == BaselineShift.Subscript })
        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.ExtraBold })
    }

    @Test fun diagramCollisionResolverSeparatesIdenticalLabelPositionsWithinBounds() {
        val overlapping = listOf(
            DiagramLabelBox("A", cx = 100f, cy = 100f, width = 28f, height = 20f),
            DiagramLabelBox("B", cx = 100f, cy = 100f, width = 28f, height = 20f)
        )
        val resolved = resolveDiagramLabelCollisions(overlapping, canvasWidth = 240f, canvasHeight = 200f)
        assertEquals(2, resolved.size)
        val separated = abs(resolved[0].cx - resolved[1].cx) >= 20f ||
            abs(resolved[0].cy - resolved[1].cy) >= 16f
        assertTrue("Overlapping labels must be pushed apart", separated)
    }

    @Test fun scientificDiagramCardRendersValidPayloadAndHidesNullPayload() {
        val validCoordinateJson = """{
            "kind":"coordinate",
            "lines":[
                {"x1":0.1,"y1":0.5,"x2":0.9,"y2":0.5,"arrow":true},
                {"x1":0.5,"y1":0.9,"x2":0.5,"y2":0.1,"arrow":true}
            ],
            "paths":[{"points":[
                {"x":0.2,"y":0.8},{"x":0.5,"y":0.5},{"x":0.8,"y":0.2}
            ]}],
            "labels":[{"x":0.92,"y":0.5,"text":"x"},{"x":0.5,"y":0.08,"text":"y"}]
        }"""
        compose.setContent {
            Column {
                TwinMathRichText(
                    text = "f(x) = x^2 + 3x fonksiyonu için f'(2) kaçtır?",
                    modifier = Modifier.testTag("rich_math_stem")
                )
                TwinScientificDiagramCard(
                    diagramJson = validCoordinateJson,
                    modifier = Modifier.testTag("valid_diagram_card")
                )
                TwinScientificDiagramCard(
                    diagramJson = "invalid-json",
                    modifier = Modifier.testTag("invalid_diagram_card")
                )
            }
        }
        compose.onNodeWithTag("rich_math_stem").assertIsDisplayed()
        compose.onNodeWithText("f'(2)", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("valid_diagram_card").assertIsDisplayed()
        compose.onNodeWithTag("invalid_diagram_card").assertDoesNotExist()
    }
}
