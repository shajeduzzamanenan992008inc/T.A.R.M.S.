package com.tarms.app.intelligence

import java.util.Locale
import kotlin.math.abs

/**
 * Hybrid spelling corrector for English + Banglish remote-control commands.
 *
 * Combines:
 * 1. Damerau-Levenshtein distance (catches adjacent transpositions like `blutooth`, `roation`, `voluem`).
 * 2. Character 2-3 n-gram Jaccard similarity.
 * 3. Banglish phonetic skeleton similarity (handles `ph/f`, `bh/b`, `kh/k`, `sh/s`, `ee/i`, `oo/u`, `z/j`).
 * 4. Token-length & conflict-pair guards (prevents `install`<->`uninstall`, `rotation`<->`location`,
 *    `on`<->`off`, and protects numeric tokens and unknown proper app names).
 */
class HybridSpellingCorrector(
    private val vocabulary: Set<String> = DEFAULT_COMMAND_VOCABULARY,
    private val appVocabulary: Set<String> = DEFAULT_APP_VOCABULARY,
) {
    private val vocabEntries: List<VocabEntry> = (vocabulary + appVocabulary)
        .filter { it.length >= MIN_TOKEN_LENGTH && isAsciiWord(it) }
        .distinct()
        .map { buildEntry(it) }

    /**
     * Result of correcting a single token, exposing the combined score for evaluation/logging.
     */
    data class CorrectionResult(
        val original: String,
        val corrected: String,
        val score: Float,
        val wasModified: Boolean,
    )

    fun correctToken(rawToken: String, contextTokens: Set<String> = emptySet()): CorrectionResult {
        val lower = rawToken.lowercase(Locale.ROOT)
        // Protect exact known words, short tokens, numbers, and non-ASCII (e.g., Bangla script).
        if (lower.length < MIN_TOKEN_LENGTH ||
            !isAsciiWord(lower) ||
            lower in vocabulary ||
            lower in appVocabulary ||
            lower in PROTECTED_EXACT_TOKENS
        ) {
            return CorrectionResult(original = rawToken, corrected = lower, score = 1f, wasModified = false)
        }

        // Collapse elongated vowels/consonants first (e.g., "voluuuume" -> "volume").
        val collapsed = REPEATED_CHAR_REGEX.replace(lower, "$1")
        if (collapsed in vocabulary || collapsed in appVocabulary) {
            return CorrectionResult(
                original = rawToken,
                corrected = collapsed,
                score = 0.98f,
                wasModified = collapsed != lower,
            )
        }

        val queryEntry = buildEntry(collapsed)
        var bestEntry: VocabEntry? = null
        var bestScore = 0f
        var secondBestScore = 0f

        for (candidate in vocabEntries) {
            if (isForbiddenPair(collapsed, candidate.word)) continue
            val lenDiff = abs(collapsed.length - candidate.word.length)
            val maxAllowedLenDiff = if (maxOf(collapsed.length, candidate.word.length) >= 8) 3 else 2
            if (lenDiff > maxAllowedLenDiff) continue

            val score = computeSimilarity(queryEntry, candidate, contextTokens)
            if (score > bestScore) {
                secondBestScore = bestScore
                bestScore = score
                bestEntry = candidate
            } else if (score > secondBestScore) {
                secondBestScore = score
            }
        }

        val candidate = bestEntry ?: return CorrectionResult(rawToken, collapsed, 0f, false)
        val marginOk = (bestScore - secondBestScore) >= MIN_CONFIDENCE_MARGIN || bestScore >= HIGH_CONFIDENCE_BYPASS_MARGIN
        return if (bestScore >= MIN_ACCEPT_SCORE && marginOk) {
            CorrectionResult(
                original = rawToken,
                corrected = candidate.word,
                score = bestScore,
                wasModified = candidate.word != lower,
            )
        } else {
            // Preserve unknown proper app names / words honestly instead of forcing wrong edits.
            CorrectionResult(original = rawToken, corrected = collapsed, score = bestScore, wasModified = collapsed != lower)
        }
    }

    fun correctTokens(tokens: List<String>): List<String> {
        if (tokens.isEmpty()) return emptyList()
        val lowerSet = tokens.map { it.lowercase(Locale.ROOT) }.toSet()
        return tokens.map { tok -> correctToken(tok, lowerSet).corrected }
    }

    fun computeScore(rawA: String, rawB: String): Float {
        val a = buildEntry(rawA.lowercase(Locale.ROOT))
        val b = buildEntry(rawB.lowercase(Locale.ROOT))
        return computeSimilarity(a, b, emptySet())
    }

    private fun computeSimilarity(
        query: VocabEntry,
        candidate: VocabEntry,
        contextTokens: Set<String>,
    ): Float {
        val maxLen = maxOf(query.word.length, candidate.word.length).coerceAtLeast(1)
        val editDist = damerauLevenshtein(query.word, candidate.word)
        val editSim = 1f - (editDist.toFloat() / maxLen.toFloat())

        val ngramSim = jaccardSimilarity(query.ngrams, candidate.ngrams)

        val phoneticMax = maxOf(query.phonetic.length, candidate.phonetic.length).coerceAtLeast(1)
        val phoneticDist = damerauLevenshtein(query.phonetic, candidate.phonetic)
        val phoneticSim = 1f - (phoneticDist.toFloat() / phoneticMax.toFloat())

        val prefixBonus = if (query.word.length >= 2 && candidate.word.length >= 2 &&
            query.word.substring(0, 2) == candidate.word.substring(0, 2)
        ) {
            0.05f
        } else {
            0f
        }

        val contextBonus = if (contextTokens.isNotEmpty() && candidate.word in CONTEXT_BOOST_MAP) {
            val cues = CONTEXT_BOOST_MAP[candidate.word].orEmpty()
            if (contextTokens.any { it in cues }) 0.04f else 0f
        } else {
            0f
        }

        val phoneticBonus = if (query.phonetic == candidate.phonetic && editDist <= 2) 0.14f else 0f

        val weighted = 0.42f * editSim + 0.30f * ngramSim + 0.28f * phoneticSim + prefixBonus + contextBonus + phoneticBonus
        return weighted.coerceIn(0f, 1f)
    }

    private fun isForbiddenPair(a: String, b: String): Boolean {
        for ((x, y) in FORBIDDEN_CONFUSION_PAIRS) {
            if ((a.startsWith(x) && b.startsWith(y)) || (a.startsWith(y) && b.startsWith(x))) {
                return true
            }
        }
        return false
    }

    internal fun phoneticKey(raw: String): String {
        var s = raw.lowercase(Locale.ROOT)
        s = s.replace("ph", "f")
            .replace("bh", "b")
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("chh", "c")
            .replace("sh", "s")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("ck", "k")
            .replace("qu", "k")
            .replace("ee", "i")
            .replace("ii", "i")
            .replace("oo", "u")
            .replace("uu", "u")
            .replace("ai", "i")
            .replace("ay", "i")
            .replace("y", "i")
            .replace("w", "o")
            .replace("z", "j")
            .replace("v", "b")
        // Collapse consecutive duplicates.
        val sb = StringBuilder(s.length)
        var prev = '\u0000'
        for (ch in s) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    internal fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost,
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = minOf(value, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = value
            }
        }
        return dp[m][n]
    }

    private fun extractCharNgrams(word: String): Set<String> {
        val padded = "<$word>"
        val set = LinkedHashSet<String>()
        for (k in 2..3) {
            if (padded.length < k) continue
            for (i in 0..padded.length - k) {
                set.add(padded.substring(i, i + k))
            }
        }
        return set
    }

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        var intersection = 0
        for (item in a) {
            if (item in b) intersection++
        }
        val union = a.size + b.size - intersection
        return if (union > 0) intersection.toFloat() / union.toFloat() else 0f
    }

    private fun buildEntry(word: String): VocabEntry = VocabEntry(
        word = word,
        phonetic = phoneticKey(word),
        ngrams = extractCharNgrams(word),
    )

    private fun isAsciiWord(s: String): Boolean = s.isNotEmpty() && s.all { it in 'a'..'z' }

    private data class VocabEntry(
        val word: String,
        val phonetic: String,
        val ngrams: Set<String>,
    )

    companion object {
        const val MIN_TOKEN_LENGTH = 4
        const val MIN_ACCEPT_SCORE = 0.72f
        const val MIN_CONFIDENCE_MARGIN = 0.05f
        const val HIGH_CONFIDENCE_BYPASS_MARGIN = 0.90f

        private val REPEATED_CHAR_REGEX = Regex("""([a-z])\1{2,}""")

        private val FORBIDDEN_CONFUSION_PAIRS = listOf(
            "install" to "uninst",
            "rotat" to "locat",
            "lock" to "look",
            "share" to "start",
            "mute" to "more",
            "file" to "find",
        )

        private val PROTECTED_EXACT_TOKENS = setOf(
            "on", "off", "up", "down", "open", "close", "stop", "start", "mute", "unmute",
            "install", "uninstall", "remove", "delete", "search", "find", "lock", "back", "home",
            "yes", "no", "na", "aro", "ektu", "more", "less", "and", "or", "then",
            // Common regional / global app names that shouldn't be mutated into system words.
            "spotify", "discord", "snapchat", "netflix", "bkash", "nagad", "daraz", "pathao",
            "uber", "tiktok", "zoom", "meet", "slack", "notion", "reddit", "pinterest",
            "twitter", "linkedin", "viber", "imo", "shareit", "mxplayer", "vlc",
        )

        private val CONTEXT_BOOST_MAP = mapOf(
            "bluetooth" to setOf("on", "off", "enable", "disable", "chalu", "bondho", "settings"),
            "wifi" to setOf("on", "off", "enable", "disable", "chalu", "bondho", "settings"),
            "volume" to setOf("up", "down", "mute", "unmute", "barao", "komao", "percent"),
            "brightness" to setOf("up", "down", "dim", "barao", "komao", "percent"),
            "flashlight" to setOf("on", "off", "jalao", "nibhao", "chalu", "bondho"),
            "rotation" to setOf("auto", "on", "off", "chalu", "bondho"),
            "uninstall" to setOf("app", "koro", "korte", "chai"),
            "battery" to setOf("status", "check", "percent", "charge", "koto"),
            "storage" to setOf("status", "check", "space", "memory"),
        )

        val DEFAULT_COMMAND_VOCABULARY = setOf(
            "bluetooth", "wifi", "volume", "brightness", "flashlight", "torch",
            "rotation", "rotate", "screen", "share", "sharing", "battery", "storage",
            "diagnostics", "status", "settings", "setting", "permission", "permissions",
            "connection", "history", "emergency", "repeat", "uninstall", "install",
            "installed", "download", "search", "open", "opened", "close", "enable", "disable",
            "increase", "decrease", "mute", "unmute", "silent", "ringtone",
            "notification", "notifications", "alarm", "media", "airplane", "hotspot",
            "display", "sound", "accessibility", "recents", "recent", "home", "back",
            "lock", "scroll", "swipe", "press", "timeout", "disconnect", "logout", "unlink",
            "apps", "app", "show", "list", "check", "quick", "panel", "shade",
            "commands", "command", "details", "detail", "minutes", "seconds", "hours",
            "mobile", "data", "dark", "mode", "auto", "play", "store", "phone", "device",
            // Banglish core words
            "koro", "kholo", "bondho", "chalu", "jalao", "nibhao", "barao", "komao",
            "khuje", "dekhao", "obostha", "ager", "abar", "shuru", "thamao", "percent",
            "pechone", "upore", "niche", "bame", "dane",
        )

        val DEFAULT_APP_VOCABULARY = setOf(
            "youtube", "chrome", "whatsapp", "facebook", "instagram", "telegram",
            "gmail", "camera", "calculator", "calendar", "maps", "playstore",
        )

        val Default = HybridSpellingCorrector()
    }
}
