# Unswipe — Android notification history

## Goal
Free, open source (GPL-3.0), offline Android app that stores the notification
history locally, with search, per-app filters and export. Distributed on
GitHub Releases first (signed APK); F-Droid and Google Play later. All channels use the same signing key.

Read before planning: `docs/SPEC.md` (what to build), `docs/DECISIONS.md`
(what is settled and what is still open), `CONTEXT.md` (domain language: use
its terms in code and docs), `docs/adr/` (why the non-obvious choices were
made), `docs/HANDOFF.md` (background).
Do not act on an open decision: ask.

## Stack
Kotlin, Jetpack Compose, Material 3, Navigation 3, Room, DataStore,
Coroutines/Flow, Hilt, kotlinx.serialization,
SQLCipher (`net.zetetic:sqlcipher-android`, not the deprecated
`android-database-sqlcipher`), androidx.biometric, MVVM with UI/Domain/Data layers,
Gradle version catalog (`gradle/libs.versions.toml`), AGP 9.

## Tooling
- Plugins: `android-cli` (Android CLI: docs, emulator, layout, screen),
  `chrisbanes-skills` (Compose and Kotlin practices), `ponytail` (minimal
  code). Android skills are installed per project with
  `android skills add --agent=claude-code --project=.` and committed.
- At the start of a coding task, check which of these are loaded. If one is
  missing (for example in a cloud session without the plugins), say so in one
  line and follow the matching rule below by hand: read the official page on
  developer.android.com instead of `android docs`, and apply the Ponytail rule.
- Work that needs the emulator or a device runs on the developer's machine.

## Rules
1. Before writing Android code, consult the installed Android skills and run
   `android docs`. Do not rely on memory for recent APIs (Navigation 3, AGP 9,
   edge-to-edge, predictive back).
2. Follow the official Android architecture guidance: UI → ViewModel →
   (use case) → repository → data source. Repositories expose `Flow`.
3. Ponytail: smallest complete change, but never skip a required layer
   (repository, ViewModel, tests) to save lines.
4. No data leaves the device. No analytics, no crash reporting services, no
   `INTERNET` permission. Exclude the database from cloud backup and device
   transfer (`dataExtractionRules`, `fullBackupContent`).
5. The database is encrypted with SQLCipher. The passphrase is random, generated
   on first run and stored wrapped by an Android Keystore key; it is never
   hard-coded, logged or exported. The optional biometric lock gates the UI
   (androidx.biometric, with device credential fallback). Check the current
   SQLCipher and Room integration docs before wiring it.
6. Least permissions. The only `uses-permission` allowed is `USE_BIOMETRIC`
   (plus `USE_FINGERPRINT`, which androidx.biometric adds for API < 28). The merged manifest also
   carries `<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a signature-level permission androidx.core
   defines for the app itself (protects internal receivers before Android 13): keep it, it grants nothing.
   Notification access comes from `BIND_NOTIFICATION_LISTENER_SERVICE` on the
   service, which is not a requested permission. Do not add `INTERNET`,
   `QUERY_ALL_PACKAGES` (use a `<queries>` launcher intent instead),
   `RECEIVE_BOOT_COMPLETED`, `POST_NOTIFICATIONS`, storage or foreground
   service permissions. Do not use WorkManager: it merges
   `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` and
   `FOREGROUND_SERVICE`; run retention cleanup from the listener and on app
   start instead. After any dependency change, inspect the merged release
   manifest and remove or justify every new permission.
7. No proprietary dependencies (Firebase, Google Play Services, closed SDKs):
   the app must stay F-Droid compatible. New dependencies need a one-line
   justification in the PR.
8. Every piece of logic has a test. Build, lint and run tests before saying a
   task is done; report failures with their output.
9. Small commits, clear English messages, one feature per branch. Never commit
   keystores, `local.properties` or signing configs.
10. Code, comments, docs and commits in English.

## Commands
- Build: `./gradlew assembleDebug`
- Unit tests: `./gradlew testDebugUnitTest`
- Lint: `./gradlew lint`
- Screenshots (Roborazzi, JVM, references in `app/src/test/screenshots`): verify with `./gradlew verifyRoborazziDebug`
  (CI does this); after an intended UI change re-record with `./gradlew recordRoborazziDebug` and commit the images.
- Instrumented tests (needs a device): `./gradlew connectedDebugAndroidTest`
- Device: `android emulator`, `android layout`, `android screen`

## Notification listener notes
- Core component: a `NotificationListenerService` declared with
  `BIND_NOTIFICATION_LISTENER_SERVICE`; the user grants access from system
  settings. Handle the "access not granted" and "listener disconnected" states
  in the UI.
- Keep `onNotificationPosted` fast: map to a domain model and hand off to the
  repository on a background dispatcher.
- Treat notification content as sensitive data: never log it.
