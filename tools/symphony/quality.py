"""Independently qualify the scoped JWebMP Markdown candidate."""

import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

from cycle import PROJECT, REPO, SHA, SOURCE_SCOPE, pickup


MARKDOWN = "JWebMP/Markdown"
PILOT_BASE = "a72513934a3ad14d9bf5cd681637170fe86c59b2"
PILOT_HEAD = "7462134eb67491309e0080caa405cac6ed0f1c09"
PACKAGE = "com.jwebmp.plugins.markdown"
MAIN = "src/main/java/com/jwebmp/plugins/markdown/"
TEST = "src/test/java/com/jwebmp/plugins/markdown/MarkdownTest.java"
METHOD = r"[A-Za-z_][A-Za-z0-9_]*"
SUREFIRE = "target/surefire-reports"
ASSERTIONS = {"org.opentest4j.AssertionFailedError", "java.lang.AssertionError"}
SETTINGS = """<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0">
  <profiles><profile><id>public-guiced</id><repositories>
    <repository><id>guicednet-releases</id><url>https://maven.guiced.net/releases/</url>
      <snapshots><enabled>false</enabled></snapshots></repository>
    <repository><id>guicednet-snapshots</id><url>https://maven.guiced.net/snapshots/</url>
      <releases><enabled>false</enabled></releases></repository>
  </repositories></profile></profiles>
  <activeProfiles><activeProfile>public-guiced</activeProfile></activeProfiles>
</settings>
"""


def acceptance(body):
    _, _, scope = ("\n" + body).partition("\n## Implementation scope\n")
    scope, _, checks = scope.partition("\n## Acceptance criteria\n")
    checks = checks.split("\n## ", 1)[0]
    if "- Verification profile: `markdown-jvm-renderer`" not in checks.splitlines():
        raise ValueError("The card must explicitly approve the Markdown JVM renderer profile.")
    paths = {path for path in re.findall(r"`([^`]+)`", scope)
             if path == TEST or re.fullmatch(re.escape(MAIN) + METHOD + r"\.java", path)}
    methods = {}
    for label in ("Regression", "Boundary"):
        matches = re.findall(rf"(?m)^- {label} test: `({METHOD})`\s*$", checks)
        if len(matches) != 1:
            raise ValueError(f"List one {label.lower()} test method in MarkdownTest.")
        methods[label.lower()] = f"{PACKAGE}.MarkdownTest#{matches[0]}"
    if TEST not in paths or len(paths) < 2 or len(set(methods.values())) != 2:
        raise ValueError("Specify Markdown production and test paths, with two distinct acceptance tests.")
    return sorted(paths), methods


def run(cwd, env, args, *, check=True, capture=False):
    return subprocess.run(args, cwd=cwd, env=env, check=check, timeout=900,
                          text=True, capture_output=capture)


def git(cwd, env, *args, capture=False):
    return run(cwd, env, ["git", "-c", "core.hooksPath=/dev/null", *args], capture=capture).stdout


def report(source):
    cases = {}
    for file in sorted((source / SUREFIRE).glob("TEST-*.xml")):
        root = ET.parse(file).getroot()
        for case in root.findall("testcase"):
            key = f"{case.attrib['classname']}#{case.attrib['name']}"
            if key in cases:
                raise RuntimeError(f"Duplicate Surefire case {key}.")
            result = next((value for value in case if value.tag in {"failure", "error", "skipped"}), None)
            cases[key] = ("passed", None) if result is None else (result.tag, result.get("type"))
    if not cases:
        raise RuntimeError("No Surefire test cases were executed.")
    return cases


def counts(cases):
    return {"tests": len(cases), **{
        f"{state}s" if state != "skipped" else state: sum(case[0] == state for case in cases.values())
        for state in ("failure", "error", "skipped")
    }}


def verify_regression(baseline, red, green, methods, red_exit):
    if not red_exit or not baseline.keys() <= red.keys() <= green.keys():
        raise RuntimeError("Baseline tests disappeared or the tests-only run did not fail.")
    failed = {name for name, (status, kind) in red.items() if status == "failure" and kind in ASSERTIONS}
    if any(status != "passed" and name not in failed for name, (status, _) in red.items()):
        raise RuntimeError("The tests-only run contained a skip, exception, or non-assertion failure.")
    if methods["regression"] not in failed or failed & baseline.keys():
        raise RuntimeError("The approved new regression must fail by assertion on unchanged production.")
    if methods["boundary"] in baseline or methods["boundary"] not in red:
        raise RuntimeError("The candidate must run a new boundary test.")
    if any(status != "passed" for status, _ in green.values()):
        raise RuntimeError("The complete candidate suite must pass without errors or skips.")


