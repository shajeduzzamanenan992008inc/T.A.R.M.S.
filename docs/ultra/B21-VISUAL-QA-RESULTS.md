# B21 — Visual QA Results

- **Timestamp (UTC):** `2026-12-21T17:45:15Z`

## Automated Visual & Contract Checks

| Area | Method | Result |
|---|---|---|
| Official brand assets intact | `ls -lh` integrity check | **PASS** — `assets/logo.png` (`585K`), `assets/tarms-welcome.png` (`771K`), derivative `tarms_telegram_welcome.jpg` (`102K`) |
| 18-state engine & legacy aliases | `TelegramUltraExperienceTest` | **PASS** |
| Legacy palette regression | `DesignSystemAndRedesignRobolectricTest` | **PASS** (untouched test, exact hex match verified) |
| B21 Telegram HTML template & uppercase keyboard | `TelegramUltraExperienceTest` | **PASS** (`━━━━━━━━━━━━━━━━━━` divider & `AI COMMAND CENTER` label verified) |
| Compose compilation & lint | `compile_applet`, `:app:lintDebug` | **PASS** (`0` lint errors, `0` fatal) |
| Mini App JS syntax | `node --check mini-app/app.js` | **PASS** (`MINI_APP_JS_OK`) |
| Reduced motion support | Code inspection (`rememberReducedMotionEnabled()`, CSS `prefers-reduced-motion`) | **PASS** |

## Manual Visual QA Still Required (No Emulator / Live Bot / Browser Capture Available)

1. Capture real Android phone & tablet screenshots for `TarmsHeroBannerCard`, dark/light themes, large system font scale (`1.3x+`), and TalkBack focus rings.
2. Verify live Telegram mobile & desktop chat rendering of welcome photo + HTML cards + inline keyboards.
3. Verify hosted HTTPS `mini-app/` inside Telegram Android & iOS WebViews (safe-area insets, glass blur performance, `themeParams` adaptation).
