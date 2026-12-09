# DartScore

A darts scorekeeper for Android phones, TVs and Wear OS watches, iOS and desktop, built with Kotlin Multiplatform. Score 501/301 and Cricket games, catch busts automatically, and review full match statistics.

## Preview

<table>
  <tr>
    <th>Android</th>
    <th>iOS</th>
    <th>Wear OS</th>
  </tr>
  <tr>
    <td><img src="screenshots/preview/android.png" alt="DartScore setup screen on Android" width="250"></td>
    <td><img src="screenshots/preview/ios.png" alt="DartScore setup screen on iPhone" width="250"></td>
    <td><img src="screenshots/preview/wear-os.png" alt="DartScore setup screen on Wear OS" width="200"></td>
  </tr>
  <tr>
    <th colspan="3">Desktop</th>
  </tr>
  <tr>
    <td colspan="3"><img src="screenshots/preview/desktop.png" alt="DartScore setup screen on desktop" width="760"></td>
  </tr>
</table>

## Project structure

- `sharedLogic/` – game rules, scoring and match history, shared by every platform
- `sharedUI/` – the Compose Multiplatform screens and theme
- `androidApp/` – the Android phone and tablet app
- `tvApp/` – the Android TV app, the same shared UI driven by a remote
- `wearApp/` – the Wear OS app: the shared game logic and ViewModels with screens built for a small, round display (Wear Compose Material 3)
- `iosApp/` – the iOS app, which hosts the shared Compose UI
- `desktopApp/` – the desktop app (macOS, Windows, Linux), which hosts the shared Compose UI in a window

## Run

- **Android:** `./gradlew :androidApp:assembleDebug`, or use the run configuration in Android Studio
- **Android TV:** `./gradlew :tvApp:installDebug` onto a TV or Android TV emulator; it appears on the TV home screen
- **Wear OS:** `./gradlew :wearApp:installDebug` onto a watch or Wear OS emulator. Pick each dart with the crown (or a swipe) and tap S, D or T; swipe right to go back
- **iOS:** open `iosApp/` in Xcode and run
- **Desktop:** `./gradlew :desktopApp:run`. Package an installer for the current OS with `./gradlew :desktopApp:packageDistributionForCurrentOS` (.dmg, .msi or .deb). Press Escape to go back.

