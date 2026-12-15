"""Compare GitHub build evidence with main-branch SonarCloud measurements."""

import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from decimal import Decimal, InvalidOperation
import json
from pathlib import Path
import re
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import urlopen


SONAR = "https://sonarcloud.io"
GITHUB = "https://github.com/GuicedEE"
METRICS = (
    "coverage", "lines_to_cover", "uncovered_lines",
    "conditions_to_cover", "uncovered_conditions",
)
ALL_METRICS = (*METRICS, *("new_" + metric for metric in METRICS), "tests")
SHA = re.compile(r"[0-9a-f]{40}")
DIGEST = re.compile(r"[0-9a-f]{64}")
REPO = re.compile(r"[a-zA-Z0-9_.-]+")


def time_utc(value):
    stamp = datetime.fromisoformat(value)
    if stamp.utcoffset() is None:
        raise ValueError("timestamp has no timezone")
    return stamp.astimezone(timezone.utc)


def api_url(route, **params):
    return f"{SONAR}/api/{route}?{urlencode(params)}"


def get(url):
    with urlopen(url, timeout=20) as response:
        return response.read()


def main_ref(payload):
    # The first smart HTTP ref advertisement carries HEAD and its symref capability.
    head = re.search(rb"([0-9a-f]{40}) HEAD\x00([^\n]+)", payload)
    if head:
        branch = re.search(rb"(?:^| )symref=HEAD:refs/heads/([^ ]+)", head[2])
        if branch:
            return branch[1].decode(), head[1].decode()
    raise ValueError("default branch and HEAD were absent from GitHub's Git advertisement")


def measure_values(response, key):
    component = response["component"]
    if component["key"] != key:
        raise ValueError("SonarCloud returned measures for a different project")
    result = {}
    for item in component["measures"]:
        if "value" in item:
            value = item["value"]
        elif "period" in item:
            value = item["period"].get("value")
        else:
            period = next((p for p in item.get("periods", []) if p["index"] == 1), {})
            value = period.get("value")
        if value is not None:
            result[item["metric"]] = value
    return result


def refresh(project):
    repo, key = project["repo"], project["key"]
    result = {**project, "branch": None, "sha": None, "sonar": {}}
    try:
        result["branch"], result["sha"] = main_ref(
            get(f"{GITHUB}/{repo}.git/info/refs?service=git-upload-pack")
        )
    except (URLError, TimeoutError, ValueError) as error:
        result["ref_error"] = str(error)

    history_url = api_url("project_analyses/search", project=key, ps=1)
    measures_url = api_url("measures/component", component=key, metricKeys=",".join(ALL_METRICS))
    try:
        before = json.loads(get(history_url))["analyses"]
        if not before:
            raise ValueError("no main-branch analysis returned")
        measures = measure_values(json.loads(get(measures_url)), key)
        after = json.loads(get(history_url))["analyses"]
        if not after or before[0]["key"] != after[0]["key"]:
            raise ValueError("latest analysis changed while reading measures; repeat the read")
        analysis = after[0]
        result["sonar"] = {
            "id": analysis["key"], "sha": analysis.get("revision"),
            "date": analysis["date"], "measures": measures,
        }
    except HTTPError as error:
        result["sonar"]["error"] = f"HTTP {error.code}"
    except (URLError, TimeoutError, ValueError, KeyError, TypeError) as error:
        result["sonar"]["error"] = str(error)
    return result


def counter(value):
    if value is not None and re.fullmatch(r"\d+", str(value)):
        return int(value)
    return None


def counts(metrics, eligible, uncovered):
    total = counter(metrics.get(eligible))
    missed = counter(metrics.get(uncovered))
    if total == 0 and missed is None:
        return {"covered": 0, "eligible": 0}
    covered = total - missed if None not in (total, missed) and missed <= total else None
    return {"covered": covered, "eligible": total}


def coverage(metrics, prefix=""):
    lines = counts(metrics, prefix + "lines_to_cover", prefix + "uncovered_lines")
    conditions = counts(metrics, prefix + "conditions_to_cover", prefix + "uncovered_conditions")
    try:
        percentage = Decimal(str(metrics.get(prefix + "coverage")))
        if not percentage.is_finite() or not 0 <= percentage <= 100:
            percentage = None
    except InvalidOperation:
        percentage = None
    if lines["eligible"] == conditions["eligible"] == 0:
        state = "no eligible lines or conditions"
        percentage = None
    elif lines["eligible"] == 0 and conditions["eligible"] is None and percentage is None:
        state = "no eligible lines; conditions unreported"
    elif percentage is None:
        state = "coverage metric unreported"
    elif percentage == 0 and any(item["eligible"] for item in (lines, conditions)):
        state = "reported zero with eligible code"
    elif percentage == 0:
        state = "reported zero; eligibility unverified"
    else:
        state = "reported"
    return {
        "percent": str(percentage) if percentage is not None else None,
        "lines": lines, "conditions": conditions, "state": state,
    }


