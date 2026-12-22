# T.A.R.M.S. — Unlimited 24/7 Telegram Support & Continuous Availability Certification

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Repository:** `https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S..git`  
**Scope:** Continuous 24/7 Telegram operation without app-defined daily limits, session expiries, or unnecessary shutdowns — while strictly preserving Telegram API compliance, Android security/background policies, and resource protections.

---

## 1. Existing Time Restrictions Found

A repository-wide audit across `app/src/main` and `backend/src` found **zero artificial daily operating-hour windows, daily command caps, Telegram bot session expirations, inactivity shutdown timers, or maximum connection runtime limits** in either the Android `TelegramCommandPoller` or the backend `TelegramPoller`.

All existing timeouts and TTLs found in the codebase belong to legitimate security, Telegram API, remote-support session, hardware capture, or resource-protection boundaries (cataloged in Section 3 below).

---

## 2. Gaps Fixed & Restrictions Safely Removed

No artificial 24/7 bot cutoff needed deletion. Instead, the following real continuous-availability defects and silent-loss risks were eliminated:

1. **Missing `ConnectivityManager.NetworkCallback` & `WorkManager` Recovery Wiring (`TarmsApplication.kt`):** Registered a Play-policy-compliant `ConnectivityManager.NetworkCallback` forwarding live network state directly to `telegramCommandPoller.onNetworkConnectivityChanged(...)`, and synchronized `workScheduler.updateTelegramRecoverySchedule(true/false)` with `connectionState` (all system calls safely wrapped in `runCatching`).
2. **Missing `BOOT_COMPLETED` Recovery (`TemporalNotificationAndWorker.kt`):** Safely restores Telegram connection via Hilt `RecoveryEntryPoint` and schedules `TarmsWorkScheduler.updateTelegramRecoverySchedule(true)` after device reboot when connected.
3. **JSON `error_code` Inside HTTP 200 Responses (`TelegramCommandPoller.kt` & `backend/src/telegramGateway.js`):** Prioritized `body?.errorCode ?: response.code()` (Android) and `Number(res.json?.error_code || res.status || 0)` (backend) so Telegram `429`/`401`/`403` errors wrapped inside HTTP 200 envelopes are handled identically to HTTP status errors.
4. **Silent Pending-Reply Queue Eviction (`TelegramCommandPoller.kt`):** Updated `savePendingReplies` so when queue capacity (`MAX_PENDING_REPLIES = 20`) is exceeded, evicted oldest undelivered replies transparently increment `permanentReplyFailures`, record `PERMANENT_FAILURE`, update `lastReplyError`/`lastDeliveryStatus`, and emit `TelegramDeliveryStage.REPLY_PERMANENT_FAILURE`.
5. **Abrupt Delivery-State Clear (`TelegramCommandPoller.kt`):** Replaced full `.clear()` resets on `commandDeliveryStatus` and `commandRetryAttempts` with synchronized LRU `LinkedHashMap(32, 0.75f, true)` maps evicting only the oldest single entry past `MAX_TRACKED_COMMAND_DELIVERY_STATES` (`128`).
6. **Overflow-Safe Timestamp Arithmetic & Runtime Telemetry (`TelegramCommandPoller.kt`, `TelegramMessageTemplates.kt`, `backend/src/telegramGateway.js`):** Added `safeAddEpochMs(baseEpochMs, deltaMs)` clamped at `Long.MAX_VALUE`, monotonic-safe `continuousRuntimeMs(nowEpochMs)` clamping clock rollbacks to `0L`, backend `startedAtEpochMs`/`lastSuccessfulDeliveryEpochMs`/`continuousRuntimeMs`, and overflow-safe `formatUptimeDuration`.
7. **Localized Health & Availability Reporting (`TelegramMessageTemplates.kt`):** Wired live `TelegramHealthSnapshot` and `nowEpochMs` into all `systemStatus(...)` call sites (`/status`, `CB_STATUS`, `CB_DIAG`, `CB_PERMS`) with EN, বাংলা, and Banglish labels for all 6 states (`ONLINE`, `CONNECTING`, `RECONNECTING`, `OFFLINE`, `DEGRADED`, `RECOVERING`).

---

## 3. Legitimate Restrictions Intentionally Retained

