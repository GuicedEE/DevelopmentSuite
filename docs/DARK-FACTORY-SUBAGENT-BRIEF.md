# Dark Factory subagent brief and evidence contract

This document fixes what every factory subagent is given and what it returns, so that each run starts from the same inputs and ends with the same evidence. It supports the delivery protocol on [GuicedEE Project 13](https://github.com/orgs/GuicedEE/projects/13) (issue GuicedEE/DevelopmentSuite#290). The steps, statuses, roles and evidence rules are owned by [DARK-FACTORY-AGENTIC-STANDARDS.md](DARK-FACTORY-AGENTIC-STANDARDS.md). The push modes and protected actions are owned by [DARK-FACTORY-GUARDRAILS.md](DARK-FACTORY-GUARDRAILS.md). This document does not restate them. It makes them operational for one run.

A ready-to-fill brief and the exact evidence comment are in [templates/dark-factory-subagent-brief.md](templates/dark-factory-subagent-brief.md).

## 1. The brief

The operator (or a scheduler) writes one brief per issue. The issue stays the specification: the brief points at it and adds only what the run needs and the issue cannot carry. A brief with an empty required field is incomplete, and the agent stops at **Blocked** and names the field.

| Field | Required | Content |
| --- | --- | --- |
| Goal and issue | Yes | Repository, number and URL of the issue, with its one-line outcome. The agent reads it with `gh issue view <n> --repo <owner>/<repo> --comments` and treats the issue's **Outcome**, **Scope** and **Acceptance and evidence** as the specification. |
| Context | Yes | One paragraph: what the issue builds on, what has already landed, and anything the issue body does not say. It never overrides the issue. |
| Owning repository and revision | Yes | Repository, default branch and the base revision (a commit SHA) the work starts from. The agent records the revision it actually cloned and says so if the default branch has moved. |
| Push mode | Yes | One of the modes in the [guardrails table](DARK-FACTORY-GUARDRAILS.md#1-verified-push-authority) for the owning repository, copied with its check date. See the rule below. |
| `AGENTS.md` | Yes | The path of the governing `AGENTS.md` inside the clone, or `none` when the repository has none. The agent reads it before editing and records its revision. |
| Selected skills | Yes | The Agent Skills packages that apply, or `none`. Packages are installed only in the isolated clone, as the protocol's skills section describes. |
| Allowed paths | Yes | The paths the agent may create or edit, as explicit files or globs relative to the clone root. Everything else is read-only. |
| Scenario | Yes | The scenario directory `factory/scenarios/<issue-repo>-<number>/` and the commit that holds it, or the URL of the recorded skip comment. The directory is read-only for the implementer and is never in the allowed paths. An issue with neither starts **Blocked**: the agent reports the missing scenario and does not write one itself. See [DARK-FACTORY-SCENARIOS.md](DARK-FACTORY-SCENARIOS.md). |
| Concurrent briefs | Yes | The other issues running in the same repository and their allowed paths, or `none`. See [section 5](#5-overlapping-writes). |
| Isolated clone | Yes | Where the clone or worktree lives and who removes it. See [Clone location and cleanup](#clone-location-and-cleanup). |
| Board | Yes | The project number and the Status option names to use. The agent resolves identifiers with the commands under [Board identifiers](#board-identifiers). |
| Delivery rules | Yes | The delivery rules in the template, adjusted only for the push mode. |
| Final report | Yes | The fixed form in [section 6](#6-how-a-subagent-ends). |

### Push mode and authorisation

The brief states the push mode from the guardrails table and one of the following consequences.

- **Direct push**: the agent commits, runs `git pull --rebase origin <default branch>` and `git push origin HEAD:<default branch>`.
- **PR required (operator bypass)**: the agent pushes directly only when the brief quotes the maintainer's authorisation for this issue, as a comment on the issue or an instruction recorded in the brief. The guardrails table names DevelopmentSuite as designated for direct push, and BOM and JWebMP/Core as needing the maintainer's say-so on the issue first. Without that authorisation the agent does not push, does not open a pull request and sets **Blocked** with the comment shape in [section 4](#4-blocked-and-protected-actions). If the push is rejected, the same stop applies.
- **Read-only (archived)**: no push is possible. The agent sets **Blocked**.
- **Unverified**: the agent does not push until the operator has re-checked the repository by the steps in the guardrails document. It sets **Blocked** if no check is available.

Never open a pull request or force-push. A legacy PR instruction in an issue does not authorize an alternative delivery path. If direct delivery is rejected, record the rejection on the issue and set **Blocked**.

### Clone location and cleanup

- The agent works in an isolated clone or `git worktree` of the owning repository, in the location the brief names (for example a scratch directory outside the maintainer's checkout). It never edits, builds in or switches branches in the maintainer's checkout, which may hold unrelated uncommitted changes.
- The clone starts from the base revision on the default branch. The agent records `git rev-parse HEAD` at the start and the commit it pushes.
- Skills, dependency caches, build output and logs stay inside the clone or the agent's scratch directory. Nothing under `keys/` or any secret is read, copied or committed, as the guardrails require.
- Cleanup: after the push is verified on the remote and the evidence is posted, the agent checks `git status` is clean and `git log origin/<default branch>..HEAD` is empty, then removes the clone it created. On **Blocked**, the agent leaves no uncommitted edits to production paths and removes the clone, except after a rejected push, where it keeps the clone and its unpushed commit and names the path and commit in the comment so the maintainer can push it. It deletes no branch or repository.

### Board identifiers

The Status field and option identifiers, the project id and the item id are not hard-coded in briefs. They are resolved at the start of the run, because they change when a board is edited. The brief gives the project number and the option names (**In Progress**, **In Review**, **Blocked**).

```sh
# project id (node id) of the board
gh project view <project> --owner GuicedEE --format json --jq .id

# Status field id and its option ids
gh project field-list <project> --owner GuicedEE --format json \
  --jq '.fields[] | select(.name=="Status") | {id, options: [.options[] | {name, id}]}'

# board item id of the issue
gh project item-list <project> --owner GuicedEE --limit 200 --format json \
  --jq '.items[] | select(.content.repository=="<owner>/<repo>" and .content.number==<n>) | .id'

# set the status
gh project item-edit --id <item id> --project-id <project id> \
  --field-id <status field id> --single-select-option-id <option id>
```

If the item is not on the board, or the option name does not exist, the agent stops and reports it. It does not create items or edit board fields other than Status.

## 2. The result

Every run returns the same items, whether it ends **In Review** or **Blocked**. The agent records them on the issue (the evidence comment) and in its final report to the operator.

| Item | Content |
| --- | --- |
| Commit SHAs | The full SHA of each commit pushed, the repository and the branch, and the base revision. `none` when nothing was pushed. The agent confirms each SHA on the remote default branch after the push (for example `git fetch origin` then `git log origin/<default branch> -1` or a file read at that revision). |
| Commands run | The exact commands and their actual results: exit status, counts of tests run, failed and skipped, artifact hashes where they matter, and the output that decides a check. Local results are labelled local. Hosted CI results are labelled with the run link. |
| Evidence comment | One comment on the issue, in the [template form](templates/dark-factory-subagent-brief.md#evidence-comment-template). It states how each acceptance item was met or that it was not. |
| Acceptance boxes | The checkboxes in the issue body that are satisfied are ticked and the others are left unticked. The agent edits the body with `gh issue edit <n> --repo <owner>/<repo> --body-file <file>`, changing only the checkbox markers. |
| Status change | **In Review** after a verified push and a posted comment, or **Blocked** with the reason. Never **Done**. |
| Limitations | Gaps, exclusions, skipped checks, missing fixtures and anything not covered, stated as gaps and never as passes. |

Evidence is honest by construction. A check that was not run is listed under limitations, not omitted. A local result is never presented as CI. A result observed once is not described as repeatable unless it was repeated.

## 3. Failure, skip and missing-fixture reporting

Each case has a fixed reading and a fixed consequence. The comment gives the evidence in every case.

| Case | Definition | Reported as | Consequence |
| --- | --- | --- | --- |
| Failure | A command exits non-zero, a test fails or errors, or an acceptance observation differs from what the issue says. | The command, its exit status, the failing test or output, and the revision. A failure that was fixed inside the allowed paths and then passed on rerun is reported with both runs (as board 10 did for a CI rerun), with the cause if it was found and "no cause found" if not. | A failure the agent cannot fix inside the allowed paths, or that persists after the rerun, ends at **Blocked**. The agent does not weaken a check, delete a test or widen the allowed paths to make it pass. |
| Skip | A test, check or step that was available but not run, or that the tooling skipped. | A count and a reason, next to the run counts. Skips are listed under limitations. | A skip is never a pass. If an acceptance item depends on skipped work, the item stays unticked. |
| Missing fixture | A fixture, service, credential, hardware, toolchain or input that an acceptance item requires is not available in the clone or the environment. | The item, what is missing and where it was looked for. | The item stays unticked. The status is **Blocked** unless the issue itself allows the case to be recorded as an applicability decision or exclusion (board 10 issues did), in which case it is recorded as a stated gap. A credential or secret is never invented or searched for. When the cause is a missing input, the comment also names a linked blocking issue where the protocol requires one. |
| Incomplete or unready issue | The body lacks an outcome, acceptance observations or the delivery section, or a native prerequisite is open. | The missing part or the open prerequisite. | **Blocked** before work starts. The agent does not guess. |
| Out of scope edit | The work needs a path outside the allowed paths. | The path and why it is needed. | **Blocked** with the decision needed. The agent does not edit it. |
| Protected action | The work needs a release, tag, publication, deployment, deletion, secret, settings change or history rewrite, as the guardrails list them. | See [section 4](#4-blocked-and-protected-actions). | **Blocked**. The action is not performed. |
| Rejected push | The remote refuses the push. | The rejection text and the commit that was refused. | **Blocked**. The agent does not force-push, open a pull request or change a setting. |
| Bad push | A pushed commit is wrong. | The bad commit, the revert commit and the branch state. | Fix with a new commit and never force-push, as guardrails section 3 says. |

## 4. Blocked and protected actions

A protected action, a rejected push and an unmet prerequisite are not failures to hide. They are a stop. The agent follows the stop behaviour in the guardrails document (no attempt or workaround, comment, set **Blocked**, stop) and uses this comment shape.

```markdown
## Blocked on #<n>

**Attempted:** <what the agent did or was about to do, with the exact command or step and the revision>
**Stopped by:** <the protected action, rejected push, failed check, missing input or open prerequisite, with the exact rejection or output text>
**Needed:** <the decision or input required, who provides it, and what the agent does next once it arrives>

State of the work: <commits pushed or none; clone path and unpushed commit if kept; acceptance items met and unmet>
Status set: Blocked.
```

The status is **Blocked** in each of these cases: a protected action is required, a push is rejected, the PR-required authorisation is absent, a required acceptance item cannot be observed, or the brief or issue is incomplete. The maintainer returns the issue to **Ready** when the cause is resolved.

## 5. Overlapping writes

Issues in the same repository run one after another unless their paths are disjoint. Two issues run at the same time in one repository only when their allowed paths are disjoint and both briefs declare the other's paths under **Concurrent briefs**. A shared file (an index, a lockfile, a `pom.xml`, a table of contents, a README) is not disjoint, even when the two edits touch different lines.

- Order dependent issues with native blocked-by links, as the protocol says.
- If a brief declares no concurrent briefs, the agent assumes it is the only writer in that repository.
- Issues in different repositories can run at once, each in its own clone.
- If a push races another agent, rebase and retry as the protocol says. If the rebase conflicts, the agent stops, does not resolve a conflict outside its allowed paths and sets **Blocked** with the conflicting files.

## 6. How a subagent ends

The agent ends in one of two states.

- **In Review**: the work is on the default branch, the push is verified on the remote, the satisfied acceptance boxes are ticked and the evidence comment is posted. The agent sets **In Review**.
- **Blocked**: the stop comment is posted and the status is **Blocked**.

The agent never sets **Done** and never closes the issue. The maintainer or authorised independent controller reviews the evidence and accepts. Follow the [unattended evidence rules](DARK-FACTORY-AUTONOMY.md#review-and-release-of-dependants) before clone cleanup. A subagent is finished when the status is set and the final report is returned.

The final report to the operator uses this form and nothing else. It is a pointer to the evidence, not a second copy of it.

```text
Issue: <owner>/<repo>#<n>
Status: In Review | Blocked
Commits: <full SHA> on <repo> <branch>, or none
Files: <paths changed>
Acceptance: <met>/<total> met; unmet: <items or none>
Evidence: <URL of the evidence comment>
Blocked or surprising: <one or two lines, or none>
```

## 7. Worked examples

### Example A: a closed board 10 issue, reproduced in the evidence format

[DevelopmentSuite #63](https://github.com/GuicedEE/DevelopmentSuite/issues/63), "Run the framework reset acceptance matrix on packaged artifacts", closed on board 10 with four evidence comments. The first one, the local packaged acceptance, is reproduced below in the contract's form. Every fact is taken from the recorded comment. Sections the comment did not carry are marked as not recorded rather than filled in.

```markdown
## Evidence for #63

Delivered: local packaged acceptance of the lifecycle reset matrix for JPMS scan, JPMS SPI and Linux x86-64 Native Image SPI.

- Repository and base: GuicedEE/DevelopmentSuite at `0a209985920412a3feda565efa81bf91d79aa7ec`, with Client `e0205353dfdc0ff876745955e14236d099f31661`, Inject `3e6768e2912653598fd1e7e75b080e46e7bb5068` and Vert.x `d61ec6a049ffe5d9d2a53dc8d0434ef26e10c7d0`.
- Commits: none recorded. The comment says the workflow and fixture were in the local change set.
- Evidence type: local. Hosted CI pending.
- Toolchain: Maven 4.0.0-rc-7, GraalVM CE 25.6.5.1+2.1.

### Commands run

    ./mvnw -f tools/lifecycle-reset/pom.xml -Pnative clean package
    bash tools/lifecycle-reset/run.sh jpms scan target/reset/clean-jpms-scan
    bash tools/lifecycle-reset/run.sh jpms spi target/reset/clean-jpms-spi
    bash tools/lifecycle-reset/run.sh native spi target/reset/clean-native

### Results

- Each of the three runs executed configuration A, destroyed the context, exercised an injected asynchronous startup failure and its teardown, then ran configuration B in the same process.
- The injector and Vert.x instance changed. Event-loop threads returned to the zero baseline after every destroy. A duplicate destroy left the cleanup count unchanged.
- Fixture JAR SHA-256 `5a7a62ca943140d9ec339b545524af7168f718618d1d77af3ffe5fc6eb125725`. Native executable SHA-256 `5a2b497a94b6a667f9600981d5f57538a6e8dcf1ecc37a863777e5932647142f`.
- The focused Inject lifecycle suites passed 25 tests.

### Acceptance

Not recorded per item on the board 10 issue. The comment addressed the matrix as a whole.

### Limitations

- Hosted CI and the module-owner acceptance listed under #62 are pending.
- Native scope is SPI. Browser-only targets have a separate lifecycle.

### Status

Not recorded in the comment.
```

The later comments on the same issue show the other parts of the format. The second comment re-ran the matrix after local changes and added the explicit-path finding (a directory-form control compiled but failed at runtime, and the runner uses the complete explicit path), with the native scan configuration stated as outside the supported matrix. The hosted CI comment links [run 48436420350](https://github.com/GuicedEE/DevelopmentSuite/actions/runs/48436420350), names the workflow, the revision (`6bd3869`) and the runner, reports attempt 1 and attempt 2 separately (a `jpms/scan` failure about a second into the pinned runtime build step, passing unchanged on rerun, cause not found), and lists what stays outside the matrix. That is the failure reporting rule in section 3: both runs, no hidden rerun, and "did not find a cause" stated.

[GuicedInjection #7](https://github.com/GuicedEE/GuicedInjection/issues/7) shows the same format for a module: the module revision with its base (`75b973d`, base `89eef6d`), the verify command (`mvn -o -B -ntp verify`) with its counts (57 unit and 3 integration tests, 0 failures), what the new tests cover, a mutation check, the behavioural finding ("no behavioural bug found"), and a **Not covered** line (real classpath discovery of B, native image, hosted CI).

What board 10 did not record, and this contract adds: the commit SHA pushed to the default branch and its remote verification, ticked acceptance boxes, and the status change, in a fixed place in the comment.

### Example B: briefs used for #286 and #301

The two issues were delivered on 10 December 2026 by separate subagents, each given a brief with the same parts: goal and issue pointer, a context paragraph, an isolation instruction, numbered deliverables with owned file paths, delivery rules and a brief final report. The original prompt text was not stored, so the table gives the filled fields as they can be read from the issues and their evidence comments.

| Brief part | #286 | #301 |
| --- | --- | --- |
| Goal and issue pointer | Codify the subagent delivery protocol. GuicedEE/DevelopmentSuite#286. | Define direct-push authority and protected-action guardrails. GuicedEE/DevelopmentSuite#301. |
| Context | Project 13 is reworked around direct push with evidence on the issue and no pull-request checkpoints. The Symphony-based scope is in the issue history. | Same rework. The protocol document links the guardrails by agreed path. Push authority was to be read from the GitHub API, not assumed. |
| Isolation | Isolated worktree of DevelopmentSuite. The maintainer's checkout is not touched. | Same. |
| Base revision | `425f29d` (parent of the delivered commit) | `cac882c` (the #286 commit) |
| Push mode | PR required (operator bypass). Direct push to master authorised for this issue. | Same. |
| Deliverables and owned paths | 1. `docs/DARK-FACTORY-AGENTIC-STANDARDS.md`, rewritten as the delivery protocol. | 1. `docs/DARK-FACTORY-GUARDRAILS.md`: push-mode table per repository, protected actions with stop behaviour, recovery from a bad push, credentials, re-check steps. |
| Delivery rules | Set In Progress before starting. Commit with the co-author line. `git pull --rebase origin master`, then `git push origin HEAD:master`. Never force-push. No pull request. Stop at Blocked on a rejection. Tick satisfied acceptance boxes. Post an evidence comment. Set In Review, never Done. | Same. |
| Result | `cac882cec014bf60305e4f14b581353d1663e32d`, `425f29d..cac882c`, accepted. Verified on origin/master. | `63168f0d936e5007c24935e85a7ab1ae0cf8e5fe` and a follow-up `9fb21d0d301f70473d5746c107947d46bb245786`, verified on origin/master. |
| Acceptance | All met, with the checkbox and In Review step noted as following the brief rather than board 10 precedent. | Four of five met. "Linked from the delivery protocol" left unticked for the #286 agent. |
| Limitations stated | The guardrails link did not resolve until #301 landed. The `kind: implementation` label description conflicts with direct push. No CI. | The API shows rules, not push outcomes. Only the DevelopmentSuite push was made. Tag rulesets and environment protections were not examined. |
| Final report | Commit SHA, files, acceptance met and unmet, anything blocked or surprising. | Same. |

Both pushes went straight to DevelopmentSuite master. The #301 push was accepted with a "Bypassed rule violations" notice, which is why the brief must carry the maintainer's authorisation for a PR-required repository and why a rejection ends at **Blocked** instead of a pull request.
