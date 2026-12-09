# Releasing

The first release goes to GitHub Releases only, as a signed APK with checksums.
F-Droid and Google Play are deferred (see "Later"). Every channel ships APKs
signed with the same developer key ([ADR 0003](adr/0003-one-signing-key-for-all-channels.md)).
The key is never committed and never created by CI or by an agent.

## Version

One place: `unswipe.versionName` in `gradle.properties`. `versionCode` is derived
as `major*10000 + minor*100 + patch` (1.0.0 is 10000). Bump it, then tag `vX.Y.Z`.

## Create the keystore (once, on your machine)

```sh
keytool -genkeypair -v -keystore unswipe-release.jks -alias unswipe \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Unswipe"
```

`-validity 10000` is about 27 years (Play, if added later, requires the key to be valid past 2033).
Pick strong store and key passwords. Keep the file outside the repository (or rely
on the git-ignored `*.jks`).

Back it up before using it: copy the `.jks` and both passwords to at least two
offline places (for example an encrypted drive and a password manager). Losing the
key blocks updates on every channel.

Print the fingerprint and note it down (users and developer verification need it):

```sh
keytool -list -v -keystore unswipe-release.jks -alias unswipe | grep SHA256
```

## Later: F-Droid and Google Play

F-Droid is deferred until R8 is deterministic (see "Known limitation" and
DECISIONS #28); the draft is in [FDROID.md](FDROID.md). Google Play is deferred
(registration fee). The next subsection applies only if Play is added; the same
key is reused (ADR 0003).

Google plans developer verification for sideloaded apps from 2027. Whether it
will be free is not yet known: to be checked.

### Upload the key to Play App Signing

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
# Later, for Play only: ./gradlew :app:bundleRelease (AAB)
```

Publish: attach `app-release.apk` (rename to `unswipe-X.Y.Z.apk`) and a
`SHA256SUMS` file (`sha256sum unswipe-X.Y.Z.apk > SHA256SUMS`) to the GitHub
Release for tag `vX.Y.Z`.

With nothing configured the build still works and produces
`app-release-unsigned.apk` (used by CI). It never falls back to the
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

### Known limitation: R8 output is not bit-reproducible

Two clean `assembleRelease` builds from the same commit give identical
resources, `classes` jars, KSP/Hilt output and `minifyReleaseWithR8` inputs, but
`classes.dex`, `assets/dexopt/baseline.prof` and the mapping `pg_map_id` differ
in some runs (R8 9.5.29). The same happens with `:app:minifyReleaseWithR8 --rerun`
on unchanged inputs: several distinct outputs were seen in about 8 runs, so the
nondeterminism is inside R8 (class and member naming order, plus one
`residualsignature` type), not in Hilt, KSP, Kotlin, Compose or the ASM transform.
`-XX:ActiveProcessorCount=1` and `proguard-android.txt` (no `-dontoptimize`
effect) did not make it stable; `-dontobfuscate` was not tried (it would only
hide naming, and costs size).

Also, `META-INF/version-control-info.textproto` embeds the git commit hash, so
the APK differs per commit by design.

F-Droid implication: F-Droid cannot byte-match its build against our signed APK,
so the "Reproducible Builds" path fails. Owner decision: F-Droid is deferred,
R8 stays as is, and the first release is GitHub only (DECISIONS #28, ADR 0003
status update). Re-test with newer AGP/R8 before reconsidering.
