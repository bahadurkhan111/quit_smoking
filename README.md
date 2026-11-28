# Spendwise

A clean, modern budget tracker for Android, built with Kotlin, Jetpack Compose and Material 3. Everything is stored offline on the device with Room.

## Features

- **Home:** net balance hero card, income vs expenses, monthly budget progress, spending donut chart, recent activity
- **Activity:** every transaction grouped by day, with search, type filters and daily totals; tap any entry to edit or delete
- **Budgets:** an overall monthly budget plus per-category limits, with colour warnings at 75% and over 100%
- **Goals:** savings goals with progress, add or withdraw money, colour tags
- **Insights:** 6-month income vs expense bar chart, average daily spend, savings rate, month-over-month change, top categories, biggest expense
- **Settings:** 8 currencies (PKR default), light/dark/system theme, CSV export via share sheet, demo data, clear all
- Month switcher on every screen, so you can browse past months
- 18 categories with icons and colours (12 expense, 6 income)

## Build it

### Option A: Android Studio
1. Open the `Spendwise` folder in Android Studio (Ladybug or newer).
2. Let Gradle sync, then press **Run** with a phone or emulator connected.

### Option B: get an APK from GitHub (no Android Studio needed)
1. Push this folder to a new GitHub repo.
2. The included workflow (`.github/workflows/build-apk.yml`) builds automatically.
3. Open the **Actions** tab, pick the latest run, and download `spendwise-apk`. Install it on your phone.

### Option C: command line
```
./gradlew assembleRelease
```
The APK lands in `app/build/outputs/apk/release/`.

> The release build is signed with the debug key so it installs right away. Use your own keystore before publishing on the Play Store.

## Tech
Kotlin 2.1 · Compose BOM 2024.12 · Material 3 · Room 2.6 (KSP) · Navigation Compose · minSdk 26, targetSdk 35

## Project layout
```
app/src/main/java/com/spendwise/app/
  MainActivity.kt          navigation, bottom bar, theme switching
  MainViewModel.kt         state, settings, CSV export, demo data
  data/Database.kt         Room entities and DAO
  data/Model.kt            categories, currency and date formatting
  ui/theme/Theme.kt        colours and typography (light + dark)
  ui/components/           cards, charts, progress bars, rows
  ui/screens/              Home, Activity, Budgets, Goals, Insights, Settings, add/edit sheet
```

Tip: open Settings and tap **Load demo data** to see every screen filled in.
