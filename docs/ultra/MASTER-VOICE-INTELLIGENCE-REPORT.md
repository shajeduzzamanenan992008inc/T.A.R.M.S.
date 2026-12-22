# T.A.R.M.S. — Master Voice Intelligence Report

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Architecture & Components

| Component | Purpose | Status |
|---|---|---|
| `TelegramVoiceCommandReceiver` | Downloads Telegram voice/audio notes safely after owner auth and sends to an HTTPS-only OpenAI/Whisper-compatible STT endpoint when enabled | `IMPLEMENTED_AND_TESTED` |
| `TelegramVoiceTranscriberConfig` | Explicit configuration; **disabled by default** (`enabled = false`) with zero hardcoded API keys | `EXISTING_AND_PRESERVED` |
| `OkHttpTelegramVoiceTranscriber` | Bounded multipart HTTPS upload with strict timeout, error redaction, and secret-free reporting | `IMPLEMENTED_AND_TESTED` |
| `TelegramCommandPoller` voice path | Owner-gated BEFORE `getFile` or download; supports direct `caption` execution and formatted voice results | `IMPLEMENTED_AND_TESTED` |
| On-device voice UI & TTS/STT screens | Existing Android voice interface preserved untouched | `EXISTING_AND_PRESERVED` |

## 2. Security & Hardening Rules Verified

1. **Owner-First Gate (strengthened in Phase B):** `isAuthorizedMessageSender(msg, ownerChatId)` now rejects non-`private` chats (`group`, `supergroup`, `channel`) and mismatched `msg.from.id` **before** calling `getFile`, downloading audio bytes, or executing captions.
2. **Download Limits:** Strict 60-second duration limit, 2 MB byte limit, bounded streaming read, and path-traversal checks.
3. **Graceful Disabled Mode:** When STT transcription is disabled, the owner receives a clear, honest notice (`voiceNoticesSent` counter) rather than fake transcripts or errors.
4. **Honest Boundaries:** Always-on hardware wake-word detection is `NOT_IMPLEMENTED` (no fake background hotword claim).

## 3. External / Live Gaps

- Live Telegram voice upload/download end-to-end against real Telegram Bot API: `SKIPPED_BY_OWNER`.
- Live external STT provider call with real API key: `NOT_RUN` (disabled by default; tested locally with `MockWebServer`).
- Physical Android microphone/speaker QA: `SKIPPED_BY_OWNER`.
