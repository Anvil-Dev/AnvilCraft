"""根据 mod_version 与仓库最新正式 Release 判定 CI 构建版本号后缀及发布类型。"""

import json
import os
import re
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen

SEMVER_PATTERN = re.compile(r"(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)")
VERSION_LINE = re.compile(rb"(?m)^mod_version[ \t]*=[ \t]*([^\s#]+)[ \t]*(?=\r?$)")


def read_mod_version(path=Path("gradle.properties")):
    """从 gradle.properties 读取唯一的 mod_version 属性值。"""
    matches = VERSION_LINE.findall(Path(path).read_bytes())
    if len(matches) != 1:
        raise ValueError("Expected one mod_version property")
    return matches[0].decode("utf-8")


def parse_semver(raw):
    """解析严格的 X.Y.Z 三段版本号，不合法时抛出 ValueError。"""
    match = SEMVER_PATTERN.fullmatch(raw)
    if not match:
        raise ValueError(f"Invalid semantic version: {raw}")
    return tuple(int(part) for part in match.groups())


def fetch_latest_tag(repository, token=None):
    """查询仓库全局最新正式 Release 的 tag；仓库无正式 Release 时返回 None。"""
    headers = {
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    request = Request(f"https://api.github.com/repos/{repository}/releases/latest", headers=headers)
    try:
        with urlopen(request, timeout=30) as response:
            return json.load(response)["tag_name"]
    except HTTPError as error:
        if error.code == 404:
            return None
        raise RuntimeError(f"GitHub GET releases/latest: HTTP {error.code}: {error.read().decode()[:500]}") from error


def classify(current_version, latest_tag):
    """比较当前版本与最新正式版，返回 (BUILD_TYPE, VERSION_TYPE)。"""
    current = parse_semver(current_version)
    if latest_tag is None:
        return "snapshot", "alpha"
    latest = parse_semver(latest_tag.removeprefix("v"))
    if current < latest:
        raise ValueError(f"mod_version {current_version} is lower than latest release {latest_tag}")
    if current == latest:
        return "hotfix", "release"
    if current[:2] == latest[:2]:
        return "build", "beta"
    return "snapshot", "alpha"


def main():
    """判定构建类型并写入 GITHUB_ENV。"""
    current_version = read_mod_version()
    latest_tag = fetch_latest_tag(os.environ["GITHUB_REPOSITORY"], os.environ.get("GH_TOKEN"))
    build_type, version_type = classify(current_version, latest_tag)
    env_file = os.getenv("GITHUB_ENV")
    if env_file:
        with open(env_file, "a", encoding="utf-8") as handle:
            print(f"BUILD_TYPE={build_type}", file=handle)
            print(f"VERSION_TYPE={version_type}", file=handle)
    print(f"mod_version={current_version}, latest={latest_tag or '(none)'} -> BUILD_TYPE={build_type}, VERSION_TYPE={version_type}")


if __name__ == "__main__":
    main()
