# T.A.R.M.S. — B20.0 Repository Baseline Revalidation

**Timestamp:** 2026-12-21T17:35:25Z  
**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Repository & Version-Control State
- **`.git` directory:** Not present in this container (`ls: cannot access '.git': No such file or directory`). Branch/commit hashes cannot be verified via `git`.
- **Toolchain (`scripts/check-build-versions.sh`):** PASS — Gradle `9.3.1`, AGP `9.0.1`, Kotlin `2.4.21`, JDK `21`, Java compat `17`, Node.js `v22.24.0`.
- **Backend tests (`npm --prefix backend test`):** PASS — `19/19` passed in `1812.8 ms`.
- **Secret scan:** `SECRET_SCAN_CLEAN` across `app/src/main`, `backend/src`, `mini-app`, `docs/ultra`.
- **Official Assets Verified:**
  - `assets/logo.png` (`585 KB`, `1024x1024`, untouched)
  - `assets/tarms-welcome.png` (`771 KB`, `1280x720`, untouched)
  - `app/src/main/res/raw/tarms_telegram_welcome.jpg` (`102 KB`, optimized progressive JPEG derivative)
- **Previous Reports Audited:** All B00–B19 docs present under `docs/ultra/`.

## 2. Known External Blockers
- Live `api.telegram.org` verification requires owner bot token + network access outside automated tests.
- `mini-app/` public HTTPS deployment and `@BotFather` (`/setuserpic`, `/setmenubutton`) require owner action.
- Physical Android device QA (SIM calling/hangup, camera, mic, flashlight, Accessibility gestures) unavailable in this headless build environment.
