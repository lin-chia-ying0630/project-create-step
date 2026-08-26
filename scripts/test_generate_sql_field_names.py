import importlib.util
import sys
import tempfile
import unittest
from pathlib import Path


SCRIPT_PATH = Path(__file__).with_name("generate_sql_field_names.py")
SPEC = importlib.util.spec_from_file_location("generate_sql_field_names", SCRIPT_PATH)
MODULE = importlib.util.module_from_spec(SPEC)
assert SPEC.loader is not None
sys.modules[SPEC.name] = MODULE
SPEC.loader.exec_module(MODULE)


class GenerateSqlFieldNamesTest(unittest.TestCase):
    def test_export_query_includes_every_non_system_business_schema(self):
        query = MODULE.EXPORT_SQL.read_text(encoding="utf-8")

        self.assertIn("table_schema NOT IN", query)
        self.assertNotIn("table_schema IN ('customer'", query)

    def test_generates_and_parses_database_comment_and_alias(self):
        rows = [
            ("customer", "customer_master", "customer_id", "客戶識別碼"),
            ("customer", "customer_identity_document", "identity_no_ciphertext", "證件號碼密文"),
        ]
        overrides = {
            "customer.customer_identity_document.identity_no_ciphertext": (
                ("identityNo", "證件號碼"),
            )
        }
        fields = MODULE.build_fields(rows, overrides)

        with tempfile.TemporaryDirectory() as directory:
            java_file = Path(directory) / "SqlFieldName.java"
            java_file.write_text(MODULE.render_java(fields), encoding="utf-8")
            parsed = MODULE.parse_java_fields(java_file)
            generated_source = java_file.read_text(encoding="utf-8")

        self.assertEqual(
            [MODULE.field_signature(field) for field in fields],
            [MODULE.field_signature(field) for field in parsed],
        )
        self.assertIn("public Map<String, String> apiFieldAliases()", generated_source)

    def test_rejects_missing_chinese_comment(self):
        rows = [("customer", "customer_master", "customer_id", "customer id")]

        with self.assertRaisesRegex(ValueError, "未包含繁中名稱"):
            MODULE.build_fields(rows, {})

    def test_rejects_override_for_unknown_column(self):
        rows = [("customer", "customer_master", "customer_id", "客戶識別碼")]

        with self.assertRaisesRegex(ValueError, "override 找不到 SQL 欄位"):
            MODULE.build_fields(rows, {"customer.unknown.value": ()})


if __name__ == "__main__":
    unittest.main()
