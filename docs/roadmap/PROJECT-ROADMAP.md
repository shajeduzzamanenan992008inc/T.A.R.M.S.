# Project Roadmap — T.A.R.M.S.

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Tagline:** *Control. Connect. Manage.*  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`  
**Vision:** Build a transparent, enterprise-grade, consent-first remote Android diagnostics and support platform connecting device owners with authorized Telegram management channels.

---

## Phase 1: Clean Android Foundation & Audit *(Completed)*
- Complete repository inventory, legacy APK reference archive analysis, and security/permission audit.
- Preserve the legacy APK reference archive strictly read-only and isolated from builds.
- Initialize clean Gradle Kotlin DSL project (`com.tarms.app`), Material 3 design system, custom typography, custom adaptive launcher icon, and adaptive navigation (`NavigationBar` / `NavigationRail`).
- Implement foundational UI screens with genuine device diagnostics and honest empty/loading/disconnected/error states.
- Implement pairing domain models, `SecureRandom` expiring pairing codes, HTTPS-only interceptor, explicit consent architecture, and security audit log persistence via DataStore.

## Phase 2: Telegram Bot Connection Setup & Reliability Hardening *(Completed)*
- Enforce zero hardcoded Telegram Bot Tokens or Chat IDs anywhere in source code, resources, build files, or logs.
- Implement first-launch **Connect Your Telegram Bot** setup flow (`TelegramSetupScreen`) with Show/Hide token toggle, validation, and real HTTPS verification (`getMe`, `getChat`, `sendChatAction` or HTTPS backend proxy).
- Encrypt saved credentials with **Android Keystore AES-256-GCM** (`KeystoreTelegramCredentialVault`), storing only non-secret display metadata in DataStore.
- Auto-load valid saved connections to launch directly into the **Dashboard**, disable backup/transfer extraction for reinstall isolation, and provide **Disconnect Bot** in **Settings** with `@BotFather` token revocation guidance.
- Add synchronized epoch-gated concurrency guards and atomic rollback on partial storage failures.

## Phase 3: Secure Backend Integration, Device Pairing & Session Lifecycle *(Completed)*
- Build complete Node.js 22+ HTTPS-oriented backend service (`backend/`) using `node:sqlite` (`WAL` mode + versioned SQL schema `migrations/001_initial_schema.sql`), `GET /v1/health`, `GET /v1/ready`, security headers, and structured secret-redacting JSON logs (`logger.js`).
- Implement ECDSA P-256 hardware/Android Keystore device enrollment (`POST /v1/devices/register`), authorization inspection (`GET /v1/devices/:deviceId/authorization`), single-use expiring pairing initiation/verification with 3-attempt lockout (`POST /v1/pairing/initiate`, `/v1/pairing/verify`), and idempotent unpair (`POST /v1/devices/unpair`).
- Implement scoped remote support sessions (`POST /v1/sessions`, `/v1/sessions/refresh`, `/v1/sessions/:id/heartbeat`, `/v1/sessions/revoke`) with server clock-skew awareness, short-lived token refresh, fail-closed offline marking, and operator Telegram gateway commands (`/start`, `/help`, `/devices`, `/status`, `/device_info`, `/diagnostics`, `/session`, `/revoke`).

## Phase 4: Consent-Gated Diagnostics & Guided Screen Sharing *(Completed)*
- Implement server-requested, strictly device-owner-approved read-only diagnostics (`POST /v1/diagnostics/request` + `/v1/diagnostics/report`) with in-app **Approve / Deny** actions.
- Implement user-initiated Guided Screen Sharing (`ManagedScope.GUIDED_SCREEN_SHARE`) exclusively via Android's system `MediaProjectionManager.createScreenCaptureIntent()` prompt, `ScreenShareForegroundService` (`FOREGROUND_SERVICE_MEDIA_PROJECTION`), instant Stop controls, and automatic revocation cancellation (`POST /v1/sessions/:id/screenshare`).
- Synchronize diagnostics telemetry consent toggles cleanly between `SettingsScreen` and `PermissionsPrivacyScreen`, and disclose foreground service permissions accurately.

## Phase 5: External Deployment, Store Release & Physical QA *(Owner Action Required)*
- Deploy `backend/` container (`backend/Dockerfile`) to TLS-terminated cloud hosting with production secrets and register the live Telegram webhook (`TELEGRAM_WEBHOOK_SECRET`).
- Configure production upload/release keystore outside Git and upload Play Console declarations (Data Safety & `mediaProjection` foreground service screencast).
- Optional future enhancement: enforce domain-specific `OkHttp` `CertificatePinner` once the deployer assigns a permanent production API domain.
