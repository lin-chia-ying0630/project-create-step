#!/usr/bin/env python3
"""從 MySQL 最終 schema 產生或檢查 SqlFieldName enum。"""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable


PROJECT_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_JAVA_FILE = PROJECT_ROOT / (
    "create-api/src/main/java/tw/com/insurance/api/metadata/domain/SqlFieldName.java"
)
DEFAULT_OVERRIDES = PROJECT_ROOT / "scripts/sql-field-name-overrides.json"
EXPORT_SQL = PROJECT_ROOT / "scripts/export_sql_field_metadata.sql"
CJK_PATTERN = re.compile(r"[\u3400-\u4dbf\u4e00-\u9fff]")
INVALID_COMMENT_PATTERN = re.compile(r"(?:TODO|TBD|待補|尚待定義)", re.IGNORECASE)
JAVA_STRING_PATTERN = re.compile(r'"((?:\\.|[^"\\])*)"')


@dataclass(frozen=True)
class FieldMetadata:
    """單一 SQL 欄位及其 API 顯示別名。"""

    schema_name: str
    table_name: str
    column_name: str
    description: str
    aliases: tuple[tuple[str, str], ...] = ()

    @property
    def qualified_table_name(self) -> str:
        """組合 schema 與 table，供 API 明確識別欄位來源。"""
        return f"{self.schema_name}.{self.table_name}"

    @property
    def qualified_column_name(self) -> str:
        """組合 schema、table 與 column，供 override 與錯誤訊息使用。"""
        return f"{self.qualified_table_name}.{self.column_name}"

    @property
    def api_field_name(self) -> str:
        """將 snake_case SQL 欄位轉為 lowerCamelCase API 欄位。"""
        parts = self.column_name.split("_")
        return parts[0] + "".join(part[:1].upper() + part[1:] for part in parts[1:])

    @property
    def enum_name(self) -> str:
        """建立包含 schema 的穩定 enum 常數名稱，避免跨 schema 衝突。"""
        raw_name = f"{self.schema_name}_{self.table_name}_{self.column_name}"
        return re.sub(r"[^A-Za-z0-9]+", "_", raw_name).upper()


def parse_args() -> argparse.Namespace:
    """解析產生、比對及資料來源選項。"""
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--metadata-file", type=Path, help="四欄 TSV metadata fixture")
    source.add_argument("--mysql", action="store_true", help="使用 mysql client 查詢 information_schema")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--write", action="store_true", help="覆寫 SqlFieldName.java")
    mode.add_argument("--check", action="store_true", help="只比對 SqlFieldName.java，不修改檔案")
    parser.add_argument("--java-file", type=Path, default=DEFAULT_JAVA_FILE)
    parser.add_argument("--overrides", type=Path, default=DEFAULT_OVERRIDES)
    return parser.parse_args()


def read_metadata_file(path: Path) -> list[tuple[str, str, str, str]]:
    """讀取 mysql batch 格式或測試 fixture 的四欄 TSV。"""
    return parse_metadata_text(path.read_text(encoding="utf-8"), str(path))


def parse_metadata_text(text: str, source_name: str) -> list[tuple[str, str, str, str]]:
    """解析 mysql batch 格式的四欄 TSV 文字。"""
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
    """使用環境變數提供的唯讀連線查詢 MySQL 最終欄位 metadata。"""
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


def load_overrides(path: Path) -> dict[str, tuple[tuple[str, str], ...]]:
    """讀取無法由 SQL column 名稱推算的 API payload 別名。"""
    raw = json.loads(path.read_text(encoding="utf-8"))
    overrides: dict[str, tuple[tuple[str, str], ...]] = {}
    for qualified_column, config in raw.items():
        aliases = config.get("aliases", {})
        if not isinstance(aliases, dict):
            raise ValueError(f"{qualified_column}.aliases 必須是 JSON object")
        overrides[qualified_column] = tuple((str(key), str(value)) for key, value in aliases.items())
    return overrides


