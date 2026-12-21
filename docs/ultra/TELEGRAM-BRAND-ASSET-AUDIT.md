# T.A.R.M.S. — Telegram Brand & Asset Audit (Phase B00)

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-21  
**Inventory File:** `docs/ultra/TELEGRAM-ASSET-INVENTORY.json` (`47` inspected files)

---

## 1. Official Brand Assets Verified on Disk

| Role | Source Path | Format | Dimensions | Size | Alpha | Notes |
|---|---|---|---|---|---|---|
| Official Logo Emblem | `assets/logo.png` | PNG | `1024x1024` | `598,848 B` | Yes | Hex-Vault Radar Smartphone **"T"** emblem on deep midnight navy with electric cyan/emerald glow |
| Official Logo Vector | `assets/logo.svg` | SVG | `512x512` | `19,657 B` | Yes | Scalable vector master of the official emblem |
| Official Wordmark | `assets/logo-wordmark.png` | PNG | `1560x500` | `303,682 B` | Yes | Official T.A.R.M.S. horizontal wordmark lockup |
| Official Wordmark Vector | `assets/logo-wordmark.svg` | SVG | `780x250` | `38,919 B` | Yes | Scalable vector wordmark |
| Official Welcome Image | `assets/tarms-welcome.png` | PNG | `1280x720` | `789,060 B` | No | Deep-space welcome hero showing the Hex-Vault T emblem, glowing "T.A.R.M.S." wordmark, and status pills (`Online`, `Telegram`, `Android`, `Remote control`) |
| Wide Banner | `assets/banner.png` / `assets/banner.svg` | PNG / SVG | `2560x800` / `1280x400` | `1,395,939 B` / `64,429 B` | No / Yes | Documentation and dashboard banner |
| Social Preview | `assets/social-preview.png` | PNG | `1280x640` | `617,078 B` | No | Open Graph card |
| Android Emblem Derivative | `app/src/main/res/drawable-nodpi/tarms_logo_emblem.webp` | WEBP | `384x384` | `27,004 B` | Yes | Already bundled in APK |
| Android Wordmark Derivative | `app/src/main/res/drawable-nodpi/tarms_logo_wordmark.webp` | WEBP | `780x250` | `32,552 B` | Yes | Already bundled in APK |
| Android Hero Derivative | `app/src/main/res/drawable-nodpi/tarms_hero_banner.webp` | WEBP | `960x300` | `35,486 B` | No | Already bundled in APK |
| Adaptive Launcher Icon | `app/src/main/res/drawable/ic_launcher_foreground.xml` | XML | vector | `3,593 B` | N/A | Custom launcher icon already configured |

## 2. Important Visual Identity Findings

- **Mascot / Robot:** No separate robot or mascot file exists inside `assets/`. The authentic official centerpiece of T.A.R.M.S. is the **Hex-Vault Radar Smartphone "T" Emblem**. No substitute mascot is invented or generated.
- **Official Palette Alignment (extracted from `assets/logo.png`, `assets/tarms-welcome.png`, and `TARMSColors.kt`):**
  - Deep Space Background: `#060913` / `#070B14`
  - Secondary Navy Backdrop: `#0D1422`
  - Elevated Surface: `#121D30`
  - Electric Cyan Primary: `#00E5FF` (app token `#00D9FF`)
  - Telegram/Royal Blue Secondary: `#2AABEE` / `#4D7CFF` (`#557BFF`)
  - Emerald Mint Success / Accent: `#20D6A0` (`#29D391`)
  - Warning Amber: `#FFB547`
  - Error Crimson: `#FF5364` (`#FF5577`)
  - Primary Text: `#F4F8FF` (`#F2F6FF`)
  - Secondary Text: `#9AAAC3`
- **Bundled Fonts (`app/src/main/res/font/`):**
  - `space_grotesk.ttf` (`31,964 B`) — headings/display
  - `plus_jakarta_sans.ttf` (`29,468 B`) — readable body text
  - `jetbrains_mono.ttf` (`57,404 B`) — technical labels, statuses, command IDs
  - Bangla rendering relies on Android system Noto Sans Bengali fallback (documented; no new heavy font download required).

## 3. Original Asset Preservation & Optimization Policy

- Zero files in `assets/` are deleted or modified destructively.
- `assets/tarms-welcome.png` (`789 KB`, `1280x720`) is ideal for Telegram `sendPhoto`. For low-bandwidth mobile uploads from Android, create a **read-only derivative** (`app/src/main/res/raw/tarms_telegram_welcome.jpg`, or `drawable-nodpi` JPEG/PNG) strictly as an additional copy while keeping `assets/tarms-welcome.png` untouched.
- SVG files (`logo.svg`, `radar.svg`, `telegram-chat.svg`, `footer.svg`, etc.) cannot be passed directly to Telegram `sendPhoto`; only raster PNG/JPG/WebP derivatives may be uploaded.
