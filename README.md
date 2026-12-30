# Multibox

Multibox is a collection of independent applications maintained under one project.

## Applications

| Application | Platform | Status |
| --- | --- | --- |
| Cleaner TUI | Linux | Existing project; migration pending |
| WantMatch | Android | Project setup pending |

The applications share a name, repository, and documentation, but remain separate products. Their features, interfaces, dependencies, and release cycles do not need to be merged.

## Repository structure

```text
Multibox/
├── android/   # Android applications
├── linux/     # Linux applications
├── docs/      # Project-wide documentation
└── README.md
```

## Licenses

Licensing is handled per application. Cleaner TUI currently uses the MIT License in its original repository. The Android application does not yet have a confirmed license.

Until migration and license review are complete, do not assume that every part of this repository is covered by one root license. Check each application's directory for its license and third-party notices.

## Migration policy

- Preserve the original repositories until the migrated copies are checked.
- Keep each application independent inside this repository.
- Do not delete or archive the original repositories as part of migration.
- Record relevant third-party licenses and notices when moving code.
