#!/usr/bin/env python3
"""Deploy the DevelopmentSuite without exposing the private upload gateway."""
import argparse
import base64
import http.client
import json
import os
from pathlib import Path
import shlex
import shutil
import socket
import subprocess
import tempfile
import time
import urllib.request
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent
GATEWAY = "164.90.236.114"
HOST = f"root@{GATEWAY}"
SSH = ["ssh", "-o", "BatchMode=yes", "-o", "StrictHostKeyChecking=yes",
       "-o", "ConnectTimeout=12"]
SSH_DIR = Path.home() / ".ssh"
LOCAL_KEY = SSH_DIR / "guiced-maven-deploy"
LOCAL_HOSTS = SSH_DIR / "guiced-maven-known-hosts"
LOCAL_CREDENTIAL = SSH_DIR / "guiced-maven-publisher.credential.xml"
BOMS = ["Versioner", "StandaloneBOM", "TestLayoutBOM", "SwaggerBOM",
        "JBossBOM", "JakartaBOM", "HibernateBOM", "GoogleBOM", "FasterXMLBOM",
        "ApacheBOM", "ApacheCXFBOM", "SmallRyeBOM", "VertxBOM"]


def reactor(*profiles):
    # Maven 4 requires optional profile selectors after excluding the root
    # aggregator; explicitly select only its actual subprojects.
    root = ET.parse(ROOT / "pom.xml").getroot()
    namespace = {"m": root.tag.split("}")[0][1:]}
    by_profile = {
        p.findtext("m:id", namespaces=namespace):
        [x.text for x in p.findall("m:subprojects/m:subproject", namespace)]
        for p in root.findall("m:profiles/m:profile", namespace)
    }
    projects = [path for profile in profiles for path in by_profile[profile]]
    if not projects or any(not (ROOT / path / "pom.xml").is_file() for path in projects):
        raise SystemExit("Missing Maven subproject in selected reactor")
    return ["-P" + ",".join("?" + p for p in profiles), "-pl", ",".join(projects)]

def deployment_stages(destination):
    flatten = ["-f", "GuicedEE/services/Maven/flatten-maven-plugin/pom.xml"]
    if destination == "guicednet-guicedee":
        return [flatten, ["-Pguicedee-boms,services,guicedee"]]

    downstream = [
        ["-f", "JWebMP/bom/pom.xml"],
        ["-f", "JWebMP/parent/pom.xml"],
        reactor("jwebmp"),
        reactor("activity-master"),
    ]
    if destination == "github":
        return [reactor("entityassist"), *downstream]
    return [
        flatten,
        *[["-f", f"GuicedEE/bom/{name}/pom.xml"] for name in BOMS],
        ["-f", "GuicedEE/bom/pom.xml"],
        ["-f", "GuicedEE/parent/pom.xml"],
        reactor("guicedee", "services", "entityassist"),
        *downstream,
    ]


MAVEN_RESUME = ROOT / "target" / "resume.properties"


def remaining_projects():
    try:
        contents = MAVEN_RESUME.read_text(encoding="utf-8")
    except FileNotFoundError:
        return ()
    for line in contents.splitlines():
        if line.startswith("remainingProjects="):
            projects = line.partition("=")[2].replace(r"\:", ":")
            return tuple(project.strip() for project in projects.split(",") if project.strip())
    return ()


def stage_name(stage):
    return stage[1] if stage[0] == "-f" else stage[0]


def legacy_resume_stage(projects, stages):
    # Maven's root checkpoint predates the launcher's per-destination checkpoint.
    remaining = set(projects)
    for index, stage in enumerate(stages):
        if stage[0] == "-f":
            continue
        coordinates = set()
        for path in stage[-1].split(","):
            pom = ET.parse(ROOT / path / "pom.xml").getroot()
            group = pom.findtext("{*}groupId") or pom.findtext("{*}parent/{*}groupId")
            coordinates.add(f"{group}:{pom.findtext('{*}artifactId')}")
        if remaining <= coordinates:
            return index
    raise SystemExit("Maven's saved projects do not match a deployment stage.")


