# T.A.R.M.S. — Telegram Bot Integration Audit (Phase B01)

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-21

---

## 1. Capability Audit Matrix (Android Direct Bot vs Backend Gateway)

| Capability | Android Direct (`TelegramCommandPoller` / `TelegramBotApi`) | Backend Gateway (`telegramGateway.js`) | Gap / Action |
|---|---|---|---|
| Bot Token + Chat ID auth | PASS — Keystore (`TelegramCredentialVault`) | PASS — Encrypted server store | Preserve as-is |
| Authorization before AI/exec | PASS — `CommandPipeline.kt:83` | PASS — `isChatAuthorized` | Extend to `callback_query` on Android |
| `getUpdates` polling | PASS — Persisted offset, replay-safe | PASS — Offset + `allowed_updates` | Add `callback_query` handling on Android |
| Duplicate update protection | PASS — DataStore processed IDs | PASS — `processedTelegramUpdates` | Also deduplicate callback query IDs |
| Rate-limit (429) & backoff | PASS — `Retry-After` + exp backoff | PASS — Sliding window limiter | Preserve |
| 401/403 immediate stop | PASS | PASS | Preserve |
| Pending reply retry queue | PASS — DataStore persisted | PARTIAL | Preserve without re-executing actions |
| `sendMessage` with HTML/formatting | MISSING — Plain text only | MISSING — Plain text only | Add safe HTML escaping + template engine |
| Inline keyboards (`reply_markup`) | MISSING | PASS (`buildMainMenuMarkup`) | Add DTOs + Command Center keyboards on Android |
| `callback_query` & `answerCallbackQuery` | MISSING | PASS (signed nonces) | Add to `TelegramBotApi`, `TelegramDtos`, `TelegramCommandPoller` |
| `editMessageText` (live task status) | MISSING | MISSING | Add to `TelegramBotApi` + `TelegramCommandPoller` with graceful fallback |
| `sendPhoto` (official welcome card) | MISSING | MISSING | Add multipart `sendPhoto` using bundled `tarms_telegram_welcome` derivative |
| `getMe` / `getMyCommands` / `setMyCommands` | `getMe` PASS; commands MISSING | `getMe` PASS; commands MISSING | Add command registration & identity audit helper (explicit opt-in only) |
| Bot identity (`getMyName` / `getMyDescription` / `getMyShortDescription`) | MISSING | MISSING | Add read/preview + explicit-apply helper; document BotFather-only items (profile photo/menu button restrictions) |
| Voice message (`message.voice`) handling | MISSING | MISSING | Add DTO + safe honest explanation / STT bridge hook (no covert audio) |
| Live task monitor & status edits | MISSING | PARTIAL (`/commands`) | Connect to real `CommandPipeline.executionHistory` & `PollerStatus` |
| Personalization (language, style, reduced motion) | PARTIAL (theme only) | MISSING | Extend `AppSettings` + `TarmsPreferencesDataSource` |
| Telegram Mini App | MISSING | MISSING | Create local Mini App scaffold + honest deployment guide (no fake hosting claim) |
| Secret redaction | PASS (`SecurityValidator.redactSecrets`) | PASS (`redactSecrets`) | Preserve across all new HTML/callback paths |

## 2. Security Findings

- **PASS:** `CommandPipeline` validates `authorizedChatId` before language detection, translation, context tracker, or cloud fallback.
- **PASS:** `TelegramCommandPoller` stops immediately on HTTP 401/403 and masks errors through `securityValidator.redactSecrets(...)`.
- **PASS:** No bot token or raw chat ID is hardcoded in source files or Gradle configs.
- **ACTION REQUIRED (B07/B17):** New `callback_query` updates on Android MUST verify `callbackQuery.from.id == authorizedChatId` AND `callbackQuery.message.chat.id == authorizedChatId` (when present) BEFORE answering or dispatching any action.
- **ACTION REQUIRED (B06/B17):** All dynamic text placed into HTML-formatted Telegram messages must be strictly HTML-escaped and secret-redacted first, with plain-text fallback if Telegram rejects markup (HTTP 400).
