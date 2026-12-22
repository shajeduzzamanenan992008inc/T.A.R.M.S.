# T.A.R.M.S. — Final Android Control Certification

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## Preserved Android Capabilities

| Capability | Component | Status |
|---|---|---|
| Remote Accessibility Gestures (`Tap`, `Swipe`, `Long Press`, `Scroll`) | `TarmsAccessibilityService` | `EXISTING_AND_PRESERVED` *(Policy restriction `SKIPPED_BY_OWNER`)* |
| Global Navigation (Back, Home, Recents, Notifications, Quick Settings, Lock) | `TarmsAccessibilityService` | `EXISTING_AND_PRESERVED` |
| Prominent In-App Accessibility Disclosure Dialog | `PermissionsPrivacyScreen.kt` | `VERIFIED` |
| Optional API 30+ Screenshots | `res/xml-v30/tarms_accessibility_service.xml` | `EXISTING_AND_PRESERVED` |
| Screen Sharing (`MediaProjection` foreground service) | `ScreenShareForegroundService` | `EXISTING_AND_PRESERVED` |
| Device Modes & Settings Handoffs (Wi-Fi, BT, Battery Saver, Display, Sound) | `DeviceModeController`, `AndroidActionExecutor` | `EXISTING_AND_PRESERVED` |
| Universal App Search, URL/YouTube/Media Controls | `AndroidActionExecutor` | `EXISTING_AND_PRESERVED` |
| Execution Verification | `CommandPipeline` + `s20_executionOutcomeIsReportedHonestlyWithoutFakingSuccess` | `VERIFIED` |
| Physical Device Hardware QA | Requires physical Android device | `SKIPPED_BY_OWNER` |

## Platform Integrity Rules
- `canRetrieveWindowContent="false"` preserved — zero event reading or keystroke logging.
- Zero `QUERY_ALL_PACKAGES`, `READ_EXTERNAL_STORAGE`, or `READ_MEDIA_*` broad permissions.
- Android system confirmations respected across Settings, Lock, Uninstall, and `MediaProjection`.
