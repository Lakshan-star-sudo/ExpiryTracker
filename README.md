# Expiry Tracker

An offline-first Android app built with **Kotlin**, **Jetpack Compose**, **Room**, and **WorkManager** to track food and medicine expiry dates and send daily reminder notifications.

## Features

- **2-Screen Offline Architecture:** Items list and Add/Edit screen with no login or backend required.
- **Full CRUD:** Add, view, edit, and delete items (with a delete confirmation dialog).
- **Category & Status Labels:** Tag items as **Food** or **Medicine**, sorted soonest-first with color-coded status badges:
    - **Expired** (past expiry date)
    - **Today** (expires today)
    - **Expiring soon** (1–7 days left)
    - **Safe** (more than 7 days left)
- **UTC-Safe Date Storage:** Stores dates as `expiryEpochDay` (`Long`) and converts `DatePicker` selections using `ZoneOffset.UTC` to avoid off-by-one timezone shifts.
- **Daily Reminder Notification:** A `WorkManager` `CoroutineWorker` checks saved items once a day around 9:00 AM local time and posts a summary notification (`Expiry reminder`) that deep-launches the app. Handles Android 13+ `POST_NOTIFICATIONS` runtime permission cleanly.

## Screenshots

| Items List | Add Item | Daily Notification |
| :---: | :---: | :---: |
| <img src="screenshots/items-list.jpg" width="240" alt="Items list screen" /> | <img src="screenshots/add-item.jpg" width="240" alt="Add item screen" /> | <img src="screenshots/notification.jpg" width="240" alt="Expiry reminder notification" /> |

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose (BOM `2026.02.01`), Material 3
- **Architecture:** `ViewModel`, `StateFlow`, `collectAsStateWithLifecycle()`, Repository pattern, stateless UI composables
- **Persistence:** Room `2.8.5` with KSP `2.3.16`
- **Navigation:** Navigation Compose `2.10.2`
- **Background Work:** WorkManager `2.12.0` (`ExistingPeriodicWorkPolicy.KEEP`)
- **Date Compatibility:** `java.time` via core library desugaring `2.1.5` (`minSdk 24`)
- **Build Setup:** AGP `9.2.1` (built-in Kotlin), Gradle `9.4.1`, `compileSdk 37`, `targetSdk 36`, `minSdk 24`

## Project Structure

```text
app/src/main/java/com/example/expirytracker/
├─ MainActivity.kt              # Entry point, wires repository and schedules daily reminder
├─ data/
│  ├─ Item.kt                   # Room entity (id, name, category, expiryEpochDay)
│  ├─ ItemDao.kt                # CRUD queries + live Flow
│  ├─ AppDatabase.kt            # Room singleton
│  └─ ItemRepository.kt         # Single access layer over ItemDao
├─ reminder/
│  ├─ ReminderScheduler.kt      # Schedules daily 9:00 AM WorkManager job (+ manual runNow helper)
│  └─ ReminderWorker.kt         # Checks items and posts notification channel summary
└─ ui/
   ├─ ExpiryTrackerApp.kt       # NavHost routes + Android 13+ permission request
   ├─ ItemsViewModel.kt         # StateFlow, shared ExpiryStatus rule, CRUD actions
   ├─ ItemsScreen.kt            # LazyColumn list with status and category pills
   ├─ ItemEditScreen.kt         # Form, UTC-safe DatePickerDialog, delete dialog
   └─ theme/                    # Material 3 theme files
```

## How to Run

1. Clone this repository:
   ```bash
   git clone [https://github.com/Lakshan-star-sudo/ExpiryTracker.git](https://github.com/Lakshan-star-sudo/ExpiryTracker.git)
   ```
2. Open the project in **Android Studio** and let Gradle sync.
3. Connect an Android device (API 24+) or start an emulator and click **Run**.
4. Allow notification permission on Android 13+ to receive daily reminders.

> **Testing note:** WorkManager's daily job runs approximately every 24 hours around 9:00 AM local time (Android may adjust exact timing for battery optimization). To trigger a reminder immediately during testing, temporarily call `ReminderScheduler.runNow(applicationContext)` inside `MainActivity.onCreate`.