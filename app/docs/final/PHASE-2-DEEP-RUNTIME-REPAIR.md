# T.A.R.M.S. — Phase 2: Deep Runtime Repair, Android Control & AI Command Intelligence

**Founder & Builder:** Shajeduzzaman Enan  
**Package:** `com.tarms.app`  
**Repository:** `https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S..git`  
**Date:** 2026-12-21  
**Mode:** Existing-project root-cause repair (no rewrite, no duplicate modules, no fake success)

> **Environment note:** `.git` metadata is not present in this workspace snapshot, so HEAD SHA could not be queried via `git`. No Android Emulator or ADB binary is available in this container; emulator/physical-device verification is explicitly marked **NOT executed** below.

---

## 1. Root Causes Identified & Real Fixes Implemented

### 1.1 App Installation Through Play Store
- **Root causes found:**
  1. `app/src/main/AndroidManifest.xml` `<queries>` only declared `ACTION_MAIN` + `CATEGORY_LAUNCHER`. On Android 11+ (API 30+), targeted visibility for `com.android.vending`, `market://`, and `https://` intents was missing, causing Play Store resolution and fallback checks to fail silently.
  2. `DefaultAndroidActionExecutor.openPlayStore()` did not explicitly distinguish Play Store app availability vs web browser fallback, did not distinguish already-installed vs not-installed status, did not guard invalid/control-character names, and had no observer to confirm actual installation completion.
- **Fixes implemented:**
  - Added Play-Policy-compliant `<queries>` entries in `app/src/main/AndroidManifest.xml` (`com.android.vending`, `ACTION_VIEW` for `market` and `https`, `ACTION_DELETE` for `package`) without requesting `QUERY_ALL_PACKAGES`.
  - Upgraded `openPlayStore()` in `app/src/main/java/com/tarms/app/command/AndroidActionExecutor.kt` to check `com.android.vending`, route via `market://` when installed or `https://play.google.com/store/...` fallback when missing, distinguish already-installed apps from new installs, reject invalid names, and return `WAITING_FOR_PERMISSION` with `outcomeCode = OWNER_ACTION_REQUIRED` (never claiming installed prematurely).
  - Added `app/src/main/java/com/tarms/app/command/PackageInstallOutcomeTracker.kt` and wired it in `app/src/main/java/com/tarms/app/TarmsApplication.kt` to observe protected system `ACTION_PACKAGE_ADDED` broadcasts (ignoring `EXTRA_REPLACING`) and notify the owner via `TelegramCommandPoller.notifyOwner()` only after Android confirms installation.

### 1.2 App Uninstallation
- **Root causes found:**
  1. Missing `<queries>` visibility for `Intent.ACTION_DELETE` (`package` scheme) on Android 11+.
  2. `requestUninstallApp()` picked `firstOrNull()` on partial matches, risking launching the uninstall dialog for the wrong app when multiple apps matched (e.g., `"google"` matching both Google Maps and Google Photos).
  3. System apps were not rejected before opening `ACTION_DELETE`.
  4. No post-dialog confirmation observer existed to distinguish dialog opened vs actually uninstalled.
- **Fixes implemented:**
  - Replaced single-match lookup with ranked multi-match search (`findMatchingApps()`).
  - When multiple apps match without a single exact name/package match, returns `UNSUPPORTED` with `outcomeCode = AMBIGUOUS` listing candidates and asking the owner to clarify.
  - System apps return `UNSUPPORTED` (`outcomeCode = UNSUPPORTED`) and open App Info honestly.
  - Unambiguous user apps launch official `Intent.ACTION_DELETE`, register a pending uninstall request in `PackageInstallOutcomeTracker`, and report `WAITING_FOR_PERMISSION` (`outcomeCode = OWNER_ACTION_REQUIRED`) explicitly stating the app is **not** uninstalled yet. Real `ACTION_PACKAGE_REMOVED` (non-replacing) broadcasts trigger the confirmed owner notification.

### 1.3 Application Search
- **Root causes found:**
  1. `searchInstalledApps()` did not resolve common aliases/typos (e.g., `yt`, `youtub`, `whatsap`, `fb`, `calcultor`), did not rank exact/prefix matches above substring/package matches, and returned no `NOT_FOUND` outcome code on zero matches.
  2. `chrome ta ber koro` failed because `"ber koro"` / `"ber kore"` were not normalized to search verbs.
- **Fixes implemented:**
  - Implemented alias-aware ranked `findMatchingApps()` covering exact, compact, prefix, substring, package-name, and multi-token matches.
  - `searchInstalledApps()` now distinguishes installed matches (including `[system]` tags and version names), ranks best matches first, and returns `outcomeCode = NOT_FOUND` with Play Store suggestion when not installed.

