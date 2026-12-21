# T.A.R.M.S. — Phase 6 Android Release Readiness

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Date:** 2026-12-21  

## 1. Build & Artifact Verification

| Artifact | Status | Size | SHA-256 |
|---|---|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | Built & debug-signed (`debugConfig` → `${rootDir}/debug.keystore`) | `70M` | `81b8dc694ac6840a8148a6e18566bbd2b468b068979e3fd792d425d1143389d3` |
| `app/build/outputs/apk/release/app-release-unsigned.apk` | Built (R8 minified + shrunk, **UNSIGNED**) | `50M` | `00fc65e87d8c0c8e3fd47c95d61c9e79fc2bf68609d30a79a0c2106e46ec2359` |

- **Application ID / Version:** `com.tarms.app`, `versionCode = 1`, `versionName = "1.0.0"`, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`.
- **Supported ABIs (verified inside both APKs):** `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`.
- **Size increase vs Phase 5 (`28M`/`7.9M` → `70M`/`50M`):** Driven by genuine bundling of `libjingle_peerconnection_so.so` from `io.getstream:stream-webrtc-android:1.3.10` across all 4 ABIs. Future Play App Bundle (`.aab`) delivery or ABI splits can reduce per-device install size.

## 2. Signing Configuration Audit

- **Debug vs Release separation:**
  - `debug` uses `debugConfig` pointing to `${rootDir}/debug.keystore` (AI Studio container keystore).
  - `release` conditionally activates `signingConfigs.release` **only** when all 4 env/Gradle properties are provided (`TARMS_RELEASE_STORE_FILE`, `TARMS_RELEASE_STORE_PASSWORD`, `TARMS_RELEASE_KEY_ALIAS`, `TARMS_RELEASE_KEY_PASSWORD`) and the keystore file exists.
- **`verifyReleaseSigningConfig` task executed:**
  - Output: `RELEASE_SIGNING_STATUS=UNSIGNED (missing: TARMS_RELEASE_STORE_FILE, TARMS_RELEASE_STORE_PASSWORD, TARMS_RELEASE_KEY_ALIAS, TARMS_RELEASE_KEY_PASSWORD)`.
  - Supports `-PrequireSignedRelease=true` to fail hard when a signed production build is required.
- No production keystore exists in the repository and no credentials were printed or fabricated.

## 3. R8, Kotlin Metadata Warnings & Lint

- **`assembleRelease`:** Exit `0` (`BUILD SUCCESSFUL`). `isMinifyEnabled = true`, `isShrinkResources = true`.
- **R8 Kotlin metadata warnings:** `47` occurrences (`WARNING: R8: An error occurred when parsing kotlin metadata`).
  - **Root cause:** Kotlin `2.4.21` emits metadata newer than the R8 version bundled with AGP `9.0.1`.
  - **Impact:** Release build succeeds; however, R8-minified runtime verification (especially `kotlinx.serialization`, Hilt, and WebRTC JNI callbacks) **must** be smoke-tested on a physical device before distribution.
- **`lintDebug`:** `0` errors, `58` warnings, `1` hint (exit `0`).

## 4. Required Owner Action for Signed Production Release

1. Generate or locate your production upload keystore offline (never commit it to Git).
2. Provide `TARMS_RELEASE_STORE_FILE`, `TARMS_RELEASE_STORE_PASSWORD`, `TARMS_RELEASE_KEY_ALIAS`, and `TARMS_RELEASE_KEY_PASSWORD` via CI secrets or environment variables.
3. Run `./gradlew :app:verifyReleaseSigningConfig :app:assembleRelease -PrequireSignedRelease=true`.
4. Smoke-test the signed release APK on a real Android device, including WebRTC screen share and `kotlinx.serialization` round-trips.
