# T.A.R.M.S. — Final Android Runtime, Voice & UI Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-22

## 1. Files Inspected

- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/xml/network_security_config.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`
- `app/src/main/java/com/tarms/app/command/CommandPipeline.kt`
- `app/src/main/java/com/tarms/app/voice/VoiceIntelligenceController.kt`
- `app/src/main/java/com/tarms/app/voice/TextToSpeechEngine.kt`
- `app/src/main/java/com/tarms/app/voice/SpeechRecognitionEngine.kt`
- `app/src/main/java/com/tarms/app/presentation/screens/telegramsetup/TelegramSetupViewModel.kt`
- `app/src/main/java/com/tarms/app/presentation/screens/telegramsetup/TelegramSetupScreen.kt`
- `app/src/test/java/com/tarms/app/ui/KeyboardImeLayoutRobolectricTest.kt`

## 2. Shared Command Pipeline (`SOURCE-VERIFIED` & `AUTOMATED-TEST-VERIFIED`)

- **Single authoritative `CommandPipeline`:** Enforces owner authorization and replay/in-flight deduplication **strictly before** LID, translation, or optional cloud fallback.
- Safe argument validation, explicit prohibited/unsupported rejection, session history (`MAX_HISTORY = 100`), error recovery, and multilingual support (EN/BN/Banglish).
- Telegram text, inline callbacks, `TelegramVoiceCommandReceiver`, and `AutomationWorkflowEngine` all share this single pipeline.

## 3. Voice Control Audit (`SOURCE-VERIFIED` & `AUTOMATED-TEST-VERIFIED`)

- **Strengths verified:** `attachHost` / `detachHost` lifecycle cleanup, `onHostPause()` stops mic and TTS safely, mic permission grant/revocation handling, bounded retries (`maxRetries`), duplicate transcript suppression (`2_500ms`), truthful spoken responses (never announces success unless `ActionExecutionStatus.SUCCESS`), Bangla voice-pack availability check and visual fallback.
- **Known non-blocking gap:** `AndroidTextToSpeechEngine` does not explicitly request/abandon `AudioManager` `AudioFocusRequest` before speaking (relies on default Android TTS stream handling).
- **Physical microphone / TTS playback / offline voice packs:** `SKIPPED_BY_OWNER` (requires real Android hardware).

## 4. Android Manifest, Permissions & Runtime Safety (`SOURCE-VERIFIED`)

- `android:allowBackup="false"`, `android:fullBackupContent="false"`, `data_extraction_rules.xml` excludes cloud backup and device transfer.
- `android:usesCleartextTraffic="false"` and `network_security_config.xml` (`cleartextTrafficPermitted="false"`).
- `ScreenShareForegroundService`, `TemporalSystemEventReceiver`, and `FileProvider` are `android:exported="false"`.
- `TarmsAccessibilityService` requires `BIND_ACCESSIBILITY_SERVICE`; `TarmsDeviceAdminReceiver` requires `BIND_DEVICE_ADMIN`.
- Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`).
- Optional hardware features declared `android:required="false"`.

## 5. Changes Made & Verification

- Fixed scroll-dependent bounds assertion in `KeyboardImeLayoutRobolectricTest.kt:151` (re-reads `tokenBoundsAfterScroll` at same scroll position).
- Full Android unit & Robolectric tests: **357/357 passed** across 64 suites (0 failed, 0 errors, 0 skipped).
- Android Lint (`:app:lintDebug`): **0 errors, 45 warnings**.
- Build (`compile_applet`): **Build succeeded**.
- Physical Android QA: `SKIPPED_BY_OWNER`.
