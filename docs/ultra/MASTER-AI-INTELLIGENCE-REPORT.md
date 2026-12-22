# T.A.R.M.S. — Master AI Intelligence Report

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Honest Scope Statement

T.A.R.M.S. uses a **deterministic local natural-language engine** paired with an **optional, disabled-by-default cloud intelligence interface** (`CloudCommandIntelligenceProvider`) and a **deterministic multi-step `GoalPlanningEngine`**. It is **not** AGI/ASI and never claims autonomous self-modification or unrestricted background decision-making.

## 2. Capability Matrix

| Capability | Module | Status |
|---|---|---|
| Multilingual EN / Bangla / Banglish command parsing | `LocalNaturalLanguageCommandTranslator`, `HybridLanguageIdentifier` | `EXISTING_AND_PRESERVED` |
| Universal Open App & Search with local/personal-data guards | `CommandTranslator` (`step 0c`), `CommandValidator` | `IMPLEMENTED_AND_TESTED` |
| URL, Media/Reels Control & Social Assisted Handoff parsing | `CommandTranslator` (`step 0c`/`0d`), `CommandValidator` | `IMPLEMENTED_AND_TESTED` |
| Spelling/phonetic tolerance & Banglish numerals | `HybridSpellingCorrector`, `CommandTranslator` | `EXISTING_AND_PRESERVED` |
| Deterministic multi-step goal decomposition & dependency ordering | `GoalPlanningEngine` | `IMPLEMENTED_AND_TESTED` |
| Priority classification, confirmation flagging & recovery hints | `GoalPlanningEngine` | `IMPLEMENTED_AND_TESTED` |
| Explainable step-by-step planning trace | `GoalPlanningEngine` | `IMPLEMENTED_AND_TESTED` |
| Bounded TTL conversation context & short follow-ups | `ConversationContextTracker` | `IMPLEMENTED_AND_TESTED` |
| User memory enable/disable toggle & instant clear | `ConversationContextTracker` | `IMPLEMENTED_AND_TESTED` |
| Optional cloud fallback interface (disabled by default) | `CloudCommandIntelligenceProvider` | `EXISTING_AND_PRESERVED` |

## 3. Safety & Privacy Guarantees

- Only command text enters translation; no SMS, contacts, call logs, photos, files, tokens, or diagnostics are passed to `CommandTranslator` or `GoalPlanningEngine`.
- Every step planned by `GoalPlanningEngine` is validated through fail-closed `CommandValidator.validateAction(...)`.
- High-impact steps (`LockDevice`, `Disconnect`, `MakePhoneCall`, `EndPhoneCall`, `RequestUninstallApp`, `SocialPlatformAction`) are explicitly marked `requiresConfirmation = true`.
- Prohibited requests (e.g., reading SMS) block the overall plan (`overallExecutable = false`) and provide an actionable recovery hint.
- Context memory stores at most `10` structured `CommandAction` entries, expires after `120_000L` ms by default, clears on ambiguity/stop/disconnect, and clears immediately when disabled.

## 4. Verification Status

- Unit tests: `EvolutionEnginesTest` (covering compound goal decomposition, prohibited step blocking, confirmation flags, and bounded TTL memory toggle/expiration).
- Real cloud LLM live API calls: `NOT_IMPLEMENTED` / disabled by default to prevent secret exposure or unapproved billing.