### 1.4 Screen Sharing (`MediaProjection` Lifecycle)
- **Root causes found:**
  1. **Critical bug in `ScreenShareCoordinator.kt`:** `AndroidScreenShareController.startSharing()` set `isSharing = true` **before** `ContextCompat.startForegroundService()` ran and **before** `ScreenShareForegroundService` actually obtained a `MediaProjection` token and registered its callback.
  2. `ContextCompat.startForegroundService()` and `ServiceCompat.startForeground()` were not wrapped in `try/catch` for Android 12+/14+ `ForegroundServiceStartNotAllowedException` / `SecurityException`.
  3. `stopSharing()` did not cancel pending starts if `isSharing` was still `false`.
  4. `ScreenShareForegroundService.onDestroy()` did not clear controller state if the OS killed the service unexpectedly.
  5. `RemoteSessionViewModel` and `CommandIntelligenceViewModel` prematurely displayed active wording immediately after `startSharing()` returned `true`.
- **Fixes implemented:**
  - Added `isPendingStart: Boolean = false` to `ScreenShareState`.
  - `AndroidScreenShareController.startSharing()` now sets `isSharing = false, isPendingStart = true` and only transitions to `isSharing = true` inside `markStarted(sessionId)` after `MediaProjectionManager.getMediaProjection()` succeeds and callback registration finishes.
  - Guarded both `ContextCompat.startForegroundService()` and `ServiceCompat.startForeground()` with `try/catch`, calling `markFailed()` on rejection.
  - Updated `stopSharing()`, `EmergencyStop`, `handleStartScreenShare()`, `checkDiagnostics()`, `checkConnectionStatus()`, and both ViewModels to distinguish `Active` vs `Starting` vs `Off` honestly.
  - Updated `ScreenShareForegroundService.onDestroy()` to call `markStopped()` if active or pending state remains.

### 1.5 Android System Mode ON/OFF Controls & Structured Outcomes
- **Root causes found:**
  - `ExecutionOutcome` / `CommandExecutionRecord` lacked structured outcome codes (`OWNER_ACTION_REQUIRED`, `PERMISSION_REQUIRED`, `NOT_FOUND`, `AMBIGUOUS`, `USER_CANCELLED`, `TIMEOUT`, `UNSUPPORTED`, `FAILED`, `SUCCESS`).
  - `SettingsSection.AIRPLANE_MODE` returned a bare opened message without stating Android restricts direct Airplane Mode switching.
- **Fixes implemented:**
  - Added `OutcomeCodes` and optional `outcomeCode` fields (backwards-compatible default `null`) to `ExecutionOutcome` and `CommandExecutionRecord`, displayed in `CommandPipeline.formatTelegramReply()`.
  - Verified every requested mode honestly respects Android OS API boundaries:
    - Direct when permitted: **Volume** (`AudioManager`), **Brightness** (`Settings.System` with `WRITE_SETTINGS` + read-back verification), **Auto-rotation** (`Settings.System` with `WRITE_SETTINGS` + read-back verification), **Flashlight/Torch** (`CameraManager.setTorchMode` with hardware check).
    - Official settings panel (`OWNER_ACTION_REQUIRED`): **Wi-Fi** (`Settings.Panel.ACTION_WIFI` on API 29+), **Bluetooth** (`ACTION_BLUETOOTH_SETTINGS`), **Airplane Mode** (`ACTION_AIRPLANE_MODE_SETTINGS`), **Mobile Data** (`ACTION_DATA_ROAMING_SETTINGS` / wireless fallback), **Hotspot** (TetherSettings / wireless fallback), **Dark Mode** (`ACTION_DISPLAY_SETTINGS`), **Do Not Disturb** (`ACTION_ZEN_MODE_PRIORITY_SETTINGS`), **Battery Saver** (`ACTION_BATTERY_SAVER_SETTINGS`).

### 1.6 Spelling-Tolerant Natural-Language Command Recognition
- **Root causes found:**
  1. Multi-word typos (`"blu tut"`, `"blue tooth"`, `"wi fi"`, `"flash light"`, `"ber koro"`) were not joined/normalized before tokenization.
  2. `"wifai"` was missing from `WIFI_WORDS`.
  3. `"jalau"` / `"jwalau"` were missing from `TORCH_ON_VERBS`.
  4. `"youtub"`, `"whatsap"`, `"facbook"`, `"instgram"`, `"chrom"`, `"calcultor"`, `"calculater"`, `"telegran"`, `"gmal"` were missing from `APP_ALIASES`.
  5. `"gula"` / `"gulo"` / `"sob"` were missing from `STOP_FILLER_WORDS`.
- **Fixes implemented:**
  - Added `normalizePhrases()` pre-tokenization step and expanded `WIFI_WORDS`, `BLUETOOTH_WORDS`, `TORCH_ON_VERBS`, `STOP_FILLER_WORDS`, and `APP_ALIASES` in `app/src/main/java/com/tarms/app/command/CommandTranslator.kt`.
  - Preserved collision guards (`install` never triggers `uninstall`; `rotation` never triggers `location`).

---

## 2. Exact Files Changed