def read_checkpoint(checkpoint, stages, destination):
    projects = remaining_projects() if destination != "guicednet-guicedee" else ()
    if not checkpoint.exists():
        if destination == "guicednet" and projects:
            return legacy_resume_stage(projects, stages), projects
        raise SystemExit("No failed deployment to resume. Start with ./deploy.sh.")
    data = json.loads(checkpoint.read_text(encoding="utf-8"))
    if destination == "github":
        old_stage = data["stage"]
        if old_stage.startswith("GuicedEE/") or old_stage == "-P?guicedee,?services,?entityassist":
            return 0, ()
    for index, stage in enumerate(stages):
        if stage_name(stage) == data["stage"]:
            return index, projects if list(projects) == data["remainingProjects"] else ()
    raise SystemExit("The saved deployment stage is no longer configured.")


def save_checkpoint(checkpoint, stage, projects):
    checkpoint.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(mode="w", encoding="utf-8", dir=checkpoint.parent,
                                     delete=False) as temp:
        json.dump({"stage": stage_name(stage), "remainingProjects": projects}, temp)
    Path(temp.name).replace(checkpoint)


def scoped_settings(directory, env):
    for path in (LOCAL_KEY, LOCAL_HOSTS, LOCAL_CREDENTIAL):
        if not path.is_file():
            raise SystemExit(f"Missing local Guiced Maven publisher file: {path}")

    powershell = shutil.which("pwsh") or shutil.which("powershell")
    if not powershell:
        raise SystemExit("PowerShell is required to unlock the local Maven publisher credential.")
    command = (
        "$ErrorActionPreference = 'Stop'; "
        "$credential = Import-Clixml -LiteralPath "
        "(Join-Path $env:USERPROFILE '.ssh/guiced-maven-publisher.credential.xml'); "
        "if ($credential.UserName -ne 'guicedee-ci') { exit 1 }; "
        "[Console]::Write($credential.GetNetworkCredential().Password)"
    )
    result = subprocess.run(
        [powershell, "-NoProfile", "-NonInteractive", "-Command", command],
        capture_output=True, text=True,
    )
    if result.returncode or not result.stdout:
        raise SystemExit("Could not unlock the GuicedEE Maven publisher credential for this Windows user.")
    env["MAVEN_GUICEDNET_USER"] = "guicedee-ci"
    env["MAVEN_GUICEDNET_TOKEN"] = result.stdout

    user_settings = Path.home() / ".m2" / "settings.xml"
    tree = ET.parse(user_settings) if user_settings.is_file() else ET.ElementTree(ET.Element("settings"))
    root = tree.getroot()
    namespace = root.tag.removesuffix("settings")
    if namespace:
        ET.register_namespace("", namespace[1:-1])
    servers = root.find(f"{namespace}servers")
    if servers is None:
        servers = ET.SubElement(root, f"{namespace}servers")
    for server in list(servers):
        if server.findtext(f"{namespace}id") == "guicednet":
            servers.remove(server)
    server = ET.SubElement(servers, f"{namespace}server")
    ET.SubElement(server, f"{namespace}id").text = "guicednet"
    ET.SubElement(server, f"{namespace}username").text = "${env.MAVEN_GUICEDNET_USER}"
    ET.SubElement(server, f"{namespace}password").text = "${env.MAVEN_GUICEDNET_TOKEN}"
    settings = Path(directory) / "settings.xml"
    tree.write(settings, encoding="utf-8", xml_declaration=True)
    return settings


