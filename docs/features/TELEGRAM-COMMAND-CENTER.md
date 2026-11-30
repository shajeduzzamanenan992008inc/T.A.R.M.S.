# TELEGRAM COMMAND CENTER (C1–C4)

## C1 — Interactive menu

`telegramGateway.js` renders an inline keyboard backed by single-use `cb_<nonce>` callback tokens persisted in `telegram_callback_nonces` (action, payload, `expires_at_epoch_ms`, `consumed_at_epoch_ms`).

Handled actions: `MENU_HOME`, `MENU_DEVICES`, `MENU_STATUS`, `MENU_DEVICE_INFO`, `MENU_DIAGNOSTICS`, `MENU_SESSIONS`, `MENU_SECURITY`, `MENU_REPORTS`, `MENU_HELP`, `ALERT_ACK`, `CMD_APPROVE`, `CMD_REJECT`, `CMD_EXEC`, uninstall confirm/cancel.

Guarantees: nonce must exist, be unexpired and unconsumed; the callback owner must equal the operator chat; the target device must resolve through `canAccessDevice`. Replay returns a rejection and is audited.

## C2 — Command state machine

Allowlist (`ALLOWED_REMOTE_COMMANDS`): `REFRESH_TELEMETRY`, `RUN_NETWORK_DIAGNOSTICS`, `SYNC_APP_INVENTORY`, `GENERATE_SIGNED_REPORT`, `START_SUPPORT_SESSION`, `STOP_SUPPORT_SESSION`, `REQUEST_GUIDED_SCREEN_SHARE`, `LOCK_TIME_LIMITED_GRANT`, `REVOKE_SESSION`.

Transitions: `PENDING → AUTHORIZED|REJECTED|EXPIRED|CANCELLED`; `AUTHORIZED → DELIVERED|AWAITING_DEVICE_APPROVAL|EXECUTING|COMPLETED|REJECTED|EXPIRED|CANCELLED|FAILED`; terminal states have no outgoing edges. Illegal transitions return `409 INVALID_STATE_TRANSITION`. Every command carries `command_id`, owner chat, device, TTL, idempotency at the HTTP layer, and timeline/audit entries.

High-risk commands require TOTP when 2FA is enrolled; policy profiles can additionally require biometric confirmation or deny the command outright.

## C3 — Alerts

| Alert | Source | Status |
|---|---|---|
| `LOW_BATTERY` | telemetry evaluation, hysteresis + charging awareness | existing |
| `DEVICE_OFFLINE` | heartbeat/telemetry grace window | existing |
| `DEVICE_RECOVERED` | offline alert resolution | existing |
| `DEVICE_PAIRED` | pairing verification | **added in this task** |
| `SESSION_STARTED` | scoped session activation | **added** |
| `SESSION_REVOKED` | owner revocation (`SECURITY_ALERT`) | **added** |
| `DIAGNOSTIC_COMPLETED` | owner-approved diagnostic upload | **added** |
| `COMMAND_FAILED` | device acknowledgement with `FAILED` | **added** |

New alerts flow through `emitLifecycleAlert()` in `app.js` / the command ack route: notification preference must be enabled, maintenance windows may suppress non-security alerts, content is passed through `redactSecrets`, and the dedup key prevents duplicates.

Remaining: `SESSION_EXPIRED`, `PAIRING_REQUESTED`, exponential retry backoff, per-type rate limiting.

## C4 — Command history (extended in this task)

`GET /v1/commands` query parameters:

| Param | Meaning |
|---|---|
| `deviceId` | single device (must be owned) |
| `status` | terminal/intermediate status filter |
| `commandType` | allowlisted type filter |
| `fromEpochMs` / `toEpochMs` | creation-time window |
| `limit` | 1–200, default 50 |
| `includeResult` | `true` to include the raw device result |

The response returns `commands`, `total`, `returned`, `limit`, `filters` and `serverTimeEpochMs`. Each entry is an allowlisted projection (`commandId`, device, session, type, source, status, approval/TOTP/biometric flags, timestamps, `expired`, redacted `resultSummary`, `errorCode`). Payloads and results are never included unless explicitly requested.

Tests: `backend/test/command_history_and_alerts.test.js` asserts filters, ordering, pagination, owner isolation and omission of raw results.

Remaining: an Android history screen consuming this endpoint.
