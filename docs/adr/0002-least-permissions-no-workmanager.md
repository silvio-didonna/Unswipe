# Least permissions: no WorkManager, no QUERY_ALL_PACKAGES

The app requests only `USE_BIOMETRIC` (and `USE_FINGERPRINT`, added by
androidx.biometric). The merged manifest also has androidx.core's signature-level
`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which only our own signature can use; it is kept. WorkManager is not used, even though it is the usual tool
for periodic cleanup, because it merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`,
`RECEIVE_BOOT_COMPLETED` and `FOREGROUND_SERVICE` into the manifest; retention
cleanup runs from the always-bound notification listener and on app start.
App names and icons come from a `<queries>` launcher intent instead of
`QUERY_ALL_PACKAGES`, which Play restricts.

After an app update the system may not rebind the listener until the app is
opened (measured on a device). A manifest receiver for `MY_PACKAGE_REPLACED`
(not exported, no permission; the broadcast goes only to the updated app, so it
is delivered to manifest receivers: `kb://android/about/versions/oreo/background`)
asks for a rebind. It is not `RECEIVE_BOOT_COMPLETED`, which stays forbidden.
On a Honor phone the rebind request alone left the listener unbound for minutes, so as a fallback the app also
disables and re-enables its own listener component (`PackageManager.setComponentEnabledSetting`, `DONT_KILL_APP`),
which makes the system rebind it; changing the state of an own component needs no permission.

## Consequences

Cleanup can be late if the listener is not running, which only delays deletion.
Packages without a launcher activity show their package name.
