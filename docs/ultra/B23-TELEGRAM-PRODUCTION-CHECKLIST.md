# B23 — Telegram Production Checklist

- **Timestamp (UTC):** `2026-12-21T18:08:30Z`
- **Production Bot Mutations Performed:** **NONE** (no credentials read, used, exposed, or changed).

## Production Readiness Checklist

| Item | Code / Prep Status | Live Verification Status | Notes |
|---|---|---|---|
| Bot Display Name (`T.A.R.M.S.`) | **PASS** | **NOT VERIFIED** | `TARMSBrandSystem.BOT_DISPLAY_NAME` |
| Bot Description & Short Description | **PASS** | **NOT VERIFIED** | `TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION` / `OFFICIAL_BOT_SHORT_DESCRIPTION` |
| Official Profile Logo (`assets/logo.png`, `585K`) | **PASS** | **NOT VERIFIED** | Manual `@BotFather → /setuserpic` required |
| Command Menu (9 official commands) | **PASS** | **NOT VERIFIED** | `TelegramBotIdentityService.officialBotCommands()` |
| Welcome Photo (`tarms_telegram_welcome.jpg`, `102K`) | **PASS** | **NOT VERIFIED** | Derivative of untouched `assets/tarms-welcome.png` |
| Polling & Offset Persistence | **PASS** | **BLOCKED** | Persists offset strictly after update processing |
| Owner-First Authorization | **PASS** | **BLOCKED** | Constant-time `MessageDigest.isEqual` allowlist check |
| Inline Callback Authorization | **PASS** | **BLOCKED** | Rejects unauthorized `from.id` / `chat.id` senders |
| Message Delivery & HTML Fallback | **PASS** | **BLOCKED** | HTTP 400 plain-text fallback; HTTP 500 queued for retry |
| Rate Limit & Network Recovery | **PASS** | **BLOCKED** | Honors HTTP 429 `retry_after`, exponential backoff, stops on HTTP 401/403 |
| Duplicate Update Protection | **PASS** | **BLOCKED** | Hydrated `processedCommandIds` & `processedUpdateIds` |
| BotFather Menu Button (Mini App) | **PARTIAL** | **BLOCKED** | Requires live HTTPS deployment of `tarms-mini-app-1.0.0.tar.gz` |

## Safe Rollout Sequence (Owner Action)

1. Back up current bot settings using `TelegramBotIdentityService.previewOfficialIdentity()`.
2. Apply BotFather manual settings (`/setuserpic` with `assets/logo.png`, `/setcommands`, descriptions, and `/setmenubutton` once hosted).
3. Test with an approved owner account first (`/start`, `/menu`, `/controls`, `/tasks`, `/status`, `/lang`, `/settings`, `/help`).
4. Confirm unauthorized account rejection, Airplane-Mode reconnect, and zero duplicate command execution before sharing widely.
