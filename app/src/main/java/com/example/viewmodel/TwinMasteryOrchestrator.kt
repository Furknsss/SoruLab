package com.example.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import com.example.data.CropQualityGate
import com.example.data.CustomQuestionRecord
import com.example.data.SoruLabCatalog
import com.example.data.YksQuestion
import com.example.util.StudioImageAndPdfEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Coordinates SoruLab's 4-pillar Hybrid Twin Question Engine across all TYT & AYT subjects:
 *  (a) Owner-hosted Qwen + SymPy verification bridge (`TwinRemoteService`) when configured,
 *  (b) Deterministic on-device parametric math/science templates (`TwinLocalTemplateEngine`,
 *      `TwinRightTriangleTemplate`, `TwinDoubleAngleTemplate`) when offline or exact-match eligible,
 *  (c) Multimodal Frontier Gemini 4 cascade + blind independent solver (`TwinQuestionGenerationEngine`),
 *  (d) Structural + Turkish-stem verified library matcher (`GroundedTwinQuestionMatcher`) as offline fallback.
 *
 * Also guarantees Khanmigo progressive hints (never spoiling the final answer), Photomath-style
 * wrong-option trap explanations, and clean 2-5 card step-by-step breakdowns on every verified twin.
 */
internal class TwinMasteryOrchestrator(
    private val aiEngine: TwinQuestionGenerationEngine = TwinQuestionGenerationEngine()
) {
    private val libraryUseCountsByQuestion = LinkedHashMap<String, MutableMap<String, Int>>()
    private val recentLibraryTwinsByQuestion = LinkedHashMap<String, MutableSet<String>>()

    suspend fun generate(
        question: YksQuestion,
        context: Context,
        variantIndex: Int = 0,
        mode: TwinDifficultyMode = TwinDifficultyMode.EXACT,
        libraryPool: List<CustomQuestionRecord> = emptyList()
    ): TwinQuestionModalData {
        val appContext = context.applicationContext
        val online = isNetworkAvailable(appContext)

        // (a) Self-hosted Qwen + SymPy endpoint when explicitly configured
        if (TwinRemoteService.configured) {
            if (online) {
                val remoteResult = TwinRemoteService.generate(question, appContext, variantIndex, mode)
                if (remoteResult.errorMessage == null) {
                    return enrichPedagogicalMetadata(remoteResult, question, mode)
                }
                if (!isConnectivityOrEndpointUnreachable(remoteResult.errorMessage)) {
                    return remoteResult
                }
            }
            tryLocalDeterministicEngines(question, variantIndex, mode)?.let { return it }
            tryVerifiedLibraryFallback(question, appContext, mode, libraryPool)?.let { return it }
            return TwinQuestionModalData(
                topicTitle = question.topicHeader,
                difficultyLabel = question.difficulty.label,
                twinMode = mode,
                errorMessage = "Çevrimdışı modda bu soru için yerel şablon veya doğrulanmış kitaplık ikizi bulunamadı."
            )
        }

        // (b) Instant deterministic on-device parametric engine for pure-text verified questions
        // in EXACT mode or whenever the device is offline.
        if (!online || mode == TwinDifficultyMode.EXACT) {
            tryLocalDeterministicEngines(question, variantIndex, mode)?.let { return it }
        }

        // If completely offline, skip cloud timeout and go straight to verified library twin fallback.
        if (!online) {
            tryVerifiedLibraryFallback(question, appContext, mode, libraryPool)?.let { return it }
            return TwinQuestionModalData(
                topicTitle = question.topicHeader,
                difficultyLabel = question.difficulty.label,
                twinMode = mode,
                errorMessage = "İnternet bağlantısı yok ve bu sorunun kazanım/çözüm kalıbıyla eşleşen yerel kitaplık ikizi bulunamadı."
            )
        }

        // (c) Multimodal Frontier Gemini 4 cascade + blind independent audit
        val aiResult = aiEngine.generate(question, appContext, variantIndex, mode)
        if (aiResult.errorMessage == null) {
            return enrichPedagogicalMetadata(aiResult, question, mode)
        }

        // (d) If cloud AI was unreachable or timed out (NOT when source answer key contradicted!),
        // fall back cleanly to deterministic templates or verified library twin!
        if (isConnectivityOrEndpointUnreachable(aiResult.errorMessage)) {
            tryLocalDeterministicEngines(question, variantIndex, mode)?.let { return it }
            tryVerifiedLibraryFallback(question, appContext, mode, libraryPool)?.let { return it }
        }

        return aiResult
    }

    internal fun tryLocalDeterministicEngines(
        question: YksQuestion,
        variantIndex: Int,
        mode: TwinDifficultyMode
    ): TwinQuestionModalData? {
        val raw = TwinLocalTemplateEngine.generate(question, variantIndex)
            ?: TwinRightTriangleTemplate.generate(question, variantIndex)
            ?: TwinDoubleAngleTemplate.generate(question, variantIndex)
            ?: return null
        return enrichPedagogicalMetadata(raw, question, mode)
    }

    private suspend fun tryVerifiedLibraryFallback(
        question: YksQuestion,
        context: Context,
        mode: TwinDifficultyMode,
        libraryPool: List<CustomQuestionRecord>
    ): TwinQuestionModalData? {
        if (libraryPool.isEmpty()) return null

        val (subjectId, topicId, topicName) = resolveSubjectAndTopic(question, libraryPool)
        if (subjectId.isBlank() || (topicId.isBlank() && topicName.isBlank())) return null

        val sourceKey = question.id.ifBlank { question.sourceQuestionId }
        val useCounts: Map<String, Int>
        val recentSet: Set<String>
        synchronized(libraryUseCountsByQuestion) {
            useCounts = libraryUseCountsByQuestion[sourceKey]?.toMap().orEmpty()
            recentSet = recentLibraryTwinsByQuestion[sourceKey]?.toSet().orEmpty()
        }

        val usableCheck: (CustomQuestionRecord) -> Boolean = { candidate ->
            CropQualityGate.isCleanQuestionCrop(candidate) && hasUsableLocalMedia(candidate)
        }

        val enrichedSource = enrichSourceMetadataFromPool(question, libraryPool)
        val matched = GroundedTwinQuestionMatcher.selectForMode(
            source = enrichedSource,
            subjectId = subjectId,
            topicId = topicId,
            topicName = topicName,
            pool = libraryPool,
            excludedIds = recentSet,
            previousUseCounts = useCounts,
            mode = mode,
            allowResolvedCatalogOutcomeFallback = true,
            isUsable = usableCheck
        ) ?: if (recentSet.isNotEmpty()) {
            // Once all fresh twins for this question have been shown, allow cycling cleanly.
            GroundedTwinQuestionMatcher.selectForMode(
                source = enrichedSource,
                subjectId = subjectId,
                topicId = topicId,
                topicName = topicName,
                pool = libraryPool,
                excludedIds = emptySet(),
                previousUseCounts = useCounts,
                mode = mode,
                allowResolvedCatalogOutcomeFallback = true,
                isUsable = usableCheck
            )
        } else null

        matched ?: return null

        val resolvedImagePath = matched.croppedImagePath.takeIf { it.isNotBlank() && File(it).isFile }.orEmpty()
        val resolvedBase64 = if (resolvedImagePath.isNotBlank()) {
            matched.imageBase64
        } else if (matched.imageBase64.isNotBlank()) {
            matched.imageBase64
        } else {
            renderPdfCropAsBase64(matched, context)
        }
        if (resolvedImagePath.isBlank() && resolvedBase64.isBlank()) return null

        synchronized(libraryUseCountsByQuestion) {
            val map = libraryUseCountsByQuestion.getOrPut(sourceKey) { mutableMapOf() }
            map[matched.id] = (map[matched.id] ?: 0) + 1
            val seen = recentLibraryTwinsByQuestion.getOrPut(sourceKey) { linkedSetOf() }
            seen.add(matched.id)
            if (seen.size > 8) seen.remove(seen.first())
            if (libraryUseCountsByQuestion.size > 120) {
                val oldest = libraryUseCountsByQuestion.keys.first()
                libraryUseCountsByQuestion.remove(oldest)
                recentLibraryTwinsByQuestion.remove(oldest)
            }
        }

        val correctOpt = matched.correctOption.trim().uppercase(Locale.ROOT)
        val provenance = buildString {
            append("Kitaplıktan doğrulanmış ikiz")
            if (matched.publisherTag.isNotBlank() && matched.publisherTag != "Kaynak Belirtilmedi") {
                append(" • ${matched.publisherTag}")
            }
            val bookLabel = matched.sourceBookTitle.ifBlank { matched.bookOrTestName }
            if (bookLabel.isNotBlank()) {
                append(" ($bookLabel)")
            }
        }
        val rawExplanation = matched.cleanSolutionSummary.ifBlank {
            "Yayınevi cevap anahtarına göre doğrulanmış doğru seçenek $correctOpt şıkkıdır. " +
                "Kaynak soruyla aynı alt kazanımı (${matched.resolvedLearningOutcome.name.ifBlank { matched.learningOutcome.ifBlank { matched.topicName } }}) ölçer."
        }
        val rawTwin = TwinQuestionModalData(
            topicTitle = matched.topicName.ifBlank { question.topicHeader },
            difficultyLabel = matched.effectiveDifficultyLabel.ifBlank { question.difficulty.label },
            questionStem = matched.questionText.ifBlank { "${matched.topicName} • Doğrulanmış Kitaplık İkizi" },
            options = mapOf("A" to "A", "B" to "B", "C" to "C", "D" to "D", "E" to "E"),
            correctOption = correctOpt,
            solutionExplanation = rawExplanation,
            croppedImagePath = resolvedImagePath,
            imageBase64 = resolvedBase64,
            sourceQuestionId = matched.id,
            sourceDescription = provenance,
            subSkillBadge = matched.resolvedLearningOutcome.name.ifBlank { matched.learningOutcome }.take(72),
            twinMode = mode,
            transformationSummary = "${mode.label}: Kitaplığınızdaki aynı kazanım ve soru kalıbına sahip doğrulanmış kaynak soru eşleştirildi."
        )
        return enrichPedagogicalMetadata(rawTwin, enrichedSource, mode)
    }

    private fun hasUsableLocalMedia(record: CustomQuestionRecord): Boolean {
        if (record.croppedImagePath.isNotBlank() && File(record.croppedImagePath).isFile) return true
        if (record.imageBase64.length > 100) return true
        if (record.pdfFilePath.isNotBlank() && record.pageIndex >= 0 && File(record.pdfFilePath).isFile) return true
        return false
    }

    private suspend fun renderPdfCropAsBase64(record: CustomQuestionRecord, context: Context): String =
        withContext(Dispatchers.IO) {
            val bmp = StudioImageAndPdfEngine.loadGuaranteedQuestionBitmap(
                context = context,
                questionId = record.id,
                imagePath = record.croppedImagePath,
                imageBase64 = record.imageBase64,
                pdfFilePath = record.pdfFilePath,
                pageIndex = record.pageIndex,
                normLeft = record.normLeft,
                normTop = record.normTop,
                normRight = record.normRight,
                normBottom = record.normBottom
            ) ?: return@withContext ""
            try {
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            } finally {
                bmp.recycle()
            }
        }

    private fun enrichSourceMetadataFromPool(
        question: YksQuestion,
        pool: List<CustomQuestionRecord>
    ): YksQuestion {
        val rawId = question.sourceQuestionId.ifBlank { question.id.removePrefix("custom_") }
        val sourceRecord = pool.firstOrNull { it.id == rawId } ?: return question
        return question.copy(
            learningOutcome = question.learningOutcome.ifBlank { sourceRecord.learningOutcome },
            learningOutcomeId = question.learningOutcomeId.ifBlank { sourceRecord.resolvedLearningOutcome.id },
            learningOutcomeName = question.learningOutcomeName.ifBlank { sourceRecord.resolvedLearningOutcome.name },
            questionType = question.questionType.ifBlank { sourceRecord.questionType },
            analyticsText = question.analyticsText.ifBlank { sourceRecord.questionText }
        )
    }

    private fun resolveSubjectAndTopic(
        question: YksQuestion,
        pool: List<CustomQuestionRecord>
    ): Triple<String, String, String> {
        val rawId = question.sourceQuestionId.ifBlank { question.id.removePrefix("custom_") }
        pool.firstOrNull { it.id == rawId }?.let { rec ->
            if (rec.subjectId.isNotBlank()) {
                return Triple(rec.subjectId, rec.topicId, rec.topicName.ifBlank { question.topicHeader })
            }
        }
        val fastTopic = SoruLabCatalog.resolveTopicFast("", question.topicHeader)
        if (fastTopic != null) {
            return Triple(fastTopic.subjectId, fastTopic.id, fastTopic.name)
        }
        for (examHint in listOf("AYT", "TYT")) {
            val matched = SoruLabCatalog.matchBestTopic(
                examTypeHint = if (question.subject.contains("TYT", ignoreCase = true)) "TYT"
                else if (question.subject.contains("AYT", ignoreCase = true)) "AYT"
                else examHint,
                subjectNameHint = question.subject,
                topicOrQuestionText = "${question.topicHeader} ${question.analyticsText.take(240)}",
                fallbackTopicName = question.topicHeader
            )
            if (matched != null) {
                return Triple(matched.first.id, matched.second.id, matched.second.name)
            }
        }
        val byHeader = SoruLabCatalog.allTopicsFlat.firstOrNull {
            it.name.equals(question.topicHeader.trim(), ignoreCase = true)
        }
        return if (byHeader != null) {
            Triple(byHeader.subjectId, byHeader.id, byHeader.name)
        } else {
            Triple("", "", question.topicHeader)
        }
    }

    private fun isConnectivityOrEndpointUnreachable(errorMessage: String?): Boolean {
        if (errorMessage.isNullOrBlank()) return false
        val lower = errorMessage.lowercase(Locale.forLanguageTag("tr-TR"))
        return lower.contains("ulaşılamadı") ||
            lower.contains("zaman aşımı") ||
            lower.contains("bağlantı") ||
            lower.contains("network") ||
            lower.contains("offline") ||
            lower.contains("timeout")
    }

    @SuppressLint("MissingPermission")
    private fun isNetworkAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching true
        val activeNetwork = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    companion object {
        private val optionLetters = listOf("A", "B", "C", "D", "E")

        /**
         * Ensures every verified twin (whether from Gemini 4, Qwen+SymPy, local deterministic
         * templates, or the verified library matcher) carries complete, non-spoiling Khanmigo
         * hints, Photomath wrong-option trap diagnostics, and clean 2-5 step cards.
         */
        internal fun enrichPedagogicalMetadata(
            twin: TwinQuestionModalData,
            source: YksQuestion,
            mode: TwinDifficultyMode,
            fallbackSubSkill: String = ""
        ): TwinQuestionModalData {
            if (twin.errorMessage != null) return twin.copy(twinMode = mode)

            val resolvedBadge = twin.subSkillBadge.trim()
                .ifBlank { fallbackSubSkill.trim() }
                .ifBlank { source.learningOutcomeName.trim() }
                .ifBlank { source.learningOutcome.trim() }
                .ifBlank { source.questionType.trim() }
                .ifBlank { twin.topicTitle.ifBlank { source.topicHeader }.trim() }
                .take(72)

            val correctOpt = twin.correctOption.trim().uppercase(Locale.ROOT)
            val correctVal = twin.options[correctOpt].orEmpty().trim()

            val resolvedSteps = buildCleanStepCards(twin.stepByStepCards, twin.solutionExplanation)
            val resolvedHint = sanitizeSpoilerFreeHint(
                rawHint = twin.hintText,
                correctOption = correctOpt,
                correctValue = correctVal
            ).ifBlank {
                synthesizeSpoilerFreeFirstStepHint(
                    stem = twin.questionStem,
                    subSkill = resolvedBadge,
                    mode = mode
                )
            }
            val resolvedDistractors = buildCompleteDistractorReasons(
                existing = twin.distractorReasons,
                options = twin.options,
                correctOption = correctOpt,
                hasPrintedImageOptions = twin.croppedImagePath.isNotBlank() || twin.imageBase64.isNotBlank()
            )
            val resolvedTransformation = twin.transformationSummary.trim().ifBlank {
                when {
                    twin.sourceDescription.contains("Cihazda", ignoreCase = true) ->
                        "${mode.label}: Kaynak sorunun matematiksel şablonu korunarak yeni tam/rasyonel parametrelerle cihazda hesaplandı."
                    twin.sourceDescription.contains("Kitaplıktan", ignoreCase = true) ->
                        "${mode.label}: Kitaplığınızdaki aynı alt kazanım ve çözüm mimarisine sahip doğrulanmış soru seçildi."
                    else ->
                        "${mode.label}: Kaynak sorunun çözüm adımları korunarak özgün verilerle yeniden kurgulandı."
                }
            }

            return twin.copy(
                twinMode = mode,
                subSkillBadge = resolvedBadge,
                hintText = resolvedHint,
                distractorReasons = resolvedDistractors,
                stepByStepCards = resolvedSteps,
                transformationSummary = resolvedTransformation
            )
        }

        internal fun sanitizeSpoilerFreeHint(
            rawHint: String,
            correctOption: String,
            correctValue: String
        ): String {
            val trimmed = rawHint.trim()
            if (trimmed.length < 12) return ""
            val lower = trimmed.lowercase(Locale.forLanguageTag("tr-TR"))
            val optLower = correctOption.lowercase(Locale.ROOT)
            if (lower.contains("doğru cevap") ||
                lower.contains("doğru yanıt") ||
                lower.contains("cevap $optLower ") ||
                lower.contains("cevap $optLower.") ||
                lower.contains("$optLower şıkkı") ||
                lower.contains("$optLower seçeneği")
            ) {
                return ""
            }
            if (correctValue.isNotBlank() && correctValue !in optionLetters) {
                val escapedVal = Regex.escape(correctValue.lowercase(Locale.forLanguageTag("tr-TR")))
                if (Regex("""(?:=|sonuç|sonuc|cevap|bulunur|eder)\s*$escapedVal(?![0-9a-zçğıöşü])""")
                        .containsMatchIn(lower)
                ) {
                    return ""
                }
            }
            return trimmed.take(320)
        }

        private fun synthesizeSpoilerFreeFirstStepHint(
            stem: String,
            subSkill: String,
            mode: TwinDifficultyMode
        ): String {
            val lowerStem = stem.lowercase(Locale.forLanguageTag("tr-TR"))
            return when {
                lowerStem.contains("dik üçgen") || lowerStem.contains("90°") ->
                    "İlk Adım İpucu: 90°'lik dik açının karşısındaki kenarın hipotenüs olduğunu belirle ve Pisagor bağıntısında (a² + b² = c²) verilen dik kenarların karelerini alarak başla."
                lowerStem.contains("cos2") || lowerStem.contains("sin2") || lowerStem.contains("iki kat açı") ->
                    "İlk Adım İpucu: Verilen dar açı oranını yarım/iki kat açı özdeşliğinde (cos2θ = 1 - 2·sin²θ) yerine yazıp kesrin karesini hesaplayarak başla."
                Regex("""[fghpq]\s*\(\s*x\s*\)\s*=""").containsMatchIn(lowerStem) ->
                    "İlk Adım İpucu: Fonksiyon kuralında x gördüğün her yere parantez içinde sorulan sayıyı parantezli biçimde yaz; önce üs/çarpma, ardından toplama-çıkarma işlemini uygula."
                lowerStem.contains("kökler toplamı") || lowerStem.contains("kökler çarpımı") || lowerStem.contains("x_1") || lowerStem.contains("x₁") ->
                    "İlk Adım İpucu: Denklemin a, b ve c katsayılarını işaretleriyle birlikte yaz; ardından kök-katsayı bağıntılarını (x₁ + x₂ = -b/a, x₁·x₂ = c/a) uygula."
                lowerStem.contains("türev") || lowerStem.contains("f'(") || lowerStem.contains("teğet") ->
                    "İlk Adım İpucu: Önce fonksiyonun türev alma kuralını terim terim uygula, ardından sorulan apsis değerini türev ifadesinde yerine koy."
                lowerStem.contains("log") ->
                    "İlk Adım İpucu: Logaritmanın taban ve iç koşullarını kontrol ettikten sonra ifadeyi üslü biçime veya aynı tabanda toplam/fark kuralına dönüştür."
                mode == TwinDifficultyMode.WARMUP ->
                    "İlk Adım İpucu: Soru kökünde verilen büyüklükleri kenara not et ve '$subSkill' kuralındaki temel bağıntıyı tek adımda kurarak başla."
                mode == TwinDifficultyMode.TRANSFER ->
                    "İlk Adım İpucu: ÖSYM tarzı öncülleri/koşulları tek tek matematiksel veya bilimsel ifadeye çevir; '$subSkill' ilkesiyle çelişen seçenekleri eleyerek ilerle."
                else ->
                    "İlk Adım İpucu: Soru kökündeki verilenler ile istenen nicelik arasındaki '$subSkill' bağıntısını yazıp sınır ve işaret koşullarını kontrol ederek başla."
            }
        }

        internal fun buildCleanStepCards(
            existingCards: List<String>,
            explanation: String
        ): List<String> {
            val cleanedExisting = existingCards
                .map { step ->
                    step.trim()
                        .replace(Regex("""^(?:Adım\s*\d+|\d+\.\s*Adım|\d+\s*[.):\-])\s*[:\-]?\s*""", RegexOption.IGNORE_CASE), "")
                        .trim()
                }
                .filter { it.length >= 6 }
            if (cleanedExisting.size in 2..5) return cleanedExisting
            if (cleanedExisting.size > 5) return cleanedExisting.take(5)

            val raw = explanation.trim()
            if (raw.isBlank()) return emptyList()

            val numberedParts = raw.split(Regex("""(?m)(?=^\s*(?:\d+\.\s*Adım|Adım\s*\d+|\d+\s*[.):])\s*)"""))
                .map { part ->
                    part.replace(Regex("""^\s*(?:\d+\.\s*Adım|Adım\s*\d+|\d+\s*[.):])\s*[:\-]?\s*""", RegexOption.IGNORE_CASE), "")
                        .trim()
                }
                .filter { it.length >= 6 }
            if (numberedParts.size >= 2) return numberedParts.take(5)

            val sentences = raw.split(Regex("""(?<=[.!?])\s+"""))
                .map { it.trim() }
                .filter { it.isNotBlank() }
            return when {
                sentences.size in 2..5 -> sentences
                sentences.size > 5 -> {
                    val groupSize = ((sentences.size + 3) / 4).coerceAtLeast(1)
                    sentences.chunked(groupSize).take(5).map { it.joinToString(" ") }
                }
                else -> {
                    val clauseParts = raw.split(Regex("""\s*[;•]\s*"""))
                        .map { it.trim() }
                        .filter { it.length >= 6 }
                    if (clauseParts.size >= 2) clauseParts.take(5)
                    else listOf(
                        "Verilen değerler kazanım bağıntısında yerine yazılır.",
                        raw
                    )
                }
            }
        }

        private fun buildCompleteDistractorReasons(
            existing: Map<String, String>,
            options: Map<String, String>,
            correctOption: String,
            hasPrintedImageOptions: Boolean
        ): Map<String, String> {
            val correctInt = options[correctOption]?.trim()?.toIntOrNull()
            val result = linkedMapOf<String, String>()
            for (opt in optionLetters) {
                if (opt == correctOption) continue
                val provided = existing[opt]?.trim().orEmpty()
                if (provided.isNotBlank()) {
                    result[opt] = provided
                    continue
                }
                if (hasPrintedImageOptions) {
                    result[opt] = "Çeldirici analiz: $opt seçeneği soru kökündeki tüm öncül/sınır koşullarını sağlamaz; doğru yanıt olan $correctOption seçeneğindeki işlem adımlarıyla karşılaştır."
                    continue
                }
                val optVal = options[opt]?.trim().orEmpty()
                val wrongInt = optVal.toIntOrNull()
                result[opt] = when {
                    correctInt != null && wrongInt != null && correctInt != 0 && wrongInt == -correctInt ->
                        "İşaret tuzağı ($optVal): İşlem adımlarında pozitif/negatif işaret dönüşümü ters alındığında bu değere ulaşılır."
                    correctInt != null && wrongInt != null && abs(wrongInt - correctInt) in 1..2 ->
                        "Aritmetik kayma ($optVal): Son toplama/çıkarma basamağında ${abs(wrongInt - correctInt)} birimlik işlem hatası yapıldığında bulunan çeldiricidir."
                    optVal.isNotBlank() ->
                        "Çeldirici tuzak ($optVal): Ara işlemde işlem önceliği, katsayı veya koşul kontrolü atlandığında ulaşılan seçenektir."
                    else ->
                        "Bu seçenek soru kökündeki koşulları sağlamayan çeldirici şıktır."
                }
            }
            return result
        }
    }
}
