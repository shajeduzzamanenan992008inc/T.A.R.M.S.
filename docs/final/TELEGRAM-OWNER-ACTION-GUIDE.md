# T.A.R.M.S. — Owner Action Guide (`@BotFather` & Deployment)

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

The following steps **cannot** be automated by the Telegram Bot API or inside this build container and must be performed once by the bot owner:

## 1. Bot Profile Photo (Automatic via Bot API 9.4, Fallback Only on Older Servers)

T.A.R.M.S. automatically uploads **`app/src/main/res/raw/tarms_bot_avatar.jpg`** (a `640 × 640` JPEG derivative of **`assets/logo.png`**) using official **Telegram Bot API 9.4 `setMyProfilePhoto`**.

Use `@BotFather` manually **only if** the app reports `NOT_SUPPORTED_BY_BOT_API` (e.g., an older self-hosted Bot API server):

1. Open `@BotFather` in Telegram.
2. Send `/setuserpic`.
3. Select your T.A.R.M.S. bot.
4. Upload the official logo file: **`assets/logo.png`** (`1024 × 1024`, `598,848 bytes`).

## 2. Deploy the Telegram Mini App Over HTTPS & Set Menu Button (`OWNER_ACTION_REQUIRED`)

1. Host the self-contained **`mini-app/`** directory on an HTTPS static host (GitHub Pages, Cloudflare Pages, Netlify, or your own TLS server).
2. Confirm the live URL loads cleanly over `https://`.
3. Open `@BotFather` → `/setmenubutton`.
4. Select your T.A.R.M.S. bot → enter the live HTTPS URL and button label **`T.A.R.M.S.`**.
5. Ensure any backend API reading `WebApp.initData` validates the HMAC-SHA256 signature server-side using `backend/src/security.js` (`verifyTelegramWebAppInitData`).

## 3. Live End-to-End Verification Checklist (After Steps 1–2)

1. Connect your Bot Token + personal Chat ID in the T.A.R.M.S. Android app with **"Apply official T.A.R.M.S. branding on connect"** enabled.
2. Confirm all four Bot API rows show `SUCCESS`:
   - Bot Display Name: `T.A.R.M.S. | AI Control System`
   - Bot Description
   - Bot Short Description
   - Command Menu (9 commands)
3. Confirm the official welcome photo + Command Center keyboard arrive in your Telegram chat (or tap **Send Welcome Experience**).
4. Test `/start`, `/menu`, `/controls`, `/tasks`, `/status`, `/voice`, `/lang`, `/settings`, `/help`, and at least one device action button.
5. Keep your Bot Token private; never commit or paste it into public chats. If ever exposed, run `/revoke` in `@BotFather`.
