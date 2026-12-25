# TaskLock (Android)

A **Good Lock–style modular hub app** for tasks and automation, built with **Kotlin**, **Jetpack Compose (Material 3)**, **DataStore**, and **WorkManager**. Install or uninstall individual plugins to enable only the features you want.

## Modules

- **`:app`** — The **TaskLock** hub app:
  - Category filter chips (`All`, `Files`, `Automation`, `Security`, `Utilities`)
  - **Installed** and **Available to Install** plugin sections
  - Persistent install/uninstall state via DataStore (`PluginStorePreferences`)
  - Launches any installed plugin inside the hub with back navigation
- **`:plugin-api`** — Shared plugin contract (`TaskPlugin`, `PluginMetadata`, `PluginCategory`)
- **`:plugins:download-organizer`** — First full plugin for TaskLock:
  - Moves files from `Downloads` into category subfolders after a selected time period
  - Auto-organize background scheduling via WorkManager
  - **Safe ZIP Inspector** backed by VirusTotal API v3

## Adding a New Plugin

1. Create a new Android library module under `plugins/<your-plugin>/` and add it to `settings.gradle.kts`.
2. Depend on `implementation(project(":plugin-api"))`.
3. Implement `TaskPlugin` (`metadata`, `onUninstall(context)`, and `@Composable fun Content(...)`).
4. Add an instance to `PluginRegistry.allPlugins` in `app/src/main/java/com/example/tasklock/plugins/PluginRegistry.kt`.

## How to Run

1. Open `/home/antigravity/TaskLock` in **Android Studio** (Koala or newer).
2. Sync Gradle and run the `:app` configuration on an Android 8.0+ (`minSdk = 26`) device or emulator.
3. In the hub, tap **Install** on **Download Organizer**, then tap **Open** to use it.
