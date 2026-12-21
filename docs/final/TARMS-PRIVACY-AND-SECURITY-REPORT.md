# T.A.R.M.S. — Privacy and Security Report

**Package:** `com.tarms.app`  
**Verification Date:** 2026-12-21  

---

## 1. Security Boundary Architecture

```
Telegram Bot API (HTTPS only)
  -> Authorized Owner Chat ID Gate (CommandValidator.authorizeSender)
       [Unauthorized / Replay / Bot-Token Pattern DROPPED HERE]
  -> Stateless Local Translator (CommandTranslator.translate(rawText: String))
       [Zero Android Context, zero device/personal data]
  -> Action & Parameter Bounds Validator (CommandValidator.validateAction)
       [Rejects shell-like chars, out-of-range coords/percentages/timeouts]
  -> Native Android Executor (official APIs / owner confirmation dialogs)
  -> Separate Redacted Telegram Reply Channel (never fed back to translator)
```

---

## 2. Verified Security Controls

| Control | Evidence | Status |
|---|---|---|
| Owner-only Chat ID authorization | `CommandValidator.authorizeSender` runs before translation; verified in `CommandTranslatorAndPipelineTest` | **PASS** |
| Translator isolation from Android/device data | Zero-arg constructor and reflection field check in `CommandTranslatorAndPipelineTest` + `PrivacyIsolationTest` | **PASS** |
| Prohibited private data blocking | SMS, OTP, Contacts, Call Logs, Photos/Videos, Location, Camera, Microphone, Screen Contents, and Personal Files immediately return `CommandAction.Prohibited` | **PASS** |
| Bot-token leak prevention & redaction | `SecurityValidator.containsProhibitedBotTokenPattern` + `redactSecrets`; CI grep scan found `0` matches across `app/src/main`, `backend/src`, `.github`, `README.md`, `docs` | **PASS** |
| Backend/signing secret isolation from APK | `app/build.gradle.kts` `secrets.ignoreList` excludes `TARMS_.*`, `TELEGRAM_WEBHOOK_SECRET`, `TURN_.*`, and all backend runtime keys | **PASS** |
| Transport & backup hardening | `AndroidManifest.xml`: `usesCleartextTraffic="false"`, `allowBackup="false"`, `fullBackupContent="false"`, `network_security_config.xml` system trust anchors only | **PASS** |
| Accessibility privacy | `tarms_accessibility_service.xml`: `canRetrieveWindowContent="false"`, `accessibilityEventTypes=""`, `canRequestFilterKeyEvents="false"`, no-op `onAccessibilityEvent` | **PASS** |
| No silent install/uninstall/capture | Play Store opens listing/search; uninstall uses `Intent.ACTION_DELETE`; screen share always requires `MediaProjection` consent | **PASS** |
| Duplicate & destructive replay protection | Durable update offset + processed command/update ID sets + `RequestUninstallApp` excluded from `RepeatLastCommand` | **PASS** |
| Disconnect kills execution & suppresses auto-reconnect | `DefaultTelegramConnectionRepository.disconnect()` wipes Keystore/DataStore, sets `autoConnectSuppressed = true`, stops `TelegramCommandPoller` | **PASS** |

---

## 3. Prototype Secret Warning

When building debug/prototype APKs with `TELEGRAM_BOT_TOKEN` injected via `.env` / AI Studio Secrets into `BuildConfig`, anyone with access to the APK can decompile and extract embedded strings. Do **not** share generated APKs publicly or with unauthorized individuals; for production distribution, keep the bot token exclusively on the HTTPS backend proxy.
