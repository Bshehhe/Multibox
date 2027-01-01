import tempfile
import unittest
from pathlib import Path

from benchmark.sensors import scan_temperatures


class SensorScanTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.hwmon = self.root / "hwmon"
        self.thermal = self.root / "thermal"
        self.hwmon.mkdir()
        self.thermal.mkdir()

    def tearDown(self):
        self.temp.cleanup()

    def test_reads_hwmon_and_thermal_zone(self):
        chip = self.hwmon / "hwmon0"
        chip.mkdir()
        (chip / "name").write_text("k10temp", encoding="utf-8")
        (chip / "temp1_input").write_text("52500", encoding="utf-8")
        (chip / "temp1_label").write_text("Tctl", encoding="utf-8")

        zone = self.thermal / "thermal_zone0"
        zone.mkdir()
        (zone / "type").write_text("acpitz", encoding="utf-8")
        (zone / "temp").write_text("47000", encoding="utf-8")

        result = scan_temperatures(self.hwmon, self.thermal)
        self.assertEqual(len(result.sensors), 2)
        self.assertEqual(result.sensors[0].label, "Tctl")
        self.assertEqual(result.sensors[0].temperature_c, 52.5)
        self.assertEqual(result.sensors[1].temperature_c, 47.0)
        self.assertFalse(result.errors)

    def test_invalid_sensor_is_reported_not_guessed(self):
        chip = self.hwmon / "hwmon0"
        chip.mkdir()
        (chip / "name").write_text("broken", encoding="utf-8")
        (chip / "temp1_input").write_text("not-a-number", encoding="utf-8")

        result = scan_temperatures(self.hwmon, self.thermal)
        self.assertEqual(result.sensors, ())
        self.assertEqual(len(result.errors), 1)

    def test_missing_sensor_directories_are_empty(self):
        result = scan_temperatures(self.root / "missing-hwmon", self.root / "missing-thermal")
        self.assertEqual(result.sensors, ())
        self.assertEqual(result.errors, ())


if __name__ == "__main__":
    unittest.main()
