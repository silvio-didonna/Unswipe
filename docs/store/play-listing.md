# Google Play listing

Draft text and answers for Play Console. Nothing here is submitted; the owner
copies it into the Console. Terms follow [CONTEXT.md](../../CONTEXT.md).
Data safety answers are in [data-safety.md](data-safety.md); the policy is in
[PRIVACY.md](../PRIVACY.md).

## Store listing

| Field | Value |
|---|---|
| App name (max 30) | Unswipe: Notification History |
| Short description (max 80) | Offline, encrypted history of your notifications. Search, filter and export. |
| Full description (max 4000) | Same text as `fastlane/metadata/android/en-US/full_description.txt` (2.4k characters; keep the two in sync) |
| App category | Tools (alternative: Productivity). Type: App, free, no ads, no in-app purchases |
| Contact email | Required by the Console and not stored in this public repo: the owner enters it in the Console |
| Website | https://github.com/silvio-didonna/Unswipe |
| Support / contact | https://github.com/silvio-didonna/Unswipe/issues |
| Privacy policy URL | The GitHub Pages URL of `docs/PRIVACY.md`. Expected form: `https://silvio-didonna.github.io/Unswipe/PRIVACY` (depends on the Pages setup; open it in a browser before pasting it) |
| Graphics | Icon, feature graphic and screenshots come from other work; none exist in the repo yet |

## Declarations (App content)

- **Ads:** no ads.
- **Data safety:** see [data-safety.md](data-safety.md).
- **Privacy policy:** URL above.
- **Target audience:** 18 and over is the safest choice: the app stores
  private message content and is not designed for children. Not a
  Families app.
- **Government, financial, health, news apps:** none apply.
- **Permissions:** the manifest requests only `USE_BIOMETRIC`
  (and `USE_FINGERPRINT` merged on Android 8.x). None is a sensitive or
  restricted permission, so there is no permissions declaration form to fill in
  for them.
- **Notification listener:** `BIND_NOTIFICATION_LISTENER_SERVICE` is held by
  the service, not requested by the app, and Play has no declaration form for
  it that this project is aware of. Check the Console's "App content" page
  for a new form before the production request. Play's User Data policy still
  applies: the in-app prominent disclosure and the privacy policy cover it.
- **Use case to state if Play or a reviewer asks:** the app's core and only
  purpose is a local history of notifications so a user can read, search and
  export notifications they swiped away. Data stays on the device, nothing is
  transmitted (no `INTERNET` permission), nothing is shared or sold, and the
  user grants and can revoke notification access from system settings.
- **Not used:** `QUERY_ALL_PACKAGES` (a `<queries>` launcher intent is used
  instead), accessibility service, SMS or call log, background location,
  all files access, foreground services, exact alarms.

## Prominent disclosure

Shown by `OnboardingScreen` before the user is sent to the system's
notification access screen (strings `onboarding_title`,
`onboarding_point_*`, `onboarding_footer`, `onboarding_continue` in `app/src/main/res/values/strings.xml`).
It states what is read (app name, title, text, message lines, button labels,
and images only if turned on), where it goes (nowhere; encrypted on device; no
network access; nothing shared) and how to turn it off. Reference it in the
Console as the in-app disclosure for notification access. See "Open issues" in
[data-safety.md](data-safety.md) for gaps against Play's disclosure and
consent requirements.

## Content rating (IARC questionnaire)

Expected answers; re-read each question in the Console, since wording changes.

- Category: Utility, Productivity, Communication or Other (not a game, not a
  social or messaging app, no media).
- Violence, blood, fear, sexual content, nudity, profanity, drugs, gambling,
  simulated gambling: none; the app has no content of its own.
- User-generated content or user interaction between users: no. The app
  displays notifications already on the user's own phone and never shares them.
  Answer carefully: if the questionnaire asks about content from other apps, the
  user only sees their own.
- Shares the user's location with others: no.
- Allows purchases: no. Digital goods: no.
- Web browsing or unrestricted internet access: no (no network permission).
- Expected result: lowest age rating.

## Closed test checklist (SPEC phase 6)

Needed before the first production release for a new personal developer
account (Play's requirement as the SPEC records it: 12 testers, 14 days).
Re-check the current rule in Play Console help before starting.

- [ ] Developer account verified; one signing key chosen and the app created
      with Play App Signing, key uploaded per
      [ADR 0003](../adr/0003-one-signing-key-for-all-channels.md).
- [ ] Release AAB built per [RELEASING.md](../RELEASING.md) and uploaded to a
      closed testing track.
- [ ] Store listing, Data safety, content rating, target audience, privacy
      policy URL and ads declaration completed.
- [ ] Privacy policy published on GitHub Pages and reachable without login.
- [ ] 12 or more testers added by email (or Google Group) and opted in.
- [ ] All opted-in testers have install access; keep at least 12 opted in
      continuously for 14 days.
- [ ] Testers told what to try: grant notification access from the
      onboarding, post notifications, swipe and search them, export, turn on
      the Lock, revoke access and see the banner, delete all data.
- [ ] Feedback collected through GitHub issues; fix blocking bugs and upload
      a new build to the same track if needed.
- [ ] After 14 days, apply for production access in the Console and answer
      its questions about testing.
- [ ] Production release rolled out; check the same APK signature as the
      GitHub and F-Droid builds.
