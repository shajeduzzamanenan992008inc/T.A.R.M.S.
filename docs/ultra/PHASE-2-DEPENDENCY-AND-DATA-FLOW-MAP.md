# T.A.R.M.S. Phase 2 — Dependency and Data Flow Map

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Unified Authoritative Execution Architecture

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                           INPUT CHANNELS (All Preserved)                   │
│  [Manual Console]   [Telegram Bot + Voice Notes]   [On-Device Voice STT]   │
└────────────┬───────────────────────┬────────────────────────┬──────────────┘
             │                       │                        │
             ▼                       ▼                        ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                       UnifiedAiOrchestrator (Phase 2)                      │
│  • Single entry for compound goals & multi-step orchestration              │
│  • Context-aware resolution via ConversationContextTracker (session-scoped)│
│  • Detects multi-step goals → GoalPlanningEngine (DAG, cycle/dup checks)   │
│  • Detects single commands → CommandPipeline directly                      │
│  • Enforces owner auth, confirmation pauses, cancellation, real summaries  │
└──────────────┬───────────────────────────────────────┬─────────────────────┘
               │                                       │
               ▼                                       ▼
┌──────────────────────────────┐        ┌────────────────────────────────────┐
│  GoalPlanningEngine (v2)     │        │  AutomationWorkflowEngine (v2)     │
│  • Goal ID & Plan Version    │───────▶│  • 5 templates (3 preserved + 2)   │
│  • Nested task dependencies  │        │  • Conditional branching           │
│  • Cycle & duplicate checks  │        │  • Pause / Resume / Cancel         │
│  • Failure-aware replanning  │        │  • Checkpoints & restart recovery  │
│  • Real progress estimation  │        │  • Timeout & bounded retry guard   │
└──────────────┬───────────────┘        └──────────────────┬─────────────────┘
               │                                           │
               └──────────────────────┬────────────────────┘
                                      ▼
┌────────────────────────────────────────────────────────────────────────────┐
│               CommandPipeline (Single Authoritative Executor)              │
│  • Owner auth & replay protection (CommandValidator)                       │
│  • Multilingual LID + LocalNaturalLanguageCommandTranslator                │
│  • Optional CloudCommandIntelligenceProvider (disabled by default)         │
│  • AndroidActionExecutor (official Android APIs + honest Settings handoff) │
└──────────────┬───────────────────────────────────────┬─────────────────────┘
               │                                       │
               ▼                                       ▼
┌──────────────────────────────┐        ┌────────────────────────────────────┐
│  TaskMonitoringHub (Phase 2) │        │  FailureRecoveryEngine (Phase 2)   │
│  • Live task counts (real)   │        │  • 10 failure categories           │
│  • Execution timeline        │        │  • Safe retry vs human-in-the-loop │
│  • Actual durations          │        │  • Recovery history (bounded)      │
│  • Voice/Telegram summaries  │        │  • Zero blind high-impact retries  │
└──────────────┬───────────────┘        └──────────────────┬─────────────────┘
               │                                           │
               └──────────────────────┬────────────────────┘
                                      ▼
┌────────────────────────────────────────────────────────────────────────────┐
│          CommandIntelligenceScreen — Unified Orchestration Panel           │
│  • Goal Planner UI • Workflows (5) • Task Monitor • Memory • Recovery      │
│  • Real StateFlow data • B21 OMEGA cosmic visual system • 48dp targets     │
└────────────────────────────────────────────────────────────────────────────┘
```

## 2. Security & Privacy Boundaries

1. **Zero Secret Leakage into Context Memory:** `ConversationContextTracker` stores only structured `CommandAction` enums/primitives with bounded TTL and session isolation — never tokens, PINs, passwords, SMS, or contacts.
2. **Owner-First Gate:** Every Telegram message/voice/callback and every orchestrated goal/workflow step passes strict `authorizedChatId` verification before execution.
3. **No Competing Executors:** `UnifiedAiOrchestrator`, `GoalPlanningEngine`, and `AutomationWorkflowEngine` execute device actions strictly through the existing `CommandPipeline` → `AndroidActionExecutor`.
4. **Honest Progress & States:** Task progress reflects completed / total real steps; never fabricated timers or simulated percentages.
