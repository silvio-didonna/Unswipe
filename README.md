# Unswipe

Notification history for Android. Recover swiped-away notifications, search
them and export them. Open source and offline.

> Status: pre-development. Nothing to install yet.

## Planned features
- Local history of every notification the phone receives.
- Full-text search and per-app filters.
- Export to JSON and CSV.
- Automatic cleanup after a period you choose.
- Encrypted database and optional biometric lock.

## Privacy
Everything stays on your device. The app has no network access, no analytics
and no proprietary dependencies, so it can be built and published on F-Droid.

## Install
Planned channels, all signed with the same key: GitHub Releases and F-Droid.
Google Play may follow later. None is published yet.

## Building
Requirements: JDK 17+, Android SDK. Once the project is scaffolded:

```sh
./gradlew assembleDebug
```

## Documentation
- [Functional spec](docs/SPEC.md)
- [Decisions](docs/DECISIONS.md)
- [Developer setup](docs/SETUP.md)
- [Privacy policy](docs/PRIVACY.md)
- [Changelog](CHANGELOG.md)
- [Releasing](docs/RELEASING.md)
- [F-Droid notes](docs/FDROID.md)
- [Contributor guide for AI agents](CLAUDE.md)

## License
[GPL-3.0](LICENSE)
