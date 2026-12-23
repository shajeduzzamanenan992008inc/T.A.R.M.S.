# Release & Distribution Guide — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Package / Application ID:** `com.tarms.app`  
**Current Release Version:** `1.0.0` (`versionCode = 1`)  
**SDK Targets:** `minSdk = 26` · `targetSdk = 35` · `compileSdk = 36`  
**Toolchain:** Gradle `9.3.1` · AGP `9.0.1` · Kotlin `2.4.21` · JDK `21`

Related docs: [`PRIVACY_POLICY.md`](../../PRIVACY_POLICY.md) · [`SECURITY.md`](../../SECURITY.md) · [`PLAY-STORE-LISTING.md`](./PLAY-STORE-LISTING.md) · [`GITHUB-PUBLIC-RELEASE-FINAL.md`](./GITHUB-PUBLIC-RELEASE-FINAL.md)

---

## 1. Release Readiness Checklist

Before distributing a production Android build or backend image:

1. **Code & Secrets Hygiene:**
   - Verify `.env`, `backend/*.db`, `.build-outputs/`, and production keystore files are **not** tracked in Git (`.gitignore` excludes them).
   - Confirm zero hardcoded bot tokens, chat IDs, private keys, or internal URLs in `app/`, `backend/`, `mini-app/`, or `.github/`.
   - Confirm `LICENSE` (`TARMS-PANC-1.1`) Section 2.2 excluded legacy reference directories (`jadx-report.json`, `resources/`, `sources/`, `smali/`) remain untouched and are not packaged into the app.
2. **Android Build, R8 & Resource Shrinking Verification:**
   - `isMinifyEnabled = true` and `isShrinkResources = true` are enabled for `release` in `app/build.gradle.kts`.
   - `app/proguard-rules.pro` uses `-dontoptimize` (required alongside `proguard-android-optimize.txt` under AGP `9.0.1` + Kotlin `2.4.21` metadata) with complete keep rules for Kotlin serialization, Retrofit/OkHttp, Hilt, WorkManager, enums, manifest components, and brand/command contracts.
   - `app/src/main/res/raw/keep.xml` protects bundled Telegram welcome PNG, bot avatar JPG, and original brand drawables from resource shrinking.
   - Verify release APK passes `zipalign -c -P 16 4`, `apksigner verify --print-certs`, DEX presence, and SHA-256 checks for `tarms_telegram_welcome_original.png` and `tarms_bot_avatar.jpg`.
3. **Backend Deployment (Optional Self-Hosted Server):**
   - Deploy `backend/Dockerfile` behind TLS (`https://`) with persistent `/data` storage for SQLite (`TARMS_DB_FILE=/data/tarms.db`).
   - Supply runtime secrets (`TARMS_TOKEN_SECRET`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, `TELEGRAM_ALLOWED_CHAT_IDS`).
   - Verify `GET /v1/health` and `GET /v1/ready` return HTTP `200`.
4. **Google Play Policy Alignment:**
   - Zero broad storage (`READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES/VIDEO`), SMS, Call Log, Contacts, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, or DCL.
   - `TarmsAccessibilityService` enforces `canRetrieveWindowContent="false"`, empty `accessibilityEventTypes`, and `canRequestFilterKeyEvents="false"`, backed by an in-app prominent disclosure (`accessibility_disclosure_*`).
   - `TarmsDeviceAdminReceiver` requests `<force-lock />` only (no wipe, password reset, or uninstall lock).
   - `FOREGROUND_SERVICE_MEDIA_PROJECTION` (`ScreenShareForegroundService`, `exported="false"`) triggers strictly on explicit user action with Android OS consent prompt and persistent stoppable notification.
   - Complete Google Play **Data Safety**, **AccessibilityService**, **Foreground Service (`mediaProjection`)**, and **Device Admin** declarations plus demo video using [`PLAY-STORE-LISTING.md`](./PLAY-STORE-LISTING.md).

---

## 2. Production Android Signing (Owner Action Required)

`app/build.gradle.kts` reads release signing credentials exclusively from Gradle properties or environment variables prefixed with `TARMS_RELEASE_*` so production credentials never enter source control.

### Option A — GitHub Actions Release Workflow (Recommended)

Configure these 4 Repository Secrets under **GitHub → Settings → Secrets and variables → Actions**:

| GitHub Secret Name | Description |
| ------------------ | ----------- |
| `ANDROID_UPLOAD_KEYSTORE_BASE64` | Base64-encoded contents of your upload keystore (`.jks`) |
| `ANDROID_UPLOAD_STORE_PASSWORD` | Keystore password |
| `ANDROID_UPLOAD_KEY_ALIAS` | Upload key alias |
| `ANDROID_UPLOAD_KEY_PASSWORD` | Upload key password |

`.github/workflows/android-release.yml` automatically decodes the keystore, exports `TARMS_RELEASE_*`, builds `:app:assembleRelease` and `:app:bundleRelease`, checks 16 KB alignment + signature + DEX + Telegram asset SHA-256 hashes, and publishes release artifacts when triggered by a `v*` tag on `main` (or manual dispatch with `build_mode: signed_release`).

### Option B — Local Signed Build

```bash
export TARMS_RELEASE_STORE_FILE=/secure/path/tarms-upload.jks
export TARMS_RELEASE_STORE_PASSWORD="${KEYSTORE_PASSWORD}"
export TARMS_RELEASE_KEY_ALIAS="${KEY_ALIAS}"
export TARMS_RELEASE_KEY_PASSWORD="${KEY_PASSWORD}"

./gradlew :app:assembleRelease :app:bundleRelease --no-daemon --console=plain
```

Verify the signed release APK with Android SDK build-tools:

```bash
zipalign -c -P 16 4 app/build/outputs/apk/release/app-release.apk
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

---

## 3. Physical Device Verification Checklist (Required Before Public Release)

Because automated Robolectric/JVM suites run in a headless JVM environment, verify the following on physical Android 13–15 hardware using the **signed release APK/AAB** (or Play Internal Testing track) prior to public release:

- Fresh install of `app-release.apk` (verify welcome PNG, bot avatar, adaptive icon, and Cosmic Header render cleanly).
- First launch → **Connect Your Telegram Bot** → real BotFather token + Chat ID verification → app restart auto-login to **Dashboard**.
- Command menu actions, 4-step command lifecycle (`COMMAND_RECEIVED → COMMAND_PROCESSING → EXECUTING → FINAL_RESULT`), and Telegram welcome image/express flow on the **release** build.
- Continuous 24/7 availability behavior, foreground notification visibility, and recovery after network disconnect/reconnect.
- Optional **Accessibility Service** prominent disclosure dialog → Accept → global action test (`Back` / `Home` / `Lock`) → Cancel path.
- Optional **Guided Screen Share** (`MediaProjectionManager.createScreenCaptureIntent()`), Android 14+ persistent notification, and instant **Stop Sharing** / **Disconnect Bot**.
- TalkBack navigation, `48.dp` touch targets, large-font scaling, and tablet/foldable `NavigationRail` responsive layout pass.