def reconcile(project, as_of):
    build, sonar = project.get("build", {}), project.get("sonar", {})
    receipt = build.get("receipt", {})
    metrics = sonar.get("measures", {})
    receipt_matches_build = (
        bool(build.get("sha")) and receipt.get("revision") == build["sha"]
        and receipt.get("project_key") == project["key"]
    )
    validated_xml = (
        receipt_matches_build
        and DIGEST.fullmatch(receipt.get("xml_sha256", "")) is not None
        and bool(receipt.get("xml_path"))
        and (counter(receipt.get("mapped_classes")) or 0) > 0
        and all(counter(receipt.get(key)) is not None for key in ("covered_lines", "missed_lines"))
    )
    absent_xml = receipt_matches_build and "JaCoCo XML is missing." in receipt.get("failures", [])
    xml = "generated and mapped" if validated_xml else "missing" if absent_xml else build.get(
        "xml_observation", "unverified"
    )
    tests = (receipt.get("test_counts") if receipt_matches_build else None) or build.get("maven_summary")
    imported = (
        validated_xml
        and receipt.get("status") == receipt.get("import") == "verified"
        and not receipt.get("failures") and receipt.get("processing") == "SUCCESS"
        and receipt.get("scanner_outcome") != "skipped"
        and receipt.get("verify_outcome") == "success" and (tests or {}).get("executed", 0) > 0
        and bool(receipt.get("analysis_id")) and receipt.get("analysis_revision") == build["sha"]
    )
    scanner = "verified" if imported else build.get("scanner", "unverified")
    if receipt_matches_build and receipt.get("scanner_outcome") == "skipped":
        scanner = "skipped"
    if absent_xml:
        scanner = "no import of expected XML"

    exceptions = []
    head_sha = project.get("sha")
    if not head_sha:
        exceptions.append("Default-branch SHA unavailable")
    if not build.get("sha"):
        exceptions.append("Build evidence unavailable")
    elif head_sha and build["sha"] != head_sha:
        exceptions.append("Build SHA differs from default-branch SHA")
    if receipt and not receipt_matches_build:
        exceptions.append("Receipt project or revision differs from the build")
    if not sonar.get("sha"):
        exceptions.append("SonarCloud analysis SHA unavailable")
    elif head_sha and sonar["sha"] != head_sha:
        exceptions.append("Stale SonarCloud analysis SHA")
    if not tests:
        exceptions.append("Test counts unavailable")
    elif tests.get("executed") == 0 or tests.get("errors") or tests.get("failures"):
        exceptions.append("Maven tests incomplete or failing")
    if not validated_xml:
        exceptions.append("JaCoCo XML missing" if absent_xml else "Fresh mapped JaCoCo XML unverified")
    if not imported:
        exceptions.append("Scanner import unverified")
    elif sonar.get("id") != receipt["analysis_id"] or sonar.get("sha") != build["sha"]:
        exceptions.append("Latest analysis does not match the imported receipt")
    if build.get("note"):
        note = build["note"]
    else:
        note = " ".join(receipt.get("failures", []))

    overall, new = coverage(metrics), coverage(metrics, "new_")
    if any(item["percent"] is None and item["state"] != "no eligible lines or conditions"
           for item in (overall, new)):
        exceptions.append("SonarCloud coverage measures incomplete")
    if imported and sonar.get("id") == receipt["analysis_id"] and sonar.get("sha") == build["sha"]:
        sonar_lines = overall["lines"]
        covered, missed = int(receipt["covered_lines"]), int(receipt["missed_lines"])
        if sonar_lines != {"covered": covered, "eligible": covered + missed}:
            exceptions.append("JaCoCo and SonarCloud overall line counts differ or are unavailable")
    if new["percent"] is not None and None in new["lines"].values():
        exceptions.append("New-code covered or eligible line count unavailable")
    if new["state"] == "reported zero; eligibility unverified":
        exceptions.append("Zero coverage reported without a verified denominator")

    test_gap = "unverified"
    if not exceptions:
        percent = new["percent"]
        if percent is None:
            test_gap = "no eligible new lines or conditions"
        elif Decimal(percent) == 0:
            test_gap = "measured zero on new code"
        elif Decimal(percent) < 80:
            test_gap = "new coverage below 80%"
        else:
            test_gap = "80% new coverage met"
    age = (as_of - time_utc(sonar["date"])).total_seconds() if sonar.get("date") else None
    return {
        **project, "xml": xml, "scanner": scanner, "tests": tests,
        "sonar_tests": counter(metrics.get("tests")),
        "overall": overall, "new": new,
        "analysis_age_hours": round(age / 3600, 1) if age is not None else None,
        "exceptions": exceptions, "note": note, "test_gap": test_gap,
    }


