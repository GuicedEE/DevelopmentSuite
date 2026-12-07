"""Publish verified Markdown candidates and close accepted tracking issues."""

import base64
import json
import os
from pathlib import Path
import re
import sys
import tempfile
from urllib.parse import urlencode
from urllib.request import Request, urlopen

from quality import MARKDOWN, REPO, SHA, digest, git, pickup


SOURCE = f"/repos/{MARKDOWN}"
TRACKER = f"/repos/{REPO}"
BASE = "master"
BOT_ID = 363508998
PUBLISH_WORKFLOW = "maven-publish.yml"
WORKFLOW_BLOB = "7a67605664bc3ff322d53030b4bafb05bb68aa15"
BRANCH = re.compile(r"symphony/developmentsuite-([1-9][0-9]*)-([0-9a-f]{12})")
MARKER = re.compile(r"<!-- symphony-markdown-pr:([0-9]+):([0-9]+):([0-9a-f]{40}):([0-9a-f]{40}) -->")
MERGE_COMMIT = """
query($id: ID!) {
  node(id: $id) {
    ... on PullRequest {
      merged
      headRefOid
      mergeCommit { oid tree { oid } }
    }
  }
}
"""


def check_target(source):
    repo = source.request(SOURCE)
    if repo["private"] or repo["archived"] or repo["default_branch"] != BASE:
        raise RuntimeError("The approved Markdown publication target changed.")
    workflow = source.request(f"{SOURCE}/contents/.github/workflows/{PUBLISH_WORKFLOW}?ref={BASE}")
    if workflow["sha"] != WORKFLOW_BLOB:
        raise RuntimeError("Review the Markdown push workflow before publishing to a candidate branch.")
    return source.request(f"{SOURCE}/git/ref/heads/{BASE}")["object"]["sha"]


def claimed_issue(tracker, number):
    issue = tracker.request(f"{TRACKER}/issues/{number}")
    labels = {label["name"] for label in issue["labels"]}
    if (
        issue["state"] != "open" or issue["user"]["id"] != pickup.ISSUE_AUTHOR_ID
        or not {pickup.READY_LABEL, pickup.CLAIM_LABEL, "kind: implementation"} <= labels
    ):
        raise RuntimeError("The tracking issue no longer has a live approved implementation claim.")
    return issue


def verified_commit(source, branch, revision, tree, patch):
    path = f"{SOURCE}/git/ref/heads/{branch}"
    try:
        existing = source.request(path)
    except pickup.ApiError as error:
        if error.status != 404:
            raise
    else:
        commit = source.request(f"{SOURCE}/git/commits/{existing['object']['sha']}")
        if commit["tree"]["sha"] != tree or [parent["sha"] for parent in commit["parents"]] != [revision]:
            raise RuntimeError("The candidate branch already points to a different change.")
        return commit["sha"]

    with tempfile.TemporaryDirectory() as directory:
        checkout = Path(directory)
        env = {"PATH": os.environ["PATH"], "HOME": directory, "GIT_TERMINAL_PROMPT": "0"}
        git(checkout, env, "init", "--quiet")
        git(checkout, env, "fetch", "--no-tags", "--depth=1", f"https://github.com/{MARKDOWN}.git", revision)
        git(checkout, env, "checkout", "--quiet", "--detach", revision)
        git(checkout, env, "apply", "--index", str(patch))
        if git(checkout, env, "write-tree", capture=True).strip() != tree:
            raise RuntimeError("The patch does not recreate the independently tested tree.")
        paths = git(checkout, env, "diff", "--cached", "--name-only", "-z", capture=True).rstrip("\0").split("\0")
        entries = []
        for name in paths:
            file = checkout / name
            if not name.endswith(".java") or not file.resolve().is_relative_to(checkout) or file.is_symlink():
                raise RuntimeError("The candidate branch may contain only the verified Java changes.")
            blob = source.request(f"{SOURCE}/git/blobs", {
                "encoding": "base64", "content": base64.b64encode(file.read_bytes()).decode("ascii"),
            })
            entries.append({"path": name, "mode": "100644", "type": "blob", "sha": blob["sha"]})

    base = source.request(f"{SOURCE}/git/commits/{revision}")
    created = source.request(f"{SOURCE}/git/trees", {"base_tree": base["tree"]["sha"], "tree": entries})
    if created["sha"] != tree:
        raise RuntimeError("The GitHub tree does not match the independently tested tree.")
    commit = source.request(f"{SOURCE}/git/commits", {
        "message": "Apply independently verified Symphony Markdown candidate", "tree": tree, "parents": [revision],
    })
    if check_target(source) != revision:
        raise RuntimeError("The Markdown base advanced before candidate publication.")
    source.request(f"{SOURCE}/git/refs", {"ref": f"refs/heads/{branch}", "sha": commit["sha"]})
    return commit["sha"]


