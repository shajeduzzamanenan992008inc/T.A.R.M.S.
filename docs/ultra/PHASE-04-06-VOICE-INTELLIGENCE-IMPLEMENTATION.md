# T.A.R.M.S. ULTRA — Phase 04/06: Voice Intelligence Implementation

**Date:** 2026-12-21  
**Status:** Implemented & verified via JVM/Robolectric unit tests, debug APK build, lint, and secret scan. Real-device microphone/TTS QA remains unverified (no emulator, microphone, or attached Android device in this container).

## 1. Summary of Changes

### Manifest & Package Visibility
- `/app/src/main/AndroidManifest.xml`
  - Added `<uses-permission android:name="android.permission.RECORD_AUDIO" />` (requested strictly at runtime upon explicit user action; no background or hidden recording).
  - Added `<queries>` intents for `android.speech.RecognitionService` and `android.intent.action.TTS_SERVICE` for Android 11+ package visibility.
  - Preserved `canRetrieveWindowContent="false"`, `allowBackup="false"`, and `usesCleartextTraffic="false"`.

### Voice Intelligence Package (`com.tarms.app.voice`)
- `/app/src/main/java/com/tarms/app/voice/VoiceModels.kt`
  - Defines `VoiceLanguageOption` (`AUTO`, `BANGLA` `bn-BD`, `BANGLISH` `en-IN` with Latin normalization note, `ENGLISH` `en-US`), `VoiceSessionState`, `VoiceMode` (`PUSH_TO_TALK`, `CONTINUOUS`), `SpeechErrorCode`, `SpeechRecognitionEvent`, `TtsCapabilities`, `TtsEvent`, and `VoiceUiState`.
  - Includes explicit honest offline notes acknowledging that offline Bangla/Banglish recognition depends on installed vendor recognizer packs.
- `/app/src/main/java/com/tarms/app/voice/SpeechRecognitionEngine.kt`
  - Pure-Kotlin `SpeechRecognitionEngine` interface + `@Singleton` `AndroidSpeechRecognitionEngine` wrapper over Android `SpeechRecognizer`.
  - Main-thread lifecycle handling, `RecognitionListener` callbacks (`onReadyForSpeech`, `onRmsChanged`, `onPartialResults`, `onResults` with `CONFIDENCE_SCORES`, `onError` mapping, `onEndOfSpeech`), bounded 18s session timeout, cancel, and `destroy()` cleanup.
- `/app/src/main/java/com/tarms/app/voice/TextToSpeechEngine.kt`
  - Pure-Kotlin `TextToSpeechEngine` interface + `@Singleton` `AndroidTextToSpeechEngine` wrapper over Android `TextToSpeech`.
  - Lazy on-demand initialization, runtime `bn-BD`/`bn-IN` and `en-US`/`en` voice pack detection, speech rate & pitch clamping, queue/interrupt handling, `UtteranceProgressListener` callbacks, error reporting, and `shutdown()` cleanup.
- `/app/src/main/java/com/tarms/app/voice/VoiceIntelligenceController.kt`
  - `@Singleton` orchestrator coordinating explicit user-initiated voice sessions using `CoroutineStart.UNDISPATCHED` collectors so immediate speech/TTS events are never dropped.
  - Enforces runtime permission checks, mid-session permission revocation cancellation, recognizer unavailability fallback, empty transcript rejection, filler-word normalization (including standalone `um`/`uh`/`hmm`), 2.5s duplicate transcript deduplication, bounded consecutive retries (max 2), user interruption, lifecycle pause cleanup, and safe host detach.
  - **Truthful TTS rule:** Announces success **only** when `ActionExecutionResult.status == ActionExecutionStatus.SUCCESS`. For `NEEDS_USER_ACTION`, `REJECTED`, `UNSUPPORTED`, and `FAILED`, speaks the honest non-success status/hint. Falls back to visual text when Bangla TTS voice pack is missing or TTS initialization fails.
  - Continuous conversation mode is strictly opt-in and stops immediately on Cancel, lifecycle pause, permission loss, TTS error, or retry limit.

### Dependency Injection & Shared Command Pipeline
- `/app/src/main/java/com/tarms/app/di/AppModule.kt`
  - Bound `AndroidSpeechRecognitionEngine` → `SpeechRecognitionEngine` and `AndroidTextToSpeechEngine` → `TextToSpeechEngine`.
