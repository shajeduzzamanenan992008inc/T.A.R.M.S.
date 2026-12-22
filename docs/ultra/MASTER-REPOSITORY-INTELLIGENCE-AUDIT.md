# T.A.R.M.S. — Master Repository Intelligence Audit

**Project:** T.A.R.M.S. (*Telegram-based Android Remote Management System*)  
**Founder & Builder:** Shajeduzzaman Enan  
**Package:** `com.tarms.app` | **Version:** `1.0.0` (versionCode `1`)  
**Audit Date:** 2026-12-22  
**Zero Feature Removal Policy:** Strictly enforced (`0` deleted files, `0` disabled features).

## 1. Repository Footprint (Measured)

| Area | Count / Status | Notes |
| --- | --- | --- |
| Main Kotlin source files (`app/src/main/java/com/tarms/app`) | `181` files | Across 14 packages + `TarmsApplication.kt` |
| Android unit / Robolectric test files (`app/src/test/java/com/tarms/app`) | `57` files | Plus new evolution test suites added in Phases B–H |
| Compose UI screen modules (`presentation/screens/*`) | `21` subdirectories | Preserved intact |
| Backend Node.js service (`backend/`) | `13` src modules, `3` SQL migrations, `6` test files | Baseline: `20/20` tests PASS |
| Telegram Mini App (`mini-app/`) | `index.html`, `app.js`, `styles.css`, `verify.mjs`, `2` official assets | Baseline: `MINI_APP_VERIFY_PASS (assets=2)` |
| Previous Ultra reports (`docs/ultra/`) | `43` files | All B00–B23 & Telegram Ultra reports preserved |
| Git metadata (`.git`) | Absent in workspace | `SKIPPED_BY_OWNER` |

## 2. Core Architecture Layers

- **Application Entry:** `TarmsApplication.kt` initializes `TelegramConnectionRepository`, observes connection state to drive the single authoritative `TelegramCommandPoller`, attaches `DisconnectTelegramBotUseCase`, and observes `PackageInstallOutcomeTracker`.
- **Command & Telegram Layer (`command/`):** `CommandModels.kt`, `CommandTranslator.kt`, `CommandValidator.kt`, `CommandPipeline.kt`, `AndroidActionExecutor.kt`, `TelegramCommandPoller.kt`, `TelegramMessageTemplates.kt`, `TelegramBotIdentityService.kt`, `TelegramVoiceCommandReceiver.kt`, `PackageInstallOutcomeTracker.kt`.
- **AI Intelligence Layer (`intelligence/`):** `CommandIntentSchema.kt`, `CommandNormalizer.kt`, `CommandTranslationModels.kt`, `CommandUnderstandingResult.kt`, `ConversationContextTracker.kt`, `HybridLexicalSemanticScorer.kt`, `HybridSpellingCorrector.kt`, `OnDeviceAiCommandTranslator.kt`, `cloud/` (disabled by default, HTTPS-only), `lid/` (ML Kit + char n-gram Banglish classifier).
- **Voice Layer (`voice/`):** `SpeechRecognitionEngine.kt`, `TextToSpeechEngine.kt`, `VoiceIntelligenceController.kt`, `VoiceModels.kt` — routes finalized speech into the same command pipeline.
- **Control & Remote Layer (`control/`):** `TarmsAccessibilityService.kt` (`canRetrieveWindowContent = false`), `TarmsDeviceAdminReceiver.kt`, `controllers/` (`DeviceModeController`, `PhoneCallController`, etc.), `capture/` (`DeviceCaptureManager`, `MicrophoneRecorderManager`), `delivery/` (`TelegramCommandCoordinator`, `BackendDeliveredCommandBus`), `dispatch/`, `ledger/`, `registry/`, `validation/`.
- **Temporal Intelligence (`temporal/`):** `TemporalActionController`, `TemporalAlarmAndCalendarLauncher`, `TemporalConversationContext`, `TemporalInterpreter`, `TemporalModels`, `TemporalNotificationAndWorker`, `TemporalStore`.
- **Security & Networking (`security/`, `networking/`):** Keystore-backed `TelegramCredentialVault`, `SecurityValidator` (constant-time comparisons, secret redaction, bot-token regex), Retrofit/OkHttp with HTTPS enforcement and release `Level.NONE` logging, WebRTC media engine.
- **Android Permissions (`AndroidManifest.xml`):** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `RECORD_AUDIO`, `CAMERA`, `CALL_PHONE`, `ANSWER_PHONE_CALLS`, `RECEIVE_BOOT_COMPLETED`. No broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` absent).

## 3. Baseline Verification Before Phase B Edits

| Check | Result |
| --- | --- |
| `node mini-app/verify.mjs` | PASS (`MINI_APP_VERIFY_PASS (assets=2)`) |
| `node --test backend/test/*.test.js` | PASS (`20/20`, `0` fail) |
| Last recorded Android targeted suite (`TelegramVoiceCommandReceiverTest` + 5 suites) | PASS (`BUILD SUCCESSFUL`) |
| Last recorded `compile_applet` | PASS (`Build succeeded - the applet is compiled`) |

## 4. Confirmed Defects Found (vs. Hypotheses)

| ID | Finding | Status | Severity | Plan |
| --- | --- | --- | --- | --- |
| D1 | `TelegramCommandPoller.handleIncomingMessage()` validates `msg.chat.id` but does not reject non-private chat types (`group`/`supergroup`/`channel`) or verify `msg.from?.id` matches owner. | **CONFIRMED** | HIGH | Fix in Phase B with constant-time `isAuthorizedMessageSender()` |
| D2 | `TelegramCommandCoordinator.pollDirectTelegramOnce()` accepts messages without checking `msg.chat.type == "private"` or `msg.from?.id == owner` before forwarding to `actionDispatcher`. | **CONFIRMED** | HIGH | Fix in Phase B with constant-time `isAuthorizedDirectSender()` |
| D3 | `TelegramCommandPoller.pollOnce()` is not guarded by a `Mutex`, allowing overlapping background loop + manual refresh `getUpdates` calls. | **CONFIRMED** | MEDIUM | Fix in Phase B (`pollMutex.withLock`) |
| D4 | `CommandIntelligenceViewModel.pollTelegramNow()` always calls `telegramCommandCoordinator.pollDirectTelegramOnce()` even when the authoritative `TelegramCommandPoller` owns direct Telegram polling. | **CONFIRMED** | MEDIUM | Fix in Phase B: route manual refresh through `TelegramCommandPoller.pollOnce()` when direct poller is connected, keeping coordinator fallback intact |
| D5 | ConsentPolicy / Accessibility gesture mismatch. | **SKIPPED_BY_OWNER** | N/A | Explicitly preserved per directive; remote gestures remain enabled |
| D6 | External production blockers (signing keystore, live Telegram API, BotFather, Mini App HTTPS hosting, physical device QA, Git metadata). | **SKIPPED_BY_OWNER** | N/A | Explicitly excluded by owner |

## 5. Status Key

Every report distinguishes: `IMPLEMENTED_AND_TESTED`, `IMPLEMENTED_NOT_FULLY_TESTED`, `EXISTING_AND_PRESERVED`, `NOT_IMPLEMENTED`, `NOT_RUN`, `SKIPPED_BY_OWNER`, `BLOCKED_WITH_REASON`.
