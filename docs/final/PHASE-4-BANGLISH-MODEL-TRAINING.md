# T.A.R.M.S. — Phase 4: Banglish Model Training & Versioning Report

## Model Identity
- **Model version**: `banglish-ngram-lr-v2`
- **Architecture**: Character 2–4 n-gram TF/L2-normalized multinomial logistic regression (`BANGLISH`, `ENGLISH`, `OTHER`; pure Kotlin inference with zero native runtime dependency).
- **Vocabulary size**: `800` character n-grams
- **Trainer script**: `scripts/train_banglish_lid.py`
- **Generated Kotlin weights**: `app/src/main/java/com/tarms/app/intelligence/lid/BanglishModelWeights.kt` (`35 KB`)
- **Exported JSON artifact**: `scripts/artifacts/banglish_model_v2.json` (`44 KB`)

## Dataset Provenance (Honest Disclosure)
- **Training corpus used for v2**: Curated **542-row** starter corpus inside `scripts/train_banglish_lid.py` covering Banglish chat/commands, English commands/chat, and other Latin-script languages (Spanish, French, Hindi/Hinglish, etc.).
- **Dakshina dataset status**: Google's **Dakshina** romanized Bengali dataset is **not** downloaded or bundled in this container environment. `scripts/train_banglish_lid.py` supports `--extra-tsv` so v3 can be retrained on Dakshina when provided externally.
- **License note (for future Dakshina retraining)**: Dakshina is licensed under **CC BY-SA 4.0** (attribution + share-alike required for redistributed derivative weights).

## Deduplication, Splits & Leakage Audit
From the trainer execution (`python3 scripts/train_banglish_lid.py --export-json scripts/artifacts/banglish_model_v2.json`):
- Raw samples: `542`
- After exact + near-duplicate deduplication (Jaccard ≥ 0.88): `541` (`1` removed)
- Stratified split (70% / 15% / 15%): `train = 377`, `val = 80`, `test = 84`
- Near-duplicate leakage audit (Jaccard ≥ 0.85): **`val = 0`**, **`test = 0`**

## Measured Training & Held-Out Results
- **Validation (trained on `train`, `n=80`)**: accuracy `70/80` (**87.5%**), macro-F1 **87.0%**
- **Held-out Test (trained on `train`, `n=84`)**: accuracy `80/84` (**95.2%**), macro-F1 **95.1%**
  - `BANGLISH`: Precision `0.943`, Recall `0.971`, F1 `0.957` (`n=34`)
  - `ENGLISH`: Precision `0.926`, Recall `1.000`, F1 `0.962` (`n=25`)
  - `OTHER`: Precision `1.000`, Recall `0.880`, F1 `0.936` (`n=25`)
  - Confusion matrix (rows = true, cols = pred `[BANGLISH, ENGLISH, OTHER]`):
    - `BANGLISH`: `[33, 1, 0]`
    - `ENGLISH`: `[0, 25, 0]`
    - `OTHER`: `[2, 1, 22]`
- **Final Exported Model (refit on `train+val`, evaluated on held-out `test`, `n=84`)**:
  - Accuracy: `79/84` (**94.0%**), macro-F1 **94.0%**

## Known Model Limitations
- Because the starter corpus is small (`541` deduped examples), out-of-distribution non-English Latin phrases (e.g., `"bonjour comment allez vous"`: `ENGLISH=0.458`, `OTHER=0.423`, `BANGLISH=0.119`) can produce low-confidence predictions. In async mode, `HybridLanguageIdentifier` routes these below-threshold inputs to offline Google ML Kit (`17.0.6`), which supports French and 100+ languages.
- Overlapping Hindi/Hinglish and Banglish vocabulary (e.g., `"bhai"`) narrows margins slightly (e.g., `"kmn aso bhai"`: `BANGLISH=0.565`, `OTHER=0.407`, `ENGLISH=0.028`). `BANGLISH_ACCEPT_THRESHOLD` is set to `0.55f` so clear Banglish leads skip ML Kit (which does not support romanized Bengali `bn-Latn`).
- For production scale, retraining on Dakshina (`bn-Latn`) + real anonymized support logs (with owner consent) is recommended.
