# Operations & Troubleshooting Guide — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan

---

## 1. Android Build & Local Environment Issues

### Symptom: `gradlew` fails or container complains about SDK path
- **Environment rule:** Do **not** create `local.properties` inside CI/container environments that supply `ANDROID_SDK_ROOT` via environment variables.
- **Verification commands:** Use `gradle :app:testDebugUnitTest --console=plain` inside the container, or `./gradlew` on developer workstations with Android Studio installed.

### Symptom: Build fails with `Unresolved reference` after editing Compose navigation/resources
- Run `gradle :app:compileDebugKotlin --console=plain` to verify generated `R` / Compose resources and check `app/src/main/res/values/strings.xml` for missing keys.

---

## 2. Telegram Connection & Bot Setup Failures

### Symptom: Bot verification fails during **Connect Your Telegram Bot**
- **Check token format:** Must match `<bot_id>:<secret>` with no leading/trailing spaces.
- **Check Chat ID reachability:** The bot must have received `/start` from a direct user chat or belong to the target group/channel.
- **Check TLS / HTTPS:** Non-HTTPS URLs are blocked unconditionally by `HttpsEnforcementInterceptor` and `network_security_config.xml`.

### Symptom: App returns to **Connect Your Telegram Bot** after reinstall or Keystore reset
- **Expected fail-closed behavior:** `android:allowBackup="false"` and Keystore hardware/software isolation invalidate old ciphertext when Keystore keys are absent or corrupted. Re-enter credentials cleanly in setup or switch to **Backend Proxy Mode**.

---

## 3. Pairing & Session Authorization Failures

### Symptom: `UNCONSENTED` or disabled **Generate Pairing Code** / **Start Session** buttons
- Owner consent (`ConsentRecord.isAccepted`) was either not granted or was revoked in **Settings** / **Permissions & Privacy**. Re-accept the charter to unlock device registration and pairing.

### Symptom: `PAIRING_CODE_EXPIRED`, `TOO_MANY_ATTEMPTS`, or `CODE_REPLAYED`
- Pairing codes are strictly **single-use**, bound to a **5-minute TTL**, and locked out after **3 failed verification attempts**. Generate a fresh pairing code and verify before expiration.

### Symptom: `HEARTBEAT_OFFLINE` / `SESSION_EXPIRED` (Clock Skew)
- Heartbeat failures immediately transition the UI to `isAuthorizedByServer = false` (fail-closed) while preserving emergency local **End Session** and **Revoke** buttons.
- Session expiration uses `serverTimeEpochMs` returned by the backend rather than trusting the device's local wall clock.

### Symptom: `SESSION_REVOKED` stops Guided Screen Share immediately
- Server revocation, token refresh `403`, or client consent revocation cancels `ScreenShareCoordinator` / `ScreenShareForegroundService` immediately and closes the session.

---

## 4. Backend Service (`backend/`) Issues

### Symptom: `GET /v1/ready` returns `503 Service Unavailable`
- Inspect `TARMS_DB_FILE` directory permissions (e.g., `/data/tarms.db`) and ensure `backend/migrations/001_initial_schema.sql` is present inside the container image.
- Ensure Node.js `22.13.0+` is installed (`node:sqlite` requires Node 22.13+).

### Symptom: `POST /v1/telegram/webhook` returns `401`
- Verify `X-Telegram-Bot-Api-Secret-Token` matches `TELEGRAM_WEBHOOK_SECRET` configured in the environment.

### Symptom: Operator Telegram command rejected as unauthorized
- Confirm the numeric sender `chat.id` is listed in `TELEGRAM_ALLOWED_CHAT_IDS` (or matches the paired operator chat bound during `/v1/pairing/verify`).
- Watch out for sliding-window rate limiting (`6` commands per `60` seconds per Chat ID by default).
