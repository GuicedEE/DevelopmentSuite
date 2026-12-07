import unittest
from unittest.mock import Mock, patch

import markdown_pr


class MarkdownPullRequestTest(unittest.TestCase):
    def setUp(self):
        self.tree, self.head, self.merge = "a" * 40, "b" * 40, "c" * 40
        self.pr = {
            "number": 8, "user": {"id": markdown_pr.BOT_ID},
            "head": {"ref": f"symphony/developmentsuite-315-{self.tree[:12]}", "sha": self.head},
            "base": {"ref": "master"}, "merged_at": "2026-12-07T10:00:00Z", "node_id": "PR_example",
            "body": f"<!-- symphony-markdown-pr:315:987:{self.head}:{self.tree} -->",
            "html_url": "https://github.com/JWebMP/Markdown/pull/8",
        }

    def test_receipt_requires_merged_bot_pull_request_on_verified_head(self):
        self.assertEqual(markdown_pr.reconciliable(self.pr), ("315", "987", self.head, self.tree))
        for override in ({"merged_at": None}, {"user": {"id": 0}}, {"head": {**self.pr["head"], "sha": "d" * 40}}):
            self.assertIsNone(markdown_pr.reconciliable({**self.pr, **override}))

    def test_closeout_requires_post_merge_ci_for_the_exact_tested_tree(self):
        for merged_tree, ci, merged, closed in (
            (self.tree, "success", True, True),
            (self.tree, "failure", True, False),
            ("e" * 40, "success", True, False),
            (self.tree, "success", False, False),
        ):
            with self.subTest(merged_tree=merged_tree, ci=ci, merged=merged):
                source, tracker = Mock(), Mock()
                source.request.side_effect = [[self.pr], self.pr]
                source.graphql.return_value = {"node": {
                    "merged": merged, "headRefOid": self.head,
                    "mergeCommit": {"oid": self.merge, "tree": {"oid": merged_tree}},
                }}
                tracker.request.side_effect = [
                    {"state": "open"},
                    [{"user": {"id": markdown_pr.BOT_ID}, "body": "<!-- symphony-markdown-quality:987 -->"}],
                    None, None,
                ]
                ci_run = {"id": 1, "head_sha": self.merge, "conclusion": ci, "html_url": "https://github.com/run"}
                with patch.object(markdown_pr, "claimed_issue"), patch.object(
                    markdown_pr, "public_runs", return_value=[ci_run],
                ):
                    markdown_pr.reconcile(source, tracker)
                source.graphql.assert_called_once_with(markdown_pr.MERGE_COMMIT, id=self.pr["node_id"])
                self.assertEqual(any(call.kwargs.get("method") == "PATCH" for call in tracker.request.call_args_list), closed)


if __name__ == "__main__":
    unittest.main()
