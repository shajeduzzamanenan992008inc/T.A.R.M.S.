# Remote Support & WebRTC Signaling (`F1–F4`)

## F1: WebRTC ICE/STUN/TURN REST & SDP/ICE Signaling + MediaProjection
- **Backend ICE Credentials**: `backend/src/security.js` (`generateTurnRestCredentials`) synthesizes HMAC-SHA1 time-limited TURN REST credentials (`username`, `credential`, `ttlSeconds`, STUN/TURN URIs) exposed via `GET /v1/webrtc/ice-servers`.
- **Signaling Persistence**: `webrtc_signaling_sessions` and `webrtc_ice_candidates` in `backend/migrations/003_advanced_features.sql` back `POST /v1/webrtc/sessions/:sessionId/offer`, `POST /v1/webrtc/sessions/:sessionId/answer`, `POST /v1/webrtc/sessions/:sessionId/ice`, `GET /v1/webrtc/sessions/:sessionId`, and `POST /v1/webrtc/sessions/:sessionId/close` (`backend/src/advancedRoutes.js`).
- **Android Client**: `app/src/main/java/com/tarms/app/networking/webrtc/WebRtcSignalingClient.kt` fetches ICE config, generates local signaling descriptors, exchanges SDP offer/answer and ICE candidates with the backend, and persists active session state into `RemoteSessionViewModel` (`WebRtcSignalingCard` inside `RemoteSessionAdvancedCards.kt`).
- **Screen Capture Foundation**: Android `MediaProjectionManager` + `ScreenShareForegroundService` handle explicit owner-initiated screen sharing with persistent system notification and immediate stop/revocation.
- **External Boundary**: The repository verifies control-plane signaling, STUN/TURN credential issuance, and local `MediaProjection` capture lifecycle. End-to-end live P2P remote video encoding/viewing requires bundling an external native WebRTC PeerConnection binary (`org.webrtc`) and deploying an external `coturn`/TURN relay server configured via environment variables.

## F2: Support Approval Modal Sheet
- **Implementation**: `SupportApprovalModalSheet` (`RemoteSessionAdvancedCards.kt`) wired from `RemoteSessionScreen` (`RemoteSessionViewModel`) surfaces exact requested scopes, WebRTC signaling posture, and explicit **Approve & Continue** / **Deny Request** / **Force Stop** controls before granting guided screen sharing or diagnostics.

## F3: Guided Diagnostic Workflows
- **Backend & Android**: Diagnostic requests follow explicit state transitions (`PENDING` -> `APPROVED` / `DENIED`), bound to active consent, session token validation, and optional TOTP/Biometric gates, plus step-by-step inspection tools (`AppInventoryScreen`, `NetworkDiagnosticsScreen`, `DeviceInfoScreen`).

## F4: Consent-Based Remote Media Recording
- **Status (`5. Externally blocked` / Not Implemented)**: Live remote video stream recording depends on an external native WebRTC peer media pipeline and dedicated owner consent recording UI/storage policy, and is intentionally omitted rather than mocked.
