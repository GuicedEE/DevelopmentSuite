"""Build the pinned Guiced TCK runtime in a fresh Maven repository."""

import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

from core_profile_signatures import verify_signatures


ROOT = Path(__file__).resolve().parents[2]
OUTPUT = Path(__file__).resolve().parent / "target"
TCK = ROOT / "GuicedEE/microprofile-tck"
SETTINGS = ROOT / "tools/native-toolchain/central-settings.xml"
CORE_PROFILE = Path(__file__).resolve().parent / "core-profile-10"
WRAPPER = "mvnw.cmd" if os.name == "nt" else "mvnw"
NESTED_SOURCES = {"GuicedEE/services": ("Google/guice-core",),
                  "GuicedEE/representations": ("json", "xml")}
FLATTEN = "GuicedEE/services/Maven/flatten-maven-plugin"
JPMS_LANES = ("cdi-lite", "cdi-lang-model", "config", "health", "jakarta-inject")


def git(*args, cwd=ROOT):
    return subprocess.check_output(["git", *args], cwd=cwd, text=True).strip()


def source_paths():
    pom = ET.parse(ROOT / "pom.xml")
    modules = {module.text for profile in pom.findall(".//{*}profile")
               if profile.findtext("{*}id") in ("guicedee-boms", "tck-runtime")
               for module in profile.findall("{*}subprojects/{*}subproject")}
    gitlinks = git("ls-files", "--stage", "GuicedEE").splitlines()
    modules.update((FLATTEN, TCK.relative_to(ROOT).as_posix()))
    return sorted({path for line in gitlinks
                   for metadata, path in [line.split("\t", 1)]
                   if metadata.startswith("160000 ") and
                   any(module == path or module.startswith(path + "/") for module in modules)})


def checkout_sources():
    paths = source_paths()
    git("submodule", "update", "--init", "--depth", "1", "--jobs", "8", "--", *paths)
    sources = {ROOT / path: ROOT for path in paths}
    for parent, children in NESTED_SOURCES.items():
        owner = ROOT / parent
        git("submodule", "update", "--init", "--depth", "1", "--", *children, cwd=owner)
        sources.update({owner / child: owner for child in children})
    commits = {}
    for checkout, owner in sources.items():
        path = checkout.relative_to(ROOT).as_posix()
        # Use the superproject commit and nested gitlink, never the remote branch tips.
        relative = checkout.relative_to(owner).as_posix()
        expected = git("rev-parse", f"HEAD:{relative}", cwd=owner)
        actual = git("rev-parse", "HEAD", cwd=checkout)
        if actual != expected or git("status", "--porcelain", "--untracked-files=no", cwd=checkout):
            raise RuntimeError(f"Source checkout differs from pinned commit: {path}")
        commits[path] = {"commit": actual, "repository": git("remote", "get-url", "origin", cwd=checkout)}
    return commits


def run(evidence, name, command, *, cwd=ROOT, env=None, timeout=None, expected_exit=0):
    print(f"{name}: {subprocess.list2cmdline([str(arg) for arg in command])}", flush=True)
    log = evidence / f"{name}.log"
    with log.open("wb") as output:
        result = subprocess.run(command, cwd=cwd, env=env, stdout=output, stderr=subprocess.STDOUT, timeout=timeout)
    if result.returncode != expected_exit:
        print(log.read_text(encoding="utf-8", errors="replace")[-12000:], flush=True)
        raise RuntimeError(f"{name} exited with {result.returncode}, expected {expected_exit}")


def write_json(path, content):
    path.write_text(json.dumps(content, indent=2) + "\n", encoding="utf-8")


