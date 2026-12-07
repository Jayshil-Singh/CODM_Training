# GOD HADES CODM Offline Training Facility – v3.0

## Advanced Combat Simulator upgrade
- Configurable moving-target patterns: zigzag, horizontal, vertical and random.
- Adjustable target speed and difficulty (difficulty changes target size).
- Hip-fire / ADS precision practice toggle.
- Weapon-specific guided recoil paths for AR, SMG, LMG, shotgun and sniper practice profiles.
- Two-thumb coordination pad: left-thumb movement simulation and right-side target interaction.
- Local Room session history and persistent named sensitivity presets.
- Training progression tiers calculated from completed sessions and overall accuracy.
- MP and BR training tracks; offline runtime, no internet permission and no CODM game modification.

## Build
1. Extract the ZIP and open the project root in Android Studio (the folder containing `settings.gradle.kts`).
2. Use JDK 17 and Android SDK Platform 35.
3. Allow Gradle sync. Internet is needed initially to download build dependencies; the installed application operates offline.
4. Connect your Android phone with USB debugging enabled and press Run.
5. Build APK: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

Windows terminal:
```bat
gradlew.bat assembleDebug
```

## Training guidance
- Begin at low target speed and difficulty. Increase only after accuracy becomes consistent.
- Try all four target movement patterns and switch between hip-fire and ADS drills.
- Select a weapon family in the recoil exercise and follow the displayed guide using a controlled thumb drag.
- The two-thumb coordination exercise separates left-side movement gestures from right-side aim taps.
- Sensitivity profiles are stored locally and must be manually entered into CODM after testing.

## Accuracy and limitations
This is a standalone practice companion, not an in-game simulator. Moving target paths, recoil paths and weapon families are simplified training abstractions; they are not measured or verified CODM weapon recoil data. The app does not connect to CODM, read game state, automate gameplay, or alter game files. Reaction-time intervals are approximate and should not be treated as a certified test. Training progress is an app-defined motivation tier, not an official CODM rank.
