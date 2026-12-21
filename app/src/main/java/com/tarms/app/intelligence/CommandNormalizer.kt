package com.tarms.app.intelligence

import com.tarms.app.intelligence.lid.DetectedLanguage
import com.tarms.app.intelligence.lid.HybridLanguageIdentifier
import java.text.Normalizer
import java.util.Locale

data class NormalizedCommand(
    val rawText: String,
    val cleanedText: String,
    val canonicalText: String,
    val tokens: List<String>,
    val detectedLanguage: CommandLanguageHint,
    val numbers: List<Int>,
    val quotedStrings: List<String>,
)

/**
 * Pure multilingual normalizer for English, Bangla (বাংলা), and Banglish commands.
 * Converts Bengali digits to ASCII, detects language cues, strips conversational suffixes,
 * and maps common Bangla/Banglish words into canonical intent tokens while keeping raw targets intact.
 */
object CommandNormalizer {

    private val BENGALI_CHAR_REGEX = Regex("[\\u0980-\\u09FF]")
    private val QUOTED_REGEX = Regex("[\"“”'‘’]([^\"“”'‘’]+)[\"“”'‘’]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val TRAILING_PUNCT_REGEX = Regex("[.,!?;:।]+$")

    private val BANGLISH_CUES = setOf(
        "koro", "kore", "dao", "de", "dekhao", "dekho", "khulo", "bondho", "chalu",
        "onno", "barao", "komao", "cheque", "korenao", "jao", "asho", "likho",
        "pathao", "ache", "naki", "ki", "korede", "kor",
    )

    private val DIGIT_MAP = mapOf(
        '০' to '0',
        '১' to '1',
        '২' to '2',
        '৩' to '3',
        '৪' to '4',
        '৫' to '5',
        '৬' to '6',
        '৭' to '7',
        '৮' to '8',
        '৯' to '9',
    )

    private val CANONICAL_REPLACEMENTS: List<Pair<Regex, String>> = listOf(
        // Multi-word English / Bangla / Banglish phrases first
        Regex("ওয়াই-ফাই|ওয়াইফাই|ওয়াই-ফাই|ওয়াইফাই|wi-fi|wi\\s+fi") to "wifi",
        Regex("স্ক্রিন\\s*শেয়ার|স্ক্রিন\\s*শেয়ার|স্ক্রিনশেয়ার|screen\\s*sharing|screen\\s*share") to "screenshare",
        Regex("স্ক্রিন\\s*টাইমআউট|screen\\s*timeout|display\\s*timeout") to "screentimeout",
        Regex("অ্যাপ\\s*ইনফো|অ্যাপ\\s*ডিটেইলস|app\\s*info|app\\s*details") to "appdetails",
        Regex("অ্যাপ\\s*পারমিশন|app\\s*permissions?|পারমিশন") to "permissions",
        Regex("ইনস্টল\\s*করা\\s*অ্যাপ|ইন্সটল্ড\\s*অ্যাপ|installed\\s*apps?") to "installedapps",
        Regex("এয়ারপ্লেন\\s*মোড|এয়ারপ্লেন\\s*মোড|airplane\\s*mode|flight\\s*mode") to "airplane",
        Regex("অ্যাক্সেসিবিলিটি|accessibility") to "accessibility",
        Regex("ফাইল\\s*পিকার|সিলেক্ট\\s*ফাইল|file\\s*picker") to "filepicker",
        Regex("অথরাইজড\\s*ফাইল|authorized\\s*files?|selected\\s*files?") to "authorizedfiles",
        Regex("করে\\s*দাও|kore\\s*dao|করে\\s*দিন|kore\\s*din|দয়া\\s*করে|please") to "",

        // Bangla vocabulary (no ASCII \b needed since Bengali codepoints are unambiguous)
        Regex("ব্লুটুথ") to "bluetooth",
        Regex("ভলিউম|শব্দ|আওয়াজ|আওয়াজ|সাউন্ড") to "volume",
        Regex("ব্রাইটনেস|উজ্জ্বলতা|আলো") to "brightness",
        Regex("ফোন|মোবাইল|ডিভাইস") to "device",
        Regex("স্ক্রিন|পর্দা") to "screen",
        Regex("তালা|লক") to "lock",
        Regex("সেটিংস|সেটিং") to "settings",
        Regex("অ্যাপস|অ্যাপ্লিকেশন|অ্যাপ") to "app",
        Regex("ব্যাটারি|চার্জ") to "battery",
        Regex("স্টোরেজ") to "storage",
        Regex("র‍্যাম|র্যাম") to "memory",
        Regex("নেটওয়ার্ক|নেটওয়ার্ক|ইন্টারনেট") to "network",
        Regex("ডায়াগনস্টিকস|ডায়াগনস্টিকস|হেলথ") to "diagnostics",
        Regex("আনইনস্টল|আনইন্সটল|মুছে\\s*ফেলো") to "uninstall",
        Regex("ইনস্টল|ইন্সটল") to "installed",
        Regex("ফাইলগুলো|ফাইল") to "file",
        Regex("জিপ") to "zip",
        Regex("ব্যাকআপ") to "backup",
        Regex("চালু|অন") to "on",
        Regex("বন্ধ|অফ") to "off",
        Regex("খোলো|খুলে\\s*দাও|দেখাও") to "open",
        Regex("চেক|পরীক্ষা|দেখো|কত") to "check",
        Regex("বাড়াও|বাড়াও|বেশি") to "increase",
        Regex("কমাও|কম") to "decrease",
        Regex("মিউট|নিঃশব্দ") to "mute",
        Regex("স্ক্রল") to "scroll",
        Regex("নিচে|নীচে") to "down",
        Regex("উপরে|উপর") to "up",
        Regex("পেছনে|ব্যাক") to "back",
        Regex("হোম") to "home",
        Regex("ট্যাপ|ক্লিক") to "tap",
        Regex("সোয়াইপ|সোয়াইপ") to "swipe",
        Regex("লিখো|টাইপ") to "type",
        Regex("করো|কর") to "set",
        Regex("শতাংশ|পার্সেন্ট") to "%",
        Regex("সেকেন্ডে|সেকেন্ড") to "seconds",
        Regex("মিনিট") to "minutes",

        // English & Banglish ASCII word-boundary synonyms
        Regex("\\b(blutooth|bt)\\b") to "bluetooth",
        Regex("\\b(sound|audio)\\b") to "volume",
        Regex("\\b(phone|mobile)\\b") to "device",
        Regex("\\b(display)\\b") to "screen",
        Regex("\\b(setting)\\b") to "settings",
        Regex("\\b(apps|application)\\b") to "app",
        Regex("\\b(space)\\b") to "storage",
        Regex("\\b(ram)\\b") to "memory",
        Regex("\\b(internet|connectivity)\\b") to "network",
        Regex("\\b(health|status)\\b") to "diagnostics",
        Regex("\\b(remove)\\b") to "uninstall",
        Regex("\\b(files)\\b") to "file",
        Regex("\\b(compress|archive)\\b") to "zip",
        Regex("\\b(export)\\b") to "backup",
        Regex("\\b(enable|turn\\s*on|switch\\s*on|start|chalu)\\b") to "on",
        Regex("\\b(disable|turn\\s*off|switch\\s*off|stop|bondho)\\b") to "off",
        Regex("\\b(khulo|launch|dekho|show|dekhao)\\b") to "open",
        Regex("\\b(inspect|verify|koto)\\b") to "check",
        Regex("\\b(barao|increase|raise)\\b") to "increase",
        Regex("\\b(komao|decrease|lower|reduce)\\b") to "decrease",
        Regex("\\b(silent)\\b") to "mute",
        Regex("\\b(niche)\\b") to "down",
        Regex("\\b(upore)\\b") to "up",
        Regex("\\b(click|press)\\b") to "tap",
        Regex("\\b(likho|enter|input)\\b") to "type",
        Regex("\\b(koro|kore|make|do)\\b") to "set",
        Regex("\\b(percent|pct)\\b") to "%",
        Regex("\\b(second|sec|s)\\b") to "seconds",
        Regex("\\b(minute|min|m)\\b") to "minutes",
    )

    fun normalize(
        rawText: String,
        languageHint: CommandLanguageHint = CommandLanguageHint.AUTO,
    ): NormalizedCommand {
        val nfc = Normalizer.normalize(rawText, Normalizer.Form.NFC)
        val asciiDigits = buildString(nfc.length) {
            nfc.forEach { ch -> append(DIGIT_MAP[ch] ?: ch) }
        }
        val quoted = QUOTED_REGEX.findAll(asciiDigits).map { it.groupValues[1].trim() }.toList()
        val hasBangla = BENGALI_CHAR_REGEX.containsMatchIn(asciiDigits)

        val cleaned = asciiDigits
            .trim()
            .replace(TRAILING_PUNCT_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .lowercase(Locale.ROOT)

        val rawWords = cleaned.split(' ').filter { it.isNotBlank() }
        val detectedLang = when {
            languageHint != CommandLanguageHint.AUTO -> languageHint
            hasBangla -> CommandLanguageHint.BANGLA
            rawWords.any { it in BANGLISH_CUES } -> CommandLanguageHint.BANGLISH
            else -> {
                val lid = HybridLanguageIdentifier.LocalOnly.identifyLocal(cleaned)
                when (lid.language) {
                    DetectedLanguage.BANGLA -> CommandLanguageHint.BANGLA
                    DetectedLanguage.BANGLISH -> if (lid.confidence >= HybridLanguageIdentifier.BANGLISH_ACCEPT_THRESHOLD) {
                        CommandLanguageHint.BANGLISH
                    } else {
                        CommandLanguageHint.ENGLISH
                    }
                    else -> CommandLanguageHint.ENGLISH
                }
            }
        }

        var canonical = cleaned
        for ((pattern, replacement) in CANONICAL_REPLACEMENTS) {
            canonical = pattern.replace(canonical, replacement)
        }
        canonical = canonical
            .replace(Regex("(\\d+)\\s*%"), "$1%")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

        val numbers = Regex("\\d+").findAll(canonical).mapNotNull {
            it.value.toIntOrNull()
        }.toList()

        val tokens = canonical.split(' ').filter { it.isNotBlank() }

        return NormalizedCommand(
            rawText = rawText,
            cleanedText = cleaned,
            canonicalText = canonical,
            tokens = tokens,
            detectedLanguage = detectedLang,
            numbers = numbers,
            quotedStrings = quoted,
        )
    }
}
