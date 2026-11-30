# Telegram Bot Connection Security Report — T.A.R.M.S.

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Scope:** Credential Lifecycle, Transport Security, Redaction, and Reinstall Isolation

---

## 1. Security Controls Summary

| Control | Mechanism | Verification Evidence |
| :--- | :--- | :--- |
| **Zero Hardcoded Credentials** | No bot tokens or chat IDs exist in Kotlin source, XML resources, `BuildConfig`, Gradle scripts, or Git. | Static source audit + grep verification. |
| **Keystore-Backed Encryption** | `AndroidKeyStoreCryptoEngine` generates a non-exportable 256-bit AES-GCM key (`tarms_telegram_vault_v1`) in hardware/TEE-backed `AndroidKeyStore` when available, encrypting credentials via atomic `.tmp` swap (`tarms_telegram_vault.bin`), zeroing `encoded`/`sealed`/`plaintext` buffers, and failing closed on corrupted payloads or key loss. | `TelegramValidationAndVaultTest` verifies on-disk ciphertext, temp-file cleanup, corrupted payload fail-closed behavior, and resilient `clear()`. |
| **Plaintext Separation & Rollback** | Jetpack DataStore (`tarms_secure_prefs`) stores only non-secret display fields (`isConnected`, `@botUsername`, `chatIdMasked`, mode, timestamp). `persistenceMutex` rolls back both vault and DataStore if partial persistence fails, and `initializeFromStorage()` wipes mismatched states. | `TelegramConnectionRepositoryTest` asserts DataStore contains no token/chat ID, partial writes roll back, and mode mismatches fail closed. |
| **HTTPS-Only Transport** | `android:usesCleartextTraffic="false"`, `network_security_config.xml` (`cleartextTrafficPermitted="false"`), `HttpsEnforcementInterceptor`, and `SecurityValidator.validateHttpsEndpoint()`. | `TelegramVerificationServiceTest` proves cleartext `http://` calls throw `IOException` and backend proxy rejects HTTP endpoints. |
| **Log & Error Redaction** | `RedactingHttpLogger` wraps OkHttp `HttpLoggingInterceptor` (at `Level.BASIC`), and `SecurityValidator.redactSecrets()` scrubs `/bot<token>` paths and raw `<id>:<secret>` tokens before surfacing UI errors (including Retrofit `4xx` error bodies) or writing `AuditLogEntry` records. | `TelegramValidationAndVaultTest` & `TelegramConnectionRepositoryTest` assert tokens never appear in logs or failure states. |
| **Fail-Closed Verification & Mode Isolation** | Credentials are never persisted on validation failure, HTTP 401/403/404, inaccessible chats, blocked messaging probes, or network timeouts. Re-verification tests live `getMe`/`getChat`/`sendChatAction` (Direct HTTPS) or live `POST /v1/telegram/verify` (Backend Proxy) without silent mode fallback. | `TelegramVerificationServiceTest` & `TelegramConnectionRepositoryTest`. |
| **Epoch-Gated Idempotent Disconnect** | Disconnect increments `operationEpoch`, cancels OkHttp calls, awaits `cancelAndJoin()` on any in-flight verification, zero-fills/deletes vault and Keystore alias via fault-isolated steps, clears DataStore metadata, notifies any configured HTTPS backend proxy, and logs a single redacted `SECURITY_ALERT`. | `TelegramConnectionRepositoryTest` & `TelegramConnectionRobolectricTest`. |
| **Backup & Reinstall Isolation** | `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `data_extraction_rules.xml` disable cloud backup and device transfer for app data; missing Keystore keys force `initializeFromStorage()` to fail closed to `Disconnected`. | Manifest inspection + simulated reinstall tests. |

---

## 2. @BotFather Token Revocation Responsibility

Disconnecting inside T.A.R.M.S. completely erases all client-side credentials and terminates active Telegram sessions on the device. However, Telegram bot tokens remain valid on Telegram's servers until revoked by the bot owner. Client-side Disconnect never revokes a bot token server-side on Telegram; to prevent misuse outside the device, the Settings **Disconnect Telegram Bot?** confirmation dialog explicitly instructs the user to open **`@BotFather`** in Telegram and run **`/revoke`** to permanently invalidate the token.

---

## 3. Residual Risk, Device Threat Boundary & Recommended Backend Mode

- **Compromised / Rooted Device Limitation:** Application-side AES-256-GCM Keystore encryption protects credentials at rest against unprivileged access and backups, **but cannot guarantee extraction resistance on a rooted or compromised device** where privileged attackers can inspect process memory or runtime hooks during active verification.
- **Enterprise / Organization Proxy (`BACKEND_PROXY`):** When operating a custom T.A.R.M.S. HTTPS backend server (`ConnectionStatusScreen -> HTTPS Backend Proxy`), raw bot tokens are submitted once over TLS to the server and replaced locally with a rotatable scoped `backendProxyToken`, keeping raw bot tokens off client devices entirely.
- **Direct HTTPS Mode (`DIRECT_HTTPS`):** For individual/self-hosted setups without a custom server, credentials remain encrypted inside the Keystore-backed AES-256-GCM vault and communicate strictly over HTTPS to `api.telegram.org`.

