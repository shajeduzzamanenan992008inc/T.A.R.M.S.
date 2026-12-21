# T.A.R.M.S. — Phase 4: Hybrid AI Engine Implementation

## Overview
Phase 4 integrates the three-layer multilingual intelligence engine directly into the existing T.A.R.M.S. Android command stack (`com.tarms.app`), without replacing working modules, adding duplicate translators/executors, or requiring any paid/cloud API.

## Active End-to-End Pipeline
```
Telegram Update
  → Authorized Chat ID & Replay Validation (CommandValidator.authorizeSender)
  → Hybrid Language Detection (HybridLanguageIdentifier: Script → Banglish Char N-gram LR → ML Kit Offline)
  → Offline Command Understanding (CommandTranslator + HybridSpellingCorrector + phrase normalization)
  → Minimal TTL Conversation Context Follow-up (ConversationContextTracker, 2-minute TTL, command-only)
  → Optional Cloud Fallback (CloudCommandIntelligenceProvider — DISABLED by default, HTTPS-only, minimal payload)
  → Strict Local Schema Validation (CommandIntentSchema.validateAndConvert + CommandValidator.validateAction)
  → Permission Readiness & Native Android Execution (DefaultAndroidActionExecutor)
  → Actual Result Verification & Separate Telegram Response Channel
```

## Key Integrated Components

### Layer 1 — Offline Multilingual Language Detection (`app/src/main/java/com/tarms/app/intelligence/lid/`)
- **`LanguageIdModels.kt`**: Defines 6 labels (`BANGLA`, `BANGLISH`, `ENGLISH`, `MIXED`, `OTHER`, `UNKNOWN`), `MlKitInitStatus` (`UNINITIALIZED`, `READY`, `UNAVAILABLE`), and `modelVersion` on every `LanguageIdResult`.
- **`CharNgramBanglishClassifier.kt`**: Pure-Kotlin character 2–4 n-gram multinomial logistic regression (`banglish-ngram-lr-v2`, 800-feature vocab, `35 KB` Kotlin weights file). Handles `UNKNOWN` (empty/digits/symbols/ultra-short) and Latin-only `MIXED` deadlocks (`MIXED_MIN_CLASS_PROB = 0.38f`, `MIXED_MAX_GAP = 0.08f`, `4+` tokens).
- **`MlKitLanguageIdentifier.kt`**: Wraps `com.google.mlkit:language-id:17.0.6` off the main thread (`Dispatchers.Default`), bounded 128-entry LRU cache, init-status tracking, and graceful degradation when native libraries are absent (e.g., Robolectric/JVM).
- **`HybridLanguageIdentifier.kt`**: Fast Unicode script detector (including Bangla+Latin `MIXED` script detection) → custom Banglish LR model → ML Kit offline cross-check → optional `CloudLanguageFallback` (no-op by default).

### Layer 2 — Offline Banglish & NL Command Understanding (`app/src/main/java/com/tarms/app/intelligence/` & `command/`)
- **`HybridSpellingCorrector.kt`**: Combines Damerau-Levenshtein distance, character 2–3 n-gram Jaccard similarity, Banglish phonetic skeleton matching (with exact-skeleton bonus for `editDist <= 2`), prefix/context bonuses, and conflict-pair guards (`install`↔`uninstall`, `rotation`↔`location`, `lock`↔`look`, `share`↔`start`, `mute`↔`more`, `file`↔`find`). Preserves numbers and proper app names (`spotify`, `bkash`, `discord`, etc.).
- **`CommandIntentSchema.kt`**: Controlled 34-intent whitelist (`ALLOWED_INTENTS`) and strict JSON schema validator producing `{"intent","parameters","language","confidence","requires_confirmation"}`. Rejects unknown intents, out-of-range values, control characters, nested JSON objects/arrays, and prompt-injection payloads. Forces `requiresConfirmation = true` for `UNINSTALL_APP` and `DISCONNECT`.
- **`ConversationContextTracker.kt`**: Stores only the most recent structured `CommandAction` and timestamp (2-minute TTL, zero private phone data). Supports self-correction (`"na chrome kholo"` → `OpenApp("chrome")`), relative follow-ups (`"aro komao"`, `"aro barao"`, `"ektu komao"`), toggle flips, and bare numeric follow-ups. Cleared on TTL expiry, ambiguity, `EmergencyStop`, and `Disconnect`.
- **`CommandTranslator.kt`**: Integrates `HybridSpellingCorrector`, prompt-injection blocking, casual-chat guarding (`"kmn aso"`, `"vlo asi"`, `"how are you"` → `Unknown`), compound/contradictory command blocking (`"wifi on and wifi off"` → `Ambiguous`), notification-shade ordering fix, and `DISCONNECT` (`requiresConfirmation = true`).
- **`AndroidActionExecutor.kt`**: Handles `CommandAction.Disconnect` with an `OWNER_ACTION_REQUIRED` confirmation gate and `setDisconnectHandler(...)` hook wired to `DisconnectTelegramBotUseCase` in `TarmsApplication.onCreate()`.

### Layer 3 — Optional Cloud Intelligence (`app/src/main/java/com/tarms/app/intelligence/cloud/`)
- **`CloudIntelligenceContracts.kt`**: Provider-independent interface, `CloudIntelligenceConfig` (`enabled = false` by default), strict minimal `CloudCommandRequest` (command text, detected language tag, allowed intents only), and exhaustive `CloudProviderResult` covering all failure modes.
- **`OkHttpCloudIntelligenceProvider.kt`**: HTTPS-only enforcement, bounded timeout, sliding-window rate limiter, API key redaction, strict JSON parsing, and local `CommandIntentSchema` validation.

### Dependency Injection & Backwards Compatibility
- **`AppModule.kt`**: Provides disabled-by-default `CloudIntelligenceConfig(enabled = false)` and binds `CloudCommandIntelligenceProvider` to `OkHttpCloudIntelligenceProvider`.
- **`CommandPipeline.kt`**: Preserves the original 5-arg secondary constructor alongside the new `@Inject` constructor and records `languageTag`, `translationSource`, and `requiresConfirmation` on `CommandExecutionRecord`.

## Verification Summary
- `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --console=plain`: **PASSED** (`42` suites, `210` tests, `0` failures, `0` errors, `0` skipped)
- `npm --prefix backend run check && npm --prefix backend test`: **PASSED** (`18/18` tests)
- Secret scan across `app/src/main backend/src scripts/ docs/`: **CLEAN** (`MAIN_SECRET_SCAN_CLEAN`)
- Note: **NOT executed on a physical Android device or emulator** (no emulator/ADB is available in this build container).
