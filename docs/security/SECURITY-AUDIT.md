# Security Audit Report — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`  
**Audit Date:** 2026-11-28

---

## 1. Executive Summary

T.A.R.M.S. enforces a **zero-trust, consent-first, fail-closed** security posture across both the Android client (`app/`) and the Node.js 22+ + SQLite backend service (`backend/`). Automated verification confirms **zero hardcoded secrets or legacy branding**, **0 Android Lint security/error findings**, **51/51 passing Android unit/Robolectric security & UI tests**, and **4/4 passing backend security/database integration tests**.

---

## 2. Static & Architectural Controls Audited

| Audit Area | Verified Finding | Evidence |
| :--- | :--- | :--- |
| **Hardcoded Secrets & Tokens** | **PASS** — Zero real bot tokens, private keys, Chat IDs, or API secrets exist in `app/src/`, `backend/src/`, `.github/`, or docs. Dummy test tokens exist solely inside `app/src/test/`. | Repo regex grep scan (`CLEAN` outside test fixtures) |
| **Legacy Branding & Archive Isolation** | **PASS** — Zero occurrences of legacy branding in production source/docs; legacy archive (`jadx-report.json`, `resources/`, `sources/`, `smali/`) remains read-only and excluded from Gradle builds. | Repo grep scan + clean archive status |
| **Android Keystore Vaults & Identity** | **PASS** — ECDSA P-256 identity (`AndroidKeyStoreDeviceIdentityManager`) + AES-256-GCM credential vaults (`KeystoreTelegramCredentialVault`, `KeystoreDeviceAuthVault`) use hardware/keystore keys and fail closed on tamper/absence. | `TelegramValidationAndVaultTest`, `Phase3PairingAndSessionRepositoryTest` |
| **Transport Security (HTTPS)** | **PASS** — `android:usesCleartextTraffic="false"`, `network_security_config.xml`, `SecurityValidator.validateHttpsEndpoint()`, and `HttpsEnforcementInterceptor` block cleartext HTTP egress. | `SecurityValidatorTest`, `TelegramVerificationServiceTest` |
| **Backup & Data Extraction Hardening** | **PASS** — `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `data_extraction_rules.xml` prevent cross-device/cloud backup extraction of vault ciphertext and preferences. | `AndroidManifest.xml`, `app/src/main/res/xml/` |
| **Consent & Permission Minimalism** | **PASS** — Only `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (optional Android 13+), `FOREGROUND_SERVICE`, and `FOREGROUND_SERVICE_MEDIA_PROJECTION` are declared. Zero storage/SMS/call/contacts/Accessibility/overlay permissions. Diagnostics opt-in is synchronized cleanly across `PermissionsPrivacyScreen` and `SettingsScreen`. | `AndroidManifest.xml`, `PermissionsViewModel.kt`, `SettingsViewModel.kt`, `TelegramConnectionRobolectricTest` |
| **Guided Screen Share (`MediaProjection`)** | **PASS** — Strictly user-initiated via OS `createScreenCaptureIntent()`, gated by active `GUIDED_SCREEN_SHARE` scope, visible persistent `ScreenShareForegroundService` notification with Stop action, and instant cancellation on revoke/`401`/`403`. Zero video saved to disk. | `AndroidScreenShareController`, `ScreenShareForegroundService`, `RemoteSessionAndScreenShareRobolectricTest` |
| **Pairing Replay, Skew & Auth Enforcement** | **PASS** — Single-use codes (`consumed_code_hashes`), 5-min TTL, 3-attempt lockout, SPKI public-key `dev_<sha256>` binding, short-lived token refresh, `serverTimeEpochMs` skew checks, and offline fail-closed state. | `Phase3PairingAndSessionRepositoryTest`, `backend/test/backend.test.js` |
| **Backend Webhook, Rate-Limit & Logging** | **PASS** — Timing-safe `X-Telegram-Bot-Api-Secret-Token` validation, SQLite-persisted `update_id` replay deduplication across restarts, operator Chat ID allowlisting, sliding-window rate limiting, HTTP security headers, and `logger.js` secret redaction. | `backend/src/telegramGateway.js`, `backend/src/logger.js`, `backend/test/database.test.js` |
| **Android Lint Static Check** | **PASS** — `gradle :app:lintDebug` reported **0 Errors, 0 Fatals**, and 35 benign warnings (version hints, `OldTargetApi`, `ModifierParameter`, `ObsoleteSdkInt`, `UnusedResources`, `MonochromeLauncherIcon`). | `app/build/reports/lint-results-debug.xml` |

---

## 3. External Dependencies / Owner Responsibilities

1. **Production Release Signing Keystore:** Managed externally via Gradle injected signing properties at distribution time (never committed).
2. **Production TLS & Domain Pinning:** Public HTTPS deployment and optional `CertificatePinner` host pinning depend on the owner's chosen hosting domain.
3. **Live Hardware & Store Review:** Physical Android 13–15 validation and Google Play foreground-service declaration (`mediaProjection`) remain external release steps.
