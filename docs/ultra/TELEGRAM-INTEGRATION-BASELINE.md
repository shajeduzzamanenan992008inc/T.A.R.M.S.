# T.A.R.M.S. — Telegram Integration Baseline (Phase B00)

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Baseline Date:** 2026-12-21

---

## 1. Repository & Toolchain Baseline

- **Git Metadata:** `.git` directory is **not present** in this workspace container (`fatal: not a git repository`). No commit hash or branch diff can be invented.
- **Android Build:** Gradle `9.3.1`, AGP `9.0.1`, Kotlin `2.4.21`, KSP `2.3.14`, Hilt `2.60.1`, `compileSdk=36`, `targetSdk=35`, `minSdk=26`.
- **Backend:** Node.js gateway in `backend/src/telegramGateway.js` (REST/webhook/polling, optional remote session management).
- **Mini App Baseline:** **No Telegram Mini App / frontend directory exists** in the repository at baseline.
- **Last Verified Test Baseline (prior turn):** `compile_applet` succeeded; 12 targeted unit & Robolectric suites passed (`BUILD SUCCESSFUL in 1m 53s`), including `PhoneCallCommandTest`, `CommandTranslatorAndPipelineTest`, `MasterCommandEngineTest`, `MasterCommandExecutorRobolectricTest`, `PermissionAndExecutorRobolectricTest`, `Phase2RuntimeRepairRobolectricTest`, `ActionControllersAndDispatcherRobolectricTest`, `AiCommandTranslatorTest`, `PrivacyIsolationTest`, `CommandIntelligenceRobolectricTest`, `VoiceMultilingualPipelineRobolectricTest`, and `TemporalEnginesAndPipelineRobolectricTest`.

## 2. Existing Architecture Preserved

### Direct Android Telegram Control Path (Primary Two-Field Setup)
```
Telegram getUpdates (HTTPS)
  → TelegramCommandPoller (Keystore creds: Bot Token + Chat ID)
  → CommandPipeline
      → 1. Owner Chat ID Authorization & Replay Check (strictly BEFORE AI/LID)
      → 2. HybridLanguageIdentifier (Bangla / Banglish / English)
      → 3. LocalNaturalLanguageCommandTranslator (+ ConversationContextTracker)
      → 4. Optional Cloud Fallback (disabled by default)
      → 5. CommandValidator (fail-closed, blocks prohibited & USSD)
      → 6. AndroidActionExecutor (native Android APIs / Accessibility / Telecom)
      → 7. ExecutionOutcome + Audit History
  → Separate Telegram Response Channel (sendMessage, pending-reply retry queue)
```

### Secondary In-App AI & Voice Path
```
CommandIntelligenceScreen / VoiceIntelligenceController
  → AndroidActionDispatcher
  → AndroidActionRegistry + CommandValidator
  → Native Controllers (SystemSettings, AppManagement, Accessibility, ScreenSession, FileManagement, Diagnostics, Temporal, PhoneCall)
```

### Optional Backend Gateway (`backend/src/telegramGateway.js`)
- Supports webhook secret validation, signed callback nonces, fleet/device commands, alerts, security overview, signed reports, and two-step uninstall confirmation.

## 3. Baseline Constraints & Non-Negotiables

- Connection setup remains **strictly two inputs**: Bot Token + Chat ID (no proxy server, no pairing gate required for direct control).
- No secrets, bot tokens, or unredacted Chat IDs may appear in logs, exceptions, UI, docs, or Telegram messages.
- No parallel command executor; all UI buttons, callback queries, and voice transcripts must route through the existing `CommandPipeline` / `AndroidActionExecutor` / `AndroidActionDispatcher`.
- Hardware calling, physical camera/mic, live Telegram API network calls, and Mini App public hosting are **NOT VERIFIED** without real device/network credentials.
