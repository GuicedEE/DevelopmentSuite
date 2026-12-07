"""Run one explicitly approved DevelopmentSuite item from JWebMP Test Quality."""

from functools import cache
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import time

from github_projects import in_scope, pickup


PROJECT = 11
PROFILE = Path(__file__).resolve().parent
REPO = pickup.REPOSITORY
SHA = re.compile(r"[0-9a-f]{40}")
SOURCE_SCOPE = re.compile(r"(?m)^Use `([^\r\n`]+)` at `([0-9a-f]{40})`\.")
MARKDOWN = "JWebMP/Markdown"
PLUGIN_PATH = "JWebMP/plugins/"
PLUGIN_REMOTE = re.compile(r"https://github\.com/([a-z0-9-]+/[a-z0-9_.-]+?)(?:\.git)?", re.IGNORECASE)
MEMBERSHIP = """
query($id: ID!) {
  node(id: $id) {
    ... on ProjectV2Item {
      content {
        ... on Issue {
          projectItems(first: 50) { nodes { id } pageInfo { hasNextPage } }
        }
      }
    }
  }
}
"""


def approved_items(project, actions, only_item=None):
    items, claimed_repos = [], set()
    for item in pickup.all_items(project, projects=(PROJECT,)):
        if not in_scope(item, PROJECT):
            continue
        issue = item["content"]
        labels = pickup.labels(issue)
        if issue["state"] == "OPEN" and pickup.CLAIM_LABEL in labels and "kind: implementation" in labels:
            source = scoped_source(project, item["id"])
            if source is not None:
                claimed_repos.add(source[0])
            continue
        if (
            (only_item is not None and item["id"] != only_item)
            or item["fieldValueByName"]["name"] != "Ready"
            or not {"kind: implementation", pickup.READY_LABEL} <= labels
            or not pickup.matches(item, projects=(PROJECT,)) or not exclusive_membership(project, item["id"])
        ):
            continue
        source = scoped_source(project, item["id"])
        if source is None:
            continue
        if not current_source(*source):
            print(f"DevelopmentSuite #{item['content']['number']} needs a refreshed source pin.")
            continue
        items.append({**item, "symphony_source": source})
    if not items:
        return []
    active = pickup.active_runs(actions)
    first_by_repository = []
    for repository in sorted({item["symphony_source"][0] for item in items} - claimed_repos):
        candidates = [item for item in items if item["symphony_source"][0] == repository]
        first_by_repository.extend(pickup.ready_items(candidates, active, projects=(PROJECT,))[:1])
    return pickup.ready_items(first_by_repository, active, projects=(PROJECT,))


def batch_matrix(items, markdown_maintenance):
    lanes = [
        {"item": item["id"], "issue": str(item["content"]["number"]),
         "repository": item["symphony_source"][0], "revision": item["symphony_source"][1]}
        for item in items
    ]
    if markdown_maintenance and not any(lane["repository"] == MARKDOWN for lane in lanes):
        lanes.append({"item": "", "issue": "", "repository": MARKDOWN, "revision": ""})
    return {"include": lanes}


def exclusive_membership(project, item_id):
    node = project.graphql(MEMBERSHIP, id=item_id)["node"]
    if not node or not node.get("content"):
        return False
    membership = node["content"]["projectItems"]
    return not membership["pageInfo"]["hasNextPage"] and membership["nodes"] == [{"id": item_id}]


def scoped_source(project, item_id):
    node = project.graphql(pickup.GET, id=item_id)["node"]
    if not in_scope(node, PROJECT) or node["id"] != item_id:
        return None
    body = (node.get("issue") or {}).get("body") or ""
    _, heading, scope = ("\n" + body).partition("\n## Implementation scope\n")
    scope, acceptance, checks = scope.partition("\n## Acceptance criteria\n")
    pins = SOURCE_SCOPE.findall(scope)
    if heading and acceptance and checks.strip() and len(pins) == 1:
        name, revision = pins[0]
        repository = source_repositories().get(name.casefold())
        if repository:
            return repository, revision
    return None


def git(source, *args):
    env = {key: os.environ[key] for key in ("PATH", "SystemRoot") if key in os.environ}
    env["GIT_TERMINAL_PROMPT"] = "0"
    return subprocess.check_output(
        ["git", "-c", "core.hooksPath=/dev/null", "-c", "core.fsmonitor=false", "-C", str(source), *args],
        env=env, timeout=30,
    )