def candidate_paths(source, env, patch, allowed):
    git(source, env, "apply", "--check", "--index", str(patch))
    summary = git(source, env, "apply", "--numstat", "-z", str(patch), capture=True)
    changes = {}
    for row in summary.rstrip("\0").split("\0"):
        additions, deletions, path = row.split("\t", 2)
        if path not in allowed or not (additions.isdecimal() and deletions.isdecimal()) or path in changes:
            raise RuntimeError("The patch includes a path outside the approved Java changes.")
        changes[path] = additions
    if TEST not in changes or len(changes) < 2:
        raise RuntimeError("The patch needs both a production change and a regression test.")
    summary = git(source, env, "apply", "--summary", str(patch), capture=True)
    if summary.strip():
        raise RuntimeError("Only edits to existing regular Java files are accepted by this profile.")


def verify(evidence, replay):
    evidence.mkdir(parents=True, exist_ok=True)
    if replay:
        revision, issue = PILOT_BASE, 312
        paths = [f"{MAIN}{name}.java" for name in ("CommandLineOptions", "KatexOptions", "Markdown", "MermaidOptions")]
        allowed = [*paths, TEST]
        methods = {
            "regression": f"{PACKAGE}.MarkdownTest#testDataReplacesSourceUrlBeforeRender",
            "boundary": f"{PACKAGE}.MarkdownTest#testClearingDataDoesNotRestoreReplacedStaticMarkdown",
        }
    else:
        intent = json.loads((evidence.parent / "quality-plan.json").read_text(encoding="utf-8"))
        revision, issue, allowed, methods = (intent[key] for key in ("source_revision", "issue", "paths", "methods"))
        patch = evidence.parent / "candidate" / "candidate.patch"
        if digest(patch) != intent["patch_sha256"]:
            raise RuntimeError("The candidate no longer matches its provenance.")

    with tempfile.TemporaryDirectory() as directory:
        root = Path(directory)
        source, home = root / "source", root / "home"
        source.mkdir()
        home.mkdir()
        env = {key: os.environ[key] for key in ("PATH", "JAVA_HOME", "SystemRoot", "TEMP", "TMP") if key in os.environ}
        env.update(HOME=str(home), GIT_CONFIG_NOSYSTEM="1", GIT_TERMINAL_PROMPT="0")
        git(source, env, "init", "--quiet")
        refs = [revision, PILOT_HEAD] if replay else [revision]
        git(source, env, "fetch", "--no-tags", "--depth=1", f"https://github.com/{MARKDOWN}.git", *refs)
        git(source, env, "checkout", "--quiet", "--detach", revision)
        if replay:
            patch = root / "pilot.patch"
            patch.write_text(git(source, env, "diff", "--binary", revision, PILOT_HEAD, capture=True),
                             encoding="utf-8")
        candidate_paths(source, env, patch, allowed)
        settings = root / "settings.xml"
        settings.write_text(SETTINGS, encoding="utf-8")
        maven = shutil.which("mvn")
        if not maven:
            raise RuntimeError("Maven is required for the Markdown verification profile.")
        version = run(source, env, [maven, "--version"], capture=True).stdout
        if "Apache Maven 4.0.0-rc-7 " not in version or not re.search(r"Java version: 25\b", version):
            raise RuntimeError("The Markdown profile requires Maven 4.0.0-rc-7 and Java 25.")
        maven = [maven, "-B", "-ntp", "-s", str(settings), f"-Dmaven.repo.local={root / 'repository'}"]
        run(source, env, [*maven, "verify"])
        baseline = report(source)
        if any(status != "passed" for status, _ in baseline.values()):
            raise RuntimeError("The unchanged baseline must pass before testing the candidate.")
        git(source, env, "clean", "-fdx")
        git(source, env, "apply", "--index", f"--include={TEST}", str(patch))
        red_result = run(source, env, [*maven, "-o", "test"], check=False)
        red = report(source)
        git(source, env, "clean", "-fdx")
        git(source, env, "apply", "--index", f"--exclude={TEST}", str(patch))
        git(source, env, "diff", "--cached", "--check")
        run(source, env, [*maven, "-o", "verify"])
        green = report(source)
        verify_regression(baseline, red, green, methods, red_result.returncode)
        result = {
            "repository": MARKDOWN, "source_revision": revision, "issue": issue,
            "patch_sha256": digest(patch), "candidate_tree": git(source, env, "write-tree", capture=True).strip(),
            "toolchain": version.splitlines()[:4], "commands": ["mvn verify", "mvn -o test", "mvn -o verify"],
            "baseline": counts(baseline), "tests_only": counts(red), "candidate": counts(green),
            "acceptance_tests": methods, "replay": replay,
        }
    (evidence / "quality.json").write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(result, indent=2))


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def plan(root):
    candidate = json.loads((root / "candidate" / "candidate.json").read_text(encoding="utf-8"))
    issue = int(os.environ["SYMPHONY_ISSUE"])
    revision = os.environ["SYMPHONY_SOURCE_REVISION"]
    if (candidate["project"], candidate["source_repository"], candidate["source_revision"],
        candidate["item"], candidate["issue"]) != (PROJECT, MARKDOWN, revision, os.environ["SYMPHONY_ITEM"], issue):
        raise RuntimeError("Candidate provenance disagrees with the selected card.")
    if not SHA.fullmatch(revision):
        raise RuntimeError("Expected a pinned Markdown source revision.")
    client = pickup.GitHub(os.environ["GH_TOKEN"])
    card = client.request(f"/repos/{REPO}/issues/{issue}")
    labels = {label["name"] for label in card["labels"]}
    if card["state"] != "open" or card["user"]["id"] != pickup.ISSUE_AUTHOR_ID or not {
        pickup.READY_LABEL, pickup.CLAIM_LABEL, "kind: implementation",
    } <= labels:
        raise RuntimeError("The approved implementation claim is no longer active.")
    paths, methods = acceptance(card["body"])
    scope = card["body"].partition("## Implementation scope\n")[2].partition("## Acceptance criteria\n")[0]
    if SOURCE_SCOPE.findall(scope) != [(MARKDOWN, revision)]:
        raise RuntimeError("The approved source pin changed during the cycle.")
    intent = {**candidate, "paths": paths, "methods": methods}
    (root / "quality-plan.json").write_text(json.dumps(intent), encoding="utf-8")


