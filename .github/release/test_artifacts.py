"""验证 Maven API 依赖与内嵌依赖的发布校验，不连接外部服务。"""

import hashlib
import json
import shutil
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

import artifacts

VERSION = "2.0.0"
GAME = "1.21.1"
SHA = "a" * 40
GROUP = "dev.dubhe"
ARTIFACT_ID = f"anvilcraft-neoforge-{GAME}"
STEM = f"{ARTIFACT_ID}-{VERSION}"


class ArtifactTests(unittest.TestCase):
    def setUp(self):
        directory = self.enterContext(tempfile.TemporaryDirectory())
        self.source = Path(directory) / "source"
        self.dest = Path(directory) / "dist"
        (self.source / "gradle").mkdir(parents=True)
        (self.source / "gradle/libs.versions.toml").write_text("""\
[versions]
minecraft = "1.21.1"
anvillib = "2.0.0"
ageratum = "1.0.0"

[libraries]
anvillib = { group = "dev.anvilcraft.lib", name = "anvillib-neoforge-1.21.1", version.ref = "anvillib" }
ageratum = { group = "dev.anvilcraft.resource", name = "ageratum-neoforge-1.21.1", version.ref = "ageratum" }
""", encoding="utf-8")
        (self.source / "gradle.properties").write_text(f"maven_group={GROUP}\n", encoding="utf-8")
        staging = self.source / "build/release/staging"
        self.prefix = staging / GROUP.replace(".", "/") / ARTIFACT_ID / VERSION / STEM
        self.prefix.parent.mkdir(parents=True)
        self.write_pom()
        Path(str(self.prefix) + ".module").write_text(json.dumps({
            "component": {"group": GROUP, "module": ARTIFACT_ID, "version": VERSION},
        }), encoding="utf-8")

        jar = self.source / "build/libs" / f"{STEM}.jar"
        jar.parent.mkdir(parents=True)
        nested = b"ageratum"
        nested_path = "META-INF/jarjar/ageratum.jar"
        metadata = {"jars": [{
            "identifier": {"group": "dev.anvilcraft.resource", "artifact": "ageratum-neoforge-1.21.1"},
            "version": {"artifactVersion": "1.0.0"},
            "path": nested_path,
        }]}
        with zipfile.ZipFile(jar, "w") as archive:
            archive.writestr("META-INF/neoforge.mods.toml",
                             f'[[mods]]\nmodId="anvilcraft"\nversion="{VERSION}"\n')
            archive.writestr("META-INF/jarjar/metadata.json", json.dumps(metadata))
            archive.writestr(nested_path, nested)
        coordinates = "dev.anvilcraft.resource:ageratum-neoforge-1.21.1:1.0.0"
        self.embedded = self.source / "build/release/embedded.json"
        self.embedded.write_text(json.dumps({coordinates: hashlib.sha256(nested).hexdigest()}), encoding="utf-8")
        shutil.copyfile(jar, Path(str(self.prefix) + ".jar"))
        sources = jar.with_name(f"{STEM}-sources.jar")
        sources.write_bytes(b"sources")
        shutil.copyfile(sources, Path(str(self.prefix) + "-sources.jar"))

    def write_pom(self, version="2.0.0", scope="compile", include_anvillib=True):
        dependency = ""
        if include_anvillib:
            dependency = f"""\
    <dependency>
      <groupId>dev.anvilcraft.lib</groupId>
      <artifactId>anvillib-neoforge-1.21.1</artifactId>
      <version>{version}</version>
      <scope>{scope}</scope>
    </dependency>"""
        Path(str(self.prefix) + ".pom").write_text(f"""\
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>{GROUP}</groupId>
  <artifactId>{ARTIFACT_ID}</artifactId>
  <version>{VERSION}</version>
  <dependencies>
{dependency}
  </dependencies>
</project>
""", encoding="utf-8")

    def collect(self):
        with patch.object(artifacts.subprocess, "check_output", return_value=SHA), \
                patch.object(artifacts, "summary"):
            artifacts.collect(self.source, "1.21", SHA, VERSION, self.dest)

    def test_ageratum_can_be_embedded_without_maven_api_dependency(self):
        self.collect()
        entry = json.loads((self.dest / "entry.json").read_text(encoding="utf-8"))
        self.assertEqual(entry["jar"], f"{STEM}.jar")
        self.assertTrue((self.dest / f"{STEM}-sources.jar").is_file())

    def test_anvillib_remains_a_required_maven_api_dependency(self):
        for version, scope, included in [("2.0.0", "compile", False), ("1.0.0", "compile", True),
                                         ("2.0.0", "runtime", True)]:
            with self.subTest(version=version, scope=scope, included=included):
                self.write_pom(version, scope, included)
                with self.assertRaisesRegex(ValueError, "Invalid API dependency for anvillib"):
                    self.collect()

    def test_embedded_ageratum_is_still_verified(self):
        self.embedded.write_text("{}", encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "Embedded dependencies differ"):
            self.collect()


if __name__ == "__main__":
    unittest.main()
