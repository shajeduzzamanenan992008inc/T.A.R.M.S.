# B22 — Mini App Deployment Certification

- **Timestamp (UTC):** `2026-12-21T17:56:40Z`
- **Bundle Directory:** `mini-app/` (self-contained, zero external build dependencies)
- **Public HTTPS Hosting Status:** **`NOT VERIFIED / NOT DEPLOYED`**

## Real Defects Found & Fixed in B22

1. **Broken standalone asset paths fixed:** `mini-app/index.html` previously referenced `../assets/logo.png` and `../assets/tarms-welcome.png`, which would return HTTP 404 when `mini-app/` is hosted standalone. Read-only copies were placed in `mini-app/assets/` (verified byte-identical via SHA-256) and `index.html` now references `assets/logo.png` and `assets/tarms-welcome.png`. Originals in root `assets/` remain untouched.
2. **Content-Security-Policy added:** `<meta http-equiv="Content-Security-Policy">` restricts scripts to `'self'` and `https://telegram.org`, styles/images/connections to `'self'`, and sets `base-uri 'none'; form-action 'none'`.
3. **XSS-safe DOM diagnostics:** Replaced `diagList.innerHTML` template string with safe `document.createElement` / `textContent` nodes in `mini-app/app.js`.
4. **Telegram WebApp lifecycle hardened:** Added `themeChanged` and `viewportChanged` listeners (`viewportStableHeight`), safe `localStorage` try/catch wrappers for private/restricted WebViews, and `tg.sendData` error handling.
5. **Accessibility & low-resource fallback:** Added CSS `@media (prefers-reduced-motion: reduce)`, `@supports not (backdrop-filter: ...)` solid cosmic-navy fallback for older WebViews, `48px` minimum touch target on `.tab`, and `var(--tg-hint, var(--muted))` theme integration.
6. **Automated bundle verifier added:** `mini-app/verify.mjs`.

## Asset Integrity Verification (SHA-256)

| File | SHA-256 | Match |
|---|---|---|
| `assets/logo.png` ↔ `mini-app/assets/logo.png` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | **PASS** (exact match) |
| `assets/tarms-welcome.png` ↔ `mini-app/assets/tarms-welcome.png` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | **PASS** (exact match) |

## Verification Matrix

| Requirement | Status | Evidence |
|---|---|---|
| Self-contained static bundle | **PASS** | `node mini-app/verify.mjs` → `MINI_APP_VERIFY_PASS (assets=2)` |
| JS syntax & secret hygiene | **PASS** | Zero tokens, zero `innerHTML`, `SECRET_SCAN_CLEAN` |
| Backend `initData` HMAC-SHA256 verifier | **PASS** | `npm --prefix backend test` → **`20/20` passed** (`backend/test/mini_app_init_data.test.js`) |
| Telegram WebApp SDK (`ready`, `expand`, `themeChanged`, `viewportChanged`, `BackButton`, `MainButton`) | **PARTIAL** | Code implemented & verified; live inside-Telegram WebView QA pending |
| AI Command Center, Controls, Voice, Tasks, Diagnostics, Personalization, Offline/Error states | **PASS** (local) | Implemented honestly with zero fake metrics or bot tokens |
| Public HTTPS deployment | **BLOCKED / NOT VERIFIED** | No hosting credentials/deployment approved (`ENV_MINI_APP_URL=UNSET`) |
| Live `@BotFather → /setmenubutton` wiring | **BLOCKED** | Requires live HTTPS endpoint |

## Remaining Owner Hosting Actions

1. Upload/deploy the `mini-app/` folder to an HTTPS static host (GitHub Pages, Cloudflare Pages, Netlify, or TLS server).
2. Confirm the live URL loads `index.html`, `styles.css`, `app.js`, `assets/logo.png`, and `assets/tarms-welcome.png` with HTTP 200 and zero CSP console errors.
3. Configure `@BotFather → /setmenubutton` with that HTTPS URL and label `T.A.R.M.S.`.
4. Verify inside Telegram Android & iOS WebViews (safe areas, keyboard resize via `viewportChanged`, back button history, offline pill, and `initData` verification on any future live backend endpoint).