def build_fields(
    rows: Iterable[tuple[str, str, str, str]],
    overrides: dict[str, tuple[tuple[str, str], ...]],
) -> list[FieldMetadata]:
    """驗證資料庫 COMMENT 並建立唯一、排序穩定的欄位契約。"""
    fields: list[FieldMetadata] = []
    seen_columns: set[str] = set()
    for schema_name, table_name, column_name, raw_description in rows:
        description = raw_description.strip()
        qualified_column = f"{schema_name}.{table_name}.{column_name}"
        if qualified_column in seen_columns:
            raise ValueError(f"SQL 欄位重複：{qualified_column}")
        if not description:
            raise ValueError(f"缺少繁中 COMMENT：{qualified_column}")
        if not CJK_PATTERN.search(description):
            raise ValueError(f"COMMENT 未包含繁中名稱：{qualified_column} -> {description}")
        if INVALID_COMMENT_PATTERN.search(description):
            raise ValueError(f"COMMENT 仍是占位內容：{qualified_column} -> {description}")
        seen_columns.add(qualified_column)
        fields.append(
            FieldMetadata(
                schema_name,
                table_name,
                column_name,
                description,
                overrides.get(qualified_column, ()),
            )
        )
    missing_overrides = sorted(set(overrides) - seen_columns)
    if missing_overrides:
        raise ValueError("override 找不到 SQL 欄位：" + ", ".join(missing_overrides))
    validate_aliases(fields)
    return fields


def validate_aliases(fields: Iterable[FieldMetadata]) -> None:
    """禁止同一 API 別名對應不同中文名稱，避免覆核畫面顯示不穩定。"""
    descriptions: dict[str, str] = {}
    for field in fields:
        for alias, description in field.aliases:
            previous = descriptions.setdefault(alias, description)
            if previous != description:
                raise ValueError(f"API 別名中文名稱衝突：{alias} -> {previous} / {description}")


def java_escape(value: str) -> str:
    """轉義 Java 字串常值所需的反斜線與雙引號。"""
    return value.replace("\\", "\\\\").replace('"', '\\"')


def render_java(fields: list[FieldMetadata]) -> str:
    """產生完整 SqlFieldName enum，格式可再交由 Spotless 處理。"""
    constants: list[str] = []
    for field in fields:
        argument_lines = [
            f'\t\t"{java_escape(field.qualified_table_name)}"',
            f'\t\t"{java_escape(field.column_name)}"',
            f'\t\t"{java_escape(field.api_field_name)}"',
            f'\t\t"{java_escape(field.description)}"',
        ]
        if field.aliases:
            alias_lines = [
                f'\t\t\t"{java_escape(alias)}", "{java_escape(description)}"'
                for alias, description in field.aliases
            ]
            argument_lines.append("\t\tMap.of(\n" + ",\n".join(alias_lines) + "\n\t\t)")
        constants.append(f"\t{field.enum_name}(\n" + ",\n".join(argument_lines) + "\n\t)")
    constants_text = ",\n".join(constants) + ";"
    return f'''package tw.com.insurance.api.metadata.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** SQL 實體欄位的唯一中文名稱契約；由完成 Flyway 的 MySQL schema 產生。 */
public enum SqlFieldName {{
\t// @formatter:off -- 以下常數由 scripts/generate_sql_field_names.py 產生。
{constants_text}
\t// @formatter:on

\tprivate final String tableName;
\tprivate final String columnName;
\tprivate final String apiFieldName;
\tprivate final String description;
\tprivate final Map<String, String> apiFieldAliases;

\tSqlFieldName(String tableName, String columnName, String apiFieldName, String description) {{
\t\tthis(tableName, columnName, apiFieldName, description, Map.of());
\t}}

\tSqlFieldName(String tableName, String columnName, String apiFieldName, String description,
\t\t\tMap<String, String> apiFieldAliases) {{
\t\tthis.tableName = tableName;
\t\tthis.columnName = columnName;
\t\tthis.apiFieldName = apiFieldName;
\t\tthis.description = description;
\t\tthis.apiFieldAliases = Map.copyOf(apiFieldAliases);
\t}}

\tpublic String tableName() {{
\t\treturn tableName;
\t}}

\tpublic String columnName() {{
\t\treturn columnName;
\t}}

\tpublic String apiFieldName() {{
\t\treturn apiFieldName;
\t}}

\tpublic String description() {{
\t\treturn description;
\t}}

\t/**
\t * 取得由同一 SQL 欄位衍生的 API 業務欄位與繁中名稱。
\t *
\t * @return 不可變的 API 欄位別名與繁中名稱
\t */
\tpublic Map<String, String> apiFieldAliases() {{
\t\treturn apiFieldAliases;
\t}}

\tpublic static List<SqlFieldName> all() {{
\t\treturn Arrays.asList(values());
\t}}

\t/**
\t * 依 API payload 欄位名稱取得繁中顯示名稱，包含與加密 SQL 欄位對應的業務別名。
\t *
\t * @param apiFieldName API payload 欄位名稱
\t * @return 找到時回傳繁中顯示名稱
\t */
\tpublic static Optional<String> findDescriptionByApiField(String apiFieldName) {{
\t\treturn Arrays.stream(values()).map(field -> field.descriptionForApiField(apiFieldName))
\t\t\t\t.flatMap(Optional::stream).findFirst();
\t}}

\t/** 判斷指定 API 欄位是否由本 SQL 欄位或其業務別名提供。 */
\tprivate Optional<String> descriptionForApiField(String requestedApiFieldName) {{
\t\tif (apiFieldName.equals(requestedApiFieldName)) {{
\t\t\treturn Optional.of(description);
\t\t}}
\t\treturn Optional.ofNullable(apiFieldAliases.get(requestedApiFieldName));
\t}}
}}
'''


