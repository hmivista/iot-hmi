#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Validate UTF-8 encoding and detect common mojibake in iot-ui source files."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SCAN_DIRS = [ROOT / "src"]
EXTENSIONS = {".vue", ".js", ".json", ".html", ".css", ".scss"}
UTF8_BOM = bytes.fromhex("efbbbf")

MOJIBAKE_MARKERS = (
    "\ufffd",
    "\u952f\u65a4\u62fd",
    "\u93e0\u5267",
    "\u7481\u60c5",
    "\u9359\u3125\u6e36",
)

GOLDEN_STRINGS = {
}


def check_file(path: Path) -> list[str]:
    errors: list[str] = []
    raw = path.read_bytes()

    if raw.startswith(UTF8_BOM):
        errors.append("UTF-8 BOM detected (project uses UTF-8 without BOM)")

    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError as exc:
        return [f"invalid UTF-8: {exc}"]

    for marker in MOJIBAKE_MARKERS:
        if marker in text:
            errors.append(f"mojibake marker found: {marker!r}")

    rel = path.relative_to(ROOT).as_posix()
    expected = GOLDEN_STRINGS.get(rel)
    if expected:
        for snippet in expected:
            if snippet not in text:
                errors.append(f"missing expected Chinese text: {snippet!r}")

    return errors


def main() -> int:
    files = sorted(
        p
        for scan_dir in SCAN_DIRS
        if scan_dir.exists()
        for p in scan_dir.rglob("*")
        if p.is_file() and p.suffix in EXTENSIONS
    )

    failed = False
    for path in files:
        errors = check_file(path)
        if errors:
            failed = True
            print(path.relative_to(ROOT))
            for error in errors:
                print(f"  - {error}")

    if failed:
        print("\nEncoding check failed.", file=sys.stderr)
        return 1

    print(f"Encoding check passed ({len(files)} files).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
