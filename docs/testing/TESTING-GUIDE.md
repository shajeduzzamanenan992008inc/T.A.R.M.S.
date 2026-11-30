# Testing & Verification Guide — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan

---

## 1. Automated Test Coverage Overview

### Android JVM & Robolectric Suite (`app/src/test/`)
Executed via `gradle :app:testDebugUnitTest --console=plain` (`51` automated tests across `11` suites — all passing, `0` failures, `0` skipped):

| Test Suite | Tests | Scope Verified |
| :--- | :---: | :--- |
| `Phase3PairingAndSessionRepositoryTest` | 6 | Keystore ECDSA device enrollment, single-use pairing code verify + replay rejection, `401` auth fail-closed, offline heartbeat -> unverified state, server clock-skew expiry, server revocation, consent revocation, owner diagnostic approval/denial, token refresh rotation, and guided screen-share revocation termination (`MockWebServer`). |
| `TelegramConnectionRepositoryTest` | 9 | Direct & backend proxy verification, credential vaulting, epoch-gated concurrency cancellation, rollback on storage failure, active connection re-verify, and idempotent disconnect erasure. |
| `TelegramVerificationServiceTest` | 6 | `getMe` -> `getChat` -> `sendChatAction("typing")` HTTP verification, HTTPS enforcement, proxy `/v1/telegram/connect` + `/v1/telegram/verify`, and secret redaction. |
| `TelegramGatewayContractTest` | 2 | Consented summary publishing & session event forwarding over HTTPS proxy. |
| `SecurityValidatorTest` | 8 | HTTPS endpoint enforcement, token/Chat ID regex validation, fail-closed `evaluateSessionAccess()`, and sensitive string redaction. |
| `TelegramValidationAndVaultTest` | 5 | Keystore AES-256-GCM vault sealing/unsealing, corruption fail-closed handling, and token/Chat ID validator rules. |
| `PairingCodeGeneratorTest` | 1 | `SecureRandom` unambiguous pairing code entropy, format, and 5-minute TTL bounds. |
| `PairingAndConsentUseCasesTest` | 3 | Consent gating on pairing initiation/verification and immediate pairing/session revocation on consent reset. |
| `Phase3UiRobolectricTest` | 2 | `PairingContent` Keystore identity/attempt count + Unpair dialog confirmation, and `RemoteSessionContent` diagnostic approval/denial & offline fail-closed UI controls. |
| `RemoteSessionAndScreenShareRobolectricTest` | 3 | Guided `MediaProjection` scope gating, token refresh/status UI callbacks, `RemoteSessionViewModel` consent-cancel & emergency-revoke stop, and `AuditLogsViewModel` `SECURITY_ALERT` preservation. |
| `TelegramConnectionRobolectricTest` | 6 | `TelegramSetupScreen` input validation/IME/Show-Hide toggle/error states, `SettingsViewModel` telemetry-to-consent sync, live re-verify, and disconnect flows. |

### Backend Service Suite (`backend/test/`)
Executed via `npm --prefix backend run check && npm --prefix backend test` (`4` Node.js integration & database test files):

- `backend/test/backend.test.js`: End-to-end HTTP lifecycle over live local HTTP server (`/v1/health`, `/v1/ready`, device registration, pairing initiation/verification, replay rejection, 3-attempt lockout, unpair, session creation/refresh/heartbeat/revocation, clock-skew expiration, diagnostic request/upload, guided screen-share state sync, audit trail, webhook secret validation, operator command authorization, and rate limiting).
- `backend/test/database.test.js`: SQLite WAL configuration verification, `001_initial_schema.sql` schema migrations, device/auth and webhook `update_id` replay persistence across DB reopen/restart, legacy JSON state import into SQLite, and `logger.js` automatic redaction of bot/Bearer tokens and Chat IDs.

---

## 2. Running All Verification Checks

### Android (Container / CI)
```bash
# 1. Run JVM + Robolectric test suite (container uses `gradle`; workstation/CI uses `./gradlew`)
gradle :app:testDebugUnitTest --console=plain

# 2. Run Android Lint static analysis
gradle :app:lintDebug --console=plain

# 3. Assemble debug & R8 release builds
gradle :app:assembleDebug --console=plain
gradle :app:assembleRelease --console=plain
```

### Backend (Node.js 22.13+)
```bash
npm --prefix backend run check
npm --prefix backend test
```

---

## 3. Known Environmental Boundaries

- **Headless Container Constraint:** No physical Android device or `adb` emulator exists inside the build container; real-device `AndroidKeyStore` hardware/TEE execution, `MediaProjection` OS capture dialogs, and live `api.telegram.org` network calls require owner validation on physical Android hardware and deployed cloud infrastructure.
- **CI Workflow Scope:** `.github/workflows/android-ci.yml` configures both Android Gradle CI (`testDebugUnitTest`, `lintDebug`, `assembleDebug`) and `backend` CI (`npm run check`, `npm test`), pending remote GitHub Actions trigger after repository push.
