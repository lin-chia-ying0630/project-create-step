import importlib.util
import sys
import tempfile
import unittest
from pathlib import Path


SCRIPT_PATH = Path(__file__).with_name("check_sql_field_metadata.py")
SPEC = importlib.util.spec_from_file_location("check_sql_field_metadata", SCRIPT_PATH)
MODULE = importlib.util.module_from_spec(SPEC)
assert SPEC.loader is not None
sys.modules[SPEC.name] = MODULE
SPEC.loader.exec_module(MODULE)


class CheckSqlFieldMetadataTest(unittest.TestCase):
    def test_export_query_only_includes_application_business_schemas(self):
        query = MODULE.EXPORT_SQL.read_text(encoding="utf-8")

        self.assertIn("table_schema IN ('customer','main','new_contract')", query)
        self.assertNotIn("table_schema NOT IN", query)

    def test_accepts_database_comment_and_structural_alias(self):
        rows = [
            ("customer", "customer_master", "customer_id", "客戶識別碼"),
            ("customer", "customer_identity_document", "identity_no_ciphertext", "證件號碼密文"),
        ]

        count = MODULE.validate_metadata(
            rows,
            {"customer.customer_identity_document.identity_no_ciphertext": ("identityNo",)},
        )

        self.assertEqual(2, count)

    def test_rejects_missing_chinese_comment(self):
        rows = [("customer", "customer_master", "customer_id", "customer id")]

        with self.assertRaisesRegex(ValueError, "缺少繁中 COMMENT"):
            MODULE.validate_metadata(rows, {})

    def test_rejects_alias_for_unknown_column(self):
        rows = [("customer", "customer_master", "customer_id", "客戶識別碼")]

        with self.assertRaisesRegex(ValueError, "找不到 SQL 欄位"):
            MODULE.validate_metadata(rows, {"customer.unknown.value": ("unknownValue",)})

    def test_reads_alias_file_without_chinese_copy(self):
        with tempfile.TemporaryDirectory() as directory:
            aliases_file = Path(directory) / "aliases.json"
            aliases_file.write_text(
                '{"customer.customer_master.customer_id":{"aliases":["customerId"]}}',
                encoding="utf-8",
            )

            aliases = MODULE.load_aliases(aliases_file)

        self.assertEqual(
            {"customer.customer_master.customer_id": ("customerId",)},
            aliases,
        )


if __name__ == "__main__":
    unittest.main()