def format_counts(items):
    return "/".join("?" if items[key] is None else str(items[key]) for key in ("covered", "eligible"))


def format_coverage(metric):
    percent = metric["percent"]
    label = f"{Decimal(percent):.1f}%" if percent is not None else metric["state"]
    return f"{label}, {format_counts(metric['lines'])}, {format_counts(metric['conditions'])}"


def sha_link(repo, sha):
    return f"[`{sha[:12]}`]({GITHUB}/{repo}/commit/{sha})" if sha else "unavailable"


def markdown(rows):
    yield "| Project / coverage issue | Default branch / SHA | Build / scanner log | Maven tests / F / E / S | JaCoCo XML | Scanner import |"
    yield "| --- | --- | --- | --- | --- | --- |"
    for row in rows:
        repo, build, tests = row["repo"], row.get("build", {}), row["tests"]
        counts_text = "/".join(str(tests[k]) for k in ("tests", "failures", "errors", "skipped")) if tests else "unavailable"
        links = f"[{build['conclusion']}]({build['run']}) · [log]({build['job']})" if build else "unavailable"
        if build and build.get("sha") != row.get("sha"):
            links += f" · {sha_link(repo, build.get('sha'))}"
        receipt = build.get("receipt", {})
        xml = row["xml"]
        if xml == "generated and mapped":
            xml = f"{receipt['covered_lines']}/{int(receipt['covered_lines']) + int(receipt['missed_lines'])} lines"
        yield (
            f"| [{repo}]({row['issue']}){' (read-only)' if row.get('read_only') else ''} "
            f"| {row.get('branch') or '?'} {sha_link(repo, row.get('sha'))} | {links} "
            f"| {counts_text} | {xml} | {row['scanner']} |"
        )

    yield ""
    yield "| SonarCloud project | Analysis SHA · age | Overall % · lines · conditions | New % · lines · conditions | Coverage disposition |"
    yield "| --- | --- | --- | --- | --- |"
    for row in rows:
        sonar = row["sonar"]
        dashboard = f"{SONAR}/dashboard?{urlencode({'id': row['key']})}"
        age = row["analysis_age_hours"]
        history = f"{SONAR}/activity?{urlencode({'id': row['key']})}"
        analysis = f"{sha_link(row['repo'], sonar.get('sha'))} · [{age:.1f} h]({history})" if age is not None else "unavailable"
        yield (
            f"| [{row['key']}]({dashboard}) | {analysis} | {format_coverage(row['overall'])} "
            f"| {format_coverage(row['new'])} | {row['test_gap']} |"
        )

    yield ""
    yield "#### Reporting exceptions"
    yield ""
    for row in rows:
        if row["exceptions"]:
            reasons = ". ".join(row["exceptions"]) + "."
            details = " ".join(filter(None, (row["note"], row.get("ref_error"), row["sonar"].get("error"))))
            yield f"- [{row['repo']}]({row['issue']}) — {reasons}" + (f" {details}" if details else "")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--evidence", type=Path, default=Path(__file__).with_name("evidence.json"))
    parser.add_argument("--live", action="store_true", help="refresh public GitHub refs and SonarCloud measures")
    parser.add_argument("--format", choices=("markdown", "json"), default="markdown")
    args = parser.parse_args()
    try:
        snapshot = json.loads(args.evidence.read_text(encoding="utf-8"))
        as_of = time_utc(snapshot["as_of"])
        projects = snapshot["projects"]
        for field in ("repo", "key", "issue"):
            if len(Counter(p[field] for p in projects)) != len(projects):
                raise ValueError(f"duplicate project {field}")
        if len(projects) != 22 or projects[-1]["repo"] != "GuicedCDI" or not projects[-1]["read_only"]:
            raise ValueError("expected 22 original projects with read-only GuicedCDI last")
        if not all(REPO.fullmatch(p["repo"]) and p["key"].startswith("GuicedEE_") for p in projects):
            raise ValueError("invalid GuicedEE repository or project identifier")
        if args.live:
            with ThreadPoolExecutor(max_workers=8) as pool:
                projects = list(pool.map(refresh, projects))
            as_of = datetime.now(timezone.utc).replace(microsecond=0)
        rows = [reconcile(project, as_of) for project in projects]
    except (OSError, ValueError, TypeError, KeyError) as error:
        parser.error(str(error))
    if args.format == "json":
        print(json.dumps({"as_of": as_of.isoformat(), "projects": rows}, indent=2))
    else:
        print("\n".join(markdown(rows)))


if __name__ == "__main__":
    main()
