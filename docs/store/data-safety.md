# Google Play Data safety answers

Basis: Play's Data safety guidance defines "collect" as transmitting user data
off the device. Unswipe has no `INTERNET` permission and no code that opens a
network connection, so it transmits nothing. Re-read each question in the
Console before submitting; the form changes. This was checked against the
code on branch `phase-6-release`.

## What the code does

| Fact | Evidence |
|---|---|
| No network | Manifest has `USE_BIOMETRIC` only; no `INTERNET`. No `java.net`, `http` or socket code in `app/src/main` |
| Notification content stored on device | `UnswipeListenerService` reads `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_BIG_TEXT`, actions, messaging-style messages, optional pictures; `CaptureRecorder` writes them to Room |
| Database encrypted | SQLCipher; 32-byte random passphrase wrapped by an Android Keystore AES-GCM key (`Passphrase.kt`, stored in `noBackupFilesDir/db.key`) |
| Images encrypted | AES-GCM via a separate Keystore key (`AttachmentStore`), off by default |
| In-app deletion | Entry, per-app and "Delete all data" (`DataEraser`); retention 7/30/90 days or never |
| Backup excluded | `allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml` exclude cloud backup and device transfer |
| Export | SAF `CreateDocument` for JSON or CSV; unencrypted, user-chosen location, warning in the dialog |
| No logging of content | No `Log` calls in `app/src/main`; listener errors are swallowed on purpose |
| Other SDKs | No Firebase, Play Services, analytics or ads SDKs (see `gradle/libs.versions.toml`) |

## Answers

**Does your app collect or share any of the required user data types?**
No. Play counts data as collected only when it leaves the device. Notification
content is processed and stored only on the device, never transmitted, and no
data is shared with third parties. Select "No data collected" and "No data
shared".

Because of that answer the Console does not ask the per-type questions below.
They are listed with the answer that would apply, in case the Console or a
reviewer asks.

| Question | Answer |
|---|---|
| Data types collected (messages, app info, etc.) | None. Notification text can contain messages, so the data is of the "Messages" kind in nature, but it is not collected in Play's sense |
| Data shared with third parties | None |
| Is all of the data collected encrypted in transit? | Not applicable: nothing is transmitted. Do not tick "yes" for a transfer that does not exist |
| Data processed ephemerally | Not applicable |
| Required or optional | Not applicable. Notification access is user-granted and optional in the sense that the app works only after it is granted |
| Purpose | Not applicable; if asked, app functionality only. No analytics, personalization, advertising or marketing |
| Can users request that data be deleted? | Not applicable to the form; in practice yes, in-app: delete one notification, one app's history, or all data; automatic retention; uninstall removes everything on the device |
| Security practices: data encrypted at rest | Not a form question for uncollected data; true on the device (SQLCipher plus Keystore). State it in the privacy policy, which already does |
| Independent security review | No |
| Follows Play Families policy | No (not a Families app) |
| Privacy policy URL | See [play-listing.md](play-listing.md) |

## Mapping to the play-policy-insights findings

The project skill `.claude/skills/play-policy-insights` defines three audit
goals. Its scripted audit was not run for this document (the Skill tool could
not load it, and manual auditing is not its fallback), so run it before
submitting: `python3 .claude/skills/play-policy-insights/scripts/orchestrator.py init app`.
The table below is a manual read of the same areas and is not that report.

| Domain | Manual finding |
|---|---|
| Permissions and APIs hygiene | Only `USE_BIOMETRIC` requested; `<queries>` instead of `QUERY_ALL_PACKAGES`; no storage, boot, foreground service or network permissions. Listener service is `exported="true"` but protected by `BIND_NOTIFICATION_LISTENER_SERVICE`, which only the system holds. The launcher activity is exported as required |
| Data safety and privacy | No data leaves the device; matches the answers above. Disclosure screen exists. See open issues |
| User account and identity | No accounts, sign-in or demo credentials; nothing to provide to reviewers except instructions to grant notification access |

For reviewers (App access section): no login. Install, open, tap Continue and
enable "Unswipe" in Notification access; notifications from any app then
appear in the timeline.

## Open issues

Gaps between the code and what Play or the privacy policy expect. None is
fixed here, because `app/` belongs to other work.

1. **No in-app privacy policy link.** Play expects a privacy policy link in the
   store listing and inside the app. The app has no link and no `INTERNET`
   permission; opening the browser with an `ACTION_VIEW` intent would not need
   one. Suggested: a "Privacy policy" row in Settings.
2. **Disclosure has no decline option.** `OnboardingScreen` shows only
   "Continue to Settings". Play's prominent disclosure policy asks for
   an affirmative consent action; leaving the screen is the only way to decline.
   Consider a "Not now" button. The text also omits retention (30 days by
   default) and the option to export.
3. **Disclosure does not link the privacy policy.** Play expects the
   disclosure to appear in-app, apart from the policy, so this is not a
   violation, but a link would help (see issue 1).
4. **`FLAG_SECURE` is set whenever the Lock is on**, not only while locked as
   `docs/SPEC.md` says (`MainActivity` collects `lock.secure`). The privacy
   policy and store text describe the code's behavior. It also blocks screenshots while the Lock is on.
5. **Settings and excluded-app list are not encrypted.** SharedPreferences
   (`capture`) holds the settings and the package names excluded from image
   saving. They are excluded from backup. The ignored-app list is in the
   encrypted database. The policy says so.
6. **Lock does not gate data access.** `MainActivity` keeps the UI composed
   under the Lock, and the database is open while locked. The policy describes
   the Lock as protecting the app screen.
7. **Notification text may include other people's data and one-time codes.**
   Not a form gap; the policy warns about it, and the disclosure names the
   categories read.
8. **Privacy policy URL and contact email are not set.** GitHub Pages must be
   enabled for `docs/`; the Console requires a developer contact email, which is
   not in this public repo.
9. **Play's rules on notification listeners, the 12-tester rule and the
   developer verification requirement** are recalled from the SPEC and ADR 0003,
   not checked online. Verify them in Play Console help before the production
   request.