- `/app/src/main/java/com/tarms/app/presentation/screens/intelligence/CommandIntelligenceViewModel.kt`
  - Injected `@ApplicationContext` and `VoiceIntelligenceController`.
  - Exposed `voiceState: VoiceUiState` inside `CommandIntelligenceUiState`.
  - Final voice transcriptions route directly into `executeNaturalLanguageCommand(rawText, languageHint, fromVoice = true)` → exact existing `AndroidActionDispatcher.processNaturalLanguage(...)` pipeline using `CommandOrigin.IN_APP_OWNER_CONSOLE`. Zero separate voice executor exists.
  - Passes verified `ActionExecutionResult` back to `voiceController.onCommandExecutionResult(result)`.
  - Calls `voiceController.onCommandDispatchSkipped()` if another command is already running.
  - Checks real `RECORD_AUDIO` permission on init, `refreshCapabilities()`, and `startVoiceSession()`, and cleans up engines in `onCleared()`.

### UI Integration & Resources
- `/app/src/main/java/com/tarms/app/presentation/screens/intelligence/VoiceControlSection.kt`
  - Modular voice card displaying session status badge, permission notice & grant button, RMS meter, Done Speaking / Cancel / Retry / Stop Speaking / Speak controls (all ≥ `48.dp`), live partial transcription, final transcript & confidence, honest error fallback banner, language chips (`Auto`, `বাংলা`, `Banglish`, `English`), TTS voice pack status note, spoken responses toggle, continuous mode toggle, prefer-offline toggle, and speech rate/pitch sliders.
- `/app/src/main/java/com/tarms/app/presentation/screens/intelligence/CommandIntelligenceScreen.kt`
  - Registered `ActivityResultContracts.RequestPermission()` launcher for `Manifest.permission.RECORD_AUDIO`.
  - Hooked `Lifecycle.Event.ON_PAUSE` / `ON_STOP` to `viewModel.onVoiceLifecyclePause()` and `ON_RESUME` to `viewModel.refreshCapabilities()`.
  - Integrated `VoiceControlSection` with backwards-compatible default callbacks.
- `/app/src/main/res/values/strings.xml`
  - Added voice UI labels and TalkBack `contentDescription` strings (`app_name` unchanged: `T.A.R.M.S.`).

## 2. Verification Results

| Check | Command / Scope | Result |
|---|---|---|
| Existing Regression Batch (run before final `VoiceIntelligenceControllerTest` fix) | `CommandIntelligenceRobolectricTest` (2 tests incl. new voice UI test), `UnifiedAccessibilityBridgeTest`, `ActionControllersAndDispatcherRobolectricTest`, `CommandValidatorAndRegistryTest`, `TelegramCommandPollerTest`, `CommandTranslatorAndPipelineTest`, `Phase6SecurityAndParityTest`, `OwnerUninstallSecurityTest` | **39/39 passed** (51 total minus 12 voice tests before collector test dispatcher fix) |
| Voice Controller Unit Tests | `./gradlew :app:testDebugUnitTest --tests "com.tarms.app.voice.VoiceIntelligenceControllerTest" --no-daemon` | **12/12 passed** (`0` failures, `0` errors, `0` skipped, exit `0`) |
| Debug APK Assembly | `./gradlew :app:assembleDebug --no-daemon` | **BUILD SUCCESSFUL**, `app-debug.apk` `70M`, SHA-256 `7942c44e7c28230c24696f360d3efc3b074dd6f4d73d95f6898c8237ea8c3fb6` |
| Android Lint | `./gradlew :app:lintDebug --no-daemon` | **BUILD SUCCESSFUL**, `0` errors, `59` warnings, `1` hint |
| Secret Scan | `grep -rnE '[0-9]{6,15}:[A-Za-z0-9_-]{25,}' app/src/main backend/src backend/migrations .github README.md docs` | **SECRET_SCAN_CLEAN** |

### Note on Test Harness Discovery
During initial verification, `VoiceIntelligenceControllerTest` failed on `SharedFlow` event collection when run under `StandardTestDispatcher` with `backgroundScope`. Hardening `attachHost(...)` to launch collectors with `CoroutineStart.UNDISPATCHED` prevents dropped immediate events in production too; switching the unit test to `runTest(UnconfinedTestDispatcher())` and tightening `LEADING_FILLER_REGEX` to handle standalone filler words resolved all failures (`12/12` passing).

## 3. Honest Limitations & Unverified Items
- **No real microphone / speaker hardware testing:** SpeechRecognizer accuracy, audio focus contention, TTS voice quality, and Bangla/Banglish recognition packs could not be verified on a real Android device or emulator in this container.
- **Offline Bangla/Banglish not guaranteed:** Actual offline support depends on device vendor speech packs installed by the user.
- **Wake-word activation:** Explicitly **not** implemented in this phase (only explicit push-to-talk and opt-in visible continuous session).
- **Alarm/Calendar & Multi-Step Planner:** Not started in this phase per scope boundary.
- **Lint warnings:** `59` warnings (up from `58` in Phase 6 baseline) and `1` hint; `0` errors.
