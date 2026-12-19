# Still — Study Timer

A calm, premium desk study timer for Android. Built with Kotlin and Jetpack Compose.

Still helps you sit down, pick one task, and finish a focus block. It also protects your focus with an app blocker, a Reels/Shorts blocker, and a daily water tracker. It works fully offline. There are no accounts, no ads, and no network permission.

## Download

Get the latest APK from the [Releases](../../releases) page.

| File | Notes |
| --- | --- |
| `still-study-timer-v1.2-debug.apk` | Debug build for Android 8.0+ (API 26+). |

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
- **App blocker** — set a daily use limit from 15 to 240 minutes (30, 60, and more) for chosen apps. During a focus session, the Focus shield blocks other apps and turns on Do Not Disturb automatically. Only phone, WhatsApp, alarms, system screens, and up to 3 apps you choose stay open.
- **Reels & Shorts blocker** — set a daily limit by reel count or watch time for YouTube Shorts, Instagram and Facebook Reels, and TikTok. When the limit is used up, a block screen covers Reels until the next day.
- **Water tracker** — tap once after each glass. A glass jar slowly fills as you drink, with undo for mistakes.
- **Water reminders** — notifications spread evenly from your first to your last reminder time, one per glass. Still skips a reminder for 45 minutes after a glass, and stops for the day once the goal is met.
- **Backup and import** — save sessions, tasks, tags, settings, blocker rules, reel usage, and water data to a JSON file. Import the file to restore them on another device. Old backup files still import.
- **Offline and private** — all data stays in local app storage.

## Permissions

Still asks for system access only for the features you turn on. Each item has a button in the app.

| Access | Used for |
| --- | --- |
| Accessibility service | See which app is open, block apps during focus, enforce daily limits, and spot Reels/Shorts screens. Still does not read messages, passwords, or your typing. |
| Display over other apps | Show the full-screen block screen over a blocked app. |
| Do Not Disturb access | Turn on Do Not Disturb while a focus session runs, then restore your previous setting. |
| Usage access | Count how long each limited app was open today. |
| Notifications | Show water reminders. On Android 13+, Android asks for this when you turn reminders on. |
| Alarms and reminders | Send water reminders at the exact time. Without it, reminders can arrive a few minutes late. |

## Tech

- Kotlin, Jetpack Compose, Material 3
- Single activity, single `ViewModel`, `StateFlow` state
- Local `SharedPreferences` JSON storage
- Accessibility service plus an overlay window for app blocking
- `AlarmManager` plus notification receiver for water reminders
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
  StillApplication.kt      Creates the water reminder notification channel
  TimerViewModel.kt        Timer, tasks, sessions, blockers, water, backup, import
  data/Models.kt           State models, focus tags, blocker and water settings
  data/StudyStore.kt       JSON storage and backup format (v2, reads v1 too)
  data/ReelUsageStore.kt   Today's reel count and watch time
  domain/StudyLogic.kt     Pure timer and stats logic
  domain/BlockLogic.kt     Pure app blocker and Reels limit rules
  domain/WaterLogic.kt     Pure water totals and reminder time logic
  block/                   Accessibility service, block overlay, DND, usage stats
  water/                   Reminder scheduler, notification receiver, boot receiver
  ui/                      Compose screens, icons, theme
app/src/test/              Unit tests
docs/screenshots/          Screenshots used in this README
```
