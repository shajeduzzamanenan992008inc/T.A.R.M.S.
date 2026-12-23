# Known Limitations & Environmental Boundaries — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan

---

## 1. Deliberate Architectural & Policy Exclusions (By Design)

T.A.R.M.S. is strictly a **consent-first, transparent remote support and diagnostics** system. The following capabilities are intentionally excluded and will never be added:
- Covert camera or microphone capture.
- Silent background screen recording or Accessibility-based auto-consent click injection.
- SMS, call-log, contacts, or third-party notification harvesting.
- Arbitrary root/shell execution or Device Admin uninstall-blocking locks.
- Cleartext (`http://`) communications or hardcoded Telegram/backend credentials.

---

## 2. Current Implementation Boundaries

1. **Physical Device & Emulator Verification Pending:**
   - The headless cloud build container has no live Android hardware or ADB emulator attached.
   - Hardware-backed TEE/StrongBox Keystore guarantees, live `MediaProjection` OS capture dialogs on Android 14/15, and real `api.telegram.org` network latency/connectivity must be manually verified by the owner on physical Android hardware.
2. **Backend Deployment Not Hosted by Repository:**
   - The Node.js 22+ + SQLite WAL backend service (`backend/`) is fully implemented and locally tested, **but is not automatically deployed to a public HTTPS cloud domain**.
   - Until deployed behind TLS (`https://`) with valid `TARMS_TOKEN_SECRET`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, and `TELEGRAM_ALLOWED_CHAT_IDS`, remote backend pairing and proxy mode remain offline on external devices.
3. **Production Release Signing Keystore:**
   - `app/build.gradle.kts` builds a functional R8-minified release APK (`assembleRelease`), but distribution signing uses repository-safe external injection properties (`-PTARMS_RELEASE_*` or matching environment variables) rather than committing a private release keystore.
4. **Domain-Specific TLS Certificate Pinning:**
   - `OkHttp` enforces strict HTTPS (`HttpsEnforcementInterceptor` and `network_security_config.xml`), while `CertificatePinner` host leaf/CA pins are intentionally left unpinned until the owner provisions a permanent production API domain.
5. **Guided Screen Share Metadata Sync vs. Video Relay:**
   - `AndroidScreenShareController` + `ScreenShareForegroundService` execute authentic Android `MediaProjection` consent + foreground lifecycle + active/stopped backend state sync (`POST /v1/sessions/:id/screenshare`) with zero disk recording. Real-time WebRTC/TURN frame relay to an external web viewer is outside the scope of the Telegram Bot API and requires an external WebRTC SFU/TURN deployment if added in a future phase.
