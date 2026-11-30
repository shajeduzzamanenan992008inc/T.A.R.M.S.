# T.A.R.M.S. Resource & APK Size Optimization Report

## 1. Visual Asset Compression Results

| Asset | Source File & Size | Optimized Android Drawable & Size | Reduction |
| :--- | :--- | :--- | :---: |
| Hero Brand Banner | `assets/banner.png` (`2560×800`, 1.33 MiB) | `res/drawable-nodpi/tarms_hero_banner.webp` (`960×300`, 35 KiB) | **-97.4%** |
| Brand Emblem | `assets/logo.png` (`1024×1024`, 585 KiB) | `res/drawable-nodpi/tarms_logo_emblem.webp` (`384×384`, 27 KiB) | **-95.4%** |
| Brand Wordmark | `assets/logo-wordmark.png` (`1560×500`, 297 KiB) | `res/drawable-nodpi/tarms_logo_wordmark.webp` (`780×250`, 32 KiB) | **-89.2%** |
| Duplicate Header SVG | `assets/mnt_user-data_outputs_tarms-assets_assets_headers_features.svg` | Removed unused duplicate | **100%** |

- **Total bundled `drawable-nodpi/` payload:** **94 KiB** (down from 2.22 MiB source PNGs).
- **Mipmap density fallback icons (`ic_launcher.png` & `ic_launcher_round.png`):** `mdpi` (`11 KiB`), `hdpi` (`20 KiB`), `xhdpi` (`31 KiB`), `xxhdpi` (`58 KiB`), `xxxhdpi` (`89 KiB`), `anydpi-v26` (`1.0 KiB`).

## 2. Build & Footprint Verification

- **`isMinifyEnabled = true` & `isShrinkResources = true`** verified active on release builds.
- **No bloated animation/media libraries added:** Custom `Canvas` animations (`TarmsAnimatedEmblem`, `TarmsRadarSweep`, `TarmsTelegramBridgeVisual`, `TarmsPulseDivider`) replaced SVG SMIL animations with zero extra Gradle dependencies.
- **Release APK (`app-release-unsigned.apk`):** **2.2 MiB** (`2.2M`).
- **Debug APK (`app-debug.apk`):** **20 MiB** (`20M`).