| Layer | Constant / Control | Purpose |
| --- | --- | --- |
| Backend | `pairingTtlMs` (5m) | Limits pairing code lifetime to prevent replay/brute-force |
| Backend | `sessionTtlMs` (30m) | Remote support session security lifetime (independent of 24/7 Telegram bot) |
| Backend | `accessTokenTtlMs` (15m) | Short-lived JWT access token rotation |
| Backend | `commandTtlMs` (5m) | Prevents stale remote device actions from running long after disconnect |
| Backend | `turnCredentialTtlSec` (10m) | Ephemeral WebRTC TURN credentials |
| Backend | `RATE_LIMIT_WINDOW_MS` / `RATE_LIMIT_MAX_REQUESTS` | API abuse / DoS protection |
| Android | `AppConfig.DEFAULT_SESSION_TIMEOUT_MINUTES` (30m) | Remote support session timeout (separate from Telegram bot polling) |
| Android | `SpeechRecognitionEngine.MAX_SESSION_MS` | Hardware microphone session cap |
| Android | `AutomationWorkflowEngine` step timeouts | Prevents stuck workflow steps |
| Android | `TelegramVoiceTranscriberConfig` timeout/duration/byte caps | Bounds audio upload & transcription resource usage |
| Android | `PackageInstallOutcomeTracker.PENDING_TTL_MS` (30m) | Bounds pending install observation state |
| Android | `MIN_PROGRESS_EDIT_INTERVAL_MS` (1.2s) & `MAX_PROGRESS_EDITS_PER_COMMAND` (4) | Prevents Telegram edit rate-limit floods |
| Android | `MAX_RETRY_AFTER_MS` (120s) | Caps single Telegram `retry_after` sleep duration |
| Android | `MAX_REPLY_ATTEMPTS` (5) | Prevents infinite retry storms for undeliverable messages |
| Android | `MAX_PENDING_REPLIES` (20) | Bounded DataStore queue (evictions explicitly reported as `PERMANENT_FAILURE`) |
| Android | `MAX_HANDLED_CALLBACK_IDS` (256), `MAX_DELIVERY_EVENTS` (50), `MAX_HISTORY` (100), `MAX_TRACKED_COMMAND_DELIVERY_STATES` (128) | Bounded memory & storage growth over unlimited runtime |

---

## 4. Continuous Connection & Recovery Architecture

- **Single Polling Instance:** Preserved the single `TelegramCommandPoller` (Android) and `TelegramPoller` (backend). Calling `start()` while active is a safe no-op.
- **Overlap Protection:** `pollMutex` on Android and `inFlight` flag on backend prevent overlapping polls even when `WorkManager` (`TelegramAvailabilityRecoveryWorker`) and the continuous loop trigger close together.
- **Retry & Backoff:** Exponential backoff with bounded ±25% jitter (`computeBackoffWithJitterMs` / `computeBackoffMs`), overflow-safe at extreme attempt counts (`10,000+`). Honors Telegram `429` `retry_after` (HTTP header/status and JSON `error_code: 429` inside HTTP 200).
- **Fail-Closed Auth Termination:** Immediately stops polling on HTTP or JSON `401`/`403` without leaking the bot token.
- **Graceful Shutdown:** `stop()` cancels the active coroutine / clears the timer, resets health to `OFFLINE`, and preserves persisted offset and pending replies.
- **Wake-on-Network-Restore:** `onNetworkConnectivityChanged(true)` sets `wakeRetryRequested = true`, interrupting sliced sleep intervals promptly when internet returns without spawning duplicate pollers.

---

## 5. Persistent Delivery & Deduplication Design

- **State Durability:** Persists `nextOffset`, processed update/command IDs, and pending reply queue in Android DataStore.
- **Execution vs. Delivery Separation:** Android actions execute exactly once per unique update ID; reply failures (`5xx`, socket drops, `429`, HTTP 200 `ok:false`) enqueue only the rendered reply for retry without re-executing the Android action.
- **Restart Recovery:** On process restart, `TelegramCommandPoller` re-hydrates persisted offset, processed IDs, and pending replies, flushes queued replies before accepting new commands, and skips replayed updates.
- **Transparent Permanent Failure Reporting:** Exhausting `MAX_REPLY_ATTEMPTS` (5) or exceeding `MAX_PENDING_REPLIES` (20) records `PERMANENT_FAILURE`, increments `permanentReplyFailures`, logs `REPLY_PERMANENT_FAILURE`, and surfaces the error in `systemStatus`.

---

## 6. Honest Android Background Limitations & Play Policy Compliance

T.A.R.M.S. **does not and cannot guarantee 100% continuous uptime** on Android devices. Availability is strictly subject to:

- **Android Doze Mode & App Standby Buckets:** The OS defers background network access and periodic `WorkManager` jobs when the device is idle and unplugged.
- **OEM Battery Killers:** Aggressive vendor task managers may terminate background processes until the user manually grants unrestricted battery usage.
- **Network & Telegram API Availability:** Cellular/Wi-Fi drops, captive portals, DNS outages, or Telegram API maintenance windows temporarily pause polling.
- **Device Reboots & Force Stops:** After `Force Stop`, Android blocks `BOOT_COMPLETED` receivers until the user manually launches the app again.
- **Play-Policy-Compliant Permissions Only:** Uses `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, and existing `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` (for active screen sharing only). **No** `WAKE_LOCK` and **no** `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permissions are requested or used.
- **User-Managed Permissions (Recommended for Best Availability):**
  - Grant notification permission (`POST_NOTIFICATIONS`) on Android 13+ for connection/recovery alerts.
  - Optionally disable aggressive OEM battery restrictions for T.A.R.M.S. in Android System Settings.

---

