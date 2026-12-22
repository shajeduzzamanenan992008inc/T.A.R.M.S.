# T.A.R.M.S. v1.0.0 — Public Release Readiness (Google Play & GitHub)

**App:** T.A.R.M.S. (`com.tarms.app`, `versionName = 1.0.0`, `versionCode = 1`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Release State:** Unsigned R8 Release Artifacts Verified (`RELEASE_SIGNING_STATUS=UNSIGNED`)

---

## 1. Verified Build & Quality Summary

| Check | Result |
|---|---|
| Android Unit & Robolectric Tests (`:app:testDebugUnitTest`) | **59 suites, 308/308 passed** (`0` failures, `0` errors, `0` skipped) |
| Android Debug Lint (`:app:lintDebug`) | **0 Fatal, 0 Errors, 0 Hints, 44 Warnings** (reduced from 94 warnings + 1 hint) |
| Safe Warnings Resolved | `UseKtx` (37/37), `InlinedApi` (3/3), `UnusedAttribute` (1/1 via `res/xml-v30/`), `SwitchIntDef` (1/1), `MonochromeLauncherIcon` (2/2), `UnusedResources` (2/2, including removing stale unused `tarms_accessibility_config.xml`), `ObsoleteSdkInt` code checks (4/4), `AutoboxingStateCreation` (1/1) |
| Remaining Lint Warnings (intentionally frozen/benign) | `GradleDependency` (14), `NewerVersionAvailable` (14), `AndroidGradlePluginVersion` (2), `OldTargetApi` (1), `ModifierParameter` (11), `ObsoleteSdkInt` on `mipmap-anydpi-v26` folder (1), `Recycle` false positive on Kotlin `.use {}` in `FileManagementController.kt:288` (1) |
| Unsigned R8 Release APK (`:app:assembleRelease`) | **PASS** — `app/build/outputs/apk/release/app-release-unsigned.apk` (50 MB) |
| Unsigned R8 Release AAB (`:app:bundleRelease`) | **PASS** — `app/build/outputs/bundle/release/app-release.aab` (30 MB) |
| Backend Tests (`node --test backend/test/*.test.js`) | **20/20 passed** (`0` fail) |
| Mini App Verifier (`node mini-app/verify.mjs`) | **`MINI_APP_VERIFY_PASS (assets=2)`** |
| Static Secret Scan | **`SECRET_SCAN_CLEAN`** |

### Unsigned Artifact SHA-256 Checksums
- `app-release-unsigned.apk`: `3ab73fb0a29aa13791bee70891260c0ee9fe4abfc0e946edd2e10ab1fba015e3`
- `app-release.aab`: `5b4dcdca895b0a6fcc030915ab92ea65ade726b38ce655ae15db86926073f54d`

---

## 2. Signing the Production Release (Owner Action Required)

### Registered Release Signing Certificate (Public Fingerprints)
- **Owner:** Shajeduzzaman Enan (`enanorg-s`)
- **Application ID:** `com.tarms.app`
- **SHA-256:** `85:1A:2A:3B:FE:63:18:50:6E:5A:32:0F:5E:C6:30:7E:C0:58:0A:42:CC:1F:AB:86:CE:91:BF:E5:1B:1F:BD:A2`
- **SHA-1:** `2B:C7:63:ED:44:CD:0C:27:8C:2C:D4:11:DF:60:55:DF:42:02:B0:74`
- **Keystore / Passwords in Repo:** **None** (public fingerprints only; private keystore and passwords must remain strictly outside Git).
- **Local Artifact Signing Status:** `RELEASE_SIGNING_STATUS=UNSIGNED` (this cloud workspace does not hold the private keystore file or passwords).

Never commit keystores or passwords into Git. Export these four variables locally or in CI secrets:

```bash
export TARMS_RELEASE_STORE_FILE="/secure/path/tarms-upload.jks"
export TARMS_RELEASE_STORE_PASSWORD="<store-password>"
export TARMS_RELEASE_KEY_ALIAS="<key-alias>"
export TARMS_RELEASE_KEY_PASSWORD="<key-password>"

./gradlew :app:verifyReleaseSigningConfig -PrequireSignedRelease=true
./gradlew :app:assembleRelease :app:bundleRelease --no-daemon

# Confirm the signed APK matches the registered SHA-256 / SHA-1 above:
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Note: Keep a secure offline backup of your upload keystore, and verify `debug.keystore` is never used for release.

---

## 3. Google Play Store Release Checklist

- [ ] **App Identity**: `T.A.R.M.S.` (8 chars ≤ 30, no emojis, no promotional buzzwords).
- [ ] **Adaptive + Monochrome Icon**: Verified (`ic_launcher.xml` & `ic_launcher_round.xml` include `ic_launcher_monochrome.xml`).
- [ ] **Prominent Accessibility Disclosure (Implemented)**: `PermissionsPrivacyScreen` now displays an explicit `AccessibilityService` disclosure dialog (`Agree & Open Settings` / `Cancel`) before launching Android Accessibility Settings.
- [ ] **AccessibilityService Console Declaration Text (ready to paste)**:
  > T.A.R.M.S. uses the Android AccessibilityService API strictly to execute explicit, owner-triggered global navigation actions (Back, Home, Recents, Notifications, Quick Settings, Lock Screen) and coordinate gestures (tap, swipe, long press, scroll) sent from the owner's own connected Telegram bot. Optional screenshots on Android 11+ run only on explicit request. Screen content retrieval (`canRetrieveWindowContent="false"`), event reading, and keystroke logging are permanently disabled. A prominent in-app disclosure and consent dialog is shown before opening Accessibility Settings.
- [ ] **Short Demo Video**: Record a short video showing the in-app disclosure dialog → enabling Accessibility → running a remote navigation gesture (Back/Home) for Google Play review.
- [ ] **Permission Justifications**:
  - Zero broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` absent).
  - Zero `QUERY_ALL_PACKAGES` (scoped `<queries>` only).
  - Zero `REQUEST_INSTALL_PACKAGES` / dynamic code loading.
  - Explicit `foregroundServiceType="mediaProjection"` on `ScreenShareForegroundService`.
  - Document `CALL_PHONE`, `ANSWER_PHONE_CALLS`, `CAMERA`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `WRITE_SETTINGS` accurately in Play Console Data Safety & Permissions forms.
