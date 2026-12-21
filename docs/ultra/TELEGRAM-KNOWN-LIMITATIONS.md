# T.A.R.M.S. — Known Limitations (Phase B19)

1. **Native Telegram chat appearance:** No Telegram bot can override Telegram's native chat bubble colors, wallpaper, or client theme. Full custom visual design lives inside `mini-app/`.
2. **Telegram Mini App hosting:** `mini-app/` is a local scaffold only — **not publicly deployed** and **not linked via `@BotFather`**.
3. **Telegram incoming voice notes:** `TelegramCommandPoller` safely detects `message.voice` and responds honestly with instructions. Downloading and decoding `.ogg/opus` Telegram audio for transcription is not implemented in this local-only build (in-app Android `VoiceIntelligenceController` works separately).
4. **Live Telegram API verification:** Bot API interactions (`sendPhoto`, `editMessageText`, `answerCallbackQuery`, `setMyCommands`, `setMyName`, `setMyDescription`) were verified against `MockWebServer`, **not** live `api.telegram.org` servers with a real bot token.
5. **Physical hardware & telephony:** Direct calling, call termination (`TelecomManager.endCall()`), flashlight, screen lock, microphone, camera, and Accessibility gestures require testing on a physical Android device.
6. **Git metadata:** `.git` is absent in this workspace container, so branch/commit hashes could not be recorded.
7. **No mascot/robot asset:** `assets/` contains only the official Hex-Vault Radar Smartphone **"T"** emblem; no robot mascot exists in the repository.
