# Still — Study Timer

A calm, premium desk study timer for Android. Built with Kotlin and Jetpack Compose.

Still helps you sit down, pick one task, and finish a focus block. It works fully offline. There are no accounts, no ads, and no network permission.

## Download

Get the latest APK from the [Releases](../../releases) page.

| File | Notes |
| --- | --- |
| `still-study-timer-v1.1-debug.apk` | Debug build for Android 8.0+ (API 26+). |

To install: open the APK on your phone and allow installs from the file manager or browser if Android asks.

## Screenshots

| Focus timer | Session complete |
| --- | --- |
| ![Focus timer](docs/screenshots/01-focus-running.webp) | ![Session complete](docs/screenshots/02-focus-complete.webp) |

| Weekly rhythm | Empty rhythm | Settings |
| --- | --- | --- |
| ![Weekly rhythm](docs/screenshots/03-rhythm-week.webp) | ![Empty rhythm](docs/screenshots/04-rhythm-empty.webp) | ![Settings](docs/screenshots/05-settings.webp) |

## Features

- **Focus timer** — 25, 50, or 90 minute presets, plus short and long breaks. Long break comes after every 4th focus session.
- **Pause and resume** — the timer keeps the real end time, so it stays correct when the app is in the background.
- **Focus tags** — tag each session as General, Theory, Practice, Reading, or Review.
- **Strict mode** — lock a running focus session so you cannot pause or reset it. Turn it on in Settings.
- **Task list** — add small tasks and pick one active intention for the session.
- **Daily goal** — set a session goal from 2 to 8 and watch the progress bar fill.
- **Rhythm stats** — last 7 days, weekly focus minutes, streak, all-time total, and focus minutes by tag.
- **Habits** — auto-start the next session, completion chime, and custom timer lengths.
- **Backup and import** — save sessions, tasks, tags, and settings to a JSON file. Import the file to restore them on another device.
- **Offline and private** — all data stays in local app storage.

## Tech

- Kotlin, Jetpack Compose, Material 3
- Single activity, single `ViewModel`, `StateFlow` state
- Local `SharedPreferences` JSON storage
- Custom local vector icon set
- Bundled Fraunces and Manrope fonts (SIL Open Font License)
- Unit tests with JUnit in `app/src/test`

## Build locally

You need JDK 17 and Android SDK 35.

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions

`.github/workflows/build.yml` runs unit tests and builds the debug APK on every push to `main`. When a tag that starts with `v` is pushed, the workflow also creates a GitHub Release and attaches the APK.

## Project layout

```
app/src/main/java/com/still/studytimer/
  MainActivity.kt          Entry point, keeps the screen on while a timer runs
  TimerViewModel.kt        Timer, tasks, sessions, backup, import
  data/Models.kt           State models, focus tags
  data/StudyStore.kt       JSON storage and backup format
  domain/StudyLogic.kt     Pure timer and stats logic
  ui/                      Compose screens, icons, theme
app/src/test/              Unit tests
docs/screenshots/          Screenshots used in this README
```
