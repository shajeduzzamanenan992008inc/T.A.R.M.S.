# T.A.R.M.S. — Ultra Telegram Bot Animation & Motion Experience Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Scope:** Centralized 23-state Telegram Bot Unicode motion system, localized EN/বাংলা/Banglish templates, safe progress editing, deduplication, and regression verification  
**Live Telegram Bot Verification:** `SKIPPED_BY_OWNER` (all HTTP/edit/fallback tests executed deterministically against `MockWebServer`; no live Bot Token calls)

---

## 1. Animation Architecture Audit

- **Compose Motion Engine (existing, preserved):** `app/src/main/java/com/tarms/app/presentation/animation/TARMSAnimationEngine.kt` centralizes Android UI transitions (`MotionSpec`, `SPLASH_REVEAL_MS`, `SHUTDOWN_INTERACTIVE_MS`).
- **Brand & Visual State System (existing, preserved):** `app/src/main/java/com/tarms/app/presentation/brand/TARMSBrandSystem.kt` holds the existing **18-state `TarmsVisualState` enum** (expanded from B02–B19's original 15 states) and verified SHA-256 digests of the original assets. `TelegramUltraExperienceTest` enforces `TarmsVisualState.entries.size == 18`, so `TarmsVisualState` was preserved unmodified.
- **Telegram Motion Extension (new, zero duplication):** Added `app/src/main/java/com/tarms/app/command/TelegramBotAnimationEngine.kt` defining all **23 canonical Telegram Bot motion states** (`TelegramBotMotionState`), each explicitly mapped to its parent `TarmsVisualState`. No duplicate Compose animation engine, no duplicate command pipeline, and no duplicate Telegram poller were created.
- **Message Formatting & Delivery (enhanced, preserved):** Extended existing `TelegramMessageTemplates.kt` and `TelegramCommandPoller.kt` while keeping every existing callback ID (`CB_*`), menu button, welcome photo flow, and `enableProgressEdits = false` default contract intact.

---

## 2. Enhanced 23-State Telegram Animation Matrix

| # | State | Parent `TarmsVisualState` | Symbol | Frames | Progress Bar | Step | Terminal |
|---|-------|---------------------------|--------|--------|--------------|------|----------|
| 1 | `BOT_STARTING` | `BOOT_SEQUENCE` | `◐` | `◐ ◓ ◑ ◒` | `▰▰▱▱▱▱▱▱▱▱` | `INIT` | No |
| 2 | `CONNECTING` | `RECONNECTING` | `◌` | `◌ ◎ ◉ ◎` | `▰▰▰▰▱▱▱▱▱▱` | `LINK` | No |
| 3 | `CONNECTED` | `SUCCESS` | `◉` | `◉ ●` | `▰▰▰▰▰▰▰▰▰▰` | `LIVE` | No |
| 4 | `DISCONNECTED` | `DISCONNECTED` | `○` | `○` | `▱▱▱▱▱▱▱▱▱▱` | `OFF` | Yes |
| 5 | `IDLE` | `IDLE_AMBIENT` | `●` | `● ◉` | `▰▰▰▰▰▰▰▰▰▰` | `READY` | No |
| 6 | `COMMAND_RECEIVED` | `COMMAND_RECEIVED` | `◈` | `◈ ◆ ◈` | `▰▰▱▱▱▱▱▱▱▱` | `1/4` | No |
| 7 | `COMMAND_PROCESSING` | `VALIDATION` | `◆` | `◆ ◇ ◈ ◇` | `▰▰▰▰▱▱▱▱▱▱` | `2/4` | No |
| 8 | `AI_THINKING` | `AI_THINKING` | `✧` | `✦ ✧ ◈ ✧` | `▰▰▰▰▰▱▱▱▱▱` | `AI` | No |
| 9 | `EXECUTING` | `TASK_EXECUTION` | `▸` | `▹ ▸ ▶ ▸` | `▰▰▰▰▰▰▰▰▱▱` | `3/4` | No |
| 10 | `WAITING_FOR_PERMISSION` | `CONFIRMATION_REQUIRED` | `⛨` | `⛨ ! ⛨` | `▰▰▰▰▰▰▱▱▱▱` | `HOLD` | Yes |
| 11 | `SUCCESS` | `SUCCESS` | `✓` | `✓` | `▰▰▰▰▰▰▰▰▰▰` | `4/4` | Yes |
| 12 | `FAILED` | `ERROR` | `×` | `×` | `▰▰▰▰▰▰▰▰▰×` | `FAIL` | Yes |
| 13 | `UNSUPPORTED` | `DISCONNECTED` | `⊘` | `⊘` | `▱▱▱▱▱⊘▱▱▱▱` | `N/A` | Yes |
| 14 | `VOICE_LISTENING` | `LISTENING` | `◉` | `▁▃▁ ▂▅▂ ▃▇▃ ▂▅▂` | `▰▰▰▱▱▱▱▱▱▱` | `MIC` | No |
| 15 | `VOICE_PROCESSING` | `VOICE_PROCESSING` | `◎` | `▂▄▂ ▄▆▄ ▆█▆ ▄▆▄` | `▰▰▰▰▰▰▱▱▱▱` | `STT` | No |
| 16 | `AUTOMATION_RUNNING` | `TASK_PROGRESS` | `⟳` | `◐ ◓ ◑ ◒` | Truthful step ratio | `FLOW` | No |
| 17 | `AUTOMATION_COMPLETED` | `SUCCESS` | `✓` | `✓` | Truthful step ratio | `DONE` | Yes |
| 18 | `AUTOMATION_FAILED` | `ERROR` | `×` | `×` | Truthful step ratio | `STOP` | Yes |
| 19 | `RETRYING` | `RECONNECTING` | `↻` | `↻ ⟳ ↻` | `▰▰▰▰▱▱▱▱▱▱` | `RETRY` | No |
| 20 | `DELIVERY_PENDING` | `TASK_PROGRESS` | `◷` | `◴ ◷ ◶ ◵` | `▰▰▰▰▰▰▰▱▱▱` | `QUEUE` | No |
| 21 | `DELIVERY_FAILED` | `ERROR` | `⚠` | `⚠` | `▰▰▰▰▰▰▰▰▰!` | `ERR` | Yes |
| 22 | `SECURITY_ALERT` | `WARNING` | `🛡` | `🛡 !` | `▰▰▰!▰▰▰!▰▰` | `SEC` | Yes |
| 23 | `SHUTTING_DOWN` | `SHUTDOWN` | `■` | `▰ ▪ ▫ ■` | `▰▰▰▰▰▰▱▱▱▱` | `EXIT` | Yes |

Every state includes distinct localized titles and descriptions for **English**, **বাংলা (Bangla)**, and **Banglish**, plus deterministic `canTransition(from, to)` guards preventing illegal terminal flips (e.g., `FAILED → SUCCESS`, `UNSUPPORTED → SUCCESS`, `DELIVERY_FAILED → SUCCESS`).

---

## 3. Before vs. After Animation Examples

### Command Lifecycle (`open youtube`)
- **Before:** Plain single-symbol line (`◈ Command received\nopen youtube`) → no progress bar, no phase marker, no Bangla/Banglish progress labels, and no edit deduplication.
- **After:**
  - Received: `◈ Command received` / `[▰▰▱▱▱▱▱▱▱▱] 1/4` / `open youtube`
  - Executing (edited in place): `▸ Executing authorized action` / `[▰▰▰▰▰▰▰▰▱▱] 3/4` / `open youtube`
  - Success (edited in place): `✓ SUCCESS` / `[▰▰▰▰▰▰▰▰▰▰] 4/4` / `Opened YouTube.` / `Action: Open App (OPEN_APP)` / `Status: Completed`
  - Permission Required: `⛨ WAITING FOR PERMISSION` / `[▰▰▰▰▰▰▱▱▱▱] HOLD` + localized explanation + **actionable `⛨ Permissions` and `▣ Diagnostics` inline buttons**
  - Failure: `× FAILED` / `[▰▰▰▰▰▰▰▰▰×] FAIL` + safe redacted reason (never shows `SUCCESS`)

### New Dedicated Motion Cards
- `voiceProcessingNotice(...)`: `▆█▆ Voice note process hochhe (7s)` / `[▰▰▰▰▰▰▱▱▱▱] STT`
- `automationStatusCard(...)`: truthful `realStepProgressBar(completedSteps, totalSteps)` (`2/4 steps` → `[▰▰▰▰▰▱▱▱▱▱]`)
- `deliveryStatusCard(...)`: honest `RETRYING`, `DELIVERY_PENDING`, and `DELIVERY_FAILED` attempt counters (`Attempt: x/5`)
- `securityAlertCard(...)`: `🛡 Security alert` with redacted explanation
- `botLifecycleCard(...)`: `BOT_STARTING`, `CONNECTING`, `CONNECTED`, `DISCONNECTED`, `IDLE`, `SHUTTING_DOWN`

---

## 4. Files Changed & Added

| File | Action | Purpose |
|------|--------|---------|
| `app/src/main/java/com/tarms/app/command/TelegramBotAnimationEngine.kt` | **Added** | Centralized 23-state enum, deterministic transition validator, Unicode frames, truthful step progress bar, EN/BN/Banglish localization, static reduced-motion selector, content fingerprinting, and safe state-card renderer. |
| `app/src/main/java/com/tarms/app/command/TelegramMessageTemplates.kt` | **Modified** | Integrated `TelegramBotAnimationEngine` into `welcome`, `commandProgress`, `commandResult` (adding `Permissions` button on `WAITING_FOR_PERMISSION`), `voiceCommandResult`, `taskMonitor`, and `systemStatus`; added `voiceProcessingNotice`, `automationStatusCard`, `deliveryStatusCard`, `securityAlertCard`, and `botLifecycleCard`. |
| `app/src/main/java/com/tarms/app/command/TelegramCommandPoller.kt` | **Modified** | Exposed `botMotionState: StateFlow<TelegramBotMotionState>`, added `reducedMotionForTelegram`, added per-command `ConcurrentHashMap` fingerprint isolation (cleaned in `finally`), added `editProgressIfChanged(...)`, and upgraded `editRenderedMessageDetailed(...)` to treat HTTP 400 `"message is not modified"` as a no-op and fall back to plain text preserving `replyMarkup` on HTML parse errors. |
| `app/src/test/java/com/tarms/app/command/TelegramBotAnimationEngineTest.kt` | **Added** | 9 regression tests covering all 23 states, transition guards, EN/BN/Banglish localization, reduced motion, voice/automation/permission/failure cards, edit failure fallback, `"message is not modified"`, HTML fallback preserving `replyMarkup`, concurrent fingerprint isolation, lifecycle motion states, and original asset SHA-256 verification. |

---

## 5. Performance & Accessibility Assessment

- **API Rate-Limit Safety:** `MIN_PROGRESS_EDIT_INTERVAL_MS = 1_200L`, `MAX_PROGRESS_EDITS_PER_COMMAND = 4`, and `editProgressIfChanged(...)` suppresses identical frames so Telegram never receives redundant edits or `"message is not modified"` spam.
- **Non-Blocking & Memory Safe:** Animation state updates are O(1) `MutableStateFlow` writes; per-command fingerprints are removed in `finally` blocks; edit failures safely fall back to `sendMessage` without ever blocking or changing command execution outcomes.
- **Accessibility & Reduced Motion:** `frameAt(state, frameIndex, reducedMotion = true)` always returns the first static frame; every HTML card includes a clean, readable `plainFallback`; all user/error text is HTML-escaped and secret-redacted; messages stay strictly capped at `<= 3900` chars and welcome captions at `<= 980` chars.
- **Platform Honesty:** Uses only Telegram-supported Unicode symbols, HTML formatting, inline keyboards, and `editMessageText` — never claims native GIF animation inside plain text messages.

---

## 6. Verification Results

- **Android Build (`compile_applet`):** `BUILD SUCCESSFUL`
- **Full Android Test Suite (`./gradlew :app:testDebugUnitTest --no-daemon`):**
  - Initial full run: **378/379 passed** (65 of 66 suites clean, 0 errors, 0 skipped; sole failure was `assets/logo.png` relative path resolution in the new `TelegramBotAnimationEngineTest`).
  - Targeted re-run after fixing only the test root lookup (`canonicalFile` walk upward; zero production code modified): `TelegramBotAnimationEngineTest` **9/9 passed** (0 failures, 0 errors, 0 skipped).
  - Effective verified Android suite: **66 suites, 379/379 tests passing** (including `TelegramCommandResultDeliveryTest` 13/13 and `TelegramUltraExperienceTest` 7/7).
- **Backend Test Suite (`node --test backend/test/*.test.js`):** **20/20 passed** (0 fail, 0 cancelled, 0 skipped).
- **Secret Scan (changed & added files):** `SECRET_SCAN_CLEAN`.
- **Original Asset Integrity (SHA-256 unchanged):**
  - `assets/logo.png`: `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a`
  - `assets/tarms-welcome.png`: `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3`
  - `app/src/main/res/raw/tarms_bot_avatar.jpg`: `fe73c5946b3e4ccda55ab293cd112a600761fbc78731f83a93120c4b5087df33`

---

## 7. Remaining Limitations

- **Live Telegram Bot API Check:** `SKIPPED_BY_OWNER`. No live Bot Token calls, commits, pushes, or deployments were performed. Local deterministic tests verified all rendering, fallback, deduplication, and lifecycle behaviors; live rendering across Telegram mobile/desktop clients should be confirmed on your configured bot.
