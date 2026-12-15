"""Regression tests for revision, import and metric evidence."""

from copy import deepcopy
import json
from pathlib import Path
import unittest
from unittest.mock import patch
from urllib.error import HTTPError

from reconcile import main_ref, markdown, measure_values, reconcile, refresh, time_utc


DIRECTORY = Path(__file__).parent
SNAPSHOT = json.loads((DIRECTORY / "evidence.json").read_text(encoding="utf-8"))
AS_OF = time_utc(SNAPSHOT["as_of"])
BY_REPO = {project["repo"]: project for project in SNAPSHOT["projects"]}


class ReconciliationTest(unittest.TestCase):
    def setUp(self):
        self.project = deepcopy(BY_REPO["SwaggerUI"])

    def result(self):
        return reconcile(self.project, AS_OF)

    def test_stale_analysis_cannot_prove_a_current_gap(self):
        self.project["sonar"]["sha"] = "1" * 40
        row = self.result()
        self.assertIn("Stale SonarCloud analysis SHA", row["exceptions"])
        self.assertEqual(row["test_gap"], "unverified")

    def test_same_sha_reanalysis_requires_its_own_import(self):
        self.project["sonar"]["id"] = "later-analysis"
        row = self.result()
        self.assertEqual(row["scanner"], "verified")
        self.assertIn("Latest analysis does not match the imported receipt", row["exceptions"])
        self.assertEqual(row["test_gap"], "unverified")

    def test_missing_xml_and_reported_zero_are_reporting_exception(self):
        row = reconcile(BY_REPO["XMLRepresentation"], AS_OF)
        self.assertEqual(row["xml"], "missing")
        self.assertEqual(row["scanner"], "no import of expected XML")
        self.assertEqual(row["new"]["state"], "reported zero with eligible code")
        self.assertEqual(row["test_gap"], "unverified")
        self.assertIn("JaCoCo XML missing", row["exceptions"])

    def test_same_revision_measured_zero_is_a_test_gap(self):
        metrics = self.project["sonar"]["measures"]
        metrics.update(new_coverage="0.0", new_uncovered_lines="62", new_uncovered_conditions="34")
        row = self.result()
        self.assertEqual(row["new"]["lines"], {"covered": 0, "eligible": 62})
        self.assertEqual(row["test_gap"], "measured zero on new code")
        self.assertEqual(row["exceptions"], [])

    def test_zero_denominators_are_no_eligible_lines(self):
        self.project["sonar"]["measures"].update(
            new_coverage="0", new_lines_to_cover="0", new_uncovered_lines="0",
            new_conditions_to_cover="0", new_uncovered_conditions="0",
        )
        row = self.result()
        self.assertEqual(row["new"]["lines"], {"covered": 0, "eligible": 0})
        self.assertIsNone(row["new"]["percent"])
        self.assertEqual(row["test_gap"], "no eligible new lines or conditions")

    def test_condition_only_new_coverage_remains_measurable(self):
        self.project["sonar"]["measures"].update(
            new_coverage="50", new_lines_to_cover="0", new_uncovered_lines="0",
            new_conditions_to_cover="2", new_uncovered_conditions="1",
        )
        row = self.result()
        self.assertEqual(row["new"]["conditions"], {"covered": 1, "eligible": 2})
        self.assertEqual(row["test_gap"], "new coverage below 80%")

    def test_missing_denominators_are_unreported_not_zero(self):
        self.project["sonar"]["measures"] = {"coverage": "50", "new_coverage": "0"}
        row = self.result()
        self.assertEqual(row["new"]["lines"], {"covered": None, "eligible": None})
        self.assertEqual(row["test_gap"], "unverified")

    def test_successful_workflow_and_xml_do_not_establish_import(self):
        self.project["build"]["receipt"]["import"] = "unverified"
        row = self.result()
        self.assertEqual(row["xml"], "generated and mapped")
        self.assertEqual(row["scanner"], "unverified")
        self.assertIn("Scanner import unverified", row["exceptions"])

    def test_wrong_project_or_revision_cannot_establish_import(self):
        receipt = self.project["build"]["receipt"]
        for field in ("project_key", "revision", "analysis_revision"):
            with self.subTest(field=field), patch.dict(receipt, {field: "different"}):
                self.assertEqual(self.result()["scanner"], "unverified")

    def test_failed_workflow_can_have_verified_import(self):
        row = reconcile(BY_REPO["JsonRepresentation"], AS_OF)
        self.assertEqual(row["build"]["conclusion"], "failure")
        self.assertEqual(row["scanner"], "verified")
        self.assertEqual(row["test_gap"], "new coverage below 80%")

    def test_same_analysis_with_different_line_scope_requires_review(self):
        row = reconcile(BY_REPO["Client"], AS_OF)
        self.assertEqual(row["scanner"], "verified")
        self.assertIn("JaCoCo and SonarCloud overall line counts differ or are unavailable", row["exceptions"])
        self.assertEqual(row["test_gap"], "unverified")

    def test_checked_in_inventory_matches_documented_tables(self):
        rows = [reconcile(project, AS_OF) for project in SNAPSHOT["projects"]]
        self.assertEqual(len(rows), 22)
        self.assertEqual(len({row["key"] for row in rows}), 22)
        self.assertEqual(rows[-1]["repo"], "GuicedCDI")
        self.assertTrue(rows[-1]["read_only"])
        self.assertEqual(sum(row["scanner"] == "verified" for row in rows), 13)
        self.assertEqual(sum(bool(row["exceptions"]) for row in rows), 10)
        document = (DIRECTORY.parents[1] / "docs" / "SONAR-COVERAGE.md").read_text(encoding="utf-8")
        report = document.split("<!-- reconciliation:start -->\n", 1)[1].split("\n<!-- reconciliation:end -->")[0]
        self.assertEqual(report, "\n".join(markdown(rows)))


