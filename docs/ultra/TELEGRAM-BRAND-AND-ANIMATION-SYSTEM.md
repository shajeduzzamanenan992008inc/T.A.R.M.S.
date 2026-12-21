# T.A.R.M.S. — Brand & Animation System (Phases B02–B04)

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Engine Class:** `com.tarms.app.presentation.brand.TARMSBrandSystem`

---

## 1. Official Media Pipeline

- **Preserved originals (read-only):** `assets/logo.png` (`1024x1024`), `assets/logo.svg`, `assets/logo-wordmark.png`, `assets/banner.png`, `assets/tarms-welcome.png` (`1280x720`, `771 KB`).
- **Optimized Android derivative (generated via ImageMagick, original untouched):** `app/src/main/res/raw/tarms_telegram_welcome.jpg` (`1280x720`, progressive JPEG, stripped metadata, `102 KB` — **86.8% smaller** for fast mobile `sendPhoto` delivery).
- **Pre-existing WebP derivatives:** `tarms_logo_emblem.webp` (`384x384`), `tarms_logo_wordmark.webp` (`780x250`), `tarms_hero_banner.webp` (`960x300`).
- **Fallback chain:** `sendPhoto` (welcome JPG) → if rejected/offline/oversize (>10 MB), falls back automatically to styled HTML `sendMessage` welcome card → if HTML rejected, falls back to plain-text `sendMessage`.

## 2. 15 Canonical Visual & Animation States (`TarmsVisualState`)

| # | State | Telegram Badge | Accent | Animated | Base Duration |
|---|---|---|---|---|---|
| 1 | `STARTUP` | `◐` | `#00E5FF` | Yes | 520 ms |
| 2 | `WELCOME` | `◈` | `#00E5FF` | Yes | 520 ms |
| 3 | `IDLE` | `●` | `#29D391` | No | 0 ms |
| 4 | `LISTENING` | `◉` | `#00E5FF` | Yes | 900 ms |
| 5 | `VOICE_PROCESSING` | `◎` | `#557BFF` | Yes | 750 ms |
| 6 | `AI_THINKING` | `◈` | `#00E5FF` | Yes | 800 ms |
| 7 | `RESPONSE_GENERATION` | `◇` | `#7CE8FF` | Yes | 650 ms |
| 8 | `COMMAND_VALIDATION` | `◆` | `#557BFF` | Yes | 500 ms |
| 9 | `TASK_EXECUTION` | `▸` | `#00E5FF` | Yes | 700 ms |
| 10 | `SUCCESS` | `✓` | `#29D391` | No | 220 ms |
| 11 | `WARNING` | `!` | `#FFB547` | No | 260 ms |
| 12 | `ERROR` | `×` | `#FF5577` | No | 260 ms |
| 13 | `DISCONNECTED` | `○` | `#9AAAC3` | No | 0 ms |
| 14 | `RECONNECTING` | `↻` | `#FFB547` | Yes | 1200 ms |
| 15 | `SHUTDOWN` | `■` | `#557BFF` | Yes | 850 ms |

## 3. Reduced Motion & Low-Resource Support

- `TarmsVisualState.effectiveDurationMs(reducedMotion, intensity)` returns `0 ms` immediately when system reduced-motion OR `AnimationIntensity.REDUCED` is enabled.
- `AnimationIntensity.SUBTLE` scales durations to `60%`.
- In Telegram, status transitions edit one existing progress message (`editMessageText`) instead of flooding chat history. Animations never block `TelegramCommandPoller` or command dispatch.
