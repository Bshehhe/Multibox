# Migration status

Last updated: 2026-12-30

## Cleaner TUI

Copied from `Bshehhe/cleaner-tui` into `linux/cleaner-tui/`:

- `main.py`
- `requirements.txt`
- `install.sh`, `launch.sh`, `update.sh`, `uninstall.sh`
- `Dockerfile`, `.dockerignore`, `.gitignore`
- `tests/test_safety.py`
- `.github/workflows/ci.yml`
- `assets/cleaner-tui-logo.svg`
- `README.md`
- `LICENSE` (MIT)

The copied installer and README still refer to the original `Bshehhe/cleaner-tui` repository. That is intentional for now: installation/update behavior must be redesigned and tested before switching URLs to the monorepo.

This is a partial migration, not a verified full copy. The complete source repository file tree still needs to be audited and compared.

## WantMatch

The original `Bshehhe/WantMatch` repository was checked and currently contains no source files. The Android folder is reserved; there is no application code to migrate yet.

## Safety rules

- Keep both original repositories unchanged until migration is fully checked.
- Do not archive or delete either original repository yet.
- Do not add a root license that overrides per-application licenses.
- Check third-party notices and dependencies before publishing a combined release.
