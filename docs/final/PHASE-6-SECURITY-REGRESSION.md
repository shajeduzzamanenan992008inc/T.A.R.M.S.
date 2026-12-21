# T.A.R.M.S. — Phase 6 Security Regression

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Date:** 2026-12-21  

## 1. Secret Hygiene & BuildConfig Audit

- **Secret regex scan** (`[0-9]{6,15}:[A-Za-z0-9_-]{25,}` across `app/src/main backend/src backend/migrations .github README.md docs`): **`SECRET_SCAN_CLEAN`** (exit `0`).
- **Generated `BuildConfig.java` inspected** (`app/build/generated/source/buildConfig/debug/com/tarms/app/BuildConfig.java`):
  - Contains **only** `DEBUG`, `APPLICATION_ID`, `BUILD_TYPE`, `VERSION_CODE`, `VERSION_NAME`, and `DEFAULT_BACKEND_URL = ""`.
  - **Zero** `TELEGRAM_*` or backend/signing secret fields generated.
- **`AppConfig` defaults:** Verified by `Phase6SecurityAndParityTest` (`telegramBotTokenSecret`, `telegramChatIdSecret`, `telegramAllowedChatIdsSecret` are empty and `isTelegramSecretConfigured == false`).

## 2. Manifest, Transport, Privacy & WebRTC Security Checks

| Invariant | Verified Location | Status |
|---|---|---|
| `android:allowBackup="false"` | `app/src/main/AndroidManifest.xml:36` | **PASS** |
| `android:fullBackupContent="false"` | `app/src/main/AndroidManifest.xml:38` | **PASS** |
| `android:usesCleartextTraffic="false"` | `app/src/main/AndroidManifest.xml:45` | **PASS** |
| `networkSecurityConfig` configured | `app/src/main/AndroidManifest.xml:41` | **PASS** |
| `HttpsEnforcementInterceptor` + `RedactingHttpLogger` | `app/src/main/java/com/tarms/app/di/AppModule.kt:140-148` | **PASS** |
| `foregroundServiceType="mediaProjection"` | `app/src/main/AndroidManifest.xml:60` | **PASS** |
| No hidden capture / single-use consent Intent required | `WebRtcSignalingClient.kt`, `ScreenShareForegroundService.kt` | **PASS** |
| WebRTC frames never sent to AI interpreter or disk | `WebRtcMediaEngine.kt` | **PASS** |
| Authenticated viewer CSP, `no-store`, `X-Frame-Options: DENY`, zero embedded secrets | `backend/src/app.js:166-178`, `backend/src/webrtcViewer.js`, `backend/test/webrtc_viewer.test.js` | **PASS** |
| Signaling enforces active session, `GUIDED_SCREEN_SHARE` scope, `consentGranted === true`, owner access | `backend/src/advancedRoutes.js:1112-1292` | **PASS** |
| Cloud intelligence disabled by default | `app/src/main/java/com/tarms/app/di/AppModule.kt:123-125` | **PASS** |
| Keystore-backed vaults (`KeystoreTelegramCredentialVault`, `KeystoreDeviceAuthVault`) | `app/src/main/java/com/tarms/app/di/AppModule.kt` | **PASS** |
| No shell execution / unauthorized command blocking | Backend test #13 (`19/19` passed) | **PASS** |
| Normal disconnect & owner-controlled uninstall | `OwnerUninstallSecurityTest`, Backend tests #10–#11 | **PASS** |

## 3. Remaining Security Blockers

- **Git history audit:** Unavailable because `.git` is absent in this container.
- **Release signing:** Production release keystore is not supplied (`app-release-unsigned.apk` only).
- **Physical-device security verification:** Confirm Keystore behavior, Accessibility/Device Admin prompts, and `MediaProjection` consent revocation on real Android hardware.
