#!/usr/bin/env python3
"""Write UTF-8 text files safely (no BOM, LF endings).

Usage:
  python3 scripts/utf8-write.py path/to/file.vue <<'EOF'
  file content here
  EOF
"""

from __future__ import annotations

import sys
from pathlib import Path


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: python3 scripts/utf8-write.py <target-file>", file=sys.stderr)
        return 1

    target = Path(sys.argv[1])
    content = sys.stdin.read()
    if not content:
        print("No stdin content provided.", file=sys.stderr)
        return 1

    target.parent.mkdir(parents=True, exist_ok=True)
    with target.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(content)

    print(f"Wrote UTF-8 file: {target}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
