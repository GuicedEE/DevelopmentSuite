"""Read-only Projects v2 bridge for the GuicedEE Symphony adapter."""

import argparse
import importlib.util
import json
import os
from pathlib import Path
from urllib.error import URLError


PICKUP_PATH = Path(__file__).resolve().parents[2] / ".github/ci/agent-pickup.py"
spec = importlib.util.spec_from_file_location("agent_pickup", PICKUP_PATH)
pickup = importlib.util.module_from_spec(spec)
spec.loader.exec_module(pickup)

ITEMS_BY_ID = f"""
query($ids: [ID!]!) {{
  nodes(ids: $ids) {{
    ... on ProjectV2Item {{
      {pickup.ITEM_FIELDS}
      issue: content {{ ... on Issue {{ id body url createdAt updatedAt }} }}
    }}
  }}
}}
"""


def normalize(item, dispatchable):
    issue = item["content"]
    details = item.get("issue") or {}
    number = issue["number"]
    priority = (item["priority"] or {}).get("name")
    return {
        "id": item["id"],
        "native_ref": {
            "repository": pickup.REPOSITORY,
            "number": number,
            "issue_id": details.get("id"),
            "project_number": item["project"]["number"],
            "project_item_id": item["id"],
        },
        "identifier": f"DevelopmentSuite-{number}",
        "title": issue["title"],
        "description": details.get("body"),
        "priority": {"P0": 1, "P1": 2, "P2": 3, "P3": 4}.get(priority),
        "state": item["fieldValueByName"]["name"],
        "branch_name": None,
        "url": details.get("url") or f"https://github.com/{pickup.REPOSITORY}/issues/{number}",
        "assignee_id": None,
        "blocked_by": [],
        "labels": sorted({label.strip() for label in pickup.labels(issue) if label.strip()}),
        "dispatchable": dispatchable,
        "created_at": details.get("createdAt"),
        "updated_at": details.get("updatedAt"),
    }


def in_scope(item, project):
    if not item or not item.get("id") or item["isArchived"]:
        return False
    board = item["project"]
    issue = item["content"] or {}
    repository = issue.get("repository") or {}
    return (
        board["number"] == project
        and (board["owner"] or {}).get("login", "").casefold() == pickup.OWNER.casefold()
        and pickup.authored_by_maintainer(issue)
        and repository.get("nameWithOwner", "").casefold() == pickup.REPOSITORY.casefold()
        and bool((item["fieldValueByName"] or {}).get("name"))
    )


def read_items(client, project, mode, values, only_item=None, *, owned_item=None, actions_client=None):
    if mode == "ids":
        ids = [value for value in dict.fromkeys(values) if pickup.ITEM_PATTERN.fullmatch(value)]
        if only_item:
            ids = [value for value in ids if value == only_item]
    else:
        ids = [only_item] if only_item else None

    if ids is None:
        items = pickup.all_items(client, projects=(project,))
    else:
        items = (
            item
            for offset in range(0, len(ids), 50)
            for item in client.graphql(ITEMS_BY_ID, ids=ids[offset:offset + 50])["nodes"]
        )
    items = [item for item in items if in_scope(item, project)]

    if mode == "states":
        wanted = {state.strip().casefold() for state in values}
        items = [item for item in items if item["fieldValueByName"]["name"].strip().casefold() in wanted]

    # Reuse the hosted dispatcher's author, status, label, dependency, open-PR,
    # claim, active-worker and remaining-capacity gates.
    eligibility_items = items
    if owned_item:
        eligibility_items = [
            with_owned_claim(item)
            for item in items
            if item["id"] == only_item == owned_item
            and {"kind: implementation", pickup.READY_LABEL, pickup.CLAIM_LABEL}
            <= pickup.labels(item["content"])
            and item["fieldValueByName"]["name"] == "Ready"
        ]
    eligible = [item for item in eligibility_items if pickup.matches(item, projects=(project,))]
    selected = {
        item["id"]
        for item in pickup.ready_items(eligible, pickup.active_runs(actions_client or client), projects=(project,))
    } if eligible else set()
    return [normalize(item, item["id"] in selected) for item in items]


def with_owned_claim(item):
    issue = item["content"]
    labels = issue["labels"]
    return {
        **item,
        "content": {
            **issue,
            "labels": {
                **labels,
                "nodes": [label for label in labels["nodes"] if label["name"].casefold() != pickup.CLAIM_LABEL],
            },
        },
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("project", type=int)
    parser.add_argument("mode", choices=("states", "ids"))
    parser.add_argument("values", help="JSON array of status names or project item IDs")
    parser.add_argument("--only-item")
    args = parser.parse_args()
    token = os.environ.get("SYMPHONY_PROJECT_TOKEN")
    if not token:
        parser.error("SYMPHONY_PROJECT_TOKEN is required")

    values = json.loads(args.values)
    if not isinstance(values, list) or not all(isinstance(value, str) for value in values):
        parser.error("values must be an array of strings")

    client = pickup.GitHub(token)
    client.api = "https://api.github.com"
    try:
        actions_token = os.environ.get("SYMPHONY_ACTIONS_TOKEN")
        items = read_items(
            client, args.project, args.mode, values, args.only_item,
            owned_item=os.environ.get("SYMPHONY_CYCLE_OWNED_ITEM"),
            actions_client=pickup.GitHub(actions_token) if actions_token else None,
        )
    except pickup.ApiError as error:
        print(json.dumps({"error": "github_http", "status": error.status}))
    except (URLError, TimeoutError):
        print(json.dumps({"error": "github_transport"}))
    except (RuntimeError, ValueError, KeyError, TypeError):
        print(json.dumps({"error": "github_payload"}))
    else:
        print(json.dumps({"issues": items}))


if __name__ == "__main__":
    main()
