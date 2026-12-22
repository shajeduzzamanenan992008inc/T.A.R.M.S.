# T.A.R.M.S. — Welcome Experience Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## Implemented Welcome Flow

| Surface | Status | Details |
|---|---|---|
| Official original welcome asset | `VERIFIED (SHA-256)` | `app/src/main/res/raw/tarms_telegram_welcome_original.png` (`1280 × 720`, `789,060 bytes`, SHA-256 `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3`) — byte-for-byte copy of `assets/tarms-welcome.png`, sent as `tarms-welcome.png` (`image/png`) |
| Legacy welcome JPEG asset | `PRESERVED` | `app/src/main/res/raw/tarms_telegram_welcome.jpg` (`1280 × 720`, `103,967 bytes`) kept untouched (zero deletions) |
| `/start` and `/welcome` photo dispatch | `VERIFIED (Mocked API)` | Sends multipart `sendPhoto` using original PNG + HTML caption + Founder credit + Command Center inline keyboard |
| Photo failure fallback | `VERIFIED (Mocked API)` | Automatically falls back to HTML `sendMessage` with inline keyboard if `sendPhoto` fails |
| Duplicate `/start` update deduplication | `VERIFIED (Mocked API)` | Bounded `handledWelcomeUpdateIds` (`MAX_HANDLED_CALLBACK_IDS = 256`) prevents duplicate welcome sends |
| Automatic post-connection welcome | `VERIFIED (Mocked API)` | `TelegramCommandPoller.sendWelcomeExperience(force = false)` invoked after connect; deduplicates per session chat |
| Manual resend button in Android UI | `IMPLEMENTED` | **Send Welcome Experience** button in `TelegramSetupScreen` calls `sendWelcomeExperience(force = true)` |
| Localized EN / বাংলা / Banglish welcome copy | `VERIFIED (Unit)` | Upgraded with concise capability overview, tasteful Unicode icons (`◈`, `◉`, `◇`, `▸`, `🌐`, `⚡`), `Founder & Builder: Shajeduzzaman Enan`, HTML safely escaped via `escapeHtml()`, and caption length strictly `<= 980` chars |
| Android Setup hero preview | `VERIFIED (Robolectric)` | Renders exact original `tarms_original_welcome.png` (`testTag("telegram_original_welcome_banner")`) |
| Automated tests | `VERIFIED (Gradle JVM)` | `TelegramUltraExperienceTest`: **7/7**, `OriginalAssetAndBrandingIntegrityTest`: **5/5**, `TelegramCommandPollerTest`: **8/8** |
| Live Telegram client rendering | `OWNER_ACTION_REQUIRED` | Requires live Bot Token and owner Telegram client verification (no live API calls executed) |
