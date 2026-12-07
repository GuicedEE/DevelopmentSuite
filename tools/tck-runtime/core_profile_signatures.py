"""Run the Core Profile 10 component signatures against the resolved product JARs."""

import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import xml.etree.ElementTree as ET
from urllib.request import urlopen
from zipfile import ZipFile


ECLIPSE = "https://download.eclipse.org/jakartaee/"
CENTRAL = "https://repo.maven.apache.org/maven2/"
DISTRIBUTIONS = {
    "cdi": ("cdi/4.0/cdi-tck-4.0.13-dist.zip",
            "566c547e1a9c66792eefcc6feafea87ab0c0f2e3f71385bf96865359a685df00"),
    "jsonp": ("jsonp/2.1/jakarta-jsonp-tck-2.1.1.zip",
              "949f203de84deffa8c7892b555918e42f1dd220ccb7b6800741ea58af62737c1"),
    "jsonb": ("jsonb/3.0/jsonb-tck-3.0.4.zip",
              "d6a75fb52c75c4fd5c4a71f312098dee63847528e8d3ac84b9a728dbcfba6163"),
    "rest": ("restful-ws/3.1/jakarta-restful-ws-tck-3.1.5.zip",
             "93bf5bd22a217fd1950026feaeec6a234c7a67137657d64a13bb56b105b0fb2e"),
}
CONSOLE = ("org/junit/platform/junit-platform-console-standalone/1.12.2/junit-platform-console-standalone-1.12.2.jar",
           "329bd10288875a74d04c9ca6b7c9889c265ddf87b21a9ea42a7f7392f391472a")
ANNOTATIONS_3 = ("jakarta/annotation/jakarta.annotation-api/3.0.0/jakarta.annotation-api-3.0.0.jar",
                 "b01f55552284cfb149411e64eabca75e942d26d2e1786b32914250e4330afaa2")
CDI_INPUTS = ("jakarta.annotation-api", "jakarta.el-api", "jakarta.interceptor-api", "jakarta.inject-api",
              "jakarta.enterprise.lang-model", "jakarta.enterprise.cdi-api")
CDI_PACKAGES = ("jakarta.decorator", "jakarta.enterprise", "jakarta.interceptor")
CDI_CONTROL = "jakarta.enterprise.inject.spi.BeanContainer"
JUNIT_CASES = {
    "jsonp": ("jsonp-tck/artifacts/jakarta.json-tck-tests-2.1.1.jar",
              "ee.jakarta.tck.jsonp.signaturetest.jsonp.JSONPSigTest", "jakarta.json.sig_2.1.0",
              ("jakarta.json-api",), 3),
    "jsonb": ("jsonb-tck/artifacts/jakarta.json.bind-tck-3.0.4.jar",
              "ee.jakarta.tck.json.bind.signaturetest.jsonb.JSONBSigTest", "jakarta.json.bind.sig_3.0.0",
              ("jakarta.json.bind-api",), 6),
    "rest": ("jakarta-restful-ws-tck-3.1.5.jar", "ee.jakarta.tck.ws.rs.signaturetest.jaxrs.JAXRSSigTestIT",
             "jakarta.ws.rs.sig_3.1.0", ("jakarta.ws.rs-api", "jakarta.xml.bind-api"), 6),
}


def describe(path):
    with path.open("rb") as stream:
        return {"path": str(path), "sha256": hashlib.file_digest(stream, "sha256").hexdigest()}


def fetch(directory, base, coordinate):
    name, sha256 = coordinate
    path = directory / Path(name).name
    with urlopen(base + name, timeout=60) as response, path.open("wb") as output:
        shutil.copyfileobj(response, output)
    if describe(path)["sha256"] != sha256:
        raise RuntimeError(f"Checksum mismatch for {base}{name}")
    return path


def extract(archive, entry, directory):
    path = directory / Path(entry).name
    with ZipFile(archive) as source:
        path.write_bytes(source.read(entry))
    return path


def check_report(report, failures=0):
    suite = ET.parse(report).getroot()
    totals = tuple(int(suite.get(key, "0")) for key in ("tests", "failures", "errors", "skipped"))
    if totals != (1, failures, 0, 0):
        raise RuntimeError(f"Unexpected signature results {totals} in {report}")
    return suite


