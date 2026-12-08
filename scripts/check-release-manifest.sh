#!/usr/bin/env bash
# Fails if the merged RELEASE manifest requests a permission outside the SPEC allowlist (CLAUDE.md rule 6).
# Usage: check-release-manifest.sh [path/to/AndroidManifest.xml]  (default: the merged release manifest). Run after: ./gradlew :app:assembleRelease   (or processReleaseManifest)
set -euo pipefail
cd "$(dirname "$0")/.."

PKG=io.github.silviodidonna.unswipe
ALLOWED="android.permission.USE_BIOMETRIC
android.permission.USE_FINGERPRINT
$PKG.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"

MANIFEST=${1:-app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml}
[ -r "$MANIFEST" ] || { echo "FAIL: merged release manifest not readable: $MANIFEST (run ./gradlew :app:processReleaseManifest first)" >&2; exit 2; }

# Matches uses-permission, uses-permission-sdk-23 and uses-permission-sdk-m; the name may sit on a later line.
FOUND=$(tr '\n' ' ' < "$MANIFEST" | { grep -oE '<uses-permission[a-z0-9-]*[^>]*>' || true; } \
  | { grep -oE 'android:name="[^"]+"' || true; } | cut -d'"' -f2 | sort -u)

echo "Merged release manifest: $MANIFEST"
echo "uses-permission entries:"; echo "${FOUND:-<none>}" | sed 's/^/  /'

BAD=$(comm -23 <(echo "$FOUND" | sed '/^$/d') <(echo "$ALLOWED" | sort -u) || true)
if [ -n "$BAD" ]; then
  echo "FAIL: permissions not allowed by SPEC:" >&2; echo "$BAD" | sed 's/^/  /' >&2; exit 1
fi
echo "OK: only allowed permissions."
