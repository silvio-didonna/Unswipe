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
updates on every channel. Builds should stay reproducible; today they are not (R8), see the status update below.

## Status update (first release)

The key is still a single developer key. The F-Droid reproducible-build path is
blocked: R8 (AGP 9.5) output is not deterministic, so F-Droid cannot rebuild an
identical APK (DECISIONS #28, RELEASING.md). The first release is GitHub only;
F-Droid and Play are deferred. Options when revisiting F-Droid: wait for a
deterministic R8, or accept F-Droid signing its own build (a separate key, so
no in-place updates between F-Droid and the other channels).
