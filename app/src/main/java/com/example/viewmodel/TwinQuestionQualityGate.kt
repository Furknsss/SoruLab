package com.example.viewmodel

import java.util.Locale

/**
 * A twin is a parameter/term transformation of a specific source problem,
 * NOT another question selected solely because it belongs to the same topic.
 *
 * These checks are intentionally fail-closed on correctness and ambiguity while
 * avoiding false rejections on verbal questions, premise indices, structural exponents,
 * and adaptable figures.
 */
internal data class TwinSourceAnalysis(
    val transcript: String,
    val subSkill: String,
    val exactQuestionPattern: String,
    val orderedSolutionOperations: String,
    val independentlySolvedOriginalOption: String,
    val legible: Boolean,
    val canWriteStandaloneTextTwin: Boolean,
    val requiresDiagram: Boolean = false,
    val diagramFamily: String = "none"
)

internal data class TwinQuestionDraft(
    val stem: String,
    val options: Map<String, String>,
    val correctOption: String,
    val explanation: String,
    val transformationLog: String,
    val originalPatternKept: String,
    val orderedOperationsKept: String,
    val diagramJson: String = "",
    val subSkillBadge: String = "",
    val hintText: String = "",
    val distractorReasons: Map<String, String> = emptyMap(),
    val stepByStepCards: List<String> = emptyList()
)

internal data class TwinIndependentAudit(
    val solvedOptionWithoutAnswerKey: String,
    val sameSpecificSubSkill: Boolean,
    val sameProblemArchitecture: Boolean,
    val sameOrderedReasoning: Boolean,
    val transformedMeaningfulParameters: Boolean,
    val independentOfUnavailableDiagram: Boolean,
    val singleUnambiguousAnswer: Boolean,
    val sufficientAndConsistentInformation: Boolean,
    val notSourceCopy: Boolean,
    val diagramMatchesQuestion: Boolean = true
)

internal object TwinQuestionQualityGate {
    private val labels = setOf("A", "B", "C", "D", "E")
    private val turkish = Locale.forLanguageTag("tr-TR")

    // Standard environmental/geometric reference constants that often remain fixed
    // across genuinely distinct physics/chemistry/geometry questions when no other
    // problem-specific numerical parameters exist.
    private val benignSoleReferenceNumbers = setOf("0", "1", "25", "90", "180", "360", "100")

    private val compatibleDiagramGroups: List<Set<String>> = listOf(
        setOf("coordinate", "graph"),
        setOf("circuit", "schematic"),
        setOf("optics", "vectors"),
        setOf("numberline", "timeline")
    )

