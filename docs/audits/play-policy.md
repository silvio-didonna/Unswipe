# Play policy audit

Date: 2026-12-08. Skill: `.claude/skills/play-policy-insights`, Mode B (no sub-agents).

## How it ran
- `python3 .claude/skills/play-policy-insights/scripts/orchestrator.py init app` ran. With `python3 -I` it fails
  (`ModuleNotFoundError: scanner`, because `-I` drops the script directory from the path); without `-I` it works.
- Activated goals: `data_safety_part_1` and `data_safety_part_2`. I read the prompts, checked every hit against the
  code, wrote the worker JSON by hand, then ran `orchestrator.py aggregate` (0 critic chunks) and `generate_report.py`.
  No LLM key was needed. `generate_report.py` made one request to the public Play Store page for the package
  name (404, app unpublished), so the data-safety comparison against a store listing was skipped.
- Scanner output: status Compliant, no policy risks. All 4 scanner hits are keyword false positives:
  "record" (the notification recorder, no microphone), `getDatabasePath` (local DB), "race" inside "grace" (twice).
- The `permissions_and_apis` and `user_account` goals were not activated (no restricted permission, no accounts).

## Findings, ranked
1. Medium (fixed): disclosure screen had only "Continue to Settings", no decline action, and omitted retention and export
   (`ui/recording/RecordingScreens.kt` `OnboardingScreen`; `res/values/strings.xml` `onboarding_point_*`, `onboarding_footer`).
2. Medium (fixed): no privacy policy link inside the app (no `ACTION_VIEW`, no URL anywhere in `app/src/main`).
   Play expects one in the listing and the app.
3. Low: privacy policy URL and developer contact email not yet set in the Console (docs, not code).
4. Info: no network code or `INTERNET`, so "No data collected / shared" is consistent with the code.
   Only `USE_BIOMETRIC` requested; no foreground-service or restricted permissions.
5. Info: Play rules on notification listeners, tester count and developer verification are not verified online.

## Manual checklist
Data safety label vs code: matches (see `docs/store/data-safety.md`). Account deletion/demo credentials: not applicable.
Target SDK 37: current. Restricted permissions (SMS, call log, all-files, exact alarm, location): none.
