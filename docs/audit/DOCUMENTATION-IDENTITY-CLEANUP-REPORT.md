# Documentation Identity Cleanup Report — T.A.R.M.S.

**Product Name:** T.A.R.M.S.  
**Full Name:** Telegram-based Android Remote Management System  
**Tagline:** Control. Connect. Manage.  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`

---

## 1. Scope & Files Inspected

Every documentation, configuration, source, and metadata file outside the READ-ONLY legacy APK reference archive was inspected:

- `README.md`
- `docs/audit/LEGACY-APK-ANALYSIS.md`
- `docs/audit/IDENTITY-REPLACEMENT-REPORT.md`
- `docs/audit/REPOSITORY-INVENTORY.md`
- `docs/audit/SECURITY-AND-PERMISSION-AUDIT.md`
- `docs/architecture/SYSTEM-ARCHITECTURE.md`
- `docs/architecture/SECURITY-ARCHITECTURE.md`
- `docs/roadmap/PROJECT-ROADMAP.md`
- `docs/telegram/TELEGRAM-BOT-CONNECTION-IMPLEMENTATION.md`
- `docs/telegram/TELEGRAM-BOT-CONNECTION-SECURITY-REPORT.md`
- `docs/phase-2/CONNECTION-RELIABILITY-REPORT.md`
- `docs/phase-2/SECURITY-HARDENING-REPORT.md`
- `docs/phase-2/TEST-AND-BUILD-REPORT.md`
- `app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/` (all source, resource, manifest, and build files)

---

## 2. Outdated Identity References Found & Remediated

Automated case-insensitive pattern searches identified outdated identity strings solely inside `docs/audit/`:

1. **`docs/audit/LEGACY-APK-ANALYSIS.md`**
   - *Found:* Legacy package identifier, legacy app labels/branding strings, legacy web-wrapper product name, legacy receiver/service/activity names containing old branding, and raw credential placeholder strings.
   - *Disposition:* Rewritten to refer neutrally to **"Legacy APK reference archive"** while retaining full technical security/architecture findings and excluded capability classifications.
2. **`docs/audit/IDENTITY-REPLACEMENT-REPORT.md`**
   - *Found:* Quoted legacy branding examples, legacy package identifier, and literal legacy search terms inside the verification command section.
   - *Disposition:* Replaced all quoted legacy product names, package names, and legacy identifiers with neutral functional category descriptions referencing the **Legacy APK reference archive**.
3. **`docs/audit/REPOSITORY-INVENTORY.md`**
   - *Found:* Legacy package identifier, legacy resource label quotes, legacy third-party web wrapper URL/disguise name, and legacy class names.
   - *Disposition:* Replaced with neutral role-based descriptions referencing the **Legacy APK reference archive**, keeping file-level inventory structure clear without reproducing old identities.
4. **`docs/audit/SECURITY-AND-PERMISSION-AUDIT.md`**
   - *Found:* Legacy package identifier and legacy class/impersonation labels.
   - *Disposition:* Replaced with **"Legacy APK reference archive"** neutral descriptions while retaining the full permission risk matrix, clean manifest posture, and Google Play policy verification.
5. **`docs/roadmap/PROJECT-ROADMAP.md`**
   - *Found:* Clean of legacy branding; updated to reflect full official **T.A.R.M.S.** identity metadata (`Control. Connect. Manage.`, `com.tarms.app`, `Founder & Builder: Shajeduzzaman Enan`) and the completed Telegram Bot Connection milestone.

*Already Clean (No Outdated Identity Found):*
- `README.md`
- `docs/architecture/SYSTEM-ARCHITECTURE.md`
- `docs/architecture/SECURITY-ARCHITECTURE.md`
- `docs/telegram/TELEGRAM-BOT-CONNECTION-IMPLEMENTATION.md`
- `docs/telegram/TELEGRAM-BOT-CONNECTION-SECURITY-REPORT.md`
- `docs/phase-2/CONNECTION-RELIABILITY-REPORT.md`
- `docs/phase-2/SECURITY-HARDENING-REPORT.md`
- `docs/phase-2/TEST-AND-BUILD-REPORT.md`
- `app/**`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/**`

---

## 3. Remaining References & Separation Policy

- **Active Application & All Documentation (`app/`, `README.md`, `docs/**`, Gradle configs):** **0** remaining references to any previous product name, developer/publisher identity, branding string, or legacy package name.
- **READ-ONLY Reference Archive (`jadx-report.json`, `resources/`, `sources/`, `smali/`):** Left completely untouched on disk per project policy. These files are excluded from Gradle compilation (`app/`), excluded from `AndroidManifest.xml`, and separated from all public and developer documentation.

---

## 4. Verification Results

After completing all Phase 1 and Phase 2 documentation updates, a repository-wide case-insensitive regex verification scan was executed across `README.md`, `docs/`, `app/`, `build.gradle.kts`, `settings.gradle.kts`, and `gradle/` confirming **zero** matches for any previous identity references or hardcoded credentials.

