# T.A.R.M.S. — Ultra Telegram Experience Implementation Plan (B02–B19)

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Based On:** B00 Asset/Baseline Audit & B01 Integration Audit

---

## Phased Execution Roadmap

| Phase | Scope | Concrete Deliverables |
|---|---|---|
| B02 | Official Brand Identity Engine | `TARMSBrandSystem.kt` centralizing official name, founder credit, asset references, palette tokens (aligned to `assets/logo.png` & `TARMSColors.kt`), emoji policy, spacing, and animation defaults |
| B03 | Typography & Design System | Audit bundled `space_grotesk.ttf`, `plus_jakarta_sans.ttf`, `jetbrains_mono.ttf` + Bangla fallback; reusable `BrandHeader`, `PremiumMessageCard`, `StatusIndicator`, `CommandCard`, `TaskProgressBar`, `AIThinkingIndicator`, `VoiceStateIndicator`, `ConnectionStateCard` |
| B04 | Media & Animation Engine | Optimize `assets/tarms-welcome.png` into lightweight Android raw derivative (original untouched); `TelegramMediaEngine` + 15-state `TarmsVisualState` mapping with reduced-motion static fallbacks; `docs/ultra/TELEGRAM-BRAND-AND-ANIMATION-SYSTEM.md` |
| B05 | Premium Welcome Experience | Branded `/start` / `welcome` response with official welcome photo (`sendPhoto` + text fallback), founder credit, real connection status, language badge, and real inline keyboard buttons |
| B06 | Premium Message Templates | `TelegramMessageTemplates.kt` with strict HTML escaping, secret redaction, Bangla/Banglish/English localization, and restrained emoji policy |
| B07 | Interactive Command Center | `TelegramCommandCenter.kt` + `callback_query` routing in `TelegramCommandPoller` (strict owner auth, nonce/action validation, zero fake buttons, `editMessageText` in-place navigation) |
| B08 | AI Command Experience | Preserve single `CommandPipeline` + `AndroidActionExecutor`; add `/menu`, `/status`, `/tasks`, `/diagnostics`, `/perms`, `/lang`, `/voice`, `/help`, `/settings` routing seamlessly through existing pipeline |
| B09 | Multilingual Experience | Bangla / Banglish / English template rendering & persisted user language preference (`AUTO` / `ENGLISH` / `BANGLA` / `BANGLISH`) |
| B10 | Voice Experience | Detect incoming Telegram `voice` messages safely; report real processing state and honest STT limitation (no hidden mic recording, no fake offline transcript); expose in-app Voice Intelligence entry |
| B11 | AI Thinking & Task Animation | Edit Telegram status message across real lifecycle states (`RECEIVED → VALIDATING → TRANSLATING → EXECUTING → final`) without fake percentages |
| B12 | Live Task Monitor | Real task snapshots from `CommandPipeline.executionHistory` & `PollerStatus` with ID, status, start time, step, and result |
| B13 | Custom T.A.R.M.S. Mini App | Inspect absence → deliver responsive static local Mini App bundle (`mini-app/index.html`, `styles.css`, `app.js`) using official brand tokens, plus exact hosting/BotFather launch steps (clearly marked NOT DEPLOYED) |
| B14 | Personalization Engine | Extend `AppSettings` & `TarmsPreferencesDataSource` with `telegramLanguage`, `responseStyle`, `reducedMotion`, `animationIntensity`, `telegramNotificationsEnabled` |
| B15 | Bot Identity Configuration | `TelegramBotIdentityService.kt` with `getMyName`, `getMyDescription`, `getMyShortDescription`, `getMyCommands`, `setMyCommands`, preview-before-apply workflow, and BotFather-only documentation |
| B16 | Performance & Resource Optimization | Lightweight JPEG welcome asset, bounded callback cache, non-blocking animations, single polling loop, message-edit preference over chat flooding |
| B17 | Security & Authorization Validation | Strict owner chat verification on messages AND callbacks, HTML escaping, token redaction, no arbitrary code/shell, no surveillance |
| B18 | Full QA & Regression | New unit & Robolectric tests for brand system, message templates, HTML escaping, callback auth, command center navigation, welcome/edit flows, bot identity service, and full regression suite |
| B19 | Final Certification | `TELEGRAM-ULTRA-FINAL-CERTIFICATION.md`, `TELEGRAM-FEATURE-MATRIX.md`, `TELEGRAM-DEPLOYMENT-GUIDE.md`, `TELEGRAM-KNOWN-LIMITATIONS.md` |
