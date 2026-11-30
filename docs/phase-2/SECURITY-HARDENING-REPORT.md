# Security Hardening Report — T.A.R.M.S. (Phase 2)

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Tagline:** *Control. Connect. Manage.*  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`

---

## 1. Credential Storage & Cryptographic Hardening

### 1.1 Android Keystore AES-256-GCM Vault (`TelegramVault.kt`)
- **Key Generation & Storage:** `AndroidKeyStoreCryptoEngine` generates a non-exportable 256-bit AES-GCM key under alias `tarms_telegram_vault_v1` (`PURPOSE_ENCRYPT or PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, `ENCRYPTION_PADDING_NONE`, `setRandomizedEncryptionRequired(true)`).
- **Authenticated Ciphertext Framing:** Payloads are stored in `filesDir/tarms_telegram_vault.bin` with explicit format version (`1`), validated IV length (`12..16` bytes), and 128-bit GCM authentication tag.
- **Malformed Ciphertext Fail-Closed Handling:** `KeystoreTelegramCredentialVault.load()` wraps decryption inside exception-safe bounds so truncated, corrupted, or tampered ciphertext returns `null` rather than propagating crashes or stale credentials.

### 1.2 In-Memory Buffer Hygiene & Atomic Writes
- **Atomic Temp-File Replacement:** `save()` writes ciphertext to `tarms_telegram_vault.bin.tmp` and renames to `tarms_telegram_vault.bin`.
- **Zero-Fill & Temp Cleanup:** `encoded`, `sealed`, and decrypted `plaintext` byte arrays are explicitly zero-filled (`fill(0)`) inside `finally` blocks, and any lingering `.tmp` file is deleted unconditionally.
- **Resilient Wipe (`clear()`):** Overwrites existing vault contents up to `65,536` zero bytes, deletes `tarms_telegram_vault.bin`, removes any `.tmp` artifact, and deletes the Android Keystore key alias—each wrapped in independent `try/catch` blocks so a partial failure in one step never prevents file or key deletion in subsequent steps.

### 1.3 DataStore Separation & Backup Exclusion
- **Non-Secret Display Metadata Only:** `TarmsPreferencesDataSource` (`tarms_secure_prefs`) persists only `isConnected`, `botId`, `@botUsername`, `botDisplayName`, `chatIdMasked`, `chatTitle`, `chatType`, `mode`, and `verifiedAtEpochMs`. Raw tokens and raw Chat IDs never enter DataStore, SharedPreferences, Room, or logs.
- **Backup & Transfer Exclusion:** `app/src/main/AndroidManifest.xml` enforces `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `android:dataExtractionRules="@xml/data_extraction_rules"` (which excludes `root` for both `<cloud-backup>` and `<device-transfer>`).

---

## 2. Transport, Input Validation & Secret Redaction

- **Cleartext Disabled Globally:** `android:usesCleartextTraffic="false"` and `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`, trusting system CAs only) combine with OkHttp `HttpsEnforcementInterceptor` and `SecurityValidator.validateHttpsEndpoint()` to reject `http://`, embedded URL credentials, or raw tokens in URL inputs.
- **Redaction Everywhere:** `SecurityValidator.redactSecrets()` and `RedactingHttpLogger` scrub `/bot<token>` URL segments and `<numeric_id>:<secret>` patterns across:
  - OkHttp logs (`HttpLoggingInterceptor.Level.BASIC` routed through `RedactingHttpLogger`),
  - Retrofit HTTP `4xx`/`5xx` error bodies (`extractTelegramErrorDescription`, `extractBackendErrorMessage`),
  - UI error banners (`TelegramSetupScreen`, `SettingsScreen`, `DashboardScreen`),
  - Security & activity audit records (`AuditLogEntry`).

---

## 3. Manifest, Permission & Dependency Audit

### 3.1 Permissions (`app/src/main/AndroidManifest.xml`)
Only three minimal permissions are declared:
1. `android.permission.INTERNET`
2. `android.permission.ACCESS_NETWORK_STATE`
3. `android.permission.POST_NOTIFICATIONS` (Android 13+ user-controlled notification visibility)

Excluded legacy capabilities remain completely absent (`BIND_ACCESSIBILITY_SERVICE`, `BIND_DEVICE_ADMIN`, SMS, call log, contacts, `SYSTEM_ALERT_WINDOW`, `MANAGE_EXTERNAL_STORAGE`, silent `CAMERA`/`RECORD_AUDIO`, background location, boot/watchdog receivers).

### 3.2 Dependency Hygiene (`gradle/libs.versions.toml` & `app/build.gradle.kts`)
- **AGP / Kotlin / Hilt / Jetpack:** AGP `9.0.1`, Kotlin `2.2.21`, KSP `2.3.4`, Hilt `2.59.2`, Jetpack Compose BOM `2025.05.00`, Navigation Compose `2.9.0`, DataStore `1.1.4`, Kotlinx Serialization `1.8.1`, Coroutines `1.10.2`.
- **Networking:** Retrofit `2.11.0`, OkHttp `4.12.0` (`mockwebserver` scoped strictly to `testImplementation`).
- **Release Hardening:** `release` build type enables `isMinifyEnabled = true` and `isShrinkResources = true`. `BuildConfig.DEFAULT_BACKEND_URL` defaults to empty `""` (zero embedded endpoints or tokens).

---

## 4. Honest Threat-Model & Revocation Limitations

1. **Compromised / Rooted Devices:** Application-level encryption—even backed by Android Keystore AES-256-GCM—protects credentials at rest against backups and standard unprivileged inspection, **but cannot guarantee resistance against credential extraction on a rooted or compromised device**, where privileged tooling can hook the process or inspect in-memory plaintext during active verification or direct HTTPS calls.
2. **No Server-Side Token Revocation from Client Disconnect:** Tapping **Disconnect Bot** wipes all local vault bytes, deletes the Keystore key alias, clears metadata, stops active sessions, and notifies any configured T.A.R.M.S. HTTPS backend proxy. However, **disconnecting on the device cannot revoke a Telegram Bot Token on Telegram's servers**. Users are explicitly reminded inside the confirmation dialog to open **`@BotFather`** and run **`/revoke`** whenever permanent token invalidation is required.
3. **Organizational Recommendation:** Production team deployments should use **`BACKEND_PROXY` mode** so raw Telegram bot tokens remain on an authenticated server and mobile clients hold only revocable scoped session tokens.
