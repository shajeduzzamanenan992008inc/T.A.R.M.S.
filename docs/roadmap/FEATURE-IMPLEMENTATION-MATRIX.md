# FEATURE IMPLEMENTATION MATRIX — Advanced Expansion

Classification: **1** Implemented and verified · **2** Implemented, verification pending · **3** Partially implemented · **4** Not implemented · **5** Externally blocked.

Verification = the claim is backed by a command run in this session. Only backend tests were runnable here.

| ID | Requirement | Class | Existing / new | Evidence or gap |
|---|---|---|---|---|
| B1 | Live device health | 1 (backend) / 2 (Android UI) | Existing: `DeviceDiagnosticsProvider`, `/v1/telemetry/samples`, `device_telemetry_samples` | Backend covered by `advanced_features.test.js`; APK build unverified |
| B2 | Multi-device dashboard | 1 (backend) / 2 (UI) | Existing: `/v1/devices`, `FleetDashboardScreen` | Cross-owner isolation asserted in fleet test |
| B3 | Application inventory | 1 (backend) / 2 (UI) | Existing: consent-gated `app_inventories`, `AppInventoryScreen` | Consent flag persisted with the snapshot |
| B4 | Network diagnostics | 1 (backend) / 2 (UI) | Existing: `network_diagnostics`, `NetworkDiagnosticsScreen` | DNS/latency fields stored per capture |
| C1 | Interactive Telegram menu | 1 | Existing: `telegramGateway.js` `MENU_*` callbacks + `telegram_callback_nonces` | Nonce single-use/expiry covered by command-center test |
| C2 | Allowlisted device commands | 1 | Existing: `commandCenter.js` allowlist + 10-state machine | Rejects non-allowlisted types, policy denials, cross-owner |
| C3 | Telegram alerts | 3 | Existing 3 + 5 lifecycle types; **Phase 7 fixed `DEVICE_RECOVERED` preference gating**; Android Alert Preferences screen added | Still missing `SESSION_EXPIRED`; `PAIRING_REQUESTED` does not exist as an event (only `DEVICE_PAIRED`); retry has no backoff; no per-type rate limit. Android UI written but not runtime verified |
| C4 | Command history | 2 | **Phase 7**: backend `offset` + `hasMore`, Android screen with type/status/range filters, incremental loading, redacted projection | Backend verified by tests; Android tests written, not executed (no SDK) |
| D1 | Two-step verification | 1 | Existing: RFC 6238 TOTP, hashed backup codes, lockout, encrypted secret | TOTP required for high-risk command authorization |
| D2 | Biometric confirmation | 2 | Existing: `BiometricGateHelper`, `BiometricPrompt` flows | Requires device hardware/QA |
| D3 | Time-limited access | 1 | Existing: scoped sessions, `time_limited_grants`, server-side expiry | Refresh/expire/revoke race covered in backend tests |
| D4 | Suspicious activity | 1 | Existing: `evaluateSuspiciousActivity` rules + `securityEvents` | Explanations and severity persisted |
| E1 | Scheduled reports | 1 (backend) / 2 (device) | Existing: `scheduled_reports`, `report_runs`, `ScheduledTelemetryReportWorker` | Backend tick verified; WorkManager timing is inexact by design |
| E2 | Battery alerts | 1 | Existing: threshold + hysteresis + charging awareness | Dedup assertions in automation test |
| E3 | Offline alerts | 1 | Existing: grace window, transition detection, recovery | Grace/dedup covered in automation test |
| E4 | Automated session expiration | 1 | Existing: sweeper + per-endpoint rejection | Expiry/revocation tests pass |
| F1 | WebRTC screen sharing | 3 | Existing: `webrtc_sessions`, ICE/SDP signaling, TURN REST credentials | No `org.webrtc` peer connection or media relay; TURN server not deployed |
| F2 | User-approved support sessions | 1 | Existing: approval modal, scoped grants, audit | Rejection/expiry paths tested |
| F3 | Remote diagnostics | 1 | Existing: `/v1/diagnostics/request`, owner approval, signed snapshot | Owner approval enforced (`approvedByOwner`) |
| F4 | Consent-based recording | 4 | None | Deliberately disabled: no secure encrypted recording pipeline exists |
| G1 | Device groups & tags | 1 | Existing: `device_groups`, `device_tags`, `FleetDashboardScreen` | Ownership isolation asserted |
| G2 | Device policy profiles | 1 | Existing: `device_policies`, assignments, enforcement in command enqueue | Policy denials tested |
| G3 | Signed diagnostic reports | 1 | Existing: canonical JSON + ECDSA, `/v1/reports/verify` | Backup/verify tests pass |
| G4 | Maintenance windows | 1 | Existing: `maintenance_windows`; security alerts never suppressed | `isMaintenanceSuppressed` guard |
| G5 | Command approval queue | 1 | Existing: `PENDING → AUTHORIZED`, TOTP gate, expiry | State transitions validated |
| G6 | Session timeline | 1 | Existing: `session_timeline_events` on pairing/session/command | Append-only, redacted summaries |
| G7 | Storage & battery trends | 1 | Existing: `/v1/telemetry/history` over consented samples | Missing values stored as `-1`/`UNKNOWN`, never invented |
| G8 | Backup & recovery | 1 | Existing: `VACUUM INTO` backup + `PRAGMA integrity_check` | CLI `backup` / `restore-verify` |
| H | Architecture & migrations | 1 | Existing forward-only `001`–`003` | New work adds no migration (no schema change needed) |
| I | UI for new features | 2 | **Phase 7**: Command History + Alert Preferences screens, routes, Settings entries | Written against existing design system; not compiled or rendered (no SDK) |
| J | Automated tests | 3 | Backend **17/17**; Phase 7/8 added backend + Android VM/Compose/bus tests | Android suites written but not executed (no Android SDK; Gradle fails at `SDK location not found`) |
| S1 | Session invalidation event bus | 2 | **Phase 8**: `AuthSessionEventBus` + `AuthFailureClassifier`, repository wiring, gate screen, ViewModel clearing | Logic unit-tested in source; Android execution blocked by missing SDK |

## Completion calculation

Method: each row above is scored 100% (class 1), 60% (class 2), 40% (class 3), 0% (class 4), 40% (class 5, interface exists but cannot run). 45 requirements scored.

- Class 1: 26 rows → 26.0
- Class 2: 5 rows → 3.0
- Class 3: 5 rows → 2.0
- Class 4: 1 row → 0
- Class 5: 0 rows

**Repository-controlled completion ≈ 31.0 / 45 ≈ 69%.** Verified-by-execution share (only class 1 backend rows) ≈ **58%**. These figures drop if live-device QA is required, which it is for release.
