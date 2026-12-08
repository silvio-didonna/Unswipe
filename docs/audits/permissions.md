# Permissions and IPC audit

Date: 2026-12-08. Scope: `app/src/main/AndroidManifest.xml`, backup XML, and the merged release manifest
(`app/build/intermediates/packaged_manifests/release/.../AndroidManifest.xml`, from the last release build).
Method: checklist of the `android-permissions-security` skill, read by hand (the skill has no scripts).

## Result: no high or medium findings

| # | Rank | Finding | Evidence |
|---|---|---|---|
| 1 | Info | Only requested permission is `USE_BIOMETRIC`. The merged manifest adds `USE_FINGERPRINT` (androidx.biometric, API < 28) and the signature-level `<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (androidx.core). Both are expected and grant nothing sensitive. No `INTERNET`, `QUERY_ALL_PACKAGES`, storage, boot, foreground-service, `POST_NOTIFICATIONS` or WorkManager permissions | merged manifest lines 11, 22, 24-28 |
| 2 | Info | `UnswipeListenerService` is `exported="true"` and protected by `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE` (system-only). It declares no custom IPC, AIDL or caller-identity checks | `AndroidManifest.xml` service block |
| 3 | Info | `MainActivity` is exported only as the launcher; no other intent filters, no deep links | `AndroidManifest.xml` |
| 4 | Info | Library components: `androidx.startup.InitializationProvider` is `exported="false"`; `ProfileInstallReceiver` is exported but requires `android.permission.DUMP` (shell only), the standard androidx configuration | merged manifest lines 62-105 |
| 5 | Info | No custom `<permission>` with weak protection level, no app `ContentProvider`/`FileProvider`, no `grant-uri-permission`, no `PendingIntent`, `sendBroadcast` or `registerReceiver` in `app/src/main` | grep |
| 6 | Info | Backup: `allowBackup="false"`, `fullBackupContent=@xml/backup_rules`, `dataExtractionRules=@xml/data_extraction_rules`; both XML files exclude root, file, database, sharedpref and external for cloud backup and device transfer | `res/xml/*.xml` |
| 7 | Info | `<queries>` uses a launcher intent instead of `QUERY_ALL_PACKAGES` | `AndroidManifest.xml` |

Not checked: runtime behaviour on a device; `debuggable` is not set in the manifest (release default is false).
Recommendation: re-inspect the merged release manifest after every dependency change (CLAUDE.md rule 6).