def handoff(root):
    result = json.loads((root / "evidence" / "quality.json").read_text(encoding="utf-8"))
    number = int(os.environ["SYMPHONY_ISSUE"])
    revision = os.environ["SYMPHONY_SOURCE_REVISION"]
    if result["replay"] or (result["issue"], result["repository"], result["source_revision"]) != (
        number, MARKDOWN, revision,
    ):
        raise RuntimeError("The evidence belongs to a different issue or source pin.")
    run_id = os.environ["GITHUB_RUN_ID"]
    if not run_id.isdecimal() or not SHA.fullmatch(revision):
        raise RuntimeError("Invalid evidence origin.")
    client = pickup.GitHub(os.environ["GH_TOKEN"])
    path = f"/repos/{REPO}/issues/{number}"
    card = client.request(path)
    if (
        card["state"] != "open" or (card.get("user") or {}).get("id") != pickup.ISSUE_AUTHOR_ID
        or pickup.CLAIM_LABEL not in {label["name"] for label in card["labels"]}
    ):
        raise RuntimeError("The issue is no longer claimed.")
    key = f"<!-- symphony-markdown-quality:{run_id} -->"
    if any(key in comment["body"] for comment in client.request(f"{path}/comments?per_page=100")):
        return
    red, green = result["tests_only"], result["candidate"]
    message = (
        f"{key}\n"
        f"Independent Markdown verification passed for the scoped candidate based on `{revision}`. "
        f"The test-only run executed {red['tests']} tests with {red['failures']} assertion failures. "
        f"The full candidate executed {green['tests']} tests with zero failures, errors or skips.\n\n"
        f"[Actions evidence and candidate](https://github.com/{REPO}/actions/runs/{run_id})"
    )
    client.request(f"{path}/comments", {"body": message})


if __name__ == "__main__":
    operation = sys.argv[1]
    directory = Path(os.environ["RUNNER_TEMP"]) / "symphony-quality"
    if operation == "plan":
        plan(directory)
    elif operation == "handoff":
        handoff(directory)
    elif operation in {"verify", "replay"}:
        verify(directory / "evidence", operation == "replay")
    else:
        raise ValueError("Expected plan, verify, replay, or handoff.")
