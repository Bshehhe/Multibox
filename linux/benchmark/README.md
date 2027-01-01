# Multibox Benchmark

Linux hardware monitoring and repeatable benchmark tools. This application is independent from Cleaner TUI.

## Current status

The initial design is in [docs/BENCHMARK.md](../../docs/BENCHMARK.md). This directory starts with a read-only sensor discovery prototype. No stress workload is included yet.

## Requirements

- Python 3.10+
- Linux with readable hwmon or thermal sysfs entries for temperature readings

The sensor discovery module uses only the Python standard library. Missing or inaccessible sensors are skipped and reported through the returned error list; readings are never invented.

## Development

Run the sensor tests:

```bash
python3 -m unittest discover -s tests -v
```

Run a one-shot sensor scan:

```bash
python3 -m benchmark
```

Run from this directory with the repository root on PYTHONPATH:

```bash
PYTHONPATH=. python3 -m benchmark
```