- [ ] **Target API Note**: `targetSdk` is currently `35` (frozen for build stability). Confirm the current Google Play Console minimum target API deadline before submitting a new public listing.
- [ ] **Privacy Policy URL**: Host a public HTTPS privacy policy covering Keystore-stored Bot Token/Chat ID, command-only processing, and disabled-by-default cloud/STT features.

---

## 4. GitHub Release Checklist (`v1.0.0`)

- [ ] Inspect `git status` locally (note: `.git` is absent in this cloud workspace).
- [ ] Confirm no `.env`, keystores, bot tokens, or `build/` intermediates are tracked.
- [ ] Tag release: `git tag -a v1.0.0 -m "T.A.R.M.S. v1.0.0"` and push when ready.
- [ ] Upload your **signed** release APK (do NOT publish `app-release-unsigned.apk` as a final user install build) along with its SHA-256 checksum.
- [ ] Suggested release highlights:
  - Single-pipeline Telegram remote control (Bot Token + Owner Chat ID, private-chat & sender-ID hardened, Mutex-serialized polling).
  - Universal App Search, URL launcher, Media/Reels controls, and honest assisted social handoff.
  - Telegram voice/audio command receiver (owner-gated, HTTPS-only STT adapter disabled by default).
  - Deterministic multi-step `GoalPlanningEngine`, sequential `AutomationWorkflowEngine` (Focus Mode, Battery Saver Routine, Evening Quiet Mode), and bounded TTL `ConversationContextTracker`.
  - Android 13+ monochrome adaptive icon, prominent Accessibility disclosure dialog, and API 26–36 compatibility fixes.

---

## 5. External Live Verification Checklist (Owner Credentials)

- [ ] **Live Telegram API**: Test `getMe`, `getUpdates`, reply delivery, edit-in-place menus, unauthorized sender/group rejection, reconnect/backoff, and voice note flow on a staging bot/account.
- [ ] **BotFather**: Configure official display name, description, short description, command menu (`/start`, `/menu`, `/controls`, `/voice`, `/tasks`, `/status`, `/lang`, `/settings`, `/help`), and profile logo.
- [ ] **Mini App HTTPS Hosting**: Deploy `mini-app/` over HTTPS, configure backend `initData` validation endpoint, and verify WebApp theme/viewport/back-button inside Telegram.
- [ ] **Physical Android QA**: Test on real Android devices covering Accessibility disclosure, gestures, API 30+ screenshots, device mode Settings handoffs, media/reels controls, and R8 release APK install/smoke test.
