# Release & Distribution Guide — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Package / Application ID:** `com.tarms.app`  
**Current Release Version:** `1.0.0` (`versionCode = 1`)

---

## 1. Release Readiness Checklist

Before distributing a production Android build or backend image:

1. **Code & Secrets Hygiene:**
   - Verify `.env` and production keystore files are **not** tracked in Git (`.gitignore` excludes keystores, `.env`, backend SQLite DBs, and build artifacts).
   - Confirm zero hardcoded bot tokens, chat IDs, private keys, or internal URLs in `app/`, `backend/`, or `.github/`.
2. **Android Build & R8 Verification:**
   - `minifyEnabled = true` and `shrinkResources = true` are enabled for `release` in `app/build.gradle.kts`.
   - `app/proguard-rules.pro` keeps `ScreenShareForegroundService`, Kotlin Serialization serializers, and Retrofit/OkHttp contracts.
3. **Backend Deployment:**
   - Deploy `backend/Dockerfile` behind TLS (`https://`) with persistent `/data` storage for SQLite (`TARMS_DB_FILE=/data/tarms.db`).
   - Supply runtime secrets (`TARMS_TOKEN_SECRET`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, `TELEGRAM_ALLOWED_CHAT_IDS`).
   - Verify `GET /v1/health` and `GET /v1/ready` return HTTP `200`.
4. **Google Play Policy Alignment:**
   - Zero broad storage (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES/VIDEO`), SMS, Call Log, Contacts, or Accessibility permissions.
   - `FOREGROUND_SERVICE_MEDIA_PROJECTION` strictly triggers only on explicit user action with Android OS consent prompt and persistent foreground notification.
   - Complete Google Play **Data Safety** and **Foreground Service (`mediaProjection`) video declaration** in Play Console prior to store submission.

---

## 2. Production Android Signing (Owner Action Required)

`app/build.gradle.kts` ships only with the standard repository debug signing configuration so release credentials never enter source control.

To sign a production release APK/AAB locally or in CI secrets:

1. Generate or locate your upload keystore (`tarms-upload.jks`) in a secure secret store (never commit to the repo).
2. Export signing environment variables or pass Gradle signing properties at build time:
   ```bash
   ./gradlew :app:bundleRelease \
     -Pandroid.injected.signing.store.file=/secure/path/tarms-upload.jks \
     -Pandroid.injected.signing.store.password="${KEYSTORE_PASSWORD}" \
     -Pandroid.injected.signing.key.alias="${KEY_ALIAS}" \
     -Pandroid.injected.signing.key.password="${KEY_PASSWORD}"
   ```
3. Verify the signed output with `apksigner` from Android SDK build-tools:
   ```bash
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```

---

## 3. Physical Device Verification Checklist (Required Before Public Release)

Because automated Robolectric/JVM suites run in a headless JVM environment, verify the following on physical Android 13–15 hardware prior to distribution:
- First launch -> **Connect Your Telegram Bot** -> real bot token + Chat ID verification -> app restart auto-login to **Dashboard**.
- Android Keystore ECDSA P-256 device registration & pairing code round-trip against live HTTPS backend.
- Telegram `/diagnostics` operator request -> Android **Approve / Deny** prompt -> live Telegram diagnostic summary reply.
- Guided Screen Share (`MediaProjectionManager.createScreenCaptureIntent()`), Android 14+ foreground service notification, and instant Stop / emergency Revoke termination.
- TalkBack navigation and large-font/foldable/tablet `NavigationRail` responsive layout pass.
