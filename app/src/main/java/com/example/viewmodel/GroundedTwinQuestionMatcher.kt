package com.example.viewmodel

import com.example.data.CustomQuestionRecord
import com.example.data.DifficultyLevel
import com.example.data.YksQuestion
import com.example.data.fourTier
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Offline, evidence-based twin question selection.
 *
 * A twin is NEVER the original question with renumbered options. It must be
 * another locally available question in the same subject/topic with an actual
 * publisher answer key and matching structural reasoning architecture.
 * Do not invent a question, solution, or sub-outcome.
 */
internal object GroundedTwinQuestionMatcher {
    private val options = setOf("A", "B", "C", "D", "E")
    private val turkish = Locale.forLanguageTag("tr-TR")

    private val boilerplateStems = setOf(
        "veril", "olduğ", "oldug", "göre", "gore", "buna", "aşağı", "asagi",
        "yukarı", "yukari", "hangis", "kaçtır", "kactir", "nedir", "soru",
        "ifadeler", "seçenek", "secenek", "doğru", "dogru", "yanlış", "yanlis",
        "değer", "deger", "işlem", "islem", "sonuc", "sonuç", "ise", "için", "icin"
    )

    private val highSignalDomainStems = setOf(
        "bileşk", "bilesk", "tanım", "tanim", "görünt", "gorunt", "örten", "orten",
        "birebir", "ters", "doğrusal", "dogrusal", "sabit", "parabol", "tepe",
        "simetri", "diskriminant", "kökler", "kokler", "polinom", "kalan", "başkatsay",
        "türev", "turev", "ekstremum", "maksimum", "minimum", "teğet", "teget",
        "limit", "sürekl", "surekl", "integral", "riemann", "logaritma", "dizi",
        "aritmetik", "geometrik", "olasılık", "olasilik", "kombinasyon", "permütasyon",
        "binom", "üçgen", "ucgen", "pisagor", "öklid", "oklid", "benzerlik", "açıortay",
        "kenarortay", "çember", "cember", "yarıçap", "yaricap", "analitik", "eğim", "egim",
        "vektör", "vektor", "ivme", "hız", "kuvvet", "sürtünm", "enerji", "momentum",
        "tork", "denge", "akım", "akim", "direnç", "direnc", "optik", "mercek", "ayna",
        "dalga", "mol", "molarit", "çözünür", "cozunur", "entalpi", "elektroliz",
        "organel", "enzim", "atp", "fotosentez", "solunum", "mitoz", "mayoz", "kalıtım",
        "nöron", "noron", "hormon", "nefron", "alveol", "ekosistem", "paragraf", "anlatım"
    )

    private val turkishSuffixes = listOf(
        "larının", "lerinin", "larında", "lerinde", "lardan", "lerden",
        "ların", "lerin", "ndaki", "ndeki", "sında", "sinde", "sından", "sinden",
        "müze", "mize", "nızda", "nizde", "sıyla", "siyle", "larıyla", "leriyle",
        "unun", "ünün", "ının", "inin", "ndan", "nden", "sına", "sine", "sını", "sini",
        "lığı", "liği", "luğu", "lüğü", "dığı", "diği", "duğu", "düğü",
        "tığı", "tiği", "tuğu", "tüğü", "ması", "mesi", "ları", "leri",
        "dan", "den", "tan", "ten", "nın", "nin", "nun", "nün",
        "lar", "ler", "dir", "dır", "dur", "dür", "tir", "tır", "tur", "tür",
        "da", "de", "ta", "te", "ya", "ye", "yı", "yi", "yu", "yü",
        "na", "ne", "nı", "ni", "nu", "nü", "ın", "in", "un", "ün",
        "a", "e", "ı", "i", "u", "ü"
    )

    private fun normalized(value: String): String =
        value.trim().lowercase(turkish)
            .replace(Regex("\\s+"), " ")

    internal fun stripTrailingImportMarker(raw: String): String =
        raw.replace(Regex("""(?i)\s+soru\s*:\s*[\w\-]+\s*$"""), "").trim()

