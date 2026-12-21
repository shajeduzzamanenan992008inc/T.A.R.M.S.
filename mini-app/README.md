# T.A.R.M.S. Telegram Mini App (Self-Contained Deployment Bundle — Not Deployed)

This zero-dependency static bundle provides the B21 OMEGA cosmic T.A.R.M.S. interface (official Hex-Vault logo, welcome hero, waveform, navigation tabs, personalization, diagnostics, and control tiles). All required assets are copied into `mini-app/assets/` so the folder deploys cleanly to any HTTPS static host without broken relative paths.

## Status
- **Self-contained bundle:** READY (`index.html`, `styles.css`, `app.js`, `assets/logo.png`, `assets/tarms-welcome.png`)
- **Automated bundle check:** `node mini-app/verify.mjs`
- **Public HTTPS hosting:** **NOT DEPLOYED**
- **BotFather menu button:** **NOT CONFIGURED** (requires a live HTTPS URL)

## Deployment Steps (Owner Action Required)
1. Deploy the `mini-app/` directory directly to an HTTPS static host (GitHub Pages, Cloudflare Pages, Netlify, or your own TLS server).
2. Open `@BotFather` in Telegram → `/setmenubutton` → choose your T.A.R.M.S. bot → enter the live HTTPS URL and label `T.A.R.M.S.`.
3. Never embed your Bot Token or Chat ID in any Mini App file. Always verify `initData` HMAC-SHA256 server-side using `backend/src/security.js`.
