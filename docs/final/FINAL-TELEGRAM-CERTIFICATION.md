# T.A.R.M.S. — Final Telegram Certification

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## Verification Summary

| Capability | Status | Details |
|---|---|---|
| Bot Token + Chat ID Keystore setup | `EXISTING_AND_PRESERVED` | AES-256-GCM vault; no secrets in code or logs |
| Single authoritative polling path (`pollMutex`) | `VERIFIED` | Manual refresh reuses active `TelegramCommandPoller` |
| Private-chat & sender identity authorization | `VERIFIED` | Constant-time `chat.id` + `chat.type == "private"` + `from.id` check |
| Callback query authorization & deduplication | `VERIFIED` | Authorized before answering; bounded `MAX_HANDLED_CALLBACK_IDS = 256` |
| Concurrent duplicate command prevention | `VERIFIED` | Atomic `reserveInFlight` / `releaseInFlight` in `CommandPipeline` (`s15`) |
| Live `/tasks` & `CB_TASKS` task monitor sync | `VERIFIED` | Optional Hilt-injected `TaskMonitoringHub` appends real Goal Plan/Workflow counts |
| HTTP 429 `Retry-After` & exponential backoff | `EXISTING_AND_PRESERVED` | Stops cleanly on HTTP 401/403; bounded `MAX_PENDING_REPLIES = 20` |
| Branded templates & welcome photo derivative | `EXISTING_AND_PRESERVED` | HTML + plain fallback; `tarms_telegram_welcome.jpg` |
| Live Telegram API tests | `SKIPPED_BY_OWNER` | Requires owner production/staging Bot Token |
| BotFather settings changes | `SKIPPED_BY_OWNER` | Excluded per owner directive |
