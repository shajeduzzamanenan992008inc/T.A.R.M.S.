# T.A.R.M.S. — Automatic Bot Identity Integration

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## Official Identity Specification (`TARMSBrandSystem.kt`)

| Field | Official Value | Telegram Bot API Method |
|---|---|---|
| Display Name | `T.A.R.M.S. \| AI Control System` | `setMyName` / `getMyName` |
| Description | `T.A.R.M.S. — An advanced AI-powered Android and Telegram control ecosystem. Voice intelligence, intelligent automation, task management and secure remote control. Founder & Builder: Shajeduzzaman Enan.` | `setMyDescription` / `getMyDescription` |
| Short Description | `T.A.R.M.S. AI Control — Voice, Automation & Android Intelligence.` | `setMyShortDescription` / `getMyShortDescription` |
| Command Menu | `/start`, `/menu`, `/controls`, `/tasks`, `/status`, `/voice`, `/lang`, `/settings`, `/help` | `setMyCommands` / `getMyCommands` |
| Profile Photo | `res/raw/tarms_bot_avatar.jpg` (JPEG derivative of `assets/logo.png`, `640 × 640`) | `setMyProfilePhoto` (Bot API 9.4) / `getUserProfilePhotos` presence check; `NOT_SUPPORTED_BY_BOT_API` fallback on older servers |
| Mini App Button | `mini-app/` bundle | **OWNER_ACTION_REQUIRED** (`@BotFather /setmenubutton`) |

## Key Enhancements in `TelegramBotIdentityService.kt`

1. **Typed Status Model (`BrandingSyncStatus`):**
   - `SUCCESS`, `FAILED`, `NOT_SUPPORTED_BY_BOT_API`, `OWNER_ACTION_REQUIRED`, `NOT_RUN`.
   - Profile photo reports `SUCCESS` only when `setMyProfilePhoto` succeeds (with `getUserProfilePhotos` presence check), `NOT_SUPPORTED_BY_BOT_API` if an older server rejects it (HTTP 404 / method not found), and `FAILED` on API/network/payload errors. Mini App menu button always reports `OWNER_ACTION_REQUIRED` (never fabricated `SUCCESS`).
2. **Concurrency Guard (`syncMutex`):**
   - `syncMutex.tryLock()` prevents duplicate concurrent identity updates.
3. **Owner Approval Gate (`confirmedByOwner`):**
   - Zero write calls execute unless explicitly approved by the owner.
4. **Post-Update Read-Back Verification (`applyAndVerifyOfficialIdentity`):**
   - Calls `getMe`, `getMyName`, `getMyDescription`, `getMyShortDescription`, `getMyCommands` after updates and compares actual vs expected official values field-by-field.
   - Records verification timestamp (`verifiedAtEpochMs`).
   - Preserves backwards compatibility with the existing `applyOfficialIdentity(confirmedByOwner = ...)` signature (`verifyAfterApply = false` default).
5. **Detailed Secret-Safe Error Classification:**
   - Distinguishes HTTP 401, 403, 404, 429 (`retry_after`), timeouts, and network errors — always redacted through `SecurityValidator.redactSecrets()`.
6. **Connection Flow Integration (`TelegramSetupViewModel.kt`):**
   - Runs automatically after a valid bot connection when the owner approval toggle (`applyOfficialBrandingOnConnect`) is enabled.
   - **Failure Isolation:** Branding or welcome failures NEVER disconnect or fail a valid Telegram connection.
   - Includes manual **Sync Official T.A.R.M.S. Branding** button behind an explicit confirmation dialog.
