# Least permissions: no WorkManager, no QUERY_ALL_PACKAGES

The app requests only `USE_BIOMETRIC` (and `USE_FINGERPRINT`, added by
androidx.biometric). WorkManager is not used, even though it is the usual tool
for periodic cleanup, because it merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`,
`RECEIVE_BOOT_COMPLETED` and `FOREGROUND_SERVICE` into the manifest; retention
cleanup runs from the always-bound notification listener and on app start.
App names and icons come from a `<queries>` launcher intent instead of
`QUERY_ALL_PACKAGES`, which Play restricts.

## Consequences

Cleanup can be late if the listener is not running, which only delays deletion.
Packages without a launcher activity show their package name.
