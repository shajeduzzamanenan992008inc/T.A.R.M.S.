# T.A.R.M.S. Phase 2 — Goal Planning Report

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Capabilities Added (Backward-Compatible v2)

Extended `app/src/main/java/com/tarms/app/intelligence/GoalPlanningEngine.kt` while keeping `plan(goalText): GoalPlan`, `GoalPlanStep`, `GoalStepPriority`, and `MAX_PLAN_STEPS` fully compatible:

- **Goal ID & Plan Versioning:** Every plan carries `goalId` and `planVersion` (bumped automatically on replanning).
- **Nested Multi-Dependencies & Cycle Detection:** `dependsOnStepIds` validated with 3-color DFS (`hasDependencyCycle`).
- **Duplicate Clause Detection:** Repeated clauses deduplicated and listed in `duplicateClauses`.
- **Conditional Planning:** Extracts conditional prefixes (`if ... then`, `jodi ...`).
- **Preconditions, Expected Outcomes & Retry Policy:** Explicit `preconditions`, `expectedOutcome`, and `GoalRetryPolicy(maxRetries, safeToRetry)` (zero auto-retry for high-impact steps).
- **Resource-Aware Warnings:** Notes internet/app expectations and Android manual-toggle Settings restrictions honestly.
- **Failure-Aware Replanning:** `replanAfterFailure(plan, failedStepId, reason)` preserves completed steps and isolates blocked dependents.
- **Checkpoints & Cancellation Propagation:** `GoalPlanCheckpoint` (`toCheckpoint`) and `updateStepStatus`/`cancelAllPending`.
- **Real Progress Estimation:** `computeProgress()` counts actual `COMPLETED`, `FAILED`, `CANCELLED`, and remaining steps.
- **Clarification Detection:** Detects underspecified requests (`isClarificationNeeded = true`) instead of fabricating actions.

## 2. Verification
- Covered by `EvolutionEnginesTest` (preserved) and `Phase2IntegrationTest` scenarios A, B, and C (**all PASS**).
