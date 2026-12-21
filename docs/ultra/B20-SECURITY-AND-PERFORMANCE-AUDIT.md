# B20 — Security & Performance Audit

- **Timestamp (UTC):** `2026-12-21T17:45:15Z`
- **Scan Scope:** `app/src/main`, `backend/src`, `mini-app`, `docs/ultra`

## Secret Scan: `SECRET_SCAN_CLEAN`

Automated regex scan checked for:
- Telegram bot token patterns (`\b\d{8,12}:[A-Za-z0-9_-]{30,}\b`)
- Google API keys (`AIza[0-9A-Za-z_-]{35}`)
- Private key blocks (`-----BEGIN ... PRIVATE KEY-----`)

Result: **0 hits** (`SECRET_SCAN_CLEAN`).

## Security Controls Verified

- **Owner Allowlist Authorization:** `TelegramCommandPoller` validates incoming `chat_id` values and callback senders using constant-time byte comparison (`MessageDigest.isEqual`).
- **Mini App `initData` Integrity:** `backend/src/security.js` (`verifyTelegramWebAppInitData`) implements Telegram HMAC-SHA256 `WebAppData` verification, timing-safe comparison, and `auth_date` expiry enforcement (`backend/test/mini_app_init_data.test.js` passing).
- **USSD Safety Guard:** `PhoneCallController` blocks USSD dial strings before dispatching calls.
- **No Unapproved Production Mutations:** No git commits, pushes, releases, or BotFather production edits were executed.
- **Encrypted Credentials Preserved:** Existing encrypted Bot Token / Chat ID storage model remains intact.

## Asset & Payload Performance

| Asset | Path | Size | Role |
|---|---|---|---|
| Official Emblem (original, untouched) | `assets/logo.png` | `585K` | Source brand mark (`1024x1024`) |
| Official Welcome Banner (original, untouched) | `assets/tarms-welcome.png` | `771K` | Source hero art (`1280x720`) |
| Telegram Welcome Photo (derivative) | `app/src/main/res/raw/tarms_telegram_welcome.jpg` | `102K` | Optimized progressive JPEG (1% of Telegram's 10 MB limit) |

## Static Analysis / Lint

- `:app:lintDebug`: **0 Errors, 0 Fatal, 75 Warnings, 1 Hint**.
- Recommended follow-up: triage the 75 debug lint warnings prior to Play release signing.