@cache
def source_repositories():
    entries = {}
    definitions = git(PROFILE, "config", "--blob=HEAD:.gitmodules", "--null", "--get-regexp",
                      r"^submodule\..*\.(path|url)$")
    for entry in definitions.decode().rstrip("\0").split("\0"):
        key, value = entry.split("\n", 1)
        name, field = key.rsplit(".", 1)
        entries.setdefault(name, {})[field] = value

    tree = git(PROFILE, "ls-tree", "-r", "--full-tree", "-z", "HEAD", "--", PLUGIN_PATH)
    gitlinks = {entry.split("\t", 1)[1] for entry in tree.decode().split("\0")
                if entry.startswith("160000 commit ")}
    repositories = {REPO.casefold(): REPO}
    for module in entries.values():
        if module.get("path") in gitlinks:
            remote = PLUGIN_REMOTE.fullmatch(module.get("url", ""))
            if remote:
                repository = remote[1]
                repositories[repository.casefold()] = repository
    return repositories


def current_source(repository, revision):
    try:
        refs = git(PROFILE, "ls-remote", "--exit-code", f"https://github.com/{repository}.git", "HEAD")
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired):
        return False
    return f"{revision}\tHEAD" in refs.decode().splitlines()


def verify_turn(trace, workspace):
    messages = [json.loads(line) for line in trace.read_text(encoding="utf-8").splitlines()]
    threads = [msg["result"] for msg in messages if isinstance(msg.get("result"), dict) and "thread" in msg["result"]]
    turns = [msg["params"] for msg in messages if msg.get("method") == "turn/completed"]
    if len(threads) != 1 or len(turns) != 1:
        raise RuntimeError("Expected one App Server session and one completed turn.")
    session, turn = threads[0], turns[0]
    if turn["turn"]["status"] != "completed":
        errors = [msg["params"].get("error", {}) for msg in messages if msg.get("method") == "error"]
        errors.append(turn["turn"].get("error") or {})
        details = json.dumps(errors).casefold()
        categories = []
        for diagnostic, pattern in (
            ("authentication rejected", r"\b401\b|invalid_api_key|missing bearer|not logged in"),
            ("access denied", r"\b403\b|permission_denied|insufficient permissions"),
            ("model unavailable", r"model_not_found|does not exist|\b404\b|not supported"),
            ("rate or quota limit", r"\b429\b|rate.limit|quota"),
            ("tool sandbox failure", r"bubblewrap|\bbwrap\b|sandbox|command execution"),
            ("upstream connection failure", r"\b50[0234]\b|stream disconnected|connection failed|timed out"),
        ):
            if re.search(pattern, details):
                categories.append(diagnostic)
        reason = ", ".join(categories) if categories else "no recognized failure category"
        raise RuntimeError(f"The Codex turn failed ({reason}).")
    if (
        session["model"] != "gpt-6.2-sol" or session["reasoningEffort"] != "medium"
        or Path(session["thread"]["cwd"]).resolve() != workspace
        or turn["threadId"] != session["thread"]["id"]
    ):
        raise RuntimeError("The turn did not complete with the approved model and workspace.")


