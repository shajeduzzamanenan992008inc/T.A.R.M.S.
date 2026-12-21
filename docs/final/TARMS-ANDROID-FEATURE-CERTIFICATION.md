# T.A.R.M.S. — Android Feature Certification

**Package:** `com.tarms.app`  
**Certification Scope:** Android source implementation, manifest compliance, JVM unit tests, and Robolectric tests (`sdk = 34`).  
**Hardware / Emulator Status:** Not executed in this container (no ADB/emulator available).

---

## Feature-by-Feature Matrix

| Feature | Direct API / Official Fallback | Required Permission / Consent | Verification Evidence |
|---|---|---|---|
| Bluetooth ON/OFF | Opens `Settings.ACTION_BLUETOOTH_SETTINGS` (API 33+ blocks silent toggle) | Owner tap in Settings | `PermissionAndExecutorRobolectricTest` |
| Wi-Fi ON/OFF | Opens `Settings.Panel.ACTION_WIFI` (API 29+) / `ACTION_WIFI_SETTINGS` | Owner tap in Settings | `PermissionAndExecutorRobolectricTest` |
| Flashlight / Torch ON/OFF | `CameraManager.setTorchMode` (prefers back camera with `FLASH_INFO_AVAILABLE`) | None (no `CAMERA` permission required on API 23+) | `MasterCommandExecutorRobolectricTest` |
| Volume (Media/Ringtone/Notification/Alarm) | `AudioManager.setStreamVolume` / `adjustStreamVolume` | DND policy respected (catches `SecurityException`) | `PermissionAndExecutorRobolectricTest` |
| Brightness (Absolute & Relative) | `Settings.System.SCREEN_BRIGHTNESS` (manual mode + read-back) | `WRITE_SETTINGS` (opens `ACTION_MANAGE_WRITE_SETTINGS` if absent) | `PermissionAndExecutorRobolectricTest`, `MasterCommandExecutorRobolectricTest` |
| Auto-Rotation ON/OFF | `Settings.System.ACCELEROMETER_ROTATION` (read-back) | `WRITE_SETTINGS` | `MasterCommandExecutorRobolectricTest` |
| Screen Timeout | `Settings.System.SCREEN_OFF_TIMEOUT` (15–1800s bounds) | `WRITE_SETTINGS` | `CommandTranslatorAndPipelineTest`, `PermissionAndExecutorRobolectricTest` |
| Mobile Data / Hotspot / Airplane / DND / Dark Mode | Official Android Settings intents with fallbacks | Owner tap in Settings | `MasterCommandExecutorRobolectricTest` |
| List & Search Installed Apps | `PackageManager.queryIntentActivities` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) | Targeted `<queries>` (no `QUERY_ALL_PACKAGES`) | `PermissionAndExecutorRobolectricTest`, `MasterCommandExecutorRobolectricTest` |
| Open App / Details / Permissions | Launch intent / `ACTION_APPLICATION_DETAILS_SETTINGS` | None | `PermissionAndExecutorRobolectricTest` |
| Play Store Install Workflow | `market://details?id=...` or `market://search?q=...` (HTTPS fallback) | Owner tap in Play Store (no silent install) | `MasterCommandExecutorRobolectricTest` |
| Uninstall Workflow | Official `Intent.ACTION_DELETE` confirmation dialog | Physical owner confirmation (no silent uninstall) | `MasterCommandExecutorRobolectricTest` |
| Back / Home / Recents / Shade / Quick Settings | `TarmsAccessibilityService.performGlobalAction` | Owner enables Accessibility Service | `PermissionAndExecutorRobolectricTest` |
| Tap / Swipe / Long Press / Scroll | `AccessibilityService.dispatchGesture` (bounds validated) | Owner enables Accessibility Service | `CommandTranslatorAndPipelineTest`, `PermissionAndExecutorRobolectricTest` |
| Lock Screen | `GLOBAL_ACTION_LOCK_SCREEN` (API 28+) or `DevicePolicyManager.lockNow()` | Accessibility or force-lock Device Admin | `PermissionAndExecutorRobolectricTest` |
| Guided Screen Share | `MediaProjection` + `ScreenShareForegroundService` | Per-session `MediaProjection` consent | `PermissionAndExecutorRobolectricTest` |
| Device Monitoring (Battery, Temp, RAM, Storage, Network, Uptime, Permissions) | `BatteryManager`, `ActivityManager`, `StatFs`, `ConnectivityManager` | Normal install-time only | `MasterCommandExecutorRobolectricTest` |
| Emergency Stop | Stops active screen share and clears repeat command context | Authorized owner Telegram chat | `MasterCommandEngineTest`, `MasterCommandExecutorRobolectricTest` |
| SAF File Management | `AndroidFileManagementController` (user-picked URIs only) | Android Storage Access Framework picker | Preserved & compiled; remote silent access blocked |

---

## Android Platform Restrictions (Never Bypassed)

- No silent Wi-Fi toggle (Android 10+ restriction).
- No silent Bluetooth toggle (Android 13+ restriction).
- No silent Dark Mode / Hotspot / Mobile Data / Airplane Mode toggle.
- No silent APK install or uninstall.
- No silent Accessibility activation or `canRetrieveWindowContent`.
- No silent screen capture (`MediaProjection` consent required every session).
- No root, hidden APIs, or shell execution.
