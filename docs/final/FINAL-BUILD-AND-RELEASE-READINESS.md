# T.A.R.M.S. — Final Build & Release Readiness

**Project:** T.A.R.M.S. (`com.tarms.app`, `versionName = "1.0.0"`, `versionCode = 1`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Local Build & Artifact Verification

| Artifact / Check | Status | Details |
|---|---|---|
| Debug Compilation (`compile_applet`) | `VERIFIED` | Build succeeded |
| Debug Lint (`:app:lintDebug`) | `VERIFIED` | `0` Fatal, `0` Errors, `0` Hints, `44` warnings (`OldTargetApi: 1`, `AndroidGradlePluginVersion: 2`, `GradleDependency: 14`, `NewerVersionAvailable: 14`, `ModifierParameter: 11`, `Recycle: 1`, `ObsoleteSdkInt: 1`) |
| Post-Phase-2 Unsigned R8 APK (`:app:assembleRelease`) | `VERIFIED` | `app/build/outputs/apk/release/app-release-unsigned.apk` (`50M`), SHA-256 `f79bca804708f769622206ff926f9f46df4e971cb9e67fb802c94ce465abef3b` |
| Post-Phase-2 Unsigned R8 AAB (`:app:bundleRelease`) | `VERIFIED` | `app/build/outputs/bundle/release/app-release.aab` (`30M`), SHA-256 `1ce107ca1f769d4a00b773a3321a044bc8c8f1e96a54e8dd017b56636e19bdd1` |
| Signing Status in Cloud Container | `SKIPPED_BY_OWNER` | `RELEASE_SIGNING_STATUS=UNSIGNED` — private keystore remains strictly external |
| Mini App Verification | `VERIFIED` | `MINI_APP_VERIFY_PASS (assets=2)` |
| Backend Tests | `VERIFIED` | `20/20` pass |
| Interactive Emulator Click-Through | `NOT_RUN` | Emulator/ADB unavailable in cloud agent container |

## 2. Registered Release Signing Certificate (Public Fingerprints)
- **Owner:** Shajeduzzaman Enan (`enanorg-s`)
- **SHA-256:** `85:1A:2A:3B:FE:63:18:50:6E:5A:32:0F:5E:C6:30:7E:C0:58:0A:42:CC:1F:AB:86:CE:91:BF:E5:1B:1F:BD:A2`
- **SHA-1:** `2B:C7:63:ED:44:CD:0C:27:8C:2C:D4:11:DF:60:55:DF:42:02:B0:74`

## 3. Owner Release Steps (External)
1. Export `TARMS_RELEASE_STORE_FILE`, `TARMS_RELEASE_STORE_PASSWORD`, `TARMS_RELEASE_KEY_ALIAS`, `TARMS_RELEASE_KEY_PASSWORD` outside Git.
2. Run `./gradlew :app:verifyReleaseSigningConfig -PrequireSignedRelease=true && ./gradlew :app:assembleRelease :app:bundleRelease --no-daemon`.
3. Verify cert match via `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`.
4. Complete Play Console Accessibility declaration, demo video, privacy policy URL, BotFather setup, Mini App HTTPS deployment, and physical device QA.
