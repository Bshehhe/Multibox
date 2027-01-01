"""Read-only Linux temperature sensor discovery."""

from __future__ import annotations

from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Iterable


@dataclass(frozen=True)
class TemperatureSensor:
    """One temperature input exposed by Linux sysfs."""

    sensor_id: str
    name: str
    label: str
    temperature_c: float
    source: str


@dataclass(frozen=True)
class SensorScan:
    sensors: tuple[TemperatureSensor, ...]
    errors: tuple[str, ...]

    def to_dict(self) -> dict:
        return {
            "sensors": [asdict(sensor) for sensor in self.sensors],
            "errors": list(self.errors),
        }


def _read_text(path: Path) -> str:
    return path.read_text(encoding="utf-8").strip()


def _millidegrees_to_celsius(raw: str) -> float:
    value = int(raw)
    temperature = value / 1000.0
    if not -100.0 <= temperature <= 250.0:
        raise ValueError("temperature is outside the plausible sensor range")
    return temperature


def _sensor_label(directory: Path, index: str, chip_name: str) -> str:
    label_path = directory / f"temp{index}_label"
    try:
        label = _read_text(label_path)
    except OSError:
        label = ""
    return label or f"{chip_name} temperature {index}"


def discover_hwmon(root: Path) -> tuple[list[TemperatureSensor], list[str]]:
    sensors: list[TemperatureSensor] = []
    errors: list[str] = []
    if not root.exists():
        return sensors, errors

    try:
        devices: Iterable[Path] = sorted(root.glob("hwmon*"))
    except OSError as error:
        return sensors, [f"{root}: {error}"]

    for device in devices:
        try:
            chip_name = _read_text(device / "name")
        except OSError:
            chip_name = device.name

        for input_path in sorted(device.glob("temp*_input")):
            suffix = input_path.name.removeprefix("temp").removesuffix("_input")
            try:
                temperature = _millidegrees_to_celsius(_read_text(input_path))
                label = _sensor_label(device, suffix, chip_name)
            except (OSError, ValueError) as error:
                errors.append(f"{input_path}: {error}")
                continue
            sensors.append(TemperatureSensor(
                sensor_id=f"{device.name}/{input_path.stem}",
                name=chip_name,
                label=label,
                temperature_c=temperature,
                source=str(input_path),
            ))
    return sensors, errors


def discover_thermal_zones(root: Path) -> tuple[list[TemperatureSensor], list[str]]:
    sensors: list[TemperatureSensor] = []
    errors: list[str] = []
    if not root.exists():
        return sensors, errors

    try:
        zones: Iterable[Path] = sorted(root.glob("thermal_zone*"))
    except OSError as error:
        return sensors, [f"{root}: {error}"]

    for zone in zones:
        try:
            raw_type = _read_text(zone / "type")
            raw_temp = _read_text(zone / "temp")
            temperature = _millidegrees_to_celsius(raw_temp)
        except (OSError, ValueError) as error:
            errors.append(f"{zone}: {error}")
            continue
        sensors.append(TemperatureSensor(
            sensor_id=zone.name,
            name="thermal",
            label=raw_type or zone.name,
            temperature_c=temperature,
            source=str(zone / "temp"),
        ))
    return sensors, errors


def scan_temperatures(
    hwmon_root: Path = Path("/sys/class/hwmon"),
    thermal_root: Path = Path("/sys/class/thermal"),
) -> SensorScan:
    """Collect available temperatures without modifying system state."""
    hwmon, hwmon_errors = discover_hwmon(Path(hwmon_root))
    zones, zone_errors = discover_thermal_zones(Path(thermal_root))
    return SensorScan(
        sensors=tuple(hwmon + zones),
        errors=tuple(hwmon_errors + zone_errors),
    )
