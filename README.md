# NightLog — Android Sleep Tracker

**NightLog** is a clean, nocturnal, 100% offline Android app built with Kotlin and Jetpack Compose for tracking when you go to sleep, when you wake up, and how well you slept.

---

## Download & Install on Android

👉 **[Download the latest APK from Releases](https://github.com/RusevLuka/night-log/releases/latest)**

### Installation Steps
1. Open the **[Releases](https://github.com/RusevLuka/night-log/releases/latest)** page on your Android phone (Android 8.0 / API 26 or newer).
2. Download the attached `NightLog-v*.apk` file.
3. Open the downloaded file from your notifications or file manager.
4. If Android asks, enable **Allow from this source** ("Install unknown apps") for your browser or files app.
5. Tap **Install** and launch **NightLog**.

---

## Features

- **One-Tap Sleep Timer**: Tap **Start Sleep** when going to bed and **I'm Awake** when you wake up. Your active sleep start time is saved locally, so closing the app or restarting your phone won't lose your session.
- **Manual Logging & Full Editing**: Add past nights manually or tap any logged night to adjust bedtime, wake-up time, quality rating, tags, or notes.
- **Sleep Quality Ratings (1–5★)**: Rate each night from **Poor (1)** to **Great (5)** with color-coded badges and visual breakdowns.
- **Sleep Factors & Notes**: Tag sessions with factors such as *Refreshed*, *Deep Sleep*, *Exercise*, *Vivid Dreams*, *Woke Up at Night*, *Hard to Fall Asleep*, *Late Caffeine*, *Late Screen*, *Stressed*, or *Nap*, plus personal notes.
- **Insights & Charts**:
  - 7-Day, 30-Day, and All-Time averages for duration, quality, bedtime, and wake-up time (using circular time averaging across midnight).
  - Sleep duration bar chart with your customizable nightly sleep goal line.
  - Sleep quality trend chart, rating distribution, logging streak, and factor-to-quality insights.
- **Private & Exportable**: All data stays on your device in a local SQLite (Room) database — no account, no ads, no tracking. Export your complete sleep history as CSV anytime from the **Log** tab.

---

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3 (dark-first midnight theme)
- **Persistence**: Room (SQLite) + Jetpack DataStore Preferences
- **Build & CI**: Gradle 8.9, Android Gradle Plugin 8.7, GitHub Actions automatic APK build & release

---

## Building From Source

1. Open the repository in **Android Studio Ladybug** (or newer) with JDK 17.
2. Let Gradle sync automatically (configured for Gradle 8.9 / Android SDK 35).
3. Run unit tests or build the APK:
   ```bash
   gradle testDebugUnitTest
   gradle assembleRelease
   ```
   The APK will be generated at `app/build/outputs/apk/release/app-release.apk`.

To publish a new downloadable release automatically via GitHub Actions, push a version tag:
```bash
git tag v1.0.1
git push origin v1.0.1
```

## License

[MIT](LICENSE)
