package com.example.viewmodel

import com.example.data.QuestionVisualType
import com.example.data.YksQuestion
import java.util.Locale
import java.util.Random
import kotlin.math.abs

/**
 * Deterministic, zero-network parametric twin catalog for high-frequency YKS archetypes.
 *
 * Safety invariants (matching TwinLocalTemplateEngine):
 * 1. Never touches questions with cropped images, inline base64 images, PDF crops, or non-NONE visualType.
 * 2. Requires `answerKeyVerified == true`, 5 options (A-E), and independently verifies that the
 *    parsed mathematical formula produces the exact source `correctOption` uniquely among the 5 options.
 * 3. Uses anchored `matchEntire` regexes so questions with extra clauses or unknown constraints
 *    safely return `null` and fall through to the multimodal AI + blind-audit pipeline.
 */
internal object TwinParametricCatalogEngine {
    private val labels = listOf("A", "B", "C", "D", "E")

    fun tryGenerate(question: YksQuestion, variantIndex: Int = 0): TwinQuestionModalData? {
        if (!isEligibleTextSource(question)) return null
        val normalizedStem = (question.stemTop + " " + question.stemBottom)
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (normalizedStem.length !in 18..420) return null

        return tryQuadraticVieta(question, normalizedStem, variantIndex)
            ?: tryArithmeticSequence(question, normalizedStem, variantIndex)
            ?: tryGeometricSequence(question, normalizedStem, variantIndex)
            ?: tryPolynomialRemainder(question, normalizedStem, variantIndex)
            ?: tryDerivativeAtPoint(question, normalizedStem, variantIndex)
            ?: tryLogarithmEquation(question, normalizedStem, variantIndex)
            ?: tryExponentialEquation(question, normalizedStem, variantIndex)
            ?: tryPhysicsKinematics(question, normalizedStem, variantIndex)
            ?: tryPhysicsNewtonSecondLaw(question, normalizedStem, variantIndex)
            ?: tryChemistryMolarityOrMole(question, normalizedStem, variantIndex)
            ?: tryChemistryPhCalculation(question, normalizedStem, variantIndex)
    }

    private fun isEligibleTextSource(question: YksQuestion): Boolean {
        if (question.croppedImagePath.isNotBlank() ||
            question.imageBase64.isNotBlank() ||
            question.pdfFilePath.isNotBlank()
        ) return false
        if (!question.answerKeyVerified || question.visualType != QuestionVisualType.NONE) return false
        if (question.bulletsOrSteps.isNotEmpty()) return false
        val choice = question.correctOption.trim().uppercase(Locale.ROOT)
        return choice in labels && question.options.size == 5
    }

    private fun verifyUniqueIntSourceAnswer(question: YksQuestion, expected: Int): Boolean {
        val choice = question.correctOption.trim().uppercase(Locale.ROOT)
        val chosenVal = question.options[choice]?.trim()?.toIntOrNull() ?: return false
        if (chosenVal != expected) return false
        return question.options.values.count { it.trim().toIntOrNull() == expected } == 1
    }

    private fun parseLeadingCoeff(raw: String, defaultIfBlank: Int = 1): Int? {
        val cleaned = raw.replace(" ", "")
        return when (cleaned) {
            "", "+" -> defaultIfBlank
            "-" -> -defaultIfBlank
            else -> cleaned.toIntOrNull()
        }
    }

    private fun parseSignedInt(raw: String): Int? =
        raw.replace(" ", "").toIntOrNull()

    private fun intPow(base: Int, exp: Int): Int {
        if (exp < 0) return 0
        var acc = 1
        repeat(exp) { acc *= base }
        return acc
    }

    private fun subscriptToInt(sub: String): Int? = when (sub.trim()) {
        "₁" -> 1
        "₂" -> 2
        "₃" -> 3
        "₄" -> 4
        "₅" -> 5
        "₆" -> 6
        "₇" -> 7
        "₈" -> 8
        "₉" -> 9
        else -> sub.trim().removePrefix("_").toIntOrNull()
    }

    private fun formatPolyTerm(coeff: Int, power: Int, isFirst: Boolean): String {
        if (coeff == 0) return ""
        val absC = abs(coeff)
        val signPrefix = when {
            isFirst -> if (coeff < 0) "-" else ""
            coeff < 0 -> " - "
            else -> " + "
        }
        val coeffPart = when {
            power == 0 -> absC.toString()
            absC == 1 -> ""
            else -> absC.toString()
        }
        val varPart = when (power) {
            0 -> ""
            1 -> "x"
            else -> "x^$power"
        }
        return signPrefix + coeffPart + varPart
    }

    private fun formatPolynomial(c3: Int, c2: Int, c1: Int, c0: Int): String {
        val terms = mutableListOf<String>()
        listOf(c3 to 3, c2 to 2, c1 to 1, c0 to 0).forEach { (c, p) ->
            if (c != 0) {
                terms += formatPolyTerm(c, p, isFirst = terms.isEmpty())
            }
        }
        return if (terms.isEmpty()) "0" else terms.joinToString("")
    }

    private data class BuiltChoicePack(
        val options: Map<String, String>,
        val correctLetter: String,
        val distractorReasons: Map<String, String>
    )

    private fun buildIntChoicePack(
        correctValue: Int,
        traps: List<Pair<Int, String>>,
        random: Random,
        minAllowed: Int = -10_000,
        maxAllowed: Int = 10_000,
        fallbackOffsets: List<Int> = listOf(-5, -3, -2, -1, 1, 2, 3, 5, 7, -7)
    ): BuiltChoicePack? {
        if (correctValue !in minAllowed..maxAllowed) return null
        val uniqueTraps = LinkedHashMap<Int, String>()
        for ((candidate, reason) in traps) {
            if (candidate != correctValue &&
                candidate in minAllowed..maxAllowed &&
                !uniqueTraps.containsKey(candidate)
            ) {
                uniqueTraps[candidate] = reason
            }
        }
        for (offset in fallbackOffsets) {
            if (uniqueTraps.size >= 6) break
            val candidate = correctValue + offset
            if (candidate != correctValue &&
                candidate in minAllowed..maxAllowed &&
                !uniqueTraps.containsKey(candidate)
            ) {
                uniqueTraps[candidate] =
                    "Ara işlem veya işaret kontrolü adımında ${abs(offset)} birimlik hesaplama hatası yapılmış."
            }
        }
        val pickedDistractors = uniqueTraps.entries
            .toList()
            .shuffled(kotlin.random.Random(random.nextLong()))
            .take(4)
        if (pickedDistractors.size != 4) return null

        val correctIndex = random.nextInt(5)
        val orderedEntries = mutableListOf<Pair<Int, String?>>()
        pickedDistractors.forEach { orderedEntries += it.key to it.value }
        orderedEntries.add(correctIndex, correctValue to null)

        val options = labels.mapIndexed { idx, key ->
            key to orderedEntries[idx].first.toString()
        }.toMap()
        if (options.values.distinct().size != 5) return null

        val reasons = LinkedHashMap<String, String>()
        labels.forEachIndexed { idx, key ->
            val reason = orderedEntries[idx].second
            if (reason != null) reasons[key] = reason
        }
        return BuiltChoicePack(
            options = options,
            correctLetter = labels[correctIndex],
            distractorReasons = reasons
        )
    }

    private fun seededRandom(question: YksQuestion, salt: Long, variantIndex: Int): Random =
        Random(
            question.id.hashCode().toLong() xor
                (salt shl 13) xor
                (variantIndex.toLong() * 0x9E3779B9L)
        )

