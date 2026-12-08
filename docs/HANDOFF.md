# HANDOFF — Android notification history app

Status: pre-development. Nothing has been built yet. This file is the single
source of context for the Claude Code project. Read it fully before acting.

## 1. Project summary

- Working name: **Unswipe** (not final, see section 2).
- What it is: a free, open source Android app that keeps a private, local
  history of every notification the phone receives, so a swiped-away
  notification can be read again.
- Distribution: GitHub (open source), target F-Droid; Play Store optional.
- Language of code, docs and commits: English.

## 2. Decisions already made

| Topic | Decision |
|---|---|
| Open source and free | Yes |
| Repo description | "Notification history for Android. Recover swiped-away notifications, search them and export them. Open source and offline." |
| GitHub topics | android, notifications, notification-history, notification-log, kotlin, privacy, offline, open-source, jetpack-compose, material-design |
| License | GPL-3.0 recommended (alternative: Apache-2.0). Final choice pending, see section 3. |
| Privacy | All data stays on the device. No analytics, no network. |
| Dependencies | No proprietary services (no Firebase, no Play Services), so the app can be published on F-Droid. |

### Name status
Prior art found while researching (do not reuse these names):
NotificationLog (F-Droid), Notification Vault (F-Droid), Notilo (Play Store),
Notification History Log, Unnotification, Notibox, Pinnit, Notified (GitHub).

Candidates with no exact match found: **Unswipe**, **Notiback**.
Rejected: Swipeback (many libraries and 1M+ install apps), Notifolio
(collides with NoteFolio / Notefolio), NotifyLog (too close to NotificationLog),
Notiq (too close to Notilo).
The search was shallow. Before creating the repo, search GitHub, F-Droid and
the Play Store for the final name.

## 3. Open decisions (ask the user, do not guess)

1. Final app name.
2. License: GPL-3.0 or Apache-2.0.
3. Dependency injection: Hilt or Koin.
4. Encrypt the local database? Biometric lock?
5. minSdk (suggested 26) and retention policy (how long to keep entries).
6. Package id (for example `com.<author>.unswipe`).

## 4. Intended stack (confirm before scaffolding)

- Kotlin, Jetpack Compose, Material 3.
- Navigation 3 (stable since Nov 2025).
- Room for the history, DataStore for settings.
- Coroutines and Flow.
- Architecture: UI / Domain / Data layers, MVVM.
- Gradle with a version catalog (libs.versions.toml), AGP 9.
- Serialization: kotlinx.serialization for any export format.
- Tests: JUnit, Compose UI tests, screenshot tests, Journeys for end-to-end.
- Core Android piece: `NotificationListenerService`; the user grants
  notification access from system settings.

## 5. Tooling to install before development

### Machine prerequisites
- JDK 17 or newer, Android Studio with SDK and an emulator, Node.js (needed
  by Ponytail hooks), git.

### Android CLI (official, stable 1.0)
- Linux: `curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash`
- macOS: `brew tap android/tap` then `brew install android-cli`
- Windows: `winget install --id Google.AndroidCLI`

### Claude Code plugins
```
/plugin marketplace add android/android-cli-plugin
/plugin install android-cli@android-cli-plugin
/plugin marketplace add chrisbanes/skills
/plugin install chrisbanes-skills@chrisbanes-skills
/plugin marketplace add DietrichGebert/ponytail
/plugin install ponytail@ponytail
```
Run the two Ponytail commands as separate prompts.

### Official Android skills (install per project, selectively)
Use `android skills find <keyword>` and `android skills list` to get exact IDs,
then `android skills add <id> --project=.`
Recommended for this app: Navigation 3, edge-to-edge, adaptive UI, Compose
performance, testing strategy, R8 audit, permission security audit, Play
policy audit, AGP 9 upgrade. Do not install everything: too many skills
bloat the context and can conflict.

### Optional, evaluate later
- One community architecture skill only (for example
  dpconde/claude-android-skill, based on NowInAndroid).
- mobile-mcp (adb based device control). Partly redundant with Android CLI.
- Kotlin LSP plugin: optimized for JVM-only Gradle projects, Android Gradle
  Plugin support is experimental, so low value for now.
