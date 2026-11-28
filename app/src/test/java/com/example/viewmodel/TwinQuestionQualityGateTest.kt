package com.example.viewmodel

import com.example.data.DifficultyLevel
import com.example.data.YksQuestion
import org.junit.Assert.*
import org.junit.Test

/** Proof that merely sharing the same topic cannot pass the twin gate, while avoiding false rejections. */
class TwinQuestionQualityGateTest {
    private val original = TwinSourceAnalysis(
        transcript = "Bir f(x)=2x+3 fonksiyonu için f(4) değeri kaçtır? A)9 B)10 C)11 D)12 E)13",
        subSkill = "Doğrusal fonksiyonda yerine koyma",
        exactQuestionPattern = "ax+b biçimindeki fonksiyonda verilen x için f(x) hesaplama",
        orderedSolutionOperations = "verilen x sayısını ax+b ifadesine yerleştir, çarp, sabiti topla",
        independentlySolvedOriginalOption = "C",
        legible = true,
        canWriteStandaloneTextTwin = true
    )
    private val twin = TwinQuestionDraft(
        stem = "Bir g(x)=3x+5 fonksiyonu veriliyor. Buna göre g(4) değeri kaçtır?",
        options = mapOf("A" to "12", "B" to "14", "C" to "16", "D" to "17", "E" to "19"),
        correctOption = "D",
        explanation = "g(4)=3·4+5=12+5=17. Bu nedenle doğru cevap D seçeneğidir.",
        transformationLog = "Katsayı 2 yerine 3 ve sabit 3 yerine 5 seçildi.",
        originalPatternKept = "ax+b doğrusal fonksiyonuna değer yerleştirme",
        orderedOperationsKept = "x değerini yerine yaz, çarp, sabiti topla"
    )
    private val reviewed = TwinIndependentAudit(
        solvedOptionWithoutAnswerKey = "D",
        sameSpecificSubSkill = true,
        sameProblemArchitecture = true,
        sameOrderedReasoning = true,
        transformedMeaningfulParameters = true,
        independentOfUnavailableDiagram = true,
        singleUnambiguousAnswer = true,
        sufficientAndConsistentInformation = true,
        notSourceCopy = true
    )

    @Test fun acceptsOnlyStructurallyVerifiedAnalogue() {
        assertNull(TwinQuestionQualityGate.checkSource(original, "C"))
        assertNull(TwinQuestionQualityGate.checkDraft(original, twin))
        assertNull(TwinQuestionQualityGate.checkIndependentAudit(twin, reviewed))
    }

