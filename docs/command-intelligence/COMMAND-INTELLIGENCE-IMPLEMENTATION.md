# T.A.R.M.S. — Ultra Android Command Intelligence & Device Control

**Project:** T.A.R.M.S. (*Telegram-based Android Remote Management System*)  
**Package:** `com.tarms.app`  
**Founder & Builder:** Shajeduzzaman Enan  
**Core Principle:** **AI Understands. Android Executes. Private Data Stays Private.**

---

## 1. End-to-End Architecture

Every natural-language command — whether delivered via Telegram Bot (`DIRECT_HTTPS` polling or `BACKEND_PROXY` heartbeat relay) or typed in the in-app owner console — follows one non-bypassable pipeline:

```text
Telegram / Owner Input
  ↓ (TelegramCommandCoordinator / CommandIntelligenceViewModel)
On-Device AI Command Translator (OnDeviceAiCommandTranslator + CommandNormalizer)
  • Input strictly limited to: { commandText, supportedActions: List<ActionSchema>, languageHint }
  • Zero access to diagnostics, app inventory, SAF files, vaults, preferences, or screen text
  ↓ (StructuredCommand / ClarificationNeeded / RejectedSecurity / Unsupported)
Fail-Closed Command Validator (CommandValidator + CommandExecutionLedger)
  • Unique commandId & atomic replay deduplication
  • Owner consent gate
  • Authorized Telegram chat ID (DIRECT_HTTPS) or paired device + active server session (BACKEND_PROXY)
  • Android SDK compatibility & parameter bounds validation
  • Explicit on-device owner confirmation gate for sensitive actions
  ↓ (Valid RegisteredActionSpec, bounded by per-action timeout)
Android Action Dispatcher (AndroidActionDispatcher)
  ↓
Native Android Controllers & Opt-In Services
  • SystemSettingsController (Volume, Brightness/Timeout via WRITE_SETTINGS, Settings Panels)
  • AppManagementController (Targeted <queries> launcher inventory, launch, App Info, ACTION_DELETE)
  • AccessibilityController + TarmsAccessibilityService (Opt-in UI actions & API 28+ GLOBAL_ACTION_LOCK_SCREEN)
  • ScreenSessionController + ScreenShareForegroundService (Interactive MediaProjection consent)
  • FileManagementController (Strictly SAF user-picked URIs & ZipOutputStream export)
  • DiagnosticsActionController (Read-only battery, storage, RAM, network, device info)
  ↓
Secret-Redacted Execution Result & Telegram Reply
```

---

## 2. Multilingual Natural-Language Command Coverage

`CommandNormalizer` + `OnDeviceAiCommandTranslator` support **English**, **Bangla (বাংলা + Bengali numerals `০–৯`)**, and **Banglish** (`koro`, `dao`, `dekhao`, `khulo`, `bondho`, etc.):

| Prompt / Input Example | Detected Language | Translated Action ID | Parameters |
|---|---|---|---|
| `"Bluetooth on koro."` | Banglish | `SET_BLUETOOTH` | `state = "on"` |
| `"Wi-Fi settings open koro."` | Banglish | `OPEN_WIFI_SETTINGS` | — |
| `"Volume 50% koro."` | Banglish | `SET_VOLUME` | `level_percent = "50"` |
| `"Brightness 80% koro."` | Banglish | `SET_BRIGHTNESS` | `level_percent = "80"` |
| `"YouTube open koro."` | Banglish | `OPEN_APP` | `app_query = "YouTube"` |
| `"Phone lock koro."` | Banglish | `LOCK_DEVICE` | — (Owner confirmation required) |
| `"Screen share start koro."` | Banglish | `START_SCREEN_SHARE` | — (MediaProjection consent required) |
| `"Installed apps show koro."` | Banglish | `LIST_INSTALLED_APPS` | — |
| `"Phone storage check koro."` | Banglish | `GET_STORAGE_USAGE` | — |
| `"ভলিউম ৫০% করো"` | Bangla | `SET_VOLUME` | `level_percent = "50"` |
| `"ব্রাইটনেস ৮০% করো"` | Bangla | `SET_BRIGHTNESS` | `level_percent = "80"` |
| `"ব্লুটুথ অন করো"` | Bangla | `SET_BLUETOOTH` | `state = "on"` |
| `"ফোন স্টোরেজ চেক করো"` | Bangla | `GET_STORAGE_USAGE` | — |
| `"Scroll down"` / `"Swipe 500 1400 500 400"` | English | `ACCESSIBILITY_SCROLL` / `ACCESSIBILITY_SWIPE` | `direction` / coordinates |
| `"Create zip from authorized files"` | English | `CREATE_AUTHORIZED_ZIP` | — (Owner confirmation + SAF URIs) |

