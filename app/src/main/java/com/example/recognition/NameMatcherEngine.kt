package com.example.recognition

import com.example.data.db.RecognitionOutcome
import com.example.data.model.AsmaName
import kotlin.math.max
import kotlin.math.min

data class NameMatchResult(
    val matchedName: AsmaName?,
    val confidence: Float,
    val outcome: RecognitionOutcome,
    val rawInput: String
)

/**
 * Deep canonical Arabic & phonetic English/Latin normalizer + Levenshtein matcher for all tracks:
 * - 99 Names of Allah (Asma-ul-Husna)
 * - 99 Names of Prophet Muhammad ﷺ (Asma-un-Nabi)
 * - 114 Surahs of the Holy Quran (Asma-us-Suwar)
 *
 * Precomputes canonical normalized keys at load time so matching runs in <1ms.
 * Adaptive Fuzzy Threshold:
 * - Strong Match: similarity >= 0.78f
 * - Uncertain Match: 0.65f <= similarity < 0.78f
 * - No Match: similarity < 0.65f
 */
class NameMatcherEngine(private val names: List<AsmaName>) {

    private data class IndexedEntry(
        val name: AsmaName,
        val arabicStems: Set<String>,
        val arabicPhoneticStems: Set<String>,
        val latinStems: Set<String>,
        val phoneticStems: Set<String>,
        val consonantSkeletons: Set<String>
    )

    private val index: List<IndexedEntry> = names.map { name ->
        val allForms = buildList {
            add(name.arabic)
            add(name.transliteration)
            addAll(name.aliases)
        }
        val arabicStems = mutableSetOf<String>()
        val arabicPhoneticStems = mutableSetOf<String>()
        val latinStems = mutableSetOf<String>()
        val phoneticStems = mutableSetOf<String>()
        val consonantSkeletons = mutableSetOf<String>()

        for (form in allForms) {
            if (containsArabic(form)) {
                val norm = normalizeArabic(form)
                if (norm.isNotEmpty()) {
                    arabicStems.add(norm)
                    arabicPhoneticStems.add(phoneticArabicKey(norm))
                    val stripped = stripArabicArticle(norm)
                    if (stripped.length >= 2) {
                        arabicStems.add(stripped)
                        arabicPhoneticStems.add(phoneticArabicKey(stripped))
                    }
                }
            } else {
                val norm = normalizeLatin(form)
                if (norm.isNotEmpty()) {
                    latinStems.add(norm)
                    val pFull = phoneticKey(norm)
                    if (pFull.isNotEmpty()) phoneticStems.add(pFull)

                    val skelFull = consonantSkeleton(norm)
                    if (skelFull.length >= 3) consonantSkeletons.add(skelFull)

                    val stripped = stripLatinArticle(norm)
                    if (stripped.length >= 2) {
                        latinStems.add(stripped)
                        val pStem = phoneticKey(stripped)
                        if (pStem.isNotEmpty()) {
                            phoneticStems.add(pStem)
                            val noTrailingU = stripTrailingNominativeU(pStem)
                            if (noTrailingU.length >= 2) {
                                phoneticStems.add(noTrailingU)
                            }
                        }
                        val skelStem = consonantSkeleton(stripped)
                        if (skelStem.length >= 3) consonantSkeletons.add(skelStem)
                    }
                }
            }
        }
        IndexedEntry(name, arabicStems, arabicPhoneticStems, latinStems, phoneticStems, consonantSkeletons)
    }

    private val entriesById: Map<Int, IndexedEntry> = index.associateBy { it.name.nameId }

