# T.A.R.M.S. Advanced Feature Implementation Roadmap

This roadmap tracks how the pre-existing `com.tarms.app` and `backend/` architecture was expanded without breaking existing contracts.

## Phase 1: Database & Security Foundations
- Added SQL migration `backend/migrations/003_advanced_features.sql` defining 22 tables for telemetry samples, app inventory, network diagnostics, fleet groups, device tags, policy profiles, remote commands, alerts, notification preferences, TOTP enrollment + backup codes, time-limited grants, security rule events, maintenance windows, signed diagnostic reports, session timeline events, WebRTC signaling sessions/candidates, and single-use Telegram callback tokens.
- Added RFC 6238 TOTP (`computeTotpCode`, `verifyTotpCode`, `buildOtpAuthUri`), HMAC TURN REST credential synthesis (`generateTurnRestCredentials`), and canonical JSON hashing/signing (`canonicalJsonStringify`) in `backend/src/security.js`.

## Phase 2: Backend Services, Automation & Telegram Command Center
- Implemented `CommandCenterService` (`backend/src/commandCenter.js`) with command allowlist validation, expiration/approval state machine, and TOTP enforcement.
- Implemented `AutomationEngine` (`backend/src/automationEngine.js`) running a 30s unref'd background loop for battery hysteresis alerts, offline grace + recovery notifications, scheduled daily/weekly signed diagnostic reports, and session expiration sweeping.
- Extended `backend/src/telegramGateway.js` with `/menu`, `/commands`, `/alerts`, `/security`, `/reports`, `/groups`, inline keyboards backed by single-use expiring `cb_<nonce>` tokens, and alert dispatch while preserving `uninst:*` uninstall verification.
- Exposed REST endpoints in `backend/src/advancedRoutes.js` and added SQLite `VACUUM INTO` / `PRAGMA integrity_check` via `backend/src/backupCli.js` and `/v1/admin/backup` + `/v1/admin/integrity`.

## Phase 3: Android Core Providers, Networking & WorkManager
- Extended `DeviceSnapshot`, `AppSettings`, `AndroidDeviceDiagnosticsProvider`, `TarmsBackendApi`, `AdvancedDtos`, and `TarmsPreferencesDataSource`.
- Added Play-compliant `AndroidAppInventoryProvider` (`ACTION_MAIN` + `CATEGORY_LAUNCHER` `<queries>`), `AndroidNetworkDiagnosticsProvider` (`ConnectivityManager` + DNS + HTTPS latency), `BiometricGateHelper` (`BiometricPrompt`), `WebRtcSignalingClient`, and `ScheduledTelemetryReportWorker` + `TarmsWorkScheduler`.

## Phase 4: Android Material 3 UI & Verification
- Added `FleetDashboardScreen`, `AppInventoryScreen`, `NetworkDiagnosticsScreen`, `CommandCenterScreen`, `SecurityCenterScreen`, and enhanced `DeviceInfoScreen` (Canvas trend graphs + B1 telemetry), `RemoteSessionScreen` (Support Approval ModalBottomSheet, WebRTC signaling card, signed reports, timeline), and `SettingsScreen`.
- Added comprehensive backend integration tests (`backend/test/advanced_features.test.js`) and Android unit/Robolectric/Compose UI tests (`AdvancedFeaturesRepositoryAndDiagnosticsTest`, `AdvancedViewModelsTest`, `AdvancedScreensRobolectricTest`).
