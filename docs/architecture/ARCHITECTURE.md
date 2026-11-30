# Architecture Overview — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Tagline:** *Control. Connect. Manage.*  
**Founder & Builder:** Shajeduzzaman Enan  
**Android Package:** `com.tarms.app`

---

## 1. End-to-End Topology

T.A.R.M.S. separates responsibilities cleanly across three explicit trust boundaries:

1. **Android Client (`app/`, Kotlin + Jetpack Compose + Material 3):**
   - Owns explicit device-owner consent (`ConsentRepository`), Android Keystore device identity (`ECDSA P-256`), Android Keystore AES-256-GCM credential vaults (`DeviceAuthVault`, `TelegramVault`), real device telemetry (`DeviceDiagnosticsProvider`), and foreground-only `MediaProjection` guided screen sharing (`ScreenShareCoordinator`, `ScreenShareForegroundService`).
   - Enforces HTTPS-only egress (`HttpsEnforcementInterceptor`, `network_security_config.xml`) and fail-closed authorization (`SecurityValidator.evaluateSessionAccess()`).
2. **Backend Service (`backend/`, Node.js 22+ & SQLite WAL):**
   - Zero-external-dependency HTTP service built on `node:http`, `node:crypto`, and `node:sqlite`.
   - Manages versioned relational storage (`migrations/001_initial_schema.sql`), device enrollment verification, single-use pairing challenges, short-lived session + refresh tokens, clock-skew-aware heartbeat authorization, owner-approved diagnostic request queues, and the Telegram bot gateway.
3. **Telegram Operator Channel (`api.telegram.org`):**
   - Supports **Direct Mode** (`TelegramBotApi` over HTTPS with client Keystore-encrypted bot token) and **Backend Proxy Mode** (`TARMS_TOKEN_SECRET` AES-256-GCM sealed server-side bot token + `/v1/telegram/webhook` or `getUpdates` polling).

For deep-dive diagrams and Android module details, see [`SYSTEM-ARCHITECTURE.md`](SYSTEM-ARCHITECTURE.md) and [`SECURITY-ARCHITECTURE.md`](SECURITY-ARCHITECTURE.md).

---

## 2. Repository Module Map

| Layer | Location | Key Responsibilities |
| :--- | :--- | :--- |
| **Core** | `app/src/main/java/com/tarms/app/core/` | `AppResult`, `TimeProvider`, `AppConfig`, `DeviceDiagnosticsProvider` |
| **Domain** | `app/src/main/java/com/tarms/app/domain/` | Immutable models, repository contracts, and single-purpose use cases (`ConnectTelegramBot`, `DisconnectTelegramBot`, `GeneratePairingCode`, `VerifyPairingSession`, `RevokeSession`, `UpdateConsent`) |
| **Security** | `app/src/main/java/com/tarms/app/security/` | `AndroidKeyStoreDeviceIdentityManager` (ECDSA P-256), `KeystoreDeviceAuthVault`, `KeystoreTelegramCredentialVault`, `PairingCodeGenerator`, `SecurityValidator`, `ConsentPolicy`, `SecurityAuditLogger` |
| **Networking** | `app/src/main/java/com/tarms/app/networking/` | `TarmsBackendApi` (`/v1/...`), `TelegramBotApi`, `BackendCallHelper`, `HttpsEnforcementInterceptor`, `RedactingHttpLogger`, `TelegramVerificationService`, `DefaultTelegramGateway` |
| **Data** | `app/src/main/java/com/tarms/app/data/` | `TarmsPreferencesDataSource` (DataStore), `DefaultPairingRepository`, `DefaultTelegramConnectionRepository`, `DefaultTarmsRepositories` |
| **Service** | `app/src/main/java/com/tarms/app/service/` | `AndroidScreenShareController` (`MediaProjectionManager`), `ScreenShareForegroundService` (`FOREGROUND_SERVICE_MEDIA_PROJECTION`) |
| **Presentation** | `app/src/main/java/com/tarms/app/presentation/` | Type-safe `TarmsRoute` + `TarmsNavHost`, adaptive `NavigationBar`/`NavigationRail`, Material 3 theme/typography, 12 screens + ViewModels |
| **Backend** | `backend/src/` & `backend/migrations/` | `app.js`, `server.js`, `config.js`, `db.js`, `store.js`, `security.js`, `telegramGateway.js`, `logger.js`, `001_initial_schema.sql` |
| **Read-Only Archive** | `jadx-report.json`, `resources/`, `sources/`, `smali/` | Isolated historical APK reference artifacts (never compiled, packaged, or executed) |

---

## 3. Navigation & Screen Architecture

1. `TarmsRoute.Splash` (`SplashScreen`) — Initializes Keystore Telegram state and routes to `Dashboard` (verified active bot) or `TelegramSetup` (unconfigured/invalid vault).
2. `TarmsRoute.TelegramSetup` (`TelegramSetupScreen`) — Bot token + Chat ID onboarding with live HTTPS verification.
3. `TarmsRoute.Onboarding` (`OnboardingScreen`) — Explicit Privacy & Consent Charter acceptance gate.
4. `TarmsRoute.Dashboard` (`DashboardScreen`) — Consolidated system posture, Telegram link badge, pairing status, health snapshot, and quick actions.
5. `TarmsRoute.DeviceInfo` (`DeviceInfoScreen`) — Real-time OS, hardware, RAM, storage, battery, and transport telemetry.
6. `TarmsRoute.Pairing` (`PairingScreen`) — ECDSA device registration, single-use pairing code initiation/verification, attempt tracking, and explicit unpair dialog.
7. `TarmsRoute.RemoteSession` (`RemoteSessionScreen`) — Scoped session lifecycle, heartbeat status, server token refresh, diagnostic approval/denial cards, and foreground-only `MediaProjection` controls.
8. `TarmsRoute.Permissions` (`PermissionsPrivacyScreen`) — Explicit runtime (`POST_NOTIFICATIONS`) & foreground service (`FOREGROUND_SERVICE_MEDIA_PROJECTION`) disclosures, consent toggles, and excluded-capabilities charter.
9. `TarmsRoute.Connection` (`ConnectionStatusScreen`) — Telegram link health, HTTPS backend endpoint configuration, and device network transport inspection.
10. `TarmsRoute.AuditLogs` (`AuditLogsScreen`) — Filterable, secret-redacted audit trail preserving `SECURITY_ALERT` records.
11. `TarmsRoute.Settings` (`SettingsScreen`) — Bot re-verify/disconnect, Dark/Light/System theme, session timeout policy, diagnostics telemetry sync, and consent reset.
12. `TarmsRoute.About` (`AboutScreen`) — Official T.A.R.M.S. identity, version, package ID, and founder attribution.

---

## 4. Related Documentation

- [System Architecture](SYSTEM-ARCHITECTURE.md)
- [Security Architecture](SECURITY-ARCHITECTURE.md)
- [Database Schema](../backend/DATABASE-SCHEMA.md)
- [API Contract](../api/API-CONTRACT.md)
- [Project Roadmap](../roadmap/PROJECT-ROADMAP.md)
