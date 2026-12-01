<p align="center">
  <img src="assets/logo/png/timeup_logo_192.png" alt="TimeUp Logo" width="96" />
</p>

<h1 align="center">TimeUp — Study &amp; Activity Organizer for Android</h1>

<p align="center">
  An offline-first Native Android application built with <strong>Kotlin</strong>, <strong>Jetpack Compose (Material 3)</strong>, and <strong>Room (SQLite)</strong> to organize study time, subject goals, ideas, and events across <strong>Day / Week / Month / Year</strong> horizons.
</p>

> **License Notice:** This repository is published in **view-only mode** for portfolio and technical evaluation. **All rights reserved** — commercial use, redistribution, or store publishing is prohibited without prior written permission. See [`LICENSE`](LICENSE).

---

## Screenshots

| Today Dashboard | Study &amp; Live Timer | Analytics &amp; Goal Frequency | Plan (Goals, Ideas &amp; Events) |
| :---: | :---: | :---: | :---: |
| <img src="assets/screenshots/01_today.png" width="200" alt="Today Screen" /> | <img src="assets/screenshots/02_study.png" width="200" alt="Study Screen" /> | <img src="assets/screenshots/03_stats.png" width="200" alt="Stats Screen" /> | <img src="assets/screenshots/04_plan.png" width="200" alt="Plan Screen" /> |

---

## Key Features

- **Smart Goal Auto-Sync (Day / Week / Month / Year):**
  - Configure a daily study target (e.g., 2h/day) alongside weekly targets per subject (e.g., *Linear Algebra*, *Physics*, *Calculus I*).
  - Logging a study session automatically updates your daily ring, 7-day success/miss streak, subject progress bars, and monthly/yearly totals.
- **Live Study Timer & Background Notifications:**
  - Start/pause/complete live study sessions per subject with persistent notification controls (`TimerNotifier`, `TimerActionReceiver`, `TimerStore`).
- **Statistics & Goal Frequency Tracking:**
  - Switch between **Week / Month / Year** views with comparative period deltas, daily bar charts, and success-rate metrics across daily goals, subjects, and deadlines.
- **Plan — Goals, Ideas & Event Reminders:**
  - Capture horizon-based goals and ideas, plus conferences/deadlines/events with scheduled local reminders (`EventReminderSystem`).
- **Offline-First & Bilingual (`EN / ΕΛ`):**
  - 100% local Room SQLite storage (zero external server, zero tracking) with instant Greek & English UI switching and local JSON backup/restore (`TimeUpBackupManager`).

---

## Tech Stack & Architecture

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose + Material 3 (custom Manrope typography)
- **Architecture:** MVVM (`TimeUpViewModel` + reactive Kotlin `StateFlow` & Coroutines)
- **Persistence:** AndroidX Room (`SQLite`) + local DataStore / SharedPreferences
- **Background & Reminders:** `AlarmManager` / `BroadcastReceiver` + Android Notification Channels

---

## License

Copyright (c) 2026. **All Rights Reserved.** See [`LICENSE`](LICENSE) for view-only evaluation terms.
