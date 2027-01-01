# Migration status

Last updated: 2027-01-01

## Cleaner TUI

Copied from `Bshehhe/cleaner-tui` into `linux/cleaner-tui/`.

The copied installer and README still refer to the original repository. This is intentional until installation and update behavior is redesigned and tested.

This remains a partial migration. The complete source repository file tree still needs to be audited and compared.

## WantMatch

Migrated the Android project from the local `~/WantMatch` working copy into `android/WantMatch/`.

- Source code and Gradle wrapper copied.
- Local Git metadata, build outputs, Gradle caches, and `local.properties` excluded.
- Debug APK build verified successfully from the monorepo.
- Original `Bshehhe/WantMatch` repository and local working copy remain unchanged.
- No project-specific LICENSE file was present. Licensing must be decided before publishing a release.

The migration still needs a source-file comparison and final review before it is considered complete.

## Safety rules

- Keep original repositories unchanged until migration is fully checked.
- Do not archive or delete either original repository yet.
- Do not add a root license that overrides per-application licenses.
- Check third-party notices and dependencies before publishing a combined release.