def generate(evidence, binary, item_id, number, repository, revision):
    evidence.mkdir()
    work = evidence.parent / "workspaces"
    completed = evidence.parent / "completed"
    trace = evidence.parent / "app-server.jsonl"
    workspace = work / f"DevelopmentSuite-{number}"
    env = {
        **os.environ,
        "SYMPHONY_PROJECTS_BRIDGE": str(PROFILE / "github_projects.py"),
        "SYMPHONY_PILOT_ITEM": item_id,
        "SYMPHONY_CYCLE_OWNED_ITEM": item_id,
        "SYMPHONY_PILOT_WORKSPACES": str(work),
        "SYMPHONY_PILOT_COMPLETED": str(completed),
        "SYMPHONY_PILOT_CLAIM": str(evidence.parent / "claim"),
        "SYMPHONY_PILOT_TRANSCRIPT": str(trace),
        "SYMPHONY_APM_BOOTSTRAP": str(PROFILE / "prepare-workspace.sh"),
        "SYMPHONY_APM_APP_SERVER": str(PROFILE / "apm-app-server.py"),
        "SYMPHONY_PILOT_SOURCE_URL": f"https://github.com/{repository}.git",
        "SYMPHONY_PILOT_SOURCE_REVISION": revision,
    }
    with subprocess.Popen([
        str(binary), "--i-understand-that-this-will-be-running-without-the-usual-guardrails",
        "--logs-root", str(evidence.parent / "logs"), str(PROFILE / "WORKFLOW.implementation.md"),
    ], env=env, cwd=evidence.parent) as process:
        try:
            deadline = time.monotonic() + 480
            while not completed.is_file():
                if process.poll() is not None or time.monotonic() >= deadline:
                    raise RuntimeError("Symphony exited or timed out before recording an attempt.")
                time.sleep(2)
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=12)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()

    verify_turn(trace, workspace.resolve())
    lock = (PROFILE / "apm.lock.yaml").read_bytes()
    if (workspace / "apm.lock.yaml").read_bytes() != lock:
        raise RuntimeError("The workspace APM lock changed after bootstrap.")
    source = workspace / "source"
    if git(source, "rev-parse", "HEAD").decode().strip() != revision:
        raise RuntimeError("The worker changed the source HEAD.")
    git(source, "add", "--intent-to-add", "--", ".")
    patch = git(source, "diff", "--no-ext-diff", "--no-textconv", "--binary", "HEAD")
    if not patch:
        raise RuntimeError("The approved work produced no candidate changes.")
    (evidence / "candidate.patch").write_bytes(patch)
    info = {
        "project": PROJECT, "item": item_id, "issue": number,
        "source_repository": repository, "source_revision": revision,
        "model": "gpt-6.2-sol", "reasoning_effort": "medium",
        "apm_lock_sha256": hashlib.sha256(lock).hexdigest(),
        "patch_sha256": hashlib.sha256(patch).hexdigest(), "qualification": "awaiting independent verification",
    }
    (evidence / "candidate.json").write_text(json.dumps(info, indent=2) + "\n", encoding="utf-8")


def main():
    operation = sys.argv[1]
    project = pickup.GitHub(os.environ["SYMPHONY_PROJECT_TOKEN"])
    actions = pickup.GitHub(os.environ["SYMPHONY_ACTIONS_TOKEN"])
    if operation == "select-batch":
        items = approved_items(project, actions) if os.environ["SYMPHONY_PICKUP_READY"] == "true" else []
        matrix = batch_matrix(items, os.environ["SYMPHONY_MARKDOWN_MAINTENANCE"] == "true")
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            print(f"matrix={json.dumps(matrix)}\ncount={len(matrix['include'])}", file=output)
        print(f"Selected {len(items)} project #11 work items.")
        for lane in matrix["include"]:
            if lane["issue"]:
                print(f"DevelopmentSuite #{lane['issue']} → {lane['repository']}.")
        return
    if operation == "select":
        for item in approved_items(project, actions):
            repository, revision = item["symphony_source"]
            with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
                print(f"item={item['id']}\nissue={item['content']['number']}\n"
                      f"repository={repository}\nrevision={revision}", file=output)
            print(f"Selected project #11 item for DevelopmentSuite #{item['content']['number']}.")
            return
        print("No explicitly approved DevelopmentSuite work is eligible on project #11.")
        return

    item_id = os.environ["SYMPHONY_ITEM"]
    number = int(os.environ["SYMPHONY_ISSUE"])
    repository = source_repositories().get(os.environ["SYMPHONY_SOURCE_REPO"].casefold())
    revision = os.environ["SYMPHONY_SOURCE_REVISION"]
    if (
        operation not in {"claim", "run"} or not pickup.ITEM_PATTERN.fullmatch(item_id)
        or not repository or not SHA.fullmatch(revision)
    ):
        raise RuntimeError("Invalid Symphony cycle inputs.")
    if operation == "claim":
        branch = actions.request(f"/repos/{REPO}/git/ref/heads/{pickup.BASE}")
        if branch["object"]["sha"] != os.environ["GITHUB_SHA"]:
            raise RuntimeError("The tested default branch changed during runtime setup.")
        item = next(iter(approved_items(project, actions, only_item=item_id)), None)
        if not item or item["content"]["number"] != number or item["symphony_source"] != (repository, revision):
            raise RuntimeError("The selected item is no longer exclusively approved on project #11.")
        pickup.add_label(pickup.GitHub(os.environ["SYMPHONY_CLAIM_TOKEN"]), number, pickup.CLAIM_LABEL, "8250df",
                         "Agent pickup started. Remove to requeue intentionally.")
    else:
        generate(Path(os.environ["RUNNER_TEMP"]) / "symphony-cycle" / "evidence",
                 Path(os.environ["SYMPHONY_BINARY"]), item_id, number, repository, revision)


if __name__ == "__main__":
    main()