def copy_cdi_classes(jars, output):
    for jar in jars:
        with ZipFile(jar) as source:
            for entry in source.namelist():
                if entry.startswith("jakarta/") and entry.endswith(".class"):
                    path = output / entry
                    if not path.resolve().is_relative_to(output) or path.exists():
                        raise RuntimeError(f"Unexpected CDI signature input {entry} in {jar}")
                    path.parent.mkdir(parents=True, exist_ok=True)
                    path.write_bytes(source.read(entry))


def cdi_signature_packages(reference):
    classes = set()
    prefixes = tuple(package + "." for package in CDI_PACKAGES)
    for line in reference.read_text(encoding="utf-8").splitlines():
        if line.startswith("CLSS "):
            name = line.partition("<")[0].split()[-1]
            if name.startswith(prefixes):
                classes.add(name)
    if any(not any(name.startswith(prefix) for name in classes) for prefix in prefixes):
        raise RuntimeError(f"Incomplete CDI and Interceptors signature map: {reference}")
    return sorted({name.rsplit(".", 1)[0] for name in classes}), len(classes)


def verify_signatures(jars, repository, core_archive, profile, maven, run, evidence, env):
    workspace = evidence.parent / "signature-inputs"
    workspace.mkdir()
    reports = evidence / "core-profile-10-signatures"
    reports.mkdir()
    apis = {jar.parents[1].name: jar for jar in jars}
    distributions = {name: fetch(workspace, ECLIPSE, spec) for name, spec in DISTRIBUTIONS.items()}
    console = fetch(workspace, CENTRAL, CONSOLE)
    negative_api = fetch(workspace, CENTRAL, ANNOTATIONS_3)
    annotations_reference = extract(
        core_archive, "core-profile-tck-10.0.1/artifacts/common-annotations-10.0.1-sigtest-jdk11.sig", workspace)
    cdi_reference = extract(distributions["cdi"],
                            "cdi-tck-4.0.13/artifacts/cdi-tck-core-impl-4.0.13-sigtest-jdk11.sig", workspace)
    cdi_jars = [apis[name] for name in CDI_INPUTS]
    cdi_classes = workspace / "cdi-classes"
    copy_cdi_classes(cdi_jars, cdi_classes)
    cdi_packages, cdi_class_count = cdi_signature_packages(cdi_reference)
    cdi_scope = ",".join(cdi_packages)
    cdi_control_classes = workspace / "cdi-control-classes"
    shutil.copytree(cdi_classes, cdi_control_classes)
    (cdi_control_classes / (CDI_CONTROL.replace(".", "/") + ".class")).unlink()
    inputs = {"coreDistribution": describe(core_archive),
              "componentDistributions": {name: describe(file) for name, file in distributions.items()},
              "junitConsole": describe(console), "checks": {}}

    for name, tool, tested, classes, reference, scope, removed_type in (
        ("annotations", "1.6", [apis["jakarta.annotation-api"]], apis["jakarta.annotation-api"],
         annotations_reference, "jakarta.annotation", None),
        ("cdi-interceptors", "1.5", cdi_jars, cdi_classes, cdi_reference,
         cdi_scope, None),
        ("cdi-subpackage-control", "1.5", cdi_jars, cdi_control_classes, cdi_reference,
         cdi_scope, CDI_CONTROL),
        ("annotations-3.0-control", "1.6", [negative_api], negative_api,
         annotations_reference, "jakarta.annotation", "jakarta.annotation.ManagedBean"),
    ):
        failures = int(removed_type is not None)
        report = reports / f"TEST-{name}.xml"
        maven(f"core-profile-10-{name}-signature", "-f", str(profile / "signature-pom.xml"),
              f"-Dmaven.reactor.outputRepository={workspace / 'reactor'}",
              f"org.netbeans.tools:sigtest-maven-plugin:{tool}:check", f"-Dcore.signature.classes={classes}",
              f"-Dcore.signature.reference={reference}", f"-Dcore.signature.packages={scope}",
              f"-Dcore.signature.report={report}", expected_exit=failures)
        result = check_report(report, failures)
        if removed_type:
            details = result.findtext("system-err") or ""
            if f"Class {removed_type}" not in details or "API type removed" not in details:
                raise RuntimeError(f"{name} did not detect the removed API type {removed_type}")
        tool_jar = repository / f"org/netbeans/tools/sigtest-maven-plugin/{tool}/sigtest-maven-plugin-{tool}.jar"
        check = {"reference": describe(reference), "sigtest": describe(tool_jar),
                 "testedJars": [describe(jar) for jar in tested], "packages": scope.split(",")}
        if reference == cdi_reference:
            check["referenceClasses"] = cdi_class_count
        if removed_type:
            check["expectedRemovedType"] = removed_type
        inputs["checks"][name] = check

    run(reports, "java-properties", ["java", "-XshowSettings:properties", "-version"], env=env)
    java_home = Path(next(line.split("=", 1)[1].strip()
                         for line in (reports / "java-properties.log").read_text(encoding="utf-8").splitlines()
                         if line.strip().startswith("java.home =")))
    jdk_image = java_home / "lib/modules"
    java_classes = workspace / "jdk-image"
    jimage = java_home / "bin" / ("jimage.exe" if os.name == "nt" else "jimage")
    run(reports, "jdk-image", [str(jimage), "extract", f"--dir={java_classes}", str(jdk_image)], env=env)
    inputs["jdkImage"] = describe(jdk_image)
    jdk_dirs = [java_classes / name for name in ("java.base", "java.rmi", "java.sql", "java.naming")]
    module_path = os.pathsep.join(jar.as_posix() for jar in jars)
    sigtest = repository / "org/netbeans/tools/sigtest-maven-plugin/1.6/sigtest-maven-plugin-1.6.jar"
    jsonp_common = extract(distributions["jsonp"], "jsonp-tck/artifacts/jakarta.json-tck-common-2.1.1.jar", workspace)
    package_totals = {}
    for name, (entry, test_class, signature_name, api_names, expected_packages) in JUNIT_CASES.items():
        tck_jar = extract(distributions[name], entry, workspace)
        case_reports = reports / name
        case_reports.mkdir()
        temporary = workspace / f"{name}-tmp"
        temporary.mkdir()
        tested = [apis[api] for api in api_names]
        tools = [console, sigtest, tck_jar]
        if name == "jsonp":
            tools.append(jsonp_common)

        # The full product path stays loaded for reflection. The explicit signature classpath
        # follows the upstream sample runner, so JSON-P's recursive scan cannot see JSON-B classes.
        args = ["--module-path", module_path, "--add-modules", "ALL-MODULE-PATH",
                "-Dsignature.sigTestClasspath=" + os.pathsep.join(p.as_posix() for p in [*tested, *jdk_dirs]),
                f"-Djimage.dir={java_classes.as_posix()}", f"-Djava.io.tmpdir={temporary.as_posix()}",
                "-cp", os.pathsep.join(p.as_posix() for p in tools), "org.junit.platform.console.ConsoleLauncher",
                "execute", "--disable-ansi-colors", "--fail-if-no-tests", "--select-class", test_class,
                "--reports-dir", case_reports.as_posix()]
        arg_file = workspace / f"{name}.args"
        arg_file.write_text("\n".join(json.dumps(arg, ensure_ascii=False) for arg in args) + "\n", encoding="utf-8")
        run(case_reports, "signature", ["java", "@" + str(arg_file)], env=env, timeout=90)
        check_report(case_reports / "TEST-junit-jupiter.xml")
        log = (case_reports / "signature.log").read_text(encoding="utf-8")
        passed = set(re.findall(r"Package '([^']+)' - PASSED \((STATIC|REFLECTION) MODE\)", log))
        if len(passed) != 2 * expected_packages:
            raise RuntimeError(f"Unexpected {name} signature package coverage: {sorted(passed)}")
        package_totals[name] = len(passed)
        with ZipFile(tck_jar) as source:
            signature_entry, = (entry for entry in source.namelist() if entry.endswith("/" + signature_name))
            directory = signature_entry.rsplit("/", 1)[0] + "/"
            references = [{"entry": name, "sha256": hashlib.sha256(source.read(name)).hexdigest()}
                          for name in (signature_entry, directory + "sig-test.map", directory + "sig-test-pkg-list.txt")]
        inputs["checks"][name] = {"referenceEntries": references, "runnerJars": [describe(file) for file in tools],
                                  "testedJars": [describe(jar) for jar in tested],
                                  "passedPackageModes": sorted(passed)}
    (reports / "inputs.json").write_text(json.dumps(inputs, indent=2) + "\n", encoding="utf-8")
    return {"passed": 5, "componentPackageModeChecks": package_totals,
            "cdiSignaturePackages": len(cdi_packages), "cdiSignatureClasses": cdi_class_count,
            "cdiSubpackageNegativeControl": f"{CDI_CONTROL} removal detected",
            "annotations30NegativeControl": "ManagedBean removal detected"}
