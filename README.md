# DartScore

A darts scorekeeper for Android and iOS, built with Kotlin Multiplatform and Compose Multiplatform. Score 501/301 and Cricket games, catch busts automatically, and review full match statistics.

## Preview

![DartScore app preview: game over, match overview, turn history and player stats](screenshots/internal/preview.png)

## Project structure

- `sharedLogic/` – game rules and scoring, shared by both platforms
- `sharedUI/` – the Compose Multiplatform screens and theme
- `androidApp/` – the Android app
- `iosApp/` – the iOS app, which hosts the shared Compose UI

## Run

- **Android:** `./gradlew :androidApp:assembleDebug`, or use the run configuration in Android Studio
- **iOS:** open `iosApp/` in Xcode and run


# DartScore
