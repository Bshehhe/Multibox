# Multibox roadmap

Multibox is a collection of independent applications. Each application keeps its own dependencies, tests, documentation, license, and release lifecycle.

## Active work

### Repository consolidation
- [ ] Audit the complete Cleaner TUI migration against the original repository.
- [ ] Verify that all required source files, assets, installer/package files, CI workflows, tests, and license notices are present.
- [ ] Run the migrated application's automated checks and document any differences.
- [ ] Keep the original Cleaner TUI repository unchanged until the audit is complete.
- [ ] Confirm the WantMatch source repository and migrate its contents only after its location and license are verified.

### Linux Benchmark
- [ ] Agree on the first supported metrics and test profiles.
- [ ] Implement read-only hardware monitoring using Linux sensor interfaces.
- [ ] Add a safe, time-limited CPU benchmark with cancellation and thermal safeguards.
- [ ] Add result history and CSV export.
- [ ] Add comparison of runs, especially before/after maintenance.
- [ ] Add automated tests using mocked sensor data.
- [ ] Document supported hardware, missing-sensor behavior, and safety limits.

### Integration
- [ ] Decide how independent applications are discovered/launched from a future Multibox hub.
- [ ] Keep application-specific configuration and data separate.
- [ ] Add repository-wide contribution and release documentation only after the application boundaries are clear.

## Working rules
- Do not delete, archive, or rewrite the original application repositories during migration.
- Do not assume a sensor exists: report unavailable readings explicitly.
- Monitoring must be read-only and must not require root for ordinary supported sensors.
- Benchmark workloads must be opt-in, bounded, cancellable, and stop safely when thermal limits are reached.
- Never compare runs without recording the test profile, power mode, ambient conditions if known, and hardware/software context.
- Do not claim a temperature improvement from a single uncontrolled measurement.