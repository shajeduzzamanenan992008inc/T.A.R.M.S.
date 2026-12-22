# T.A.R.M.S. — Master Telegram Control Report

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Connection & Identity Model

- Preserves the existing **Bot Token + Owner Chat ID** direct HTTPS connection model (`EXISTING_AND_PRESERVED`).
- Bot tokens and chat IDs remain stored strictly in the encrypted Keystore-backed `TelegramCredentialVault`.
- Zero hardcoded bot tokens, chat IDs, or production credentials in source code or tests.

## 2. Phase B Security & Concurrency Hardening Applied

| Finding ID | Issue Identified in Phase A | Fix Applied | Status |
|---|---|---|---|
| D1 (HIGH) | `TelegramCommandPoller.handleIncomingMessage()` checked `msg.chat.id` only, without verifying `msg.chat.type == "private"` or `msg.from?.id` | Added `internal fun isAuthorizedMessageSender(msg, expected)` enforcing private chat type, constant-time `msg.chat.id`, and matching `msg.from.id` (when present) at the very top of `handleIncomingMessage()` | `IMPLEMENTED_AND_TESTED` |
| D2 (HIGH) | `TelegramCommandCoordinator.pollDirectTelegramOnce()` lacked `chat.type == "private"` and `from.id` verification | Added `internal fun isAuthorizedDirectSender(msg, expected)` using constant-time equality before dispatching any NL command | `IMPLEMENTED_AND_TESTED` |
| D3 (MEDIUM) | `TelegramCommandPoller.pollOnce()` lacked a `Mutex` guard against overlapping background + manual refresh calls | Added `pollMutex` and wrapped `pollOnce()` in `pollMutex.withLock { ... }` | `IMPLEMENTED_AND_TESTED` |
| D4 (MEDIUM) | `CommandIntelligenceViewModel.pollTelegramNow()` always invoked `TelegramCommandCoordinator.pollDirectTelegramOnce()` even while `TelegramCommandPoller` was actively polling | Routed manual refresh to `telegramCommandPoller.pollOnce()` when `isListening == true`, preserving coordinator fallback otherwise | `IMPLEMENTED_AND_TESTED` |
| Extra | Callback queries checked `chat.id` and `from.id` without verifying `chat.type == "private"` | `handleCallbackQuery()` now rejects non-`private` chat types when present | `IMPLEMENTED_AND_TESTED` |

## 3. Existing Telegram Capabilities Preserved

- Slash UI navigation (`/start`, `/welcome`, `/menu`, `/controls`, `/voice`, `/tasks`, `/status`, `/lang`, `/settings`, `/help`).
- Branded welcome message with official image (`res/raw/tarms_telegram_welcome.jpg`) and HTML/plain fallback.
- Inline keyboards, callback deduplication (`MAX_HANDLED_CALLBACK_IDS = 256`), and edit-in-place menus.
- Pending reply queue with retry limits and HTTP 429 `Retry-After` + exponential backoff.
- Voice/audio command receiving via `TelegramVoiceCommandReceiver`.

## 4. External Verification Boundaries

- Live Telegram Bot API testing (`getMe`, `getUpdates`, `sendMessage`, callbacks): `SKIPPED_BY_OWNER`.
- BotFather display name, description, commands, and avatar application: `SKIPPED_BY_OWNER`.
