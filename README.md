# SweepCore — Rootless Android Cleaner, Optimizer & Manager

**SweepCore** is a privacy-first, rootless Android phone cleaner, storage analyzer, bloatware manager, and hardware health monitor built with **Kotlin + Jetpack Compose (Material 3)**, **Shizuku (Wireless ADB)**, and **WorkManager**, designed and audited alongside [**`morluto/rea`**](https://github.com/morluto/rea).

## Features Implemented (v1)

### A. Core Cleaner & Storage Manager
- **Smart Storage Dashboard (Material 3):** Segmented storage donut chart (Apps, Photos, Videos, Audio, Documents, APKs, Archives, Other/System) + Quick Clean cards showing exact reclaimable sizes.
- **Junk & Clutter Scanner:** Obsolete/already-installed `.apk`/`.apks`/`.xapk` detection, zero-byte files, empty directories, `.tmp`/`.log`/`.bak`/`.exo` & thumbnail caches, WhatsApp/Telegram media & statuses, and age-thresholded Screenshots & Downloads.
- **Smart Duplicate & Media Optimizer:** Exact SHA-256 duplicate finder, perceptual **dHash** burst/similar photo grouping, **Laplacian variance** blur detection, mean-luminance dark shot detection, and **JPEG Photo Compressor** with live before/after size preview and **EXIF GPS/camera metadata stripping**.
- **Visual Storage Analyzer:** Interactive Canvas **Treemap** and drill-down Folder Explorer.

### B. Power Cleaner & App Manager (Rootless via Shizuku / Accessibility)
- **Deep App Cache Cleaner:** System-wide `pm trim-caches` via **Shizuku (`13.1.5` AIDL `UserService`)**, plus an optional **Accessibility Service** fallback.
- **Corpse / Leftover Finder:** Cross-references installed packages against `/Android/data`, `/Android/obb`, and `/Android/media` (including Shizuku directory traversal on Android 11+).
- **Rootless Debloater (UAD-ng):** Bundles `uad_lists.json` from Universal Android Debloater Next Generation with safety risk labels (`Recommended`, `Advanced`, `Expert`, `Unsafe`), vendor tags, descriptions, and a **1-tap Restore** log.
- **App Control & Usage Audit:** Sort by Total Size, Cache Size, Least Recently Used, Name, or Target SDK; export APKs to `Downloads/SweepCore/Exports/` and batch-uninstall user apps.

### C. Real Optimizer, Privacy & Automation
- **Hardware & Battery Health Monitor:** Live battery temperature, voltage, current (mA), estimated charging wattage, health, storage free headroom, and thermal throttling status — no fake RAM boosters.
- **Battery & Data Hogs:** Identifies top foreground & network-consuming apps with direct App Info & Battery Restriction shortcuts.
- **Privacy & Permission Hygiene:** Audits apps holding Background/Fine Location, Camera, Microphone, Draw Over Apps, and Usage Access, flagging dormant unused apps.
- **Clipboard & Notification Hygiene:** 1-tap clipboard wipe + quick shortcuts to mute noisy app notification channels.
- **Scheduled Auto-Clean & Safety Whitelist:** Periodic `WorkManager` maintenance, **Dry-Run Preview Mode**, **Global Whitelist Rules**, and a **Grace-Period Trash Bin** with restore.

## Build & Verify

```powershell
$env:JAVA_HOME = "C:\Users\Vinay\.jdks\jdk-17"
.\gradlew.bat testDebugUnitTest assembleDebug
```

### Verify with `morluto/rea`
```powershell
npx -y rea-agents@latest inspect-apk-signature app\build\outputs\apk\debug\app-debug.apk --json
npx -y rea-agents@latest list-adb-devices --json
```
