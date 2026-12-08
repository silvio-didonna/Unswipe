# Releasing

All channels (GitHub, F-Droid, Google Play) ship APKs signed with the same
developer key ([ADR 0003](adr/0003-one-signing-key-for-all-channels.md)). The key
is never committed and never created by CI or by an agent.

## Version

One place: `unswipe.versionName` in `gradle.properties`. `versionCode` is derived
as `major*10000 + minor*100 + patch` (0.1.0 is 100). Bump it, then tag `vX.Y.Z`.

## Create the keystore (once, on your machine)

```sh
keytool -genkeypair -v -keystore unswipe-release.jks -alias unswipe \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Unswipe"
```

`-validity 10000` is about 27 years (Play requires the key to be valid past 2033).
Pick strong store and key passwords. Keep the file outside the repository (or rely
on the git-ignored `*.jks`).

Back it up before using it: copy the `.jks` and both passwords to at least two
offline places (for example an encrypted drive and a password manager). Losing the
key blocks updates on every channel.

Print the fingerprint and note it down (F-Droid and developer verification need it):

```sh
keytool -list -v -keystore unswipe-release.jks -alias unswipe | grep SHA256
```

## Upload the key to Play App Signing

Per ADR 0003 Play re-signs with our own key, not a Google-generated one. In Play
Console, when you create the app, choose "Export and upload a key from a Java keystore" and
export the key with Google's PEPK tool:

```sh
java -jar pepk.jar --keystore=unswipe-release.jks --alias=unswipe \
  --output=unswipe-play-key.zip --include-cert --rsa-aep-encryption \
  --encryption-key-path=<encryption_public_key.pem from Play Console>
```

Upload `unswipe-play-key.zip`, then delete it. This is permanent for the app: if
you prefer an upload key instead, Play keeps its own app signing key and the APKs
from GitHub and F-Droid will not be update-compatible with the Play install.

## Build the signed release

Either create a git-ignored `keystore.properties` in the repo root:

```properties
storeFile=/absolute/path/unswipe-release.jks
storePassword=...
keyAlias=unswipe
keyPassword=...
```

or export `UNSWIPE_KEYSTORE_FILE`, `UNSWIPE_KEYSTORE_PASSWORD`,
`UNSWIPE_KEY_ALIAS` and `UNSWIPE_KEY_PASSWORD`. Then:

```sh
./gradlew clean :app:assembleRelease    # app/build/outputs/apk/release/app-release.apk
./gradlew :app:bundleRelease            # AAB for Play
```

With nothing configured the build still works and produces
`app-release-unsigned.apk` (used by CI and F-Droid). It never falls back to the
debug key.

## Verify

```sh
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

The certificate SHA-256 must equal the fingerprint you noted. Then check the
permissions: `scripts/check-release-manifest.sh`.

## Reproducibility

Dependency metadata is excluded from the APK and AAB and the build embeds no
timestamp or VCS data. Compare two clean builds with
`./gradlew clean :app:assembleRelease` and `sha256sum` on the unsigned APK.
