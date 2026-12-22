# T.A.R.M.S. — Final Performance Audit

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## Resource-Conscious Design Verified

| Area | Control / Bound | Status |
|---|---|---|
| Task Monitor Memory | `MAX_TASKS = 40`, `MAX_TIMELINE_EVENTS = 80` | `VERIFIED` |
| Recovery History Memory | `MAX_RECOVERY_HISTORY = 50` | `VERIFIED` |
| Context Tracker Memory | `MAX_SESSIONS = 8`, `MAX_HISTORY_ENTRIES = 10`, 2-min TTL auto-prune | `VERIFIED` |
| Command Pipeline History & Dedupe | `MAX_HISTORY = 100`, `MAX_REMEMBERED_IDS = 512`, `inFlight*` released in `finally` | `VERIFIED` |
| Telegram Polling & Callbacks | Single `pollMutex` loop, HTTP 429 `Retry-After` up to 120s, exponential backoff, `MAX_HANDLED_CALLBACK_IDS = 256`, `MAX_PENDING_REPLIES = 20` | `VERIFIED` |
| Background Activity & Battery | Zero always-on wake-word listeners; voice cancels on `onHostPause()`; Compose `StateFlow` uses `WhileSubscribed(5_000)` | `EXISTING_AND_PRESERVED` |
| R8 Shrinking & Release Size | `isMinifyEnabled = true`, `isShrinkResources = true` → APK `50M`, AAB `30M` | `VERIFIED` |
| Physical Device CPU/Battery Profiling | Requires physical Android hardware | `SKIPPED_BY_OWNER` |

No speculative premature optimizations were introduced that risked regressions.