## 7. Localization & Preserved Design Contracts

- **EN / বাংলা / Banglish:** `availabilityStateLabel(...)` and `systemStatus(...)` display localized status, network state, runtime, last update/delivery timestamps, retries, consecutive failures, error category, recovery status, and honest 24/7 availability note.
- **Preserved Systems:**
  - Single `TelegramCommandPoller` and single `CommandPipeline`.
  - All 23 `TelegramBotMotionState` states and 18 brand states.
  - All existing inline callback IDs (`CB_HOME`, `CB_AI_CENTER`, `CB_STATUS`, etc.) and `◈ AI COMMAND CENTER`.
  - Original PNG assets unchanged byte-for-byte (`OriginalAssetAndBrandingIntegrityTest` 5/5).

---

## 8. Verified Test & Build Results

> **Important Distinction:** All multi-day/72-hour continuity figures below were executed via **accelerated in-memory clock simulation and mocked Telegram HTTP responses** in local JVM/Node test runners — **not** real-world multi-day uptime testing on physical Android hardware or against live Telegram servers.

| Verification | Command | Result |
| --- | --- | --- |
| Backend check & tests | `npm --prefix backend run check && npm --prefix backend test` | **25/25 PASS** (`2076.75ms`), including 5 new tests in `backend/test/telegram_24_7_availability.test.js` |
| Android unit tests | `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` | **414/414 PASS** across **68** suites (`0` fail, `0` err, `0` skip) |
| Android debug build | `./gradlew :app:assembleDebug --no-daemon --console=plain` | **BUILD SUCCESSFUL** (`33s`) |
| Build version alignment | `bash scripts/check-build-versions.sh` | **PASSED** (Gradle `9.3.1`, AGP `9.0.1`, Kotlin `2.4.21`, CI JDK `21`, App Java `17`) |
| Secret scan | Regex scan across `app/src/main`, `backend/src`, `scripts/`, `docs/`, `.github`, `README.md` | **SECRET_SCAN_CLEAN** |

### Key Suite Breakdown
- `Telegram24x7AvailabilityTest`: **12/12** (72h+ simulated polling with 100 updates, repeated 502/503 recovery & overflow-safe backoff/jitter, `NetworkCallback` state transitions, HTTP & JSON `429` `retry_after`, fail-closed `401`/`403` inside HTTP 200, restart offset/dedup/reply flush without re-execution, queue eviction permanent-failure transparency, LRU delivery-state bounding past 128 items, `Long.MAX_VALUE` overflow & clock rollback safety, graceful `stop()` & `start()` idempotency, EN/বাংলা/Banglish `systemStatus` health telemetry, HTML-to-plain fallback compatibility)
- `TelegramPhase3InteractionTest`: **20/20**
- `TelegramCommandResultDeliveryTest`: **13/13**
- `TelegramCommandPollerTest`: **8/8**
- `TelegramBotAnimationEngineTest`: **12/12**
- `TelegramBrandingIntegrationTest`: **12/12**
- `TelegramSecurityHardeningTest`: **4/4**
- `TelegramUltraExperienceTest`: **7/7**
- `TelegramVoiceCommandReceiverTest`: **6/6**
- `OriginalAssetAndBrandingIntegrityTest`: **5/5**
- `Phase5UnifiedEngineTest`: **5/5**
- `Phase6WebRtcScreenSharingTest`: **4/4**
- `Phase6SecurityAndParityTest`: **2/2**

*Note:* During the first full Android test run, `Phase6WebRtcScreenSharingTest` experienced a transient `Dispatchers.IO` vs. `runTest` virtual-time timing flake on line 262; it passed both standalone and on the full clean rerun (`414/414`). No WebRTC files were modified.

---

## 9. Files Added or Updated for the 24/7 Upgrade

**Modified:**
- `app/src/main/java/com/tarms/app/TarmsApplication.kt`
- `app/src/main/java/com/tarms/app/temporal/TemporalNotificationAndWorker.kt`
- `app/src/main/java/com/tarms/app/command/TelegramCommandPoller.kt`
- `app/src/main/java/com/tarms/app/command/TelegramMessageTemplates.kt`
- `backend/src/telegramGateway.js`

**Added:**
- `app/src/test/java/com/tarms/app/command/Telegram24x7AvailabilityTest.kt`
- `backend/test/telegram_24_7_availability.test.js`
- `docs/final/TELEGRAM-24-7-CONTINUOUS-AVAILABILITY-CERTIFICATION.md`

---

## 10. Remaining Owner Actions & Honest Assessment

- **Real-Device Multi-Day Soak Testing:** Run on a physical Android device with live Telegram connectivity over 24–72+ hours (including Wi-Fi/cellular handoffs, Doze idle periods, and device reboot) to measure true field availability.
- **No Unapproved Actions Taken:** No credentials were requested, no live Telegram API calls were performed, and no deployment/commit/push was executed.
- **Environment Constraints Observed:** No `.git` metadata, no Android emulator, and no connected `adb` device are present in this container.
