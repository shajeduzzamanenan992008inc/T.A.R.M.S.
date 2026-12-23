# Owner Action Required — External Deployment, Signing & Live QA

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan

The codebase, SQLite backend service, Telegram gateway, unit/UI test suites, R8 configuration, and documentation are complete inside the repository. The following **external actions** require the repository owner's environment, credentials, and physical hardware:

---

## 1. Deploy Backend Service (`backend/`) Over Public HTTPS

1. Provision a TLS-terminated host (Google Cloud Run, Fly.io, Railway, Render, or VPS behind Caddy/Nginx) running Node.js `22.13+` with persistent disk mounted at `/data`.
2. Configure production secrets in host secret storage (never commit `.env` to Git):
   - `PORT=8443` (or platform `PORT`)
   - `HOST=0.0.0.0`
   - `TARMS_DB_FILE=/data/tarms.db`
   - `TARMS_TOKEN_SECRET=<output of openssl rand -hex 32>`
   - `TELEGRAM_BOT_TOKEN=<live token from @BotFather>`
   - `TELEGRAM_WEBHOOK_SECRET=<output of openssl rand -hex 24>`
   - `TELEGRAM_ALLOWED_CHAT_IDS=<comma-separated numeric operator Chat IDs>`
   - `TARMS_LOG_LEVEL=info`
3. Verify liveness & SQLite readiness:
   - `curl https://api.your-domain.example/v1/health` -> `200 OK`
   - `curl https://api.your-domain.example/v1/ready` -> `200 OK`
4. Register the live Telegram webhook:
   ```bash
   curl -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
     -H "Content-Type: application/json" \
     -d "{\"url\":\"https://api.your-domain.example/v1/telegram/webhook\",\"secret_token\":\"${TELEGRAM_WEBHOOK_SECRET}\"}"
   ```

---

## 2. Generate Production Release Keystore & Sign APK/AAB

1. Create an upload/release keystore in a secure password-managed location outside the repository.
2. Build and sign your release bundle/APK:
   ```bash
   ./gradlew :app:bundleRelease \
     -PTARMS_RELEASE_STORE_FILE=/secure/path/tarms-upload.jks \
     -PTARMS_RELEASE_STORE_PASSWORD="..." \
     -PTARMS_RELEASE_KEY_ALIAS="..." \
     -PTARMS_RELEASE_KEY_PASSWORD="..."
   ```
3. Store GitHub Actions secrets (`ANDROID_UPLOAD_KEYSTORE_BASE64`, `ANDROID_UPLOAD_STORE_PASSWORD`, `ANDROID_UPLOAD_KEY_ALIAS`, `ANDROID_UPLOAD_KEY_PASSWORD`) for `.github/workflows/android-release.yml` automated release artifact publishing.

---

## 3. Run Physical Android Device QA & Store Declarations

1. Install the built APK on physical Android 13–15 hardware (`adb install app/build/outputs/apk/debug/app-debug.apk`).
2. Test end-to-end against your deployed HTTPS backend and real `@BotFather` bot:
   - First-launch Telegram setup & persistent restart auto-login to **Dashboard**.
   - Consent opt-in/opt-out synchronization across **Settings** and **Permissions & Privacy**.
   - Device registration (ECDSA P-256 Keystore), single-use pairing verification, and unpair.
   - Telegram `/diagnostics` operator request -> on-device **Approve / Deny** prompt.
   - User-prompted Guided Screen Share (`MediaProjection`) notification + instant Stop + emergency Revoke.
3. Push changes cleanly after owner review so remote `.github/workflows/android-ci.yml` executes in GitHub Actions, and submit Google Play **Data Safety** & **`mediaProjection` Foreground Service** video declarations if publishing to Play Console.
