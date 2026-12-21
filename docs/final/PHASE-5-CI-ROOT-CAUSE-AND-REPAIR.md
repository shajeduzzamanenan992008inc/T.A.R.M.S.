# T.A.R.M.S. — Phase 5 CI Root Cause and Repair

## 1. GitHub Actions Run `50781798600` Access Disclosure

The offline build container has **no `.git` directory and no GitHub API/network access**. Therefore, the remote logs for GitHub Actions run `50781798600` (`https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S./actions/runs/50781798600`) **could not be fetched or inspected directly**. No remote CI log contents are fabricated in this report.

## 2. Local Reproduction of `.github/workflows/android-ci.yml`

Every step defined in `.github/workflows/android-ci.yml` was reproduced locally:

| Workflow Step | Local Command | Exit Code | Verified Result |
|---|---|---|---|
| Version alignment check | `bash scripts/check-build-versions.sh` | `0` | Gradle `9.3.1`, AGP `9.0.1`, Kotlin `2.4.21`, CI JDK `21`, App Java `17` aligned |
| Secret scan | `grep -rnIE ...` | `0` | `SECRET_SCAN_CLEAN` |
| Backend check & tests | `npm --prefix backend run check && npm --prefix backend test` | `0` | `18/18` passed (`0` failed, `0` skipped) |
| Unit & Robolectric tests | `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` | `0` | `43` suites, `215` tests, `0` failed, `0` errors, `0` skipped |
| Debug APK build | `./gradlew :app:assembleDebug --no-daemon --console=plain` | `0` | `app-debug.apk` (`28M`, SHA-256 `97909d4088779422319625cdeb380569364e77501419b14a144f6b9e90181ac2`) |
| Android Lint | `./gradlew :app:lintDebug --no-daemon --console=plain` | `0` | `0` Errors, `58` Warnings, `1` Hint |
| Release APK (R8) | `./gradlew :app:assembleRelease --no-daemon --console=plain` | `0` | `app-release-unsigned.apk` (`7.9M`, SHA-256 `88946d29a8789c9a98f14834eb42a1bb0475842a4724509a96eb15c0d3b1e070`) |

## 3. Defects Found & Fixed During Local Verification

1. **Test Regression on `translationSource` & `needsCloudFallback`**:
   - Phase 5's initial `CommandPipeline` edit caused `Phase4MlKitAndPipelineRobolectricTest` to fail (`expected:<offline-hybrid-v4> but was:<local-deterministic-v3>`). Fixed by mapping default `"local-deterministic-v3"` parser output to `"offline-hybrid-v4"` in `CommandPipeline.kt`.
   - `CommandUnderstandingResult.fromLanguageAndTranslation` unconditionally OR-ed `needsCloudFallback` with LID uncertainty; fixed so explicit caller confidence decisions are honored.
2. **Real Banglish Search Bug**:
   - `"amar phone e app ta search koro"` parsed as `SearchApps("phone e")`. Fixed in `CommandTranslator.parseSearchAppsAction`.
3. **Combined Gradle Task Timeout Risk**:
   - Running `:app:lintDebug :app:assembleRelease` in a single invocation timed out locally (`DEADLINE_EXCEEDED`), compounded by heavy stdout noise from R8 Kotlin metadata warnings. Splitting them succeeded cleanly (`lintDebug`: `2m 22s`, `assembleRelease`: `3m 59s`). Note `android-ci.yml` already runs these tasks as separate steps with `timeout-minutes: 25`.

## 4. Remaining Non-Fatal Build/CI Findings

- **R8 Kotlin Metadata Warnings (`47` occurrences)**: `assembleRelease` emits `WARNING: R8: An error occurred when parsing kotlin metadata.` due to Kotlin `2.4.21` metadata versus AGP `9.0.1`'s bundled R8. Build exits `0` and produces a valid `7.9M` unsigned APK; Kotlin/AGP versions were **not** downgraded to avoid breaking compatibility. Monitor R8/AGP updates and test the R8-minified release APK on a physical device.
- **Lint Warnings (`58` Warnings, `1` Hint; `0` Errors)**: Primarily `GradleDependency` (`14`), `NewerVersionAvailable` (`14`), `UseKtx` (`11`), `ModifierParameter` (`8`), `AndroidGradlePluginVersion` (`2`), `ObsoleteSdkInt` (`2`), `UnusedResources` (`2`), `MonochromeLauncherIcon` (`2`). None are errors or security regressions.
- **Remote CI Status Unverified**: A fresh GitHub Actions run must be triggered after pushing these changes to confirm green status on `ubuntu-latest` runners (this container cannot push or trigger CI).
