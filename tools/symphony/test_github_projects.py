import copy
import sys
import unittest
from pathlib import Path
from unittest.mock import Mock, patch

from github_projects import ITEMS_BY_ID, pickup, read_items

sys.path.insert(0, str(Path(pickup.__file__).parent))
from test_agent_pickup import item


class ProjectAdapterTest(unittest.TestCase):
    def setUp(self):
        self.card = item(number=283, project=11)
        self.card["content"]["title"] = "Symphony pilot"
        self.card["issue"] = {"id": "I_pilot", "body": "A pilot receipt"}
        self.client = Mock()

    def test_exact_item_and_shared_pickup_gate(self):
        other_id = "PVTI_other"
        pilot_id = self.card["id"]
        self.client.graphql.return_value = {"nodes": [self.card]}

        with patch.object(pickup, "active_runs", return_value={}):
            result = read_items(self.client, 11, "ids", [other_id, pilot_id], pilot_id)

        self.client.graphql.assert_called_once_with(ITEMS_BY_ID, ids=[pilot_id])
        self.assertEqual(result[0]["native_ref"]["issue_id"], "I_pilot")
        self.assertEqual(result[0]["description"], "A pilot receipt")
        self.assertEqual(result[0]["state"], "Ready")
        self.assertTrue(result[0]["dispatchable"])
        self.assertFalse(pickup.matches(self.card))

    def test_moved_or_archived_cards_cannot_dispatch(self):
        other_project = copy.deepcopy(self.card)
        other_project["project"]["number"] = 12
        archived = copy.deepcopy(self.card)
        archived["isArchived"] = True
        self.client.graphql.return_value = {"nodes": [None, {}, other_project, archived]}
        self.assertEqual(read_items(self.client, 11, "ids", [self.card["id"]]), [])

    def test_backlog_and_hosted_claim_do_not_dispatch(self):
        pilot_id = self.card["id"]
        self.client.graphql.return_value = {"nodes": [self.card]}
        self.card["fieldValueByName"]["name"] = "Backlog"
        self.assertEqual(read_items(self.client, 11, "states", ["Ready"], pilot_id), [])
        self.assertFalse(read_items(self.client, 11, "ids", [pilot_id])[0]["dispatchable"])

        self.card["fieldValueByName"]["name"] = "Ready"
        active = {1: pickup.worker_title(283).casefold()}
        with patch.object(pickup, "active_runs", return_value=active):
            self.assertFalse(read_items(self.client, 11, "ids", [pilot_id])[0]["dispatchable"])

    def test_cycle_must_hold_the_exact_claim(self):
        pilot_id = self.card["id"]
        nodes = self.card["content"]["labels"]["nodes"]
        nodes.append({"name": "kind: implementation"})
        self.client.graphql.return_value = {"nodes": [self.card]}

        with patch.object(pickup, "active_runs", return_value={}):
            self.assertFalse(read_items(self.client, 11, "ids", [pilot_id], pilot_id,
                                        owned_item=pilot_id)[0]["dispatchable"])
            nodes.append({"name": pickup.CLAIM_LABEL})
            self.assertFalse(read_items(self.client, 11, "ids", [pilot_id], pilot_id)[0]["dispatchable"])
            owned = read_items(self.client, 11, "ids", [pilot_id], pilot_id, owned_item=pilot_id)
            self.assertTrue(owned[0]["dispatchable"])
            self.assertIn(pickup.CLAIM_LABEL, owned[0]["labels"])

    def test_another_authors_issue_is_excluded_even_with_the_exact_claim(self):
        pilot_id = self.card["id"]
        self.card["content"]["author"] = {"databaseId": pickup.ISSUE_AUTHOR_ID + 1}
        self.card["content"]["labels"]["nodes"].extend([
            {"name": "kind: implementation"}, {"name": pickup.CLAIM_LABEL},
        ])
        self.client.graphql.return_value = {"nodes": [self.card]}
        with patch.object(pickup, "active_runs") as active:
            self.assertEqual(read_items(self.client, 11, "ids", [pilot_id], pilot_id, owned_item=pilot_id), [])
        active.assert_not_called()


if __name__ == "__main__":
    unittest.main()
