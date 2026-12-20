# Calmly

A calm, ultra-friendly **Study & Exam Countdown Hub** for Android — built with Kotlin, Jetpack Compose, Room, DataStore, and Jetpack Glance widgets.

> **100% local-first · Zero login · Zero ads · Zero clutter**

---

## Core Features

1. **"Just these 2 today" (Hybrid engine)**
   - Add upcoming exams/assignments with optional quick checklist topics.
   - Calmly automatically surfaces the **2 most urgent items today**, with a one-tap **Swap** button so you stay in control.
2. **Exams & Quiet Readiness**
   - Pastel countdown cards sorted by soonest due date.
   - Expandable topic checklists and a calm readiness bar (`3/5 topics done`).
3. **Focus Timer + Opt-in Strict App Lock**
   - Simple **15 / 25 / 45 min** presets tied directly to one of today's 2 tasks.
   - Optional **Strict App Lock**: blocks chosen distracting apps until `00:00` with **no early bypass** (Emergency Dialer, Phone, and Alarms always stay unlocked).
   - Zero permission popups on first launch — *Usage Access* and *Draw Over Other Apps* are requested only when you opt in to Strict Lock.
4. **2 Home Screen Widgets (Jetpack Glance)**
   - **Calmly · Countdown** (tiny `2×2` card showing your next exam countdown & readiness).
   - **Calmly · Today & Focus** (wider `4×2` card with today's 2 tasks, one-tap check-off, and a **Focus** button).
5. **Playful Pastel + Material You Design**
   - Soft Lavender, Mint, Peach, and Butter palettes + automatic **Material You** wallpaper colors on Android 12+.
6. **Quiet Reminders & Custom Notification Sounds**
   - Optional morning summary + exam milestone nudges (`7d`, `3d`, `1d` left) + timer done alert.
   - Pick any system/custom notification sound (or Silent) separately for timer completion and reminders using per-sound Android 8+ notification channels.

---

## Project Structure

```text
Calmly/
├── .github/workflows/android-build.yml   # Cloud debug APK build (JDK 17 + Gradle 8.10.2)
├── gradle/libs.versions.toml             # Centralized dependencies
└── app/src/main/
    ├── AndroidManifest.xml
    ├── res/                              # Launcher icons, layouts, widget metadata, colors
    └── java/app/calmly/study/
        ├── CalmlyApp.kt                  # App container, notification channels, WorkManager
        ├── MainActivity.kt               # Edge-to-edge Compose host + widget deep links
        ├── data/
        │   ├── db/                       # Room database, entities, DAOs
        │   ├── prefs/                    # DataStore settings, today swap slots, active timer
        │   └── repository/               # StudyRepository (hybrid 2-task ranking engine)
        ├── focus/                        # Foreground timer, UsageStats monitor, Strict Lock overlay
        ├── notifications/                # Dynamic custom-sound channels, notifier, ReminderWorker
        ├── widget/                       # CountdownWidget & TodayFocusWidget (Jetpack Glance)
        ├── ui/                           # Theme, reusable components, 4 screens + ViewModels
        └── util/                         # DateUtils
```

---

## How to Build the APK

### Option A — Android Studio (recommended)
1. Open the `Calmly/` folder in **Android Studio** (Ladybug or newer).
2. Let Gradle sync (uses JDK 17, compileSdk 35, minSdk 26).
3. Click **Run** on your Android device/emulator, or run **Build → Build APK(s)**.

### Option B — Free Cloud Build via GitHub Actions
1. Push this `Calmly/` folder to a GitHub repository.
2. Open the **Actions** tab — `Build Calmly APK` runs automatically and uploads `Calmly-debug-apk` as a downloadable artifact.

### Option C — Command line (with Gradle 8.10+ & Android SDK 35 installed)
```bash
gradle assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Privacy & Safety Notes
- All exams, topics, focus sessions, and preferences live strictly on the device (`calmly_study.db` + `calmly_prefs`).
- Strict App Lock uses `UsageStatsManager` + `SYSTEM_ALERT_WINDOW` + a foreground service (no `AccessibilityService` required) and always keeps Phone/Emergency/Alarms accessible.
