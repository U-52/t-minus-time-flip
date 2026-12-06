# T-Minus 1.2 — floating chip and Game sync

## Set up by hand

1. Install the APK (Android 8+). If an older debug build cannot be updated, uninstall it first; uninstalling clears saved time/settings. This export has version name **1.2**, version code **6**, and a new debug signature. The original launcher icon and home keypad are unchanged. Launch lasts 1.5 seconds and displays Version 1.2.
2. Grant **Display over other apps** when opening Float. The foreground notification/notification permission flow is unchanged.
3. Open **? → Clock settings** (the existing help message is unchanged). Opacity defaults to 85%, adjustable 30–100%; Lock position blocks dragging but not tap/reset/long-press.
4. For Game sync on **Android 10 and below**, tap **Allow storage access** and grant read storage permission.
5. On **Android 11+**, install Shizuku separately and start it using Shizuku's own instructions (wireless debugging on supported devices, computer setup where required, or root). Tap **Authorize Shizuku** and authorize T-Minus. Restart Shizuku after reboot if needed. T-Minus adds no network permission and never uses network or other storage workarounds. Shizuku setup itself may require wireless debugging. Authorization does not guarantee a vendor permits shell access to the game's folder: **no access** remains an honest failure state.
6. Enter the game's exact world-folder name (default **My World**) and tap **Save world name**. Enable Game sync and open Float. The read-only source is:

```text
/storage/emulated/0/Android/data/com.StefMorojna.SpaceflightSimulator/files/Saving/Worlds/{world}/Persistent/WorldState.txt
```

Reads use JSON `worldTime` in seconds without an offset. T-Minus never changes game files. Folder separators/traversal are rejected. A missing file in an accessible Worlds folder or a partial/invalid JSON write shows **waiting for file**; blocked storage shows **no access**. Last good data is retained.

## Timing and controls

Normal mode preserves `TimerState` and `SystemClock.elapsedRealtime`. Single tap starts/pauses, double tap restores the home duration and pauses, drag moves unless locked, and a 0.9-second hold closes. Game mode also starts paused; starting sets T0 from the current estimated world time plus the entered duration. **Set T0 now** requires an open, connected Game sync clock and starts at T+ zero. Changing world or sync mode initializes a fresh game reference; switching off resumes the separately retained normal timer.

The chip draws about every 30ms; a background reader polls about every 250ms. Warp is calculated from changed samples, clamped 0–100000x. Time between samples is estimated; new lower samples never move the displayed time backward. Reset/Set T0 intentionally establish a new reference. After 10 seconds without a changed value, extrapolation stops, the current displayed time holds, and chip opacity is 50% until changed data returns. This is save-file-based estimation, **not live access to the game's engine**: if SFS does not save worldTime continuously, real-time warp cannot be accurately known. No fake live connection or workaround is provided.

## Source and font

- `FloatingTimerService.kt`: existing foreground overlay service and gestures, 30ms render, background reader orchestration.
- `ClockChipView.kt`: 22dp transparent rounded chip, natural measured character cells, stable horizontal center, 11sp Oxanium.
- `ClockSettingsActivity.kt`: opacity, position lock, sync, world name, access authorization, status/warp, T0 action.
- `GameClock.kt`: pure world-time estimation/reference state.
- `WorldFileReader.kt`: one read-only interface with legacy direct and authorized Shizuku implementations.
- `WorldFileService.kt` / `IWorldFileService.aidl`: narrow read-only Shizuku user service.
- `app/src/main/res/font/oxanium.ttf`: bundled static **Oxanium Regular 400**, instantiated from Google Fonts' Oxanium variable font. Reference: `R.font.oxanium`. SIL Open Font License: `OFL-Oxanium.txt`. Home Orbitron remains bundled and unchanged.

Build with JDK 17 and Android SDK 35: `./gradlew testDebugUnitTest assembleDebug`. Gradle needs Internet to resolve build dependencies, but the installed app does not. Phone overlay/gestures and actual SFS/Shizuku access must be tested on your device; successful compilation/unit tests do not prove game access or save-update frequency.