# B22 — Real-World Telegram & BotFather Certification

- **Timestamp (UTC):** `2026-12-21T17:56:40Z`
- **Project:** T.A.R.M.S. (`com.tarms.app`) — Founder & Builder: Shajeduzzaman Enan
- **Git Status:** `.git` absent in container (branch/HEAD hash unavailable; not fabricated).
- **Configured Credentials in Environment:** `ENV_TELEGRAM_TOKEN=UNSET`, `ENV_TELEGRAM_CHAT_ID=UNSET`, `ENV_MINI_APP_URL=UNSET` (no production token read, used, or logged).

## Live Telegram Bot API Verification Matrix

| Requirement | Offline/Code Status | Live API Status | Evidence |
|---|---|---|---|
| Bot identity (`getMe`, `getMyName`, `getMyDescription`, `getMyShortDescription`, `getMyCommands`) | **PASS** | **BLOCKED** | `TelegramBotIdentityService.kt` verified offline; live check blocked (`ENV_TELEGRAM_TOKEN=UNSET`) |
| Polling & update offset handling (`getUpdates`) | **PASS** | **BLOCKED** | `TelegramCommandPoller.kt:217,262,742` persists offset strictly after handling; tested in `:app:testDebugUnitTest` (`281/281`) |
| Message delivery (`sendMessage` HTML + HTTP 400 plain-text fallback + HTTP 500 retry queue) | **PASS** | **BLOCKED** | `TelegramCommandPollerTest` & `TelegramUltraExperienceTest` |
| Welcome photo delivery (`sendPhoto`) | **PASS** | **BLOCKED** | `app/src/main/res/raw/tarms_telegram_welcome.jpg` (`102K` <= 10 MB Telegram limit) |
| Message editing (`editMessageText`) | **PASS** | **BLOCKED** | `TelegramCommandPoller.kt:647` verified offline |
| Inline keyboard callbacks (`answerCallbackQuery`) | **PASS** | **BLOCKED** | `TelegramCommandPoller.kt:674` verified offline |
| Owner-first authorization (constant-time `MessageDigest.isEqual`) | **PASS** | **BLOCKED** | `TelegramCommandPoller.kt:299,316,428,583-587` |
| Unauthorized user rejection | **PASS** | **BLOCKED** | Tested via fake HTTP transport in `TelegramCommandPollerTest` & `backend` tests (`20/20`) |
| Reconnect & HTTP 429 exponential backoff | **PASS** | **BLOCKED** | `TelegramCommandPoller.kt:153-168,225-239,814-817` (stops on HTTP 401/403) |
| Duplicate update protection | **PASS** | **BLOCKED** | `commandPipeline.hydrateProcessedIds(processedCmds, processedUpdates)` (`TelegramCommandPoller.kt:733-734`) |
| Supported command routing (EN / Bangla / Banglish) | **PASS** | **BLOCKED** | Single `CommandPipeline` preserved; `281/281` Android tests passed |

## BotFather Configuration Status

| Setting | Prepared Value / Asset | Applied Status |
|---|---|---|
| Official display name | `T.A.R.M.S.` (`TARMSBrandSystem.BOT_DISPLAY_NAME`) | **NOT VERIFIED** |
| Official description | `TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION` | **NOT VERIFIED** |
| Short description | `TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION` | **NOT VERIFIED** |
| Command menu (9 commands) | `start`, `menu`, `controls`, `tasks`, `status`, `voice`, `lang`, `settings`, `help` (`TelegramBotIdentityService.officialBotCommands()`) | **NOT VERIFIED** |
| Official profile logo | `assets/logo.png` (`585K`, SHA-256 `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a`) | **NOT VERIFIED** (manual `@BotFather → /setuserpic` required) |
| Mini App menu button | Self-contained `mini-app/` bundle ready | **BLOCKED** (requires deployed HTTPS URL + `@BotFather → /setmenubutton`) |

## Exact Manual Steps for Live Verification (Owner Action Required)

1. Open the T.A.R.M.S. Android app → **Telegram Connection** → enter your approved test **Bot Token** and **Chat ID**.
2. Send `/start` to the bot from the authorized chat and confirm receipt of the official welcome photo (`tarms-welcome.jpg`), HTML card, and inline Command Center buttons.
3. Tap **AI Command Center**, **Controls**, **Tasks**, **Language**, and **Settings** buttons to confirm `editMessageText` and `answerCallbackQuery` round-trips.
4. Send a message from a second unauthorized Telegram account and confirm it is rejected with zero device action executed.
5. Temporarily toggle Airplane Mode on the Android device, send a command, restore connectivity, and confirm backoff reconnect and single execution (no duplicates).
6. In `@BotFather`:
   - `/setname` → `T.A.R.M.S.`
   - `/setdescription` → copy `TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION`
   - `/setabouttext` → copy `TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION`
   - `/setcommands` → paste the 9 commands from `TelegramBotIdentityService.officialBotCommands()`
   - `/setuserpic` → upload `assets/logo.png`
   - `/setmenubutton` → configure after HTTPS Mini App deployment (label: `T.A.R.M.S.`).
7. Or, optionally inside the app after reviewing `TelegramBotIdentityService.previewOfficialIdentity()`, invoke `applyOfficialIdentity(confirmedByOwner = true)` for API-supported fields.
