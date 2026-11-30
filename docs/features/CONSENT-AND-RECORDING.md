# CONSENT & SESSION RECORDING (F4)

**Status: class 4 — Not implemented (feature disabled by design).**

## Decision

Session recording is not implemented. No recording UI, no capture pipeline, no storage and no playback endpoint exist. This is deliberate: a half-built recorder would create the impression of a privacy control that does not hold.

## Why the repository does not ship it

A secure implementation requires all of the following, none of which are present:

1. A recording consent flow **separate** from screen-share consent, with its own revocation.
2. Encrypted-at-rest storage (per-recording key, rotated, deleted with retention expiry).
3. A strictly owner-authorized playback/export path with access auditing.
4. Verified stop-on-revoke behavior, including process death and network loss.
5. Audio capture disabled by default with an explicit, separate opt-in.

Without (2)–(4), a recorded screen stream would be readable by anyone with backend file access, which contradicts the TARMS threat model.

## Invariants that must hold if this is ever built

- No recording before consent; none after revocation.
- Persistent, visible recording indicator for the entire capture.
- No hidden audio capture, ever.
- Every start, stop, playback, export and deletion writes an audit event.
- Retention is configurable and deletion is verifiable.

## What exists today that can be reused

`ScreenShareForegroundService` (foreground lifecycle), `SecurityAuditLogger` (Android audit), `audit_events` (backend), `session_timeline_events`, and the AES-256-GCM helpers in `security.js` / `KeystoreDeviceAuthVault`.
