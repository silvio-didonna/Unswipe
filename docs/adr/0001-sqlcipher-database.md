# Encrypt the database with SQLCipher

Notification history holds messages and one-time codes, so the Room database is
encrypted with SQLCipher (`net.zetetic:sqlcipher-android`) on top of Android's
own file-based encryption. The passphrase is random, generated on first run and
stored wrapped by an Android Keystore key, so a copied database file or a rooted
backup is unreadable.

## Considered Options

- Rely only on the app sandbox and file-based encryption: simpler and smaller,
  but the data is readable from any root-level or forensic copy.
- Encrypt per field in application code: breaks full-text search.

## Consequences

Larger APK (native SQLCipher libraries), and moving away later needs a data
migration. Losing the Keystore key (for example after some device restores)
means losing the history; this is accepted, since the history never leaves the
device by design.
