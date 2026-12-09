# F-Droid inclusion notes

> **Deferred.** F-Droid is not part of the first release: R8 output in AGP 9.5
> is not reproducible (DECISIONS #28, RELEASING.md). This draft is kept for
> when R8 is deterministic.

Nothing here has been submitted. The metadata below is a draft for a merge
request to [fdroiddata](https://gitlab.com/fdroid/fdroiddata), to be filed by
the owner after the first release tag exists. Signing and release steps are in
[RELEASING.md](RELEASING.md); the signing choice is in
[ADR 0003](adr/0003-one-signing-key-for-all-channels.md).

## Checks done against the code

- Licence: GPL-3.0 (`LICENSE`). The file is the plain GPL-3.0 text, so the SPDX
  id below is `GPL-3.0-only`. Change it to `GPL-3.0-or-later` only if the
  source headers say so.
- No network: the manifest requests only `USE_BIOMETRIC`; no `INTERNET`.
  So the network-related anti-features (`Tracking`, `NonFreeNet`, `Ads`) do not apply.
- Dependencies (`gradle/libs.versions.toml`): AndroidX (incl. core-splashscreen, paging), Compose, Room (incl. room-paging), Hilt,
  kotlinx.serialization, coroutines, `net.zetetic:sqlcipher-android`. No
  Firebase, Play Services or other closed SDK, so `NonFreeDep` is not expected.
- Not verified here: whether the F-Droid scanner accepts the prebuilt native
  libraries inside the SQLCipher AAR, and that the build is byte-for-byte
  reproducible. Run `fdroid build` and `fdroid scanner` locally (see below).
  If the scanner objects, the metadata may need `scanignore` or `scandelete`
  entries; ask in the merge request.
- Fastlane text is in `fastlane/metadata/android/en-US/`. Screenshots and the
  icon go under `images/`, added by other work.

## Draft metadata

File: `metadata/io.github.silviodidonna.unswipe.yml` in fdroiddata.

```yaml
Categories:
  - System
License: GPL-3.0-only
AuthorName: silvio-didonna
SourceCode: https://github.com/silvio-didonna/Unswipe
IssueTracker: https://github.com/silvio-didonna/Unswipe/issues
Changelog: https://github.com/silvio-didonna/Unswipe/blob/HEAD/CHANGELOG.md

# AntiFeatures: none expected (no network, no closed dependencies, no ads, no tracking).
# Re-check after `fdroid scanner`.

# Reproducible build (ADR 0003): F-Droid builds from source, compares with the
# APK signed by us and, when they match, publishes our signed APK.
Binaries: https://github.com/silvio-didonna/Unswipe/releases/download/v%v/unswipe-%v.apk
# TODO(owner): use the real asset name from the GitHub release.

# TODO(owner): SHA-256 of the release signing certificate, lower case, no colons.
# Get it with: apksigner verify --print-certs unswipe-1.0.0.apk
# (the "Signer #1 certificate SHA-256 digest" line), or
# keytool -list -v -keystore <keystore> | grep SHA256
AllowedAPKSigningKeys: <signing-key-sha256-placeholder>

AutoName: Unswipe

Builds:
  - versionName: 1.0.0
    versionCode: 10000
    commit: v1.0.0   # placeholder: the tag created by the release
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.0.0
CurrentVersionCode: 1
```

Notes on the fields:

- `Categories`: "System" is a guess. Pick the closest category from the
  [F-Droid list](https://f-droid.org/docs/Build_Metadata_Reference/) when filing.
- `subdir: app` with `gradle: [yes]` builds the release variant of the `:app`
  module. The build has `isMinifyEnabled = true` and a release signing config
  that is only active when the key is available, so F-Droid's build produces an
  unsigned APK to compare with ours.
- `AutoUpdateMode: Version` with `UpdateCheckMode: Tags` makes F-Droid pick up
  later `v*` tags and read `versionName` and `versionCode` from the build file.
  Keep tags named `v<versionName>`.
- Field names and the `Binaries` / `AllowedAPKSigningKeys` behavior come from
  the F-Droid build metadata reference as recalled here; check the current
  reference before filing, because it changes.

## What you must do

1. Publish the first release on GitHub: tag `v1.0.0`, signed APK attached
   ([RELEASING.md](RELEASING.md)).
2. Compute the signing certificate fingerprint and replace the placeholder.
3. Fork fdroiddata, add the file above, run `fdroid lint`,
   `fdroid rewritemeta io.github.silviodidonna.unswipe`,
   `fdroid build -v -l io.github.silviodidonna.unswipe` and `fdroid scanner`.
4. Confirm the reproducible-build verification passes locally
   (`fdroid verify` against the release APK).
5. Open the merge request, and answer reviewer questions about the notification
   listener (local only, no network).
6. Do not change the package id or the signing key afterwards: updates break on
   every channel.
