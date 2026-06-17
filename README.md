# CapsuleAlert

> Never miss a dose.

A native Android app that helps people managing **5+ prescriptions** stay adherent:
reliable exact-time reminders, offline-first storage with Supabase cloud sync,
taken/missed adherence tracking, refill forecasting, and a location safeguard that
reminds you to bring your medication when you leave home.

This repo is the **MVP scaffold** — a compiling, architecturally-complete starting
point. See [`../.claude/plans/`](.) for the full product & technical plan.

## Stack

Kotlin · Jetpack Compose (Material 3) · Room · WorkManager · AlarmManager ·
Play Services Geofencing · Supabase (Auth + Postgrest + Storage) · Hilt · KSP.

- **minSdk 26**, target/compile **35**, JDK 17.

## Getting started

1. Open the project in **Android Studio** (Ladybug or newer). Let it generate the
   Gradle wrapper / sync dependencies.
2. Copy `local.properties.example` → `local.properties` and fill in:
   - `sdk.dir` (Android Studio usually sets this).
   - `SUPABASE_URL` and `SUPABASE_ANON_KEY` from your Supabase project
     (Project Settings → API). These are injected into `BuildConfig`.
     > Leave them blank to run fully offline — auth/sync become no-ops, the rest
     > of the app works.
3. Run on an emulator/device (API 26+).

## Architecture

Offline-first MVVM. **Room is the source of truth**; Supabase is a sync backend.

```
com.capsulealert
├── app/navigation     CapsuleAlertNavHost, routes, bottom-nav shell
├── core/
│   ├── common          TimeProvider, AppPreferences, Notifications/IntentKeys
│   └── designsystem     theme + reusable components (DoseCard, AdherenceRing, …)
├── data/
│   ├── local           Room: entities, DAOs, AppDatabase, Converters
│   ├── remote          Supabase client, AuthRepository, DTOs
│   ├── repository      MedicationRepository, DoseLogRepository, LocationRepository
│   └── sync            SyncWorker (offline-first push)
├── domain/             ScheduleCalculator, models, ReminderScheduler interface
├── reminders/          AlarmScheduler, ReminderReceiver, BootReceiver, RescheduleWorker
├── location/           GeofenceManager, GeofenceBroadcastReceiver, LocationNotifier
├── di/                 Hilt modules (Database, Supabase, Bindings)
└── feature/            splash · auth · onboarding · home · medications · addmed ·
                        history · refills · settings
```

### Reminder reliability (the critical path)

- [`AlarmScheduler`](app/src/main/java/com/capsulealert/reminders/AlarmScheduler.kt)
  arms **one** alarm per schedule via `setAlarmClock` (most Doze-resistant). When it
  fires, [`ReminderReceiver`](app/src/main/java/com/capsulealert/reminders/ReminderReceiver.kt)
  posts the notification and schedules the *next* occurrence (rolling window).
- On API 31+ it checks `canScheduleExactAlarms()` and falls back to an inexact
  alarm if the permission is denied.
- [`BootReceiver`](app/src/main/java/com/capsulealert/reminders/BootReceiver.kt)
  enqueues `RescheduleWorker` after reboot / app update to re-arm everything.

### Sync

`SyncWorker` reads Room rows marked `PENDING`, pushes them to Supabase via Postgrest
upsert (last-write-wins by `updated_at`), and marks them `SYNCED`. **Only
`medications` is implemented as the reference**; `schedules`, `dose_logs`, `refills`
and `locations` follow the identical pattern: read pending → `toDto()` → `upsert` →
`setSyncStatus(SYNCED)`. See
[`Dtos.kt`](app/src/main/java/com/capsulealert/data/remote/dto/Dtos.kt).

Create matching Postgres tables in Supabase with snake_case columns and a Row-Level
Security policy of `user_id = auth.uid()` on every table.

### Location safeguard ("don't forget your meds")

Set a primary location in **Settings**. `GeofenceManager` registers an EXIT geofence;
when you leave, `GeofenceBroadcastReceiver` counts doses still due today and posts the
"did you pack your meds?" notification. Requires `ACCESS_BACKGROUND_LOCATION`.

## Manual verification

- Add a medication with a reminder time a couple of minutes out → the notification
  fires with **Taken / Snooze / Skip**; tapping Taken updates the Home adherence ring.
- Reboot the emulator → `BootReceiver` re-arms the pending alarm.
- Airplane mode → add/edit meds offline → re-enable network → `SyncWorker` pushes
  pending rows (visible in the Supabase table editor).
- Set a primary location, simulate an exit with a mock location → "pack your meds"
  notification appears.

## Roadmap

Phase 1 (this scaffold) → Phase 2 UX/analytics → Phase 3 growth (Storage photos,
widgets, PDF export, FCM) → Phase 4 caregiver/premium. Full breakdown in the plan doc.
