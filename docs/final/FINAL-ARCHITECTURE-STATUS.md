# T.A.R.M.S. — Final Architecture Status

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## Authoritative Unified Pipeline (Zero Competing Executors)

```text
INPUT CHANNELS
  Manual Text • Voice Transcript (SpeechRecognizer) • Telegram Messages/Voice/Callbacks • App UI Controls
        ↓
AUTHORIZATION & REPLAY GATE (`TelegramCommandPoller` + `CommandValidator`)
  Private chat check • Constant-time owner Chat ID & sender ID • Secret-pattern block • Atomic in-flight reservation
        ↓
UNIFIED COMMAND PIPELINE (`CommandPipeline`)
  Hybrid LID (EN/BN/Banglish) → Offline Translator → Session-Isolated Context Follow-Up → Optional HTTPS Cloud Fallback
        ↓
INTELLIGENCE ORCHESTRATION (`UnifiedAiOrchestrator`)
  Intent validation • GoalPlanningEngine (v2 DAG/cycles/dedup/replan) • Confirmation gates • Cancellation
        ↓
EXECUTION MANAGEMENT
  AutomationWorkflowEngine (v2, 5 templates, pause/resume checkpoints) → Single AndroidActionExecutor & System Services
        ↓
VERIFICATION & RECOVERY
  Honest outcome validation → FailureRecoveryEngine (10 categories, high-impact no-retry) → TaskMonitoringHub
        ↓
SYNCHRONIZED USER FEEDBACK
  Android Compose UI (`UnifiedOrchestrationSection`) • Telegram (`/tasks`, edit-in-place menus, replies) • TTS Voice • History
```

## Architectural Guarantees

- **Single Command Pipeline:** `VERIFIED` — no duplicate pipeline or competing Android executor exists.
- **Backward Compatibility:** `VERIFIED` — legacy constructors on `CommandPipeline` and `TelegramCommandPoller` remain intact for existing callers and tests.
- **Fail-Closed Defaults:** `VERIFIED` — `CloudIntelligenceConfig` and `TelegramVoiceTranscriberConfig` default to `enabled = false`.
- **Concurrency Safety:** `VERIFIED` — `pollMutex` in `TelegramCommandPoller`, `runMutex` in `UnifiedAiOrchestrator`, duplicate `runId` guards in `AutomationWorkflowEngine`, and atomic `reserveInFlight` / `releaseInFlight` in `CommandPipeline`.