    // =========================================================================
    // 1. QUADRATIC ROOTS & VIETA (x^2 + bx + c = 0 -> x_1 + x_2 or x_1 * x_2)
    // =========================================================================
    private val quadraticVietaPattern = Regex(
        """^\s*([+-]?\d{0,2})x(?:\^2|²)\s*([+-]\s*\d{1,3})x\s*([+-]\s*\d{1,3})\s*=\s*0\s+denkleminin\s+kökleri\s+x(?:_1|₁)\s+ve\s+x(?:_2|₂)(?:'dir\.?|dir\.?|\s+olduğuna\s+göre)\s*(?:Buna\s+göre[,:]?\s*)?(x(?:_1|₁)\s*\+\s*x(?:_2|₂)|x(?:_1|₁)\s*[·*⋅]\s*x(?:_2|₂))(?:\s+(?:toplamı|çarpımı|değeri))?\s+kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val rootPairsPool = listOf(
        2 to 5,
        -3 to 7,
        3 to 6,
        -4 to 9,
        4 to 7,
        -2 to 8,
        5 to 8,
        -5 to 2,
        -6 to 4,
        6 to -1
    )

    private fun tryQuadraticVieta(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = quadraticVietaPattern.matchEntire(stem) ?: return null
        val oldA = parseLeadingCoeff(m.groupValues[1], 1) ?: return null
        val oldB = parseSignedInt(m.groupValues[2]) ?: return null
        val oldC = parseSignedInt(m.groupValues[3]) ?: return null
        if (oldA == 0 || oldB * oldB - 4 * oldA * oldC < 0) return null
        val expr = m.groupValues[4].replace(" ", "")
        val isSum = expr.contains("+")
        val oldAns = if (isSum) {
            if ((-oldB) % oldA != 0) return null
            -oldB / oldA
        } else {
            if (oldC % oldA != 0) return null
            oldC / oldA
        }
        if (!verifyUniqueIntSourceAnswer(question, oldAns)) return null

        val newA = if (abs(oldA) > 1) 2 else 1
        val candidates = rootPairsPool.filter { (r1, r2) ->
            val candB = -newA * (r1 + r2)
            val candC = newA * r1 * r2
            !(newA == oldA && candB == oldB && candC == oldC) &&
                (if (isSum) r1 + r2 != oldAns else r1 * r2 != oldAns)
        }
        if (candidates.isEmpty()) return null
        val (r1, r2) = candidates[Math.floorMod(question.id.hashCode() + variantIndex, candidates.size)]
        val newB = -newA * (r1 + r2)
        val newC = newA * r1 * r2
        val sumVal = r1 + r2
        val prodVal = r1 * r2
        val answer = if (isSum) sumVal else prodVal

        val random = seededRandom(question, oldAns.toLong() + 101L, variantIndex)
        val traps = if (isSum) {
            listOf(
                -sumVal to "Vieta kökler toplamı formülünde (-b/a) eksi işareti unutularak b/a alınmış.",
                prodVal to "Kökler toplamı (-b/a) yerine kökler çarpımı (c/a) hesaplanmış.",
                -prodVal to "Kökler toplamı yerine sabit terimin ters işaretlisi (-c/a) alınmış.",
                newB to "Başkatsayıya bölme veya işaret değiştirme adımı atlanarak doğrudan x'in katsayısı alınmış."
            )
        } else {
            listOf(
                -prodVal to "Vieta kökler çarpımı (c/a) formülünde işaret hatası yapılarak -c/a alınmış.",
                sumVal to "Kökler çarpımı (c/a) yerine kökler toplamı (-b/a) hesaplanmış.",
                -sumVal to "Sabit terim c yerine x'in katsayısı b kullanılmış.",
                newC + newA to "Sabit terim başkatsayıya bölünmek yerine toplanmış."
            )
        }
        val pack = buildIntChoicePack(answer, traps, random) ?: return null
        val polyText = formatPolynomial(0, newA, newB, newC)
        val targetExpr = if (isSum) "x_1 + x_2" else "x_1 · x_2"
        val newStem = "$polyText = 0 denkleminin kökleri x_1 ve x_2 olduğuna göre $targetExpr değeri kaçtır?"
        val formulaText = if (isSum) "x_1 + x_2 = -b/a" else "x_1 · x_2 = c/a"
        val calcDetail = if (isSum) "-($newB)/$newA = $answer" else "$newC/$newA = $answer"
        val explanation = "İkinci dereceden ax^2 + bx + c = 0 denkleminde a = $newA, b = $newB ve c = $newC'dir. " +
            "Vieta bağıntısından $formulaText = $calcDetail bulunur."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "2. Dereceden Denklemler" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • Vieta kök-katsayı bağıntısı ve diskriminant doğrulandı",
            subSkillBadge = if (isSum) "2. Derece Denklem • Kökler Toplamı" else "2. Derece Denklem • Kökler Çarpımı",
            hintText = "Kökleri tek tek bulmana gerek yok! ax^2 + bx + c = 0 denkleminde $formulaText bağıntısını doğrudan uygula.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Katsayıları belirle: $polyText = 0 denkleminde a = $newA, b = $newB ve c = $newC'dir.",
                "Vieta formülünü yaz: İstenen ifade için $formulaText bağıntısı kullanılır.",
                "Değerleri yerine koy: $targetExpr = $calcDetail olarak bulunur."
            ),
            transformationSummary = "Denklem katsayıları gerçek köklü ($r1, $r2) sistemine göre $polyText = 0 biçiminde yenilendi."
        )
    }

    // =========================================================================
    // 2A. ARITHMETIC SEQUENCES (a_n or S_n)
    // =========================================================================
    private val arithmeticSeqPattern = Regex(
        """^\s*(?:Bir\s+)?\(?a(?:_n|ₙ)\)?\s+(?:bir\s+)?aritmetik\s+dizisinde\s+a(_\d{1,2}|[₁₂₃₄₅₆₇₈₉])\s*=\s*(-?\d{1,3})\s+ve\s+(?:ortak\s+fark\s+)?d\s*=\s*(-?\d{1,2})\s+olduğuna\s+göre[,:]?\s*(?:dizinin\s+)?(a(?:_\d{1,2}|[₁₂₃₄₅₆₇₈₉])|ilk\s+\d{1,2}\s+teriminin\s+toplamı|ilk\s+\d{1,2}\s+terimin\s+toplamı)\s*(?:değeri\s+)?kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val arithmeticTuples = listOf(
        Triple(3, 4, 8),
        Triple(5, 3, 10),
        Triple(7, -2, 9),
        Triple(4, 5, 7),
        Triple(2, 6, 9),
        Triple(10, 3, 8),
        Triple(6, 4, 11),
        Triple(8, -3, 10)
    )

    private fun tryArithmeticSequence(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = arithmeticSeqPattern.matchEntire(stem) ?: return null
        val pIndex = subscriptToInt(m.groupValues[1]) ?: return null
        val valP = m.groupValues[2].toIntOrNull() ?: return null
        val oldD = m.groupValues[3].toIntOrNull() ?: return null
        if (pIndex !in 1..20 || oldD == 0) return null
        val a1Old = valP - (pIndex - 1) * oldD
        val queryRaw = m.groupValues[4].trim()
        val isSum = queryRaw.lowercase(Locale.ROOT).startsWith("ilk")
        val targetIndex = if (isSum) {
            Regex("""\d{1,2}""").find(queryRaw)?.value?.toIntOrNull() ?: return null
        } else {
            subscriptToInt(queryRaw.substring(1)) ?: return null
        }
        if (targetIndex !in 2..30) return null
        val oldAns = if (isSum) {
            val numer = targetIndex * (2 * a1Old + (targetIndex - 1) * oldD)
            if (numer % 2 != 0) return null
            numer / 2
        } else {
            a1Old + (targetIndex - 1) * oldD
        }
        if (!verifyUniqueIntSourceAnswer(question, oldAns)) return null

        val pool = arithmeticTuples.filterNot { (candA1, candD, candN) ->
            candA1 == a1Old && candD == oldD && candN == targetIndex
        }
        val chosen = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
        val newA1 = chosen.first
        val newD = if (isSum && chosen.second < 0) abs(chosen.second) else chosen.second
        val newN = if (isSum) (chosen.third.coerceAtLeast(6)).let {
            if ((it * (2 * newA1 + (it - 1) * newD)) % 2 != 0) it + 1 else it
        } else chosen.third
        val givenP = if (pIndex == 1) 1 else 2
        val givenVal = newA1 + (givenP - 1) * newD

        val answer = if (isSum) {
            newN * (2 * newA1 + (newN - 1) * newD) / 2
        } else {
            newA1 + (newN - 1) * newD
        }
        val random = seededRandom(question, oldAns.toLong() + 202L, variantIndex)
        val traps = if (isSum) {
            listOf(
                newN * (newA1 + (newN - 1) * newD) to "İlk n terim toplamı S_n = (n/2)·(2a_1 + (n-1)d) formülünde 2'ye bölme ve 2a_1 katsayısı karıştırılmış.",
                newN * (2 * newA1 + newN * newD) / 2 to "Toplam formülünde (n-1)·d yerine n·d kullanılmış.",
                newA1 + (newN - 1) * newD to "İlk $newN terimin toplamı yerine yalnızca $newN. terim (a_$newN) hesaplanmış.",
                answer - newA1 to "Toplama ilk terim a_1 eksik eklenmiş."
            )
        } else {
            listOf(
                newA1 + newN * newD to "Genel terim a_n = a_1 + (n-1)d formülünde (n-1) yerine n kullanılarak bir ortak fark fazla eklenmiş.",
                newA1 + (newN - 2) * newD to "Ortak fark katsayısı 1 eksik alınmış.",
                newA1 - (newN - 1) * newD to "Ortak farkın işareti ters alınarak işlem yapılmış.",
                givenVal * newN to "Aritmetik artış yerine çarpma işlemi uygulanmış."
            )
        }
        val pack = buildIntChoicePack(answer, traps, random) ?: return null
        val targetPhrase = if (isSum) "ilk $newN teriminin toplamı" else "a_$newN"
        val newStem = "(a_n) bir aritmetik dizisinde a_$givenP = $givenVal ve ortak fark d = $newD olduğuna göre $targetPhrase kaçtır?"
        val explanation = if (isSum) {
            "a_1 = $newA1 ve d = $newD için ilk $newN terim toplamı: S_$newN = ($newN/2) · [2·($newA1) + (${newN - 1})·($newD)] = $answer bulunur."
        } else {
            "Aritmetik dizide a_$newN = a_$givenP + ($newN - $givenP)·d = $givenVal + ${newN - givenP}·($newD) = $answer bulunur."
        }

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Diziler" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • aritmetik dizi genel terim/toplam bağıntısı doğrulandı",
            subSkillBadge = if (isSum) "Aritmetik Dizi • İlk n Terim Toplamı" else "Aritmetik Dizi • Genel Terim",
            hintText = if (isSum) {
                "Önce a_1 terimini belirle, ardından S_n = (n/2)·[2a_1 + (n-1)d] formülünü uygula."
            } else {
                "İki terim arasındaki fark indisin farkı kadar ortak farktır: a_$newN = a_$givenP + ($newN - $givenP)·d."
            },
            distractorReasons = pack.distractorReasons,
            stepByStepCards = if (isSum) {
                listOf(
                    "İlk terimi bul: a_1 = $newA1 ve ortak fark d = $newD.",
                    "Son terimi hesapla: a_$newN = $newA1 + ${newN - 1}·($newD) = ${newA1 + (newN - 1) * newD}.",
                    "Toplam formülünü uygula: S_$newN = $newN · ($newA1 + ${newA1 + (newN - 1) * newD}) / 2 = $answer."
                )
            } else {
                listOf(
                    "Verilenleri yaz: a_$givenP = $givenVal ve ortak fark d = $newD.",
                    "İndis farkını kur: a_$newN = a_$givenP + ($newN - $givenP)·d.",
                    "Hesapla: a_$newN = $givenVal + (${newN - givenP})·($newD) = $answer."
                )
            },
            transformationSummary = "Başlangıç terimi ve ortak fark (a_$givenP = $givenVal, d = $newD) olarak yenilendi."
        )
    }

