# T.A.R.M.S. ULTRA — Repository Baseline (Phase 00)

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-21  

## 1. Repository & Toolchain State

- **Git state:** `.git` absent in this container (`fatal: not a git repository`). Historical baseline commit `d9f3db0` cannot be compared via `git log`.
- **Android Toolchain:** Gradle `9.3.1`, AGP `9.0.1`, Kotlin `2.4.21`, KSP `2.3.14`, Hilt `2.60.1`, JDK `21`, `compileSdk = 36`, `targetSdk = 35`, `minSdk = 26`.
- **Backend:** Node.js `v22.24.0` (`>= 22.13.0` for built-in `node:sqlite`).
- **Artifacts verified:**
  - `app/build/outputs/apk/debug/app-debug.apk`: `70M`, SHA-256 `81b8dc694ac6840a8148a6e18566bbd2b468b068979e3fd792d425d1143389d3`.
  - `app/build/outputs/apk/release/app-release-unsigned.apk`: `50M`, SHA-256 `00fc65e87d8c0c8e3fd47c95d61c9e79fc2bf68609d30a79a0c2106e46ec2359` (unsigned).
- **Hardware / Emulator:** 0 connected physical devices; emulator binary and system images absent.

## 2. Historical Issues Re-Audited Against Live Code

| Historical Concern | Verified Status in Current Source |
|---|---|
| Sender authorization order | **FIXED & VERIFIED** — `CommandPipeline.kt:81-149` authorizes Owner Chat ID strictly before LID, translator, context, and cloud fallback. |
| Wi-Fi / Bluetooth restrictions | **FIXED & VERIFIED** — `SystemSettingsController.kt` uses `Settings.Panel.ACTION_WIFI` (API 29+) and `Settings.ACTION_BLUETOOTH_SETTINGS` (API 33+), returning `NEEDS_USER_ACTION`. |
| Split AccessibilityService bug | **REAL BUG FOUND & FIXED IN PHASE 01** — `AndroidManifest.xml` registers `.control.TarmsAccessibilityService`, while `TarmsAccessibilityBridge` (used by `AccessibilityController`) only checked unregistered `.service.TarmsAccessibilityService`. Bridged canonically to `.control.TarmsAccessibilityService` while keeping `canRetrieveWindowContent="false"`. |
| Voice / Speech / TTS | **MISSING** — 0 occurrences of `SpeechRecognizer`, `TextToSpeech`, or `RECORD_AUDIO`. |
| Alarm / Calendar / Reminders | **MISSING** — 0 occurrences of `AlarmClock` or `CalendarContract`. |
| Multi-step Task Planner / Workflows | **MISSING** — commands execute strictly 1-by-1. |
| WebRTC Screen Sharing | **IMPLEMENTED (code + tests)** — real `stream-webrtc-android:1.3.10`, `VirtualDisplay`, encoder, trickle ICE, `/viewer`. Device QA + TURN deployment pending. |
| Telegram Connection | **WORKING** — direct Bot Token + Chat ID via Keystore vault (`TelegramCommandPoller`). Note: legacy backend pairing modules remain in repo (`DefaultPairingRepository.kt`) for optional remote session management. |
| Local CI | **GREEN** — `check-build-versions.sh`, `SECRET_SCAN_CLEAN`, backend `19/19`, `assembleDebug`, `lintDebug` (`0` errors), `assembleRelease`. Remote GitHub Actions pending push. |
