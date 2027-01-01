# Migration status

Last updated: 2027-01-01

## WantMatch

Migrated into `android/WantMatch/`.

- Android source code and Gradle wrapper are present.
- Local Git metadata, build outputs, Gradle caches, and local.properties are excluded.
- Classic, quick, and custom tournament modes are implemented.
- Randomized pairings and automatic byes are supported.
- Tournament progress and decisions are persisted.
- Undo and tournament results are implemented.
- JSON product import is implemented.
- Debug APK build verified successfully.
- Changes pushed to Bshehhe/Multibox on main.
- Original Bshehhe/WantMatch repository remains untouched.
- Project-specific license has not been confirmed.

Remaining:
- Compare migrated source with the original project.
- Test tournament modes and JSON import on a device.
- Decide the application license before publishing a release.

## Cleaner TUI

Copied from Bshehhe/cleaner-tui into `linux/cleaner-tui/`.

- Application files, scripts, Docker files, logo, README, and MIT license are present.
- Installer and updater still refer to the original repository.
- Full source-tree comparison and installation/update testing remain pending.

## Safety rules

- Keep original repositories unchanged until migration checks are complete.
- Do not archive or delete original repositories yet.
- Do not add a root license overriding application licenses.
- Review third-party notices and dependencies before publishing.
