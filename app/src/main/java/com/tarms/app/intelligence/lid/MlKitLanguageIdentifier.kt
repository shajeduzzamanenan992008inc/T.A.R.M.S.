package com.tarms.app.intelligence.lid

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.languageid.LanguageIdentifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Offline Google ML Kit Language ID wrapper (bundled ~900 KB model, 100+ native scripts).
 *
 * Guarantees:
 * - Runs off the main thread on [Dispatchers.Default].
 * - Uses a bounded LRU cache to avoid redundant native calls on repeated short phrases.
 * - Tracks initialization health via [initStatus] and degrades cleanly to `null` when
 *   native libraries are unavailable (e.g., plain JVM/Robolectric tests).
 * - Note: ML Kit does NOT identify romanized Bengali (Banglish), so [HybridLanguageIdentifier]
 *   pairs this with [CharNgramBanglishClassifier].
 */
@Singleton
class MlKitLanguageIdentifier @Inject constructor() : NativeScriptLanguageIdentifier {

    @Volatile
    private var status: MlKitInitStatus = MlKitInitStatus.UNINITIALIZED

    override val initStatus: MlKitInitStatus
        get() = status

    @Volatile
    private var cachedClient: LanguageIdentifier? = null

    private val clientLock = Any()

    private val cacheLock = Any()
    private val resultCache = object : LinkedHashMap<String, MlKitLanguageCandidate?>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MlKitLanguageCandidate?>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private fun obtainClient(): LanguageIdentifier? {
        cachedClient?.let { return it }
        if (status == MlKitInitStatus.UNAVAILABLE) return null
        return synchronized(clientLock) {
            cachedClient?.let { return it }
            if (status == MlKitInitStatus.UNAVAILABLE) return null
            try {
                LanguageIdentification.getClient(
                    LanguageIdentificationOptions.Builder()
                        .setConfidenceThreshold(MIN_REPORT_CONFIDENCE)
                        .build(),
                ).also {
                    cachedClient = it
                    status = MlKitInitStatus.READY
                }
            } catch (_: Throwable) {
                status = MlKitInitStatus.UNAVAILABLE
                null
            }
        }
    }

    override suspend fun identify(text: String): MlKitLanguageCandidate? {
        val sample = text.trim()
        if (sample.length < MIN_INPUT_LENGTH) return null
        val cacheKey = sample.lowercase(Locale.ROOT)

        synchronized(cacheLock) {
            if (resultCache.containsKey(cacheKey)) {
                return resultCache[cacheKey]
            }
        }

        return withContext(Dispatchers.Default) {
            val client = obtainClient() ?: return@withContext null
            val candidate = try {
                suspendCancellableCoroutine<MlKitLanguageCandidate?> { cont ->
                    client.identifyPossibleLanguages(sample)
                        .addOnSuccessListener { candidates ->
                            val top = candidates.firstOrNull { it.languageTag != UNDETERMINED_TAG }
                            if (cont.isActive) {
                                cont.resume(
                                    top?.let {
                                        MlKitLanguageCandidate(
                                            languageTag = it.languageTag,
                                            confidence = it.confidence,
                                        )
                                    },
                                )
                            }
                        }
                        .addOnFailureListener {
                            if (cont.isActive) {
                                cont.resume(null)
                            }
                        }
                }
            } catch (_: Throwable) {
                status = MlKitInitStatus.UNAVAILABLE
                null
            }

            if (status == MlKitInitStatus.READY) {
                synchronized(cacheLock) {
                    resultCache[cacheKey] = candidate
                }
            }
            candidate
        }
    }

    fun close() {
        synchronized(clientLock) {
            runCatching { cachedClient?.close() }
            cachedClient = null
            if (status == MlKitInitStatus.READY) {
                status = MlKitInitStatus.UNINITIALIZED
            }
        }
        synchronized(cacheLock) {
            resultCache.clear()
        }
    }

    companion object {
        const val MIN_REPORT_CONFIDENCE = 0.25f
        const val UNDETERMINED_TAG = "und"
        const val MIN_INPUT_LENGTH = 2
        const val MAX_CACHE_ENTRIES = 128
    }
}
