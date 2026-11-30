# Telegram Bot Connection Implementation — T.A.R.M.S.

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Package:** `com.tarms.app`  
**Tagline:** *Control. Connect. Manage.*

---

## 1. Overview

T.A.R.M.S. implements a complete, persistent, user-configured Telegram Bot connection workflow with zero hardcoded credentials. On first launch (or whenever no valid encrypted credentials exist), the application routes directly to the **Connect Your Telegram Bot** setup screen (`TarmsRoute.TelegramSetup`). Once verified and saved, subsequent launches automatically load the persisted connection state and open the **Dashboard** directly.

---

## 2. Architecture & Key Components

| Layer | Component | Responsibility |
| :--- | :--- | :--- |
| **Security Vault** | `security/vault/TelegramVault.kt` (`AndroidKeyStoreCryptoEngine`, `KeystoreTelegramCredentialVault`) | Encrypts sensitive credentials (`botToken`, `chatId`, `backendProxyToken`) using **Android Keystore AES-256-GCM** (`AES/GCM/NoPadding`) stored in `filesDir/tarms_telegram_vault.bin`. Fails closed if either the vault file or Keystore key is absent. |
| **Validation & Redaction** | `security/validation/SecurityValidator.kt` | Validates Telegram Bot Token format, numeric/channel Chat ID format, masks Chat IDs for UI display (`maskChatId`), and strips `/bot<token>` URLs and raw tokens (`redactSecrets`). |
| **Domain** | `domain/model/TelegramConnection.kt`, `domain/usecase/ConnectTelegramBotUseCase.kt`, `DisconnectTelegramBotUseCase.kt`, `TelegramConnectionRepository` | Defines `TelegramConnectionStatus` (`Disconnected`, `Connecting`, `Connected`, `Failed`), validates inputs prior to network access, and coordinates connect/disconnect lifecycles. |
| **Networking** | `networking/api/TelegramBotApi.kt`, `TarmsBackendApi.kt`, `networking/TelegramVerificationService.kt`, `networking/interceptor/RedactingHttpLogger.kt` | Executes real HTTPS verification and enforces secret redaction across HTTP logging and error mapping. |
| **Persistence & State** | `data/preferences/TarmsPreferencesDataSource.kt`, `data/repository/DefaultTelegramConnectionRepository.kt` | Separates non-secret display metadata in Jetpack DataStore from Keystore-encrypted secrets; coordinates connects/disconnects using `operationEpoch`, `persistenceMutex`, `disconnectMutex`, `CoroutineStart.LAZY`, and rollback on partial writes. |
| **Presentation** | `SplashViewModel`, `TelegramSetupScreen`, `TelegramSetupViewModel`, `DashboardScreen`, `SettingsScreen`, `ConnectionStatusScreen` | Implements first-launch routing, Setup form with Show/Hide toggle and IME keyboard padding, live connection badges, Re-verify action, and Settings **Disconnect Bot** confirmation flow. |

---

## 3. Connection Verification Flow

When the user taps **Connect Bot** on **Connect Your Telegram Bot** (or **Re-verify Connection** in **Settings**):

1. **Client Input Validation (`ConnectTelegramBotUseCase` & ViewModels):**
   - Verifies both Bot Token and Chat ID are non-empty.
   - Validates Bot Token format (`numeric_id:secret_key`) and Chat ID format (positive/negative numeric ID or `@username`) without logging or exposing the token.
   - Duplicate concurrent connection attempts are blocked atomically in `TelegramSetupViewModel`, `SettingsViewModel`, and `DefaultTelegramConnectionRepository` (`CONNECTION_IN_PROGRESS`).
2. **Real HTTPS Verification (`DefaultTelegramVerificationService`):**
   - **If a custom HTTPS backend proxy is configured (`backendEndpointUrl`):** Sends `POST /v1/telegram/connect` over HTTPS so the backend holds the bot token and issues a scoped `backendProxyToken` stored in the Keystore vault. Subsequent **Re-verify** checks call `POST /v1/telegram/verify` live against the backend rather than trusting cached metadata, and never fall back silently to Direct HTTPS mode.
   - **Direct Encrypted HTTPS Mode (`https://api.telegram.org`):**
     1. Calls `getMe` to confirm the token is valid and belongs to a real Telegram bot (`is_bot == true`).
     2. Calls `getChat` to confirm the target Chat ID exists and is reachable by the bot.
     3. Calls `sendChatAction(action = "typing")` as a safe, non-spam communication probe confirming write/messaging permission (`sendMessage` is never invoked during verification).
3. **Epoch-Gated Atomic Persistence:**
   - Before writing, the repository checks inside `persistenceMutex` that the coroutine is still active and `operationEpoch` has not been advanced by a concurrent **Disconnect**.
   - Credentials are written to `KeystoreTelegramCredentialVault` and non-secret metadata (`botUsername`, `botDisplayName`, `chatIdMasked`, `mode`, `verifiedAtEpochMs`) is saved to DataStore **only** if verification succeeds. Any partial persistence error rolls back both vault and DataStore cleanly.

---

## 4. Persistent Launch & Reinstall Lifecycle

- **App Launch (`SplashViewModel`):** Calls `TelegramConnectionRepository.initializeFromStorage()`:
  - Reads non-secret DataStore connection flag **and** verifies `KeystoreTelegramCredentialVault.load()` succeeds and matches the recorded `mode` (`DIRECT_HTTPS` requires `botToken`; `BACKEND_PROXY` requires `backendProxyToken`).
  - If valid credentials decrypt cleanly -> routes straight to `TarmsRoute.Dashboard`.
  - If disconnected, missing, corrupted, or mode-mismatched -> fails closed, clears stale vault/DataStore state, and routes to `TarmsRoute.TelegramSetup`.
- **Reinstall Isolation:** `AndroidManifest.xml` configures `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `data_extraction_rules.xml` (excluding `root` from cloud backup and device-to-device transfer).

---

## 5. Disconnect Flow & BotFather Guidance

In **Settings -> Telegram Bot Connection**:
- Tapping **Disconnect Bot** opens a confirmation `AlertDialog` (`Disconnect Telegram Bot?`).
- The dialog explains that disconnecting removes local credentials and stops active Telegram communication, and explicitly informs the user that permanent token revocation must be performed via **`@BotFather`** (`/revoke`) in Telegram.
- Confirming disconnect is idempotent and serialized under `disconnectMutex`:
  1. Advances `operationEpoch` immediately so any pending verification cannot commit credentials afterward.
  2. Stops active support sessions (`DisconnectTelegramBotUseCase`).
  3. Cancels in-flight OkHttp calls (`okHttpClient.dispatcher.cancelAll()`) and awaits `pendingJob?.cancelAndJoin()`.
  4. Zero-overwrites and deletes `tarms_telegram_vault.bin` and deletes the Keystore key alias `tarms_telegram_vault_v1` with independent error-isolated cleanup steps.
  5. Clears Telegram metadata from DataStore, notifies any configured HTTPS backend proxy (`/v1/telegram/disconnect`) without blocking offline cleanup, and navigates back to **Connect Your Telegram Bot**.

