# T.A.R.M.S. Versioned HTTPS API Contract (`/v1`)

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Protocol Version:** `1` (`AppConfig.CLIENT_PROTOCOL_VERSION`)  
**Android Client Interface:** [`TarmsBackendApi.kt`](../../app/src/main/java/com/tarms/app/networking/api/TarmsBackendApi.kt)  
**Android DTOs:** [`PairingDtos.kt`](../../app/src/main/java/com/tarms/app/networking/dto/PairingDtos.kt), [`TelegramDtos.kt`](../../app/src/main/java/com/tarms/app/networking/dto/TelegramDtos.kt)  
**Backend Implementation:** [`backend/src/app.js`](../../backend/src/app.js)

---

## 1. Transport, Headers & Error Format

- **Transport:** HTTPS-only enforced on Android by `HttpsEnforcementInterceptor` and `network_security_config.xml` (`cleartextTrafficPermitted="false"`).
- **Common Request Headers:**
  - `Authorization: Bearer <deviceToken | sessionToken>` (on authenticated endpoints)
  - `X-Request-Id: <uuid>` (echoed in response headers and error payloads)
  - `Idempotency-Key: <key>` (required/supported on mutating `POST` operations; cached for 300 seconds)
- **Standard Error Response (`BackendErrorDto`):**
  ```json
  {
    "code": "ERROR_CODE",
    "message": "Human-readable error description (secret-redacted)",
    "requestId": "req-uuid",
    "retryable": false,
    "serverTimeEpochMs": 1750000000000
  }
  ```
- **Retry & Timeout Policy (`BackendCallHelper.kt`, `AppModule.kt`):**
  - OkHttp timeouts: `15s` connect, `15s` read, `15s` write.
  - Bounded transient retries (`maxAttempts = 2`, exponential backoff starting at `150ms`) on `IOException` and HTTP `502`/`503`/`504` ONLY for idempotent operations.
  - HTTP `401`/`403`/`409`/`410`/`429` **never retry** and trigger fail-closed local revocation/lockout handling.

---

## 2. Health & Readiness Endpoints

### `GET /v1/health` (Public)
Returns service liveness and Telegram bridge configuration status.
- **Response `200` (`HealthCheckResponseDto`):**
  `{ "status": "OK", "serverTimeEpochMs": <long>, "telegramBridgeReady": <boolean> }`

### `GET /v1/ready` (Public)
Runs SQLite `PRAGMA integrity_check` and verifies applied migrations (`schema_migrations`).
- **Response `200` / `503`:**
  `{ "status": "READY" | "NOT_READY", "database": { "ok": true, "driver": "node:sqlite", "integrity": "ok", "migrationsApplied": 1 }, "telegramBridgeReady": <boolean>, "serverTimeEpochMs": <long> }`

---

## 3. Device Registration & Cryptographic Identity

### `POST /v1/devices/register` (Public; Idempotent)
Registers an Android device with its Keystore-backed ECDSA P-256 SPKI public key.
- **Validation:** Backend derives `deviceId = "dev_" + sha256(spkiDer).hex[0..24]` and rejects mismatches with `400 DEVICE_IDENTITY_MISMATCH`.
- **Request (`DeviceRegisterRequestDto`):** `requestId`, `idempotencyKey`, `deviceId`, `deviceModel`, `androidRelease`, `sdkInt`, `publicKeyAlgorithm`, `devicePublicKeyBase64`, `publicKeyFingerprint`, `appVersion`, `clientProtocolVersion`.
- **Response `200` (`DeviceRegisterResponseDto`):** `registered`, `deviceId`, `deviceToken`, `registeredAtEpochMs`, `serverTimeEpochMs`, `status`, `message`.

### `GET /v1/devices/{deviceId}/authorization` (Bearer `deviceToken` or `sessionToken`)
Returns authoritative pairing and revocation state for the authenticated device (`403 DEVICE_IDENTITY_MISMATCH` if `deviceId != token.deviceId`).

### `POST /v1/devices/unpair` (Bearer `deviceToken`; Idempotent)
Revokes all sessions for the device, deletes active pairing challenges, clears `device_token_hash`, and marks device `UNPAIRED`.

---

## 4. Secure Device Pairing

### `POST /v1/pairing/initiate` (Bearer `deviceToken`; Idempotent)
Registers a single-use pairing code hash on the backend with ECDSA signature verification over:
`INITIATE|<deviceId>|<sha256(code)>|<expiresAtEpochMs>`
- Enforces `PAIRING_TTL_MS` (default 5 min), `PAIRING_MAX_ATTEMPTS` (default 3), and blocks replay of previously consumed codes (`409 PAIRING_CODE_REPLAY`).

