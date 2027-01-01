# Migration status

Last updated: 2027-01-01

## WantMatch

Migrated into `android/WantMatch/`.

- Android source code and Gradle wrapper are present.
- Local Git metadata, build outputs, Gradle caches, and `local.properties` are excluded.
- Classic, quick, and custom tournament modes are implemented.
- Randomized pairings and automatic byes are supported.
- Tournament progress and decisions are persisted.
- Undo and tournament results are implemented.
- JSON product import is implemented.
- Debug APK build verified successfully.
- Changes pushed to `Bshehhe/Multibox` on `main`.
- Original `Bshehhe/WantMatch` repository remains untouched.
- Project-specific license has not been confirmed.

Remaining:
- Compare migrated source with the original project.
- Test tournament modes and JSON import on a device.
- Decide the application's license before publishing a release.

## Cleaner TUI

Migrated from `Bshehhe/cleaner-tui` into `linux/cleaner-tui/`.

- All 20 tracked source files from the original repository are now present.
- The 14 files copied before the audit were compared with the original repository and are byte-for-byte identical.
- Six omitted files were restored: `.github/workflows/packages.yml`, `CHANGELOG.md`, three Docker helper scripts, and `packaging/build-deb.sh`.
- The original nested workflows are retained as source files.
- Two monorepo-aware workflows were added at the repository root: `.github/workflows/cleaner-tui-ci.yml` and `.github/workflows/cleaner-tui-packages.yml`.
- Original `Bshehhe/cleaner-tui` repository has not been modified.
- The source installer and updater still target the original repository.
- Local Debian package build verified: `cleaner-tui_0.1.0~local1_all.deb` was generated and inspected with `dpkg-deb`.
- Local Docker image build verified; imports and `CleanerApp` initialization passed, container ran as UID `10001`, TUI opened, and process exited with code `0`.
- These local checks do not yet verify installation of the Debian package or access to host files through Docker bind mounts.

Remaining:
- Run and inspect the new CI workflow results.
- Verify Debian and Docker package jobs.
- Decide whether installed copies should update from the original repository or from the Multibox monorepo.
- Test installation and updates on a clean Linux environment.

## Safety rules

- Keep original repositories unchanged until migration checks are complete.
- Do not archive or delete original repositories yet.
- Do not add a root license overriding application licenses.
- Review third-party notices and dependencies before publishing.
