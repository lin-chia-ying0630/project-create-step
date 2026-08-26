#!/usr/bin/env python3
"""檢查本 repository 的依賴鎖定、SCA、SAST、secret scan 與 SBOM gate。"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path


EXACT_SEMVER_PATTERN = re.compile(r"^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?$")
SHA256_PATTERN = re.compile(r"^distributionSha256Sum=[0-9a-f]{64}$", re.MULTILINE)
REQUIRED_CI_TOKENS = (
    "dependency-check:",
    "npm-audit:",
    "secret-scan:",
    "sast:",
    "sbom:",
    "NVD_API_KEY",
    "github/codeql-action/init@",
    "ghcr.io/gitleaks/gitleaks:v8.27.0",
    "org.cyclonedx:cyclonedx-maven-plugin:makeAggregateBom",
    "npm run sbom",
)


def add_error(errors: list[str], message: str) -> None:
    """加入不重複錯誤，讓 CI 輸出順序穩定。"""
    if message not in errors:
        errors.append(message)


def read_text(path: Path, errors: list[str]) -> str:
    """讀取必要 UTF-8 檔案，缺檔時回報而不中斷其他檢查。"""
    if not path.is_file():
        add_error(errors, f"缺少供應鏈必要檔案：{path}")
        return ""
    try:
        return path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        add_error(errors, f"供應鏈設定不是合法 UTF-8：{path}")
        return ""


def validate_dependency_check(module_dir: Path, errors: list[str]) -> None:
    """確認 Maven SCA 使用精確版本，且掃描器錯誤與高風險弱點都會阻擋。"""
    pom_file = module_dir / "pom.xml"
    pom_text = read_text(pom_file, errors)
    plugin_match = re.search(
        r"<artifactId>dependency-check-maven</artifactId>\s*"
        r"<version>([^<]+)</version>\s*<configuration>(.*?)</configuration>",
        pom_text,
        re.DOTALL,
    )
    if not plugin_match:
        add_error(errors, f"Maven 模組缺少具明確版本的 Dependency-Check：{pom_file}")
        return
    version, configuration = plugin_match.groups()
    if not EXACT_SEMVER_PATTERN.fullmatch(version.strip()):
        add_error(errors, f"Dependency-Check 版本未精確鎖定：{pom_file} -> {version.strip()}")
    if "<failOnError>true</failOnError>" not in configuration:
        add_error(errors, f"Dependency-Check failOnError 必須為 true：{pom_file}")
    cvss_match = re.search(r"<failBuildOnCVSS>([0-9.]+)</failBuildOnCVSS>", configuration)
    if not cvss_match or float(cvss_match.group(1)) > 7:
        add_error(errors, f"Dependency-Check 必須阻擋 CVSS 7 以上弱點：{pom_file}")

    wrapper_file = module_dir / ".mvn" / "wrapper" / "maven-wrapper.properties"
    wrapper_text = read_text(wrapper_file, errors)
    if not SHA256_PATTERN.search(wrapper_text):
        add_error(errors, f"Maven Wrapper distribution 未鎖定 SHA-256：{wrapper_file}")


def validate_frontend(frontend_dir: Path, errors: list[str]) -> None:
    """確認 npm direct dependencies 與 lockfile 一致且使用精確版本。"""
    package_file = frontend_dir / "package.json"
    lock_file = frontend_dir / "package-lock.json"
    try:
        package_data = json.loads(read_text(package_file, errors) or "{}")
        lock_data = json.loads(read_text(lock_file, errors) or "{}")
    except json.JSONDecodeError as error:
        add_error(errors, f"npm JSON 格式錯誤：{error}")
        return

    direct_dependencies: dict[str, str] = {}
    for section in ("dependencies", "devDependencies"):
        direct_dependencies.update(package_data.get(section, {}))
    for dependency, version in sorted(direct_dependencies.items()):
        if not isinstance(version, str) or not EXACT_SEMVER_PATTERN.fullmatch(version):
            add_error(errors, f"npm direct dependency 未精確鎖定：{dependency} -> {version}")

    locked_root = lock_data.get("packages", {}).get("", {})
    locked_dependencies = {
        **locked_root.get("dependencies", {}),
        **locked_root.get("devDependencies", {}),
    }
    if direct_dependencies != locked_dependencies:
        add_error(errors, f"package.json 與 package-lock.json direct dependencies 不一致：{frontend_dir}")
    if "sbom" not in package_data.get("scripts", {}):
        add_error(errors, f"前端缺少可重現 SBOM script：{package_file}")


def validate_repository(repository_root: Path) -> list[str]:
    """執行完整供應鏈 gate 並回傳所有可修正錯誤。"""
    errors: list[str] = []
    root_pom = read_text(repository_root / "pom.xml", errors)
    module_names = re.findall(r"<module>([^<]+)</module>", root_pom)
    for module_name in module_names:
        validate_dependency_check(repository_root / module_name, errors)

    if "cyclonedx-maven-plugin" not in root_pom or "<version>${cyclonedx-maven-plugin.version}</version>" not in root_pom:
        add_error(errors, "root pom.xml 缺少明確版本的 CycloneDX Maven plugin")

    frontend_dirs = sorted(path.parent for path in repository_root.glob("*/package.json"))
    for frontend_dir in frontend_dirs:
        validate_frontend(frontend_dir, errors)

    ci_text = read_text(repository_root / ".github" / "workflows" / "ci.yml", errors)
    for token in REQUIRED_CI_TOKENS:
        if token not in ci_text:
            add_error(errors, f"CI 缺少供應鏈 gate：{token}")

    dependabot_text = read_text(repository_root / ".github" / "dependabot.yml", errors)
    for ecosystem in ("github-actions", "maven", "npm"):
        if f'package-ecosystem: "{ecosystem}"' not in dependabot_text:
            add_error(errors, f"Dependabot 未涵蓋 package ecosystem：{ecosystem}")
    return sorted(errors)


def main() -> int:
    """執行供應鏈檢查並以 exit code 提供 CI blocking 判定。"""
    repository_root = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
    errors = validate_repository(repository_root)
    if errors:
        for error in errors:
            print(f"[ERROR] {error}")
        print(f"供應鏈檢查失敗：共 {len(errors)} 項。")
        return 1
    print("[OK] 依賴鎖定、SCA、SAST、secret scan、SBOM 與 Dependabot 契約一致。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
