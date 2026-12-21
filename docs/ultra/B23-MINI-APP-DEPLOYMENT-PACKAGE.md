# B23 — Mini App Deployment Package

- **Timestamp (UTC):** `2026-12-21T18:08:30Z`
- **Source Directory:** `mini-app/`
- **Deployment Archive:** `build/release-artifacts/tarms-mini-app-1.0.0.tar.gz` (`1.4M`)
- **Archive SHA-256:** `121abed9c5e815672621b4da8e8b9e5635bd4122d50e6a9960f8b013f15f79c2`
- **Checksum File:** `build/release-artifacts/tarms-mini-app-1.0.0.tar.gz.sha256`
- **Public HTTPS Hosting Status:** **`NOT VERIFIED / NOT DEPLOYED`**

## Archive Contents (Verified via `tar -tzf`)

- `mini-app/index.html` (CSP meta tag, `theme-color: #050711`, zero `../assets/` links)
- `mini-app/styles.css` (B21 OMEGA cosmic glass UI, `@media (prefers-reduced-motion: reduce)`, `@supports not` backdrop fallback, `48px` tab touch targets, `var(--tg-hint, var(--muted))`)
- `mini-app/app.js` (safe DOM `createElement`/`textContent`, `themeChanged`/`viewportChanged` listeners, safe `localStorage` wrappers, `tg.sendData` error catch, zero tokens)
- `mini-app/assets/logo.png` (exact SHA-256 copy of untouched `assets/logo.png`)
- `mini-app/assets/tarms-welcome.png` (exact SHA-256 copy of untouched `assets/tarms-welcome.png`)

*(Excluded from production archive: `verify.mjs`, `README.md`.)*

## Release Verification Checklist

| Requirement | Status | Evidence |
|---|---|---|
| Self-contained static bundle | **PASS** | `node mini-app/verify.mjs` → `MINI_APP_VERIFY_PASS (assets=2)` |
| SHA-256 checksum generated | **PASS** | `build/release-artifacts/tarms-mini-app-1.0.0.tar.gz.sha256` |
| Backend `initData` HMAC-SHA256 verification | **PASS** | `npm --prefix backend test` → **`20/20` passed** |
| CSP, safe DOM, zero secrets | **PASS** | Verified by `mini-app/verify.mjs` + `SECRET_SCAN_CLEAN` |
| Public HTTPS deployment | **BLOCKED / NOT VERIFIED** | No hosting target/credentials provided; not deployed |
| BotFather `/setmenubutton` URL | **BLOCKED** | Requires live HTTPS origin |

## Owner Static-Hosting Deployment Steps

1. Verify archive integrity: `sha256sum -c build/release-artifacts/tarms-mini-app-1.0.0.tar.gz.sha256`
2. Extract `mini-app/` and deploy its contents to any HTTPS static host (Cloudflare Pages, GitHub Pages, Netlify, or TLS server).
3. Confirm HTTP 200 on `/`, `/styles.css`, `/app.js`, `/assets/logo.png`, and `/assets/tarms-welcome.png` with zero CSP console errors.
4. Register the live HTTPS URL in `@BotFather → /setmenubutton` (label: `T.A.R.M.S.`).
5. Validate inside Telegram Android & iOS WebViews (safe areas, keyboard resize, back button, offline pill, reduced motion).
