# T.A.R.M.S. Phase 2 — Security Report

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Authorization & Command Gate Architecture

T.A.R.M.S. preserves and enforces an owner-first authorization architecture across all command sources:

- **Single Authoritative Pipeline:** `UnifiedAiOrchestrator` and `AutomationWorkflowEngine` execute every device action exclusively through `CommandPipeline` (no bypass or competing executor).
- **Telegram Private-Chat Hardening (preserved from Phase 1):**
  - Constant-time `chat.id` validation, strict `chat.type == "private"` check, and `from.id` sender verification in `TelegramCommandPoller` and `TelegramCommandCoordinator` (`isAuthorizedDirectSender`).
  - Serialized polling via `pollMutex` to prevent duplicate update dispatch.
  - Voice, audio, caption, and callback actions gated behind identical authorization checks.
  - Preserved `UNAUTHORIZED` and `CANCELLED` audit logging contracts for plain-text commands.
- **Prohibited Action Enforcement:** Disallowed or policy-blocked actions (e.g., reading SMS) are blocked before execution. Verified by `Phase2IntegrationTest.scenarioI_unauthorizedGoalsAndWorkflowsDoNotExecuteDeviceActions` (**PASS**, 0 device actions executed).
- **Concurrency & Duplicate Prevention:** `UnifiedAiOrchestrator` serializes runs with `runMutex`, and `AutomationWorkflowEngine` deduplicates concurrent `runId` invocations. Verified by `Phase2IntegrationTest.scenarioJ_concurrentDuplicateWorkflowRunIdsExecuteOnce` (**PASS**).
- **Confirmation Gates:** High-impact steps (e.g., `lock-device` in `evening_quiet_mode`) pause in `AWAITING_CONFIRMATION` until explicitly confirmed, and `FailureRecoveryEngine` blocks blind auto-retries for `LOCK_DEVICE`, `MAKE_PHONE_CALL`, `END_PHONE_CALL`, `REQUEST_UNINSTALL_APP`, `DISCONNECT`, and `SOCIAL_PLATFORM_ACTION`.

## 2. Context Memory & Recovery Privacy

- `ConversationContextTracker` isolates memory strictly by `sessionId` (`MAX_SESSIONS = 8`, `MAX_HISTORY_ENTRIES = 10`). Context from one session never leaks into or triggers conflict alerts in another (`Phase2IntegrationTest` scenario E, **PASS**).
- Zero storage of passwords, PINs, Bot Tokens, API keys, SMS contents, contacts, or raw conversation transcripts in context memory or recovery history.
- Corrupt JSON passed to `restoreSnapshotJson(...)` fails closed and clears memory cleanly without crashing.
- Disabling memory immediately wipes all in-memory sessions.

## 3. Secret Scan & Static Analysis

- **Secret Scan (`grep` across source & config):** `SECRET_SCAN_CLEAN` — no hardcoded Bot Tokens, API keys, Chat IDs, or private keystores in committed source files.
- **Android Lint (`./gradlew :app:lintDebug --no-daemon`):** `0` Fatal, `0` Errors, `0` Hints, `44` benign/style/version warnings (zero new warnings introduced in Phase 2).
- **Accessibility Disclosure (preserved from Release Prep):** Prominent in-app disclosure `AlertDialog` remains active in `PermissionsPrivacyScreen.kt` before directing users to system Accessibility Settings.

## 4. Owner-Skipped & Deferred Security Verifications

The following checks remain explicitly **`SKIPPED_BY_OWNER`** / **`NOT_RUN`** and are **not** falsely claimed as verified:

- Production APK signing and release keystore verification (`SKIPPED_BY_OWNER` — public SHA-256/SHA-1 fingerprints for `enanorg-s` are recorded in `PUBLIC-RELEASE-PLAY-AND-GITHUB-CHECKLIST.md`; private keystore & signing passwords remain strictly external and local artifacts remain unsigned).
- Live Telegram Bot API authentication/rate-limit verification against production Bot Token (`SKIPPED_BY_OWNER`).
- BotFather privacy/group/menu settings verification (`SKIPPED_BY_OWNER`).
- Public HTTPS Mini App hosting and TLS header verification (`SKIPPED_BY_OWNER`).
- Physical Android device QA (`SKIPPED_BY_OWNER`).
- Git history & commit integrity check (`.git` directory is absent in this cloud workspace; `SKIPPED_BY_OWNER`).
- Remote Accessibility gesture restriction / ConsentPolicy restriction (`SKIPPED_BY_OWNER` — Tap, Swipe, Long Press, and Scroll remain intentionally enabled as required).
