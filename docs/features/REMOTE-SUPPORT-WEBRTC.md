# REMOTE SUPPORT & WEBRTC (F1–F3)

## What exists in the repository

| Layer | Implementation |
|---|---|
| Consent | `MediaProjectionManager` prompt, `ScreenShareCoordinator`, `ScreenShareForegroundService` with a persistent notification |
| Backend state | `POST /v1/sessions/:id/screenshare` (`screenShareActive`), cleared on revoke/expiry |
| Signaling | `webrtc_sessions` (offer/answer/state), `webrtc_ice_candidates`, `WebRtcSignalingClient` |
| Credentials | `GET /v1/webrtc/ice-config` returns STUN URLs plus time-limited TURN REST credentials (`generateTurnRestCredentials`, HMAC with `TURN_SHARED_SECRET`, TTL `turnCredentialTtlSec`, default 600 s) |
| Approval | Owner approval sheet with operator, device, scopes, duration; explicit Approve/Deny |

## What does **not** exist

- No `org.webrtc` (or equivalent) peer-connection binary, no encoder, no media transport. The app records consent + foreground lifecycle and exchanges SDP/ICE metadata; it does **not** stream frames.
- No deployed TURN relay. `TURN_URLS` / `TURN_SHARED_SECRET` are configuration only.

Therefore F1 is **class 3 — partially implemented**. Calling the current behavior "WebRTC streaming" would be false.

## Consent invariants enforced today

1. No capture before the Android system dialog returns a projection grant.
2. Foreground service + visible notification for the whole session.
3. `POST /v1/sessions/offer` requires `consentGranted: true` and a live, non-revoked session owned by the caller.
4. Revocation and expiry close signaling sessions; `activeScopes` loses `GUIDED_SCREEN_SHARE`.
5. No viewer path exists that bypasses session authorization.

## Path to a real media relay (owner action)

1. Deploy `coturn` with TLS; publish `TURN_URLS` and `TURN_SHARED_SECRET` to the backend environment.
2. Add the native WebRTC dependency, wire `PeerConnectionFactory` to `ScreenShareCoordinator`'s `VirtualDisplay` surface.
3. Route SDP/ICE through the existing signaling tables (no new authorization model required).
4. Add connection-state tests (offer → answer → connected → revoked → closed) once the binary exists.

## F2 / F3 status

- F2 (user-approved sessions): implemented — approval is explicit, scoped (`DIAGNOSTICS_READ_ONLY`, `SESSION_STATUS_SYNC`, `GUIDED_SCREEN_SHARE`), time-limited, revocable and audited. Rejected/expired requests never execute.
- F3 (remote diagnostics): implemented — owner approval is required (`approvedByOwner === true`), the device signs the snapshot, duplicate uploads are rejected, and unavailable fields are stored as unknown rather than guessed.
