# TimeUp — Study & Activity Organizer for Android

**TimeUp** is an offline-first Native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room (SQLite)** designed to organize study time, subject targets, ideas, and events across **Day / Week / Month / Year** horizons.

## Key Features

- **Smart Goal Auto-Sync (Day / Week / Month / Year)**:
  - Set a general daily study goal (e.g., 2 hours/day) and weekly goals per subject (e.g., 2 hours/week for *Calculus*).
  - Logging study time for a subject automatically updates and ticks (✅) both your **Daily General Study Goal** and that **Subject's Weekly Goal**, as well as monthly/yearly totals.
- **Subject Progress & Remaining Hours**:
  - Track how many hours you have studied today, this week, this month, and in total, plus how many hours/minutes remain per subject for the week.
  - Includes a **7-day visual breakdown (Mon–Sun)** per subject so you never forget which day you studied.
  - Built-in **Live Study Timer** to track and save sessions directly.
- **Ideas by Time Horizon**:
  - Capture and filter ideas, projects, and goals organized by **Day**, **Week**, **Month**, or **Year**.
- **Conferences, Events & Activities**:
  - Track conferences, workshops, extracurricular activities, and deadlines with date, time, location, and notes.
- **Bilingual UI (Greek & English)**:
  - Instant one-tap language switch (`ΕΛ / EN`) in the top bar.

## Tech Stack

- **UI**: Kotlin + Jetpack Compose + Material 3
- **Architecture**: MVVM (`TimeUpViewModel` + reactive Kotlin `StateFlow`)
- **Database**: Room (`SQLite`) offline-first local storage
