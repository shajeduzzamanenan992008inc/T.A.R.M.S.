# T.A.R.M.S. — Telegram Branding Root Cause Audit

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Scope:** End-to-end audit of Telegram connection, bot identity, welcome flow, Command Center, Mini App, and Android Setup UI.

## Executive Summary

The repository already contained a strong, secure foundation for Telegram Direct HTTPS polling (`TelegramCommandPoller`), credential encryption (`TelegramCredentialVault`), owner-only authorization, branded HTML templates (`TelegramMessageTemplates`), an official welcome image derivative (`res/raw/tarms_telegram_welcome.jpg`), a standalone `TelegramBotIdentityService`, and a self-contained `mini-app/` bundle.

However, **six concrete integration gaps** prevented the official T.A.R.M.S. branding from applying automatically or appearing consistently:

| # | Root Cause | Evidence in Repository | Impact |
|---|---|---|---|
| 1 | **`TelegramBotIdentityService` was orphaned** | Zero references outside `TelegramBotIdentityService.kt` and `TelegramUltraExperienceTest.kt`. Neither `DefaultTelegramConnectionRepository` nor `TelegramSetupViewModel` injected or invoked it. | Connecting a bot verified `getMe`/`getChat`/`sendChatAction` only; bot name, description, short description, and command menu were never synced. |
| 2 | **Official brand metadata constants diverged from target identity** | `TARMSBrandSystem.BOT_DISPLAY_NAME` was `"T.A.R.M.S."` instead of `"T.A.R.M.S. | AI Control System"`; description and short description used older copy. | Even if identity sync ran, it would apply outdated identity strings. |
| 3 | **Identity service lacked read-back verification, concurrency guard, and typed status reporting** | `applyOfficialIdentity()` did not use a `Mutex`, did not re-read `getMyName`/`getMyDescription`/`getMyShortDescription`/`getMyCommands` after updates, did not record timestamps or structured HTTP error reasons (401/403/404/429/network), and returned plain string lists only. | Callers could not prove Telegram actually persisted changes or prevent duplicate concurrent sync requests. |
| 4 | **No automatic post-connection welcome experience** | `/start` and `/welcome` already worked inside `TelegramCommandPoller`, but connecting a bot never offered or dispatched the official welcome photo + HTML caption + inline keyboard automatically. | Users saw no welcome experience until manually typing `/start`. |
| 5 | **Android Telegram Setup UI omitted identity, branding, Mini App, and BotFather status** | `TelegramSetupScreen.kt` only rendered Bot Handle, Verified Chat, Transport, and Persistence. | Owners had no visibility into branding sync statuses, verification timestamps, manual sync controls, `@BotFather /setuserpic` instructions, or Mini App hosting status. |
| 6 | **Telegram Mini App theme/safe-area/verification polish incomplete** | `mini-app/app.js` only mapped `themeParams.hint_color` and showed minimal `MainButton` state handling without adapting background/text/accent theme parameters, safe-area insets, or empty/offline states. | Sub-optimal integration inside Telegram WebApp light/dark themes. |

## Assets Verified (Preserved Untouched)

| Asset Path | Dimensions | Size | Notes |
|---|---|---|---|
| `assets/logo.png` | `1024 × 1024` | `598,848 bytes` | Official emblem source for `@BotFather /setuserpic` |
| `assets/tarms-welcome.png` | `1280 × 720` | `789,060 bytes` | Official welcome banner source |
| `mini-app/assets/logo.png` | `1024 × 1024` | `598,848 bytes` | Bundled Mini App logo copy |
| `mini-app/assets/tarms-welcome.png` | `1280 × 720` | `789,060 bytes` | Bundled Mini App welcome banner copy |
| `app/src/main/res/raw/tarms_telegram_welcome.jpg` | `1280 × 720` | `103,967 bytes` | Optimized JPEG derivative sent via Telegram `sendPhoto` |
| `app/src/main/res/raw/tarms_bot_avatar.jpg` | `640 × 640` | `112,642 bytes` | Optimized JPEG derivative of `assets/logo.png` sent via Bot API 9.4 `setMyProfilePhoto` |

## Telegram Bot API Constraints Confirmed

1. **Supported via Bot API:** `getMe`, `getMyName`, `setMyName`, `getMyDescription`, `setMyDescription`, `getMyShortDescription`, `setMyShortDescription`, `getMyCommands`, `setMyCommands`, **`setMyProfilePhoto` (Bot API 9.4, Feb 9, 2026)**, `removeMyProfilePhoto`, `getUserProfilePhotos`, `sendPhoto`, `sendMessage`, `editMessageText`, `answerCallbackQuery`.
2. **Conditional / Owner Action Required:**
   - **Bot Profile Photo:** Supported automatically via Bot API 9.4 `setMyProfilePhoto` using `res/raw/tarms_bot_avatar.jpg` (JPEG derivative of `assets/logo.png`). If a Bot API server predates 9.4 (HTTP 404 / method not found), the app honestly reports `NOT_SUPPORTED_BY_BOT_API` with `@BotFather` → `/setuserpic` fallback instructions.
   - **Mini App Menu Button Live URL:** Requires a publicly reachable HTTPS domain configured via `@BotFather` → `/setmenubutton`. Cannot be deployed automatically inside this build environment.

## Baseline Verification Before Fixes

- **Backend Tests (`node --test backend/test/*.test.js`):** 20/20 passed
- **Mini App Verification (`node mini-app/verify.mjs`):** `MINI_APP_VERIFY_PASS (assets=2)`
- **Architecture:** Single authoritative polling pipeline (`TelegramCommandPoller` with `pollMutex`) → `CommandPipeline` → `AndroidActionExecutor`. Zero duplicate pipelines introduced.
