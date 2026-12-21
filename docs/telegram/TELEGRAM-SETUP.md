# Telegram Integration & Setup Guide — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan

---

## 1. Security & Architecture Overview

T.A.R.M.S. ships with **zero hardcoded Telegram bot tokens or Chat IDs**. Every bot credential is supplied by the user/operator and stored strictly under explicit encryption boundaries:

- **Direct HTTPS Mode (Only Connection Path):** Bot Token + Chat ID entered in **Connect Your Telegram Bot** are validated locally, verified directly against `https://api.telegram.org` (`getMe`, `getChat`, `sendChatAction("typing")`), and sealed inside `filesDir/tarms_telegram_vault.bin` using an **Android Keystore AES-256-GCM** key (`tarms_telegram_vault_v1`).
- **No Proxy, Pairing Code, Second Verification, or Artificial Expiry:** Saved credentials persist securely across restarts and reboots until you explicitly tap **Disconnect**. Connecting Telegram does **not** automatically grant Android permissions.

For historical implementation and threat-control notes, see:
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
2. Enter **only** your **Telegram Bot Token** (masked by default with a Show/Hide toggle) and **Telegram Chat ID**, then tap **Connect Bot**.
3. T.A.R.M.S. verifies directly with `https://api.telegram.org` over HTTPS, encrypts the credentials in Android Keystore, and navigates to the Dashboard showing **Bot Connected** plus **Android Permissions Readiness**.
4. Tap **Manage Permissions** to grant required Android permissions through official Android dialogs (`POST_NOTIFICATIONS` on Android 13+, `WRITE_SETTINGS` for brightness, privacy-safe `TarmsAccessibilityService` with `canRetrieveWindowContent="false"` for Back/Home/Lock, force-lock-only `TarmsDeviceAdminReceiver` fallback, and on-demand `MediaProjection` consent when starting guided screen share). Readiness updates automatically when returning from Settings; connecting Telegram never grants Android permissions automatically.
5. Once connected, `TelegramCommandPoller` runs direct HTTPS `getUpdates` polling restricted to your configured owner Chat ID and replies via `sendMessage` with bounded exponential backoff. Polling stops immediately on disconnect, HTTP 401/403, or shutdown.
6. To revoke permissions, open **Permissions & Privacy -> Open Android App Settings**. To disconnect later, open **Connect screen** or **Settings -> Telegram Bot Connection -> Disconnect Bot**, confirm erasure, and optionally run `/revoke` inside `@BotFather`.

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

### On-Device Direct HTTPS Natural-Language Commands (`CommandPipeline`)

Processed locally by `LocalNaturalLanguageCommandTranslator` (zero `Context`, zero cloud AI APIs, English / Bangla / Banglish / fuzzy typos / Bangla numerals `০-৯`):

| Command Example | Action & OS Behavior |
| :--- | :--- |
| `"Bluetooth on koro."` / `"ব্লুটুথ চালু করো"` | Opens official Bluetooth settings (`WAITING_FOR_PERMISSION` — API 33+ restricts direct toggle) |
| `"Wi-Fi settings open koro."` / `"Turn off Wi-Fi"` | Opens official Wi-Fi panel/settings (`WAITING_FOR_PERMISSION` for toggle — API 29+ restriction) |
| `"Volume 50% koro."` / `"ভলিউম ৫০%"` / `"Volume mute"` | Adjusts media volume via `AudioManager` |
| `"Brightness 80% koro."` / `"আলো ৮০%"` | Sets brightness if `WRITE_SETTINGS` granted, otherwise opens official settings screen |
| `"YouTube open koro."` / `"ইউটিউব খোলো"` | Launches matching installed launcher app |
| `"Back"` / `"Home"` | Uses `TarmsAccessibilityService` global actions when enabled |
| `"Phone lock koro."` / `"ফোন লক করো"` | Uses Accessibility lock (API 28+) or `DevicePolicyManager.lockNow()` fallback |
| `"Screen share start koro."` | Returns `WAITING_FOR_PERMISSION` (requires on-screen `MediaProjection` consent) |
| `"Installed apps show koro."` / `"Phone storage check koro."` / `"Battery status"` | Returns supported read-only diagnostics |
| SMS / Contacts / Call Logs / Photos / Files / Location / Camera / Mic / Screen Contents | Permanently blocked (`UNSUPPORTED`) |

### Backend Gateway Commands

| Command | Behavior |
| :--- | :--- |
| `/start`, `/help` | Shows bot role, paired device requirement, and safe command usage |
| `/devices` | Lists registered devices bound to the operator's authorized Chat ID |
| `/status <deviceId>` | Returns live authorization, pairing, and active session status |
| `/device_info <deviceId>` | Summarizes the latest consented device registration/telemetry metadata |
| `/diagnostics <deviceId> [reason]` | Enqueues a `PendingDiagnosticRequest` (`DIAGNOSTICS_READ_ONLY`); the Android device owner **must manually tap Approve** before any snapshot leaves the device |
| `/session <deviceId>` | Reports active session scopes, expiration timestamp, and guided screen-share indicator |
| `/revoke <deviceId>` | Immediately revokes the active session/pairing and forces the Android client fail-closed on next heartbeat/status check |