### `POST /v1/pairing/verify` (Bearer `deviceToken`; Idempotent)
Verifies single-use pairing code and ECDSA signature over:
`VERIFY|<deviceId>|<sha256(code)>|<clientTimestampEpochMs>`
- **Security Controls:** Lockout checked *before* consumed-code ledger (`429 PAIRING_LOCKED_OUT`); wrong attempts decrement `attemptsRemaining` and lock out on `0`; single-use code hash marked consumed immediately; issues `sessionId`, short-lived `sessionToken`, `refreshToken`, and `scopes` (`DIAGNOSTICS_READ_ONLY`, `SESSION_STATUS_SYNC`, `GUIDED_SCREEN_SHARE`).

---

## 5. Support Session Lifecycle & Token Refresh

### `POST /v1/sessions` (Bearer `deviceToken` or `sessionToken`; Idempotent)
Starts a scoped support session for a verified pairing. Verifies ECDSA signature over:
`SESSION_CREATE|<deviceId>|<pairingSessionId>|<commaScopes>|<clientTimestampEpochMs>`
- Blocks duplicate active sessions (`409 SESSION_ALREADY_ACTIVE`).

### `POST /v1/sessions/refresh` (Body: `sessionId`, `refreshToken`)
Rotates short-lived `sessionToken` and `refreshToken` (single-use refresh token rotation). Rejects revoked/expired sessions (`403 SESSION_REVOKED_OR_EXPIRED`).

### `GET /v1/sessions/{sessionId}` (Bearer Auth)
Authoritative status & server clock synchronization (`AUTHORIZED`, `REVOKED`, `EXPIRED`).

### `POST /v1/sessions/{sessionId}/heartbeat` (Bearer Auth)
Verifies ECDSA signature (`HEARTBEAT|<deviceId>|<sessionId>|<clientTimestampEpochMs>`), checks server revocation & expiry, updates `last_heartbeat_epoch_ms`, and returns any `pendingDiagnosticRequest` queued from Telegram `/diagnostics`.

### `POST /v1/sessions/{sessionId}/screenshare` (Bearer Auth)
Records `active: true | false` for `GUIDED_SCREEN_SHARE` foreground `MediaProjection` state (`403 SCOPE_NOT_AUTHORIZED` if scope inactive; zero frame upload).

### `POST /v1/sessions/revoke` (Bearer Auth; Idempotent)
Immediately revokes the session (`revoked = true`, `screenShareActive = false`) and logs a `SECURITY_ALERT` audit event.

---

## 6. Owner-Approved Diagnostics & Audit

### `POST /v1/diagnostics/request` (Bearer Auth; Idempotent)
Queues a pending `DIAGNOSTICS_READ_ONLY` request (`expiresAtEpochMs = now + 120s`).

### `POST /v1/diagnostics/report` (Bearer Auth; Idempotent)
Requires `approvedByOwner === true` (`403 OWNER_APPROVAL_REQUIRED` otherwise) and ECDSA signature over:
`DIAG|<requestId>|<deviceId>|<sessionId>|<snapshot.capturedAtEpochMs>`.

### `GET /v1/audit/events` (Bearer Auth)
Returns secret-redacted backend audit events scoped exclusively to the authenticated `deviceId`.

---

## 7. Server-Side Telegram Bot Gateway

- `POST /v1/telegram/connect` — Validates bot token & chat reachability (`getMe`, `getChat`, `sendChatAction`), encrypts token server-side (`AES-256-GCM`), returns opaque `connectionToken` (bot token never returned).
- `POST /v1/telegram/verify` — Live server-side re-verification using `connectionToken`.
- `POST /v1/telegram/disconnect` — Revokes `connectionToken` and wipes `encrypted_bot_token`.
- `POST /v1/telegram/gateway/events` (Bearer Auth; Idempotent) — Forwards approved session/diagnostic summaries to Telegram.
- `POST /v1/telegram/webhook` — Verifies `X-Telegram-Bot-Api-Secret-Token` with `crypto.timingSafeEqual`, rejects duplicate `update_id` (`409`), rate-limits per chat, enforces operator allowlist & cross-device isolation, and executes strictly allowlisted commands: `/start`, `/help`, `/devices`, `/status`, `/device_info`, `/diagnostics`, `/session`, `/revoke`.
