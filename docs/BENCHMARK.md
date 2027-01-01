# Linux Benchmark: initial design

## Purpose
Provide repeatable, understandable measurements of Linux laptop performance and cooling behavior. The first target is the ThinkPad E495, but the implementation should detect hardware dynamically rather than hard-code one machine.
The main use case is maintenance comparison: record a baseline, service the cooling system, repeat the same test profile, and compare the results under similar conditions.

## First release scope

### 1. Live monitor (read-only)
- CPU package/core temperatures when exposed by the kernel.
- GPU temperature and utilization when exposed by the driver.
- CPU utilization and per-core frequency.
- Memory use and swap use.
- SSD temperature when exposed by NVMe or hwmon.
- Fan speed only when a readable sensor exists.
Unavailable sensors must be shown as Not available, never guessed or silently replaced with another sensor.

### 2. Test profiles
- Idle observation: collect readings without generating load.
- CPU short test: bounded CPU workload with a visible countdown and Stop action.
- CPU sustained test: optional longer workload, disabled by default until thermal-stop behavior is validated.
- Cooldown observation: record how temperatures fall after a workload ends.
GPU and combined CPU+GPU stress tests are explicitly out of the first implementation. They can be considered after safe GPU load generation and sensor coverage are validated.

### 3. Results
Each run records:
- Start/end timestamps and duration.
- Test profile and workload version.
- CPU model, GPU model, kernel, and power source/mode when detectable.
- Minimum, average, and maximum readings for each available sensor.
- CPU utilization and frequency summaries.
- Whether the user stopped the test or a safety limit ended it.
- Sensor gaps and collection errors.
Export formats: JSON as the canonical lossless record, CSV for spreadsheet analysis.

### 4. Comparison
Compare runs from the same machine and same profile. Clearly flag differences in power source, power mode, kernel, workload version, and sensor availability. Show trends rather than a simplistic good/bad score.

## Safety and reliability requirements
- Monitoring is read-only and should not require sudo.
- Workloads are opt-in, time-limited, and cancellable immediately.
- Apply a conservative thermal stop threshold based on detected CPU limits where available; otherwise use a conservative documented fallback and make the limitation visible.
- Stop the workload on sensor read failure when thermal protection depends on that sensor.
- Never disable firmware thermal management or alter CPU power limits.
- Do not run a stress workload automatically on startup.
- Avoid concurrent benchmark runs.
- Record incomplete runs instead of discarding them.
- Use subprocess argument arrays, never shell command strings, for workload execution.
- Handle missing hwmon entries, permission errors, disappearing devices, and malformed sensor values.

## Proposed Linux implementation
- Python 3, separate from Cleaner TUI.
- psutil for portable CPU, memory, and frequency information.
- Linux /sys/class/hwmon and /sys/class/thermal for sensor discovery.
- Optional vendor tools may be detected for extra GPU information, but the first release must work without them.
- Keep sensor discovery, sampling, workload control, result storage, and UI in separate modules.
- Start with a terminal interface only if that matches the Multibox application conventions; do not add a GUI dependency before the core engine is tested.

## Acceptance criteria for the first usable version
- Shows every discovered sensor with a clear label and unit.
- Missing sensors are reported honestly.
- Can collect an idle sample and a bounded CPU run.
- Stop action ends the workload promptly.
- Thermal safety stop is covered by automated tests using mocked readings.
- Saves a machine-readable result even when a run is interrupted.
- Can compare two runs and explain when the conditions differ.