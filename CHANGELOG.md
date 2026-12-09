# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [1.0.1] - 2026-12-09

### Changed

- Conversations: each notification now stores only the messages that are new
  compared with the previous one, so search no longer returns later entries that
  merely repeat an older message. The matching word is highlighted in the results.
  The database migrates to version 3 on first start; existing history is kept.
- Messages that the sender deleted or edited are marked in the detail screen.
- Material 3 alignment: filter chips, search bar with a Search keyboard action,
  larger touch targets, a radio choice in the export dialog, icons on action rows.

### Fixed

- Images that arrive late (for example from WhatsApp) are now saved.
- The detail screen shows how long a notification was visible.

## [1.0.0] - 2026-12-09

First release (versionCode 10000), distributed as a signed APK on GitHub Releases only; F-Droid and Google Play are deferred.

### Added

- The listener reconnects after an app update: a non-exported `MY_PACKAGE_REPLACED`
  receiver asks the system to rebind when notification access is granted. It adds
  no permission.
- The "recording stopped" banner explains, when access is on but the listener is
  not connected, to turn Unswipe off and on in the notification access settings.
- Privacy is stated up front: the README, onboarding and store descriptions say
  the app does not request internet permission, and Settings has a Privacy section
  (no internet permission, history stored only on this device and encrypted, no
  analytics).
- Notification history: every posted notification is saved with its app, title,
  text, long text, post time, channel and category. Identical and progress-only
  updates do not create a new entry.
- Chat notifications are saved message by message, with sender and time, and
  the labels of the notification's buttons are saved as text.
- Removal time and reason (swiped, cancelled by the app, cleared with "clear
  all"), with a "swiped by me" filter.
- Timeline with paging, by-app view with counts, detail screen with a shortcut
  to open the source app.
- Full-text search across titles, text and messages, and a filter by app.
- Ignored apps: new notifications are no longer saved, with an option to delete
  the app's existing history. Ongoing notifications, group summaries and
  Unswipe's own notifications are not saved by default.
- Optional images (off by default): large picture and chat photos, downscaled
  to 1080 px, stored as encrypted files, with a size cap (default 500 MB) and a
  per-app exclusion.
- Export to JSON or CSV through the system file picker, for all notifications
  or one app, with a warning that the file is not encrypted. Images are not
  included.
- Automatic cleanup after 7, 30 (default) or 90 days, or never; delete one
  notification, one app's history, or all data.
- Notification access onboarding with an in-app disclosure, and a banner that
  offers to turn recording back on when access is revoked or the listener
  stops.
- Optional Lock with biometrics or device credential, an immediate, 1 or
  5 minute grace period, and a hidden recent-apps preview while it is on.
- "Keep recording on" screen with steps against phones that stop background
  apps (battery settings, brand-specific autostart steps, lock in recents),
  a one-time offer on the timeline, and a card when no new notification was
  saved for 12 hours (6, 12, 24 or 48 hours in Settings). No new permissions.

### Security and privacy

- Database encrypted with SQLCipher; the passphrase is random and wrapped by an
  Android Keystore key.
- No `INTERNET` permission, no analytics. The only requested permission is
  `USE_BIOMETRIC`.
- Database, images and settings are excluded from cloud backup and device
  transfer.
