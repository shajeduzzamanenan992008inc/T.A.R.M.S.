# T.A.R.M.S. — Telegram Command Result Delivery Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Scope:** End-to-end Telegram command execution feedback & reply delivery pipeline  
**Live Bot API Verification:** `SKIPPED_BY_OWNER` (no live Bot Token requests, no live Telegram calls performed)

---

## 1. Confirmed Root Causes

Inspection of the existing command execution and Telegram polling pipeline uncovered four concrete defects causing executed commands (such as `open youtube`) to succeed locally while silently dropping or losing Telegram feedback:

1. **Silent exception & cancellation swallowing in `CommandPipeline.kt`**
   - Both reply-dispatch sites wrapped `responseSender(...)` in `runCatching { ... }` with no error reporting, hiding reply exceptions and swallowing `CancellationException`.
   - The `catch (e: Exception)` around `executor.execute(...)` also swallowed `CancellationException`.
2. **Fragile `executionHistory` lookup & dropped callback failures in `TelegramCommandPoller.kt`**
   - Incoming text and callback handlers ignored the execution record produced by `CommandPipeline.process(...)` and re-queried `commandPipeline.executionHistory.value.firstOrNull { it.commandId == commandId }`.
   - In `handleCallbackQuery`, if `latest == null` no reply was attempted, and if `sendRenderedMessage(...)` returned `false`, the reply was **never** added to the persistent `PendingTelegramReply` queue.
3. **Discarded Telegram API diagnostics & dropped `replyMarkup` on HTML fallback**
   - `sendRenderedMessage` / `sendTelegramReply` returned only a bare `Boolean`, discarding HTTP status codes, Telegram `error_code`, `description`, `errorBody`, and exceptions (including HTTP 200 responses with `ok: false`).
   - Plain-text fallback on HTTP 400 parse errors omitted `replyMarkup`.
4. **Silent permanent queue eviction in `flushPendingReplies`**
   - After `MAX_REPLY_ATTEMPTS = 5`, permanently failed pending replies were deleted without incrementing a failure counter, recording a diagnostic error, or emitting a delivery event.

> **Android Action Note:** `AndroidActionExecutor.kt` already returns honest `ExecutionOutcome` values (`SUCCESS` / `FAILED` / `UNSUPPORTED`). The silent-reply defect resided in the response propagation, Telegram delivery error handling, and queue retry layers above.

---

## 2. Files Changed & Added

| File | Change Summary |
|------|----------------|
| `app/src/main/java/com/tarms/app/command/CommandPipeline.kt` | Added optional `resultSender` and `onResponseError` parameters to `process(...)` (default `null` for full backwards compatibility); rethrew `CancellationException` before `catch (e: Exception)`; replaced silent `runCatching` reply blocks with shared `dispatchReply(...)` passing the exact `CommandExecutionRecord` directly and reporting redacted delivery exceptions. |
| `app/src/main/java/com/tarms/app/command/TelegramMessageTemplates.kt` | Upgraded `commandResult(...)` across `EXECUTIVE`, `CONCISE`, and `TECHNICAL` styles to emit explicit status headings (`SUCCESS`, `WAITING FOR PERMISSION`, `FAILED`, `UNSUPPORTED COMMAND`, `CANCELLED`), readable action name + action code, and clear status lines while preserving HTML escaping and plain-text fallback. Updated `systemStatus(...)` to display `Replies Delivered`, `Pending Replies`, `Reply Failures` (with permanent count), and HTML-escaped `Last Reply Error`. |
| `app/src/main/java/com/tarms/app/command/TelegramCommandPoller.kt` | Extended `PollerStatus` with reply counters and diagnostics; added `TelegramDeliveryStage`, `TelegramDeliveryEvent`, `TelegramDeliveryResult`, and bounded redacted `deliveryEvents: StateFlow<List<TelegramDeliveryEvent>>` (`MAX_DELIVERY_EVENTS = 50`); extended `PendingTelegramReply` with defaulted retry metadata (`lastError`, `commandStatus`, `actionName`, `nextRetryEpochMs`); added `enableProgressEdits` flag (default `false` for backward compatibility, enabling single progress message → edit flow); unified text and callback handlers on `resultSender` + `deliverRenderedReplyWithQueue(...)`; captured full HTTP/API errors via `sendRenderedMessageDetailed` / `sendTelegramReplyDetailed` + `interpretSendMessageResponse(...)`; preserved `replyMarkup` on plain-text fallback; added exponential backoff and honest permanent-failure tracking in `flushPendingReplies(...)`. |
| `app/src/test/java/com/tarms/app/command/TelegramCommandResultDeliveryTest.kt` | Added 13 comprehensive regression tests using `MockWebServer`, real `CommandPipeline`, real `TelegramCommandPoller`, and real `DataStore`. |

