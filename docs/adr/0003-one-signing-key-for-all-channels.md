# One signing key for Google Play, GitHub and F-Droid

Android only updates an app with an APK signed by the same key. To let users
move between Play, GitHub Releases and F-Droid without losing their history,
all channels ship APKs signed with the developer's own key: the key is uploaded
to Play App Signing instead of letting Google generate one, and F-Droid
publishes the developer-signed APK after verifying a reproducible build. The
same key is registered for Android developer verification.

## Considered Options

- Google-generated Play signing key and F-Droid's own key: no key to guard,
  but three incompatible installs of the same package id.

## Consequences

The key must be backed up safely and never committed; losing it blocks all
updates on every channel. Builds must stay reproducible.