    // Canonical numerical/variable mask comparing question FORM rather than concrete values.
    internal fun questionShape(raw: String): String = normalized(stripTrailingImportMarker(raw))
        .replace(Regex("(?<![a-zçğıöşü])(?:f|g|h|p|q)\\s*\\(\\s*x\\s*\\)"), "k(x)")
        .replace(Regex("(?<![a-zçğıöşü])(?:f|g|h|p|q)\\s*\\(\\s*[+-]?\\d+(?:[.,]\\d+)?\\s*\\)"), "k(#)")
        .replace(Regex("\\d+(?:[.,]\\d+)?"), "#")
        .replace(Regex("\\s+"), " ")
        .take(1000)

    private fun charShapeSimilarity(first: String, second: String): Double {
        if (first.length < 30 || second.length < 30) return 0.0
        val lengthRatio = first.length.toDouble() / second.length.toDouble()
        if (lengthRatio !in 0.52..1.92) return 0.0
        fun grams(text: String): Set<String> =
            text.windowed(4, step = 1, partialWindows = false).toSet()
        val a = grams(first)
        val b = grams(second)
        if (a.isEmpty() || b.isEmpty()) return 0.0
        return 2.0 * a.intersect(b).size / (a.size + b.size)
    }

    /** Lightweight Turkish morphological stemmer for curriculum & problem-structure matching. */
    internal fun turkishStem(word: String): String {
        var w = word.lowercase(turkish).trim()
            .replace('’', '\'')
            .substringBefore('\'')
        if (w.length <= 4) return w
        for (suffix in turkishSuffixes) {
            if (w.length - suffix.length >= 4 && w.endsWith(suffix)) {
                w = w.removeSuffix(suffix)
                break
            }
        }
        if (w.length >= 5) {
            when (w.last()) {
                'ğ' -> w = w.dropLast(1) + 'k'
                'b' -> if (w.endsWith("kitab")) w = w.dropLast(1) + 'p'
                'c' -> if (w.endsWith("sonuc") || w.endsWith("direnc")) w = w.dropLast(1) + 'ç'
            }
        }
        return w
    }

    /**
     * Extracts structural mathematical, symbolic, and premise-architecture tokens
     * so two linear-evaluation problems match across publisher phrasings while a
     * domain/composition problem `(f o g)(x)` is recognized as structurally distinct.
     */
    internal fun extractMathStructureTokens(raw: String): Set<String> {
        val text = normalized(stripTrailingImportMarker(raw))
        val tokens = linkedSetOf<String>()
        if (Regex("""\([fghpq]\s*o\s*[fghpq]\)|\b(?:fog|gof)\b|bileşke""").containsMatchIn(text)) {
            tokens += "OP_COMPOSITION"
        }
        if (Regex("""[fghpq]\s*(?:\^\s*\{?\s*-1\s*\}?|⁻¹)|ters\s+fonksiyon""").containsMatchIn(text)) {
            tokens += "OP_INVERSE_FN"
        }
        if (Regex("""tanım\s+küme|görüntü\s+küme|değer\s+küme""").containsMatchIn(text)) {
            tokens += "CONCEPT_DOMAIN_RANGE"
        }
        if (Regex("""(?<![a-zçğıöşü])[fghpq]\s*\(\s*x\s*\)""").containsMatchIn(text)) {
            tokens += "FN_OF_X"
        }
        if (Regex("""(?<![a-zçğıöşü])[fghpq]\s*\(\s*[+-]?\d+""").containsMatchIn(text)) {
            tokens += "FN_AT_CONST"
        }
        if (Regex("""[+-]?\s*\d*\s*x\s*[+-]\s*\d+""").containsMatchIn(text)) {
            tokens += "EXPR_LINEAR_AX_B"
        }
        if (Regex("""x\s*(?:\^\s*\{?\s*2\s*\}?|²)""").containsMatchIn(text)) {
            tokens += "EXPR_QUADRATIC"
        }
        if (Regex("""x\s*(?:\^\s*\{?\s*[3-9]\s*\}?|[³⁴])""").containsMatchIn(text)) {
            tokens += "EXPR_HIGHER_POLY"
        }
        if (Regex("""[fghpq]\s*['′]\s*\(|\bd\s*/\s*dx\b|türev""").containsMatchIn(text)) {
            tokens += "CALC_DERIVATIVE"
        }
        if (Regex("""\blim\b|limit|süreklilik""").containsMatchIn(text)) {
            tokens += "CALC_LIMIT"
        }
        if (Regex("""∫|\\int\b|integral""").containsMatchIn(text)) {
            tokens += "CALC_INTEGRAL"
        }
        if (Regex("""\blog\b|\bln\b|logaritma""").containsMatchIn(text)) {
            tokens += "OP_LOG"
        }
        if (Regex("""\b(?:sin|cos|tan|cot|arcsin|arccos|arctan)\b""").containsMatchIn(text)) {
            tokens += "OP_TRIG"
        }
        if (Regex("""√|\\sqrt|karekök|köklü""").containsMatchIn(text)) {
            tokens += "OP_RADICAL"
        }
        if (Regex("""\|[^|]{1,24}\||mutlak\s+değer""").containsMatchIn(text)) {
            tokens += "OP_ABS"
        }
        if (Regex("""<=|>=|≤|≥|<|>|eşitsizlik""").containsMatchIn(text)) {
            tokens += "REL_INEQUALITY"
        } else if (text.contains('=')) {
            tokens += "REL_EQUATION"
        }
        if (Regex("""(?:^|\s)(?:i|ii|iii)[).,]\s|yalnız\s+i\b|i\s+ve\s+ii|hangileri\s+(?:kesinlikle\s+)?doğrudur""")
                .containsMatchIn(text)
        ) {
            tokens += "ARCH_ROMAN_PREMISES"
        }
        return tokens
    }

