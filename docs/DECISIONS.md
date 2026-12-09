# Decisions

Hard-to-reverse choices with real trade-offs also have an ADR in `docs/adr/`.
Domain terms are defined in `CONTEXT.md`.

| # | Topic | Decision | Status |
|---|---|---|---|
| 1 | App name | Unswipe. No notification app with this name found on GitHub, F-Droid or Play Store (Dec 2026). | Settled |
| 2 | License | GPL-3.0 | Settled |
| 3 | Dependency injection | Hilt | Settled |
| 4 | Encryption | SQLCipher database + optional biometric **Lock** ([ADR 0001](adr/0001-sqlcipher-database.md)) | Settled |
| 5 | minSdk | 26 | Settled |
| 6 | Retention | Configurable 7/30/90 days or never; default 30 | Settled |
| 7 | Package id | `io.github.silviodidonna.unswipe` (cannot change after the first release) | Settled |
| 8 | Distribution | First release on GitHub Releases only (signed APK + checksums). F-Droid deferred (#28); Google Play deferred: the registration fee is not paid for now. Play documents (`docs/store/*`, `docs/audits/play-policy.md`) are kept for later | Deferred (F-Droid, Play) |
| 9 | Entries | One **Entry** per distinct content of a **Notification**; identical and progress-only updates skipped, except that an identical update still saves an **Attachment** when the **Entry** has none yet (photos arrive late). The detail shows the visible duration (removal minus post time) | Settled |
| 10 | Removal | Store **Removal** time and **Removal reason**; filter "swiped by me" | Settled |
| 11 | Default ignore | Ongoing/foreground-service notifications, group summaries, Unswipe itself. System apps stored, can be ignored per app | Settled |
| 12 | Messaging notifications | Each **Message** stored with sender and time, searchable individually. Chat apps resend the whole conversation on every update, so an **Entry** stores only the **Messages** not already stored for that **Notification** (matched by sender, time and text, tolerating the app dropping old ones); the first **Entry** is complete and a conversation reset stores everything. Database migration 1→2 removes the repeated copies stored by 1.0.0, keeping the first. A **Message** that disappears from the middle of a later update (WhatsApp removes deleted ones from the list, with no marker) is flagged as deleted or edited by the sender, with its **Entry**, and shown as such in the timeline and detail; old **Messages** dropped from the front are not. When an identical plain **Entry** (no **Messages**) is followed at once by the same one with **Messages**, they are attached to the existing **Entry**; old duplicates are left alone. Migration 2→3 adds the two nullable deletion columns. Search results highlight the matched word | Settled |
| 13 | Non-text content | Optional **Attachments**: large picture and chat photos when readable; **Action labels** always stored as text; no avatars, audio or files | Settled |
| 14 | Export | Unencrypted JSON/CSV with an explicit warning; encrypted export after the MVP | Settled |
| 15 | Lock | Off by default; locks when the app goes to background, optional 1 or 5 minute grace | Settled |
| 16 | Work profile / multi-user | Out of scope for the MVP | Settled |
| 17 | Attachment storage | Encrypted files in app-private storage, key in Android Keystore, referenced from the database ([ADR 0004](adr/0004-attachments-as-encrypted-files.md)) | Settled |
| 18 | Attachment limits | Downscaled to max 1080 px; total cap 500 MB (configurable), oldest removed first; same retention as text | Settled |
| 19 | Attachment switch | Global switch, off by default, plus per-app exclusion | Settled |
| 20 | Signing | One developer signing key, used for GitHub Releases now; Play can be added later with the same key, uploaded to Play App Signing. F-Droid reproducible-build path blocked, see #28 ([ADR 0003](adr/0003-one-signing-key-for-all-channels.md)) | Settled |
| 21 | Play requirements | Privacy policy on GitHub Pages; prominent disclosure in onboarding before asking for notification access; Data safety form; 12-tester, 14-day closed test. Deferred with Play (registration fee), to do only when Play is added | Deferred |
| 22 | Export and attachments | Export is text only; each **Attachment** is listed but not included. ZIP export with images after the MVP | Settled |
| 23 | Ignoring an app with history | New **Notifications** are no longer stored; existing **Entries** stay unless the user also chooses "delete its history" | Settled |
| 24 | Retention "never" | Storage used shown in settings; no automatic cap on text; the 500 MB cap applies to **Attachments** only | Settled |
| 25 | Notification access revoked | History stays browsable; a banner says recording is stopped, with a button to re-enable it | Settled |
| 26 | Hidden-content notifications | Store whatever Android provides; no special handling (database encrypted, optional **Lock**) | Settled |
| 27 | Gradle modules | Single `:app` module; UI/Domain/Data layers as packages. Split only if build times or visibility needs call for it (Android modularization guide: small codebases gain little) | Settled |
| 28 | F-Droid deferred: non-reproducible R8 | R8 in AGP 9.5 (R8 9.5.29) gives different `classes.dex` on clean builds of the same commit, so F-Droid cannot rebuild an APK identical to ours. R8 stays enabled. Not submitted to F-Droid for now. Re-test trigger: a newer AGP/R8 release; if two clean `assembleRelease` builds match (`docs/RELEASING.md`, Reproducibility), revisit | Deferred |
| 29 | OEM background kill protection | A "Keep recording on" guidance screen (battery settings, per-brand steps, lock in recents) with no extra permission (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is not used) and no `<queries>`. Brand settings buttons try a short list of explicit vendor activities, best effort: the component names are unverified and not stable across OS versions, so each launch falls back to the app's system details page. A "capture looks stopped" card shows when the listener looks alive but the newest **Entry** is older than a threshold (default 12 h; 6, 12, 24 or 48 h in Settings); dismissing it hides it until a newer **Entry** arrives. A one-time offer card is shown the first time recording is active | Settled |
| 30 | Rebind after app update | A manifest receiver for `MY_PACKAGE_REPLACED` (not exported, no permission) calls `requestRebind()` when notification access is granted, because the system was measured to leave the listener unbound after `adb install -r` until the app is opened. On a Honor phone `requestRebind()` alone was not enough, so a fallback disables then re-enables our own listener component (`restartListenerComponent()`, needs no permission) right after the update, and from the ViewModel 5 s after a failed rebind, every 30 s, at most 3 times. `RECEIVE_BOOT_COMPLETED` stays forbidden ([ADR 0002](adr/0002-least-permissions-no-workmanager.md)) | Settled |
| 31 | Multi-select app filter | The timeline filters by several apps at once: Material filter chips for the selected apps plus an "Apps" chip that opens a bottom sheet with a checkbox per app. An empty selection means all apps. An app-scoped timeline (opened from the by-app list) has no app chips | Settled |
| 32 | Splash gate | The splash screen stays until the all-apps timeline has its first page (or onboarding is shown, which has no timeline), capped at 1.5 s (`StartupGate.MAX_HOLD_MILLIS`) so a slow query never blocks launch | Settled |
| 33 | Listener connect grace | No "stopped" banner for 15 s after start (`CONNECT_GRACE_MILLIS`): the system was measured to bind the listener about 7 s after a cold start on a test phone, so 15 s leaves a margin. After the grace an unbound listener shows the banner and triggers a rebind | Settled |

Other constraints: no network access, least permissions ([ADR 0002](adr/0002-least-permissions-no-workmanager.md)), no proprietary
dependencies (F-Droid), English for code, docs and commits.