- GitHub and Figma MCP servers if PRs and design handoff are needed.

### Notes on Ponytail
It makes the agent write the least code that solves the task. Its benchmark
numbers come from its own maintainer. Use lite or full mode. It must never
justify skipping the architecture layers required by the official Android
guidance (repository, ViewModel, tests).

## 6. Files to create in the repo root

### CLAUDE.md (also copy to AGENTS.md if desired)
```markdown
# Unswipe — Android notification history

## Goal
Free, open source (GPL-3.0), offline Android app that stores notification
history locally, with search, per-app filters and export.

## Stack
Kotlin, Jetpack Compose, Material 3, Navigation 3, Room, DataStore,
Coroutines/Flow, MVVM with UI/Domain/Data layers, Gradle version catalog, AGP 9.

## Rules
1. Before writing Android code, consult the installed Android skills and run
   `android docs`. Do not rely on memory for recent APIs.
2. Follow the official Android architecture guidance.
3. Use Ponytail: smallest complete change, but never skip required layers.
4. No data leaves the device. No analytics. No network access.
5. No proprietary dependencies (Firebase, Play Services): F-Droid compatible.
6. Every piece of logic has a test. Build and run tests before saying a task
   is done.
7. Small commits, clear messages, one feature per branch.

## Commands
- Build: ./gradlew assembleDebug
- Unit tests: ./gradlew testDebugUnitTest
- Lint: ./gradlew lint
- Device: android emulator, android layout, android screen
```

### Other files
- `README.md` using the repo description above.
- `LICENSE` (chosen license).
- `.gitignore` for Android; never commit keystores or local.properties.
- `docs/SPEC.md` from section 7.

## 7. Functional spec (MVP draft, to confirm)

- Capture: record every posted notification (app, title, text, time).
  Option to ignore ongoing and system notifications by default.
- Browse: list by time and grouped by app.
- Search: full text across all stored notifications.
- Filters: by app; hide ignored apps.
- Export: JSON and CSV.
- Delete: all, or per app.
- Retention: automatic cleanup after a configurable period.
- Permissions: notification access (listener). `POST_NOTIFICATIONS` only if
  the app itself posts notifications.
- Privacy: local only; optional database encryption and biometric lock
  (pending decision 4).

## 8. First instruction to give Claude Code

```
Read HANDOFF.md, CLAUDE.md and docs/SPEC.md. Verify that android-cli, the
Android skills, chrisbanes-skills and ponytail are available. Ask me the open
decisions in section 3 of HANDOFF.md. Then propose a phased plan without
writing code: (1) project scaffold with Gradle, version catalog and modules,
(2) data layer with Room, (3) NotificationListenerService, (4) Compose UI,
(5) tests, (6) release and F-Droid. Wait for my approval before starting.
```

## 9. Readiness checklist

- [ ] Final name verified free on GitHub, F-Droid and Play Store
- [ ] Repo created with LICENSE, README and description
- [ ] Machine prerequisites installed
- [ ] Android CLI installed; `android emulator` starts a device
- [ ] `/plugin` lists android-cli, chrisbanes-skills and ponytail
- [ ] `android skills list` shows the chosen skills
- [ ] CLAUDE.md and docs/SPEC.md committed
- [ ] Open decisions in section 3 answered
- [ ] Empty project builds with `./gradlew assembleDebug`

## 10. Sources checked (December 2026)

- Android agent tooling: developer.android.com/tools/agents
- Android skills catalog: developer.android.com/tools/agents/android-skills/browse
- Android CLI download and Claude Code plugin: developer.android.com/tools/agents/android-cli
- Android CLI 1.0 announcement: android-developers.googleblog.com (May 2026)
- Navigation 3 stable: android-developers.googleblog.com (Nov 2025)
- chrisbanes/skills: github.com/chrisbanes/skills
- Ponytail: github.com/DietrichGebert/ponytail
- Kotlin LSP: kotlinlang.org/docs/kotlin-lsp.html
- mobile-mcp: github.com/mobile-next/mobile-mcp

Caveat: web pages were read through a summarizer and some may be cached.
Verify install commands against the official pages before relying on them.
