# T.A.R.M.S. — Master Automation Engine Report

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Engine Overview

Added `app/src/main/java/com/tarms/app/command/AutomationWorkflowEngine.kt` as a safe, backward-compatible sequential automation layer built strictly on top of the existing single `CommandPipeline`.

### Key Capabilities
- **Sequential Multi-Step Execution:** Runs ordered `AutomationStep` entries with a `Mutex` preventing overlapping runs.
- **Built-In Templates:**
  1. `focus_mode` — Enables Do Not Disturb, sets volume to 15%, verifies device modes.
  2. `battery_saver_routine` — Checks battery, sets brightness to 25%, turns off flashlight, requests Battery Saver.
  3. `evening_quiet_mode` — Dims brightness to 15%, switches to vibrate mode, pauses for confirmation before `lock phone`.
- **Owner Authorization:** Every step is dispatched as an `IncomingTelegramCommand` into `CommandPipeline.process(...)` using `authorizedChatId`.
- **Confirmation Pauses:** Sensitive steps (`requiresConfirmation = true`) halt execution in `AutomationRunState.AWAITING_CONFIRMATION` until the owner explicitly supplies the step ID in `confirmedStepIds`.
- **Retry Policy:** Bounded retries (`0..2` retries per step), skipping retries on non-retryable outcomes (`UNSUPPORTED`, `CANCELLED`, `WAITING_FOR_PERMISSION`).
- **Duplicate Protection:** Optional `runId` idempotency guard (`MAX_TRACKED_RUN_KEYS = 64`).
- **Cancellation & Enable/Disable Controls:** `requestCancel()` stops remaining steps cleanly; `setWorkflowEnabled(id, Boolean)` blocks execution when disabled.
- **Progress & Logs:** Exposes `StateFlow<List<AutomationWorkflow>>` and `StateFlow<AutomationExecutionProgress>` with per-step `AutomationStepLog` records.

## 2. Verification & Current Scope

- Tested via `EvolutionEnginesTest.automationWorkflowEngine_runsTemplateAndPausesOnConfirmationStep` (`IMPLEMENTED_AND_TESTED`).
- Background AlarmManager/WorkManager cron scheduling for workflows is `NOT_IMPLEMENTED` in this evolution pass (manual/triggered execution is implemented and tested).
- Live physical device execution of templates: `SKIPPED_BY_OWNER`.
