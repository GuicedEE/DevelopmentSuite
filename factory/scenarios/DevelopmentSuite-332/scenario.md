# Scenario for GuicedEE/DevelopmentSuite#332

- Issue: https://github.com/GuicedEE/DevelopmentSuite/issues/332
- Author: Codex, scenario-author subagent
- Base revision: 01711c9e3b6ad8cd4a42e86da0f49d5173c45df3
- Issue body read: 2026-12-10 22:01:39 UTC

All commands below run from the root of the isolated DevelopmentSuite clone. Inspections are semantic: a search match alone is not a pass.

| # | Acceptance item (verbatim) | Command or inspection | Success observation | Negative observation |
| --- | --- | --- | --- | --- |
| S1 | The protocol states the promotion rule, the In Review scheduling rule with --strict-done, and token usage reporting, consistent with docs/orchestrate.md. | Inspect `docs/DARK-FACTORY-AGENTIC-STANDARDS.md`, including the status flow, steps and executor evidence. Use the S1 command below to locate relevant passages. | The protocol says the orchestrator promotes never-run Blocked issues once prerequisites are satisfied; In Review satisfies scheduling dependencies by default, while `--strict-done` requires Done; executors report token usage. Compare with the applicable `docs/orchestrate.md` when available, and check that no conflicting protocol text remains. | Any rule is missing, contradictory, or inconsistent with the referenced orchestrator documentation. |
| S2 | The guardrails table has a verified DarkFactory row with the check date. | Inspect the table in `docs/DARK-FACTORY-GUARDRAILS.md`; run the S2 commands below and inspect the issue evidence for the original dated API results. | A `GuicedEE/DarkFactory` row records its default branch, observed protection, push mode and check date, supported by actual API results for that date. Compare with current API results, accounting explicitly for any later changes. If the default branch is no longer `master`, repeat the branch-specific API calls using the returned branch; inspect details of any returned rulesets. | Missing row/date, unsupported protection or push mode, or an inaccessible API reported as verified. A 403 is not evidence of no protection. |
| S3 | The guardrails record the App bypass on the two DevelopmentSuite rulesets with the revert steps, and say Actions is the default runtime. | Inspect `docs/DARK-FACTORY-GUARDRAILS.md`, `docs/GUICED-AGENT-WORKFLOW.md` and `docs/DARK-FACTORY-AGENTIC-STANDARDS.md`; use the S3 command below to locate relevant passages. | The 10 Dec 2026 decision identifies `guiced-agent-automation` App id 6007437 as an `always` bypass actor on `Guiced PR approvals` (28472905) and `Guiced PR checks and conversations` (28468537); `master` (10006890) has no bypass and blocks force-push and deletion. Revert steps remove that App actor from both PR rulesets. The workflow replaces the old advice to keep the App out of the bypass list with the exception and revert steps. The guardrails state that GitHub Actions is the default runtime for adopting repositories. The docs state that issues drive work and the AI pushes directly to master under this exception, without contradictory default-path claims. | Missing, wrong or contradictory bypass, revert, direct-push or runtime information; old advice still presented as the current rule. |
| S4 | No other files change. | Run the S4 commands below and inspect the names and statuses. | Compared with the stated base, only the three scoped docs and the independently authored `factory/scenarios/DevelopmentSuite-332/` delivery appear. Also inspect untracked paths; the scenario directory is an authorized separate delivery, not an implementer change. | Any other changed or untracked path, including a code, test, build, workflow, script or generated-output file. |
| S5 | Record exact revisions, commands, actual results and limitations on this issue, distinguishing local from CI evidence. | After the implementer's evidence is posted, run `gh issue view 332 --repo GuicedEE/DevelopmentSuite --comments` and inspect that evidence. | The issue records exact relevant revisions and commands, actual results and limitations, and identifies which evidence is local and which is CI; any unavailable CI is explicitly identified rather than implied to have run. | Evidence absent, incomplete, or local and CI results conflated. Before the evidence is posted this row cannot pass. |

Commands for S1:

```sh
rg -n -i -C 3 -- 'blocked|ready|in review|strict.done|token|executor' docs/DARK-FACTORY-AGENTIC-STANDARDS.md
```

Commands for S2 (run separately, recording each exit status):

```sh
rg -n 'GuicedEE/DarkFactory' docs/DARK-FACTORY-GUARDRAILS.md
gh api repos/GuicedEE/DarkFactory --jq '{default_branch: .default_branch, archived: .archived}'
gh api repos/GuicedEE/DarkFactory/branches/master/protection
gh api repos/GuicedEE/DarkFactory/rulesets --jq '.[] | {id,name,enforcement}'
gh api repos/GuicedEE/DarkFactory/rules/branches/master --jq '.[] | {type,source,source_type}'
gh issue view 332 --repo GuicedEE/DevelopmentSuite --comments
```

Commands for S3:

```sh
rg -n -i -C 2 -- 'bypass|github actions|ruleset|revert|issues.*pull requests' docs/DARK-FACTORY-GUARDRAILS.md docs/GUICED-AGENT-WORKFLOW.md docs/DARK-FACTORY-AGENTIC-STANDARDS.md
```

Commands for S4:

```sh
git diff --name-status 01711c9e3b6ad8cd4a42e86da0f49d5173c45df3
git ls-files --others --exclude-standard
```

## Fixtures

None.

## Result at the base revision

Ran the S1–S5 inspections and commands above locally at `01711c9e3b6ad8cd4a42e86da0f49d5173c45df3`, before creating this scenario. S1: **FAIL**, the protocol lacks the promotion, `--strict-done`, and executor token-reporting rules; the referenced `docs/orchestrate.md` is absent from this repository. S2: **FAIL**, `rg` exited 1 with no DarkFactory row. The repository API exited 0 with `master` and `archived: false`; the classic-protection API exited 1 with HTTP 403; rulesets and effective branch rules calls exited 0 with no output. The protection result is **not verified**. S3: **FAIL**, the App bypass and its revert steps are absent, and the workflow still advises keeping the App out of the bypass list; the default runtime is not stated as required. S4: **PASS at base**, both commands exited 0 with no output; this pre-change pass proves nothing about the eventual implementation. S5: **FAIL**, the issue comments available at this time contain no implementer evidence; no implementer has run. The searches for S1 and S3 exited 0, but their matches do not meet the semantic observations.

## Gaps

- S1: `docs/orchestrate.md` is not present at the base in this repository. Consistency with that document cannot be checked in this scenario-author run; the verifier needs the applicable document and revision to complete that comparison. This scenario does not run the orchestrator.
- S2: classic protection could not be verified because the API returned 403. A suitably authorized reader must obtain and record that result; an empty ruleset or effective-rules response does not establish the classic-protection state. The dated observation may differ from a later recheck.
- S4: a diff from the base shows the resulting tree, not changes subsequently reverted; untracked ignored files are not reported. S5 requires evidence to be posted after implementation and therefore cannot pass before then.
