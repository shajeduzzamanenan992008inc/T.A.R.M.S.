# T.A.R.M.S. — Owner-Controlled Remote Uninstall Architecture & Compliance

**Project:** T.A.R.M.S. (*Telegram-based Android Remote Management System*)  
**Package:** `com.tarms.app` | **Branch:** `main` | **Founder & Builder:** Shajeduzzaman Enan

---

## 1. Security & Android Platform Principles

T.A.R.M.S. implements an **owner-controlled, cryptographically signed, transparent remote uninstall request workflow** that strictly respects Android security boundaries:

1. **Physical User Confirmation Always Required:** Remote Telegram actions **cannot** silently uninstall any application. Instead, an authenticated request prompts the physical device holder inside T.A.R.M.S. and opens Android's official package installer uninstall confirmation (`Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))`).
2. **Strictly Scoped to `com.tarms.app`:** `AppUninstallHelper.createSelfUninstallIntent(packageName)` enforces `require(packageName == BuildConfig.APPLICATION_ID)` and `SecurityValidator.evaluateUninstallRequest(...)` enforces `TARGET_PACKAGE_FORBIDDEN` for any non-T.A.R.M.S. package. External apps are never targeted.
3. **Local System Uninstall Always Preserved:** `AndroidManifest.xml` declares **zero** `BIND_DEVICE_ADMIN`, `BIND_ACCESSIBILITY_SERVICE`, `REQUEST_DELETE_PACKAGES`, kiosk locks, stealth receivers, or background self-reinstall mechanisms. **Android Settings -> Apps -> T.A.R.M.S. -> Uninstall** always works unobstructed.
4. **Honest Outcome Reporting:** Because Android terminates the target process immediately once the user approves system uninstallation, T.A.R.M.S. reports `UNINSTALL_REQUESTED_UNCONFIRMED` (*"Uninstall requested — final status unconfirmed"*) prior to launching the system confirmation UI. If the user taps Cancel or dismisses the OS dialog and returns to the app, `RemoteSessionViewModel.onSystemUninstallDialogReturned()` immediately reports `CANCELLED_BY_USER` to the backend and notifies Telegram that T.A.R.M.S. remains installed.
5. **Zero Client Secrets:** Bot tokens and backend signing private keys remain strictly on the Node.js backend (`backend/src/telegramGateway.js`, `backend/src/app.js`, SQLite `server_metadata`). The Android client pins only the server's public SPKI ECDSA P-256 verification key during device registration/pairing.

---

## 2. End-to-End Request & Verification Flow

```text
[Authorized Owner in Telegram]
   │  /devices, /status, /session ("Uninstall App" inline button) or /uninstall
   ▼
[Backend Destructive Step 1: Prompt Confirmation (90s TTL, single-use confirmId)]
   │  Displays deviceModel, deviceId, sessionId, com.tarms.app
   │  Rejects unauthorized users, cross-chat callbacks, stale/revoked/expired sessions
   ▼
[Owner Taps "Confirm Uninstall Request" -> Step 2]
   │  Creates replay-protected request in SQLite (uninstall_requests, 120s TTL, nonce, requestId)
   │  Signs canonical payload with server ECDSA P-256 private key:
   │    UNINSTALL_REQ|<requestId>|<deviceId>|<sessionId>|com.tarms.app|<nonce>|<issuedAt>|<expiresAt>
   ▼
[Android App Receives Pending Request on /v1/sessions/:id or /v1/sessions/:id/heartbeat]
   │  SecurityValidator.evaluateUninstallRequest verifies:
   │    1. Non-empty requestId & nonce, not in consumed_uninstall_request_ids
   │    2. targetPackageName == BuildConfig.APPLICATION_ID (com.tarms.app)
   │    3. Active owner consent, active Paired state, matching deviceId & sessionId
   │    4. Server authorization active (isAuthorizedByServer) & request not expired on server clock
   │    5. Valid ECDSA P-256 signature against pinned serverSigningPublicKeyBase64
   ▼
[Android App Presents Transparent Card (RemoteSessionScreen + DashboardScreen alert)]
   │  ├── User taps "Cancel Request" -> reports CANCELLED_BY_USER, marks requestId consumed
   │  └── User taps "Launch System Uninstall"
   │        ├── Sends signed ack: UNINSTALL_REQUESTED_UNCONFIRMED
   │        └── Launches Intent(Intent.ACTION_DELETE, "package:com.tarms.app")
   │              ├── OS Dialog Approved -> Android uninstalls T.A.R.M.S. (backend keeps honest unconfirmed state)
   │              └── OS Dialog Cancelled -> ActivityResult returns -> app sends CANCELLED_BY_USER ack & marks consumed
```

---

## 3. Data Persistence, Replay Guard & Audit Logging

- **Backend SQLite Migration (`backend/migrations/002_uninstall_requests.sql`):**
  - `uninstall_requests`: Stores `request_id` (PK), `device_id`, `session_id`, `target_package_name`, `requested_by_operator`, `reason`, `nonce`, `issued_at_epoch_ms`, `expires_at_epoch_ms`, `server_signature_base64`, `status`, `outcome_detail`, `acknowledged_at_epoch_ms`, and `created_at_epoch_ms`.
  - `server_metadata`: Persists the server's ECDSA P-256 SPKI/PKCS8 signing keypair across backend restarts.
- **State Machine Guarantees (`backend/src/app.js`):**
  - `POST /v1/uninstall/ack` validates Bearer token, device ECDSA signature (`UNINSTALL_ACK|<requestId>|<deviceId>|<sessionId>|<outcome>|<clientTimestampEpochMs>`), device/session ownership, and monotonic state transitions (allowing only `UNINSTALL_REQUESTED_UNCONFIRMED -> CANCELLED_BY_USER`, rejecting duplicate/replayed terminal acks with HTTP `409 Conflict`).
- **Android Client Replay Guard (`TarmsPreferencesDataSource`):**
  - Stores `pending_uninstall_request_json`, `consumed_uninstall_request_ids_json`, and `server_signing_public_key_b64`.
  - Invalid/expired pushed requests are logged to `AuditLogRepository` (`SECURITY_ALERT`), acknowledged as `REJECTED_EXPIRED` or `REJECTED_INVALID`, and recorded in `consumed_uninstall_request_ids` so they cannot re-surface.

---

## 4. Verification Summary & Physical Device Scope

- **Backend Automated Tests (`backend/test/backend.test.js`, `backend/test/database.test.js`):**
  - Verified `/devices`, `/status`, `/session` inline `Uninstall App` UI, `/uninstall` command, two-step confirmation UI with device name + ID + session ID, cross-operator callback rejection, unauthorized user rejection, stale/revoked/expired session rejection, server ECDSA signing, heartbeat delivery, `UNINSTALL_REQUESTED_UNCONFIRMED -> CANCELLED_BY_USER` transition, `409` replay blocking, and SQLite migration `002_uninstall_requests.sql` persistence across restart (`10/10` passing).
- **Android Unit & Robolectric Tests (`OwnerUninstallSecurityTest.kt`, `TelegramGatewayContractTest.kt`):**
  - **Pending final verification run output** *(see verification completion update after Gradle finishes)*.
- **Physical Device Limitation:** Launching the genuine Android PackageInstaller confirmation dialog (`ACTION_DELETE`) and verifying OS Settings > Apps > T.A.R.M.S. > Uninstall require a real Android device or interactive Android emulator, which are unavailable in this headless build environment.
