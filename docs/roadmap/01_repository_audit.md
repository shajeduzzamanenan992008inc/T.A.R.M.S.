# T.A.R.M.S. Repository Audit (Pre-Expansion Baseline & Current Architecture)

- **Repository**: `https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S.`
- **Android Package**: `com.tarms.app`
- **Founder & Builder**: Shajeduzzaman Enan
- **Tagline**: *Control. Connect. Manage.*

## 1. Existing Verified Foundations Audited
Before implementing the advanced feature expansion, the following pre-existing subsystems were audited and preserved:
1. **Device Identity & Cryptography**: `AndroidKeyStoreDeviceIdentityManager` (ECDSA P-256 identity keypair, SHA-256 device ID derivation, challenge signing) and AES-256-GCM vaults (`KeystoreDeviceAuthVault`, `KeystoreTelegramCredentialVault`).
2. **Pairing & Scoped Sessions**: Single-use Crockford/Base32-safe pairing codes (`SecurePairingCodeGenerator`), signed verification challenges (`/v1/pairing/*`), short-lived scoped tokens, heartbeat sync, token rotation (`/v1/sessions/:id/refresh`), and instant fail-closed revocation (`SecurityValidator.evaluateSessionAccess`).
3. **Owner-Approved Diagnostics & Screen Share**: `DiagnosticsApproval`, `GuidedScreenShare` using `MediaProjection` + `ScreenShareForegroundService`, and `OwnerUninstallSecurity` using Android's system package installer confirmation dialog.
4. **Backend Runtime & Migrations**: Node.js `22.13+` HTTP server (`backend/src/app.js`, `backend/src/server.js`), SQLite WAL mode via `node:sqlite` (`backend/src/store.js`), migrations `001_init.sql` and `002_device_ownership_and_uninstall.sql`, structured logging (`backend/src/logger.js`), and `TelegramGateway` (`backend/src/telegramGateway.js`).
5. **CI & Version Verification**: `.github/workflows/android-ci.yml` and `scripts/check-build-versions.sh`.

## 2. Gaps Identified for Feature Expansion
| Domain | Baseline Gap | Target Expansion |
|---|---|---|
| Device Intelligence | Single-device snapshot only; missing health/temp/uptime, fleet view, launcher inventory, DNS/HTTP latency | `B1–B4` |
| Telegram Command Center | Text commands only; no inline menus, single-use callback tokens, allowlisted command queue, or alerts | `C1–C4` |
| Advanced Security | No owner 2FA (TOTP), BiometricPrompt gate, time-limited grants, or rule-based suspicious activity detector | `D1–D4` |
| Automation Engine | No background telemetry scheduling, battery hysteresis alerts, offline grace/recovery, or session sweeper | `E1–E4` |
| Remote Support & WebRTC | MediaProjection + state sync only; no WebRTC ICE/TURN REST credentials, SDP/ICE signaling, or support approval sheet | `F1–F4` |
| Premium Features | No groups/tags, policy profiles, signed canonical reports, maintenance windows, command approval queue, timeline, trend graphs, or SQLite backup CLI | `G1–G8` |
