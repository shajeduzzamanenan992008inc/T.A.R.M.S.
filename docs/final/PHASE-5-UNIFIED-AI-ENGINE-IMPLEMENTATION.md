# T.A.R.M.S. — Phase 5 Unified AI Command Engine Implementation

## 1. Honest Engine Disclosure

T.A.R.M.S.'s offline command intelligence engine is **NOT** a neural LLM. It is a deterministic, privacy-isolated, offline-first hybrid pipeline combining:

1. **Unicode Script Detector** (fast path for Bangla script, mixed script, symbols/digits/empty).
2. **Compact Banglish LID Model (`banglish-ngram-lr-v2`)** — character 2–4 n-gram multinomial logistic regression (`800` vocab features, `35 KB` Kotlin weights in `BanglishModelWeights.kt`, trained on `541` deduplicated starter rows — **not** Dakshina).
3. **Offline Google ML Kit Language ID `17.0.6`** (for ambiguous non-Bangla/non-Banglish text).
4. **Deterministic Rule + Hybrid Spelling/Phonetic Parser** (`LocalNaturalLanguageCommandTranslator` + `HybridSpellingCorrector` + `HybridLexicalSemanticScorer`).
5. **TTL Conversation Context Tracker** (`ConversationContextTracker`) for safe follow-ups and self-corrections.
6. **Optional Cloud Fallback Interface** (`CloudCommandIntelligenceProvider`) — **disabled by default** (`enabled = false`).

## 2. Phase 5 Unification Architecture

```text
Incoming Telegram Message
  → TelegramCommandPoller (authoritative direct-Telegram entry point)
  → CommandPipeline
      1. RECEIVED (secret redaction + masked chat ID)
      2. VALIDATING (owner Chat ID auth + replay check — strictly BEFORE LID/AI/cloud)
      3. HybridLanguageIdentifier.identify(text)
      4. CommandTranslator.translateWithLanguage(text, lidResult)
            → CommandUnderstandingResult (rawText, normalizedText, languageTag,
              detectedLanguage, languageConfidence, languageSource, isMixedLanguage,
              modelVersion, translatedCommand, parserSource, needsCloudFallback)
      5. ConversationContextTracker.resolveFollowUp(...) (when eligible)
      6. Optional Cloud Fallback (disabled by default; never called for Prohibited/Ambiguous)
      7. CommandValidator.validateAction(...) (identical rules for offline & cloud)
      8. AndroidActionExecutor.execute(...)
      9. Verified Telegram Reply Channel
```

## 3. Changes Implemented in Phase 5

- **`CommandUnderstandingResult.kt` (new)**: Shared structured output linking `HybridLanguageIdentifier` metadata with `TranslatedCommand`, `parserSource`, `modelVersion`, and caller-controlled `needsCloudFallback`.
- **`HybridLexicalSemanticScorer.kt` (new)**: Real deterministic offline lexical + phonetic scorer over public `ActionSchema` metadata. Replaces `NoOpSemanticCommandScorer` as the default in `OnDeviceAiCommandTranslator` and `AppModule.provideAiCommandTranslator()`. Safety invariants:
  - Scores parameter-free schemas only (never invents app names, percentages, or coordinates).
  - Blocks destructive/high-risk schemas (`UNINSTALL`, `LOCK`, `BACKUP`, `ZIP`, `FILE`, `DELETE`, `REMOVE`, `SWIPE`, `TAP`, `INPUT_TEXT`, `ELEMENT`, `DISCONNECT`).
  - Requires `MIN_SCORE = 0.72f` and `MIN_MARGIN = 0.10f` over runner-up.
- **`CommandTranslator.kt`**:
  - Added `translateWithLanguage(commandText, languageResult): CommandUnderstandingResult` on `CommandTranslator` interface and `LocalNaturalLanguageCommandTranslator`.
  - Added Banglish colloquial variants: `"jalai"` (`TORCH_ON_VERBS`), `"barai"` (`UP_WORDS`), `"komai"` (`DOWN_WORDS`), `"amar"` (`STOP_FILLER_WORDS`).
  - Fixed `parseSearchAppsAction` to filter `DEVICE_WORDS` and Bengali locative particles (`"e"`, `"te"`, `"এ"`, `"তে"`) so `"amar phone e app ta search koro"` returns `CommandAction.Ambiguous` instead of `SearchApps("phone e")`.
- **`CommandPipeline.kt`**:
  - Switched step 3 to `translator.translateWithLanguage(command.text, lidResult)`.
  - Updated all record metadata fields to read `understanding.languageTag`.
  - Updated `shouldInvokeCloudFallback(localCandidate, lidNeedsCloudFallback)` to gate cloud fallback on both confidence and LID uncertainty while never invoking cloud for `Prohibited`, `Ambiguous`, or disabled providers.
  - Preserved `"offline-hybrid-v4"` as the `translationSource` label when `contextResolved == null` and `understanding.parserSource` is the default `"local-deterministic-v3"`.
- **`TelegramCommandCoordinator.kt`**: Documented clearly as the secondary/backend-delivered & manual-poll path while `TarmsApplication → TelegramCommandPoller → CommandPipeline` is the authoritative direct-Telegram polling path.
- **`Phase5UnifiedEngineTest.kt` (new)**: 5 targeted tests verifying all 10 Phase 5 Banglish examples, `translateWithLanguage` metadata propagation, `HybridLexicalSemanticScorer` positive & safety-blocking behavior, zero `BuildConfig` Telegram secrets, and `CommandPipeline` auth-before-LID/cloud gating.

## 4. Measured Metrics (Verified Local JVM)

- **Android Unit + Robolectric Tests**: `43` suites, `215` tests, `0` failures, `0` errors, `0` skipped.
- **Offline Hybrid Benchmark (`Phase4HybridEngineTest`)**: `total=345.54ms`, `avg_per_cmd=0.4319ms`, `model=banglish-ngram-lr-v2`.
- **Banglish LID Model (`scripts/artifacts/banglish_model_v2.json`)**: `800` features, `541` deduplicated samples, `val=80` (`87.5%` acc / `87.0%` macro-F1), `test_train_only=84` (`95.2%` / `95.1%`), `test_train_plus_val=84` (`94.0%` / `94.0%`), `near_duplicate_leaks: {val: 0, test: 0}`.
