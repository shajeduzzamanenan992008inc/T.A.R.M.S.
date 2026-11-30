# Legacy APK Reference Archive — Technical Analysis Report

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`  
**Analyzed Subject:** Legacy APK reference archive (`versionCode=12`, `versionName="5.0.0"`, `minSdk=24`, `targetSdk=34`) — preserved strictly **READ-ONLY** outside the T.A.R.M.S. build.

---

## 1. Reference Application Architecture

The legacy APK reference archive follows an unstructured, tightly coupled procedural Java design:

- **No modular layering or DI:** Orchestration, networking, hardware access, shell commands, and state management reside in static singletons and a single 5,676-line monolithic background service.
- **No lifecycle-aware UI state:** UI uses raw `android.app.Activity` with `findViewById`, `AlertDialog`, and a 3-second `Handler` polling loop reading `public static volatile` fields.
- **Persistence:** Unencrypted `SharedPreferences` and plaintext JSON (`config.json` in `filesDir`) with `.tmp` recovery.
- **Crash handling:** Installs a global `UncaughtExceptionHandler` writing stack traces to shared storage and attempting direct transmission over Telegram.

---

## 2. Reference Screens and Navigation

The legacy APK reference archive defines three activities:

1. **Primary Setup / Wrapper Activity:**
   - Renders a dark `ScrollView` checklist of 9 permission prompts plus a bot status/reconnect card.
   - Once all runtime, background location, overlay, accessibility, notification listener, and broad external-storage permissions are marked granted, switches visibility to a full-screen `WebView` disguise with an overlaid floating settings button.
2. **Translucent Screen-Capture Consent Activity (`Theme.Translucent.NoTitleBar`, `excludeFromRecents="true"`):**
   - Transparent wrapper around `MediaProjectionManager.createScreenCaptureIntent()`.
   - When automated mode is enabled, arms an Accessibility service flag to auto-click system confirmation prompts.
3. **Translucent Uninstall-Obstruction Password Activity (`Theme.Translucent.NoTitleBar`, `excludeFromRecents="true"`):**
   - Programmatic `LinearLayout` prompting for a static PIN (default `"1234"`) when Device Admin deactivation is attempted.

---

## 3. Reference Telegram Integration

- **Direct Client-Side Polling:**
  - Constructs URLs directly with `https://api.telegram.org/bot<BOT_TOKEN>/` inside a monolithic service.
  - Long-polls `getUpdates?timeout=25` on a background thread and registers ~70+ commands via `setMyCommands` across system telemetry, file browsing, shell execution, network scanning, SMS/calls/contacts, camera/mic, screen recording, and device locking.
- **Authorization Model:**
  - Checks incoming messages against a single plaintext user ID string stored in `config.json` and permits runtime mutation of credentials via chat commands.
- **Multi-Device Relay:**
  - Uses unauthenticated public `https://ntfy.sh` pub/sub topics derived from `SHA-256(BOT_TOKEN + "|" + USER_ID)` to elect a hub device and forward commands across devices.

---

## 4. Reference Device Information Functionality

Implemented inside the monolithic background service:

- Reads `Build.MODEL`, OS version, battery level via `ACTION_BATTERY_CHANGED`, RAM via `ActivityManager.getMemoryInfo()`, internal storage via `StatFs`, CPU max frequency from `/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq`, and active network transport via `ConnectivityManager`.
- Also reads sensitive identifiers/state: Wi-Fi scan results, ARP table, SIM/phone numbers (`SubscriptionManager`), installed package list, and running processes.

---

## 5. Reference Permission Declarations

