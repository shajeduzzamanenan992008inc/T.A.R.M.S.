# T.A.R.M.S. — Final Memory & Context Certification

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## `ConversationContextTracker` (v2) Audit

| Property | Verified Behavior | Status |
|---|---|---|
| Session & Task Isolation | Separate bounded queues (`MAX_SESSIONS = 8`, `MAX_HISTORY_ENTRIES = 10`) | `VERIFIED` |
| TTL Expiration | Default 2-minute TTL; auto-pruned on read/write (`s08_contextExpiresCleanlyAfterTtl`) | `VERIFIED` |
| Follow-Up Resolution | Self-correction, relative adjustments, bare toggles, numeric values, **and** 3-token pronoun cues (`"turn it off"`, `"eta bondho koro"`) | `VERIFIED` (`s07`) |
| Conflict Detection | Opposite toggle warnings scoped per `sessionId` | `VERIFIED` |
| Deduplication & Safe JSON | Consecutive duplicate refresh; malformed JSON fails closed & clears memory | `VERIFIED` |
| Owner Inspection & Clearing | Exposed in `CommandIntelligenceScreen` (toggle on/off wipes immediately + manual clear) | `VERIFIED` |
| Secret Exclusion | Zero Bot Tokens, API keys, passwords, PINs, SMS, contacts, or raw transcripts stored | `VERIFIED` |