class LiveReadTest(unittest.TestCase):
    def test_default_branch_comes_from_head_symref(self):
        payload = b"001e# service=git-upload-pack\n000000a8" + b"b" * 40
        payload += b" HEAD\0multi_ack symref=HEAD:refs/heads/release/stable object-format=sha1\n"
        self.assertEqual(main_ref(payload), ("release/stable", "b" * 40))
        with self.assertRaises(ValueError):
            main_ref(b"no HEAD")

    def test_metrics_read_current_period_and_keep_zero(self):
        response = {"component": {"key": "GuicedEE_Test", "measures": [
            {"metric": "coverage", "value": "25"},
            {"metric": "new_coverage", "periods": [{"index": 2, "value": "84"}, {"index": 1, "value": "0"}]},
            {"metric": "new_lines_to_cover", "period": {"value": "10"}},
        ]}}
        self.assertEqual(measure_values(response, "GuicedEE_Test"), {
            "coverage": "25", "new_coverage": "0", "new_lines_to_cover": "10",
        })
        with self.assertRaises(ValueError):
            measure_values(response, "wrong-project")

    @patch("reconcile.get")
    def test_live_failure_does_not_reuse_snapshot_metrics(self, get):
        get.side_effect = HTTPError("", 403, "Forbidden", None, None)
        row = reconcile(refresh(BY_REPO["SwaggerUI"]), AS_OF)
        self.assertIsNone(row["sha"])
        self.assertEqual(row["sonar"], {"error": "HTTP 403"})
        self.assertIn("SonarCloud analysis SHA unavailable", row["exceptions"])
        self.assertEqual(row["test_gap"], "unverified")

    @patch("reconcile.get")
    def test_live_read_rejects_a_racing_analysis(self, get):
        ref = b"b" * 40 + b" HEAD\0symref=HEAD:refs/heads/master\n"
        get.side_effect = [
            ref, b'{"analyses":[{"key":"before"}]}',
            b'{"component":{"key":"GuicedEE_SwaggerUI","measures":[]}}',
            b'{"analyses":[{"key":"after"}]}',
        ]
        row = refresh(BY_REPO["SwaggerUI"])
        self.assertIn("latest analysis changed", row["sonar"]["error"])
        self.assertNotIn("measures", row["sonar"])


if __name__ == "__main__":
    unittest.main()
