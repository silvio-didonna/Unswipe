# Developer setup

Steps to run on your own machine before development. Commands checked against
the official pages in December 2026.

## 1. Prerequisites
- JDK 17 or newer, Android Studio with the SDK and an emulator image, git.
- Node.js on `PATH` (Ponytail runs Node hooks; without it every hook call
  prints `node: command not found`).

## 2. Android CLI
Source: https://developer.android.com/cli

- Linux: `curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash`
- macOS (Homebrew): `brew tap android/tap && brew install android-cli`
  (or the `darwin_arm64` / `darwin_x86_64` install script)
- Windows: `winget install --id Google.AndroidCLI`

Check: `android --version`, then `android emulator` starts a device.

## 3. Claude Code plugins
This repo's `.claude/settings.json` declares the three marketplaces and
enables the plugins: when you trust the folder, Claude Code offers to install
them. To install by hand, run each line as a separate prompt in Claude Code:

```
/plugin marketplace add android/android-cli-plugin
/plugin install android-cli@android-cli-plugin
/plugin marketplace add chrisbanes/skills
/plugin install chrisbanes-skills@chrisbanes-skills
/plugin marketplace add DietrichGebert/ponytail
/plugin install ponytail@ponytail
```

Check: `/plugin` lists all three.

Ponytail mode: default is `full`. To change it, set `PONYTAIL_DEFAULT_MODE`
(`lite`, `full`, `ultra`, `off`) or `defaultMode` in
`~/.config/ponytail/config.json`.

## 4. Android skills (project scope, selected)
Catalog: https://developer.android.com/tools/agents/android-skills/browse

Confirm each name with `android skills find <keyword>` first, then from the
repo root:

```
android skills add --agent=claude-code --project=. navigation-3
android skills add --agent=claude-code --project=. edge-to-edge
android skills add --agent=claude-code --project=. adaptive
android skills add --agent=claude-code --project=. jetpack-compose-performance
android skills add --agent=claude-code --project=. testing-setup
android skills add --agent=claude-code --project=. android-permissions-security
android skills add --agent=claude-code --project=. agp-9-upgrade
```

Later, before release: `r8-analyzer`, `play-policy-insights` (only if
publishing on Play), `android-intent-security`.

Check: `android skills list`. Commit the skill files they create so that
cloud sessions see them too.

## 5. Readiness
- [ ] `android emulator` starts a device
- [ ] `/plugin` lists android-cli, chrisbanes-skills, ponytail
- [ ] `android skills list` shows the chosen skills
- [ ] Empty project builds with `./gradlew assembleDebug` (after phase 1)
