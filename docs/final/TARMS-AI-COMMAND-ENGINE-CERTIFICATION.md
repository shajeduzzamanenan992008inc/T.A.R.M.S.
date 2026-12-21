# T.A.R.M.S. — AI Command Engine Certification

**Engine:** `LocalNaturalLanguageCommandTranslator` (`local-deterministic-v3`)  
**Execution Model:** 100% offline, local, deterministic — zero paid external LLM APIs, zero Android `Context`.  
**Privacy Guarantee:** Receives ONLY raw text (`String`) from the already-authorized owner Telegram chat.

---

## 1. Capabilities Implemented & Verified

1. **Normalization:** Leading `/cmd`/`/command` stripping, Bangla numeral conversion (`০-৯` → `0-9`), punctuation folding, repeated-character collapsing (`bluuutooth` → `blutooth`, `ooon` → `on`, `wifiii` → `wifi`).
2. **Banglish Contraction & Phonetic Normalization:** `kro`/`kr` → `koro`, `bndo`/`bnd` → `bondho`, `chlu`/`clu` → `chalu`, `parsant`/`parcent`/`parsent`/`pct` → `percent`, `shere`/`shair` → `share`, `skrin` → `screen`, `foner`/`phoner` → `phone`, `bt` → `bluetooth`, `vol` → `volume`, `brt` → `brightness`.
3. **Fuzzy Matching with Safety Guards:** Bounded Levenshtein matching (distance 1 for length 4–6, distance 2 for length >= 7) with explicit antonym/collision exclusions (`install`/`ইনস্টল` never matches `uninstall`; `rotate`/`rotation` never matches prohibited `location`).
4. **Alias Resolution:** Short aliases (`yt`, `fb`, `wa`, `ig`/`insta`, `tg`, `gm`, `calc`, `cal`, `playstore`, `map`) and Bangla aliases (`ইউটিউব`, `ক্রোম`, `হোয়াটসঅ্যাপ`, `ফেসবুক`, `ক্যালকুলেটর`, `ম্যাপস`, `প্লে স্টোর`).
5. **Named Levels & Relative Adjustments:** `full`/`max` → 100%, `half` → 50%, `min` → 10%, plus relative `up`/`down`/`dim`/`barao`/`komao` for both volume and brightness.
6. **Ambiguity & Confirmation Policy:** Single-word/underspecified commands return `CommandAction.Ambiguous` with English/Bangla clarification prompts (e.g., `"bluetooth"`, `"app ta khuje dao"`). Destructive/uninstall intents set `requiresConfirmation = true` and trigger Android's official owner confirmation dialog.
7. **Contextual Follow-up (`RepeatLastCommand`):** Resolved strictly inside `CommandPipeline` (keeping the translator stateless). Non-destructive eligible actions are repeatable; `RequestUninstallApp`, `Prohibited`, `Ambiguous`, `Unknown`, `Help`, `ShowCommandHistory`, and `EmergencyStop` are never stored as repeatable. `EmergencyStop` clears repeat context immediately.
8. **Strict Structured JSON Output:** `TranslatedCommand.toStructuredJson()` emits validated JSON containing only `intent`, `parameters`, `confidence`, and `requires_confirmation`.

---

## 2. Verified Prompt Test Cases (`MasterCommandEngineTest` + `CommandTranslatorAndPipelineTest`)

| Input | Parsed Intent |
|---|---|
| `blutooth on koro` | `SetBluetooth(true)` |
| `blututh on` / `blututh on kro` / `bluuutooth ooon` | `SetBluetooth(true)` |
| `wifi ta bondho koro` | `SetWifi(false)` |
| `volum 50 parsant` | `SetVolume(50)` |
| `yt open koro` | `OpenApp("youtube")` |
| `screen shere koro` | `StartScreenShare` |
| `foner brightnes komao` | `AdjustBrightness(DOWN)` |
| `torch jalao` | `SetFlashlight(true)` |
| `alo bondho koro` | `SetFlashlight(false)` |
| `আলো ৮০%` | `SetBrightness(80)` |
| `phone er obostha bolo` | `CheckDiagnostics` |
| `youtube khuje dao` | `SearchApps("youtube")` |
| `app ta khuje dao` | `Ambiguous` (requests app name) |
| `play store e whatsapp install korte chai` | `OpenPlayStore("whatsapp")` |
| `facebook uninstall korte chai` | `RequestUninstallApp("facebook")` (`requiresConfirmation = true`) |
| `ager command abar koro` | `RepeatLastCommand` |
| `auto rotate on` / `rotation off` | `SetAutoRotation(true/false)` |
| `permission status` / `connection status` / `command history` / `emergency stop` | Respective operational intents |

**Test Results:** `CommandTranslatorAndPipelineTest` (11/11 passed), `MasterCommandEngineTest` (4/4 passed), `AiCommandTranslatorTest` (5/5 passed), `PrivacyIsolationTest` (3/3 passed).
