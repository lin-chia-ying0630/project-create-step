#!/usr/bin/env python3
"""檢查專案已建立的共用契約是否被 feature 重複實作。"""

from __future__ import annotations

import re
import sys
from pathlib import Path


def find_violations(root: Path) -> list[str]:
    """掃描前後端已明確共用化的契約並回傳違規位置。"""
    violations: list[str] = []
    feature_root = root / "create-web/src/features"
    for path in feature_root.rglob("*"):
        if not path.is_file() or path.suffix not in {".ts", ".vue"}:
            continue
        text = path.read_text(encoding="utf-8")
        relative = path.relative_to(root)
        if path.suffix == ".ts" and re.search(r"JSON\.stringify|Content-Type['\"]?\s*:\s*['\"]application/json", text):
            violations.append(f"{relative}: JSON 寫入必須使用 shared jsonRequest")
        if path.suffix == ".ts" and re.search(r"export\s+interface\s+\w*Page(?:Result)?\s*\{", text):
            violations.append(f"{relative}: 分頁型別必須延用 shared PageResult<T>")
        if path.suffix == ".vue" and re.search(
            r"<p[^>]*class=['\"][^'\"]*(?:status-message\s+(?:success|error)|(?:success|error)\s+status-message)[^'\"]*['\"]",
            text,
        ):
            violations.append(f"{relative}: 成功或錯誤提示必須使用 StatusMessage.vue")

    mapper_root = root / "create-api/src/main/resources/mapper"
    for path in mapper_root.rglob("*.xml"):
        text = path.read_text(encoding="utf-8")
        if re.search(r"role_code\s*=\s*['\"](?:ADMIN|MAKER|REVIEWER)['\"]", text):
            violations.append(f"{path.relative_to(root)}: 固定角色必須由 AuthorizationRole 參數傳入")

    java_root = root / "create-api/src/main/java"
    resolver = java_root / "tw/com/insurance/api/common/util/RequestIdResolver.java"
    for path in java_root.rglob("*.java"):
        if path == resolver:
            continue
        text = path.read_text(encoding="utf-8")
        if re.search(r"requestId\s*==\s*null.*requestId\.isBlank\(\)", text, re.DOTALL):
            violations.append(f"{path.relative_to(root)}: Request ID 必須使用 RequestIdResolver")
    return violations


def main() -> int:
    """執行共用契約掃描並以 exit code 供 CI 判斷。"""
    root = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
    violations = find_violations(root)
    if violations:
        for violation in violations:
            print(f"[ERROR] {violation}")
        print(f"共用契約檢查失敗：{len(violations)} 項")
        return 1
    print("[OK] 共用契約檢查通過")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