    private val leadingQuestionNumberRegex = Regex(
        """^\s*(?:soru\s*)?\d{1,3}\s*[.):\-]\s+(?=["“'A-ZÇĞİÖŞÜa-zçğıöşü(])""",
        RegexOption.IGNORE_CASE
    )
    private val parenthesizedSentenceIndexRegex = Regex(
        """(?<![A-Za-zÇĞİÖŞÜçğıöşü0-9_'+\-*/=^·])\(\s*[1-9]\s*\)(?=\s*["“']?[A-ZÇĞİÖŞÜa-zçğıöşü])"""
    )
    private val inlinePremiseIndexRegex = Regex(
        """(?m)(?:^|\s)[1-9]\s*[.)]\s+(?=["“']?[A-ZÇĞİÖŞÜa-zçğıöşü]{2,})"""
    )
    private val structuralOrdinalRegex = Regex(
        """\b[1-9]\.\s*(?:dereceden|öncül|oncul|adım|adim|cümle|cumle|bölge|bolge|periyot|grup|kuşak|kusak|basamak|yüzyıl|yuzyil)\b""",
        RegexOption.IGNORE_CASE
    )
    private val chemicalFormulaRegex = Regex(
        """(?<![A-Za-z0-9])(?:H2O2|H2SO4|H2CO3|HNO3|H3PO4|C6H12O6|C2H5OH|CH3COOH|CaCO3|NaHCO3|Al2O3|Fe2O3|Fe3O4|N2O5|N2O4|P2O5|H2O|CO2|SO2|SO3|NO2|N2O|NH3|NH4|CH4|C2H6|C2H4|C2H2|C3H8|MgCl2|CaCl2|Na2SO4|KNO3|O2|O3|N2|H2|Cl2|Br2|I2|F2)(?![A-Za-z0-9])"""
    )
    private val variablePowerRegex = Regex(
        """(?<=[A-Za-zÇĞİÖŞÜçğıöşü)\]])\s*\^\s*\{?\s*[+-]?\d{1,2}\s*\}?"""
    )
    private val variableSubscriptRegex = Regex(
        """(?<=[A-Za-zÇĞİÖŞÜçğıöşü])\s*_\s*\{?\s*\d{1,2}\s*\}?"""
    )
    private val unicodeSuperSubOnVarRegex = Regex(
        """(?<=[A-Za-zÇĞİÖŞÜçğıöşü)\]])(?:⁻?[¹²³⁴⁵⁶⁷⁸⁹⁰]+|[₀₁₂₃₄₅₆₇₈₉]+)"""
    )
    private val numberTokenRegex = Regex("""\d+(?:[.,]\d+)?""")
    private val wordTokenRegex = Regex("""[a-zçğıöşü]{3,}""")

    private fun normalized(raw: String): String = raw
        .lowercase(turkish)
        .replace(Regex("""\s+"""), " ")
        .trim()

    internal fun areCompatibleDiagramFamilies(expected: String, actual: String): Boolean {
        val a = expected.trim().lowercase(Locale.ROOT)
        val b = actual.trim().lowercase(Locale.ROOT)
        if (a == b) return true
        return compatibleDiagramGroups.any { a in it && b in it }
    }

    internal fun stripInlineOptionsFromTranscript(transcript: String): String {
        val firstAnswerMarker = Regex("""(?i)(?:^|\s)A[).]\s*""")
            .find(transcript)?.range?.first ?: transcript.length
        return transcript.take(firstAnswerMarker).trim()
    }

    /**
     * Extracts problem-defining numerical parameters while ignoring structural notation
     * such as `(1) ... (2) ...` paragraph indices, `1) ... 2) ...` premise markers,
     * `x^2` / `x²` / `x_1` variable powers and subscripts, `2. dereceden` ordinal labels,
     * and standard molecular formulas (`H2O`, `CO2`).
     */
    internal fun extractMeaningfulParameterNumbers(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        val scrubbed = raw
            .replace(leadingQuestionNumberRegex, " ")
            .replace(parenthesizedSentenceIndexRegex, " ")
            .replace(inlinePremiseIndexRegex, " ")
            .replace(structuralOrdinalRegex, " ")
            .replace(chemicalFormulaRegex, " ")
            .replace(variablePowerRegex, " ")
            .replace(variableSubscriptRegex, " ")
            .replace(unicodeSuperSubOnVarRegex, " ")
        return numberTokenRegex.findAll(scrubbed)
            .map { it.value.replace(',', '.') }
            .toSet()
    }

    internal fun wordOverlapSimilarity(first: String, second: String): Double {
        val wordsA = wordTokenRegex.findAll(normalized(first)).map { it.value }.toSet()
        val wordsB = wordTokenRegex.findAll(normalized(second)).map { it.value }.toSet()
        if (wordsA.isEmpty() || wordsB.isEmpty()) return 0.0
        return (2.0 * wordsA.intersect(wordsB).size) / (wordsA.size + wordsB.size)
    }

