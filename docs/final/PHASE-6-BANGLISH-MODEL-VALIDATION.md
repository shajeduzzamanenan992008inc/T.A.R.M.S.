# T.A.R.M.S. — Phase 6 Banglish Model Validation

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Date:** 2026-12-21  

## 1. Model Artifact Audited

- File: `scripts/artifacts/banglish_model_v2.json` (`44,074` bytes)
- Model version: `banglish-ngram-lr-v2`
- Labels: `['BANGLISH', 'ENGLISH', 'OTHER']`
- Implementation: pure-Kotlin zero-dependency character 2–4 n-gram multinomial logistic regression (`CharNgramBanglishClassifier.kt` + `BanglishModelWeights.kt`).

## 2. Recorded Split & Evaluation Metrics (from Artifact)

- `near_duplicate_leaks`: `val = 0`, `test = 0`.
- **Validation (`n = 80`):** accuracy `0.875` (`70/80`), macro-F1 `0.8702`
  - `BANGLISH`: precision `0.9063`, recall `0.8788`, F1 `0.8923` (`support = 33`)
  - `ENGLISH`: precision `0.8000`, recall `1.0000`, F1 `0.8889` (`support = 24`)
  - `OTHER`: precision `0.9444`, recall `0.7391`, F1 `0.8293` (`support = 23`)
- **Held-out Test, train-only (`n = 84`):** accuracy `0.9524` (`80/84`), macro-F1 `0.9514`
  - `BANGLISH`: precision `0.9429`, recall `0.9706`, F1 `0.9565` (`support = 34`)
  - `ENGLISH`: precision `0.9259`, recall `1.0000`, F1 `0.9615` (`support = 25`)
  - `OTHER`: precision `1.0000`, recall `0.8800`, F1 `0.9362` (`support = 25`)
- **Held-out Test, train+val (`n = 84`):** accuracy `0.9405` (`79/84`), macro-F1 `0.9401`
  - `BANGLISH`: precision `0.9167`, recall `0.9706`, F1 `0.9429` (`support = 34`)
  - `ENGLISH`: precision `0.9231`, recall `0.9600`, F1 `0.9412` (`support = 25`)
  - `OTHER`: precision `1.0000`, recall `0.8800`, F1 `0.9362` (`support = 25`)

## 3. Python ↔ Kotlin Inference Parity (Verified)

Executed Python inference directly against `scripts/artifacts/banglish_model_v2.json` and compared against `Phase6SecurityAndParityTest` (fixed `res.predictedLabel` → `res.language`; **PASS** in JVM run within `< 0.01` tolerance):

| Input | Label | Probabilities `[BN, EN, OTHER]` |
|---|---|---|
| `bhai torch ta jalao ekhon` | `BANGLISH` | `[0.7880, 0.0350, 0.1770]` |
| `phone er brightness ektu komao` | `BANGLISH` | `[0.7454, 0.1196, 0.1351]` |
| `waifai chalu kore dao bhai` | `BANGLISH` | `[0.7907, 0.0223, 0.1870]` |
| `volume ektu barai dao` | `BANGLISH` | `[0.7425, 0.0815, 0.1760]` |
| `turn off the wifi please` | `ENGLISH` | `[0.0637, 0.8952, 0.0410]` |
| `please check battery status` | `ENGLISH` | `[0.0946, 0.8047, 0.1007]` |
| `hola amigo como estas` | `OTHER` | `[0.2516, 0.0840, 0.6644]` |

Unseen real-world Banglish commands tested:
- `dada flashlight jaliye dao` → `BANGLISH` (`[0.4249, 0.2242, 0.3509]`) — **low confidence (< 0.55 threshold)**, honestly flagged as ambiguous/eligible for fallback.
- `wifi bondo kore dao please` → `BANGLISH` (`[0.8572, 0.0897, 0.0530]`)
- `amar phone er sound koma` → `BANGLISH` (`[0.7105, 0.0947, 0.1948]`)
- `screen share suru koro bhai` → `BANGLISH` (`[0.7215, 0.1290, 0.1494]`)

## 4. Cloud Intelligence Runtime Decision (Phase 6)

- `AppModule.provideCloudIntelligenceConfig()` remains **`enabled = false`** (opt-in disabled by default, zero invented providers or API keys).
- Offline classification and command translation run independently with zero data egress.

## 5. Honest Limitations

- This is a compact starter-dataset character n-gram classifier, **not** a neural LLM and **not** a general Banglish solver.
- No external dataset (e.g., Dakshina) was added in this pass to avoid unverified license/domain drift.
- Unseen phrasings containing rarer spellings (`dada flashlight jaliye dao`) can score below `0.55` confidence.
