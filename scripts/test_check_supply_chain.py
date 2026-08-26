#!/usr/bin/env python3
"""測試供應鏈 gate 的主要失敗情境。"""

from __future__ import annotations

import importlib.util
import json
import tempfile
import unittest
from pathlib import Path


CHECKER_PATH = Path(__file__).with_name("check_supply_chain.py")
SPEC = importlib.util.spec_from_file_location("check_supply_chain", CHECKER_PATH)
if SPEC is None or SPEC.loader is None:
    raise RuntimeError(f"無法載入供應鏈檢查器：{CHECKER_PATH}")
CHECKER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECKER)


class SupplyChainCheckerTest(unittest.TestCase):
    """確認安全 gate 不會把報告模式或浮動版本誤判為通過。"""

    def test_dependency_check_rejects_non_blocking_configuration(self) -> None:
        """`failOnError=false` 與過高 CVSS 門檻都必須回報。"""
        with tempfile.TemporaryDirectory() as directory:
            module_dir = Path(directory)
            (module_dir / "pom.xml").write_text(
                """<plugin>
<artifactId>dependency-check-maven</artifactId><version>12.2.2</version>
<configuration><failBuildOnCVSS>9</failBuildOnCVSS><failOnError>false</failOnError></configuration>
</plugin>""",
                encoding="utf-8",
            )
            wrapper_dir = module_dir / ".mvn" / "wrapper"
            wrapper_dir.mkdir(parents=True)
            (wrapper_dir / "maven-wrapper.properties").write_text(
                "distributionSha256Sum=" + "a" * 64,
                encoding="utf-8",
            )
            errors: list[str] = []

            CHECKER.validate_dependency_check(module_dir, errors)

        self.assertTrue(any("failOnError" in error for error in errors))
        self.assertTrue(any("CVSS 7" in error for error in errors))

    def test_frontend_rejects_range_and_lock_drift(self) -> None:
        """npm 浮動 direct version 與 lockfile 漂移都必須失敗。"""
        with tempfile.TemporaryDirectory() as directory:
            frontend_dir = Path(directory)
            (frontend_dir / "package.json").write_text(
                json.dumps(
                    {
                        "dependencies": {"vue": "^3.5.0"},
                        "scripts": {"sbom": "cyclonedx-npm"},
                    }
                ),
                encoding="utf-8",
            )
            (frontend_dir / "package-lock.json").write_text(
                json.dumps({"packages": {"": {"dependencies": {"vue": "3.5.24"}}}}),
                encoding="utf-8",
            )
            errors: list[str] = []

            CHECKER.validate_frontend(frontend_dir, errors)

        self.assertTrue(any("未精確鎖定" in error for error in errors))
        self.assertTrue(any("direct dependencies 不一致" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
