# Doodle Pair

Two paired Android phones share one canvas. Draw anywhere with a floating pen and your
partner sees it on their live wallpaper, on both the home and lock screens.

## How it works

1. Both users enter the same 6-character pair code (max two phones per code).
2. Each phone sets Doodle Pair as its live wallpaper.
3. The floating pen button sits over any app. Tap it to open a drawing layer, draw, then
   tap it again to finish. Drag it to move it.
4. Each finished stroke is sent to Firebase Realtime Database, and both wallpapers redraw.

## Architecture (MVVM)

```
app/src/main/java/com/doodlepair/app/
├── DoodlePairApp.kt            Application; owns the AppContainer
├── di/AppContainer.kt          Manual dependency injection
├── data/
│   ├── model/                  Stroke, NormalizedPoint, PairCode, PenStyle
│   ├── local/                  UserPreferencesRepository (DataStore: pair code, pen colour)
│   ├── remote/                 Firebase auth, pair and canvas data sources, mappers
│   └── repository/             PairingRepository, CanvasRepository (interfaces + impls)
├── rendering/StrokeRenderer.kt Shared drawing code (wallpaper + overlay)
├── wallpaper/                  DoodleWallpaperService (live wallpaper)
├── overlay/                    OverlayService, window controller, DrawingView, drag handling
├── ui/                         MainActivity, AppRoot, MainViewModel
│   ├── components/             PairCodeBoxes / PairCodeInput (shared)
│   ├── pairing/                PairingScreen + PairingViewModel
│   ├── home/                   HomeScreen + HomeViewModel, DeviceSetup (system settings)
│   └── theme/                  Brand palette, typography, shapes (no dynamic colour)
└── util/Coroutines.kt          runSuspendCatching
```

- Screens are Jetpack Compose, split into a stateful `Route` and a stateless `Screen`.
- ViewModels expose a single `StateFlow` of UI state and only depend on repositories.
- Services (wallpaper, overlay) aren't screens, so they use repositories directly.
- Points are stored as fractions of the screen size, so drawings scale across phones.

## Look and feel

Ink and paper with one coral accent. The UI stays neutral so the pen colours stand out.
The app icon is two dots joined by one hand-drawn line, and it has a monochrome layer for themed icons.
The live wallpaper is a dark sketchbook page with a faint dot grid. Tokens and component
guidelines live in the Doodle Pair design system.

## Setup

### 1. Firebase

1. Create a project in the [Firebase console](https://console.firebase.google.com).
2. Add an Android app with package name `com.doodlepair.app`.
3. Download `google-services.json` and put it in `app/`.
4. **Authentication** → Sign-in method → enable **Anonymous**.
5. **Realtime Database** → Create database → then in **Rules**, paste the contents of
   `database.rules.json` and publish.

### 2. Build

Open the project folder in Android Studio (Ladybug or newer), let Gradle sync, then run it
on two phones (Android 8.0+).

### 3. On each phone

1. Open the app. One person taps **Generate a code** and shares it, and both enter it.
2. **Allow** drawing over other apps.
3. **Set** the live wallpaper. Choose "Home and lock screens".
4. **Start** the floating pen.

## Tests

- **Unit tests** (JVM, no device): `./gradlew testDebugUnitTest`
  ViewModels, repositories, preferences, models and analytics, using fakes in `app/src/test/.../testing`.
- **UI tests** (emulator or phone): `./gradlew connectedDebugAndroidTest`
  Compose tests for the pairing, home and text-note screens.

## Crash reporting

Crashlytics reports crashes automatically, and caught errors through `CrashReporter`.
Debug builds show a **Send test crash** button at the bottom of Home: tap it, reopen the
app, and the crash appears in Firebase → Crashlytics within a few minutes.

## Secrets

`app/google-services.json` is ignored by git. After cloning, download it from
Firebase → Project settings → Your apps and put it in `app/`. The app needs no other keys.

## Known limits

- **Battery savers.** On Xiaomi, Oppo, Vivo and some Samsung phones, allow "Autostart"
  and set battery to "No restrictions", or the pen may disappear in the background.
- **Lock screen** shows drawings but you can't draw there. Drawing happens on the home
  screen or over any app.
- Strokes are sent when the finger lifts, not live while drawing.
- The canvas keeps the newest 500 strokes.
- iPhone is not supported (iOS has no app-controlled live wallpaper).

## Ideas for next steps

- Text tool (type a message that's drawn onto the canvas)
- Live stroke streaming while drawing
- Undo last stroke, eraser, pen width
- Push notification when your partner draws