    fun checkSource(source: TwinSourceAnalysis, verifiedOriginalOption: String?): String? {
        if (!source.legible || source.transcript.trim().length < 20) return "Kaynak soru net okunamadı."
        val family = source.diagramFamily.trim().lowercase(Locale.ROOT)
        if (source.requiresDiagram && !TwinDiagramSpec.supports(family) && !source.canWriteStandaloneTextTwin) {
            return "Kaynak şeklin türü henüz güvenilir şekilde yeniden çizilemiyor."
        }
        if (!source.canWriteStandaloneTextTwin && !source.requiresDiagram) {
            return "Kaynak sorunun gerekli bilgileri metinle verilemiyor."
        }
        if (source.subSkill.trim().length < 5 || source.exactQuestionPattern.trim().length < 10 ||
            source.orderedSolutionOperations.trim().length < 10
        ) return "Kaynak sorunun özgün çözüm şablonu güvenilir biçimde çıkarılamadı."
        val originalOption = source.independentlySolvedOriginalOption.trim().uppercase(Locale.ROOT)
        if (originalOption !in labels) {
            return "Kaynak sorunun cevabı bağımsız çözüme göre doğrulanamadı."
        }
        if (verifiedOriginalOption != null &&
            originalOption != verifiedOriginalOption.trim().uppercase(Locale.ROOT)
        ) return "Kaynak cevap anahtarı ile bağımsız çözüm çelişiyor."
        return null
    }

    fun checkDraft(
        source: TwinSourceAnalysis,
        draft: TwinQuestionDraft,
        mode: TwinDifficultyMode = TwinDifficultyMode.EXACT
    ): String? {
        val cleanStem = normalized(draft.stem)
        if (cleanStem.length !in 20..3800) return "Yeni soru kökü eksik veya aşırı uzun."
        if (cleanStem == normalized(source.transcript)) return "Kaynak soru aynen kopyalanmış."
        if (draft.options.keys != labels) return "Beş şıkkın tamamı bulunmalı."
        val values = draft.options.values.map(::normalized)
        if (values.any { it.length !in 1..500 } || values.distinct().size != 5) {
            return "Şıklar boş, tekrar ediyor veya okunamayacak kadar uzun."
        }
        val cleanCorrect = draft.correctOption.trim().uppercase(Locale.ROOT)
        if (cleanCorrect !in labels) return "Yeni doğru cevap A-E arasında değil."
        if (draft.explanation.trim().length < 32) return "Hesaplanmış adım adım çözüm eksik."
        if (draft.transformationLog.trim().length < 10) return "Değiştirilen nicelik ve koşullar belgelenmemiş."
        if (draft.originalPatternKept.trim().length < 8 ||
            draft.orderedOperationsKept.trim().length < 8
        ) {
            return "Özgün soru kalıbı ve çözüm adımları eşleştirilmemiş."
        }

        // A direct copy with a different answer key is not a twin.
        // The PDF transcription may put the A-E options inline after the
        // question stem, not on a new line. Compare against the pure stem too.
        val originalStemWithoutOptions = stripInlineOptionsFromTranscript(source.transcript)
        if (originalStemWithoutOptions.isNotBlank() &&
            cleanStem == normalized(originalStemWithoutOptions)
        ) {
            return "Soru kökü kaynakla aynı."
        }

        val stemWordSim = if (originalStemWithoutOptions.isNotBlank()) {
            wordOverlapSimilarity(originalStemWithoutOptions, draft.stem)
        } else {
            wordOverlapSimilarity(source.transcript, draft.stem)
        }

        val sourceNumbers = extractMeaningfulParameterNumbers(
            originalStemWithoutOptions.ifBlank { source.transcript }
        )
        val twinNumbers = extractMeaningfulParameterNumbers(draft.stem)
        if (sourceNumbers.isNotEmpty() && twinNumbers.isNotEmpty() &&
            sourceNumbers == twinNumbers
        ) {
            val onlyBenignReferenceConstants =
                sourceNumbers.size <= 2 && sourceNumbers.all { it in benignSoleReferenceNumbers }
            if (!onlyBenignReferenceConstants || stemWordSim >= 0.68) {
                return "Kaynağın sayısal verileri hiç değişmemiş."
            }
        } else if (sourceNumbers.isEmpty() && twinNumbers.isEmpty()) {
            if (originalStemWithoutOptions.length >= 45 && stemWordSim >= 0.90) {
                return "Sözel soru kökü kaynağa aşırı benziyor; özgün bağlam dönüşümü yetersiz."
            }
        }

        val sourceFamily = source.diagramFamily.trim().lowercase(Locale.ROOT)
        val sourceSupportsRenderableDiagram = source.requiresDiagram && TwinDiagramSpec.supports(sourceFamily)
        if (sourceSupportsRenderableDiagram) {
            val diagram = TwinDiagramSpec.parse(draft.diagramJson)
                ?: if (source.canWriteStandaloneTextTwin && draft.diagramJson.isBlank()) {
                    null
                } else {
                    return "İkiz soru için gerekli yeni şekil eksik veya çizilemez."
                }
            if (diagram != null && !areCompatibleDiagramFamilies(sourceFamily, diagram.kind)) {
                return "Yeni şekil orijinalin şekil ailesini korumuyor."
            }
        } else if (draft.diagramJson.isNotBlank()) {
            if (!source.requiresDiagram) {
                return "Orijinalde olmayan bir şekil eklenmiş."
            }
            // Source had an unsupported visual (e.g. photo/sketch) and draft adapted it
            // into a supported schematic/table/polygon diagram: accept if valid spec!
            if (TwinDiagramSpec.parse(draft.diagramJson) == null) {
                return "İkiz soru için üretilen şekil geçersiz."
            }
        }

        val danglingVisualReferences = listOf(
            "yukarıdaki şekil", "aşağıdaki şekil", "verilen grafiğe göre",
            "şekilde gösterilen", "yandaki grafik", "yukarıdaki tablo",
            "aşağıdaki görsel", "şekle göre", "yandaki şekil", "aşağıdaki grafik"
        )
        if (danglingVisualReferences.any { cleanStem.contains(it) } && draft.diagramJson.isBlank()) {
            return "Yeni soruda gösterilmeyen bir görsele gönderme var."
        }
        return null
    }

