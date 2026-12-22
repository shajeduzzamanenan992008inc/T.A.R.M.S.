# T.A.R.M.S. — Original Asset Integrity Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Scope:** Cryptographic SHA-256 verification proving original `assets/logo.png` and `assets/tarms-welcome.png` remain byte-for-byte unchanged across Android, Telegram, and Mini App surfaces.

## 1. Cryptographic SHA-256 Manifest

### Original Master Assets & Exact Byte-for-Byte Copies

| Path | Format / Dimensions | Size | SHA-256 | Role |
|---|---|---|---|---|
| `assets/logo.png` | PNG `1024 × 1024` sRGB | `598,848 bytes` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Canonical master logo (untouched) |
| `mini-app/assets/logo.png` | PNG `1024 × 1024` sRGB | `598,848 bytes` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Mini App logo (exact copy) |
| `app/src/main/res/drawable-nodpi/tarms_original_logo.png` | PNG `1024 × 1024` sRGB | `598,848 bytes` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Android Telegram Setup UI logo (exact copy) |
| `assets/tarms-welcome.png` | PNG `1280 × 720` sRGB | `789,060 bytes` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Canonical master welcome image (untouched) |
| `mini-app/assets/tarms-welcome.png` | PNG `1280 × 720` sRGB | `789,060 bytes` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Mini App welcome banner (exact copy) |
| `app/src/main/res/drawable-nodpi/tarms_original_welcome.png` | PNG `1280 × 720` sRGB | `789,060 bytes` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Android Telegram Setup hero banner (exact copy) |
| `app/src/main/res/raw/tarms_telegram_welcome_original.png` | PNG `1280 × 720` sRGB | `789,060 bytes` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Telegram `sendPhoto` welcome image (exact copy) |

### Separate Format Derivatives & Preserved Legacy Assets

| Path | Format / Dimensions | Size | SHA-256 | Reason / Status |
|---|---|---|---|---|
| `app/src/main/res/raw/tarms_bot_avatar.jpg` | JPEG `640 × 640` sRGB | `112,642 bytes` | `fe73c5946b3e4ccda55ab293cd112a600761fbc78731f83a93120c4b5087df33` | Required JPEG derivative of `assets/logo.png` for Telegram Bot API 9.4 `InputProfilePhotoStatic` |
| `app/src/main/res/raw/tarms_telegram_welcome.jpg` | JPEG `1280 × 720` sRGB | `103,967 bytes` | `cc62979e78d6072f0db4f67860a7825906d996a5af06d41a1d3e17376bfa5a94` | Preserved legacy asset (zero deletions; no longer default welcome payload) |

## 2. Automated Verification Guards

1. **Android JUnit (`OriginalAssetAndBrandingIntegrityTest` — 5/5 passed):**
   - Verifies byte-for-byte SHA-256 equality between `assets/logo.png`, `mini-app/assets/logo.png`, and `app/src/main/res/drawable-nodpi/tarms_original_logo.png`.
   - Verifies byte-for-byte SHA-256 equality between `assets/tarms-welcome.png`, `mini-app/assets/tarms-welcome.png`, `app/src/main/res/drawable-nodpi/tarms_original_welcome.png`, and `app/src/main/res/raw/tarms_telegram_welcome_original.png`.
   - Verifies `tarms_bot_avatar.jpg` matches `BOT_AVATAR_DERIVATIVE_SHA256` and has a valid JPEG header.
   - Verifies Telegram Bot API field length limits, absence of exaggerated autonomous ASI claims, EN/BN/Banglish welcome caption safety, callback completeness, HTML escaping, and non-destructive single-item profile photo retry.
2. **Mini App Node Verifier (`node mini-app/verify.mjs`):**
   - Output: **`MINI_APP_VERIFY_PASS (assets=2, originals_sha256=VERIFIED)`**.
   - Directly hashes `mini-app/assets/*` against `../assets/*` on every CI run.

## 3. Integrity Conclusion

Zero modifications, crops, recolors, compressions, redraws, or overwrites were performed on `assets/logo.png` or `assets/tarms-welcome.png`. Both files are cryptographically proven identical across all active surfaces, while the single JPEG derivative (`tarms_bot_avatar.jpg`) exists strictly to satisfy Telegram Bot API 9.4's JPEG-only requirement for `setMyProfilePhoto`.
