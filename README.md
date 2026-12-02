<div align="center">

<img src="iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon.png" width="120" alt="Escapy" />

# Escapy

**Escape games at home, run by a game master, on Android and iOS.**<br/>
Missions, hints, a timer and a chat: the game master leads from their phone, the players solve on theirs.

[![CI](https://github.com/LudoSkyle/Escapy/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/LudoSkyle/Escapy/actions/workflows/ci.yml)
![Android](https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-000000?logo=apple&logoColor=white)
![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin_Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-DD2C00?logo=firebase&logoColor=white)

Coming soon on Google Play and the App Store · [Website](https://ludoskyle.github.io/Escapy/)

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_player.png" width="250" alt="A player in a game: the timer, and a mission with its combination lock" />&nbsp;&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_game_master.png" width="250" alt="The screen of the game master: the timer, the chat and the hints" />&nbsp;&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_waiting_room.png" width="250" alt="The waiting room, with the code and the QR code of the game" />

</div>

## Features

- **Games**: the game master creates a game, the players join it with its code, its QR code or its
  link, and it starts on every phone with a countdown. The timer is kept by the server: pause, added
  time, a chat for everyone.
- **Missions**: a code on a combination lock, or a word to find. A mission unlocks at the start,
  after another one, by hand, on a word written in the chat, or with a QR code the game master prints
  and hides; it is solved on the server, and the final missions make the victory.
- **Hints**: text or photo, sent in one tap, or on their own after some time, before the end or once
  a mission is solved. The hints of a mission are its tiers, and an optional limit comes with a
  counter for the players. Ready-made messages for the game master.
- **Scenarios**: a game prepared ahead, with its title, its duration, its intro and the sound that
  opens it, its missions and its hints, to create a game from in a second.
- **Suspense**: hints typed letter by letter, sounds when a mission is solved, at the last minute and
  at the end, a timer that turns red and beats, missions revealed like cards dealt, an end revealed in
  style; the screen stays on during a game.
- **Accounts**: email, Google or guest, with a username and an avatar. Twelve languages.

## Built with

- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) and
  [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/): one UI for Android and
  iOS, the native code behind a common interface only (camera, sounds, sharing, sign-in with Google).
- [Firebase](https://firebase.google.com/), called from common Kotlin with the
  [GitLive SDK](https://github.com/GitLiveApp/firebase-kotlin-sdk): Authentication, Cloud Firestore,
  Cloud Functions, Storage, Hosting and Crashlytics. **The server is the source of truth**: every
  change to a game goes through a callable function that checks who calls and what they may do; the
  app never knows an answer nor decides a victory.
- Koin, Navigation 3, kotlinx-datetime, Kermit, [qrose](https://github.com/alexzhirkevich/qrose) to
  draw the QR codes; CameraX and ML Kit on Android, AVFoundation on iOS to read them.
- The sounds of the app are synthesized by a script of the repository (`scripts/generate_sounds.py`).

The modules: `androidApp` and `iosApp` host the app on each platform, `shared` holds the screens, the
navigation and the view models, `designSystem` the theme and the generic components, `domain` the
models and the use cases, `data` Firebase and the repositories. The backend lives in `firebase/`:
the rules of Firestore and Storage, the Cloud Functions in TypeScript, and the site of the links of a
game.

## Build

Requirements: JDK 17, the Android SDK, Xcode for iOS, and Node.js for the backend.

```bash
./gradlew :data:allTests :domain:allTests :designSystem:allTests :shared:allTests   # tests, on the JVM and the iOS simulator
./gradlew :androidApp:assembleDebug                                                  # Android app
(cd firebase/functions && npm ci && npm test)                                        # backend, on the Firebase emulators
./scripts/emulators.sh                                                               # Firebase emulators for the app
```

The iOS app opens in Xcode (`iosApp/iosApp.xcodeproj`, scheme `iosApp`); a build phase builds the
`Shared` framework. See [iosApp/CLAUDE.md](iosApp/CLAUDE.md) for the signing.

The signing keys and the Firebase files live in a private submodule. Without it, the project still
builds and tests: the app starts without Firebase, and the backend runs on the emulators of a demo
project that can never reach the real one.

Every pull request is tested and built by GitHub Actions. The documentation of the project, in French,
starts at [docs/SOMMAIRE.md](docs/SOMMAIRE.md).

## Contributing

If you find an error, please file an issue. Pull requests are welcome; for a substantial change,
please open an issue first to discuss it.
