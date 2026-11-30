# Security and Permission Audit Report — T.A.R.M.S.

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`  
**Scope:** Permission, Manifest, Data-Flow, and Google Play Policy Audit comparing the **Legacy APK reference archive** against the clean `com.tarms.app` application.

---

## 1. Legacy Permission Risk Matrix (`resources/AndroidManifest.xml`)

| Permission / Capability | Risk Level | Legacy Reference Usage | Policy / Security Issue | T.A.R.M.S. Disposition |
| :--- | :--- | :--- | :--- | :--- |
| `BIND_ACCESSIBILITY_SERVICE` | **Critical** | Auto-click consent/location dialogs, scrape screen text, intercept hardware keys, block apps, enforce hard lock | Severe Accessibility API policy violation; enables device takeover and bypass of user consent | **PERMANENTLY EXCLUDED** |
| `BIND_DEVICE_ADMIN` (`<force-lock/>`) | **Critical** | Blocks app removal via password prompt and locks device remotely | Abuse of Device Admin for anti-uninstall persistence | **PERMANENTLY EXCLUDED** |
| `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS` | **Critical** | Intercepts incoming SMS (`priority=999`) and sends SMS remotely | Restricted Play permission; covert OTP/message interception | **PERMANENTLY EXCLUDED** |
| `READ_CALL_LOG`, `CALL_PHONE`, `READ_CONTACTS` | **Critical** | Extracts call history and contacts; places calls remotely | Restricted Play permissions; unrelated to legitimate remote support | **PERMANENTLY EXCLUDED** |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | **Critical** | Captures all third-party app notifications and exfiltrates to Telegram | Covert PII/OTP harvesting | **PERMANENTLY EXCLUDED** |
| `MANAGE_EXTERNAL_STORAGE`, `READ/WRITE_EXTERNAL_STORAGE` | **High** | Full filesystem read/write/delete/zip across `/storage/emulated/0` | Restricted All-Files access; arbitrary data exfiltration | **PERMANENTLY EXCLUDED** |
| `READ_MEDIA_IMAGES/VIDEO/AUDIO` | **High** | Silently uploads new DCIM camera photos and gallery batches | Covert media surveillance; Play policy requires Photo Picker for user-selected media | **PERMANENTLY EXCLUDED** |
| `CAMERA`, `RECORD_AUDIO` | **High** | Silent background photo/video capture and microphone eavesdropping | Covert audio/visual surveillance | **PERMANENTLY EXCLUDED** |
| `ACCESS_BACKGROUND_LOCATION`, `ACCESS_FINE_LOCATION` | **High** | Continuous background GPS tracking and automated Settings location toggle | Covert tracking without persistent user-facing justification | **EXCLUDED** |
| `SYSTEM_ALERT_WINDOW` | **High** | Full-screen overlays blocking touch/keys and unconsented popups | Overlay abuse to lock users out of their device | **PERMANENTLY EXCLUDED** |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | **High** | Unattended recording via cached `Parcel` tokens + accessibility auto-click | Bypassing Android's per-session MediaProjection consent | **DEFERRED to Phase 4** (strictly with system consent dialog + visible indicator; no bypass) |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `RECEIVE_BOOT_COMPLETED` | **Medium** | 24/7 hidden/watchdog persistence across reboots | Restricted battery exemption policy; stealth background execution | **EXCLUDED** |
| `INTERNET`, `ACCESS_NETWORK_STATE` | **Low** | Direct HTTP calls with cleartext permitted and unauthenticated relays | Cleartext enabled (`usesCleartextTraffic="true"`), insecure plaintext storage | **RETAINED (HTTPS-ONLY)** via `network_security_config.xml` |
| `POST_NOTIFICATIONS` | **Low** | Persistent service status notification | Required on Android 13+ for visible foreground notifications | **RETAINED (User-Controlled)** for future authorized session visibility |

---

## 2. Clean Manifest Posture (`app/src/main/AndroidManifest.xml`)

The clean `com.tarms.app` manifest declares **only three minimal permissions**:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

Additional hardening in `app/src/main/AndroidManifest.xml`:
- `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `@xml/data_extraction_rules` — Prevents unencrypted cloud/device-transfer extraction of app state and metadata.
- `android:usesCleartextTraffic="false"` — Enforces TLS across all network traffic.
- `android:networkSecurityConfig="@xml/network_security_config"` — Explicitly disables cleartext domains (`cleartextTrafficPermitted="false"`).
- **Zero** exported receivers, **zero** background watchdog jobs, **zero** accessibility services, **zero** device admin receivers, **zero** notification listeners, and **zero** hidden translucent activities.

---

## 3. Data-Flow & Credential Findings

| Weakness in Legacy APK Reference Archive | Remediation in T.A.R.M.S. (`com.tarms.app`) |
| :--- | :--- |
| Plaintext `config.json` and unencrypted `SharedPreferences` | **Eliminated.** Zero hardcoded credentials. User-supplied Telegram Bot credentials are verified over HTTPS before being stored exclusively in an **Android Keystore AES-256-GCM** encrypted vault (`tarms_telegram_vault.bin`). |
| Unauthenticated `ntfy.sh` relay topics derived via `SHA-256` | **Removed completely.** Supports verified HTTPS communication (`getMe` -> `getChat` -> `sendChatAction`) or authenticated HTTPS backend proxy (`TarmsBackendApi`). |
| No fail-closed authorization gate | **`SecurityValidator` & `VerifyPairingSessionUseCase`** reject unverified, expired, or unconsented sessions by default (fail-closed). |
| No log/error secret redaction or audit visibility | **`RedactingHttpLogger`, `SecurityValidator.redactSecrets()`, & `SecurityAuditLogger`** scrub tokens from logs/errors and record verifiable events locally in `AuditLogsScreen`. |

---

## 4. Google Play Policy Compliance Verification

- **App Title:** `"T.A.R.M.S."` (8 characters, no emojis, no promotional claims, no impersonation).
- **Package ID:** `com.tarms.app` (clean, original T.A.R.M.S. package identity).
- **Permissions Minimization:** No broad storage, SMS, call log, contacts, accessibility, or background location permissions.
- **No Dynamic Code Loading (DCL):** No external `.dex`, `.jar`, or `.so` loading.
- **Consent & Transparency:** Explicit multi-step consent charter, visible Telegram setup/disconnect controls, and fail-closed session guards.