Zero existing files deleted, zero duplicate pollers or pipelines introduced, zero existing features disabled.

---

## 3. Before vs. After Behavior

| Scenario | Before | After |
|----------|--------|-------|
| `open youtube` succeeds | Reply looked up in `executionHistory`; silent failure if dispatch threw | Exact `CommandExecutionRecord` passed directly to `resultSender`; branded `SUCCESS` reply delivered to owner chat |
| App launch fails / permission missing / unsupported | Possible silent drop on error or unclear formatting | Honest `FAILED` (with reason), `WAITING FOR PERMISSION`, or `UNSUPPORTED COMMAND` reply sent |
| Telegram returns HTTP 200 `{ok: false}`, HTTP 400, HTTP 500, or network error | Bare `false`; error details discarded; callback replies not queued | Exact HTTP status, `error_code`, `description`, or redacted exception recorded; reply persisted to `PendingTelegramReply` queue for both text and callback commands |
| HTML parse error (`can't parse entities`) | Fallback plain text dropped `replyMarkup` | Safe plain-text fallback sent **with `replyMarkup` preserved** |
| Retry after failure / process restart | Immediate silent drop after 5 attempts | Backoff-scheduled retry without ever re-executing the Android action; persists across restarts; permanent failure tracked in `permanentReplyFailures`, `lastDeliveryStatus = "PERMANENT_FAILURE"`, and `deliveryEvents` |
| Duplicate update / concurrent commands in one poll | Relied on `executionHistory` lookup | Direct record propagation prevents reply swapping; deduplication prevents double execution |
| Progress lifecycle | Single reply only | Opt-in `enableProgressEdits` sends one progress message and edits it through final result (defaults to `false` to preserve single-reply caller contracts) |

---

## 4. Verification Results

- **Build (`compile_applet`):** `BUILD SUCCESSFUL`
- **Full Android Unit & Robolectric Suite (`./gradlew :app:testDebugUnitTest --no-daemon`):**
  - **Total:** `65` suites, `370` tests, `0` failures, `0` errors, `0` skipped
  - **Telegram Suites (`11` suites, `86` tests, all passing):**
    - `TelegramBrandingIntegrationTest`: 12/12
    - `TelegramCommandPollerTest`: 8/8
    - `TelegramCommandResultDeliveryTest` (new): 13/13
    - `TelegramSecurityHardeningTest`: 4/4
    - `TelegramUltraExperienceTest`: 7/7
    - `TelegramVoiceCommandReceiverTest`: 6/6
    - `TelegramConnectionRepositoryTest`: 11/11
    - `TelegramGatewayContractTest`: 3/3
    - `TelegramVerificationServiceTest`: 9/9
    - `TelegramValidationAndVaultTest`: 5/5
    - `TelegramConnectionRobolectricTest`: 8/8
- **New Regression Coverage (`TelegramCommandResultDeliveryTest` — 13/13):**
  1. `open youtube success sends branded SUCCESS reply to owner chat`
  2. `youtube launch failure sends FAILED reply with reason`
  3. `permission required command sends WAITING FOR PERMISSION reply`
  4. `unsupported command sends UNSUPPORTED COMMAND reply`
  5. `pipeline passes exact execution record to resultSender unchanged and rethrows CancellationException`
  6. `HTTP 200 with ok=false and HTTP 500 capture exact API error and enqueue without re-executing`
  7. `network exception during reply delivery queues safely and never re-executes action`
  8. `permanent reply failure after MAX_REPLY_ATTEMPTS is tracked honestly`
  9. `process restart preserves pending replies and flushes them without re-executing`
  10. `HTML parse failure falls back to plain text preserving replyMarkup`
  11. `multiple commands in one poll never swap replies and duplicate update never executes twice`
  12. `enableProgressEdits sends single progress message and edits to final result`
  13. `failed callback action reply is queued and flushed on next poll without re-executing`
- **Original Asset Integrity (SHA-256 unchanged):**
  - `assets/logo.png`: `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a`
  - `assets/tarms-welcome.png`: `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3`
  - `app/src/main/res/raw/tarms_bot_avatar.jpg`: `fe73c5946b3e4ccda55ab293cd112a600761fbc78731f83a93120c4b5087df33`
- **Secret Scan (modified & new files):** `SECRET_SCAN_CLEAN`

---

## 5. Remaining Limitations & Owner Actions

- **Live Telegram Bot API Test:** `SKIPPED_BY_OWNER` / `OWNER_ACTION_REQUIRED`. All HTTP, error, HTML fallback, retry, restart, and callback flows were verified deterministically against `MockWebServer`; final live confirmation should be executed on a physical Android device with the owner's configured bot by sending `open youtube` and checking Telegram status diagnostics (`Replies Delivered`, `Pending Replies`, `Reply Failures`, `Last Reply Error`).