def unescape_java(value: str) -> str:
    """還原產生器支援的 Java 字串跳脫。"""
    return value.replace('\\"', '"').replace("\\\\", "\\")


def parse_java_fields(path: Path) -> list[FieldMetadata]:
    """以括號平衡解析 enum constants，供 check 模式做語意而非排版比對。"""
    source = path.read_text(encoding="utf-8")
    constant_source = source[source.index("public enum SqlFieldName") : source.index(";", source.index("public enum SqlFieldName")) + 1]
    entries: list[str] = []
    current: list[str] = []
    depth = 0
    in_string = False
    escaped = False
    started = False
    for character in constant_source[constant_source.index("{") + 1 :]:
        if in_string:
            current.append(character)
            if escaped:
                escaped = False
            elif character == "\\":
                escaped = True
            elif character == '"':
                in_string = False
            continue
        if character == '"':
            in_string = True
            current.append(character)
        elif character == "(":
            started = True
            depth += 1
            current.append(character)
        elif character == ")":
            depth -= 1
            current.append(character)
        elif started and depth == 0 and character in ",;":
            entries.append("".join(current).strip())
            current = []
            started = False
            if character == ";":
                break
        else:
            current.append(character)
    fields: list[FieldMetadata] = []
    for entry in entries:
        values = [unescape_java(match.group(1)) for match in JAVA_STRING_PATTERN.finditer(entry)]
        if len(values) < 4 or (len(values) - 4) % 2:
            raise ValueError(f"無法解析 SqlFieldName enum constant：{entry[:120]}")
        table_parts = values[0].split(".", maxsplit=1)
        aliases = tuple(zip(values[4::2], values[5::2]))
        fields.append(FieldMetadata(table_parts[0], table_parts[1], values[1], values[3], aliases))
    return fields


def field_signature(field: FieldMetadata) -> tuple[object, ...]:
    """建立與排版無關的 enum 契約簽章。"""
    return (
        field.qualified_table_name,
        field.column_name,
        field.api_field_name,
        field.description,
        field.aliases,
    )


def check_java(expected: list[FieldMetadata], java_file: Path) -> None:
    """比較資料庫最終 schema 與已提交 enum，列出第一批差異。"""
    actual = parse_java_fields(java_file)
    expected_signatures = [field_signature(field) for field in expected]
    actual_signatures = [field_signature(field) for field in actual]
    if expected_signatures == actual_signatures:
        print(f"SqlFieldName 契約一致：{len(expected)} 個 SQL 欄位")
        return
    expected_set = set(expected_signatures)
    actual_set = set(actual_signatures)
    missing = sorted(expected_set - actual_set)[:10]
    unexpected = sorted(actual_set - expected_set)[:10]
    details = []
    if missing:
        details.append("缺少或內容不同：\n" + "\n".join(f"  + {item}" for item in missing))
    if unexpected:
        details.append("多出或內容不同：\n" + "\n".join(f"  - {item}" for item in unexpected))
    raise ValueError("SqlFieldName.java 未與 MySQL COMMENT 同步\n" + "\n".join(details))


def main() -> int:
    """執行 metadata 讀取、驗證、產生或比對。"""
    args = parse_args()
    try:
        rows = query_mysql() if args.mysql else read_metadata_file(args.metadata_file)
        fields = build_fields(rows, load_overrides(args.overrides))
        if args.write:
            args.java_file.write_text(render_java(fields), encoding="utf-8")
            print(f"已產生 {args.java_file}：{len(fields)} 個 SQL 欄位")
        else:
            check_java(fields, args.java_file)
        return 0
    except (OSError, RuntimeError, ValueError, json.JSONDecodeError) as error:
        print(f"SQL 欄位 metadata 檢查失敗：{error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