The legacy APK reference archive manifest declares **46 `<uses-permission>` entries**, including:
- **Telephony/SMS/Contacts:** `SEND_SMS`, `READ_SMS`, `RECEIVE_SMS`, `CALL_PHONE`, `READ_PHONE_STATE`, `READ_PHONE_NUMBERS`, `READ_CALL_LOG`, `READ_CONTACTS`.
- **Location:** `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `FOREGROUND_SERVICE_LOCATION`.
- **Media/Sensors:** `CAMERA`, `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`.
- **Broad Storage:** `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VISUAL_USER_SELECTED`.
- **System/Overlay/Persistence:** `SYSTEM_ALERT_WINDOW`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `KILL_BACKGROUND_PROCESSES`, `WAKE_LOCK`, `FOREGROUND_SERVICE` with `specialUse|microphone|camera|location|dataSync` and `mediaProjection`.
- **Special Service Bindings:** `BIND_ACCESSIBILITY_SERVICE`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `BIND_DEVICE_ADMIN`.

---

## 6. Reference Android Services and Receivers

| Reference Component Role | Observed Behavior |
| :--- | :--- |
| **Monolithic Bot Service** | Persistent foreground service with `WakeLock`, `AlarmManager` 15-min heartbeat, 20-sec `Handler` watchdog, `ConnectivityManager.NetworkCallback`, and `onTaskRemoved` self-restart. |
| **Watchdog Job Service** | `JobScheduler` periodic (15-min) and one-shot persisted watchdog restarting the main service. |
| **Boot Receiver** | Restarts background service and reschedules watchdog jobs on boot and package replacement. |
| **Screen Recording Service** | `mediaProjection` foreground service encoding display output to MP4; attempts `Parcel` serialization of the `MediaProjection` consent `Intent` in `SharedPreferences`. |
| **Accessibility Service** | Monitors all accessibility events (`typeAllMask`), filters hardware keys, blocks apps, scrapes screen text, injects tap/swipe/text gestures, auto-clicks system consent/location dialogs, and enforces lock overlays. |
| **Notification Listener** | Intercepts all posted notifications across installed apps and forwards title/text to Telegram. |
| **SMS Receiver** | Priority `999` SMS receiver forwarding incoming SMS messages to Telegram. |
| **Device Admin Receiver** | Blocks Device Admin deactivation via a translucent password prompt and alerts Telegram. |

---

## 7. Security Weaknesses and Outdated Android Practices

1. **Unencrypted Client Token Storage:** Plaintext JSON (`config.json`) and unencrypted `SharedPreferences` expose credentials on device.
2. **Insecure Relay Channel (`ntfy.sh`):** Deriving topic names from `SHA-256(token|userId)` on a public, unauthenticated server allows topic enumeration or command injection with no asymmetric signature verification.
3. **Cleartext Traffic Enabled:** `android:usesCleartextTraffic="true"` permits unencrypted HTTP downgrade/MITM.
4. **Deprecated Hardware APIs:** Legacy capture classes rely on `android.hardware.Camera` (deprecated since API 21) instead of Camera2/CameraX.
5. **Broken Android 14+ MediaProjection Assumptions:** Marshalling a `MediaProjection` consent `Intent` via `Parcel` into `SharedPreferences` is unsupported and blocked on modern Android.
6. **Reflection & Undocumented APIs:** Invokes hidden screenshot interval APIs via reflection.
7. **Weak Uninstall Protection PIN:** Defaults to `"1234"` stored in plaintext `SharedPreferences`.
8. **Code Quality & Concurrency Issues:** Unbounded thread creation, swallowed exceptions, static `Context` references, and XML-based monolithic UI.

---

## 8. Features Redesigned for Legitimate T.A.R.M.S. Remote Support

| Reference Concept | Legitimate T.A.R.M.S. (`com.tarms.app`) Capability |
| :--- | :--- |
| Ad-hoc `config.json` setup | **Verified Keystore Telegram Setup & Expiring Pairing:** Validates format and verifies bot/chat via HTTPS before encrypting secrets with Android Keystore AES-256-GCM, plus `SecureRandom` pairing codes and explicit owner consent. |
| Monolithic status text | **Live Connection & Diagnostics Hub:** Genuine device health (RAM, storage, battery, network) shared only when explicitly consented and paired. |
| Silent crash dumps | **Security & Activity Audit Logs:** Transparent, user-visible, secret-redacted log of pairing, consent, Telegram connection, and security events. |
| Raw permission checklist | **Permissions & Privacy Center:** Clear plain-language explanations, zero-permission alternatives, and user-controlled revocable scopes. |
| Opaque background persistence | **Visible Session Controls:** Explicit active-session banner, instant revocation/disconnect controls, and visible notifications when sessions are active. |

---

## 9. Features Permanently Excluded from T.A.R.M.S.

The following capabilities observed in the legacy APK reference archive are **strictly prohibited** and will **never** be implemented in T.A.R.M.S.:

- **Covert Camera / Microphone Capture**
- **SMS, Call Log, Contacts, & Notification Exfiltration**
- **Automatic Photo Surveillance / Bulk Gallery Upload**
- **Accessibility Service Abuse** (dialog auto-clicking, key filtering, screen scraping, covert gesture injection, app blocking)
- **Unauthorized Device Locking & Uninstall Prevention** (lock overlays and Device Admin deactivation obstruction)
- **Arbitrary Shell & File System Exploitation**
- **App Disguising & Unauthenticated Public Relays** (`WebView` disguise, `ntfy.sh` relay, silent crash exfiltration)
