import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import Mock, patch

import cycle
from test_github_projects import item


def membership(*ids, has_next=False):
    return {"node": {"content": {"projectItems": {
        "nodes": [{"id": item_id} for item_id in ids],
        "pageInfo": {"hasNextPage": has_next},
    }}}}


class CycleTest(unittest.TestCase):
    def test_selection_requires_implementation_label_and_exclusive_membership(self):
        approved = item(number=312, project=11)
        approved["content"]["labels"]["nodes"].append({"name": "kind: implementation"})
        overlapping = item(number=313, project=11)
        overlapping["content"]["labels"]["nodes"].append({"name": "kind: implementation"})
        no_scope = item(number=314, project=11)
        stale = item(number=315, project=11)
        stale["content"]["labels"]["nodes"].append({"name": "kind: implementation"})
        project, actions = Mock(), Mock()
        project.graphql.side_effect = [
            membership(stale["id"]), membership(approved["id"]), membership(overlapping["id"], "PVTI_other"),
        ]
        source = ("JWebMP/Markdown", "4" * 40)

        with (
            patch.object(cycle.pickup, "all_items", return_value=[stale, approved, overlapping, no_scope]),
            patch.object(cycle.pickup, "active_runs", return_value={}) as active_runs,
            patch.object(cycle, "scoped_source", return_value=source),
            patch.object(cycle, "current_source", side_effect=[False, True]),
        ):
            self.assertEqual(cycle.approved_items(project, actions), [{**approved, "symphony_source": source}])

        active_runs.assert_called_once_with(actions)
        self.assertEqual(project.graphql.call_count, 3)

    def test_paginated_membership_cannot_establish_exclusivity(self):
        project = Mock()
        project.graphql.return_value = membership("PVTI_only", has_next=True)
        self.assertFalse(cycle.exclusive_membership(project, "PVTI_only"))

    def test_scope_requires_an_exact_revision_in_an_enabled_repository(self):
        project = Mock()
        revision = "4" * 40
        body = (
            "## Implementation scope\n"
            f"Use `JWebMP/Markdown` at `{revision}`. Edit the Markdown source and tests.\n\n"
            "## Acceptance criteria\nRun the focused Markdown regression.\n"
        )
        project.graphql.return_value = {"node": {"issue": {"body": body}}}
        self.assertEqual(cycle.scoped_source(project, "PVTI_only"), ("JWebMP/Markdown", revision))
        project.graphql.return_value["node"]["issue"]["body"] = body.replace("JWebMP/Markdown", "other/Markdown")
        self.assertIsNone(cycle.scoped_source(project, "PVTI_only"))

    def test_turn_evidence_requires_expected_workspace_model_and_completion(self):
        with TemporaryDirectory() as directory:
            workspace = Path(directory).resolve()
            trace = workspace / "turn.jsonl"
            session = {
                "model": "gpt-6.2-sol", "reasoningEffort": "medium",
                "thread": {"id": "thread-id", "cwd": str(workspace)},
            }
            completed = {"threadId": "thread-id", "turn": {"status": "completed"}}
            trace.write_text(json.dumps({"result": session}) + "\n"
                             + json.dumps({"method": "turn/completed", "params": completed}) + "\n",
                             encoding="utf-8")
            cycle.verify_turn(trace, workspace)
            with self.assertRaises(RuntimeError):
                cycle.verify_turn(trace, workspace / "other")
            completed["turn"] = {"status": "failed", "error": {"message": "HTTP 401: private response data"}}
            trace.write_text(json.dumps({"result": session}) + "\n"
                             + json.dumps({"method": "turn/completed", "params": completed}) + "\n",
                             encoding="utf-8")
            with self.assertRaisesRegex(RuntimeError, r"^The Codex turn failed \(authentication rejected\)\.$"):
                cycle.verify_turn(trace, workspace)


if __name__ == "__main__":
    unittest.main()
