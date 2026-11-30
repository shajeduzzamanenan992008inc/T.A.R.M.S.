# Threat Model — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Posture:** Zero-Trust, Consent-First, Fail-Closed  
**Android Package:** `com.tarms.app`

---

## 1. Trust Boundaries & Assets

### Protected Assets
1. **Telegram Bot Credentials** (`botToken`, `chatId`) — control access to the operator Telegram channel.
2. **Device Enrollment Identity** (`AndroidKeyStore` ECDSA P-256 private key) & **Bearer Tokens** (`deviceToken`, `sessionToken`, `refreshToken`) — authorize pairing, heartbeats, diagnostic requests, and guided screen share metadata.
3. **Owner Consent State** (`ConsentRecord`) — legal/ethical authorization boundary gating telemetry and session scopes.
4. **Device Telemetry & Diagnostic Snapshots** (`DeviceSnapshot`) — battery, RAM, storage, OS patch level, and network transport metadata.
5. **Operator Telegram Identity** (`TELEGRAM_ALLOWED_CHAT_IDS`, paired `operatorChatId`) — ensures only explicitly authorized operator chats can inspect paired devices or request diagnostics.

### Trust Boundaries
- **UI -> Domain/Repository:** Compose screens have zero direct access to OkHttp, Keystore, or telemetry APIs.
- **Android Client -> Backend API:** Enforced `https://` transport, ECDSA pairing challenge signing, Bearer session tokens, and server-authoritative clock/revocation checks.
- **Telegram Cloud -> Backend Gateway:** Constant-time `X-Telegram-Bot-Api-Secret-Token` webhook header verification, persistent `update_id` replay deduplication, and per-chat rate limiting.
- **Local App Storage -> OS/Backup:** `android:allowBackup="false"`, `data_extraction_rules.xml`, and hardware/software Keystore AES-256-GCM encryption.

---

## 2. STRIDE Analysis & Mitigations

| Category | Threat | Concrete Mitigation in T.A.R.M.S. | Verification Coverage |
| :--- | :--- | :--- | :--- |
| **Spoofing** | Rogue device impersonating an enrolled `deviceId` | Backend derives `deviceId = dev_<sha256(spki)[:24]>` from verified SPKI ECDSA P-256 public key and validates ECDSA signatures during `/v1/pairing/verify`. | `backend/test/backend.test.js`, `Phase3PairingAndSessionRepositoryTest` |
| **Spoofing** | Unauthorized Telegram user sending bot commands | `TelegramGateway` checks numeric sender chat against `TELEGRAM_ALLOWED_CHAT_IDS` + paired `operatorChatId` and rejects cross-device queries. | `backend/test/backend.test.js` |
| **Spoofing** | Forged Telegram webhook POST requests | Timing-safe (`crypto.timingSafeEqual`) validation of `X-Telegram-Bot-Api-Secret-Token`. | `backend/src/telegramGateway.js`, `backend/test/backend.test.js` |
| **Tampering / Replay** | Replaying pairing codes or Telegram webhook `update_id`s | Single-use pairing challenges (`consumed_code_hashes`), 5-minute TTL, 3-attempt lockout; persistent SQLite `processed_telegram_updates` table survives backend restarts. | `Phase3PairingAndSessionRepositoryTest`, `backend/test/database.test.js` |
| **Tampering** | Client system clock manipulated to extend expired session | Client computes `serverClockOffsetMs` and checks expiration against authoritative `serverTimeEpochMs` from `/v1/sessions/:id/heartbeat`. | `DefaultPairingRepository.kt`, `Phase3PairingAndSessionRepositoryTest` |
| **Repudiation** | Silent/unlogged remote actions or log tampering | Append-only redacted `audit_events` (SQLite) and `AuditLogRepository` (Android); `clearNonSecurityLogs()` preserves `SECURITY_ALERT` entries. | `RemoteSessionAndScreenShareRobolectricTest`, `backend/test/backend.test.js` |
| **Information Disclosure** | Bot token or session bearer leaked in logs, stack traces, or backups | `RedactingHttpLogger`, `SecurityValidator.redactSecrets()`, `backend/src/logger.js` automatic redaction, `KeystoreTelegramCredentialVault` + `KeystoreDeviceAuthVault`, `allowBackup="false"`. | `TelegramValidationAndVaultTest`, `backend/test/database.test.js` |
| **Information Disclosure** | Cleartext HTTP interception / MITM | `usesCleartextTraffic="false"`, `network_security_config.xml`, `SecurityValidator.validateHttpsEndpoint()`, `HttpsEnforcementInterceptor`. | `SecurityValidatorTest`, `TelegramVerificationServiceTest` |
| **Denial of Service** | Telegram command flooding / pairing brute-force | Per-chat sliding-window rate limiter in `TelegramGateway`; 3-attempt challenge lockout; `Idempotency-Key` support on mutating requests. | `backend/src/telegramGateway.js`, `backend/test/backend.test.js` |
| **Elevation of Privilege** | Covert surveillance / silent screen capture | Explicitly excluded at architecture/manifest level: zero Accessibility service, zero `SYSTEM_ALERT_WINDOW`, zero `READ_SMS`/`CALL_LOG`, zero background `MediaProjection`; screen share requires explicit OS consent dialog (`createScreenCaptureIntent()`), active `GUIDED_SCREEN_SHARE` scope, and persistent notification. | `RemoteSessionAndScreenShareRobolectricTest`, `PermissionsViewModel.kt`, `AndroidManifest.xml` |

---

## 3. Residual Risks Requiring External Infrastructure

1. **TLS Termination & Pinning:** Production cloud hosting and optional `CertificatePinner` host certificates must be provisioned by the deployer.
2. **Dedicated Production Release Signing:** Release APKs/AABs require the owner's production Android upload/release keystore outside source control.
3. **Host OS Security:** Hardware-backed StrongBox/TEE Keystore availability depends on physical target Android devices.