    @Test fun rejectsSameTopicDifferentReasoning() {
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(sameOrderedReasoning = false)
        ))
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(sameProblemArchitecture = false)
        ))
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(sameSpecificSubSkill = false)
        ))
    }

    @Test fun rejectsWrongAnswerEvenIfEveryOtherFlagIsYes() {
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(solvedOptionWithoutAnswerKey = "A")
        ))
    }

    @Test fun rejectsDuplicateOptionsAndMissingVisual() {
        assertNotNull(TwinQuestionQualityGate.checkDraft(
            original, twin.copy(options = twin.options + ("E" to "17"))
        ))
        assertNotNull(TwinQuestionQualityGate.checkDraft(
            original, twin.copy(stem = "Yukarıdaki şekle göre g(4) değeri kaçtır?")
        ))
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(independentOfUnavailableDiagram = false)
        ))
    }

    @Test fun rejectsUnchangedSourceAndUnverifiedOriginal() {
        assertNotNull(TwinQuestionQualityGate.checkDraft(
            original, twin.copy(stem = original.transcript)
        ))
        assertNotNull(TwinQuestionQualityGate.checkSource(original, "B"))
        assertNotNull(TwinQuestionQualityGate.checkSource(
            original.copy(canWriteStandaloneTextTwin = false), null
        ))
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(singleUnambiguousAnswer = false)
        ))
    }

    @Test fun rejectsMissingMeaningfulParameterChangeAndAmbiguity() {
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(transformedMeaningfulParameters = false)
        ))
        assertNotNull(TwinQuestionQualityGate.checkIndependentAudit(
            twin, reviewed.copy(sufficientAndConsistentInformation = false)
        ))
        assertNotNull(TwinQuestionQualityGate.checkDraft(
            original, twin.copy(stem = "Bir f(x)=2x+3 fonksiyonu için f(4) değeri kaçtır?")
        ))
    }

    @Test fun acceptsNumberedSentencePremisesInTurkishAndBiologyWithoutFalseNumericRejection() {
        val verbalSource = TwinSourceAnalysis(
            transcript = "(1) Sanatçı doğayı olduğu gibi kopyalamak yerine yeniden yorumlar. " +
                "(2) Eserlerinde kişisel duyarlılığını ön plana çıkarır. " +
                "(3) Dil işçiliğine büyük özen gösterir. Bu parçadaki numaralanmış cümlelerin hangisinde neden-sonuç ilişkisi vardır?",
            subSkill = "Paragrafta numaralanmış cümlelerde anlam ilişkisi",
            exactQuestionPattern = "Numaralı cümlelerden anlam ilişkisi saptama",
            orderedSolutionOperations = "her cümleyi yargı ve gerekçe bakımından incele, eşleştir",
            independentlySolvedOriginalOption = "A",
            legible = true,
            canWriteStandaloneTextTwin = true
        )
        val verbalTwin = TwinQuestionDraft(
            stem = "(1) Bilim insanı deney sonuçlarını yansız bir dille kayıt altına alır. " +
                "(2) Gözlemlerini tekrarlanabilir ölçütlerle denetlediği için güvenilir bulgulara ulaşır. " +
                "(3) Elde ettiği verileri meslektaşlarıyla paylaşır. Bu parçadaki numaralanmış cümlelerin hangisinde neden-sonuç ilişkisi vardır?",
            options = mapOf("A" to "Yalnız I", "B" to "Yalnız II", "C" to "Yalnız III", "D" to "I ve II", "E" to "II ve III"),
            correctOption = "B",
            explanation = "İkinci cümlede 'denetlediği için' ifadesi açık bir gerekçe-sonuç bağı kurmaktadır.",
            transformationLog = "Sanatçı temalı metin bilim insanı ve deney bağlamına dönüştürüldü.",
            originalPatternKept = "Üç numaralı cümleden neden-sonuç yargısını belirleme",
            orderedOperationsKept = "cümlelerin yargı-gerekçe bağını sırayla denetle"
        )
        assertTrue(TwinQuestionQualityGate.extractMeaningfulParameterNumbers(verbalSource.transcript).isEmpty())
        assertNull(TwinQuestionQualityGate.checkDraft(verbalSource, verbalTwin))
    }

    @Test fun acceptsSymbolicExponentsSubscriptsAndChemicalFormulasWhenParametersChanged() {
        val algebraSource = TwinSourceAnalysis(
            transcript = "Gerçel sayılarda tanımlı x^2 - ax + b = 0 ikinci dereceden denkleminin kökleri x_1 ve x_2'dir. x_1 + x_2 = a bağıntısını sağlayan ifade hangisidir?",
            subSkill = "İkinci dereceden denklemde kök-katsayı bağıntısı",
            exactQuestionPattern = "Sembolik katsayılı denklemde Vieta toplamı",
            orderedSolutionOperations = "başkatsayıyı ve x katsayısını belirle, -b/a oranını yaz",
            independentlySolvedOriginalOption = "B",
            legible = true,
            canWriteStandaloneTextTwin = true
        )
        val algebraTwin = TwinQuestionDraft(
            stem = "Gerçel sayılarda tanımlı x^2 + mx - n = 0 denkleminin gerçel kökleri x_1 ve x_2 olduğuna göre kökler toplamının m türünden eşiti aşağıdakilerden hangisidir?",
            options = mapOf("A" to "m", "B" to "-m", "C" to "n", "D" to "-n", "E" to "m + n"),
            correctOption = "B",
            explanation = "ax²+bx+c=0 denkleminde kökler toplamı -b/a olduğundan -m/1 = -m bulunur.",
            transformationLog = "Sembolik katsayılar -a ve +b yerine +m ve -n olarak değiştirildi.",
            originalPatternKept = "Sembolik ikinci dereceden denklemde kökler toplamı",
            orderedOperationsKept = "katsayıları oku ve -b/a formülünü uygula"
        )
        assertEquals(
            setOf("0"),
            TwinQuestionQualityGate.extractMeaningfulParameterNumbers(algebraSource.transcript)
        )
        assertNull(TwinQuestionQualityGate.checkDraft(algebraSource, algebraTwin))

        // Exponential base & power with numerical base (2^5 vs 2^7) MUST still preserve 2 and 5 as meaningful numbers!
        assertEquals(
            setOf("2", "5"),
            TwinQuestionQualityGate.extractMeaningfulParameterNumbers("2^5 ifadesinin değeri kaçtır?")
        )
        // Standard chemistry formula subscripts in H2O and CO2 are ignored while 25 °C sole reference allows distinct stem
        val chemNums = TwinQuestionQualityGate.extractMeaningfulParameterNumbers(
            "25 °C sıcaklıkta H2O sıvısı ve CO2 gazı tepkimeye giriyor."
        )
        assertEquals(setOf("25"), chemNums)
    }

    @Test fun adaptsUnsupportedIllustrationSourceWhenStandaloneTextTwinIsPossible() {
        val illustratedBiologySource = TwinSourceAnalysis(
            transcript = "Fotoğraftaki deney düzeneğinde özdeş saksı bitkilerinden K bitkisi yeşil ışıkta, L bitkisi mor ışıkta bekletiliyor. Fotosentez hızları arasındaki ilişki nedir?",
            subSkill = "Işık dalga boyunun fotosentez hızına etkisi",
            exactQuestionPattern = "Farklı ışık renklerinde özdeş bitkilerin fotosentez hızını karşılaştırma",
            orderedSolutionOperations = "klorofilin soğurduğu ışık renklerini karşılaştır, hız sırasını bul",
            independentlySolvedOriginalOption = "D",
            legible = true,
            canWriteStandaloneTextTwin = true,
            requiresDiagram = true,
            diagramFamily = "unsupported"
        )
        assertNull(TwinQuestionQualityGate.checkSource(illustratedBiologySource, "D"))
        val standaloneTextTwin = TwinQuestionDraft(
            stem = "Özdeş iki su bitkisi olan X ve Y düzeneğinden X kırmızı ışıkla, Y ise yeşil ışıkla eşit şiddette aydınlatılıyor. Optimum sıcaklıkta birim zamanda açığa çıkan O₂ kabarcık sayısı karşılaştırıldığında hangisi doğrudur?",
            options = mapOf(
                "A" to "Y düzeneğinde daha fazladır",
                "B" to "İki düzenekte eşittir",
                "C" to "Her ikisinde de fotosentez durur",
                "D" to "X düzeneğinde daha fazladır",
                "E" to "Önce Y sonra X artar"
            ),
            correctOption = "D",
            explanation = "Klorofil kırmızı ışığı yeşil ışığa göre çok daha yüksek oranda soğurduğundan X düzeneğinde fotosentez hızı ve O₂ üretimi daha fazladır.",
            transformationLog = "K-L saksı bitkileri ve mor-yeşil ışık yerine X-Y su bitkileri ve kırmızı-yeşil ışık kullanıldı.",
            originalPatternKept = "Işık rengine göre fotosentez hızı karşılaştırması",
            orderedOperationsKept = "soğurulma oranını belirle, O₂ üretim hızını sırala"
        )
        assertNull(TwinQuestionQualityGate.checkDraft(illustratedBiologySource, standaloneTextTwin))
    }

    @Test fun frontierGemini4CascadeAndPedagogicalEnrichmentStaySpoilerFree() {
        assertEquals(
            listOf("gemini-4-hydrogen", "gemini-4-argon", "gemini-3.5-flash-lite", "gemini-3.8-flash"),
            TwinQuestionGenerationEngine.MODEL_CASCADE
        )
        assertEquals(
            listOf("gemini-4-argon", "gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-4-hydrogen"),
            TwinQuestionGenerationEngine.candidateModelsOrder(1)
        )
        assertTrue(TwinQuestionGenerationEngine.SUPPORTED_DIAGRAM_FAMILIES.containsAll(
            listOf("polygon", "coordinate", "venn", "numberline", "optics", "circuit")
        ))

        val q = YksQuestion(
            id = "q_enrich_1",
            number = 1,
            topicHeader = "Fonksiyonlar",
            learningOutcomeName = "Doğrusal fonksiyonda değer bulma",
            stemTop = "Bir f(x) = 2x + 3 fonksiyonu için f(4) kaçtır?",
            stemBottom = "",
            options = mapOf("A" to "9", "B" to "10", "C" to "11", "D" to "12", "E" to "13"),
            correctOption = "C",
            difficulty = DifficultyLevel.ORTA,
            stepByStepSolution = "f(4) = 11"
        )
        val rawModal = TwinQuestionModalData(
            topicTitle = "Fonksiyonlar",
            questionStem = "Bir g(x) = 3x + 5 fonksiyonu için g(4) değeri kaçtır?",
            options = mapOf("A" to "15", "B" to "16", "C" to "17", "D" to "18", "E" to "19"),
            correctOption = "C",
            solutionExplanation = "Önce x yerine 4 yazılır: g(4) = 3 × 4 + 5. Çarpma ve toplama yapıldığında 12 + 5 = 17 bulunur.",
            hintText = "Doğru cevap C şıkkıdır ve sonuç = 17 bulunur." // Spoiler that must be stripped!
        )
        val enriched = TwinMasteryOrchestrator.enrichPedagogicalMetadata(
            twin = rawModal,
            source = q,
            mode = TwinDifficultyMode.WARMUP
        )
        assertEquals(TwinDifficultyMode.WARMUP, enriched.twinMode)
        assertEquals("Doğrusal fonksiyonda değer bulma", enriched.subSkillBadge)
        assertFalse("Spoiler hint must be replaced", enriched.hintText.contains("17"))
        assertFalse("Spoiler option letter must be replaced", enriched.hintText.contains("C şıkkı"))
        assertTrue(enriched.hintText.isNotBlank())
        assertEquals(2, enriched.stepByStepCards.size)
        assertEquals(4, enriched.distractorReasons.size)
        assertNull(enriched.distractorReasons["C"])
    }
}
