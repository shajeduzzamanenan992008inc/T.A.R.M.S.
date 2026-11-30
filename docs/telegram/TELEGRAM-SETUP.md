# Telegram Integration & Setup Guide — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan

---

## 1. Security & Architecture Overview

T.A.R.M.S. ships with **zero hardcoded Telegram bot tokens or Chat IDs**. Every bot credential is supplied by the user/operator and stored strictly under explicit encryption boundaries:

- **Direct HTTPS Mode (Client Keystore):** Bot token + Chat ID entered in **Connect Your Telegram Bot** are validated locally, verified against `https://api.telegram.org` (`getMe`, `getChat`, `sendChatAction("typing")`), and sealed inside `filesDir/tarms_telegram_vault.bin` using an **Android Keystore AES-256-GCM** key (`tarms_telegram_vault_v1`).
- **Backend Proxy Mode (`BACKEND_PROXY`, Recommended for Teams):** Bot credentials are sent over HTTPS to `/v1/telegram/connect` or configured via server environment variables (`TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, `TELEGRAM_ALLOWED_CHAT_IDS`), sealed server-side with `TARMS_TOKEN_SECRET` AES-256-GCM, and never persisted inside the client plaintext preferences.

For full implementation and threat-control notes, see:
- [`TELEGRAM-BOT-CONNECTION-IMPLEMENTATION.md`](TELEGRAM-BOT-CONNECTION-IMPLEMENTATION.md)
- [`TELEGRAM-BOT-CONNECTION-SECURITY-REPORT.md`](TELEGRAM-BOT-CONNECTION-SECURITY-REPORT.md)

---

## 2. Creating a Telegram Bot (`@BotFather`)

1. Open Telegram and start a chat with `@BotFather`.
2. Run `/newbot`, choose a display name (e.g., `TARMS Support Bot`), and choose a username ending in `bot`.
3. Copy the bot token (`<digits>:<alphanumeric_secret>`). **Never commit or paste tokens into source files, logs, or screenshots.**
4. Obtain the authorized operator Chat ID (e.g., send a message to the bot and query `getUpdates` locally, or use your private Telegram admin group/user numeric Chat ID).
5. **Recommended:** Immediately configure `/setprivacy` (Enabled for groups) and revoke compromised tokens anytime via `/revoke` in `@BotFather`.

---

## 3. Android App Setup Flow

1. Launch **T.A.R.M.S.** (`com.tarms.app`). If no valid vault exists, `SplashScreen` routes to **Connect Your Telegram Bot**.
2. Optionally configure an HTTPS backend endpoint under **Connection Status** first if using `BACKEND_PROXY` mode.
3. Paste the Bot Token (masked by default with an explicit Show/Hide eye toggle) and Chat ID, then tap **Connect & Verify Bot**.
4. Review and accept the **Privacy & Consent Charter** before registering or pairing the device.
5. To disconnect later: open **Settings -> Telegram Bot Connection -> Disconnect Bot**, confirm erasure, and optionally run `/revoke` inside `@BotFather`.

---

## 4. Backend Webhook & Polling Configuration

### Option A: Production Webhook Mode (HTTPS Required)

Configure `backend/.env`:
```env
TELEGRAM_BOT_TOKEN=<your-bot-token>
TELEGRAM_WEBHOOK_SECRET=<random-hex-secret>
TELEGRAM_ALLOWED_CHAT_IDS=<comma-separated-numeric-chat-ids>
```

Once your HTTPS backend URL is deployed, register the Telegram webhook:
```bash
curl -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
  -H "Content-Type: application/json" \
  -d "{\"url\":\"https://api.your-domain.example/v1/telegram/webhook\",\"secret_token\":\"${TELEGRAM_WEBHOOK_SECRET}\"}"
```

### Option B: Long-Polling Mode (Controlled / Staging Environments)

```env
TELEGRAM_BOT_TOKEN=<your-bot-token>
TELEGRAM_ALLOWED_CHAT_IDS=<comma-separated-numeric-chat-ids>
TELEGRAM_ENABLE_POLLING=true
```

> **Replay & Abuse Protections:** Both webhook and polling modes share `TelegramGateway` safeguards: constant-time `X-Telegram-Bot-Api-Secret-Token` validation, SQLite-persisted `update_id` replay deduplication, operator Chat ID allowlisting, per-chat rate limiting, and strict device ownership checks.

---

## 5. Supported Telegram Operator Commands

All commands are read-only or consent-gated; arbitrary shell execution and covert capture do not exist.

| Command | Behavior |
| :--- | :--- |
| `/start`, `/help` | Shows bot role, paired device requirement, and safe command usage |
| `/devices` | Lists registered devices bound to the operator's authorized Chat ID |
| `/status <deviceId>` | Returns live authorization, pairing, and active session status |
| `/device_info <deviceId>` | Summarizes the latest consented device registration/telemetry metadata |
| `/diagnostics <deviceId> [reason]` | Enqueues a `PendingDiagnosticRequest` (`DIAGNOSTICS_READ_ONLY`); the Android device owner **must manually tap Approve** before any snapshot leaves the device |
| `/session <deviceId>` | Reports active session scopes, expiration timestamp, and guided screen-share indicator |
| `/revoke <deviceId>` | Immediately revokes the active session/pairing and forces the Android client fail-closed on next heartbeat/status check |
