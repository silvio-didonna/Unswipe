# Unswipe

Notification history for Android. Recover swiped-away notifications, search
them and export them. Open source and offline.

> Status: first release (0.1.0) in preparation; signed APKs will be published on GitHub Releases.

## Planned features
- Local history of every notification the phone receives.
- Full-text search and per-app filters.
- Export to JSON and CSV.
- Automatic cleanup after a period you choose.
- Encrypted database and optional biometric lock.

## Privacy
Everything stays on your device. The app has no network access, no analytics
and no proprietary dependencies, so it stays F-Droid compatible.

## Install
First release: signed APK on GitHub Releases. F-Droid and Google Play may follow
later (F-Droid needs a reproducible R8 build, see docs/DECISIONS.md #28). Nothing is published yet.

## Building
Requirements: JDK 17+, Android SDK. Build the debug APK:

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
- [F-Droid notes (deferred)](docs/FDROID.md)
- [Contributor guide for AI agents](CLAUDE.md)

## License
[GPL-3.0](LICENSE)
