# T.A.R.M.S. — Complete Repository Forensic Audit

**Product:** T.A.R.M.S. — Telegram-based Android Remote Management System  
**Tagline:** Control. Connect. Manage.  
**Founder & Builder:** Shajeduzzaman Enan  
**Package:** `com.tarms.app`  
**Audit Date:** 2026-12-21  

---

## 1. Environment & Repository State

- **Git Metadata:** `.git` directory is not present in this AI Studio workspace snapshot; branch/HEAD SHA cannot be queried locally from Git.
- **CI/Toolchain Alignment (`scripts/check-build-versions.sh`):**
  - Gradle Wrapper: `9.3.1` (matches CI expected `9.3.1` and container CLI `9.3.1`).
  - Android Gradle Plugin: `9.0.1`.
  - Kotlin: `2.4.21` (with built-in Compose, KSP `2.3.14`, Hilt `2.60.1`, Secrets Gradle Plugin `2.0.1`).
  - CI JDK: Temurin `21`; app `compileOptions`: Java `17`.
  - Backend Node.js: `v22.24.0` (satisfies `>= 22.13.0` for `node:sqlite`).
- **Emulator/ADB Availability:** No Android Emulator or ADB exists in this container. Runtime validation is therefore performed via local JVM unit tests and Robolectric tests only.
- **Backend Baseline:** `npm --prefix backend run check` passed; `npm --prefix backend test` passed (`18/18` tests).
- **Android Build Secret State (keys only; values never logged):**
  - `.env` contains `TELEGRAM_BOT_TOKEN` (valid format, length 46) and `TELEGRAM_CHAT_ID` (length 10, **currently equals the bot's own numeric ID prefix** — Telegram prohibits bots from messaging themselves; owner must replace it with their personal User ID or group Chat ID).
  - Backend/signing secrets are explicitly blocked from `BuildConfig` via `secrets.ignoreList` in `app/build.gradle.kts`.

---

## 2. Architecture & Active Wiring Inventory

### Active Direct-HTTPS Telegram Pipeline (`TarmsApplication.kt`)
`TarmsApplication.onCreate()` initializes `DefaultTelegramConnectionRepository.initializeFromStorage()` and observes `connectionState` to start/stop `com.tarms.app.command.TelegramCommandPoller`:

```
Telegram Bot API (HTTPS getUpdates)
  -> TelegramCommandPoller (offset persistence, replay guard, pending reply retry, HTTP 429/401/403 handling)
  -> CommandPipeline (lifecycle state machine, pre-translator owner auth gate)
  -> CommandTranslator (LocalNaturalLanguageCommandTranslator — stateless, zero Android Context)
  -> CommandValidator (owner chat check, bot-token leak block, bounds, deduplication)
  -> DefaultAndroidActionExecutor (Android APIs + official Settings/Dialogs fallback)
  -> Separate Telegram sendMessage reply channel (never fed back into translator)
```

### Parallel Backend-Delivered Stack (Present on Disk)
The workspace also contains a parallel backend-delivered architecture (`com.tarms.app.control.controllers.*`, `com.tarms.app.control.dispatch.*`, `com.tarms.app.intelligence.*`, and `com.tarms.app.service.TarmsAccessibilityService.kt`).
- `AndroidManifest.xml` registers ONLY `com.tarms.app.control.TarmsAccessibilityService` and `com.tarms.app.control.TarmsDeviceAdminReceiver`.
- Both stacks are preserved intact to avoid breaking existing tests and backend contracts.

---

## 3. Feature Inventory & Gap Matrix (Pre-Fix Baseline)

| Phase / Area | Status | Key Findings |
|---|---|---|
| Telegram Connection (Bot Token + Chat ID) | Complete | Direct HTTPS `getMe` + `getChat` + `sendChatAction("typing")`, Keystore vault storage, no mandatory backend proxy, optional app-secret auto-connect via `BuildConfig`, disconnect suppresses auto-reconnect. Live `.env` has `TELEGRAM_CHAT_ID` set to the bot's own ID (external owner action required). |
| Pre-Translator Authorization & Privacy Boundary | Complete | `CommandValidator.authorizeSender` runs strictly before `CommandTranslator.translate`. Zero Android `Context` or device data dependencies in translator. Bot-token patterns redacted and blocked. |
| Natural Language Engine (`CommandTranslator.kt`) | **Partial — Gaps Found** | Good base English/Bangla/Banglish coverage, but missing: repeated-character collapsing (`bluuutooth`, `ooon`), phonetic Banglish normalization (`shere`->`share`, `kro`->`koro`, `ph`/`f`), app short aliases (`yt`, `fb`, `wa`, `ig`, `tg`, `calc`), brightness relative adjustments (`brightnes komao`, `alo barao`, `dim`), max/min/half levels (`volume full`, `brightness max`), flashlight/torch intents (`torch jalao`, `flashlight off`), app search (`khuje dao`), Play Store open/search (`play store e whatsapp install`), owner-confirmed uninstall request (`facebook uninstall korte chai`), contextual follow-up (`ager command abar koro`), auto-rotation, hotspot/mobile data/DND/dark mode settings, connection/permission/history/emergency-stop commands, and structured JSON output projection (`intent`, `parameters`, `confidence`, `requires_confirmation`). |
| Android System Control (`AndroidActionExecutor.kt`) | **Partial — Gaps Found** | Audio volume (media/ringtone/notification/alarm), brightness (WRITE_SETTINGS), screen timeout, Wi-Fi/Bluetooth official panels, back/home/recents/shade/lock work properly. Missing: Flashlight/Torch (`CameraManager.setTorchMode`), AdjustBrightness (up/down/min/max), Auto-rotation (`ACCELEROMETER_ROTATION`), Settings routes for `MOBILE_DATA`, `HOTSPOT`, `DND`, `DARK_MODE`. |
| App Management | **Partial — Gaps Found** | Open app, list apps, app details, app permissions work via `<queries>` (`ACTION_MAIN`+`CATEGORY_LAUNCHER`). Missing in active executor: `SearchApps`, `OpenPlayStore` (`market://` with HTTPS fallback), and `RequestUninstallApp` (official `Intent.ACTION_DELETE` owner dialog). |
| Accessibility & Touch Control | Complete (Manifest + Code) | `control.TarmsAccessibilityService` has `canPerformGestures="true"`, `canRetrieveWindowContent="false"`, no-op `onAccessibilityEvent`, global actions (Back, Home, Recents, Notifications, Quick Settings, Lock on API 28+), and tap/swipe/long-press/scroll gestures. |
| Screen Sharing | Complete (Consent-First) | Always requires official Android `MediaProjection` consent per session; foreground service + persistent notification + Telegram stop command supported. |
| Device Monitoring | **Partial — Gaps Found** | `DeviceDiagnosticsProvider` captures battery %, health, **temperature**, RAM, storage, uptime, and network transport/validation/metered flags — but `AndroidActionExecutor.checkBattery()` omits temperature and `checkDiagnostics()` omits app version, permission readiness, Accessibility readiness, screen-share state, and network flags. |
| File Management | Complete (SAF-Only) | `control.controllers.AndroidFileManagementController` implements strict Storage Access Framework picker/listing/ZIP without broad storage permissions; active Telegram command executor honestly refuses silent remote private file access. |
| Automation & Reliability | Complete + Minor Gaps | Persistent Telegram update offset, processed command/update ID deduplication, pending reply flush queue, HTTP 429 `Retry-After` backoff, HTTP 401/403 immediate stop, and WorkManager periodic telemetry exist. Missing active Telegram commands for `CheckPermissions`, `CheckConnectionStatus`, `ShowCommandHistory`, `EmergencyStop`, and `RepeatLastCommand` context tracking. |
| Security & Privacy | Complete | HTTPS-only (`usesCleartextTraffic="false"`), `allowBackup="false"`, no `READ_SMS`/`READ_CONTACTS`/`QUERY_ALL_PACKAGES`/`READ_EXTERNAL_STORAGE`/`MANAGE_EXTERNAL_STORAGE`, Keystore-backed vault, strict pre-translator auth gate, zero secret logging. |
| CI & Backend | Complete (Local Verified) | `scripts/check-build-versions.sh` passes; backend `npm run check && npm test` passes 18/18. Note: GitHub Actions live run logs are not accessible from this offline container. |

---

## 4. Prioritized Implementation Plan

1. **Phase 3 — Upgrade `CommandModels.kt` & `CommandTranslator.kt`**: Add structured JSON serialization helper (`toStructuredJson`), `requiresConfirmation`, repeated-char collapsing, Banglish phonetic normalization, typo/fuzzy matching for `share`/`screen`, app alias dictionary (`yt`, `fb`, `wa`, `ig`, `tg`, `gm`, `calc`, `cal`, `playstore`), relative brightness (`up`/`down`/`min`/`max`/`half`), max/min/half volume, Flashlight/Torch, Auto-rotation, Hotspot/Mobile Data/DND/Dark Mode settings, `SearchApps`, `OpenPlayStore`, `RequestUninstallApp`, `CheckPermissions`, `CheckConnectionStatus`, `ShowCommandHistory`, `EmergencyStop`, and `RepeatLastCommand`.
2. **Phase 4/5/8/10 — Upgrade `CommandValidator.kt`, `CommandPipeline.kt`, and `AndroidActionExecutor.kt`**: Validate all new actions safely, track last eligible non-destructive command for `RepeatLastCommand` inside `CommandPipeline` (keeping translator stateless), implement Flashlight (`CameraManager.setTorchMode`), `AdjustBrightness`, `SetAutoRotation`, Hotspot/Mobile Data/DND/Dark Mode settings intents, `SearchApps`, `OpenPlayStore`, `RequestUninstallApp` (`Intent.ACTION_DELETE`), enriched battery temperature & full diagnostics report, `CheckPermissions`, `CheckConnectionStatus`, `ShowCommandHistory`, and `EmergencyStop` (plus honest bilingual-friendly help & clarification messages).
3. **Phase 14/15 — Verify Builds & Tests**: Expand unit and Robolectric tests covering every prompt example, ambiguity, safety boundary, privacy isolation, flashlight/brightness/app search/Play Store/uninstall/repeat-command execution, run full targeted/suite Gradle tests and `compile_applet`.
4. **Phase 16 — Produce Final Evidence-Based Reports**: Write all required certification documents under `docs/final/` with honest environment limitations and exact test results.
