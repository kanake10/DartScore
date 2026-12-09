# DartScore

A darts scorekeeper for Android phones, TVs and Wear OS watches, iOS and desktop, built with Kotlin Multiplatform. Score 501/301 and Cricket games, catch busts automatically, and review full match statistics.

## Preview

![DartScore app preview: game over, match overview, turn history and player stats](screenshots/internal/preview.png)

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

