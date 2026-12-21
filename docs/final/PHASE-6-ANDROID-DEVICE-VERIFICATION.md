# T.A.R.M.S. — Phase 6 Android Device Verification

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Date:** 2026-12-21  

## 1. Environment Check (Verified)

| Tool / Resource | Status | Output |
|---|---|---|
| `adb` | Present | `/opt/android/sdk/platform-tools/adb` |
| Connected physical devices | **0** | `adb devices -l` returned empty list |
| Android emulator binary | **Absent** | `/opt/android/sdk/emulator: No such file or directory` |
| Android system images | **Absent** | `/opt/android/sdk/system-images: No such file or directory` |

No physical device or emulator testing was fabricated. JVM/Robolectric tests do **not** satisfy real-device runtime verification.

## 2. Feature Verification Matrix (All 22 Items)

For every feature below: Device Model = **N/A (none attached)**, Android Version / API = **N/A**, Permission State = **N/A (runtime device pending)**, Status = **PENDING REAL DEVICE**.

| # | Feature | Code / JVM Status | Real-Device Status | Platform Note |
|---|---|---|---|---|
| 1 | Telegram connection | Unit/Robolectric passed | **PENDING** | Requires real bot token & Chat ID entered on device |
| 2 | Owner Chat ID authorization | Unit/Backend passed | **PENDING** | Verify unauthorized Chat ID rejected live |
| 3 | Bangla command recognition | Unit passed | **PENDING** | Validate with real Telegram UTF-8 messages |
| 4 | Banglish command recognition | Unit/Parity passed | **PENDING** | Validate unseen user phrasing live |
| 5 | English command recognition | Unit passed | **PENDING** | Validate live command dispatch |
| 6 | Offline command execution | Unit/Robolectric passed | **PENDING** | Test with network disabled |
| 7 | Help and command history | Unit/Robolectric/Backend passed | **PENDING** | Confirm UI & pagination on device |
| 8 | Emergency stop | Unit/Robolectric passed | **PENDING** | Confirm instant teardown & revocation |
| 9 | Confirmation-gated disconnect | Unit/Robolectric passed | **PENDING** | Confirm credential erasure dialog |
| 10 | Battery and storage status | Unit/Robolectric passed | **PENDING** | Compare against real device telemetry |
| 11 | Flashlight | Robolectric passed | **PENDING** | Requires real camera flash hardware |
| 12 | Volume | Robolectric passed | **PENDING** | Requires AudioManager hardware verification |
| 13 | Brightness | Robolectric passed | **PENDING** | Requires `WRITE_SETTINGS` grant |
| 14 | Auto rotation | Robolectric passed | **PENDING** | Requires `WRITE_SETTINGS` grant |
| 15 | App launch | Robolectric passed | **PENDING** | Verify with installed target apps |
| 16 | App search and clarification | Unit/Robolectric passed | **PENDING** | Verify `<queries>` visibility on Android 11+ |
| 17 | Play Store installation workflow | Robolectric passed | **PENDING** | Opens Play Store; user confirms install |
| 18 | Uninstall confirmation workflow | Security/Robolectric passed | **PENDING** | Opens system dialog; owner confirms |
| 19 | Device Admin lock workflow | Robolectric passed | **PENDING** | Requires manual Device Admin activation |
| 20 | Accessibility gestures | Robolectric passed | **PENDING** | Requires manual Accessibility enablement |
| 21 | MediaProjection consent | Robolectric passed | **PENDING** | Verify system dialog & Android 14+ single-use token |
| 22 | Screen-sharing start and stop | WebRTC/Backend tests passed | **PENDING** | Verify live frames in `/viewer` + instant stop |

## 3. Required Owner Action

Install `app/build/outputs/apk/debug/app-debug.apk` on a physical Android device (Android 8.0+ / API 26+, recommend Android 14/15/16 for `mediaProjection` single-use verification), execute each row above, and record model, API level, permission state, logs, and pass/fail evidence.
