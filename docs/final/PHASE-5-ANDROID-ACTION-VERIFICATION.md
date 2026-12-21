# T.A.R.M.S. — Phase 5 Android Action Verification Matrix

> **Runtime Testing Disclosure:** This cloud container has **no Android emulator, no ADB, and no physical device**. All statuses below reflect **code inspection + JVM/Robolectric unit tests only**. No physical-device or emulator runtime verification is claimed.

## Status Bucket Definitions

1. **Implemented & Device-Runtime Verified** — Executed and verified on real Android hardware/emulator.
2. **Permission-Dependent (Code Complete, Runtime Pending)** — Real Android API implemented; requires user-granted permission/consent on device.
3. **Settings Fallback (Android Platform Restriction)** — Direct silent toggle blocked by Android API level restrictions; safely opens the corresponding Settings panel.
4. **Partially Implemented** — Partial pipeline/service exists; critical end-to-end runtime pieces are missing.
5. **Not Implemented** — Requested capability has no working runtime implementation yet.
6. **Blocked by Android Platform Restrictions / External Infra** — Requires OS privileges not available to standard Play-compliant apps or external cloud/TURN infrastructure.

## Action Matrix

| Action / Feature | Bucket | Verified Implementation Evidence |
|---|---|---|
| Help / Command History / Repeat / Emergency Stop / Disconnect (confirmation required) | **Implemented (Unit/Robolectric Tested; Device Runtime Pending)** | `CommandTranslator` + `CommandPipeline` + `Phase5UnifiedEngineTest` (`215/215` tests green) |
| Battery / Storage / Device Status Diagnostics | **Implemented (Unit/Robolectric Tested; Device Runtime Pending)** | Android system APIs in `AndroidActionExecutor`; zero private PII read |
| Flashlight / Torch ON & OFF (`flashlight ta jalao`) | **Permission-Dependent (Runtime Pending)** | `CameraManager.setTorchMode`; unit-tested translation & dispatch; hardware flash untested without device |
| Volume Set / Adjust / Mute (`volume ektu barai dao`) | **Permission-Dependent (Runtime Pending)** | `AudioManager`; unit-tested; DND policy may restrict mute on newer Android versions |
| Brightness Set / Adjust (`phone er brightness komao`) | **Permission-Dependent (Runtime Pending)** | Requires `ACTION_MANAGE_WRITE_SETTINGS` user grant on device |
| Auto-Rotation ON/OFF (`auto rotation on kore dao`) | **Permission-Dependent (Runtime Pending)** | Requires `ACTION_MANAGE_WRITE_SETTINGS` user grant on device |
| Wi-Fi ON/OFF (`wifi on koro`, `wi fi chalu koro`) | **Settings Fallback (Android 10+ Restriction)** | Android 10+ prohibits third-party apps from toggling Wi-Fi directly; opens Wi-Fi Settings panel |
| Bluetooth ON/OFF (`bluetooth bondho koro`) | **Settings Fallback / Permission-Dependent (Android 12+)** | Requires `BLUETOOTH_CONNECT` runtime permission and/or Settings panel on Android 13+ |
| App Launch (`open youtube`, `chrome kholo`) | **Implemented (Unit/Robolectric Tested; Device Runtime Pending)** | Play-Policy `<queries>` + `PackageManager.getLaunchIntentForPackage` |
| App Search (`youtube khuje dao`) & Generic Search Clarification (`amar phone e app ta search koro`) | **Implemented (Unit/Robolectric Tested; Device Runtime Pending)** | Fixed in Phase 5 so generic search without an app name returns `CommandAction.Ambiguous` instead of `SearchApps("phone e")` |
| Play Store Install Navigation | **Settings/Intent Fallback (User Consent Required)** | Opens Play Store intent (`market://` / HTTPS); Android prohibits silent Play Store installs |
| App Uninstall Request | **Permission-Dependent / User Consent Required** | Launches system uninstall confirmation dialog with `requiresConfirmation = true`; silent uninstall prohibited |
| Lock Device | **Permission-Dependent (Device Admin Required)** | `TarmsDeviceAdminReceiver` must be explicitly enabled by device owner |
| Back / Home / Recents / Tap / Swipe / Scroll | **Permission-Dependent (Accessibility Service Required)** | `TarmsAccessibilityService` must be explicitly enabled by device owner |
| Screen Share Consent + Ongoing Notification (`MediaProjection` + Stop button) | **Permission-Dependent (Code Complete, Runtime Pending)** | `ScreenShareForegroundService` with `foregroundServiceType="mediaProjection"` |
| **Live WebRTC Screen Video Streaming** | **Blocked / Not Implemented** | **NO** `VirtualDisplay`, **NO** video encoder, **NO** native WebRTC dependency in `app/build.gradle.kts`, and `WebRtcSignalingClient.buildSignalingOfferSdp(...)` builds a static/synthetic SDP (`c=IN IP4 0.0.0.0`). Requires native WebRTC library, live frame capture/encoding, viewer client, and deployed TURN server |
| File Browsing / SMS / Contacts / Call Logs / Gallery / Camera / Mic / GPS Extraction | **Blocked by Privacy Policy (Intentionally Prohibited)** | Explicitly blocked in `CommandTranslator`, `OnDeviceAiCommandTranslator`, and `CommandValidator` |
| Cloud AI Command Fallback | **Partially Implemented (Disabled by Default)** | `CloudCommandIntelligenceProvider` interface + strict schema validation exist, but `AppModule.provideCloudIntelligenceConfig()` is hardcoded `enabled = false` and no runtime opt-in credential UI exists |

## Summary Count

- **Implemented & Device-Runtime Verified:** `0` (no emulator/device available in container)
- **Implemented (JVM/Robolectric Verified, Device Pending) / Permission-Dependent / Settings Fallback:** all core safe command actions
- **Partially Implemented:** Optional cloud AI runtime opt-in UI
- **Not Implemented / Blocked:** Live WebRTC video encoding, native WebRTC peer connection, TURN/viewer deployment