def publish(source, tracker, root):
    quality = json.loads((root / "evidence" / "quality.json").read_text(encoding="utf-8"))
    patch = root / "candidate" / "candidate.patch"
    number = int(os.environ["SYMPHONY_ISSUE"])
    revision = os.environ["SYMPHONY_SOURCE_REVISION"]
    run_id = os.environ["GITHUB_RUN_ID"]
    tree = quality["candidate_tree"]
    if (
        quality["replay"] or (quality["issue"], quality["repository"], quality["source_revision"])
        != (number, MARKDOWN, revision) or not run_id.isdecimal() or not SHA.fullmatch(tree)
        or not SHA.fullmatch(revision) or digest(patch) != quality["patch_sha256"]
    ):
        raise RuntimeError("The checked evidence does not cover the selected candidate.")
    card = claimed_issue(tracker, number)
    if check_target(source) != revision:
        raise RuntimeError("The verified source pin is no longer current.")
    branch = f"symphony/developmentsuite-{number}-{tree[:12]}"
    head = verified_commit(source, branch, revision, tree, patch)
    marker = f"<!-- symphony-markdown-pr:{number}:{run_id}:{head}:{tree} -->"
    existing = source.request(f"{SOURCE}/pulls?" + urlencode({"state": "all", "head": f"JWebMP:{branch}", "base": BASE}))
    if existing:
        pr = existing[0]
        prior = MARKER.search(pr["body"] or "")
        if pr["user"]["id"] != BOT_ID or not prior or (prior[1], prior[3], prior[4]) != (str(number), head, tree):
            raise RuntimeError("An existing pull request conflicts with the verified handoff.")
    else:
        pr = source.request(f"{SOURCE}/pulls", {
            "title": f"[Symphony] {card['title']}"[:230], "head": branch, "base": BASE, "draft": True,
            "body": (
                f"{marker}\nRefs {REPO}#{number}.\n\n"
                f"Independently tested tree `{tree}` from `{revision}`. "
                f"Tests-only detected {quality['tests_only']['failures']} expected assertion failures. "
                f"The candidate passed {quality['candidate']['tests']} tests with zero skips.\n\n"
                f"[Candidate and quality evidence](https://github.com/{REPO}/actions/runs/{run_id})"
            ),
        })
    print(f"Draft pull request: {pr['html_url']}")


def reconciliable(pr):
    branch = BRANCH.fullmatch(pr["head"]["ref"])
    marker = MARKER.search(pr["body"] or "")
    if (
        pr["user"]["id"] != BOT_ID or not branch or not marker or not pr["merged_at"]
        or pr["base"]["ref"] != BASE or pr["head"]["sha"] != marker[3]
        or branch[1] != marker[1] or branch[2] != marker[4][:12]
    ):
        return None
    return marker.groups()


def public_runs(sha):
    query = urlencode({"event": "push", "branch": BASE, "head_sha": sha, "per_page": 10})
    url = f"https://api.github.com{SOURCE}/actions/workflows/{PUBLISH_WORKFLOW}/runs?{query}"
    request = Request(url, headers={"Accept": "application/vnd.github+json", "User-Agent": "Guiced-Symphony"})
    with urlopen(request, timeout=20) as response:
        return json.load(response)["workflow_runs"]


def reconcile(source, tracker):
    rows = source.request(f"{SOURCE}/pulls?state=closed&base={BASE}&sort=updated&direction=desc&per_page=50")
    for row in rows:
        if row["user"]["id"] != BOT_ID or not BRANCH.fullmatch(row["head"]["ref"]):
            continue
        pr = source.request(f"{SOURCE}/pulls/{row['number']}")
        receipt = reconciliable(pr)
        if receipt is None:
            continue
        number, run_id, head, tree = receipt
        path = f"{TRACKER}/issues/{number}"
        if tracker.request(path)["state"] != "open":
            continue
        try:
            claimed_issue(tracker, int(number))
        except RuntimeError:
            print(f"PR #{pr['number']} no longer has an approved issue claim.")
            continue
        comments = tracker.request(f"{path}/comments?per_page=100")
        verification = f"<!-- symphony-markdown-quality:{run_id} -->"
        if not any(comment["user"]["id"] == BOT_ID and verification in comment["body"] for comment in comments):
            continue
        merge = source.graphql(MERGE_COMMIT, id=pr["node_id"])["node"]
        if not merge or not merge["merged"] or merge["headRefOid"] != head or not merge["mergeCommit"]:
            print(f"PR #{pr['number']} has no confirmed merge commit for the tested head.")
            continue
        merged = merge["mergeCommit"]
        sha = merged["oid"]
        if merged["tree"]["oid"] != tree:
            print(f"PR #{pr['number']} merged a different tree. Awaiting independently verified evidence.")
            continue
        runs = public_runs(sha)
        current = max(runs, key=lambda item: item["id"], default=None)
        if not current or current["head_sha"] != sha or current["conclusion"] != "success":
            continue
        marker = f"<!-- symphony-markdown-close:{pr['number']}:{sha} -->"
        if not any(row["user"]["id"] == BOT_ID and marker in row["body"] for row in comments):
            tracker.request(f"{path}/comments", {
                "body": f"{marker}\nVerified merged Markdown PR {pr['html_url']}.\n\n"
                        f"[Independent test evidence](https://github.com/{REPO}/actions/runs/{run_id}) · "
                        f"[Post-merge CI]({current['html_url']})",
            })
        tracker.request(path, {"state": "closed", "state_reason": "completed"}, method="PATCH")
        print(f"Closed DevelopmentSuite #{number} after verified Markdown PR #{pr['number']} and post-merge CI.")


if __name__ == "__main__":
    command = sys.argv[1]
    source = pickup.GitHub(os.environ["MARKDOWN_TOKEN"])
    if command == "check":
        print(f"Markdown publication policy verified at {check_target(source)}.")
    elif command == "publish":
        publish(source, pickup.GitHub(os.environ["TRACKER_TOKEN"]), Path(os.environ["RUNNER_TEMP"]) / "symphony-quality")
    elif command == "reconcile":
        reconcile(source, pickup.GitHub(os.environ["TRACKER_TOKEN"]))
    else:
        raise ValueError("Expected check, publish, or reconcile.")
