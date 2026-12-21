# B23 — Android Release Readiness

- **Timestamp (UTC):** `2026-12-21T18:08:30Z`
- **Application ID / Namespace:** `com.tarms.app`
- **Version:** `versionCode = 1`, `versionName = "1.0.0"`
- **SDK Levels:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`
- **Toolchain:** `Gradle 9.3.1`, `AGP 9.0.1`, `Kotlin 2.4.21`, `JDK 21`, Java compat `17`, `Node v22.24.0` (`bash scripts/check-build-versions.sh` → **PASS**)
- **Git Status:** `.git` absent in container (branch/HEAD hash unavailable; not fabricated).

## Release Fixes Applied in B23

1. **Production HTTP logging disabled:** `app/src/main/java/com/tarms/app/di/AppModule.kt:146` previously used `HttpLoggingInterceptor.Level.BASIC` unconditionally in both debug and release builds. Gated behind `com.tarms.app.BuildConfig.DEBUG` so release builds emit `HttpLoggingInterceptor.Level.NONE`.
2. **R8 Serialization Keep Rules Expanded:** Added keep rules in `app/proguard-rules.pro` for `@Serializable` classes inside `com.tarms.app.command.**`, `com.tarms.app.security.**`, and `com.tarms.app.temporal.**` (previously only `networking.dto`, `navigation`, `intelligence`, `control`, and `domain.model` were covered).

## Release Build & Signing Status

| Item | Status | Evidence |
|---|---|---|
| Release build type (`isMinifyEnabled = true`, `isShrinkResources = true`) | **PASS** | `app/build.gradle.kts:57-67` |
| Unsigned R8 release APK compilation | **PASS** | `app/build/outputs/apk/release/app-release-unsigned.apk` (`50M`, SHA-256 `2f3531d97f8f802186669a20a9f0ec88786c3128b1a9378e75c3699011974d0d`, baseline profiles included) |
| Production signing config check | **BLOCKED (UNSIGNED)** | `./gradlew :app:verifyReleaseSigningConfig --no-daemon` → `RELEASE_SIGNING_STATUS=UNSIGNED (missing: TARMS_RELEASE_STORE_FILE, TARMS_RELEASE_STORE_PASSWORD, TARMS_RELEASE_KEY_ALIAS, TARMS_RELEASE_KEY_PASSWORD)` |
| Android Debug Build (`compile_applet`) | **PASS** | `Build succeeded - the applet is compiled` |
| Android Unit & Robolectric Regression | **PASS** | `53` suites, **`281/281` passed**, `0` failures, `0` errors, `0` skipped (`Dec 21 18:03`) |
| Android Debug Lint | **PASS** | Exit `0`, **`0` Errors, `0` Fatal, `75` Warnings, `1` Hint** |
| R8 Kotlin Metadata Note | **WARNING** | AGP `9.0.1`'s bundled R8 emits Kotlin metadata parsing warnings against `Kotlin 2.4.21`; verify minified runtime serialization flows on a physical device before public release. |

## Owner Actions Required to Sign a Production Release

Do **not** commit keystores or passwords to Git. On a trusted release machine:
1. Supply your production upload keystore (`*.jks` / `*.keystore`) and set these environment variables or Gradle properties:
   - `TARMS_RELEASE_STORE_FILE`
   - `TARMS_RELEASE_STORE_PASSWORD`
   - `TARMS_RELEASE_KEY_ALIAS`
   - `TARMS_RELEASE_KEY_PASSWORD`
2. Run:
   - `./gradlew :app:verifyReleaseSigningConfig -PrequireSignedRelease=true --no-daemon`
   - `./gradlew :app:bundleRelease --no-daemon` (for Google Play AAB) or `./gradlew :app:assembleRelease --no-daemon` (for signed APK).
3. Test the **signed minified release APK** on a physical Android device (API 28+ recommended) before uploading to Play Console internal testing.
