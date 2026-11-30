# ADVANCED FEATURE — EXTERNAL BLOCKERS

Everything below is outside the repository's control. Each item lists the exact owner action.

| # | Blocker | Impact | Owner action |
|---|---|---|---|
| 1 | **Android SDK / toolchain absent on this machine** (`ANDROID_SDK_ROOT` unset) | Kotlin edits cannot be compiled or tested here; no APK/lint result | Install Android SDK + JDK 21, then run `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` |
| 2 | **No physical Android device or emulator** | BiometricPrompt, MediaProjection dialog, Keystore TEE, WorkManager timing unverified | Install the debug APK on a device and walk pairing → approval → share → revoke |
| 3 | **TURN relay not deployed** | Real WebRTC media cannot traverse NAT; only signaling + ICE metadata work | Deploy `coturn`, set `TURN_URLS` and `TURN_SHARED_SECRET` |
| 4 | **No native WebRTC binary in the project** | Screen frames are not encoded/transmitted | Add `org.webrtc` dependency and wire the projection surface to a peer connection |
| 5 | **Telegram BotFather token / webhook secret** | Live command center and alert delivery unverified | Create the bot, configure `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, `TELEGRAM_ALLOWED_CHAT_IDS` |
| 6 | **No public HTTPS deployment** | Device pairing with the real backend untested end to end | Deploy `backend/` behind TLS, then call `/v1/ready` |
| 7 | **Release keystore** | `assembleRelease` output is unsigned | Sign with an owner-held keystore (`-Pandroid.injected.signing.*`) |
| 8 | **Recording pipeline unimplemented** | F4 cannot be delivered without encrypted storage + retention design | Decide scope; implement only with encryption-at-rest and audited access |

## Repository work completed despite blockers

- Command history filtering, pagination and secret-safe projection — implemented and tested.
- Five lifecycle/command alerts with preference gating, dedup and redaction — implemented and tested.
- Backend regression suite green (16/16) and version-alignment diagnostic passing.
