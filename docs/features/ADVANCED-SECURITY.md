# ADVANCED SECURITY (D1–D4)

## D1 — Two-step verification

- RFC 6238 TOTP (SHA-1, 6 digits, 30 s) with base32 secret encrypted at rest using the server token secret (`encryptSecretString`).
- Enrollment: `POST /v1/security/totp/enroll` → verify with `POST /v1/security/totp/verify`.
- Backup codes generated once, stored only as hashes.
- Failed attempts increment a lockout counter (`failedAttempts`, `lockedUntilEpochMs`).
- Disable requires a valid code: `POST /v1/security/totp/disable`.
- High-risk commands require TOTP at authorization time (`verifyOwnerTotpOrBackup`), not merely a Telegram message arriving.

Honest limitation: a Telegram message from the same account is **not** treated as a second factor; TOTP is.

## D2 — Biometric confirmation

`BiometricGateHelper` and the approval sheets use `BiometricPrompt`. Biometric material never leaves the device; the backend only receives the resulting approval decision. Cancellation is surfaced as a decision, never as success. Device-credential fallback is explicit in settings.

## D3 — Time-limited access

- Session TTL from the create request, clamped 5–120 minutes.
- Access-token TTL (`accessTokenTtlMs`) is shorter than the session TTL; refresh is a separate endpoint.
- `time_limited_grants` store per-device/per-operation expiry with explicit revocation.
- Server clock is authoritative: `serverTimeEpochMs` is returned on every response and every protected route re-checks `nowMs >= expiresAtEpochMs`.
- Revocation closes WebRTC signaling sessions and clears `screenShareActive` immediately.

## D4 — Suspicious activity

Rules already implemented include repeated failed authentication, pairing lockout, expired-token reuse, cross-device access, and repeated denied commands. Each event stores `ruleId`, a human explanation, severity and minimal evidence, and is written to `security_events` (never pruned by maintenance windows).

Events are labelled as *signals*, not proven attacks. Only opaque device identifiers and timestamps are stored.
