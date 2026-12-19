# SPDX-License-Identifier: Apache-2.0
"""Check GuicedEE licensing from the shared DevSuite checkout."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SERVICES = ROOT / "GuicedEE/services"
GUICE = SERVICES / "Google/guice-core"
EXAMPLE_LICENSE = ROOT / "GuicedEE/website/src/main/resources/src/assets/example-projects/LICENSE.txt"
FRAGMENT = ROOT / "GuicedEE/inject/src/main/resources/META-INF/web-fragment.xml"
WASI = ROOT.parent / "guicedee-wasi-experiment"
APACHE = "ddacef491153f45022f5619519bb2016374a8c36e75153768493f45fb38d7992"
SPDX = "SPDX-License-Identifier: Apache-2.0"


def digest(path):
    # Ignore checkout line endings and license text wrapping.
    return hashlib.sha256(b"".join(path.read_bytes().split())).hexdigest()


def repositories():
    yield ROOT
    if (WASI / ".git").exists():
        yield WASI
    for parent in (ROOT, ROOT / "GuicedEE/representations", SERVICES):
        config = (parent / ".gitmodules").read_text(encoding="utf8")
        for name in re.findall(r"^\s*path\s*=\s*(\S+)", config, re.M):
            if parent != ROOT or name.startswith("GuicedEE/") or name == "benchmarks":
                yield parent / name


def files(repo):
    if not (repo / ".git").exists():
        raise AssertionError(f"Initialize missing checkout {repo}")
    output = subprocess.check_output([
        "git", "-C", str(repo), "ls-files", "-z", "--cached", "--others", "--exclude-standard"
    ])
    for name in output.decode("utf8").split("\0"):
        if name and (repo != ROOT or name.startswith(("GuicedEE/", "tools/"))):
            yield name


def owned_source(repo, name):
    if not name.endswith((".java", ".kt")):
        return False
    if repo == WASI:
        return "/org/teavm/" not in name
    if repo == GUICE:
        return name.endswith("/module-info.java") or "/com/google/inject/gee/" in name
    if repo.is_relative_to(SERVICES):
        return ("/com/guicedee/" in name or name.startswith("verification/")
                or name.endswith("/module-info.java"))
    return True


def apache_header(text):
    comments = re.match(r"(?:\s+|//[^\n]*|/\*.*?\*/)*", text, re.S).group()
    if re.search(r"GNU (?:Lesser |Affero )?General|\b[AL]?GPL\b|gnu.org/licenses", comments, re.I):
        return False
    identifiers = re.findall(r"SPDX-License-Identifier:\s*([^\r\n*]+)", comments)
    if identifiers:
        return all(value.strip() == "Apache-2.0" for value in identifiers)
    return bool(re.search(r"Licensed under the Apache License, Version 2\.0|"
                          r"governed by the Apache 2\.0 license", comments, re.I))


def apache_pom(path, require):
    project = ET.parse(path)
    licenses = project.findall("{*}licenses/{*}license")
    if not licenses:
        parent = project.findtext("{*}parent/{*}groupId", "")
        return (not require and project.find("{*}licenses") is None
                and (parent in {"com.guicedee", "dev.guicedee.benchmarks"}
                     or parent.startswith("com.guicedee.")))
    name = licenses[0].findtext("{*}name", "").strip()
    url = licenses[0].findtext("{*}url", "").strip()
    return (len(licenses) == 1 and re.fullmatch(r"(?:The )?Apache (?:Software )?License,? (?:Version )?2\.0", name)
            and re.fullmatch(r"https?://(?:www\.)?apache\.org/licenses/LICENSE-2\.0(?:\.txt)?", url))


class GuicedLicenses(unittest.TestCase):
    def test_first_party(self):
        errors = []
        for repo in repositories():
            license_path = repo / ("COPYING" if repo == GUICE else "LICENSE")
            if not license_path.is_file() or digest(license_path) != APACHE:
                errors.append(f"{license_path}: missing or changed Apache 2.0 text")
            for name in files(repo):
                path = repo / name
                if not path.is_file():
                    continue
                if owned_source(repo, name):
                    if not apache_header(path.read_text(encoding="utf-8-sig")):
                        errors.append(f"{path}: missing or conflicting Apache header")
                elif path.name == "pom.xml" and not repo.is_relative_to(SERVICES):
                    if not apache_pom(path, name == "pom.xml" or repo == ROOT and name.startswith("GuicedEE/")):
                        errors.append(f"{path}: check project license and parent")
        if errors:
            self.fail("\n".join(errors))

    def test_bundled_notices(self):
        self.assertEqual(digest(EXAMPLE_LICENSE), APACHE)
        xml = FRAGMENT.read_text(encoding="utf8")
        self.assertIn(f"<!-- {SPDX} -->", xml)
        self.assertNotIn("GNU General", xml)
        ET.parse(FRAGMENT)

    def test_service_notices(self):
        inventory = Path(__file__).with_name("guiced_service_notices.json")
        upstream = json.loads(inventory.read_text(encoding="utf8"))
        for name, expected in upstream["notices"].items():
            with self.subTest(notice=name):
                self.assertEqual(digest(SERVICES / name), expected)
        for name, expected in upstream["licenses"].items():
            with self.subTest(pom=name):
                licenses = ET.parse(SERVICES / name).findall("{*}licenses/{*}license")
                actual = [(item.findtext("{*}name"), item.findtext("{*}url")) for item in licenses]
                self.assertCountEqual(actual, expected.items())

    def test_conflicting_headers(self):
        for line in ("// SPDX-License-Identifier: MIT", "/* GNU General Public License */", "// GPL-3.0"):
            self.assertFalse(apache_header(f"// {SPDX}\n{line}\npackage sample;"))
        self.assertFalse(apache_header(f'package sample;\n// {SPDX}'))


if __name__ == "__main__":
    unittest.main()