    // =========================================================================
    // 2B. GEOMETRIC SEQUENCES (a_n = a_p * r^(n - p))
    // =========================================================================
    private val geometricSeqPattern = Regex(
        """^\s*(?:Pozitif\s+terimli\s+)?(?:bir\s+)?\(?a(?:_n|ₙ)\)?\s+(?:bir\s+)?geometrik\s+dizisinde\s+a(_\d{1,2}|[₁₂₃₄₅₆₇₈₉])\s*=\s*(\d{1,3})\s+ve\s+(?:ortak\s+çarpan\s+)?r\s*=\s*(\d{1,2})\s+olduğuna\s+göre[,:]?\s*a(_\d{1,2}|[₁₂₃₄₅₆₇₈₉])\s*(?:değeri\s+)?kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val geometricTuples = listOf(
        Triple(2, 3, 4),
        Triple(3, 2, 5),
        Triple(5, 2, 4),
        Triple(2, 2, 6),
        Triple(4, 3, 4),
        Triple(3, 3, 4),
        Triple(6, 2, 5),
        Triple(7, 2, 4)
    )

    private fun tryGeometricSequence(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = geometricSeqPattern.matchEntire(stem) ?: return null
        val p = subscriptToInt(m.groupValues[1]) ?: return null
        val valP = m.groupValues[2].toIntOrNull() ?: return null
        val r = m.groupValues[3].toIntOrNull() ?: return null
        val q = subscriptToInt(m.groupValues[4]) ?: return null
        if (p < 1 || q <= p || q - p > 6 || r !in 2..5) return null
        val oldAns = valP * intPow(r, q - p)
        if (!verifyUniqueIntSourceAnswer(question, oldAns)) return null

        val pool = geometricTuples.filterNot { (a1, cr, targetK) ->
            p == 1 && a1 == valP && cr == r && targetK == q
        }
        val (newA1, newR, newK) = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
        val answer = newA1 * intPow(newR, newK - 1)
        val random = seededRandom(question, oldAns.toLong() + 303L, variantIndex)
        val traps = listOf(
            newA1 * intPow(newR, newK) to "Genel terim a_n = a_1·r^(n-1) formülünde üs olarak n-1 yerine n alınmış.",
            newA1 * intPow(newR, (newK - 2).coerceAtLeast(1)) to "Ortak çarpanın kuvveti 1 eksik alınmış.",
            newA1 + (newK - 1) * newR to "Geometrik dizi yerine aritmetik dizi formülü a_1 + (n-1)·r uygulanmış.",
            newA1 * newR * (newK - 1) to "Ortak çarpanın üssünü almak yerine çarpma işlemi yapılmış."
        )
        val pack = buildIntChoicePack(answer, traps, random, minAllowed = 1) ?: return null
        val newStem = "Pozitif terimli bir (a_n) geometrik dizisinde a_1 = $newA1 ve ortak çarpan r = $newR olduğuna göre a_$newK kaçtır?"
        val rPow = intPow(newR, newK - 1)
        val explanation = "Geometrik dizinin genel terimi a_n = a_1 · r^(n-1) bağıntısıyla bulunur. " +
            "a_$newK = $newA1 · $newR^${newK - 1} = $newA1 · $rPow = $answer olur."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Diziler" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • geometrik dizi kuvvet hesabı doğrulandı",
            subSkillBadge = "Geometrik Dizi • Genel Terim",
            hintText = "Geometrik dizide her adımda ortak çarpan r ile çarpılır: a_$newK = a_1 · r^(${newK}-1).",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Genel terim bağıntısını yaz: a_n = a_1 · r^(n-1).",
                "Verilenleri yerleştir: a_$newK = $newA1 · $newR^${newK - 1}.",
                "Kuvveti hesapla: $newA1 · $rPow = $answer bulunur."
            ),
            transformationSummary = "İlk terim a_1 = $newA1, ortak çarpan r = $newR ve hedef indis n = $newK olarak dönüştürüldü."
        )
    }

    // =========================================================================
    // 3. POLYNOMIAL REMAINDER (P(x) divided by x - a)
    // =========================================================================
    private val polynomialRemainderPattern = Regex(
        """^\s*P\s*\(\s*x\s*\)\s*=\s*(?:([+-]?\d{0,2})x(?:\^3|³)\s*)?([+-]?\s*\d{0,2})x(?:\^2|²)\s*([+-]\s*\d{1,2})x\s*([+-]\s*\d{1,3})\s+polinomunun\s+\(?\s*x\s*([+-])\s*(\d{1,2})\s*\)?\s+ile\s+bölümünden\s+kalan\s+kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val polyConfigs = listOf(
        intArrayOf(1, -3, 5, 2),
        intArrayOf(2, 1, -4, 3),
        intArrayOf(1, 4, -7, -2),
        intArrayOf(3, -2, 1, 2),
        intArrayOf(2, -5, 6, -1),
        intArrayOf(1, -4, 9, 3),
        intArrayOf(2, 3, -5, -2),
        intArrayOf(1, 2, -8, 4)
    )

    private fun evalPoly(c3: Int, c2: Int, c1: Int, c0: Int, x: Int): Int =
        c3 * x * x * x + c2 * x * x + c1 * x + c0

    private fun tryPolynomialRemainder(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = polynomialRemainderPattern.matchEntire(stem) ?: return null
        val hasCubic = m.groupValues[1].isNotBlank() || stem.contains("x^3") || stem.contains("x³")
        val c3 = if (hasCubic) (parseLeadingCoeff(m.groupValues[1], 1) ?: return null) else 0
        val c2 = parseLeadingCoeff(m.groupValues[2], 1) ?: return null
        val c1 = parseSignedInt(m.groupValues[3]) ?: return null
        val c0 = parseSignedInt(m.groupValues[4]) ?: return null
        val divSign = m.groupValues[5]
        val divMag = m.groupValues[6].toIntOrNull() ?: return null
        if (divMag == 0) return null
        val oldRoot = if (divSign == "-") divMag else -divMag
        val oldAns = evalPoly(c3, c2, c1, c0, oldRoot)
        if (!verifyUniqueIntSourceAnswer(question, oldAns)) return null

        val newC3 = if (hasCubic) (if (variantIndex % 2 == 0) 1 else 2) else 0
        val candidates = polyConfigs.filterNot { cfg ->
            newC3 == c3 && cfg[0] == c2 && cfg[1] == c1 && cfg[2] == c0 && cfg[3] == oldRoot
        }
        val cfg = candidates[Math.floorMod(question.id.hashCode() + variantIndex, candidates.size)]
        val newC2 = cfg[0]
        val newC1 = cfg[1]
        val newC0 = cfg[2]
        val newRoot = cfg[3]

        val answer = evalPoly(newC3, newC2, newC1, newC0, newRoot)
        val wrongSignEval = evalPoly(newC3, newC2, newC1, newC0, -newRoot)
        val forgotConstEval = answer - newC0
        val squaredSignBug = newC3 * newRoot * newRoot * newRoot - newC2 * newRoot * newRoot + newC1 * newRoot + newC0
        val zeroEval = newC0

        val random = seededRandom(question, oldAns.toLong() + 404L, variantIndex)
        val traps = listOf(
            wrongSignEval to "Bölen sıfıra eşitlenirken işaret hatası yapılarak P($newRoot) yerine P(${-newRoot}) hesaplanmış.",
            forgotConstEval to "Polinomda x = $newRoot yazılırken sabit terim ($newC0) toplama dahil edilmemiş.",
            squaredSignBug to "Kare alma adımında işaret veya katsayı hatası yapılmış.",
            zeroEval to "Bölenin kökü yerine x = 0 yazılarak sabit terim bulunmuş."
        )
        val pack = buildIntChoicePack(answer, traps, random) ?: return null
        val polyStr = formatPolynomial(newC3, newC2, newC1, newC0)
        val divisorStr = if (newRoot > 0) "x - $newRoot" else "x + ${-newRoot}"
        val newStem = "P(x) = $polyStr polinomunun $divisorStr ile bölümünden kalan kaçtır?"
        val explanation = "Kalan teoremine göre $divisorStr = 0 eşitliğinden x = $newRoot bulunur. " +
            "Polinomda yerine yazılırsa P($newRoot) = $answer elde edilir."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Polinomlar" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • Polinom kalan teoremi P(a) tam sayı hesabıyla doğrulandı",
            subSkillBadge = "Polinomlar • Kalan Teoremi",
            hintText = "Bölen ifadeyi sıfıra eşitle ($divisorStr = 0 -> x = $newRoot) ve P($newRoot) değerini hesapla.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Böleni sıfıra eşitle: $divisorStr = 0 denkleminden x = $newRoot bulunur.",
                "Polinomda x yerine $newRoot yaz: P($newRoot) kalanı verir.",
                "Terimleri hesapla ve topla: P($newRoot) = $answer."
            ),
            transformationSummary = "Polinom P(x) = $polyStr ve bölen ($divisorStr) olarak yeniden kurgulandı."
        )
    }

    // =========================================================================
    // 4. DERIVATIVE SLOPE / RATE AT POINT (f'(a) or tangent slope)
    // =========================================================================
    private val derivativePattern = Regex(
        """^\s*(?:Bir\s+)?f\s*\(\s*x\s*\)\s*=\s*(?:([+-]?\d{0,2})x(?:\^3|³)\s*)?([+-]?\s*\d{0,2})x(?:\^2|²)\s*([+-]\s*\d{1,2})x\s*([+-]\s*\d{1,3})\s+(?:fonksiyonu\s+için\s+f'\s*\(\s*(-?\d{1,2})\s*\)\s*(?:değeri\s+)?kaçtır|fonksiyonunun\s+grafiğine\s+x\s*=\s*(-?\d{1,2})\s+apsisli\s+noktasından\s+çizilen\s+teğetin\s+eğimi\s+kaçtır)\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val derivativeConfigs = listOf(
        intArrayOf(1, -2, 4, -3, 2),
        intArrayOf(2, -3, 1, 5, 2),
        intArrayOf(1, 3, -5, 2, 1),
        intArrayOf(1, -4, 6, -1, 3),
        intArrayOf(2, 1, -3, 4, -1),
        intArrayOf(1, 2, -4, 7, 2),
        intArrayOf(3, -2, 2, -5, 1),
        intArrayOf(1, -1, 3, 6, -2)
    )

    private fun evalDerivative(c3: Int, c2: Int, c1: Int, x: Int): Int =
        3 * c3 * x * x + 2 * c2 * x + c1

    private fun tryDerivativeAtPoint(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = derivativePattern.matchEntire(stem) ?: return null
        val hasCubic = m.groupValues[1].isNotBlank() || stem.contains("x^3") || stem.contains("x³")
        val c3 = if (hasCubic) (parseLeadingCoeff(m.groupValues[1], 1) ?: return null) else 0
        val c2 = parseLeadingCoeff(m.groupValues[2], 1) ?: return null
        val c1 = parseSignedInt(m.groupValues[3]) ?: return null
        val c0 = parseSignedInt(m.groupValues[4]) ?: return null
        val isTangentWording = m.groupValues[6].isNotBlank()
        val oldX0 = (if (isTangentWording) m.groupValues[6] else m.groupValues[5]).toIntOrNull() ?: return null

        val oldAns = evalDerivative(c3, c2, c1, oldX0)
        if (!verifyUniqueIntSourceAnswer(question, oldAns)) return null

        val candidates = derivativeConfigs.filterNot { cfg ->
            val candC3 = if (hasCubic) cfg[0] else 0
            candC3 == c3 && cfg[1] == c2 && cfg[2] == c1 && cfg[4] == oldX0
        }
        val cfg = candidates[Math.floorMod(question.id.hashCode() + variantIndex, candidates.size)]
        val newC3 = if (hasCubic) cfg[0] else 0
        val newC2 = cfg[1]
        val newC1 = cfg[2]
        val newC0 = cfg[3]
        val newX0 = cfg[4]

        val answer = evalDerivative(newC3, newC2, newC1, newX0)
        val fnValueTrap = evalPoly(newC3, newC2, newC1, newC0, newX0)
        val keptConstantTrap = answer + newC0
        val unscaledPowerTrap = newC3 * newX0 * newX0 + newC2 * newX0 + newC1
        val wrongSignX0Trap = evalDerivative(newC3, newC2, newC1, -newX0)

        val random = seededRandom(question, oldAns.toLong() + 505L, variantIndex)
        val traps = listOf(
            fnValueTrap to "Türev almak yerine doğrudan f($newX0) fonksiyon değeri hesaplanmış.",
            keptConstantTrap to "Sabit terimin ($newC0) türevi 0 olması gerekirken sonuca eklenmiş.",
            unscaledPowerTrap to "Türev alınırken üsler katsayı olarak başa çarpım biçiminde indirilmemiş.",
            wrongSignX0Trap to "Türev fonksiyonunda x = $newX0 yerine ters işaretlisi x = ${-newX0} yazılmış."
        )
        val pack = buildIntChoicePack(answer, traps, random) ?: return null
        val polyStr = formatPolynomial(newC3, newC2, newC1, newC0)
        val derivStr = formatPolynomial(0, 3 * newC3, 2 * newC2, newC1)
        val newStem = if (isTangentWording) {
            "f(x) = $polyStr fonksiyonunun grafiğine x = $newX0 apsisli noktasından çizilen teğetin eğimi kaçtır?"
        } else {
            "Bir f(x) = $polyStr fonksiyonu için f'($newX0) değeri kaçtır?"
        }
        val explanation = "Kuvvet kuralıyla türev alınırsa f'(x) = $derivStr bulunur. " +
            "x = $newX0 yerine yazıldığında f'($newX0) = $answer elde edilir."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Türev" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • kuvvet türev kuralı ve nokta eğimi doğrulandı",
            subSkillBadge = if (isTangentWording) "Türev • Teğetin Eğimi" else "Türev • Noktada Türev Değeri",
            hintText = "Önce x^n -> n·x^(n-1) kuralıyla f'(x) türevini bul (sabit sayının türevi 0'dır), sonra x = $newX0 yaz.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Türev alma kuralını uygula: f(x) = $polyStr fonksiyonunun türevi f'(x) = $derivStr olur.",
                "Apsisi yerine yaz: Teğet eğimi / türev değeri için x = $newX0 konulur.",
                "Sonucu hesapla: f'($newX0) = $answer."
            ),
            transformationSummary = "Fonksiyon f(x) = $polyStr ve nokta x = $newX0 olarak dönüştürüldü."
        )
    }

    // =========================================================================
    // 5A. LOGARITHM EQUATIONS (log_a(m*x + n) = b)
    // =========================================================================
    private val logarithmPattern = Regex(
        """^\s*log(?:_(\d{1,2})|([₂₃₄₅]))?\s*\(\s*(\d{0,2})x\s*([+-]\s*\d{1,3})?\s*\)\s*=\s*(\d{1,2})\s+(?:denklemini\s+sağlayan\s+|olduğuna\s+göre\s+)?x\s+(?:değeri\s+)?kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    // (base, exp, m, x) -> n = base^exp - m*x
    private val logTuples = listOf(
        intArrayOf(2, 4, 3, 5),   // log_2(3x + 1) = 4 -> x = 5
        intArrayOf(3, 3, 2, 11),  // log_3(2x + 5) = 3 -> x = 11
        intArrayOf(2, 5, 3, 9),   // log_2(3x + 5) = 5 -> x = 9
        intArrayOf(5, 2, 4, 6),   // log_5(4x + 1) = 2 -> x = 6
        intArrayOf(3, 2, 2, 6),   // log_3(2x - 3) = 2 -> x = 6
        intArrayOf(2, 3, 2, 5),   // log_2(2x - 2) = 3 -> x = 5
        intArrayOf(4, 2, 3, 4),   // log_4(3x + 4) = 2 -> x = 4
        intArrayOf(10, 2, 5, 18)  // log_10(5x + 10) = 2 -> x = 18
    )

    private fun tryLogarithmEquation(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = logarithmPattern.matchEntire(stem) ?: return null
        val oldBase = when {
            m.groupValues[1].isNotBlank() -> m.groupValues[1].toIntOrNull() ?: return null
            m.groupValues[2].isNotBlank() -> subscriptToInt(m.groupValues[2]) ?: return null
            else -> 10
        }
        val oldM = parseLeadingCoeff(m.groupValues[3], 1) ?: return null
        val oldN = if (m.groupValues[4].isBlank()) 0 else (parseSignedInt(m.groupValues[4]) ?: return null)
        val oldExp = m.groupValues[5].toIntOrNull() ?: return null
        if (oldBase !in 2..10 || oldExp !in 1..6 || oldM <= 0) return null
        val oldPow = intPow(oldBase, oldExp)
        if ((oldPow - oldN) % oldM != 0) return null
        val oldX = (oldPow - oldN) / oldM
        if (oldM * oldX + oldN <= 0) return null
        if (!verifyUniqueIntSourceAnswer(question, oldX)) return null

        val pool = logTuples.filterNot { t ->
            t[0] == oldBase && t[1] == oldExp && t[2] == oldM && t[3] == oldX
        }
        val chosen = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
        val base = chosen[0]
        val exp = chosen[1]
        val coeffM = chosen[2]
        val answerX = chosen[3]
        val targetPow = intPow(base, exp)
        val constN = targetPow - coeffM * answerX

        val random = seededRandom(question, oldX.toLong() + 606L, variantIndex)
        val multTrap = ((base * exp - constN).toDouble() / coeffM).toInt()
        val swappedPowTrap = ((intPow(exp, base) - constN).toDouble() / coeffM).toInt()
        val signConstTrap = ((targetPow + constN).toDouble() / coeffM).toInt()
        val forgotDivTrap = targetPow - constN
        val traps = listOf(
            multTrap to "Logaritma tanımında $base^$exp kuvveti yerine $base·$exp çarpımı alınmış.",
            signConstTrap to "Sabit terim karşı tarafa geçirilirken işaret değiştirilmemiş.",
            forgotDivTrap to "$coeffM·x = ${targetPow - constN} bulunduktan sonra x'in katsayısı $coeffM'e bölünmemiş.",
            swappedPowTrap to "Taban ile sonuç yer değiştirilerek $exp^$base hesaplanmış."
        )
        val pack = buildIntChoicePack(answerX, traps, random) ?: return null
        val innerStr = formatPolynomial(0, 0, coeffM, constN)
        val logPrefix = if (base == 10 && m.groupValues[1].isBlank() && m.groupValues[2].isBlank()) "log_10" else "log_$base"
        val newStem = "$logPrefix($innerStr) = $exp denklemini sağlayan x değeri kaçtır?"
        val explanation = "Logaritmanın tanımından $innerStr = $base^$exp = $targetPow olur. " +
            "Buradan ${coeffM}x = ${targetPow - constN} ve x = $answerX bulunur (tanım kümesi: $innerStr = $targetPow > 0 sağlanır)."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Logaritma" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • logaritma üstel dönüşümü ve tanım kümesi doğrulandı",
            subSkillBadge = "Logaritma • Logaritmik Denklem Çözümü",
            hintText = "log_a(f(x)) = b eşitliğini üstel biçime çevir: f(x) = a^b.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Üstel biçime dönüştür: $logPrefix($innerStr) = $exp => $innerStr = $base^$exp = $targetPow.",
                "Doğrusal denklemi çöz: ${coeffM}x = ${targetPow - constN} => x = $answerX.",
                "Tanım kümesini kontrol et: $innerStr = $targetPow > 0 olduğundan kök geçerlidir."
            ),
            transformationSummary = "Logaritma tabanı ($base), üs ($exp) ve iç doğrusal ifade ($innerStr) yenilendi."
        )
    }

    // =========================================================================
    // 5B. EXPONENTIAL EQUATIONS (a^(mx + n) = K)
    // =========================================================================
    private val exponentialPattern = Regex(
        """^\s*(\d{1,2})\s*\^\s*\{?\(?\s*(\d{0,2})x\s*([+-]\s*\d{1,2})?\s*\)?\}?\s*=\s*(\d{1,4})\s+(?:denklemini\s+sağlayan\s+|olduğuna\s+göre\s+)?x\s+(?:değeri\s+)?kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    // (base, p, m, x) -> n = p - m*x, RHS = base^p
    private val expTuples = listOf(
        intArrayOf(2, 5, 2, 3),  // 2^(2x - 1) = 32 -> x = 3
        intArrayOf(3, 4, 2, 1),  // 3^(2x + 2) = 81 -> x = 1
        intArrayOf(2, 6, 3, 2),  // 2^(3x) = 64 -> x = 2
        intArrayOf(5, 3, 2, 2),  // 5^(2x - 1) = 125 -> x = 2
        intArrayOf(3, 3, 2, 2),  // 3^(2x - 1) = 27 -> x = 2
        intArrayOf(2, 4, 1, 6)   // 2^(x - 2) = 16 -> x = 6
    )

    private fun exactLogInt(base: Int, rhs: Int): Int? {
        if (base < 2 || rhs < base) return null
        var cur = 1
        for (p in 1..8) {
            cur *= base
            if (cur == rhs) return p
            if (cur > rhs) return null
        }
        return null
    }

    private fun tryExponentialEquation(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = exponentialPattern.matchEntire(stem) ?: return null
        val oldBase = m.groupValues[1].toIntOrNull() ?: return null
        val oldM = parseLeadingCoeff(m.groupValues[2], 1) ?: return null
        val oldN = if (m.groupValues[3].isBlank()) 0 else (parseSignedInt(m.groupValues[3]) ?: return null)
        val oldRhs = m.groupValues[4].toIntOrNull() ?: return null
        if (oldM <= 0) return null
        val oldP = exactLogInt(oldBase, oldRhs) ?: return null
        if ((oldP - oldN) % oldM != 0) return null
        val oldX = (oldP - oldN) / oldM
        if (!verifyUniqueIntSourceAnswer(question, oldX)) return null

        val pool = expTuples.filterNot { t -> t[0] == oldBase && t[1] == oldP && t[3] == oldX }
        val chosen = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
        val base = chosen[0]
        val p = chosen[1]
        val coeffM = chosen[2]
        val answerX = chosen[3]
        val constN = p - coeffM * answerX
        val rhs = intPow(base, p)

        val random = seededRandom(question, oldX.toLong() + 707L, variantIndex)
        val traps = listOf(
            ((p + constN).toDouble() / coeffM).toInt() to "Üsler eşitlendikten sonra sabit terim işaret değiştirilmeden taşınmış.",
            ((p - 1 - constN).toDouble() / coeffM).toInt() to "$rhs sayısı $base'in kuvveti olarak yazılırken üs 1 eksik alınmış.",
            p to "Üs ifadesi ($p) bulunduktan sonra x için çözülmeden doğrudan işaretlenmiş.",
            answerX + 2 to "Üs eşitleme adımında aritmetik kaydırma yapılmış."
        )
        val pack = buildIntChoicePack(answerX, traps, random) ?: return null
        val expExpr = formatPolynomial(0, 0, coeffM, constN)
        val newStem = "$base^{$expExpr} = $rhs denklemini sağlayan x değeri kaçtır?"
        val explanation = "$rhs = $base^$p olduğundan tabanlar eşittir; üsler eşitlenirse $expExpr = $p ve buradan x = $answerX bulunur."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Üslü Sayılar ve Üstel Denklemler" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • üstel taban eşitleme çözümü doğrulandı",
            subSkillBadge = "Üstel Denklemler • Taban Eşitleme",
            hintText = "Sağ taraftaki $rhs sayısını $base tabanının tam kuvveti olarak yazıp üsleri birbirine eşitle.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Aynı tabanda yaz: $rhs = $base^$p olduğundan $base^{$expExpr} = $base^$p.",
                "Üsleri eşitle: $expExpr = $p.",
                "x'i yalnız bırak: x = $answerX bulunur."
            ),
            transformationSummary = "Üstel denklem $base^{$expExpr} = $rhs biçiminde yeni taban ve kuvvetle kurgulandı."
        )
    }

    // =========================================================================
    // 6A. LINEAR KINEMATICS (x = v * t)
    // =========================================================================
    private val kinematicsPattern = Regex(
        """^\s*Doğrusal\s+bir\s+yolda\s+sabit\s+(\d{1,3})\s*m/s\s+hızla\s+hareket\s+eden\s+bir\s+araç\s+(\d{1,3})\s+saniyede\s+kaç\s+metre\s+yol\s+alır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val kinematicsPairs = listOf(
        12 to 8,
        15 to 6,
        18 to 5,
        20 to 7,
        25 to 6,
        14 to 9,
        16 to 5,
        22 to 4
    )

    private fun tryPhysicsKinematics(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = kinematicsPattern.matchEntire(stem) ?: return null
        val oldV = m.groupValues[1].toIntOrNull() ?: return null
        val oldT = m.groupValues[2].toIntOrNull() ?: return null
        val oldAns = oldV * oldT
        if (!verifyUniqueIntSourceAnswer(question, oldAns)) return null

        val pool = kinematicsPairs.filterNot { (v, t) -> v == oldV && t == oldT || v * t == oldAns }
        val (newV, newT) = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
        val answer = newV * newT
        val random = seededRandom(question, oldAns.toLong() + 808L, variantIndex)
        val traps = listOf(
            answer / 2 to "Sabit hızlı hareket (x = v·t) yerine üçgen alan / ivmeli hareket (v·t/2) uygulanmış.",
            newV + newT to "Hız ile zaman çarpılmak yerine toplanmış.",
            newV * (newT - 1) to "Süre 1 saniye eksik çarpılmış.",
            newV * (newT + 1) to "Süre 1 saniye fazla çarpılmış."
        )
        val pack = buildIntChoicePack(answer, traps, random, minAllowed = 1) ?: return null
        val newStem = "Doğrusal bir yolda sabit $newV m/s hızla hareket eden bir araç $newT saniyede kaç metre yol alır?"
        val explanation = "Düzgün doğrusal harekette alınan yol x = v · t bağıntısıyla bulunur: x = $newV × $newT = $answer metre."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Doğrusal Hareket" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • sabit hızlı hareket birimleri ve çarpımı doğrulandı",
            subSkillBadge = "Fizik • Düzgün Doğrusal Hareket",
            hintText = "Birimler SI sisteminde uyumludur (m/s ve s). Sabit hızlı harekette yer değiştirme x = v · t bağıntısıyla hesaplanır.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Birimleri kontrol et: v = $newV m/s ve t = $newT s (ikisi de SI biriminde).",
                "Bağıntıyı yaz: Sabit hızlı harekette x = v · t.",
                "Hesapla: x = $newV · $newT = $answer metre."
            ),
            transformationSummary = "Sabit hız $newV m/s ve hareket süresi $newT s olarak değiştirildi."
        )
    }

    // =========================================================================
    // 6B. NEWTON'S SECOND LAW (F = m * a)
    // =========================================================================
    private val newtonPattern = Regex(
        """^\s*Sürtünmesiz\s+yatay\s+(?:bir\s+)?düzlemde\s+(?:durmakta\s+olan\s+)?(\d{1,3})\s*kg\s+kütleli\s+(?:bir\s+)?cisme\s+(?:yatay\s+doğrultuda\s+|yatay\s+)?(\d{1,4})\s*N\s+(?:büyüklüğünde\s+)?(?:net\s+)?kuvvet\s+uygulandığında\s+cismin\s+ivmesi\s+kaç\s*m/s(?:\^2|²)(?:'dir|dir|\s+olur)?\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    // (massKg, accel) -> forceN = massKg * accel
    private val newtonPairs = listOf(
        4 to 6,
        5 to 8,
        6 to 7,
        8 to 5,
        3 to 9,
        10 to 4,
        7 to 6,
        12 to 3
    )

    private fun tryPhysicsNewtonSecondLaw(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = newtonPattern.matchEntire(stem) ?: return null
        val oldMass = m.groupValues[1].toIntOrNull() ?: return null
        val oldForce = m.groupValues[2].toIntOrNull() ?: return null
        if (oldMass <= 0 || oldForce % oldMass != 0) return null
        val oldAcc = oldForce / oldMass
        if (!verifyUniqueIntSourceAnswer(question, oldAcc)) return null

        val pool = newtonPairs.filterNot { (mass, acc) -> mass == oldMass && acc == oldAcc }
        val (newMass, newAcc) = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
        val newForce = newMass * newAcc
        val random = seededRandom(question, oldAcc.toLong() + 909L, variantIndex)
        val traps = listOf(
            newForce * newMass to "Newton'un temel yasasında F/m yerine F·m çarpımı yapılmış.",
            abs(newForce - newMass) to "Net kuvvet kütleye bölünmek yerine çıkarılmış.",
            newForce + newMass to "Net kuvvet ile kütle toplanmış.",
            newAcc * 2 to "İvme hesabı iki katına çıkarılmış."
        )
        val pack = buildIntChoicePack(newAcc, traps, random, minAllowed = 1) ?: return null
        val newStem = "Sürtünmesiz yatay düzlemde durmakta olan $newMass kg kütleli bir cisme yatay $newForce N büyüklüğünde net kuvvet uygulandığında cismin ivmesi kaç m/s^2 olur?"
        val explanation = "Sürtünmesiz ortamda F_net = m · a bağıntısından a = F_net / m = $newForce / $newMass = $newAcc m/s^2 bulunur."

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Kuvvet ve Newton Yasaları" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • Newton'un 2. hareket yasası (F = m·a) doğrulandı",
            subSkillBadge = "Fizik • Newton'un Temel Yasası (F = m·a)",
            hintText = "Sürtünme kuvveti sıfır olduğundan net kuvvet doğrudan $newForce N'dur. F_net = m · a bağıntısında a'yı yalnız bırak.",
            distractorReasons = pack.distractorReasons,
            stepByStepCards = listOf(
                "Net kuvveti belirle: Yatay düzlem sürtünmesiz olduğu için F_net = $newForce N.",
                "Temel yasayı uygula: F_net = m · a => $newForce = $newMass · a.",
                "İvmeyi çöz: a = $newForce / $newMass = $newAcc m/s^2."
            ),
            transformationSummary = "Kütle $newMass kg ve uygulanan yatay kuvvet $newForce N olarak dönüştürüldü."
        )
    }

    // =========================================================================
    // 7A. CHEMISTRY MOLARITY & MOLE (M = n / V, n = m / M_A)
    // =========================================================================
    private val molarityPattern = Regex(
        """^\s*(\d{1,3})\s*mol\s+(?:çözünen\s+madde|şeker|tuz|NaCl|KOH|NaOH)\s+içeren\s+(\d{1,3})\s*litre\s+sulu\s+çözeltinin\s+(?:molar\s+derişimi|derişimi|molaritesi)\s+kaç\s*(?:mol/L|M)(?:'dir|dir|\s+olur)?\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val moleMassPattern = Regex(
        """^\s*Mol\s+kütlesi\s+(\d{1,3})\s*g/mol\s+olan\s+bir\s+bileşiğin\s+(\d{1,4})\s*gramı\s+kaç\s+moldür\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    // (volumeL, molarityM) -> n = volumeL * molarityM
    private val molarityPairs = listOf(
        2 to 3,
        3 to 4,
        4 to 2,
        5 to 3,
        2 to 5,
        4 to 5,
        3 to 2,
        5 to 4
    )
    // (molarMass, moles) -> grams = molarMass * moles
    private val moleMassPairs = listOf(
        18 to 3,   // H2O: 54 g -> 3 mol
        44 to 2,   // CO2: 88 g -> 2 mol
        40 to 4,   // NaOH: 160 g -> 4 mol
        58 to 3,   // NaCl: 174 g -> 3 mol
        98 to 2,   // H2SO4: 196 g -> 2 mol
        64 to 5,   // SO2: 320 g -> 5 mol
        32 to 4,   // O2: 128 g -> 4 mol
        100 to 3   // CaCO3: 300 g -> 3 mol
    )

    private fun tryChemistryMolarityOrMole(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        molarityPattern.matchEntire(stem)?.let { m ->
            val oldN = m.groupValues[1].toIntOrNull() ?: return null
            val oldV = m.groupValues[2].toIntOrNull() ?: return null
            if (oldV <= 0 || oldN % oldV != 0) return null
            val oldMolarity = oldN / oldV
            if (!verifyUniqueIntSourceAnswer(question, oldMolarity)) return null

            val pool = molarityPairs.filterNot { (v, c) -> v == oldV && c == oldMolarity }
            val (newV, newMolarity) = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
            val newN = newV * newMolarity
            val random = seededRandom(question, oldMolarity.toLong() + 1010L, variantIndex)
            val traps = listOf(
                newN * newV to "M = n/V bağıntısında bölme yerine n·V çarpımı yapılmış.",
                newN + newV to "Mol sayısı ile çözelti hacmi toplanmış.",
                newN to "Çözelti hacmine ($newV L) bölme adımı unutularak doğrudan mol sayısı alınmış.",
                abs(newN - newV) to "Mol sayısından hacim çıkarılmış."
            )
            val pack = buildIntChoicePack(newMolarity, traps, random, minAllowed = 1) ?: return null
            val newStem = "$newN mol çözünen madde içeren $newV litre sulu çözeltinin molar derişimi kaç M'dir?"
            val explanation = "Molar derişim bağıntısı M = n / V ile hesaplanır: M = $newN mol / $newV L = $newMolarity M."
            return TwinQuestionModalData(
                topicTitle = question.topicHeader.ifBlank { "Sıvı Çözeltiler ve Derişim" },
                difficultyLabel = question.difficulty.label,
                questionStem = newStem,
                options = pack.options,
                correctOption = pack.correctLetter,
                solutionExplanation = explanation,
                sourceDescription = "Cihazda üretildi • molarite (M = n/V) hesabı doğrulandı",
                subSkillBadge = "Kimya • Molar Derişim (M = n/V)",
                hintText = "Molarite, 1 litre çözeltide çözünen maddenin mol sayısıdır: M = n / V.",
                distractorReasons = pack.distractorReasons,
                stepByStepCards = listOf(
                    "Verilenleri belirle: Çözünen n = $newN mol, çözelti hacmi V = $newV L.",
                    "Molarite formülünü yaz: M = n / V.",
                    "Bölme işlemini yap: M = $newN / $newV = $newMolarity mol/L (M)."
                ),
                transformationSummary = "Çözünen madde miktarı $newN mol ve hacim $newV L olarak dönüştürüldü."
            )
        }

        moleMassPattern.matchEntire(stem)?.let { m ->
            val oldMa = m.groupValues[1].toIntOrNull() ?: return null
            val oldGrams = m.groupValues[2].toIntOrNull() ?: return null
            if (oldMa <= 0 || oldGrams % oldMa != 0) return null
            val oldMoles = oldGrams / oldMa
            if (!verifyUniqueIntSourceAnswer(question, oldMoles)) return null

            val pool = moleMassPairs.filterNot { (ma, n) -> ma == oldMa && n == oldMoles }
            val (newMa, newMoles) = pool[Math.floorMod(question.id.hashCode() + variantIndex, pool.size)]
            val newGrams = newMa * newMoles
            val random = seededRandom(question, oldMoles.toLong() + 1111L, variantIndex)
            val traps = listOf(
                newGrams - newMa to "n = m / M_A bağıntısında bölme yerine çıkarma yapılmış.",
                newMoles * 2 to "Mol kütlesi yarıya bölünerek iki kat mol bulunmuş.",
                newMa to "Mol sayısı yerine bileşiğin mol kütlesi (M_A) işaretlenmiş.",
                (newMoles - 1).coerceAtLeast(1) to "Bölme adımında 1 mol eksik hesaplanmış."
            )
            val pack = buildIntChoicePack(newMoles, traps, random, minAllowed = 1) ?: return null
            val newStem = "Mol kütlesi $newMa g/mol olan bir bileşiğin $newGrams gramı kaç moldür?"
            val explanation = "Mol sayısı n = m / M_A bağıntısıyla hesaplanır: n = $newGrams / $newMa = $newMoles mol."
            return TwinQuestionModalData(
                topicTitle = question.topicHeader.ifBlank { "Mol Kavramı" },
                difficultyLabel = question.difficulty.label,
                questionStem = newStem,
                options = pack.options,
                correctOption = pack.correctLetter,
                solutionExplanation = explanation,
                sourceDescription = "Cihazda üretildi • mol kütlesi oranı (n = m/M_A) doğrulandı",
                subSkillBadge = "Kimya • Mol-Kütle İlişkisi",
                hintText = "1 mol bileşik $newMa gram ise $newGrams gram bileşiğin kaç mol olduğunu n = m / M_A ile bul.",
                distractorReasons = pack.distractorReasons,
                stepByStepCards = listOf(
                    "Verilenleri yaz: Kütle m = $newGrams g, mol kütlesi M_A = $newMa g/mol.",
                    "Mol formülünü uygula: n = m / M_A.",
                    "Hesapla: n = $newGrams / $newMa = $newMoles mol."
                ),
                transformationSummary = "Mol kütlesi $newMa g/mol ve örnek kütlesi $newGrams g olarak dönüştürüldü."
            )
        }
        return null
    }

    // =========================================================================
    // 7B. CHEMISTRY STRONG ACID / BASE pH AT 25 °C
    // =========================================================================
    private val phPattern = Regex(
        """^\s*25\s*°?C(?:'de|de)\s+(?:derişimi\s+)?(?:10\^\s*\{?-(\d{1,2})\}?|0[.,](0{0,5})1)\s*M\s+(HCl|HNO_?3|HNO₃|HBr|KOH|NaOH)\s+sulu\s+çözeltisinin\s+pH\s+değeri\s+kaçtır\??\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val strongAcids = listOf("HCl", "HNO_3", "HBr")
    private val strongBases = listOf("KOH", "NaOH")

    private fun tryChemistryPhCalculation(
        question: YksQuestion,
        stem: String,
        variantIndex: Int
    ): TwinQuestionModalData? {
        val m = phPattern.matchEntire(stem) ?: return null
        val oldP = if (m.groupValues[1].isNotBlank()) {
            m.groupValues[1].toIntOrNull() ?: return null
        } else {
            m.groupValues[2].length + 1
        }
        if (oldP !in 1..6) return null
        val soluteUpper = m.groupValues[3].uppercase(Locale.ROOT)
        val isBase = soluteUpper == "KOH" || soluteUpper == "NAOH"
        val oldPh = if (isBase) 14 - oldP else oldP
        if (!verifyUniqueIntSourceAnswer(question, oldPh)) return null

        val possibleExponents = (1..5).filter { it != oldP }
        val newP = possibleExponents[Math.floorMod(question.id.hashCode() + variantIndex, possibleExponents.size)]
        val newSolute = if (isBase) {
            strongBases[Math.floorMod(question.id.hashCode() + variantIndex, strongBases.size)]
        } else {
            strongAcids[Math.floorMod(question.id.hashCode() + variantIndex, strongAcids.size)]
        }
        val answerPh = if (isBase) 14 - newP else newP
        val complementary = 14 - answerPh // pOH <-> pH classic trap!

        val random = seededRandom(question, oldPh.toLong() + 1212L, variantIndex)
        val traps = if (isBase) {
            listOf(
                newP to "$newSolute kuvvetli bir bazdır; bulunan $newP değeri pOH'tır. pH = 14 - pOH = $answerPh olmalıdır!",
                14 - (newP + 1) to "Derişimin 10 üzeri kuvveti 1 basamak kaydırılmış.",
                14 - (newP - 1).coerceAtLeast(1) to "Onluk logaritma basamağı 1 eksik alınmış.",
                7 to "Nötr çözelti pH değeri (7) ile karıştırılmış."
            )
        } else {
            listOf(
                complementary to "$newSolute kuvvetli bir asittir; pH yerine pOH = 14 - $newP = $complementary hesaplanmış!",
                newP + 1 to "Derişimin 10 üzeri kuvveti 1 basamak fazla alınmış.",
                (newP - 1).coerceAtLeast(0) to "Logaritma basamağı 1 eksik hesaplanmış.",
                7 to "Nötr çözelti pH değeri (7) seçilmiş."
            )
        }
        val pack = buildIntChoicePack(
            correctValue = answerPh,
            traps = traps,
            random = random,
            minAllowed = 0,
            maxAllowed = 14,
            fallbackOffsets = listOf(-2, -1, 1, 2, 3, -3)
        ) ?: return null

        val concStr = if (newP <= 3 && variantIndex % 2 == 1) {
            "0," + "0".repeat(newP - 1) + "1"
        } else {
            "10^{-$newP}"
        }
        val newStem = "25 °C'de $concStr M $newSolute sulu çözeltisinin pH değeri kaçtır?"
        val explanation = if (isBase) {
            "$newSolute suda %100 iyonlaşan kuvvetli bir bazdır: [OH^-] = 10^{-$newP} M => pOH = -log(10^{-$newP}) = $newP. " +
                "25 °C'de pH + pOH = 14 olduğundan pH = 14 - $newP = $answerPh bulunur."
        } else {
            "$newSolute suda %100 iyonlaşan tesir değerliği 1 olan kuvvetli bir asittir: [H^+] = 10^{-$newP} M => " +
                "pH = -log(10^{-$newP}) = $answerPh bulunur."
        }

        return TwinQuestionModalData(
            topicTitle = question.topicHeader.ifBlank { "Sulu Çözeltilerde Asit-Baz Dengesi" },
            difficultyLabel = question.difficulty.label,
            questionStem = newStem,
            options = pack.options,
            correctOption = pack.correctLetter,
            solutionExplanation = explanation,
            sourceDescription = "Cihazda üretildi • 25 °C pH/pOH dengesi tam sayı hesabıyla doğrulandı",
            subSkillBadge = if (isBase) "Kimya • Kuvvetli Bazlarda pH Hesabı" else "Kimya • Kuvvetli Asitlerde pH Hesabı",
            hintText = if (isBase) {
                "Dikkat: $newSolute bir bazdır! Derişimden önce [OH^-] ve pOH değerini bul, sonra pH + pOH = 14 eşitliğini kullan."
            } else {
                "$newSolute kuvvetli asit olduğundan [H^+] = 10^{-$newP} M olur. pH = -log[H^+] bağıntısını uygula."
            },
            distractorReasons = pack.distractorReasons,
            stepByStepCards = if (isBase) {
                listOf(
                    "İyon derişimini bul: $newSolute kuvvetli baz olduğundan [OH^-] = 10^{-$newP} M.",
                    "pOH hesapla: pOH = -log(10^{-$newP}) = $newP.",
                    "pH'a geç (25 °C): pH = 14 - pOH = 14 - $newP = $answerPh."
                )
            } else {
                listOf(
                    "İyon derişimini bul: $newSolute kuvvetli asit olduğundan [H^+] = 10^{-$newP} M.",
                    "Logaritma uygula: pH = -log[H^+] = -log(10^{-$newP}).",
                    "Sonucu yaz: pH = $answerPh."
                )
            },
            transformationSummary = "Çözelti derişimi ($concStr M) ve çözünen madde ($newSolute) yeniden parametrelendirildi."
        )
    }
}
