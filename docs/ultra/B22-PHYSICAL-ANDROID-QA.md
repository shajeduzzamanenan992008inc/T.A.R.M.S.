# B22 — Physical Android Device QA

- **Timestamp (UTC):** `2026-12-21T17:56:40Z`
- **Package:** `com.tarms.app`
- **Toolchain:** `bash scripts/check-build-versions.sh` → **PASS** (`Gradle 9.3.1`, `AGP 9.0.1`, `Kotlin 2.4.21`, `JDK 21`, Java compat `17`, Node `v22.24.0`)

## Environment Distinction (Honest Reporting)

| Test Layer | Available in Container | Status | Evidence |
|---|---|---|---|
| Local JVM Unit Tests | Yes | **PASS** | Part of `:app:testDebugUnitTest --no-daemon --rerun-tasks` |
| Robolectric Simulated Android Tests | Yes | **PASS** | **`53` suites, `281/281` passed**, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESSFUL in 3m 55s`) |
| Android Emulator | No | **NOT APPLICABLE** | Not available in cloud build container |
| Physical Android Device (`adb devices`) | No (`0` devices attached) | **NOT VERIFIED / BLOCKED** | `adb devices` returned empty list |

## Feature QA Matrix (Robolectric vs. Physical Device)

| Feature | JVM / Robolectric | Physical Device | Notes |
|---|---|---|---|
| Application startup & splash animation | **PASS** | **NOT VERIFIED** | Verify smooth 5s startup/shutdown on real GPU |
| Telegram two-field connection (Bot Token + Chat ID) | **PASS** | **NOT VERIFIED** | Verify encrypted vault persistence across reboot |
| Command processing (EN / Bangla / Banglish) | **PASS** | **NOT VERIFIED** | Verify Bangla font rendering & IME keyboard |
| Runtime permission flows | **PASS** | **NOT VERIFIED** | Verify grant/deny/permanently-denied OS dialogs |
| Wi-Fi & Bluetooth settings navigation | **PASS** | **NOT VERIFIED** | Verify OS panel intents on target OEM skins |
| Front & back camera / flashlight | **PASS** | **NOT VERIFIED** | Requires real camera sensor/torch hardware |
| Microphone & voice recognition/TTS | **PASS** | **NOT VERIFIED** | Requires real mic + Google Speech Services |
| Accessibility Service & gestures | **PASS** | **NOT VERIFIED** | Verify OEM background-kill exemptions |
| Screenshot / screen share workflow | **PASS** | **NOT VERIFIED** | Verify `MediaProjection` consent dialog |
| SMS & Telephony (dial/end-call, USSD block) | **PASS** | **NOT VERIFIED** | Only run with explicit owner authorization; API 28+ needed for `TelecomManager.endCall()` |
| Reduced motion & TalkBack | **PARTIAL** (code verified) | **NOT VERIFIED** | Verify system animation scale `0x` and screen reader focus |

## Physical-Device Safety Protocol (For Operator)

1. Use an approved test device running Android 9 (API 28+) or newer.
2. Do **not** place real calls, send real SMS messages, access private contacts, or toggle critical connectivity without explicit owner authorization.
3. Record pass/fail per row with Android version, OEM skin, and redacted screenshots (no tokens, chat IDs, phone numbers, or personal messages).
