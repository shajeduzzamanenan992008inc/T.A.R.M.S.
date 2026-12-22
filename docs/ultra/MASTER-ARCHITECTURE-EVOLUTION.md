# T.A.R.M.S. — Master Architecture Evolution

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan  
**Policy:** Zero Feature Removal • Backward-Compatible Extension

## 1. Authoritative Single-Pipeline Architecture

All new capabilities integrate strictly into the existing single command architecture without introducing duplicate Telegram integrations or alternate executors:

```
Telegram Bot API (Bot Token + Owner Chat ID, direct HTTPS)
  └─ TelegramCommandPoller (Mutex-serialized, strict private chat + from.id check)
       ├─ Voice / Audio Note → TelegramVoiceCommandReceiver (disabled-by-default STT adapter)
       ├─ Slash UI Navigation → TelegramMessageTemplates (branded inline keyboards)
       └─ Natural Language Command → CommandPipeline (single authoritative executor)
            ├─ CommandValidator (owner auth, replay protection, fail-closed schema validation)
            ├─ HybridLanguageIdentifier (EN / BN / Banglish / AUTO)
            ├─ LocalNaturalLanguageCommandTranslator (+ universal search, URLs, media, social)
            ├─ ConversationContextTracker (bounded TTL history, memory enable/disable toggle)
            ├─ Optional CloudCommandIntelligenceProvider (disabled by default)
            └─ AndroidActionExecutor (official Android APIs + honest Settings/assisted handoff)

Additive Evolution Engines (reusing the same pipeline):
  ├─ GoalPlanningEngine (deterministic multi-step decomposition → CommandTranslator + CommandValidator)
  └─ AutomationWorkflowEngine (sequential workflows & templates → CommandPipeline)
```

## 2. Backward-Compatible Extensions Applied

| Component | Change Type | Preservation Guarantee | Status |
|---|---|---|---|
| `TelegramCommandPoller.kt` | Additive hardening | `pollMutex` + `isAuthorizedMessageSender`; all existing constructors, callbacks, and voice paths preserved | `IMPLEMENTED_AND_TESTED` |
| `TelegramCommandCoordinator.kt` | Additive hardening | `isAuthorizedDirectSender` enforces private chat + matching `from.id` (keeps synthetic private fixtures with `from == null`) | `IMPLEMENTED_AND_TESTED` |
| `CommandIntelligenceViewModel.kt` | Routing fix | Defers manual refresh to `TelegramCommandPoller.pollOnce()` when active to avoid competing `getUpdates` loops | `IMPLEMENTED_AND_TESTED` |
| `GoalPlanningEngine.kt` | New module | Reuses `CommandTranslator` & `CommandValidator`; zero changes to existing callers | `IMPLEMENTED_AND_TESTED` |
| `AutomationWorkflowEngine.kt` | New module | Routes every step through `CommandPipeline`; zero bypasses | `IMPLEMENTED_AND_TESTED` |
| `ConversationContextTracker.kt` | Additive extension | Preserves all existing methods while adding bounded TTL history (max 10) & `setMemoryEnabled` | `IMPLEMENTED_AND_TESTED` |

## 3. Existing Systems Preserved Unchanged

- All 21 Compose screens including the B21 OMEGA cosmic visual system and legacy color compatibility (`EXISTING_AND_PRESERVED`).
- Official assets, adaptive launcher icon, and `res/raw/tarms_telegram_welcome.jpg` (`EXISTING_AND_PRESERVED`).
- Backend Node.js modules (13 files, 3 SQL migrations) and static Telegram Mini App (`mini-app/`) (`EXISTING_AND_PRESERVED`).
- All pre-existing `docs/ultra/` reports (B00–B23) (`EXISTING_AND_PRESERVED`).
- Policy/Accessibility posture: `TarmsAccessibilityService` retains `canRetrieveWindowContent = false` and remote gesture support remains enabled (`SKIPPED_BY_OWNER` for policy/gesture change).

## 4. Explicit `SKIPPED_BY_OWNER` Boundaries

1. Production APK signing and keystore (`SKIPPED_BY_OWNER`)
2. Live Telegram API verification (`SKIPPED_BY_OWNER`)
3. BotFather configuration (`SKIPPED_BY_OWNER`)
4. Public HTTPS Mini App hosting/deployment (`SKIPPED_BY_OWNER`)
5. Physical Android QA (`SKIPPED_BY_OWNER`)
6. Git integrity/history verification — `.git` absent in container (`SKIPPED_BY_OWNER`)
7. ConsentPolicy / Accessibility gesture restriction (`SKIPPED_BY_OWNER` — keep gestures enabled)
