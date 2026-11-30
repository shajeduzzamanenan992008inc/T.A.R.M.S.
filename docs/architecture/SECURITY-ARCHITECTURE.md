# Security Architecture — T.A.R.M.S.

**Security Posture:** Zero-Trust, Consent-First, Fail-Closed  
**Application ID:** `com.tarms.app`

---

## 1. Core Security Guarantees

| Control | Implementation |
| :--- | :--- |
| **No Hardcoded Secrets** | Zero Telegram bot tokens, Chat IDs, API keys, or backend credentials exist in source code, `BuildConfig`, Gradle files, or resources. |
| **Keystore AES-256-GCM Vaults** | User-configured Telegram credentials (`tarms_telegram_vault.bin`) and device/session/refresh Bearer tokens (`tarms_device_auth_vault.bin`) are sealed via `AndroidKeyStore` (`AES/GCM/NoPadding`) — never stored in plaintext DataStore, SharedPreferences, or Room. |
| **ECDSA P-256 Device Identity** | `AndroidKeyStoreDeviceIdentityManager` generates a device-bound ECDSA P-256 keypair inside `AndroidKeyStore`, signs pairing verification payloads, and prevents device impersonation on the backend (`dev_<sha256(spki)[:24]>`). |
| **Secret Redaction** | `RedactingHttpLogger`, `SecurityValidator.redactSecrets()`, and `backend/src/logger.js` scrub `/bot<token>` paths, Telegram tokens, chat IDs, and Bearer tokens from HTTP logs, server JSON logs, exception messages, UI errors, and audit records. |
| **HTTPS-Only Transport** | `android:usesCleartextTraffic="false"`, `network_security_config.xml` (`cleartextTrafficPermitted="false"`), `SecurityValidator.validateHttpsEndpoint()`, and `HttpsEnforcementInterceptor` rejecting non-HTTPS requests at the OkHttp layer. |
| **Explicit Owner Consent** | `ConsentRecord` requires affirmative opt-in to the T.A.R.M.S. Privacy & Remote Support Charter before registration, pairing, or remote sessions unlock. Diagnostics opt-in stays synchronized across `PermissionsPrivacyScreen` and `SettingsScreen`; global revocation stops active sessions and screen share immediately. |
| **Single-Use Expiring Pairing Codes** | `PairingCodeGenerator` uses `java.security.SecureRandom` for 8-character unambiguous codes with a 5-minute TTL, backed by server-side single-use replay rejection (`consumed_code_hashes`) and 3-attempt brute-force lockout. |
| **Fail-Closed Authorization & Token Refresh** | `SecurityValidator.evaluateSessionAccess()` denies remote support access unless consent is active, pairing is `PAIRED`, an authorized server session token is valid, server clock-skew-adjusted expiry has not passed, and recent heartbeat authorization holds. `POST /v1/sessions/refresh` rotates short-lived session tokens without reusing revoked credentials. |
| **Audit Logging** | `SecurityAuditLogger` (Android DataStore) and `audit_events` (SQLite) append redacted security, consent, pairing, diagnostic approval, and screen-share events; clearing routine logs preserves `SECURITY_ALERT` records. |
| **Backup & Reinstall Hardening** | `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `data_extraction_rules.xml` prevent backup/transfer extraction; missing Keystore keys fail closed to `Disconnected` / unregistered state on reinstall. |

---

## 2. Pairing, Session & Screen-Share Lifecycle

```text
[UNPAIRED] ──(Consent + Register ECDSA + Generate Code)──▶ [CODE_GENERATED (5m TTL, 3 attempts)]
    ▲                                                                  │
    │                                                     (Signed Backend Verify)
(Unpair / Consent Revoked / Server Revoked)                            ▼
    └─────────── [EXPIRED / REVOKED] ◀──────── [PAIRED -> SCOPED SESSION (Heartbeat + Refresh)]
                                                                       │
                                           (GUIDED_SCREEN_SHARE Scope + OS MediaProjection Dialog)
                                                                       ▼
                                               [ScreenShareForegroundService + Instant Stop]
```

1. **Enrollment & Verification:** Only allowed if `ConsentRecord.isAccepted == true` and an HTTPS backend endpoint is configured. Never treats a locally generated pairing code as proof of authorization.
2. **Diagnostic Approvals:** Telegram `/diagnostics` commands enqueue a server-authorized `PendingDiagnosticRequest`. The Android app surfaces explicit **Approve** and **Deny** actions; denying captures zero snapshots, and approving uploads a single signed read-only snapshot.
3. **Guided Screen Sharing (`MediaProjection`):** Strictly requires active consent, paired authorized session, `GUIDED_SCREEN_SHARE` active scope, and user approval of Android's OS `MediaProjectionManager.createScreenCaptureIntent()` dialog. `ScreenShareForegroundService` maintains a persistent notification with a one-tap Stop action; consent/session revocation or server `401`/`403` terminates sharing immediately. Zero frames are written to disk or silently recorded in the background.

---

## 3. Backend & Telegram Gateway Hardening (`backend/`)

- **SQLite WAL Persistence (`001_initial_schema.sql`):** Foreign-key enforced relational tables with `CHECK` constraints, transactional writes, and readiness verification (`GET /v1/ready`).
- **Webhook & Polling Protection:** Timing-safe `X-Telegram-Bot-Api-Secret-Token` check, persisted `update_id` replay deduplication across restarts, `TELEGRAM_ALLOWED_CHAT_IDS` allowlist enforcement, per-chat sliding-window rate limiting, and AES-256-GCM sealing of `BACKEND_PROXY` bot tokens under `TARMS_TOKEN_SECRET`.
- **Security Headers:** All HTTP responses include `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Strict-Transport-Security`, `Cache-Control: no-store`, and `X-Request-Id`.
