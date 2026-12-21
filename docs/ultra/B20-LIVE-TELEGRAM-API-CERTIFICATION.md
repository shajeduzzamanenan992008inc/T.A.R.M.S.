# B20 — Live Telegram API Certification

- **Timestamp (UTC):** `2026-12-21T17:45:15Z`
- **Project:** T.A.R.M.S. (`com.tarms.app`) — Founder & Builder: Shajeduzzaman Enan
- **Git Status:** `.git` directory is absent in this build container (branch/HEAD hash unavailable; not fabricated).

## Certification Status: `BLOCKED / NOT VERIFIED LIVE`

Live network calls against `https://api.telegram.org` were **not executed** in this container and no production bot token was used or modified.

## Verified Offline / Unit Contract Coverage

All Telegram Bot API client contracts were verified via local JVM/Robolectric tests with fake HTTP transports (no real credentials):

| Capability | Verification Method | Status |
|---|---|---|
| `getMe` / bot token validation | Unit tests + `TelegramBotIdentityService` | Verified (offline) |
| `getUpdates` polling & offset tracking | `TelegramCommandPollerTest` | Verified (offline) |
| `sendMessage` (HTML formatting + HTTP 400 plain-text fallback + retry on HTTP 500) | `TelegramCommandPollerTest` / `TelegramUltraExperienceTest` | Verified (offline) |
| `sendPhoto` welcome banner (`tarms_telegram_welcome.jpg`, `102K` <= 10 MB limit) | `TelegramUltraExperienceTest` | Verified (offline) |
| `editMessageText` & `answerCallbackQuery` | `TelegramUltraExperienceTest` | Verified (offline) |
| Strict owner `chat_id` authorization (constant-time `MessageDigest.isEqual`) | Unit tests | Verified (offline) |
| `verifyTelegramWebAppInitData` HMAC-SHA256 (`WebAppData`) | `backend/test/mini_app_init_data.test.js` (`20/20` backend tests green) | Verified (offline) |

## Remaining Live Checks (Required With Approved Bot & Operator)

1. Run BotFather configuration: `/setuserpic` (using `assets/logo.png`), `/setdescription`, `/setshortdescription`, `/setcommands`, and `/setmenubutton` (after HTTPS Mini App deployment).
2. Execute live smoke check against an approved test bot/chat ID confirming `getMe`, `sendPhoto`, HTML `sendMessage`, inline callback round-trip, and voice notice reply.
3. Confirm unauthorized `chat_id` rejection on live traffic.
4. Capture redacted live API evidence without logging tokens or chat IDs.
