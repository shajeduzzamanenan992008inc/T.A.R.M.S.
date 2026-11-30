# Premium Fleet, Compliance & Analytics Features (`G1–G8`)

## G1: Device Groups & Tags
- **Backend**: `device_groups`, `device_group_members`, and `device_tags` tables in `003_advanced_features.sql` exposed via `/v1/groups`, `/v1/groups/:groupId/members`, and `/v1/devices/:deviceId/tags`.
- **Android**: `FleetDashboardScreen` (`FleetDashboardViewModel`) displays group summaries, device tags, and lets owners create groups and assign tags directly from the fleet console.

## G2: Policy Profiles
- **Backend**: `policy_profiles` and `device_policies` tables (`POST /v1/policies`, `POST /v1/devices/:deviceId/policy`) manage `requireBiometricForSensitive`, `requireTotpForRemoteCommand`, `maxSessionMinutes`, and `offlineGraceMinutes`.
- **Android**: `FleetDashboardScreen` renders active policy profiles with strict security flags.

## G3: Signed Canonical JSON Diagnostic Reports
- **Backend**: `backend/src/security.js` (`canonicalJsonStringify`, SHA-256 payload digest, Ed25519 signature) + `signed_reports` table + `POST /v1/devices/:deviceId/reports` & `POST /v1/reports/:reportId/verify`.
- **Android**: `RemoteSessionScreen` (`SignedReportsCard` in `RemoteSessionAdvancedCards.kt`) generates reports on demand and triggers cryptographic signature verification against the server.

## G4: Maintenance Windows (Security Alerts Never Suppressed)
- **Backend**: `maintenance_windows` table + `POST /v1/devices/:deviceId/maintenance` + `AutomationEngine` suppression checks explicitly skip alert suppression whenever severity is critical/security (`SECURITY_ALERT`).
- **Android**: `SecurityCenterScreen` allows scheduling maintenance windows with an explicit UI guarantee that security alerts remain unsuppressed.

## G5: Approval Queue
- **Android & Backend**: `CommandCenterScreen` + `CommandCenterViewModel` aggregate `AWAITING_APPROVAL` / `PENDING` commands with owner-side **Approve** (enforcing `BiometricPrompt` + RFC 6238 TOTP if required) and **Deny** controls backed by `/v1/commands/:commandId/authorize`.

## G6: Unified Session Timeline
- **Backend**: `session_timeline_events` table (`GET /v1/devices/:deviceId/timeline`) records lifecycle events across pairing, commands, WebRTC signaling, diagnostics, reports, and revocation.
- **Android**: `UnifiedTimelineCard` in `RemoteSessionScreen` displays chronological session history.

## G7: Battery & Storage Trend Analytics
- **Android**: `TelemetryTrendCanvas` in `DeviceInfoScreen.kt` renders dual smooth Compose `Canvas` telemetry curves (battery percentage and available storage GB) from uploaded backend `telemetry_samples`.

## G8: SQLite Database Backup (`VACUUM INTO`) & Integrity Check
- **Backend**: `backend/src/backupCli.js` (`npm --prefix backend run backup`, `integrity`) plus `POST /v1/admin/backup` and `GET /v1/admin/integrity` execute online SQLite `VACUUM INTO` snapshots and `PRAGMA integrity_check`.