    fun evaluateUtterance(
        rawTranscript: String,
        excludedNameIds: Set<Int> = emptySet()
    ): List<NameMatchResult> {
        val cleaned = rawTranscript.trim()
        if (cleaned.isEmpty()) return emptyList()

        val fullMatch = matchSingleSegment(cleaned, excludedNameIds)
        if (fullMatch.outcome == RecognitionOutcome.STRONG_MATCH) {
            return listOf(fullMatch)
        }

        val words = cleaned.split(Regex("[\\s,،؛;.!?/]+")).filter { it.isNotBlank() }
        if (words.size > 1) {
            val strongMatches = mutableListOf<NameMatchResult>()
            val matchedIds = mutableSetOf<Int>()
            val dynamicExcluded = excludedNameIds.toMutableSet()
            var bestUncertain: NameMatchResult? = null

            var i = 0
            while (i < words.size) {
                var matchedWindow = false
                for (windowSize in min(4, words.size - i) downTo 1) {
                    val segment = words.subList(i, i + windowSize).joinToString(" ")
                    if (windowSize == 1 && isFillerWord(segment)) continue
                    val result = matchSingleSegment(segment, dynamicExcluded)
                    if (result.outcome == RecognitionOutcome.STRONG_MATCH && result.matchedName != null) {
                        val id = result.matchedName.nameId
                        if (matchedIds.add(id)) {
                            strongMatches.add(result)
                            dynamicExcluded.add(id)
                        }
                        i += windowSize
                        matchedWindow = true
                        break
                    } else if (result.outcome == RecognitionOutcome.UNCERTAIN) {
                        if (bestUncertain == null || result.confidence > bestUncertain.confidence) {
                            bestUncertain = result
                        }
                    }
                }
                if (!matchedWindow) {
                    i += 1
                }
            }

            if (strongMatches.isNotEmpty()) return strongMatches
            if (bestUncertain != null) return listOf(bestUncertain)
        }

        return listOf(fullMatch)
    }

    fun matchesTargetName(rawTranscript: String, targetNameId: Int): Boolean {
        val targetEntry = entriesById[targetNameId] ?: return false
        val cleaned = rawTranscript.trim()
        if (cleaned.isEmpty()) return false

        val segments = buildList {
            add(cleaned)
            val words = cleaned.split(Regex("[\\s,،؛;.!?/]+")).filter { it.isNotBlank() }
            if (words.size > 1) {
                for (w in 1..min(4, words.size)) {
                    for (start in 0..(words.size - w)) {
                        add(words.subList(start, start + w).joinToString(" "))
                    }
                }
            }
        }

        for (seg in segments) {
            val score = scoreSegmentAgainstEntry(seg, targetEntry)
            if (score >= STRONG_THRESHOLD) return true
        }
        return false
    }

    fun matchSingleSegment(
        segment: String,
        excludedNameIds: Set<Int> = emptySet()
    ): NameMatchResult {
        val isArabic = containsArabic(segment)
        var bestName: AsmaName? = null
        var bestScore = 0f

        var fallbackExcludedName: AsmaName? = null
        var fallbackExcludedScore = 0f

        for (entry in index) {
            val score = scoreSegmentAgainstEntry(segment, entry, isArabic)
            if (entry.name.nameId in excludedNameIds) {
                if (score > fallbackExcludedScore) {
                    fallbackExcludedScore = score
                    fallbackExcludedName = entry.name
                }
            } else {
                if (score > bestScore) {
                    bestScore = score
                    bestName = entry.name
                }
            }
        }

        if (bestScore < STRONG_THRESHOLD && fallbackExcludedScore >= STRONG_THRESHOLD) {
            bestScore = fallbackExcludedScore
            bestName = fallbackExcludedName
        }

        val outcome = when {
            bestScore >= STRONG_THRESHOLD -> RecognitionOutcome.STRONG_MATCH
            bestScore >= UNCERTAIN_THRESHOLD -> RecognitionOutcome.UNCERTAIN
            else -> RecognitionOutcome.NO_MATCH
        }

        return NameMatchResult(
            matchedName = if (outcome == RecognitionOutcome.NO_MATCH) null else bestName,
            confidence = bestScore.coerceIn(0f, 1f),
            outcome = outcome,
            rawInput = segment
        )
    }

    fun isPrefixOfAnotherUncreditedName(
        rawInput: String,
        matchedNameId: Int,
        excludedNameIds: Set<Int> = emptySet()
    ): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return false
        val isArabic = containsArabic(trimmed)

