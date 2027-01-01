# Multibox

Multibox is a collection of independent applications maintained in one repository.

## Applications

| Application | Platform | Status |
| --- | --- | --- |
| Cleaner TUI | Linux | Source files migrated and verified; installation/update migration pending |
| WantMatch | Android | Migrated; debug build verified |

Applications remain independent products with separate features, dependencies, interfaces, and release cycles.

## Repository structure

- `android/` - Android applications
- `linux/` - Linux applications
- `docs/` - Project-wide documentation

## Migration progress

- Cleaner TUI: all 20 source files are present; the 14 files originally copied were checked byte-for-byte against the source repository. Monorepo-aware GitHub Actions workflows are in the root `.github/workflows/`. Installer and updater migration remains pending.
- WantMatch: migrated; tournament modes and JSON import implemented; debug APK build verified.

## Licensing

Licensing is handled separately for each application. Check each application's directory for its license and third-party notices.

Do not assume the entire repository is covered by one license.