def verify_scoped_publisher(port, env):
    # The gateway authenticates before rejecting the size header. Send no artifact bytes.
    basic = base64.b64encode(
        f"{env['MAVEN_GUICEDNET_USER']}:{env['MAVEN_GUICEDNET_TOKEN']}".encode()
    ).decode("ascii")
    connection = http.client.HTTPConnection("127.0.0.1", port, timeout=12)
    try:
        connection.putrequest("PUT", "/snapshots/guiced/net/local-connectivity-check/"
                              "0.0.0-SNAPSHOT/local-connectivity-check-0.0.0-SNAPSHOT.jar")
        connection.putheader("Authorization", f"Basic {basic}")
        connection.putheader("Content-Length", str(100 * 1024 * 1024 + 1))
        connection.putheader("Connection", "close")
        connection.endheaders()
        status = connection.getresponse().status
    finally:
        connection.close()
    if status != 413:
        raise SystemExit(f"GuicedEE publisher authentication check returned HTTP {status}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dry-run", action="store_true", help="show commands without building or connecting")
    parser.add_argument("--github", action="store_true",
                        help="publish Entity Assist, JWebMP and Activity Master to their GitHub Packages repositories")
    parser.add_argument("--connection-test", action="store_true", help="check private publishing tunnel without publishing")
    parser.add_argument("-r", "--resume", action="store_true", help="resume the last failed deployment stage")
    parser.add_argument("-T", "--threads", metavar="COUNT",
                        help="set Maven reactor threads (default: 8; also accepts, for example, 1C)")
    parser.add_argument("maven_args", nargs=argparse.REMAINDER, help="additional Maven options after --")
    args = parser.parse_args()
    extra = args.maven_args
    if extra and extra[0] == "--":
        extra = extra[1:]
    threads = []
    if args.threads is not None:
        threads = ["-T", args.threads]
    elif not any(arg == "--threads" or arg.startswith(("-T", "--threads=")) for arg in extra):
        threads = ["-T", "8"]
    # Do not let caller options replace the chosen repositories, profiles or credentials.
    reserved = ("altdeploymentrepository", "altreleasedeploymentrepository",
                "altsnapshotdeploymentrepository", "maven.deploy.skip", "central.publishing.skip")
    if any(any(k in x.lower() for k in reserved) for x in extra):
        parser.error("deployment routing is controlled by this launcher")
    if args.github and args.connection_test:
        parser.error("--connection-test is for guiced.net only")
    if args.resume and args.connection_test:
        parser.error("--resume requires a deployment")
    local_publisher = not args.github and os.name == "nt" and any(
        path.exists() for path in (LOCAL_KEY, LOCAL_HOSTS, LOCAL_CREDENTIAL)
    )
    destination = "github" if args.github else "guicednet"
    if local_publisher:
        destination = "guicednet-guicedee"
    checkpoint = ROOT / "target" / f"deploy-{destination}-resume.json"
    stages = [] if args.connection_test else deployment_stages(destination)
    start, resume_projects = read_checkpoint(checkpoint, stages, destination) if args.resume else (0, ())
    mvn = shutil.which("mvn") or ("mvn.cmd" if os.name == "nt" else "mvn")
    env = os.environ.copy()
    tunnel = None
    settings_directory = None
    settings_args = []
    try:
        base = "http://127.0.0.1:<tunnel-port>"
        if local_publisher and args.dry_run:
            settings_args = ["-s", "<temporary Guiced Maven settings>"]
        if not args.github and not args.dry_run:
            ssh, host = SSH, HOST
            if local_publisher:
                settings_directory = tempfile.TemporaryDirectory(prefix="guiced-maven-settings-")
                settings_args = ["-s", str(scoped_settings(settings_directory.name, env))]
                ssh = SSH + ["-o", "IdentitiesOnly=yes", "-i", str(LOCAL_KEY),
                             "-o", f'UserKnownHostsFile="{LOCAL_HOSTS.as_posix()}"']
                host = f"guicednet-ci@{GATEWAY}"
            else:
                settings = Path.home() / ".m2" / "settings.xml"
                if not settings.is_file() or not any(
                    e.text == "guicednet" for e in ET.parse(settings).getroot().iter()
                    if e.tag.split("}")[-1] == "id"
                ):
                    raise SystemExit("Missing guicednet server in ~/.m2/settings.xml; configure the dedicated publisher first.")
                if not env.get("MAVEN_GUICEDNET_TOKEN"):
                    env["MAVEN_GUICEDNET_TOKEN"] = subprocess.check_output(
                        SSH + [HOST, "cat /mnt/volume_fra1_01/reposilite/publisher.secret"],
                        text=True).strip()
                if not env["MAVEN_GUICEDNET_TOKEN"]:
                    raise SystemExit("Missing publisher token")
            with socket.socket() as sock:
                sock.bind(("127.0.0.1", 0))
                port = sock.getsockname()[1]
            base = f"http://127.0.0.1:{port}"
            tunnel = subprocess.Popen(ssh + ["-o", "ExitOnForwardFailure=yes",
                "-N", "-T", "-L", f"127.0.0.1:{port}:127.0.0.1:8085", host])
            for _ in range(40):
                if tunnel.poll() is not None:
                    raise SystemExit("SSH tunnel exited")
                try:
                    with urllib.request.urlopen(base + "/health", timeout=1):
                        break
                except OSError:
                    time.sleep(0.25)
            else:
                raise SystemExit("Private publishing gateway did not become healthy")
            if local_publisher:
                verify_scoped_publisher(port, env)
        if args.connection_test:
            state = "planned" if args.dry_run else "healthy"
            if local_publisher and not args.dry_run:
                state = "healthy, GuicedEE publisher authenticated"
            print("Private guiced.net publishing gateway:", state)
            return
        routing = ["-Dcentral.publishing.skip=true"]
        if local_publisher:
            routing += ["-DdeployAtEnd=true", "-DretryFailedDeploymentCount=3",
                        "-Daether.transport.http.expectContinue.guicednet=false"]
        else:
            routing.append("-Dmaven.deploy.skip=false")
        if not args.github:
            routing += [f"-DaltDeploymentRepository=guicednet::{base}/releases",
                        f"-DaltReleaseDeploymentRepository=guicednet::{base}/releases",
                        f"-DaltSnapshotDeploymentRepository=guicednet::{base}/snapshots"]
            scope = "GuicedEE" if local_publisher else "DevelopmentSuite"
            print(f"Publishing {scope} to maven.guiced.net by artifact version", flush=True)
        else:
            print("Publishing Entity Assist, JWebMP and Activity Master to GitHub Packages", flush=True)
        build_options = ["-Dmaven.test.skip=true"] if local_publisher else [
            "-DskipTests", "-Daether.syncContext.named.factory=noop",
        ]
        for index, stage in enumerate(stages[start:], start):
            resuming_reactor = index == start and bool(resume_projects)
            # Maven 4 adds the remaining projects to its selection. Supplying the
            # original -pl as well would select the completed projects again.
            selectors = [stage[0], "-r"] if resuming_reactor else stage
            cmd = [mvn, "-B", "-ntp", *threads, "clean", "deploy", *selectors, *build_options,
                   "-Dmaven.consumer.pom=false",
                   "-U", *extra, *routing, *settings_args]
            if args.dry_run:
                print(shlex.join(cmd))
            else:
                before = MAVEN_RESUME.stat().st_mtime_ns if MAVEN_RESUME.exists() else None
                result = subprocess.run(cmd, cwd=ROOT, env=env)
                if result.returncode:
                    projects = ()
                    # A deferred deployment must retry its entire reactor to publish every artifact.
                    if not local_publisher and stage[0] != "-f" and MAVEN_RESUME.exists():
                        if resuming_reactor or MAVEN_RESUME.stat().st_mtime_ns != before:
                            projects = remaining_projects()
                    save_checkpoint(checkpoint, stage, projects)
                    flag = " --github" if args.github else ""
                    print(f"Deployment failed in {stage_name(stage)}. "
                          f"Resume with ./deploy.sh{flag} -r and repeat any Maven options.",
                          flush=True)
                    return result.returncode
        if not args.dry_run:
            checkpoint.unlink(missing_ok=True)
    finally:
        if tunnel is not None:
            tunnel.terminate()
            try:
                tunnel.wait(timeout=5)
            except subprocess.TimeoutExpired:
                tunnel.kill()
                tunnel.wait()
        if settings_directory is not None:
            settings_directory.cleanup()

if __name__ == "__main__":
    raise SystemExit(main())
