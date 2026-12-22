# T.A.R.M.S. — Final GitHub Actions Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-22

## 1. All Five Workflows Audited (`SOURCE-VERIFIED`)

| Workflow | Tabs | Stale `nexora` | `ubuntu-26.04` | `persist-credentials: false` | Explicit `permissions:` | Status |
|---|---|---|---|---|---|---|
| `.github/workflows/android-ci.yml` | No | No | No | Yes | Yes (`contents: read`) | `PASS` |
| `.github/workflows/android-emulator-e2e.yml` | No | No | No | Yes | Yes (`contents: read`) | `PASS` |
| `.github/workflows/android-release.yml` | No | No | No | Yes | Yes (`contents: read`; elevated only in `publish`) | `PASS` |
| `.github/workflows/codeql.yml` | No | No | No | Yes | Yes (job-scoped) | `PASS` |
| `.github/workflows/dependency-graph.yml` | No | No | No | Yes | Yes (`contents: write`) | `PASS` |

## 2. Key Compliance Checks

- **`com.tarms.app` identity:** Confirmed in `android-emulator-e2e.yml` (`APP_ID: com.tarms.app`, `MAIN_ACTIVITY: com.tarms.app/.presentation.MainActivity`).
- **Zero obsolete script references:** Confirmed zero hits for `verify-release-signing.sh`, `security-gate.sh`, `filter-public-assets.mjs`, or `check-executable-sms-refs.mjs`.
- **Release signing & verification:** `android-release.yml` uses exact `TARMS_RELEASE_*` secrets, invokes `:app:verifyReleaseSigningConfig -PrequireSignedRelease=true`, validates certificate expiry, shreds temporary keystore in `if: always()`, and creates draft releases only after digest re-verification.
- **Mini App & build-version checks:** Included in both `android-ci.yml` and `android-release.yml`.
- **Build-version diagnostic (`bash scripts/check-build-versions.sh`):** **PASSED** — Gradle Wrapper `9.3.1`, AGP `9.0.1`, Kotlin `2.4.21`, JDK `21`.
- **Secret printing:** None; secret scan across `.github/` clean.

## 3. Limitations

- Live execution of GitHub Actions runners (including emulator E2E and signed release builds) and git history checks were not run locally (`SKIPPED_BY_OWNER`).
