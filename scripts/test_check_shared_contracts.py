import importlib.util
import tempfile
import unittest
from pathlib import Path

SCRIPT_PATH = Path(__file__).with_name("check_shared_contracts.py")
SPEC = importlib.util.spec_from_file_location("check_shared_contracts", SCRIPT_PATH)
CHECKER = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(CHECKER)


class SharedContractCheckerTests(unittest.TestCase):
    """驗證共用契約掃描能阻止重複實作且不誤判共用層。"""

    def test_feature_json_serialization_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            feature = root / "create-web/src/features/example/api/exampleApi.ts"
            feature.parent.mkdir(parents=True)
            feature.write_text("JSON.stringify({ value: 1 })", encoding="utf-8")

            self.assertTrue(any("jsonRequest" in item for item in CHECKER.find_violations(root)))

    def test_shared_json_serialization_is_allowed(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            shared = root / "create-web/src/shared/api/apiClient.ts"
            shared.parent.mkdir(parents=True)
            shared.write_text("JSON.stringify({ value: 1 })", encoding="utf-8")

            self.assertEqual([], CHECKER.find_violations(root))


if __name__ == "__main__":
    unittest.main()
