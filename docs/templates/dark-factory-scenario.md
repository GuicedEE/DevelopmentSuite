# Dark Factory scenario and receipt templates

Three forms. Copy the one you need and replace every bracketed placeholder. Roles, locations and rules are in [DARK-FACTORY-SCENARIOS.md](../DARK-FACTORY-SCENARIOS.md). A filled example is at the end of that document.

| Form | Who fills it | Where it goes |
| --- | --- | --- |
| 1. Scenario | Scenario author | `factory/scenarios/<issue-repo>-<number>/scenario.md` in the owning repository, committed before the implementer starts. |
| 2. Skip comment | Scenario author | A comment on the issue, in place of a scenario. |
| 3. Receipt | Verifier (until #299 lands, the implementer, under the heading Receipt in its evidence comment) | A comment on the issue. |

## 1. Scenario

Write it from the issue's acceptance items alone. Do not read an implementer's branch or diff. Run it once at the base revision before committing. The smallest valid scenario is the header, one row per acceptance item and the gaps line.

```markdown
# Scenario for [owner/repo]#[number]

- Issue: [https://github.com/owner/repo/issues/number]
- Author: [subagent or person]
- Base revision: [full SHA of the owning repository the implementer will start from]
- Issue body read: [UTC date and time, so a later edit to the acceptance items is visible]

| # | Acceptance item (verbatim) | Command or inspection | Success observation | Negative observation |
| --- | --- | --- | --- | --- |
| S1 | [Copy the acceptance item exactly.] | [Exact command with its working directory, or the file and what to inspect.] | [What is seen when it passes: an exit status, a count, a line of output, a file's content.] | [What is seen when it must fail: a bad input rejected, a stale handle unable to write. Or "none applicable".] |
| S2 | [...] | [...] | [...] | [...] |

## Fixtures

[None. Or list each fixture path under `fixtures/`, what it contains, and what produced it. Name any test file the scenario commits outside `factory/scenarios/`, because the brief lists it as read-only.]

## Result at the base revision

[Command run at the base revision and the actual result, for example "S1 fail: file missing, S2 fail: test class not found". For new behaviour a pass here is a defect in the scenario. If it could not be run, say why.]

## Gaps

[Acceptance items with no row, cases the scenario cannot check, fixtures that need infrastructure the author lacks. Or "None".]
```

After committing, comment on the issue:

```text
Scenario: factory/scenarios/[issue-repo]-[number]/ at [scenario-sha] (base [base-sha])
```

An amendment is a new commit by the scenario author, announced the same way, with the reason. It never rewrites the earlier commit.

## 2. Skip comment

Allowed only under a rule in [When a scenario may be skipped](../DARK-FACTORY-SCENARIOS.md#when-a-scenario-may-be-skipped). The maintainer can override it by comment.

```markdown
Scenario: skipped.
Rule: [documentation-only | evidence-only]
Reason: [Why the rule applies, in one or two sentences. State that no code, build file, test, workflow, script or generated output is touched.]
Acceptance items checked directly at verification:
- [Item 1, with the command or inspection, for example `test -f docs/X.md` and `grep -n "## Heading" docs/X.md`.]
- [Item 2.]
Recorded by: [author] at [UTC date and time]. The maintainer may override by comment.
```

## 3. Receipt

Copy values from the tool output. Do not compute, round or summarise counts. An item with no executed observation is `NOT RUN`. A skipped case or a missing fixture is a gap, never a pass.

```markdown
## Receipt: [owner/repo]#[number]

Scenario: [path at scenario-sha, plus any amendment SHAs. Or "skipped" with a link to the skip comment.]
Base revision: [SHA]. Source revision(s): [pushed SHA or SHAs].
Tamper check: `git diff [scenario-sha] [pushed-sha] -- factory/scenarios/[issue-repo]-[number]/` produced [no output | the following output, which is amendment SHA ...].
Where: [local | hosted CI, run link]. Clone: [path or name]. OS and tool versions that affect the result: [for example JDK, Maven, OS].

| Command | Exit | Counts (run / failed / errors / skipped) |
| --- | --- | --- |
| `[exact command]` | [exit status] | [actual counts, or "not applicable"] |

| # | Result | Success observation | Negative observation |
| --- | --- | --- | --- |
| S1 | [PASS, FAIL, NOT RUN or N/A] | [What was actually seen.] | [What was actually seen, or "none applicable".] |
| S2 | [...] | [...] | [...] |

Skips and missing fixtures:
- [Each skipped case, missing fixture or unsupported configuration, with the reason. Or "None".]

Limitations: [What this run does not cover. Local results are not CI results.]
Outcome: [Status set and why, for example "In Review: all rows PASS" or "Blocked: fixture X missing". The status rules are owned by #299.]
```
