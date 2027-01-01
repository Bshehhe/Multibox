# Multibox

Multibox is a collection of independent applications maintained under one project.

## Applications

| Application | Platform | Status |
| --- | --- | --- |
| Cleaner TUI | Linux | Existing project; migration audit pending |
| WantMatch | Android | Project setup pending; source migration not started |
| Benchmark | Linux | Design documented; implementation not started |

The applications share a name, repository, and documentation, but remain separate products. Their features, interfaces, dependencies, and release cycles do not need to be merged.

## Repository structure

```text
Multibox/
├── android/   # Android applications
├── linux/     # Linux applications
├── docs/      # Project-wide documentation
└── README.md
```

## Migration progress

- Cleaner TUI: core application files, installer scripts, Docker files, CI workflow, safety test, logo, README, and MIT license copied into `linux/cleaner-tui/`. Full source-tree audit is still pending.
- WantMatch: the original repository currently has no source files to migrate. Its Android location is reserved.
- Benchmark: initial scope, safety requirements, and acceptance criteria are documented in [docs/BENCHMARK.md](docs/BENCHMARK.md).

See [docs/ROADMAP.md](docs/ROADMAP.md) for the active work list.

## Licenses

Licensing is handled per application. Cleaner TUI currently uses the MIT License in its original repository. The Android application does not yet have a confirmed license. Benchmark licensing must be decided before implementation is distributed.

Until migration and license review are complete, do not assume that every part of this repository is covered by one root license. Check each application's directory for its license and third-party notices.

## Migration policy

- Preserve the original repositories until the migrated copies are checked.
- Keep each application independent inside this repository.
- Do not delete or archive the original repositories as part of migration.
- Record relevant third-party licenses and notices when moving code.
