# Scenario for GuicedEE/DevelopmentSuite#334

- Issue: https://github.com/GuicedEE/DevelopmentSuite/issues/334
- Author: Codex, scenario author
- Base revision: c4436452fbf114cb52967437dc50d8d5b7cf5ba5
- Issue body read: 2026-12-15 09:37:55 UTC

For each inspection, work from the repository root. Inspect `docs/SONAR-COVERAGE.md` and the usage and test instructions under `tools/sonar-coverage/`; follow the documented read-only commands and record the exact commands, exit statuses and output. When checking live claims, follow the links to the cited build, scanner log and SonarCloud analysis and compare the cited values; inaccessible evidence is NOT RUN, not a pass. Do not provide credentials in the receipt.

| # | Acceptance item (verbatim) | Command or inspection | Success observation | Negative observation |
| --- | --- | --- | --- | --- |
| S1 | For each module compare default-branch SHA, build URL, tests, XML generation, scanner import, analysis SHA, age, overall and new coverage, numerator and denominator. Link evidence and explain missing metrics. | Inspect `docs/SONAR-COVERAGE.md` and run the documented reconciliation command from the repository root. For each of its 22 project entries, compare the document and output with their linked source evidence, including scanner logs and SonarCloud metrics. | Each project has all named fields, traceable links and an explanation for each unavailable metric; the reported SHAs, age, counts and coverage agree with the linked evidence. Scanner import is supported by import evidence. | A missing field without explanation, inconsistent SHA or metric, broken evidence, or import asserted solely from workflow success fails. An inaccessible source is NOT RUN. |
| S2 | Test stale SHA, missing XML, measured zero and no eligible lines. Separate reporting failures from genuine test gaps. Never infer import from a successful workflow alone. | Inspect and run the tool's documented automated tests from the repository root. Inspect the test inputs and outputs for each named case and for a successful workflow without scanner import evidence. | Tests exercise all four distinct cases and distinguish a stale analysis and missing XML as reporting exceptions from measured zero with eligible lines as a coverage gap; no eligible lines is identified separately, not expressed as measured zero. Workflow success alone does not establish import. | A stale SHA treated as current, missing XML treated as imported, zero conflated with no eligible lines, or workflow success alone treated as import fails. Missing or unexecuted cases are NOT RUN. |
| S3 | Record all 22 rows, list unresolved reporting exceptions and link each to its owning coverage issue. Confirm the shared fixes on representative builds and document any outstanding rollout. Leave CDI implementation last. | Inspect `docs/SONAR-COVERAGE.md`, its linked project inventory, issue links, representative build and scanner evidence, and any stated rollout status. Compare the 22 distinct rows to the linked original Project 18 inventory, including CDI. | Exactly the 22 original projects are represented, CDI is included as read-only evidence, every unresolved reporting exception links to its owning coverage issue, and representative builds substantiate shared fixes with outstanding rollout identified. CDI implementation remains last. | A missing or duplicated project, unlinked exception, unsupported claim of shared-fix rollout, or CDI implementation performed here fails. An inaccessible original inventory or build is NOT RUN. |
| S4 | Run all applicable tests. Record commands, revisions, actual results and limitations on this issue. Distinguish local evidence from live CI and SonarCloud. | Inspect the evidence posted on the issue and run the documented applicable tests from the repository root, recording commands, revisions, exit statuses and actual test counts. Compare those results with the issue evidence and cited live sources. | Applicable tests run; the issue records commands, revisions, actual results and limitations and labels local, live CI and SonarCloud evidence distinctly. | Missing test execution or results, an omitted limitation, or local results represented as live CI or SonarCloud fails. Inaccessible issue evidence is NOT RUN. |

## Fixtures

None. S2 inspects and executes the implementation's documented tests and their inputs; no implementation interface is assumed in advance.

## Result at the base revision

At `c4436452fbf114cb52967437dc50d8d5b7cf5ba5`, from the repository root, ran in PowerShell:

```powershell
$paths = @('tools/sonar-coverage', 'docs/SONAR-COVERAGE.md'); foreach ($path in $paths) { if (Test-Path -LiteralPath $path) { Write-Output "PRESENT $path" } else { Write-Output "MISSING $path" } }
```

Exit 0; output was `MISSING tools/sonar-coverage` and `MISSING docs/SONAR-COVERAGE.md`. S1 and S3 fail by absence of the required deliverables. S2 and the test-running portion of S4 cannot run at base because the tool and its test instructions do not exist. The issue-evidence portion of S4 was not inspected: this author was instructed not to call `gh` or post comments. No live CI or SonarCloud evidence was checked.

## Gaps

All four acceptance items have rows. The tool's actual command and test interface do not yet exist, so S1, S2 and S4 require the verifier to follow the delivered usage and test instructions; S2 depends on inspecting whether those tests genuinely exercise each case, rather than on a predetermined fixture. Independent comparison against the original Project 18 inventory, live builds, SonarCloud and the eventual issue evidence requires access to those sources; unavailable sources are NOT RUN. The supplied issue body does not enumerate the original 22 projects or their owning issues. `AGENTS.md` was absent at the base revision.
