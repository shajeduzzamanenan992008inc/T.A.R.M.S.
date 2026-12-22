# T.A.R.M.S. — Final Project Baseline Audit

**Project:** T.A.R.M.S. (`com.tarms.app`, `versionName = "1.0.0"`, `versionCode = 1`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Repository:** `https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S.`

## 1. Repository Snapshot

| Item | Verified State |
|---|---|
| Git metadata (`.git`) | **ABSENT** (`GIT_ABSENT` in cloud container — history not fabricated) |
| Active Android Kotlin source files (`app/src/main/java`) | **187** files |
| Android test Kotlin files (`app/src/test/java`) | **61** files (60 baseline + `FinalConsolidationIntegrationTest.kt`) |
| Historical docs in `docs/ultra/` | **65** files (preserved untouched) |
| Backend runtime (`backend/src/`) | 13 JS modules + 3 SQL migrations + 6 test suites |
| Telegram Mini App (`mini-app/`) | `index.html`, `app.js`, `styles.css`, `verify.mjs`, 2 official PNG assets |
| Registered public release cert (`enanorg-s`) | SHA-256 `85:1A:2A:3B:FE:63:18:50:6E:5A:32:0F:5E:C6:30:7E:C0:58:0A:42:CC:1F:AB:86:CE:91:BF:E5:1B:1F:BD:A2` |

## 2. Prior Baseline vs. Final Audited Reality

| Metric | Prior Phase 2 Report | Final Consolidation Verified | Status |
|---|---|---|---|
| Android test suites | 60 | **61** | **VERIFIED** (`+1`) |
| Android tests passing | 318/318 | **338/338** | **VERIFIED** (`+20`) |
| Backend tests passing | 20/20 | **20/20** | **VERIFIED** |
| Debug lint | 0 Fatal / 0 Errors / 0 Hints / 44 Warnings | **0 Fatal / 0 Errors / 0 Hints / 44 Warnings** | **VERIFIED** |
| Mini App verifier | PASS (`assets=2`) | **PASS (`assets=2`)** | **VERIFIED** |
| Post-Phase-2 R8 unsigned APK & AAB | `NOT_RUN` | **VERIFIED** (APK `50M`, AAB `30M`) | **VERIFIED** |

## 3. Real Defects & Gaps Identified During Final Audit (All Fixed Safely)

1. **`CommandPipeline` / `CommandValidator` concurrent duplicate race:** `isDuplicate()` ran before async translation, while `markProcessed()` ran after — leaving a narrow window where two concurrent identical `commandId`/`telegramUpdateId` requests could both execute. **Fixed** with atomic `reserveInFlight` / `releaseInFlight` inside `try/finally`.
2. **`CommandValidator.authorizeSender` string comparison:** Used standard `!=` instead of constant-time comparison. **Fixed** with `MessageDigest.isEqual` (`constantTimeEquals`), matching `TelegramCommandPoller`.
3. **`TelegramCommandPoller` `/tasks` & `CB_TASKS` sync with `TaskMonitoringHub`:** Orchestrated Goal Plans & Automation Workflows weren't reflected in Telegram `/tasks`. **Fixed** via optional Hilt-injected `TaskMonitoringHub` + `appendTaskMonitorSummary(...)` while keeping legacy 7-arg & 8-arg test constructors untouched.
4. **`ConversationContextTracker` 3-token pronoun follow-ups:** `"turn it off"` / `"eta bondho koro"` returned `null` because toggle flip matching required `tokens.size <= 2`. **Fixed** cleanly for 3-token pronoun cues (`it`, `that`, `this`, `eta`, `oita`) without matching explicit target commands like `"turn off wifi"`.
5. **Outdated `README.md` counters:** Updated from stale `116 Android / 14 backend` badges to verified `338 Android / 20 backend` and documented the unified AI/orchestration architecture.
