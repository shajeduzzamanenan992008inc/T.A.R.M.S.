# T.A.R.M.S. Phase 2 — Memory Intelligence Report

**Project:** T.A.R.M.S. (`com.tarms.app`, v1.0.0)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Enhancements to `ConversationContextTracker` (v2)

All Phase 1 APIs (`recordAction`, `resolveFollowUp`, `snapshotLastAction`, `snapshotHistory`, `clear`, `setMemoryEnabled`, `isMemoryEnabled`, `contextTtlMs`) remain preserved verbatim.

### New Phase 2 Capabilities
- **Session & Task Isolation:** Separate bounded queues per `sessionId` (`MAX_SESSIONS = 8`, `MAX_HISTORY_ENTRIES = 10` per session) with optional `taskId`. Context from one session never leaks into another.
- **Consecutive Deduplication:** Repeated identical actions refresh timestamps instead of bloating history.
- **Relevance Scoring:** `scoreRelevance(entry, queryText)` combines TTL recency and keyword match (`0.0f..1.0f`).
- **Conflict Detection:** `detectConflict(candidate, sessionId)` flags opposite toggle commands within TTL (e.g., turning flashlight OFF right after ON).
- **Safe Persistence & Corrupted JSON Recovery:** `exportSnapshotJson()` emits non-secret structured entries only; `restoreSnapshotJson(raw)` safely rejects malformed/corrupt payloads and clears memory cleanly.
- **Owner Controls & Inspection:** `inspectMemory(sessionId)` powers the live Memory & Context Manager card in `CommandIntelligenceScreen` (toggle on/off + clear session).

## 2. Privacy Guarantees
- Zero storage of passwords, PINs, Bot Tokens, API keys, SMS, contacts, or raw conversation transcripts.
- Disabling memory immediately wipes all sessions.

## 3. Verification
- Covered by `EvolutionEnginesTest` (preserved) and `Phase2IntegrationTest` scenario E (**all PASS**).
