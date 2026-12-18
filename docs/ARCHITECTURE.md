# SweepCore Architecture & Branding

## 1. Branding Identity
- **App Name:** **SweepCore** (`com.sweepcore.cleaner`)
- **Positioning:** Honest, rootless Android Storage, App & Health Manager (zero ads, zero trackers, zero placebo RAM killers).
- **Visual System:** Material 3 (Material You optional dynamic color, default **Slate & Emerald Teal** palette with high-contrast semantic tokens for Healthy, Warning, and Danger states) and `22dp` Bento cards.

## 2. Clean Architecture & Package Layout
```
com.sweepcore.cleaner
├── SweepCoreApp.kt                 # AppContainer DI & WorkManager scheduler sync
├── MainActivity.kt                 # Edge-to-edge host & runtime permission launcher
├── Navigation.kt / NavigationKeys  # 5-tab Material 3 NavigationBar + Shizuku dialog
├── core/
│   ├── model/Models.kt             # Immutable domain & UI models
│   ├── worker/ScheduledCleanWorker # Periodic WorkManager safe cleanup + trash purge
│   └── data/
│       ├── Formatters.kt
│       ├── db/SweepCoreDatabase.kt # SQLite: whitelist, trash bin, debloat log, history
│       ├── prefs/SweepCorePreferences.kt # DataStore settings & thresholds
│       ├── shizuku/
│       │   ├── ShizukuBridge.kt    # Shizuku 13.1.5 UserService IPC bridge
│       │   └── SweepShellUserService.kt # AIDL ISweepShellService (UID 2000 ADB)
│       ├── accessibility/
│       │   └── CacheCleanerAccessibilityService.kt # Optional fallback cache cleaner
│       ├── storage/StorageScannerRepository.kt # Category stats, APK/temp/media/corpse scan
│       ├── media/MediaOptimizerRepository.kt   # SHA-256, dHash, blur/dark, EXIF compress, treemap
│       ├── apps/AppManagerRepository.kt        # App inventory, UAD-ng debloater, APK export
│       └── health/DeviceHealthRepository.kt    # Battery/thermal/storage health, privacy & hogs
└── ui/
    ├── SweepCoreViewModel.kt       # Reactive StateFlow + SharedFlow events
    ├── theme/                      # Color, Theme, Typography
    ├── components/                 # Donut chart, Treemap Canvas, Risk badges, Bento cards
    └── screens/                    # Dashboard, Cleaner, MediaAnalyzer, Apps, Optimizer
```

## 3. Rootless Privilege Model
1. **Standard Mode (No PC / No Shizuku):** `StorageStatsManager`, `MediaStore`, `UsageStatsManager`, `StatFs`, `BatteryManager`, All Files Access (`MANAGE_EXTERNAL_STORAGE`), and Trash Bin recovery.
2. **Wireless ADB / Shizuku Mode (`dev.rikka.shizuku:api:13.1.5`):** Binds `SweepShellUserService` via AIDL (`ISweepShellService`) to run UID 2000 ADB-level operations without root:
   - `pm trim-caches` for instant system-wide cache trimming
   - `/Android/data` & `/Android/obb` orphan corpse inspection and cleanup
   - UAD-ng system package disable/uninstall-for-user (`pm disable-user`, `pm uninstall -k --user 0`) and 1-tap restore (`cmd package install-existing`, `pm enable`)
3. **Accessibility Fallback (`CacheCleanerAccessibilityService`):** When Shizuku is inactive and the user explicitly launches a batch cache clean, safely automates navigating App Info -> Storage -> Clear cache (never Clear data).

## 4. Verification & Release Pipeline
- **Automated Testing:** JVM unit tests (`testDebugUnitTest`) validate byte formatting, UAD JSON schema parsing, release tag/changelog comparison, media file MIME/preview classification, and device health scoring; Android instrumented tests (`connectedDebugAndroidTest`) verify runtime UI and navigation across the app.
- **Release Optimization:** Release builds compile with R8 minification, resource shrinking, and display refresh-rate negotiation for 90Hz/120Hz/144Hz devices.
