# T.A.R.M.S. — Mini App Branding Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Bundle Status:** `BUNDLE_READY / NOT_DEPLOYED`

## 1. Original Asset Preservation in `mini-app/assets/`

| Mini App File | Format / Dimensions | Size | SHA-256 | Matches Root `assets/` |
|---|---|---|---|---|
| `mini-app/assets/logo.png` | PNG `1024 × 1024` sRGB | `598,848 bytes` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | `YES` (byte-for-byte) |
| `mini-app/assets/tarms-welcome.png` | PNG `1280 × 720` sRGB | `789,060 bytes` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | `YES` (byte-for-byte) |

## 2. Branding & UX Upgrades Implemented

- **`mini-app/index.html`:**
  - Displays untouched original `assets/logo.png` and `assets/tarms-welcome.png`.
  - Preserves T.A.R.M.S. brand hierarchy and `Founder & Builder: Shajeduzzaman Enan` credit.
  - Added tasteful icons on navigation tabs and Android control tiles.
  - Added accessible `<div id="runtime-alert" class="alert-banner" role="alert" hidden></div>` for offline/send failure states.
- **`mini-app/app.js`:**
  - Maps Telegram WebApp `themeParams` including `--tg-secondary-bg` and `--tg-btn-text`.
  - Supports Telegram `BackButton` and `MainButton` with `showProgress(true)` / `hideProgress()` around `sendData`.
  - Added `setRuntimeAlert()` for clean user-facing offline/error messaging.
  - Zero `innerHTML` usage (safe DOM updates).
- **`mini-app/styles.css`:**
  - Added `.alert-banner` styling matching deep cosmic navy/black with cyan/blue/violet accents.
  - Preserves reduced-motion support, `@supports not` fallback, and accessible `>= 48px` touch targets.
- **`mini-app/verify.mjs`:**
  - Added automated byte-for-byte **SHA-256 verification** comparing `mini-app/assets/*` directly against `../assets/*`.
  - Validates title, founder credit, and presence of `#runtime-alert`.

## 3. Automated Verification Results

- **`node mini-app/verify.mjs`:** **`MINI_APP_VERIFY_PASS (assets=2, originals_sha256=VERIFIED)`**
- **`backend` (`npm run check && npm test`):** **20/20 passed** (including `initData` HMAC validation tests; 0 failed, 0 cancelled, 0 skipped)
- **Secret scan:** **`SECRET_SCAN_CLEAN`**

## 4. Remaining Owner Actions

- HTTPS hosting deployment of `mini-app/` and configuring the WebApp URL via `@BotFather -> /setmenubutton` remain `OWNER_ACTION_REQUIRED`.
- Live launch and visual verification inside an actual Telegram client remain `OWNER_ACTION_REQUIRED`.
