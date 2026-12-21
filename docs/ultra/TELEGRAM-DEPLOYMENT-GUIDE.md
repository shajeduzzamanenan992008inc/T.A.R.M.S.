# T.A.R.M.S. — Telegram Deployment & Owner Action Guide

## 1. Direct Android Telegram Control (Zero Extra Servers)
1. Install the built APK on your Android device.
2. Open **T.A.R.M.S.** → **Telegram Connection** → enter your **Bot Token** and **Chat ID**.
3. Send `/start` to your bot in Telegram to receive the official welcome card and interactive Command Center buttons.
4. Enable optional Android permissions as needed (Camera/Flashlight, Accessibility, Device Admin Lock, Direct Call, End Active Call).

## 2. Optional Official Bot Identity Update
- Use `TelegramBotIdentityService.previewOfficialIdentity()` first to inspect current bot settings and keep a backup.
- Confirm explicitly before invoking `applyOfficialIdentity(confirmedByOwner = true)`.
- **BotFather-only manual actions:**
  1. Profile photo: open `@BotFather` → `/setuserpic` → upload `assets/logo.png`.
  2. Menu button / Mini App URL: open `@BotFather` → `/setmenubutton` → provide your deployed HTTPS URL.

## 3. Hosting the Local Mini App (`mini-app/`)
1. Deploy `mini-app/` alongside `assets/logo.png` and `assets/tarms-welcome.png` to any HTTPS static host (GitHub Pages, Cloudflare Pages, etc.).
2. Update the `@BotFather` menu button with the deployed HTTPS URL.
3. Never commit or embed Bot Tokens or Chat IDs inside `mini-app/`.