        if (isArabic) {
            val stem = stripArabicArticle(normalizeArabic(trimmed))
            if (stem.length < 2) return false
            return index.any { entry ->
                entry.name.nameId != matchedNameId &&
                    entry.name.nameId !in excludedNameIds &&
                    entry.arabicStems.any { target ->
                        target.length > stem.length && target.startsWith(stem)
                    }
            }
        } else {
            val stem = stripLatinArticle(normalizeLatin(trimmed))
            if (stem.length < 2) return false
            val pStem = phoneticKey(stem)
            return index.any { entry ->
                entry.name.nameId != matchedNameId &&
                    entry.name.nameId !in excludedNameIds &&
                    (entry.latinStems.any { target ->
                        target.length > stem.length && target.startsWith(stem)
                    } || entry.phoneticStems.any { pTarget ->
                        pTarget.length > pStem.length && pTarget.startsWith(pStem)
                    })
            }
        }
    }

    private fun scoreSegmentAgainstEntry(
        segment: String,
        entry: IndexedEntry,
        isArabic: Boolean = containsArabic(segment)
    ): Float {
        var maxScore = 0f
        if (isArabic) {
            val normFull = normalizeArabic(segment)
            val normStem = stripArabicArticle(normFull)
            if (normStem.length < 2) return 0f
            val phonFull = phoneticArabicKey(normFull)
            val phonStem = phoneticArabicKey(normStem)

            for (target in entry.arabicStems) {
                val score = max(similarity(normFull, target), similarity(normStem, target))
                if (score > maxScore) maxScore = score
            }
            for (pTarget in entry.arabicPhoneticStems) {
                val pScore = max(similarity(phonFull, pTarget), similarity(phonStem, pTarget))
                if (pScore > maxScore) maxScore = pScore
            }
        } else {
            val normFull = normalizeLatin(segment)
            val normStem = stripLatinArticle(normFull)
            if (normStem.length < 2) return 0f
            val phonFull = phoneticKey(normFull)
            val phonStem = phoneticKey(normStem)
            val phonStemNoU = stripTrailingNominativeU(phonStem)

            for (target in entry.latinStems) {
                val directScore = max(similarity(normFull, target), similarity(normStem, target))
                if (directScore > maxScore) maxScore = directScore
            }
            for (pTarget in entry.phoneticStems) {
                val pScore = maxOf(
                    similarity(phonFull, pTarget),
                    similarity(phonStem, pTarget),
                    similarity(phonStemNoU, pTarget)
                )
                if (pScore > maxScore) maxScore = pScore
            }
            if (maxScore < STRONG_THRESHOLD) {
                val skelStem = consonantSkeleton(normStem)
                if (skelStem.length >= 3) {
                    for (sTarget in entry.consonantSkeletons) {
                        if (sTarget.length >= 3) {
                            val sScore = similarity(skelStem, sTarget)
                            if (sScore >= CONSONANT_SKELETON_THRESHOLD && sScore > maxScore) {
                                maxScore = sScore
                            }
                        }
                    }
                }
            }
        }
        return maxScore
    }

    companion object {
        const val STRONG_THRESHOLD = 0.78f
        const val ARABIC_STRONG_THRESHOLD = 0.78f
        const val UNCERTAIN_THRESHOLD = 0.65f
        const val CONSONANT_SKELETON_THRESHOLD = 0.82f

        private val ARABIC_DIACRITICS_REGEX = Regex(
            "[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]"
        )

        private val DEFINITE_ARTICLE_PREFIXES = listOf(
            "ash", "ath", "adh", "al", "ar", "as", "ad", "an", "at", "az", "el", "ul"
        )

        private val FILLER_WORDS = setOf(
            "ya", "allah", "surah", "surat", "al", "ar", "as", "ash", "ad", "an", "at", "az", "the",
            "يا", "الله", "ال", "سوره", "سورة"
        )

        fun containsArabic(text: String): Boolean =
            text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' }

        fun normalizeArabic(input: String): String {
            var s = input.replace(ARABIC_DIACRITICS_REGEX, "")
            s = s.replace('\u0622', '\u0627') // آ -> ا
                .replace('\u0623', '\u0627') // أ -> ا
                .replace('\u0625', '\u0627') // إ -> ا
                .replace('\u0671', '\u0627') // ٱ -> ا
                .replace('\u0649', '\u064A') // ى -> ي
                .replace('\u0629', '\u0647') // ة -> ه
                .replace('\u0624', '\u0648') // ؤ -> و
                .replace('\u0626', '\u064A') // ئ -> ي
                .replace("ﷺ", "")
                .replace(Regex("\\s+"), " ")
                .trim()

            while (true) {
                val stripped = when {
                    s.startsWith("يا ") && s.length > 4 -> s.removePrefix("يا ").trim()
                    s.startsWith("الله ") && s.length > 6 -> s.removePrefix("الله ").trim()
                    s.startsWith("سوره ") && s.length > 6 -> s.removePrefix("سوره ").trim()
                    s.startsWith("سورة ") && s.length > 6 -> s.removePrefix("سورة ").trim()
                    else -> s
                }
                if (stripped == s) break
                s = stripped
            }

            s = s.replace(" ", "")
            if (s.startsWith("يا") && s.length > 3) {
                s = s.removePrefix("يا")
            }
            if (s.startsWith("الله") && s.length > 5) {
                s = s.removePrefix("الله")
            }
            if (s.startsWith("سوره") && s.length > 5) {
                s = s.removePrefix("سوره")
            }
            return s
        }

        fun stripArabicArticle(normalizedArabic: String): String {
            return if (normalizedArabic.startsWith("ال") && normalizedArabic.length > 3) {
                normalizedArabic.removePrefix("ال")
            } else {
                normalizedArabic
            }
        }

        fun phoneticArabicKey(normalizedArabic: String): String {
            return stripArabicArticle(normalizedArabic)
                .replace('\u0636', '\u0632') // ض -> ز
                .replace('\u0638', '\u0632') // ظ -> ز
                .replace('\u0630', '\u0632') // ذ -> ز
                .replace('\u062B', '\u0633') // ث -> س
                .replace(Regex("(.)\\1+"), "$1")
        }

        fun normalizeLatin(input: String): String {
            var s = input.lowercase().trim()
            while (true) {
                val next = when {
                    s.startsWith("ya ") && s.length > 4 -> s.removePrefix("ya ").trim()
                    s.startsWith("surah ") && s.length > 7 -> s.removePrefix("surah ").trim()
                    s.startsWith("surat ") && s.length > 7 -> s.removePrefix("surat ").trim()
                    else -> s
                }
                if (next == s) break
                s = next
            }
            s = s.replace(Regex("[^a-z]"), "")
            if (s.startsWith("ya") && s.length > 5) {
                s = s.removePrefix("ya")
            }
            return s
        }

        fun stripLatinArticle(normalizedLatin: String): String {
            for (prefix in DEFINITE_ARTICLE_PREFIXES) {
                if (normalizedLatin.startsWith(prefix) && normalizedLatin.length > prefix.length + 2) {
                    return normalizedLatin.removePrefix(prefix)
                }
            }
            return normalizedLatin
        }

        fun phoneticKey(latin: String): String {
            val stem = stripLatinArticle(latin)
            val folded = stem
                .replace("ee", "i")
                .replace("oo", "u")
                .replace("aa", "a")
                .replace("ou", "u")
                .replace("ai", "i")
                .replace("kh", "k")
                .replace("gh", "g")
                .replace("dh", "z")
                .replace("zh", "z")
                .replace("th", "s")
                .replace("ph", "f")
                .replace("q", "k")
                .replace("w", "v")
                .replace(Regex("(.)\\1+"), "$1")
            return stripTrailingNominativeU(folded)
        }

        fun consonantSkeleton(latin: String): String {
            val stem = stripLatinArticle(latin)
            val folded = stem
                .replace("kh", "k")
                .replace("gh", "g")
                .replace("dh", "z")
                .replace("zh", "z")
                .replace("th", "s")
                .replace("ph", "f")
                .replace("q", "k")
                .replace("w", "v")
                .replace(Regex("[aeiouy]"), "")
                .replace(Regex("(.)\\1+"), "$1")
            return folded
        }

        fun stripTrailingNominativeU(phoneticStem: String): String {
            return if (phoneticStem.length >= 4 &&
                phoneticStem.endsWith("u") &&
                !phoneticStem.endsWith("fu") &&
                !phoneticStem.endsWith("lu")
            ) {
                phoneticStem.removeSuffix("u")
            } else {
                phoneticStem
            }
        }

        private fun isFillerWord(word: String): Boolean {
            val norm = if (containsArabic(word)) normalizeArabic(word) else normalizeLatin(word)
            return norm in FILLER_WORDS
        }

        fun levenshteinDistance(a: String, b: String): Int {
            if (a == b) return 0
            if (a.isEmpty()) return b.length
            if (b.isEmpty()) return a.length

            var prev = IntArray(b.length + 1) { it }
            var curr = IntArray(b.length + 1)

            for (i in 1..a.length) {
                curr[0] = i
                val ca = a[i - 1]
                for (j in 1..b.length) {
                    val cost = if (ca == b[j - 1]) 0 else 1
                    curr[j] = min(
                        min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                    )
                }
                val tmp = prev
                prev = curr
                curr = tmp
            }
            return prev[b.length]
        }

        fun similarity(a: String, b: String): Float {
            if (a.isEmpty() && b.isEmpty()) return 1f
            val maxLen = max(a.length, b.length)
            if (maxLen == 0) return 0f
            val dist = levenshteinDistance(a, b)
            return (1f - dist.toFloat() / maxLen.toFloat()).coerceIn(0f, 1f)
        }
    }
}
