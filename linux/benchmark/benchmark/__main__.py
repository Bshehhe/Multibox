"""One-shot CLI for inspecting available temperature sensors."""

import json

from .sensors import scan_temperatures


def main() -> int:
    result = scan_temperatures()
    print(json.dumps(result.to_dict(), ensure_ascii=False, indent=2))
    return 0 if result.sensors else 1


if __name__ == "__main__":
    raise SystemExit(main())
