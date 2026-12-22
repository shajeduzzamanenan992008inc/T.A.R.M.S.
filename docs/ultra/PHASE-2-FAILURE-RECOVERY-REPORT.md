# T.A.R.M.S. Phase 2 — Failure Recovery Report

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan  
**Primary Source:** `app/src/main/java/com/tarms/app/command/FailureRecoveryEngine.kt`

## 1. Overview

`FailureRecoveryEngine` provides structured failure classification, safe retry authorization, actionable user guidance, and a bounded audit trail (`MAX_RECOVERY_HISTORY = 50`). It is injected into both `UnifiedAiOrchestrator` and `AutomationWorkflowEngine`, and surfaced in the Failure Recovery Panel of `UnifiedOrchestrationSection.kt` on `CommandIntelligenceScreen`.

## 2. Explicit Failure Categories (10/10 Implemented)

| Category | Label | Auto-Retry Policy | Max Retries | User Assistance |
|---|---|---|---|---|
| `PERMISSION_DENIED` | Permission Denied | Blocked (`false`) | `0` | Required |
| `NETWORK_UNAVAILABLE` | Network Unavailable | Allowed unless high-impact | `2` | Only if high-impact |
| `TELEGRAM_API_ERROR` | Telegram API Error | Allowed unless high-impact | `2` | Only if high-impact |
| `ANDROID_ACTION_FAILURE` | Android Action Failure | Allowed unless high-impact | `1` | Only if high-impact |
| `INVALID_COMMAND` | Invalid Command | Blocked (`false`) | `0` | Required |
| `TIMEOUT` | Timeout | Allowed unless high-impact | `2` | Only if high-impact |
| `DEPENDENCY_FAILURE` | Dependency Failure | Blocked (`false`) | `0` | Required |
| `STALE_CONTEXT` | Stale Context | Blocked (`false`) | `0` | Required |
| `STORAGE_FAILURE` | Storage Failure | Blocked (`false`) | `0` | Required |
| `UNSUPPORTED_CAPABILITY` | Unsupported Capability | Blocked (`false`) | `0` | Required |

## 3. High-Impact Action Safeguards

Blind automatic retries are **strictly blocked** (`safeToAutoRetry = false`, `maxRecommendedRetries = 0`, `requiresUserAssistance = true`) for:

- `LOCK_DEVICE`
- `MAKE_PHONE_CALL`
- `END_PHONE_CALL`
- `REQUEST_UNINSTALL_APP`
- `DISCONNECT`
- `SOCIAL_PLATFORM_ACTION`

This prevents accidental duplicate phone calls, repeated lock requests, unintended uninstall prompts, or repeated social interactions.

## 4. Orchestration & Workflow Integration

- **`UnifiedAiOrchestrator`:** On goal rejection or step failure, classifies the error via `failureRecoveryEngine.classify(...)`, logs a `RecoveryRecord`, replans remaining dependent steps via `goalPlanningEngine.replanAfterFailure(...)`, updates `TaskMonitoringHub` with `failureExplanation` and `recoverySuggestion`, and returns an honest failure summary and voice announcement.
- **`AutomationWorkflowEngine`:** Classifies step failures and records recovery entries alongside workflow run history and `TaskMonitoringHub` updates.
- **Privacy & Bounds:** History is strictly in-memory, capped at `MAX_RECOVERY_HISTORY = 50` (newest-first), never stores secrets, tokens, PINs, or credentials, and supports explicit owner clearing (`clearRecoveryHistory()`).

## 5. Verification

- Verified by `Phase2IntegrationTest.scenarioG_failureRecoveryClassifiesFailuresAndBlocksBlindHighImpactRetry` (**PASS**):
  - `PERMISSION_DENIED` → `safeToAutoRetry == false`.
  - `NETWORK_UNAVAILABLE` → `safeToAutoRetry == true`.
  - `LOCK_DEVICE` failure → `safeToAutoRetry == false` and `requiresUserAssistance == true`.
- Full test suite: `SUITES=60 TESTS=318 FAILURES=0 ERRORS=0 SKIPPED=0`.
