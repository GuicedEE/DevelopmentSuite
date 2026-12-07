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
    def test_other_authors_cannot_enter_the_batch_or_hold_a_repository_slot(self):
        project, actions = Mock(), Mock()
        foreign = item(number=316, project=11)
        foreign["content"]["author"] = {"databaseId": cycle.pickup.ISSUE_AUTHOR_ID + 1}
        foreign["content"]["labels"]["nodes"].append({"name": "kind: implementation"})
        with patch.object(cycle.pickup, "all_items", return_value=[foreign]):
            self.assertEqual(cycle.approved_items(project, actions), [])
            self.assertEqual(cycle.approved_items(project, actions, only_item=foreign["id"]), [])
            foreign["content"]["labels"]["nodes"].append({"name": cycle.pickup.CLAIM_LABEL})
            self.assertEqual(cycle.approved_items(project, actions), [])
        project.graphql.assert_not_called()
        actions.request.assert_not_called()

    def test_batch_uses_distinct_repositories_and_respects_a_claimed_lane(self):
        markdown_first = item(number=316, project=11)
        markdown_second = item(number=317, project=11)
        prism = item(number=319, project=11)
        cards = [markdown_second, prism, markdown_first]
        pins = {
            markdown_first["id"]: (cycle.MARKDOWN, "4" * 40),
            markdown_second["id"]: (cycle.MARKDOWN, "4" * 40),
            prism["id"]: ("JWebMP/Prism", "5" * 40),
        }
        for card in cards:
            card["content"]["labels"]["nodes"].append({"name": "kind: implementation"})

        with (
            patch.object(cycle.pickup, "all_items", return_value=cards),
            patch.object(cycle.pickup, "active_runs", return_value={}) as active,
            patch.object(cycle, "exclusive_membership", return_value=True),
            patch.object(cycle, "scoped_source", side_effect=lambda _, item_id: pins[item_id]),
            patch.object(cycle, "current_source", return_value=True),
        ):
            batch = cycle.approved_items(Mock(), Mock())
            self.assertEqual([row["content"]["number"] for row in batch], [316, 319])
            matrix = cycle.batch_matrix(batch, markdown_maintenance=True)
            self.assertEqual([lane["repository"] for lane in matrix["include"]], [cycle.MARKDOWN, "JWebMP/Prism"])

            active.return_value = {1: "guiced agent work #24"}
            self.assertEqual([row["content"]["number"] for row in cycle.approved_items(Mock(), Mock())], [316])
            markdown_first["content"]["labels"]["nodes"].append({"name": cycle.pickup.CLAIM_LABEL})
            batch = cycle.approved_items(Mock(), Mock())
            self.assertEqual([row["content"]["number"] for row in batch], [319])
            self.assertEqual(cycle.batch_matrix(batch, markdown_maintenance=True)["include"][-1]["item"], "")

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
        card = item(number=312, project=11)
        revision = "4" * 40
        body = (
            "## Implementation scope\n"
            f"Use `JWebMP/Markdown` at `{revision}`. Edit the Markdown source and tests.\n\n"
            "## Acceptance criteria\nRun the focused Markdown regression.\n"
        )
        card["issue"] = {"body": body}
        project.graphql.return_value = {"node": card}
        self.assertEqual(cycle.scoped_source(project, card["id"]), ("JWebMP/Markdown", revision))
        card["issue"]["body"] = body.replace("JWebMP/Markdown", "jwebmp/aggrid")
        self.assertEqual(cycle.scoped_source(project, card["id"]), ("JWebMP/AgGrid", revision))
        card["issue"]["body"] = body.replace("JWebMP/Markdown", "other/Markdown")
        self.assertIsNone(cycle.scoped_source(project, card["id"]))
        card["issue"]["body"] = body
        card["content"]["author"] = None
        self.assertIsNone(cycle.scoped_source(project, card["id"]))

    def test_plugin_inventory_comes_from_tracked_plugin_gitlinks(self):
        repositories = cycle.source_repositories()
        self.assertEqual(repositories["jwebmp/prism"], "JWebMP/Prism")
        self.assertEqual(repositories["gedmarc/angularfileupload"], "GedMarc/AngularFileUpload")
        self.assertEqual(repositories["guicedee/developmentsuite"], "GuicedEE/DevelopmentSuite")
        self.assertNotIn("jwebmp/core", repositories)
        self.assertNotIn("entity-assist/entityassistreactive", repositories)

    def test_source_pin_must_match_the_remote_default_head(self):
        revision = "4" * 40
        with patch.object(cycle, "git", return_value=f"{revision}\tHEAD\n".encode()) as git:
            self.assertTrue(cycle.current_source("GedMarc/AngularFileUpload", revision))
            self.assertFalse(cycle.current_source("GedMarc/AngularFileUpload", "5" * 40))
        git.assert_called_with(cycle.PROFILE, "ls-remote", "--exit-code",
                               "https://github.com/GedMarc/AngularFileUpload.git", "HEAD")
        with patch.object(cycle, "git", return_value=f"{revision}\trefs/heads/master\n".encode()):
            self.assertFalse(cycle.current_source("GedMarc/AngularFileUpload", revision))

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