Disallowed commands (SMS/OTP/contacts/call logs, screen text extraction, silent surveillance, shell injection `/shell rm -rf`, or security/consent bypass requests) fail closed with `RejectedSecurity`.

---

## 3. Android OS & Google Play Policy Safeguards

- **Wi-Fi (Android 10+ / API 29+):** Non-system apps cannot toggle Wi-Fi silently; `SystemSettingsController` opens `Settings.Panel.ACTION_WIFI` (or `ACTION_WIFI_SETTINGS`) and reports `NEEDS_USER_ACTION` instead of faking success.
- **Bluetooth (Android 12+ / 13+):** Declares and checks `BLUETOOTH_CONNECT`; on API 33+, opens `Settings.ACTION_BLUETOOTH_SETTINGS` and reports `NEEDS_USER_ACTION`.
- **Brightness & Screen Timeout:** Checks `Settings.System.canWrite(context)` (`WRITE_SETTINGS`) before modifying `SCREEN_BRIGHTNESS` or `SCREEN_OFF_TIMEOUT`; opens `ACTION_MANAGE_WRITE_SETTINGS` when ungranted.
- **Installed Apps:** Uses targeted `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) via `AppInventoryProvider` — never `QUERY_ALL_PACKAGES`. Uninstalls always route through owner-confirmed `Intent.ACTION_DELETE`.
- **Files (SAF Only):** Zero `READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`, or `MANAGE_EXTERNAL_STORAGE`. Only owner-selected Storage Access Framework document URIs are listed or archived (`ZipOutputStream` with path-traversal sanitization).
- **Accessibility Service (`TarmsAccessibilityService`):** Opt-in only via Android Accessibility Settings, `onAccessibilityEvent` is a no-op (never scrapes screen events), protected permission/installer UI packages and password fields are blocked, and `LOCK_DEVICE` uses official `GLOBAL_ACTION_LOCK_SCREEN` (API 28+) rather than abusive Device Admin locking.
- **Screen Sharing:** Triggered via interactive Android `MediaProjection` consent and bounded by `ScreenShareForegroundService` (`foregroundServiceType="mediaProjection"`).

---

## 4. Technical Privacy Boundary

`CommandTranslationInput` strictly accepts only:
1. `commandText: String`
2. `supportedActions: List<ActionSchema>` (static public action definitions from `AndroidActionRegistry`)
3. `languageHint: CommandLanguageHint`

Verified by reflection audit in `PrivacyIsolationTest`: zero `Context`, `DeviceDiagnosticsProvider`, `AppInventoryProvider`, `FileManagementController`, `TarmsPreferencesDataSource`, `TelegramCredentialVault`, or `AccessibilityNodeInfo` references exist anywhere in `com.tarms.app.intelligence.*`.

---

## 5. Verification Status

- **Backend (`tarms-backend`):** `npm --prefix backend run check && npm --prefix backend test` — **18/18 tests passed** (includes end-to-end `NL_DEVICE_COMMAND` enqueue, heartbeat delivery, device ack forwarding to Telegram, and fail-closed rejection of `/shell rm -rf`).
- **Android Build & Test Suite:** Pending final Gradle test/lint/assemble summary below.
- **Physical Device / Emulator Note:** This execution environment has no Android emulator or `adb`; end-to-end device runtime tests (`TarmsAccessibilityService`, `MediaProjection`, physical `WRITE_SETTINGS` / `Settings.Panel.ACTION_WIFI`) are validated via Robolectric + JVM unit tests and require manual verification on a physical Android device.
