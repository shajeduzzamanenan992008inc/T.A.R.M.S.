# T.A.R.M.S. Production Readiness & External Boundaries

## 1. Repository-Level Engineering Completeness vs Production Operations
Repository code, database migrations, Android UI/ViewModels/WorkManager scheduling, security controls, and automated tests are verified against local Node `node:test`, `MockWebServer`, and Robolectric JVM test runners. Deploying T.A.R.M.S. as a live multi-user internet service remains an **owner-operated external boundary**.

## 2. Verified Locally in Repository
- **Database & Persistence**: SQLite WAL mode with migrations `001_init.sql`, `002_device_ownership_and_uninstall.sql`, and `003_advanced_features.sql`, plus `VACUUM INTO` verified snapshots (`backupCli.js`).
- **Security Controls**: ECDSA P-256 Android Keystore device identity, AES-256-GCM vaults, RFC 6238 TOTP 2FA with backup codes & lockout, Android `BiometricPrompt` gate, single-use Telegram `cb_<nonce>` tokens, canonical JSON Ed25519 report signatures, and secret redaction.
- **Play Policy & Privacy**: No `QUERY_ALL_PACKAGES`; consented `ACTION_MAIN`/`CATEGORY_LAUNCHER` `<queries>` only; no covert capture, Accessibility abuse, or arbitrary shell execution.
- **CI/Toolchain Alignment**: `scripts/check-build-versions.sh` confirms alignment between `gradle-wrapper.properties`, `libs.versions.toml`, and `.github/workflows/android-ci.yml`.

## 3. External Prerequisites / Owner Actions Before Live Production
1. **TLS Reverse Proxy & Domain Hosting**: Terminate HTTPS (Let's Encrypt / cloud load balancer) in front of the Node.js `22.13+` backend with `TARMS_BACKEND_URL` configured for the Android build.
2. **Environment Secrets Provisioning**: Set `TARMS_TOKEN_SECRET`, `TARMS_ADMIN_API_SECRET`, `TARMS_TELEGRAM_BOT_TOKEN`, `TARMS_TELEGRAM_WEBHOOK_SECRET`, and `TARMS_TURN_SHARED_SECRET` outside source control.
3. **Live Telegram BotFather & Webhook Registration**: Create a production bot token, configure webhook endpoint (`POST /v1/telegram/webhook` with secret header) or poller mode, and verify `allowedChatIds`.
4. **External WebRTC Media Stack (`F1` / `F4`)**:
   - Provision a production `coturn` / TURN relay server and populate `TARMS_TURN_URLS` + `TARMS_TURN_SHARED_SECRET`.
   - Integrate a native `org.webrtc` PeerConnection artifact into `app/` if full live remote P2P video streaming and consent-based recording (`F4`) are required beyond the current SDP/ICE signaling + local `MediaProjection` controls.
5. **Release Keystore & Physical Device QA**: Sign release builds with the production upload/release keystore and verify `BiometricPrompt`, `MediaProjection`, WorkManager constraints, and battery optimization behavior on physical Android hardware.
