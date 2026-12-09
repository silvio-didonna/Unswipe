# Unswipe — Functional spec (MVP)

Status: current. Settled choices live in
[DECISIONS.md](DECISIONS.md).

## Platform
- minSdk 26, targetSdk/compileSdk: latest stable at scaffold time.
- Package id: `io.github.silviodidonna.unswipe`.
- Distribution: GitHub Releases only at first; F-Droid deferred (non-reproducible
  R8, DECISIONS #28) and Google Play deferred (registration fee). One signing
  key (ADR 0003).
- No `INTERNET` permission.

## Features

### Capture
- Record every posted notification: source app (package and label), title,
  text (including big text when present), post time, channel id, category,
  notification key.
- Ignore ongoing notifications and system/own-app notifications by default;
  both are toggles in settings.
- Deduplicate updates of the same notification (same key and same content). An identical update still saves an image when the Entry has none yet (apps attach photos late).
- Survive reboots and listener disconnects (`requestRebind` when needed).

- Store the removal time and reason (swiped by the user, cancelled by the app,
  cleared with "clear all"); filter "swiped by me". The detail shows how long
  the Entry was visible (removal time minus its post time; for an Entry created
  by an update, counted from that update).
- Messaging-style notifications: store each message with sender and time.
- Store the labels of the notification's buttons as text.
- Ignore by default: ongoing and foreground-service notifications, group
  summaries, Unswipe's own. System apps are stored and can be ignored per app.

### Attachments (optional, off by default)
- Large picture and chat photos when the system lets the app read them (some
  apps grant access only briefly). No avatars, audio or files.
- Global switch plus per-app exclusion.
- Downscaled to max 1080 px; total cap 500 MB (configurable), oldest removed
  first; same retention as text.
- Stored as encrypted files, referenced from the database (ADR 0004).

### Browse
- Timeline list, newest first, with paging.
- Grouped-by-app view with counts.
- Detail screen for one notification; open the source app when possible.

### Search and filters
- Full-text search across title and text (Room FTS).
- Filter by app; hide apps on an ignore list (ignored apps are not stored).
- Ignoring an app keeps its existing history unless the user also chooses
  "delete its history".

### Export
- JSON (kotlinx.serialization) and CSV, via the Storage Access Framework.
- Export of everything or of one app. Warn that the exported file is not
  encrypted.
- Text only: each attachment is listed but not included.

### Delete and retention
- Delete one entry, all entries of an app, or everything.
- Automatic cleanup after a configurable period: 7, 30 (default), 90 days, or
  never (storage used shown in settings). Runs at most once a day, triggered from the listener and on app
  start (no WorkManager, to avoid the permissions it merges).

### Privacy and security
- All data stays on the device; no analytics, no network.
- Database encrypted with SQLCipher; random passphrase wrapped by an Android
  Keystore key.
- Optional biometric lock (with device credential fallback) when opening the
  app; content hidden in the recent-apps screen (`FLAG_SECURE`) whenever the Lock is on, not only while locked:
  the system takes the recents thumbnail as the app goes to the background, before it locks.
  This also blocks screenshots while the Lock is on.
- Database excluded from cloud backup and device-to-device transfer.
- Lock off by default; when on, locks as soon as the app goes to background,
  with an optional 1 or 5 minute grace period.

### Google Play requirements (deferred)
Play is not used for the first release (registration fee, see DECISIONS #8). Kept
for when Play is added.
- Privacy policy published on GitHub Pages.
- Prominent disclosure screen in onboarding before sending the user to grant
  notification access.
- Data safety form: notification content collected and stored on device only,
  not shared.
- Closed test with 12 testers for 14 days before production (only when Play is added; no longer part of phase 6).

### Permissions (least privilege)
Requested in the manifest, nothing else:
- `USE_BIOMETRIC` (normal, granted at install, no prompt) for the optional
  lock; `USE_FINGERPRINT` is added by androidx.biometric for Android 8.x.
- `<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`: signature-level, defined by androidx.core
  for the app's own receivers (before Android 13); not a request for system access, kept on purpose.

Special access, not a manifest permission:
- Notification access, granted by the user from system settings, with an
  onboarding screen that explains why and links there. If access is revoked
  or the listener stops, history stays browsable and a banner offers to
  re-enable recording. Covered (and, if Play is added, declared in the Play
  Data safety form) by an in-app prominent disclosure.

Avoided on purpose:
- `INTERNET`, `ACCESS_NETWORK_STATE`: no network.
- `QUERY_ALL_PACKAGES`: app names and icons come from a `<queries>` element
  for launcher activities; unknown packages fall back to the package name.
- Storage permissions: export goes through the Storage Access Framework.
- `POST_NOTIFICATIONS`: the app posts no notifications.
- `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE`: the system
  rebinds the listener after boot; no WorkManager.

A release check compares the merged release manifest against this list.

## Out of scope for the MVP
- Sync or cloud backup of any kind.
- Work profile and other users' notifications.
- Encrypted export and import of an export.
- Home screen widget, Wear OS, tablets beyond what adaptive layouts give.

## Phased plan (no code before approval)
1. Project scaffold: Gradle, version catalog, modules, Hilt, CI.
2. Data layer: Room + SQLCipher, FTS, repository, retention worker.
3. `NotificationListenerService` and onboarding for access.
4. Compose UI: timeline, by-app, search, detail, settings, biometric lock.
5. Tests: unit, Compose UI, screenshot, end-to-end.
6. Release: signing, R8, signed APK with checksums on GitHub Releases. F-Droid metadata kept as a draft (deferred).
