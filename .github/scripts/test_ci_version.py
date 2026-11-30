"""验证 CI 版本号后缀与发布类型判定逻辑，不连接外部服务。"""

import io
import json
import os
import tempfile
import unittest
from contextlib import chdir
from pathlib import Path
from unittest.mock import patch
from urllib.error import HTTPError

import ci_version


class CiVersionTests(unittest.TestCase):
    def test_classify_all_supported_cases(self):
        cases = [
            ("1.6.1", "1.6.0", ("build", "beta")),
            ("1.6.2", "1.6.0", ("build", "beta")),
            ("1.6.0", "1.5.5", ("snapshot", "alpha")),
            ("2.0.0", "1.6.0", ("snapshot", "alpha")),
            ("1.6.0", "1.6.0", ("hotfix", "release")),
            ("1.6.0", "v1.6.0", ("hotfix", "release")),
            ("1.6.0", None, ("snapshot", "alpha")),
        ]
        for current, latest, expected in cases:
            with self.subTest(current=current, latest=latest):
                self.assertEqual(ci_version.classify(current, latest), expected)

    def test_classify_rejects_downgrade_or_invalid_versions(self):
        for current, latest in [
            ("1.5.9", "1.6.0"),
            ("1.6.1+beta.1", "1.6.0"),
            ("1.6", "1.6.0"),
            ("01.6.0", "1.6.0"),
            ("v1.6.1", "1.6.0"),
            ("1.6.1", "1.6.0+rc.1"),
        ]:
            with self.subTest(current=current, latest=latest), self.assertRaises(ValueError):
                ci_version.classify(current, latest)

    def test_read_mod_version_handles_lf_crlf_and_invalid_properties(self):
        with tempfile.TemporaryDirectory() as tmp:
            props = Path(tmp) / "gradle.properties"
            for content, expected in [
                (b"mod_version=1.6.1\n", "1.6.1"),
                (b"# comment\r\nmod_version = 1.6.0 \r\njava_version=21\r\n", "1.6.0"),
            ]:
                props.write_bytes(content)
                self.assertEqual(ci_version.read_mod_version(props), expected)
            for invalid in (b"", b"java_version=21\n", b"mod_version=1.6.0\nmod_version=1.6.1\n"):
                props.write_bytes(invalid)
                with self.assertRaises(ValueError):
                    ci_version.read_mod_version(props)

    def test_fetch_latest_tag_handles_200_404_and_500(self):
        with patch.object(ci_version, "urlopen", return_value=io.BytesIO(json.dumps({"tag_name": "1.6.0"}).encode())) as open_url:
            self.assertEqual(ci_version.fetch_latest_tag("Anvil-Dev/AnvilCraft", "secret-token"), "1.6.0")
            request = open_url.call_args.args[0]
            self.assertEqual(request.get_header("Authorization"), "Bearer secret-token")

        err_404 = HTTPError("url", 404, "Not Found", {}, io.BytesIO(b""))
        with patch.object(ci_version, "urlopen", side_effect=err_404):
            self.assertIsNone(ci_version.fetch_latest_tag("Anvil-Dev/AnvilCraft"))

        err_500 = HTTPError("url", 500, "Server Error", {}, io.BytesIO(b"boom"))
        with patch.object(ci_version, "urlopen", side_effect=err_500):
            with self.assertRaisesRegex(RuntimeError, "HTTP 500"):
                ci_version.fetch_latest_tag("Anvil-Dev/AnvilCraft")

    def test_main_writes_resolved_values_to_github_env(self):
        with tempfile.TemporaryDirectory() as tmp, chdir(tmp):
            Path("gradle.properties").write_text("mod_version=1.6.1\n", encoding="utf-8")
            env_file = Path("github_env")
            with patch.dict(os.environ, {"GITHUB_REPOSITORY": "Anvil-Dev/AnvilCraft", "GITHUB_ENV": str(env_file)}, clear=False), \
                    patch.object(ci_version, "fetch_latest_tag", return_value="1.6.0"):
                ci_version.main()
            self.assertEqual(env_file.read_text(encoding="utf-8").splitlines(), ["BUILD_TYPE=build", "VERSION_TYPE=beta"])


if __name__ == "__main__":
    unittest.main()