    internal fun weightedTurkishStemSimilarity(first: String, second: String): Double {
        fun stemWeights(raw: String): Map<String, Double> {
            val cleaned = normalized(stripTrailingImportMarker(raw))
                .replace(Regex("""\d+(?:[.,]\d+)?"""), " ")
            val map = linkedMapOf<String, Double>()
            for (match in Regex("""[a-zçğıöşü]{3,}""").findAll(cleaned)) {
                val stem = turkishStem(match.value)
                if (stem.length < 3) continue
                val weight = when {
                    highSignalDomainStems.any { stem.startsWith(it) } -> 2.6
                    stem in boilerplateStems || boilerplateStems.any { stem.startsWith(it) } -> 0.55
                    else -> 1.25
                }
                map[stem] = maxOf(map[stem] ?: 0.0, weight)
            }
            return map
        }

        val wA = stemWeights(first)
        val wB = stemWeights(second)
        if (wA.isEmpty() || wB.isEmpty()) return 0.0
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for ((k, v) in wA) {
            normA += v * v
            val other = wB[k]
            if (other != null) dot += v * other
        }
        for (v in wB.values) normB += v * v
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom <= 1e-9) 0.0 else (dot / denom).coerceIn(0.0, 1.0)
    }

    /**
     * Unified structural similarity score in `0.0..1.0` combining character-masked shape,
     * weighted Turkish morphological stems, and mathematical/premise architecture tokens.
     */
    internal fun structuralTwinScore(firstRaw: String, secondRaw: String): Double {
        val shapeA = questionShape(firstRaw)
        val shapeB = questionShape(secondRaw)
        if (shapeA.length < 30 || shapeB.length < 30) return 0.0

        val charSim = charShapeSimilarity(shapeA, shapeB)
        val stemSim = weightedTurkishStemSimilarity(firstRaw, secondRaw)
        val mathA = extractMathStructureTokens(firstRaw)
        val mathB = extractMathStructureTokens(secondRaw)

        // Exclusive architectural mismatch guard (e.g. composition/domain vs direct linear eval)
        val exclusiveArchTokens = setOf(
            "OP_COMPOSITION", "OP_INVERSE_FN", "CONCEPT_DOMAIN_RANGE",
            "CALC_DERIVATIVE", "CALC_LIMIT", "CALC_INTEGRAL", "OP_LOG", "OP_TRIG"
        )
        val archA = mathA.intersect(exclusiveArchTokens)
        val archB = mathB.intersect(exclusiveArchTokens)
        if (archA != archB && (archA.isNotEmpty() || archB.isNotEmpty())) {
            val overlap = archA.intersect(archB).size
            if (overlap == 0) return (charSim * 0.25 + stemSim * 0.20).coerceAtMost(0.35)
        }

        return if (mathA.isNotEmpty() || mathB.isNotEmpty()) {
            val unionSize = (mathA + mathB).size
            val mathJaccard = if (unionSize == 0) 0.0 else mathA.intersect(mathB).size.toDouble() / unionSize
            if (mathA.size >= 3 && mathB.size >= 3 && mathJaccard >= 0.75) {
                (0.64 * mathJaccard + 0.22 * stemSim + 0.14 * charSim).coerceIn(0.0, 1.0)
            } else {
                (0.42 * mathJaccard + 0.34 * stemSim + 0.24 * charSim).coerceIn(0.0, 1.0)
            }
        } else {
            (0.56 * stemSim + 0.44 * charSim).coerceIn(0.0, 1.0)
        }
    }

    private fun targetDifficultyWeight(sourceDifficulty: DifficultyLevel, mode: TwinDifficultyMode): Float {
        val base = sourceDifficulty.fourTier()
        return when (mode) {
            TwinDifficultyMode.WARMUP -> when (base) {
                DifficultyLevel.COK_ZOR -> DifficultyLevel.ZOR.weight
                DifficultyLevel.ZOR -> DifficultyLevel.ORTA.weight
                DifficultyLevel.ORTA, DifficultyLevel.OSYM -> DifficultyLevel.KOLAY.weight
                DifficultyLevel.KOLAY -> DifficultyLevel.KOLAY.weight
            }
            TwinDifficultyMode.EXACT -> base.weight
            TwinDifficultyMode.TRANSFER -> when (base) {
                DifficultyLevel.KOLAY -> DifficultyLevel.ORTA.weight
                DifficultyLevel.ORTA, DifficultyLevel.OSYM -> DifficultyLevel.ZOR.weight
                DifficultyLevel.ZOR, DifficultyLevel.COK_ZOR -> DifficultyLevel.COK_ZOR.weight
            }
        }
    }

    fun select(
        source: YksQuestion,
        subjectId: String,
        topicId: String,
        topicName: String,
        pool: List<CustomQuestionRecord>,
        excludedIds: Set<String> = emptySet(),
        previousUseCounts: Map<String, Int> = emptyMap(),
        isUsable: (CustomQuestionRecord) -> Boolean
    ): CustomQuestionRecord? = selectForMode(
        source = source,
        subjectId = subjectId,
        topicId = topicId,
        topicName = topicName,
        pool = pool,
        excludedIds = excludedIds,
        previousUseCounts = previousUseCounts,
        mode = TwinDifficultyMode.EXACT,
        allowResolvedCatalogOutcomeFallback = false,
        isUsable = isUsable
    )

    fun selectForMode(
        source: YksQuestion,
        subjectId: String,
        topicId: String,
        topicName: String,
        pool: List<CustomQuestionRecord>,
        excludedIds: Set<String> = emptySet(),
        previousUseCounts: Map<String, Int> = emptyMap(),
        mode: TwinDifficultyMode = TwinDifficultyMode.EXACT,
        allowResolvedCatalogOutcomeFallback: Boolean = false,
        isUsable: (CustomQuestionRecord) -> Boolean
    ): CustomQuestionRecord? {
        val originalId = source.sourceQuestionId.ifBlank {
            source.id.removePrefix("custom_")
        }
        val rawOriginalText = source.analyticsText.ifBlank {
            (source.stemTop + " " + source.stemBottom).trim()
        }
        val originalText = normalized(rawOriginalText)
        val originalImage = source.croppedImagePath
        val sourceBook = normalized(source.sourceBookTitle)
        val verifiedOutcome = normalized(source.learningOutcome)
        val verifiedOutcomeId = normalized(source.learningOutcomeId)
        val verifiedQuestionType = normalized(source.questionType)
        val sourceShape = questionShape(rawOriginalText)
        val originSubject = normalized(subjectId)
        val originTopicId = normalized(topicId)
        val originTopic = normalized(topicName.ifBlank { source.topicHeader })

        val hasOutcomeIdentity = if (allowResolvedCatalogOutcomeFallback) {
            verifiedOutcome.isNotBlank() || verifiedOutcomeId.isNotBlank()
        } else {
            verifiedOutcome.isNotBlank() && verifiedQuestionType.isNotBlank()
        }

        if (!source.answerKeyVerified || !hasOutcomeIdentity ||
            sourceShape.length < 36 || originSubject.isBlank() ||
            (originTopic.isBlank() && originTopicId.isBlank())
        ) {
            return null
        }

        val targetWeight = targetDifficultyWeight(source.difficulty, mode)
        val scoredCandidates = pool.asSequence().mapNotNull { candidate ->
            if (candidate.id.isBlank() || candidate.id == originalId || candidate.id in excludedIds) {
                return@mapNotNull null
            }
            if (!candidate.answerKeyVerified || candidate.correctOption.uppercase(Locale.ROOT) !in options) {
                return@mapNotNull null
            }
            if (normalized(candidate.subjectId) != originSubject) return@mapNotNull null
            val topicMatches = (originTopicId.isNotBlank() && normalized(candidate.topicId) == originTopicId) ||
                (originTopic.isNotBlank() && normalized(candidate.topicName) == originTopic)
            if (!topicMatches) return@mapNotNull null

            val candidateOutcome = normalized(candidate.learningOutcome)
            val candidateQuestionType = normalized(candidate.questionType)
            val strictOutcomeMatch = verifiedOutcome.isNotBlank() &&
                candidateOutcome == verifiedOutcome &&
                (verifiedQuestionType.isBlank() || candidateQuestionType == verifiedQuestionType)
            val catalogOutcomeMatch = allowResolvedCatalogOutcomeFallback &&
                verifiedOutcomeId.isNotBlank() &&
                normalized(candidate.resolvedLearningOutcome.id) == verifiedOutcomeId &&
                (verifiedQuestionType.isBlank() || candidateQuestionType.isBlank() ||
                    candidateQuestionType == verifiedQuestionType)
            if (!strictOutcomeMatch && !catalogOutcomeMatch) return@mapNotNull null

            val hasMedia = candidate.croppedImagePath.isNotBlank() || candidate.imageBase64.isNotBlank()
            if (!hasMedia) return@mapNotNull null
            if (originalImage.isNotBlank() && candidate.croppedImagePath == originalImage) return@mapNotNull null
            if (source.imageBase64.isNotBlank() && candidate.imageBase64 == source.imageBase64) return@mapNotNull null

            if (sourceBook.isNotBlank() &&
                sourceBook == normalized(candidate.sourceBookTitle) &&
                source.sourcePrintedQuestionNumber > 0 &&
                source.sourcePrintedQuestionNumber == candidate.questionNumberInBook
            ) return@mapNotNull null

            val candidateNormText = normalized(candidate.questionText)
            if (originalText.length >= 30 && originalText == candidateNormText) return@mapNotNull null

            val charShapeSim = charShapeSimilarity(sourceShape, questionShape(candidate.questionText))
            val structScore = structuralTwinScore(rawOriginalText, candidate.questionText)
            val passesArchitectureGate = charShapeSim >= 0.78 || structScore >= 0.66
            if (!passesArchitectureGate) return@mapNotNull null

            candidate to structScore
        }.toList()

        return scoredCandidates.sortedWith(
            compareBy<Pair<CustomQuestionRecord, Double>>(
                { previousUseCounts[it.first.id] ?: 0 },
                {
                    when (mode) {
                        TwinDifficultyMode.EXACT ->
                            if (it.first.difficultyLevel5 == source.difficulty.fourTier()) 0 else 1
                        TwinDifficultyMode.TRANSFER ->
                            if (it.first.isOsymType) 0 else 1
                        TwinDifficultyMode.WARMUP ->
                            if (it.first.difficultyLevel5.weight <= source.difficulty.fourTier().weight) 0 else 1
                    }
                },
                { abs(it.first.difficultyLevel5.weight - targetWeight) },
                { if (sourceBook.isNotBlank() && normalized(it.first.sourceBookTitle) != sourceBook) 0 else 1 },
                { -((it.second * 100).toInt()) },
                { it.first.id }
            )
        ).map { it.first }.firstOrNull(isUsable)
    }
}
