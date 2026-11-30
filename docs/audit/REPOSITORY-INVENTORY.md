# Repository Inventory Report — T.A.R.M.S.

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`  
**Repository:** `shajeduzzamanenan992008inc/T.A.R.M.S.`  
**Inspection Scope:** Full pre-implementation audit of initial imported repository contents  
**Reference Status:** All artifacts in the **Legacy APK reference archive** are preserved **READ-ONLY** and were **not** executed or compiled.

---

## 1. Executive Summary

Prior to Phase 1 initialization, the repository did **not** contain a buildable Android Studio or Gradle project. There were no `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `app/` module, or unit test sources. Instead, the repository contained the raw output of a JADX APK decompilation (`JADX 1.5.6-overproduction.1`) forming a **Legacy APK reference archive** (`versionCode=12`, `versionName="5.0.0"`).

---

## 2. Root-Level Inventory

| Path | Type | Purpose / Contents | Disposition |
| :--- | :--- | :--- | :--- |
| `.gitignore` | Config | Standard Gradle/Android Studio ignore rules (`.gradle/`, `build/`, `local.properties`, `*.apk`, `*.aab`, `*.keystore`) | Preserved (compatible with Gradle project) |
| `README.md` | Documentation | Minimal 1-line placeholder (`# T.A.R.M.S.`) initially present | Updated with full T.A.R.M.S. documentation |
| `jadx-report.json` | Decompiler Metadata | 147,385-byte JSON report from `JADX 1.5.6-overproduction.1` in the Legacy APK reference archive | Preserved READ-ONLY |
| `resources/` | Decompiled Resources | Extracted manifest, v1 JAR signature metadata (`META-INF/`), and reference `res/` assets | Preserved READ-ONLY |
| `sources/` | Decompiled Java | 24 JADX-reconstructed `.java` files in the Legacy APK reference archive | Preserved READ-ONLY |
| `smali/` | Disassembly | 24 Dalvik `.smali` files in the Legacy APK reference archive | Preserved READ-ONLY |

---

## 3. Legacy Reference Resources Inventory (`resources/`)

| Path | Technical Summary |
| :--- | :--- |
| `resources/AndroidManifest.xml` | Declares `minSdkVersion="24"`, `targetSdkVersion="34"`, `usesCleartextTraffic="true"`, 46 `<uses-permission>` entries, 3 activities, 4 services, and 3 broadcast receivers. |
| `resources/META-INF/ANDROID.RSA`, `ANDROID.SF`, `MANIFEST.MF` | Legacy APK v1 JAR signing artifacts from the decompiled archive. |
| `resources/res/drawable/*.xml` | Legacy vector launcher icon (`108dp x 108dp`), notification status vector (`24dp x 24dp`), and card background shape (`14dp` radius) from the reference archive. |
| `resources/res/layout/activity_main.xml` | Legacy XML layout containing a permission checklist `ScrollView`, a `WebView`, and a floating settings button. |
| `resources/res/values/strings.xml` | Legacy reference string resources for app label and accessibility prompts. |
| `resources/res/values/drawables.xml` | Empty `<resources>` block. |
| `resources/res/values/public.xml` | Decompiled `0x7f...` resource ID mapping table (25 public entries). |
| `resources/res/xml/accessibility_service_config.xml` | Configures `AccessibilityService` with `typeAllMask`, `flagRetrieveInteractiveWindows`, `flagRequestFilterKeyEvents`, `canRetrieveWindowContent="true"`, `canRequestFilterKeyEvents="true"`, `canPerformGestures="true"`, `canTakeScreenshot="true"`. |
| `resources/res/xml/device_admin.xml` | Configures `DeviceAdminReceiver` with `<force-lock/>` policy. |

---

## 4. Legacy Reference Source Summary (`sources/` & `smali/`)

Every Java source file in the Legacy APK reference archive has a 1:1 `.smali` counterpart:

| Functional Area | Role in Legacy APK Reference Archive |
| :--- | :--- |
| **Application Bootstrap** | Installs a global `UncaughtExceptionHandler` writing crash logs to external storage and attempting direct Telegram upload. |
| **Entry & Wrapper Activity** | Renders a permission-onboarding checklist and switches to a disguised full-screen `WebView` once permissions are granted. |
| **Plaintext Configuration** | Stores unencrypted JSON credentials (`config.json`) in internal storage with `.tmp` recovery. |
| **Direct Telegram Client** | Raw `HttpURLConnection` client for `https://api.telegram.org/bot<token>/...` supporting long-polling (`getUpdates`), media, and `setMyCommands`. |
| **Monolithic Bot Service** | 5,676-line foreground `Service` implementing Telegram command parsing, watchdog/heartbeat alarms, wake locks, shell execution, file management, SMS/call/contact queries, location tracking, and media capture. |
| **Watchdog & Boot Receivers** | `JobService` + `BroadcastReceiver` (`BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`) restarting background execution. |
| **Public Pub/Sub Relay** | Multi-device coordination layer over unauthenticated `https://ntfy.sh` topics derived from `SHA-256(token\|userId)`. |
| **Accessibility Automation** | `AccessibilityService` used for auto-clicking consent/location dialogs, key event interception, app blocking, screen scraping, and gesture injection. |
| **Lock & Floating Overlays** | Window overlays (`TYPE_ACCESSIBILITY_OVERLAY` / `TYPE_APPLICATION_OVERLAY`) enforcing screen locks and floating banners. |
| **Device Admin Lock** | `DeviceAdminReceiver` + translucent password prompt gating Device Admin deactivation. |
| **Screen & Media Capture** | Translucent `MediaProjection` prompt activity, MP4 screen recording service (`Parcel` token caching), fallback screenshot-to-video encoder, background `Camera` photo/video classes, and DCIM `ContentObserver`. |
| **SMS & Notification Interceptors** | `NotificationListenerService` and priority-`999` `SMS_RECEIVED` receiver forwarding user data to Telegram. |

---

## 5. Key Conclusion

The Legacy APK reference archive is a monolithic, decompiled Java/XML codebase containing severe security, privacy, and Google Play policy violations alongside outdated Android practices. Per T.A.R.M.S. engineering standards, **none** of the legacy Java/Smali files are compiled or reused; they remain untouched as read-only technical reference while the clean, native Kotlin/Compose **T.A.R.M.S.** application is built under `com.tarms.app`.
