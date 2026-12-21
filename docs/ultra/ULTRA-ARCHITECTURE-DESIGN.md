# T.A.R.M.S. ULTRA — Architecture Design

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Date:** 2026-12-21  

## 1. Current Verified Dual-Path Architecture (To Consolidate Incrementally)

```text
Remote Path (Telegram — Bot Token + Chat ID only):
  TelegramCommandPoller
    → CommandPipeline (Owner Auth FIRST → HybridLanguageIdentifier → CommandTranslator)
    → DefaultAndroidActionExecutor
    → com.tarms.app.control.TarmsAccessibilityService (Manifest-registered, canRetrieveWindowContent=false)

In-App Path (Command Intelligence Console):
  CommandIntelligenceScreen
    → AndroidActionDispatcher (OnDeviceAiCommandTranslator + HybridLexicalSemanticScorer)
    → control/controllers/* (SystemSettings, AppManagement, Accessibility, ScreenSession, File, Diagnostics)
    → TarmsAccessibilityBridge ──[FIXED PHASE 01]──► com.tarms.app.control.TarmsAccessibilityService
```

## 2. Target Hybrid ULTRA Architecture (Preserving Existing Core)

```text
USER INPUT (Voice • Text • Telegram • User-Selected Media)
        │
        ▼
SECURITY & OWNER AUTH GATE (strictly BEFORE LID / AI / Cloud)
        │
        ▼
HYBRID INTELLIGENCE CORE (Offline-first: Script + ML Kit + Banglish Char N-gram LR + Lexical Scorer;
                          Optional Online Cloud Provider disabled by default)
        │
        ▼
STRUCTURED COMMAND & TASK PLANNER (Typed Intent, Target, Operation, Risk, Permissions, Verification)
        │
        ▼
ACTION GOVERNANCE (CommandValidator • Permission Readiness • Confirmation • Emergency Stop)
        │
        ▼
NATIVE ANDROID EXECUTION ENGINE (Single manifest-registered AccessibilityService + System APIs + WebRTC)
        │
        ▼
VERIFIED RESULT • RECOVERY • AUDIT • REDACTED RESPONSE
```

## 3. Core Non-Negotiable Constraints

- AI translates commands only; Android app validates and executes.
- Zero SMS/OTP/PIN/password/private-file collection.
- `canRetrieveWindowContent="false"` enforced permanently in `tarms_accessibility_service.xml`.
- Telegram direct setup requires only Bot Token + Chat ID.
- Cloud AI remains optional and disabled by default (`AppModule.provideCloudIntelligenceConfig`).
