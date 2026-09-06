#!/usr/bin/env python3
"""驗證 MySQL schema COMMENT 與 API 欄位別名的完整性。"""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path
from typing import Iterable


PROJECT_ROOT = Path(__file__).resolve().parents[1]
ALIASES_FILE = PROJECT_ROOT / "create-api/src/main/resources/metadata/sql-field-aliases.json"
EXPORT_SQL = PROJECT_ROOT / "scripts/export_sql_field_metadata.sql"
CJK_PATTERN = re.compile(r"[\u3400-\u4dbf\u4e00-\u9fff]")
INVALID_COMMENT_PATTERN = re.compile(r"(?:TODO|TBD|待補|尚待定義)", re.IGNORECASE)


def parse_args() -> argparse.Namespace:
    """解析真實 MySQL 或測試 fixture 的 metadata 來源。"""
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--mysql", action="store_true", help="使用 mysql client 查詢 information_schema")
    source.add_argument("--metadata-file", type=Path, help="四欄 TSV metadata fixture")
    return parser.parse_args()


def parse_metadata_text(text: str, source_name: str) -> list[tuple[str, str, str, str]]:
    """解析 mysql batch 格式的四欄 TSV。"""
    rows: list[tuple[str, str, str, str]] = []
    for line_number, line in enumerate(text.splitlines(), start=1):
        if not line.strip():
            continue
        parts = line.split("\t")
        if len(parts) != 4:
            raise ValueError(f"{source_name}:{line_number} 必須是四欄 TSV")
        rows.append((parts[0], parts[1], parts[2], parts[3]))
    return rows


def query_mysql() -> list[tuple[str, str, str, str]]:
    """使用環境變數提供的唯讀連線查詢 MySQL information_schema。"""
    command = [
        os.environ.get("SQL_METADATA_MYSQL_CLIENT", "mysql"),
        "--batch",
        "--raw",
        "--skip-column-names",
        f"--host={os.environ.get('SQL_METADATA_MYSQL_HOST', '127.0.0.1')}",
        f"--port={os.environ.get('SQL_METADATA_MYSQL_PORT', '3306')}",
        f"--user={os.environ.get('SQL_METADATA_MYSQL_USER', 'insurance')}",
    ]
    environment = os.environ.copy()
    password = environment.get("SQL_METADATA_MYSQL_PASSWORD")
    if password:
        environment["MYSQL_PWD"] = password
    result = subprocess.run(
        command,
        input=EXPORT_SQL.read_text(encoding="utf-8"),
        text=True,
        capture_output=True,
        check=False,
        env=environment,
    )
    if result.returncode != 0:
        raise RuntimeError(f"MySQL metadata 查詢失敗：{result.stderr.strip()}")
    return parse_metadata_text(result.stdout, "MySQL information_schema")


def load_aliases(path: Path = ALIASES_FILE) -> dict[str, tuple[str, ...]]:
    """讀取只包含 API field 與實體 SQL 欄位關係的結構設定。"""
    raw = json.loads(path.read_text(encoding="utf-8"))
    aliases: dict[str, tuple[str, ...]] = {}
    for qualified_column, configuration in raw.items():
        values = configuration.get("aliases")
        if not isinstance(values, list) or not values or not all(isinstance(value, str) and value for value in values):
            raise ValueError(f"{qualified_column}.aliases 必須是非空字串陣列")
        aliases[qualified_column] = tuple(values)
    return aliases


def validate_metadata(
    rows: Iterable[tuple[str, str, str, str]], aliases: dict[str, tuple[str, ...]]
) -> int:
    """驗證實體欄位唯一、COMMENT 為繁中且所有 API alias 有實體來源。"""
    physical_columns: set[str] = set()
    alias_owners: dict[str, str] = {}
    count = 0
    for schema_name, table_name, column_name, raw_description in rows:
        qualified_column = f"{schema_name}.{table_name}.{column_name}"
        if qualified_column in physical_columns:
            raise ValueError(f"SQL 欄位重複：{qualified_column}")
        description = raw_description.strip()
        if not description or not CJK_PATTERN.search(description):
            raise ValueError(f"缺少繁中 COMMENT：{qualified_column}")
        if INVALID_COMMENT_PATTERN.search(description):
            raise ValueError(f"COMMENT 仍是占位內容：{qualified_column} -> {description}")
        physical_columns.add(qualified_column)
        count += 1
    missing_columns = sorted(set(aliases) - physical_columns)
    if missing_columns:
        raise ValueError("API 欄位別名找不到 SQL 欄位：" + ", ".join(missing_columns))
    for qualified_column, values in aliases.items():
        for alias in values:
            previous = alias_owners.setdefault(alias, qualified_column)
            if previous != qualified_column:
                raise ValueError(f"API 欄位別名重複：{alias} -> {previous} / {qualified_column}")
    return count


def main() -> int:
    """讀取並驗證 schema metadata，以 exit code 提供 CI gate。"""
    args = parse_args()
    try:
        if args.mysql:
            rows = query_mysql()
        else:
            rows = parse_metadata_text(args.metadata_file.read_text(encoding="utf-8"), str(args.metadata_file))
        count = validate_metadata(rows, load_aliases())
        print(f"SQL 欄位 metadata 檢查通過：{count} 個實體欄位")
        return 0
    except (OSError, RuntimeError, ValueError, json.JSONDecodeError) as error:
        print(f"SQL 欄位 metadata 檢查失敗：{error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
