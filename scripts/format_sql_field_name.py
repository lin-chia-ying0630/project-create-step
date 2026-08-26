#!/usr/bin/env python3
"""只調整 SqlFieldName enum 的長行換行，不改變任何字串或參數順序。"""

from __future__ import annotations

import sys
from pathlib import Path

MAX_LENGTH = 140
PREFERRED_BREAK = 120


def comma_positions(line: str) -> list[int]:
    """找出不在 Java 字串內的逗號位置。"""
    positions: list[int] = []
    in_string = False
    escaped = False
    for index, character in enumerate(line):
        if escaped:
            escaped = False
            continue
        if character == "\\" and in_string:
            escaped = True
            continue
        if character == '"':
            in_string = not in_string
        elif character == "," and not in_string:
            positions.append(index)
    return positions


def wrap_line(line: str) -> list[str]:
    """在逗號後換行，直到每一行不超過專案上限。"""
    if len(line) <= MAX_LENGTH:
        return [line]
    indent = line[: len(line) - len(line.lstrip())]
    continuation = indent + "\t\t"
    wrapped: list[str] = []
    current = line
    while len(current) > MAX_LENGTH:
        positions = comma_positions(current)
        candidates = [position for position in positions if len(indent) + 20 < position <= PREFERRED_BREAK]
        if not candidates:
            candidates = [position for position in positions if position < len(current) - 1]
        if not candidates:
            break
        position = max(candidates) if any(item <= PREFERRED_BREAK for item in candidates) else min(candidates)
        wrapped.append(current[: position + 1].rstrip())
        current = continuation + current[position + 1 :].lstrip()
    wrapped.append(current)
    return wrapped


def format_file(path: Path) -> None:
    """格式化指定 enum 並保留 UTF-8 與檔尾換行。"""
    source = path.read_text(encoding="utf-8")
    formatted = "\n".join(part for line in source.splitlines() for part in wrap_line(line)) + "\n"
    path.write_text(formatted, encoding="utf-8")


def main() -> int:
    """接收唯一目標檔案，避免誤改其他 Java 程式。"""
    if len(sys.argv) != 2:
        print("用法：format_sql_field_name.py <SqlFieldName.java>")
        return 2
    format_file(Path(sys.argv[1]))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