- `app/src/main/AndroidManifest.xml` — targeted `<queries>` entries (no `QUERY_ALL_PACKAGES`)
- `app/src/main/java/com/tarms/app/command/CommandModels.kt` — `OutcomeCodes` + optional `outcomeCode` on `ExecutionOutcome` & `CommandExecutionRecord`
- `app/src/main/java/com/tarms/app/command/PackageInstallOutcomeTracker.kt` — new protected-broadcast outcome observer for pending Play Store install and `ACTION_DELETE` uninstall requests
- `app/src/main/java/com/tarms/app/command/CommandPipeline.kt` — propagates and formats `outcomeCode`
- `app/src/main/java/com/tarms/app/command/TelegramCommandPoller.kt` — added `notifyOwner(message)` for confirmed package events
- `app/src/main/java/com/tarms/app/TarmsApplication.kt` — wires `PackageInstallOutcomeTracker` to notify connected owner chat
- `app/src/main/java/com/tarms/app/service/ScreenShareCoordinator.kt` — `isPendingStart`, deferred `isSharing = true`, guarded `startForegroundService`, pending cancellation
- `app/src/main/java/com/tarms/app/service/ScreenShareForegroundService.kt` — guarded `startForeground`, clean `onDestroy` state reset
- `app/src/main/java/com/tarms/app/command/AndroidActionExecutor.kt` — ranked alias-aware app search, Play Store fallback & tracking, ambiguous/system-app uninstall safety, pending screen share reporting, `OutcomeCodes`
- `app/src/main/java/com/tarms/app/command/CommandTranslator.kt` — phrase pre-normalization and expanded Banglish/typo dictionaries
- `app/src/main/java/com/tarms/app/presentation/screens/session/RemoteSessionViewModel.kt` — honest pending screen share feedback
- `app/src/main/java/com/tarms/app/presentation/screens/intelligence/CommandIntelligenceViewModel.kt` — honest pending screen share feedback
- `app/src/test/java/com/tarms/app/command/Phase2CommandRepairTest.kt` — tests all exact Phase 2 phrases & collision safety
- `app/src/test/java/com/tarms/app/command/Phase2RuntimeRepairRobolectricTest.kt` — Robolectric tests for `AndroidScreenShareController`, `DefaultAndroidActionExecutor`, and `PackageInstallOutcomeTracker`

---

## 3. Verification Results

| Check | Command | Actual Result |
|---|---|---|
| Full Android Unit + Robolectric Suite + Debug APK | `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --console=plain` | **PASSED** (`BUILD SUCCESSFUL in 3m 53s`, `suites=38 tests=192 failures=0 errors=0 skipped=0`, `app-debug.apk` = `23M`) |
| Backend Syntax & Integration Tests | `npm --prefix backend run check && npm --prefix backend test` | **PASSED** (`18/18` passed, `0` failed, `0` skipped) |
| Production Source Secret Scan | `grep` across `app/src/main backend/src scripts/ docs/` | **CLEAN** (`MAIN_SECRET_SCAN_CLEAN` — only clearly fake test fixtures exist under `app/src/test/`) |
| Emulator / Physical Device Runtime Test | *N/A* | **NOT executed** (no emulator or ADB available in this container) |

---

## 4. Remaining Blockers & Real-Device Verification Notes

1. **Owner Chat ID in AI Studio Secrets:** `.env` currently contains a `TELEGRAM_CHAT_ID` matching the bot's own numeric ID prefix. Update `TELEGRAM_CHAT_ID` in the AI Studio Secrets panel to your real personal Telegram user/chat ID (bots cannot receive commands from their own bot ID).
2. **Physical-device / Emulator verification required for:**
   - Real Google Play Store app installation confirmation & `ACTION_PACKAGE_ADDED` broadcast delivery.
   - Real `ACTION_DELETE` uninstall dialog confirmation/cancellation & `ACTION_PACKAGE_REMOVED` broadcast delivery.
   - Real `MediaProjection` consent dialog, ongoing foreground notification, revocation, and WebRTC video streaming against a live TURN/signaling server.
   - Real hardware flashlight (`CameraManager.setTorchMode`), `WRITE_SETTINGS` brightness/auto-rotation read-back, and Accessibility Service gestures.
3. **Android OS security boundaries (cannot be bypassed by any Play-compliant app):**
   - Silent app install/uninstall is prohibited by Android.
   - Direct toggles for Wi-Fi (API 29+), Bluetooth (API 33+), Airplane Mode, Mobile Data, Hotspot, Dark Mode, and Battery Saver require the user to confirm in official Android settings panels.
   - `MediaProjection` requires interactive owner consent per session.
   - `TarmsAccessibilityService` keeps `canRetrieveWindowContent=false` permanently for privacy, so text-reading / element-tree UI automation remains intentionally disabled.

---

## 5. Honest Feature Completion Estimates

| Area | Code & Automated Verification | Real-Device Verification |
|---|---|---|
| App search (alias/multi-match/Play Store distinction) | 98% | Not run on device |
| Play Store install workflow & outcome observer | 95% | Not run on device |
| App uninstall workflow (ambiguity/system-app/observer) | 95% | Not run on device |
| Screen sharing lifecycle state machine | 92% | Not run on device (live MediaProjection + WebRTC ICE/TURN) |
| Android system mode controls & honest API fallback | 95% | Not run on device |
| Spelling-tolerant NL recognition (Bangla/Banglish/English) | 95% | Tested via 192 JVM/Robolectric tests |
| Overall repository engineering completion | **95%** | External/device sign-off pending |
