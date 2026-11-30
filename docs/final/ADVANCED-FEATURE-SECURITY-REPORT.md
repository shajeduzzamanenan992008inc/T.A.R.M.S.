# ADVANCED FEATURE SECURITY REPORT

## Changes reviewed in this task

1. `backend/src/app.js` — `emitLifecycleAlert()` plus four call sites (pairing, session start, revocation, diagnostic upload).
2. `backend/src/advancedRoutes.js` — command-history query hardening; `COMMAND_FAILED` alert on device acknowledgement.
3. `backend/test/command_history_and_alerts.test.js` — new tests.
4. `backend/test/advanced_features.test.js` — assertion narrowed to battery/offline alerts.

## Threat review

| Risk | Assessment |
|---|---|
| Cross-owner data exposure | Command history filters by `getOwnedDevices(auth.device)` **before** any query filter; a foreign `deviceId` returns an empty set, verified by test. |
| Secret leakage in history | Entries use a fixed allowlist of fields; raw `result` only on `includeResult=true`; `resultSummary` and error text pass through `redactSecrets`. |
| Alert spam / DoS of owner chat | Dedup keys make repeated lifecycle events single alerts; maintenance windows may suppress non-security types; `SESSION_REVOKED` is excluded from suppression by design. |
| Alert content leakage | Titles/messages are built from device model and opaque IDs only; no tokens, no keys, no SDP contents. |
| Preference bypass | Disabled preference short-circuits before `raiseAlert`; verified by test. |
| Notification forging by device | Lifecycle alerts are emitted only by server-side handlers after signature/session validation, never from client-supplied text. |
| Failure disclosure | `COMMAND_FAILED` message includes only the device error code, redacted. |

## Security invariants confirmed in the tested paths

- No arbitrary shell/script execution command exists in the allowlist.
- No command bypasses owner approval for high-risk types.
- No alert or history entry stores a Telegram token, access token, refresh token or private key.
- No cross-device read is possible through `/v1/commands` or `/v1/alerts`.

## Residual risks / unverified

- Alert retries are immediate (max 3) — a sustained Telegram outage could delay delivery without backoff jitter.
- No per-type alert rate limiter; a device flapping battery could still produce resolve/re-raise cycles (bounded by dedup keys, not by time).
- Android-side messages and audit entries were not re-tested in this session.
- Live Telegram transport, TURN credentials and HTTPS deployment remain unverified.
