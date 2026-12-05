# T-Minus — Native Android Kotlin

A standalone native Android project, not a web wrapper. Requires Android 8.0 or newer (API 26); targets Android 15 (API 35).

## Build an installable APK

1. Extract this ZIP.
2. Open the **T-Minus** folder in Android Studio (Ladybug or newer).
3. Let Android Studio sync and install the required SDK/build tools. Use JDK 17 for Gradle.
4. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)** (the exact menu label varies by Android Studio version).
5. The debug APK is in `app/build/outputs/apk/debug/app-debug.apk`. Transfer it to your phone and open it. Android may ask you to allow installation from that file manager/browser.

Command line with JDK 17 and Android SDK installed:

```sh
./gradlew testDebugUnitTest assembleDebug
```

Windows:

```bat
gradlew.bat testDebugUnitTest assembleDebug
```

This ZIP contains source, not an APK. A debug APK is for personal testing; create and sign a release build before distribution. Phone-only editors must support Kotlin 2.1.0, Android Gradle Plugin 8.7.2, Gradle 8.9, and SDK 35; older AIDE/Sketchware versions may not import this Gradle project.

## Using the app

- Version 1.2 keeps Float in a fixed footer below a height-adaptive keypad, with no scrolling. A brief 850ms launch animation accelerates into the home screen. The launcher uses the original standalone stopwatch on black.
- Enter hours, minutes, and seconds using the keypad, or choose a minute preset. Your entry is remembered on the phone.
- Tap **Float**. Grant Android's **Display over other apps** special access, return to T-Minus, and tap Float again.
- Android 13+ also asks for notification permission. Denial does not prevent the required foreground service from running.
- The keypad stays open. A separate transparent clock appears centered near the top, with Orbitron 20sp text and no visible panel or border.
- A single quick tap starts or pauses (after Android's double-tap recognition delay). Double-tap resets to the initial duration and pauses.
- Drag the clock to reposition it. Press and hold for about 0.9 seconds to close it.
- Notification controls can start/pause, reset, and close it; the home screen keeps only time entry and Float.
- At zero it changes from `T-` to `T+` and keeps counting up in tenths until you pause or close it.
- Tapping Float while a clock is already open preserves its original countdown. Close it and tap Float again to use a changed duration.

20sp respects Android's display/font scale; it is the native equivalent of the web clock's 20px default, not an identical physical pixel size on every phone. Some secure apps/system screens block overlays. Android/OEM battery controls or stopping T-Minus from system controls can end the service; it does not silently restart. No wake lock is held: the clock's elapsed time stays monotonic during sleep, but its screen updates wait until Android schedules them. No Lovable badge, browser, account, network connection, or subscription is required by this native code.

## Implementation

- `MainActivity.kt`: native keypad, persisted entry, explicit permission checks, user-initiated service start.
- `FloatingTimerService.kt`: `TYPE_APPLICATION_OVERLAY`, foreground special-use notification, gestures, draggable text, cleanup.
- `TimerState.kt`: monotonic countdown/elapsed-time model and tenths formatting.
- `TimerStateTest.kt`: seven concrete unit tests.
- Orbitron Regular is bundled offline as a valid static TTF; its SIL Open Font License is included.

## Validation and limitations

The pending compact update removes the countdown heading/divider and the floating-clock heading and control row, reduces fixed control heights, and uses the uploaded stopwatch-on-black launcher image. The keypad still shares the remaining screen height and Float stays in a fixed footer. Android compilation and all nine unit tests passed on December 5, 2026; the resized icon was visually inspected. A new APK has not been exported for this update; phone appearance and the overlay flow remain unverified. The original uploaded image is retained through `src/assets/stopwatch-launcher.png.asset.json` in the web project; density-specific images are bundled locally for offline Android resource compilation.

Version 1.2 compiled on December 2, 2026 with JDK 17 and SDK 35 (`testDebugUnitTest assembleDebug`). All nine unit tests passed, including countdown behavior and short, accelerating launch progress. The APK signature is verified. Physical-phone testing, vendor-specific restrictions, rotation, and notification actions are not verified.

The earlier APK's temporary debug signing key is no longer available. This APK has a new debug signature, so uninstall the earlier T-Minus before installing version 1.2 (this clears the saved keypad entry). Future production releases should use a securely retained release signing key.

Suggested phone check: enter five seconds, open Float, switch to another app, tap once, watch the `T+` crossover, pause, double-tap to reset, drag, then long-press to close; confirm the keypad entry remains available when returning.

Google Play may require review of the special-use foreground service declaration and its overlay use case. This project does not guarantee store approval.
