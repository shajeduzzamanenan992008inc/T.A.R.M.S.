# Connection Reliability Report — T.A.R.M.S. (Phase 2)

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Tagline:** *Control. Connect. Manage.*  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`

---

## 1. Objective

Harden the T.A.R.M.S. Telegram Bot connection lifecycle against concurrency races, cancellation hazards, partial storage failures, and stale cached health checks without changing the clean MVVM + Repository + Vault architecture or modifying the read-only legacy reference archive.

---

## 2. Concurrency & Lifecycle Hazards Fixed

| Hazard / Edge Case | Root Cause Before Phase 2 | Phase 2 Fix Implemented | Target Component |
| :--- | :--- | :--- | :--- |
| **Rapid double-tap / duplicate connect** | UI and ViewModel could dispatch overlapping verification coroutines before state emitted `isConnecting = true`. | Atomic CAS guard inside `MutableStateFlow.update` in `TelegramSetupViewModel.connectBot()` and `SettingsViewModel.verifyTelegramConnection()`, backed by `AtomicBoolean.compareAndSet(false, true)` in `DefaultTelegramConnectionRepository`. | `TelegramSetupViewModel.kt`, `SettingsViewModel.kt`, `DefaultTelegramConnectionRepository.kt` |
| **Disconnect while verification is in flight (stale write race)** | `disconnect()` cancelled the active job, but an already-completed HTTP verification step could still resume into `credentialVault.save()` / `prefs.saveTelegramMetadata()`. | Added monotonic `operationEpoch: AtomicLong`. `disconnect()` increments `operationEpoch` immediately before cancelling `okHttpClient.dispatcher.cancelAll()` and `pendingJob?.cancelAndJoin()`. Persistence acquires `persistenceMutex` and aborts commit if `!isActive \|\| operationEpoch.get() != expectedEpoch`. | `DefaultTelegramConnectionRepository.kt` |
| **Thread-preemption window on job launch** | `activeOperationJob = job` assigned after eager `repoScope.launch` could observe an already-completed or superseded job. | Launches verification coroutine with `CoroutineStart.LAZY`, assigns `activeOperationJob = job`, checks `operationEpoch`, and starts deterministically via `job.start()`. | `DefaultTelegramConnectionRepository.kt` |
| **Stale credential reuse on `verifyActiveConnection()`** | `disconnect()` between reading stored credentials and entering `executeVerificationOperation()` could re-verify using stale in-memory credentials. | Captures `(epochSnapshot, metadata, credentials)` atomically inside `persistenceMutex` and passes `expectedEpoch = epochSnapshot`; mismatch aborts immediately as `CANCELLED`. | `DefaultTelegramConnectionRepository.kt` |
| **Vault / DataStore divergence on partial write** | If `credentialVault.save()` succeeded and `prefs.saveTelegramMetadata()` threw (or vice versa), encrypted vault and metadata became inconsistent. | Wraps vault write + DataStore write inside `persistenceMutex.withLock` with rollback (`credentialVault.clear()` + `prefs.clearTelegramMetadata()`) on any persistence exception. | `DefaultTelegramConnectionRepository.kt` |
| **Corrupted or mismatched storage at startup** | Partial state where `isConnected == true` but `DIRECT_HTTPS` lacked `botToken` (or `BACKEND_PROXY` lacked `backendProxyToken`) or where `isConnected == false` with leftover vault file. | `initializeFromStorage()` acquires `persistenceMutex`, validates both vault presence and mode-specific credential fields, and fails closed (wipes vault + metadata) on any inconsistency. | `DefaultTelegramConnectionRepository.kt` |
| **Repeated disconnect calls inflating audit logs** | Calling `disconnect()` twice emitted duplicate `SECURITY_ALERT` audit log entries. | `disconnectMutex` serializes disconnect flows and records `SECURITY_ALERT` only when `hadActiveState` (existing vault entry, connected metadata, or non-disconnected state) was present. | `DefaultTelegramConnectionRepository.kt` |
| **Silent mode fallback or stale cached re-verify** | Re-verifying a `BACKEND_PROXY` session returned cached metadata instead of contacting the backend; missing backend URL risked silent fallback. | Added `POST /v1/telegram/verify` (`TarmsBackendApi.verifyTelegramConnection`) and explicit `verifyDirectHttpsConnection` / `verifyBackendConnection` entry points. Mode mismatches fail explicitly with `BACKEND_PROXY_NOT_CONFIGURED` or `TOKEN_REVOKED_OR_UNAUTHORIZED` and never silently switch modes. | `TarmsBackendApi.kt`, `TelegramDtos.kt`, `TelegramVerificationService.kt` |

---

## 3. Verification Flow Summary (Direct HTTPS vs. Backend Proxy)

1. **Direct Encrypted HTTPS Mode (`TelegramConnectionMode.DIRECT_HTTPS`)**
   - Used only when no custom `https://` backend endpoint is configured.
   - Calls Telegram Bot API strictly over HTTPS in sequence:
     1. `getMe` — confirms valid bot token and `is_bot == true`.
     2. `getChat` — confirms Chat ID exists and bot is a member/accessible.
     3. `sendChatAction(action = "typing")` — non-intrusive communication probe without sending chat spam (`sendMessage` is never called during verification).
   - Displays `"Encrypted Direct HTTPS"` in Setup, Dashboard, Connection Status, and Settings.

2. **Authenticated HTTPS Backend Proxy Mode (`TelegramConnectionMode.BACKEND_PROXY`)**
   - Used when a validated `https://` backend URL is configured in `ConnectionStatusScreen`.
   - Initial setup sends credentials over TLS to `POST /v1/telegram/connect`; the backend retains the bot token server-side and returns a scoped `connectionToken` stored in `KeystoreTelegramCredentialVault`.
   - Subsequent **Re-verify Connection** actions call `POST /v1/telegram/verify` live rather than trusting cached DataStore metadata. HTTP `401`/`403` or `verified = false` transitions the UI to `Failed(..., isTokenRevokedOrExpired = true)` so **Reconnect Bot** is surfaced immediately.
   - **Disconnect Bot** notifies `POST /v1/telegram/disconnect` over HTTPS if configured, while guaranteeing local credential wipe even when the backend or network is unreachable.

---

## 4. UI & Navigation Reliability Enhancements

- **Single Canonical Setup Header:** Removed duplicate title collision in `TelegramSetupScreen` (`TarmsTopBar` renders `"Connect Your Telegram Bot"`; status hero card renders `"Bot Connection Status"`).
- **Small-Screen & Soft Keyboard Support:** Added `.imePadding()` on `TelegramSetupScreen` and `ConnectionStatusScreen` scrollable containers so focused credential/URL inputs and primary action buttons remain reachable on compact viewports (`320dp × 568dp`) when the IME keyboard is open.
- **Settings Disconnect & Reconnect:** Confirming **Disconnect Telegram Bot?** stops any active remote support session, wipes credentials and metadata, and routes back to `TelegramSetupScreen` with a cleared backstack (`popUpTo(findStartDestination()) { inclusive = true }`).