def checksum(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def record_artifacts(repository, evidence):
    artifacts = []
    for file in sorted(repository.rglob("*")):
        if file.suffix not in (".jar", ".pom") or not file.is_file():
            continue
        *group, artifact, version, filename = file.relative_to(repository).parts
        if version.endswith("-SNAPSHOT"):
            origins = (file.parent / "_remote.repositories").read_text(encoding="utf-8").splitlines()
            if f"{filename}>=" not in origins:
                raise RuntimeError(f"Snapshot was not installed from source: {file}")
        artifacts.append({"groupId": ".".join(group), "artifactId": artifact, "version": version,
                          "file": filename, "sha256": checksum(file)})
    write_json(evidence / "repository-artifacts.json", artifacts)


def record_reports(evidence, module, pattern):
    reports = sorted((TCK / module / "target/surefire-reports").glob(pattern))
    cases = 0
    for report in reports:
        suite = ET.parse(report).getroot()
        if any(int(suite.attrib[field]) for field in ("failures", "errors", "skipped")):
            raise RuntimeError(f"Report contains incomplete or failed tests: {report}")
        cases += int(suite.attrib["tests"])
        shutil.copyfile(report, evidence / report.name)
    if cases == 0:
        raise RuntimeError(f"No recorded Surefire test cases for {module}: {pattern}")
    return cases


def verify_core_profile(maven, repository, evidence, env):
    pom = CORE_PROFILE / "pom.xml"
    workspace = evidence.parent
    classpath = workspace / "core-profile-10-modulepath.txt"
    maven_options = ("-f", str(pom), f"-Dmaven.reactor.outputRepository={workspace / 'core-profile-reactor'}")
    maven("core-profile-10-resolution", *maven_options,
          "org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom",
          "org.apache.maven.plugins:maven-dependency-plugin:3.11.0:tree",
          "org.apache.maven.plugins:maven-dependency-plugin:3.11.0:build-classpath",
          f"-Doutput={evidence / 'core-profile-10-effective-pom.xml'}",
          f"-DoutputFile={evidence / 'core-profile-10-dependencies.json'}",
          f"-Dmdep.outputFile={classpath}", "-DoutputType=json", "-Dscope=runtime", "-Dmdep.includeScope=runtime")
    jars = [Path(item).resolve() for item in classpath.read_text(encoding="utf-8").strip().split(os.pathsep)]
    if not all(jar.is_relative_to(repository) and jar.is_file() for jar in jars):
        raise RuntimeError("Core Profile 10 module path must come from the replay repository")
    write_json(evidence / "core-profile-10-modulepath.json",
               [{"path": jar.relative_to(repository).as_posix(), "sha256": checksum(jar)} for jar in jars])
    module_path = os.pathsep.join(str(jar) for jar in jars)
    run(evidence, "core-profile-10-validate", ["java", "--validate-modules", "--module-path", module_path], env=env)

    # The application module is the only addition to the resolved product path.
    probe = workspace / "core-profile-probe"
    run(evidence, "core-profile-10-compile-probe",
        ["javac", "--module-path", module_path, "-d", str(probe),
         str(CORE_PROFILE / "src/module-info.java"), str(CORE_PROFILE / "src/probe/CoreProfile10.java")], env=env)
    run(evidence, "core-profile-10-launch",
        ["java", "-DHTTP_HOST=127.0.0.1", "-DHTTP_PORT=41462", "-DHTTPS_ENABLED=false",
         "-DTELEMETRY_USE_IN_MEMORY=true", "--module-path", module_path + os.pathsep + str(probe),
         "--add-modules", "ALL-MODULE-PATH", "--show-module-resolution",
         "-m", "guiced.core.profile.probe/probe.CoreProfile10"], cwd=workspace, env=env, timeout=90)

    signatures = verify_signatures(jars, repository, TCK / "target/core-profile/distribution.zip",
                                   CORE_PROFILE, maven, run, evidence, env)
    return len(jars), signatures


def main():
    OUTPUT.mkdir(exist_ok=True)
    workspace = Path(tempfile.mkdtemp(prefix="tck-runtime-", dir=OUTPUT))
    repository = workspace / "repository"
    evidence = workspace / "evidence"
    evidence.mkdir()
    repository.mkdir()
    print(f"Evidence directory: {evidence}", flush=True)
    commits = checkout_sources()
    write_json(evidence / "source-revisions.json", {"developmentSuite": git("rev-parse", "HEAD"),
                                                   "submodules": commits})

    env = os.environ.copy()
    for name in ("MAVEN_ARGS", "MAVEN_OPTS", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"):
        env.pop(name, None)
    options = ["-B", "-ntp", "-s", str(SETTINGS), "-is", str(SETTINGS),
               f"-Dmaven.repo.local={repository}"]
    timestamp = git("show", "-s", "--format=%ct", "HEAD")
    build = ["-Dmaven.test.skip=true", "-Dmaven.javadoc.skip=true", "-Dgpg.skip=true", "-Dspotless.skip=true",
             "-Dmaven.consumer.pom=false", f"-Dproject.build.outputTimestamp={timestamp}"]

    def maven(name, *args, cwd=ROOT, expected_exit=0):
        run(evidence, name, [str(cwd / WRAPPER), *options, *args], cwd=cwd, env=env, expected_exit=expected_exit)

    def tck_script(name, script, *args, maven_dir=TCK):
        # The existing TCK scripts use the wrapper, including from the Core extraction directory.
        settings = Path(os.path.relpath(SETTINGS, maven_dir)).as_posix()
        repo = Path(os.path.relpath(repository, maven_dir)).as_posix()
        maven_env = dict(env, MAVEN_ARGS=f"-s {settings} -is {settings} -Dmaven.repo.local={repo}")
        run(evidence, name, [sys.executable, script, *args], cwd=TCK, env=maven_env)

    run(evidence, "java", ["java", "-version"], env=env)
    maven("maven", "--version")
    maven("bootstrap", "-f", f"{FLATTEN}/pom.xml", "clean", "install", *build)
    maven("boms", "-Pguicedee-boms", "clean", "install", *build)
    maven("runtime", "-Ptck-runtime", "clean", "install", *build)
    maven("runtime-effective-pom", "-Ptck-runtime", "org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom",
          f"-Doutput={evidence / 'runtime-effective-pom.xml'}", *build)

    maven("tck-clean", "clean", cwd=TCK)
    tck_script("prepare-core", "scripts/prepare_core.py", maven_dir=TCK / "target/core-profile")
    core_profile_modules, core_signatures = verify_core_profile(maven, repository.resolve(), evidence, env)
    maven("harness", "-pl", "harness", "-am", "install", cwd=TCK)
    checks = {"harness": record_reports(evidence, "harness", "TEST-*.xml")}
    maven("tck-test-compile", "-fae", "test-compile", cwd=TCK)
    maven("tck-effective-pom", "org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom",
          f"-Doutput={evidence / 'tck-effective-pom.xml'}", cwd=TCK)
    maven("tck-dependency-trees", "dependency:tree", "-DoutputType=json",
          "-DoutputFile=target/tck-runtime-dependencies.json", cwd=TCK)
    reactor = ET.parse(TCK / "pom.xml")
    projects = [".", *(module.text for module in reactor.findall("{*}subprojects/{*}subproject"))]
    trees = {project: json.loads((TCK / project / "target/tck-runtime-dependencies.json").read_text(
        encoding="utf-8")) for project in projects}
    write_json(evidence / "tck-runtime-dependencies.json", trees)
    for lane in JPMS_LANES:
        tck_script(f"prepare-jpms-{lane}", "scripts/prepare_jpms.py", "--suite", lane)
        directory = TCK / "target" / f"jpms-{'cdi' if lane == 'cdi-lite' else lane}"
        module_path = (directory / "modulepath.txt").read_text(encoding="utf-8").strip()
        run(evidence, f"validate-jpms-{lane}", ["java", "--validate-modules", "--module-path", module_path], env=env)
        shutil.copyfile(directory / "manifest.json", evidence / f"jpms-{lane}.json")

    for lane, flags in (("inject", ()), ("config-with-cdi", ("--with-cdi",)),
                        ("health-with-cdi", ("--with-cdi",)), ("rest-smoke", ("--rest-smoke",)),
                        ("rest-smoke-with-cdi", ("--rest-smoke", "--with-cdi"))):
        suite = "jakarta-rest" if lane.startswith("rest-smoke") else lane.removesuffix("-with-cdi")
        tck_script(f"prepare-jpms-{lane}", "scripts/prepare_jpms.py", "--suite", suite, *flags)
        shutil.copyfile(TCK / f"target/jpms-{lane}/manifest.json", evidence / f"jpms-{lane}.json")
    try:
        tck_script("bridge-boundary", "scripts/check_bridge.py")
    finally:
        for log in (TCK / "target").glob("jpms-*/boot.log"):
            shutil.copyfile(log, evidence / f"{log.parent.name}-boot.log")
    for suite, fixture, port in (("config", "ArchiveIsolationIT", 41460),
                                 ("health", "CDIProducedProceduresTest", 41461)):
        lane = "health-with-cdi" if suite == "health" else suite
        jvm_args = (TCK / "target" / f"jpms-{lane}" / "jvm.args").as_posix()
        maven(f"fixture-{suite}", "-f", f"{suite}/pom.xml", "test", f"-Dtest={fixture}",
              f"-Dtck.withCdi={str(suite == 'health').lower()}", f"-Dtck.http.port={port}", f"-Dtck.jvm.args=@{jvm_args}", cwd=TCK)
        checks[suite] = record_reports(evidence, suite, f"TEST-*{fixture}.xml")

    record_artifacts(repository, evidence)
    summary = {"suitesTestCompiled": len(projects) - 2, "jpmsLanesValidated": list(JPMS_LANES),
               "focusedTestsPassed": checks, "coreProfile10RuntimeJars": core_profile_modules,
               "coreProfile10AnnotationsSignature": "passed", "coreProfile10Signatures": core_signatures}
    write_json(evidence / "summary.json", summary)
    print(json.dumps(summary), flush=True)


if __name__ == "__main__":
    main()