    fun checkIndependentAudit(
        draft: TwinQuestionDraft,
        audit: TwinIndependentAudit,
        mode: TwinDifficultyMode = TwinDifficultyMode.EXACT
    ): String? {
        if (audit.solvedOptionWithoutAnswerKey.trim().uppercase(Locale.ROOT) !=
            draft.correctOption.trim().uppercase(Locale.ROOT)
        ) {
            return "Bağımsız çözücü cevap anahtarıyla aynı sonucu bulamadı."
        }
        if (!audit.sameSpecificSubSkill || !audit.sameProblemArchitecture ||
            !audit.sameOrderedReasoning
        ) {
            return when (mode) {
                TwinDifficultyMode.WARMUP ->
                    "Isınma ikizi kaynak sorunun temel kazanım ve çözüm omurgasını korumuyor."
                TwinDifficultyMode.EXACT ->
                    "Bu soru aynı konuda olsa da orijinalin birebir çözüm kalıbını taşımıyor."
                TwinDifficultyMode.TRANSFER ->
                    "Transfer ikizi kaynak sorunun çekirdek teorem ve çıkarım yapısını korumuyor."
            }
        }
        if (!audit.transformedMeaningfulParameters || !audit.notSourceCopy) {
            return "Sorunun verileri ve terimleri özgün biçimde dönüştürülmemiş."
        }
        if (!audit.independentOfUnavailableDiagram) {
            return "Yeni sorunun çözümü eksik bir şekil veya tabloya bağlı."
        }
        if (!audit.diagramMatchesQuestion) {
            return "Yeniden çizilen şekil soru kökü ve çözüm ile tutarlı değil."
        }
        if (!audit.singleUnambiguousAnswer || !audit.sufficientAndConsistentInformation) {
            return "Tek ve tutarlı bir doğru seçenek bağımsız olarak onaylanmadı."
        }
        return null
    }
}
