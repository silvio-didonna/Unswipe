# Unswipe privacy policy

Last updated: 2026-12-09 (version 1.0.1). Applies to the Unswipe app
(`io.github.silviodidonna.unswipe`), distributed on GitHub Releases (F-Droid and Google Play
may follow later).

**Short version:** Unswipe saves your notifications on your phone, encrypted,
and sends them nowhere. It works fully offline: it has no internet permission, no analytics, no ads
and no account.

## What Unswipe stores

When you grant notification access, Unswipe saves a copy of each notification
your phone receives, as one or more entries:

- the app that posted it (package name and app name);
- title, text and long text;
- the time it was posted, its channel id and category;
- for chat notifications, each message with its sender and time;
- the labels of the notification's buttons (for example "Reply");
- when and why it was removed: swiped by you, cancelled by the app, or cleared
  with "clear all".

Only if you turn it on (it is off by default), Unswipe also saves the large
picture of a notification or a photo in a chat message, downscaled to at most
1080 px.

Unswipe also stores your settings (retention period, lock, image options) and
the list of apps you ignore.

By default Unswipe does not save ongoing notifications (for example a media
player), group summaries, or its own notifications.

Notifications can contain private messages and one-time codes. Unswipe stores
whatever Android gives it for a notification.

## Where it is stored

Only on your device, in the app's private storage. Unswipe has no
`INTERNET` permission, so it cannot send data over the network. It has no
analytics, crash reporting, advertising or other third-party services, and no
servers. We never receive your data.

## Encryption

- The notification database is encrypted with SQLCipher. Its passphrase is
  random, created on first run and stored wrapped by a key held in the Android
  Keystore.
- Saved images are separate files, encrypted with a key held in the Android
  Keystore.
- If Android loses that key (some device restores can do this), the history
  cannot be read again.
- Your settings and the ignore list for images are kept in the app's private
  preferences and are not encrypted by Unswipe.

## Lock

You can turn on a Lock (off by default). The app then asks for your biometrics
or your device PIN, pattern or password when you return to it, immediately or
after a 1 or 5 minute grace period. While the Lock is on, the app is hidden in
the recent-apps view and screenshots of it are blocked. The Lock protects the
app screen; the encryption above protects the stored files.

## Export

You can export your notifications to a JSON or CSV file that you choose, with
the system file picker. **The exported file is not encrypted.** Any app that
can open it can read your notifications, and it is not protected by Unswipe's
encryption or Lock. Images are not included in an export; only their file names
are listed. Unswipe does not send the file anywhere; what happens to it
afterwards depends on where you save it.

## Deleting your data

- Delete one notification, or all saved notifications of one app, from the app.
- "Delete all data" in Settings removes every saved notification and image.
- Old notifications are deleted automatically after 7, 30 (default) or 90 days,
  or never, as you choose in Settings.
- Uninstalling Unswipe removes its data from your phone. Files you exported
  stay where you saved them until you delete them.

## Backups

Unswipe excludes its database, images, passphrase and settings from Android
cloud backup and from device-to-device transfer. A new phone starts with an
empty history.

## Notification access

Android lets an app read notifications only after you grant "Notification
access" in system settings. Unswipe explains this on first launch and then
opens that screen. It uses the access only to save notifications as described
above. You can revoke it at any time in system settings; your saved history
stays in the app, and recording stops until you turn access back on.

## Permissions

Unswipe requests only `USE_BIOMETRIC` (for the optional Lock), plus
`USE_FINGERPRINT`, which the biometric library adds on Android 8.x. Notification
access is the system setting described above, not a manifest permission. After
an app update Unswipe also receives the system's "my package replaced" broadcast,
sent only to Unswipe, to reconnect to notifications; it needs no permission. There
is no network, storage, contacts, location, microphone or camera permission.

## Children

Unswipe is not directed at children and collects no personal information from
anyone, because it sends no data off the device.

## Changes

If this policy changes, the new version will be published in this repository
with a new "Last updated" entry. History is at
https://github.com/silvio-didonna/Unswipe/commits/main/docs/PRIVACY.md.

## Contact

Open an issue at https://github.com/silvio-didonna/Unswipe/issues. Do not post
notification content in an issue.
