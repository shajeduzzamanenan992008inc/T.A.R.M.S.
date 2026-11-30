# Telegram Command Center (`C1–C4` & `G5`)

## C1: Interactive Menu & Single-Use Callback Tokens
- `backend/src/telegramGateway.js` handles `/menu`, `/commands`, `/alerts`, `/security`, `/reports`, and `/groups` alongside existing `/start`, `/help`, `/devices`, `/status`, `/device_info`, `/diagnostics`, `/session`, and `/revoke`.
- Inline keyboard buttons generate single-use expiring `cb_<nonce>` callback tokens stored in SQLite (`telegram_callback_tokens`) with strict ownership checks (`chatId`) and immediate single-use consumption (`consumed_at_epoch_ms`), preventing callback replay and respecting Telegram's 64-byte callback payload limit.
- Existing `uninst:*` owner uninstall confirmation callbacks remain preserved and validated.

## C2: Allowlisted Remote Command State Machine
- `backend/src/commandCenter.js` enforces an explicit allowlist:
  - `REFRESH_TELEMETRY`
  - `RUN_NETWORK_DIAGNOSTICS`
  - `SYNC_APP_INVENTORY`
  - `GENERATE_SIGNED_REPORT`
- Lifecycle states: `PENDING_APPROVAL` → `QUEUED` → `DELIVERED` (dispatched via heartbeat responses or polled) → `COMPLETED` / `FAILED`, or terminal `REJECTED` / `EXPIRED`.
- Arbitrary shell execution and Accessibility auto-clicking remain permanently excluded.

## C3: Alert & Notification Engine
- Evaluates low-battery hysteresis, charging suppression, offline grace timeouts, recovery notifications, and security rule alerts.
- Stores alerts in SQLite (`alert_notifications`), supports acknowledgment (`POST /v1/alerts/:id/ack` and Telegram callbacks), and persists owner alert thresholds via `/v1/notification-preferences`.

## C4 & G5: Command History & Approval Queue
- Android's `CommandCenterScreen` (`CommandCenterViewModel`) lets owners enqueue allowlisted commands, approve/reject pending requests (enforcing `BiometricPrompt` when `requiresBiometric` or global biometric protection is active, plus TOTP prompt when `requiresTotp` is set), mark queued commands completed, and acknowledge open alerts.
