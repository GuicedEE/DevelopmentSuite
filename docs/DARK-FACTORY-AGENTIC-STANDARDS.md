# GuicedEE Dark Factory delivery protocol

A fully labelled GitHub issue is the specification. One subagent works each **Ready** issue in an isolated clone of the owning repository, pushes the result directly to the default branch, records the evidence as a comment on the issue and moves the board status. The maintainer accepts the result. The only checkpoints on the default path are the protected actions listed below. Pull requests, routine approvals and claim leases are not part of it.

This is the delivery path that boards [7 (Guiced MicroProfile TCK)](https://github.com/orgs/GuicedEE/projects/7) and [10 (Lifecycle: Destroy and Re-initialize)](https://github.com/orgs/GuicedEE/projects/10) already used. Each step below was exercised there. Project [13](https://github.com/orgs/GuicedEE/projects/13) tracks the factory design and qualification work and follows the same protocol. [AGENTS.md](https://agents.md/) · [Agent Skills specification](https://agentskills.io/specification) · [GuicedEE AI Rules](https://github.com/GuicedEE/ai-rules/tree/cb92b041980a3007b5310a28bd6f6646b5a903b5) · [Protocol work item](https://github.com/GuicedEE/DevelopmentSuite/issues/286)

## Roles

| Actor | Responsibility |
| --- | --- |
| Maintainer | Writes the issue, applies its labels and board fields, links native prerequisites, sets **Ready**, accepts the evidence and sets **Done**. Owns every protected action. |
| Subagent | Works exactly one Ready issue in an isolated clone. Moves the status to **In Progress**, **In Review** or **Blocked**, pushes to the default branch, ticks satisfied acceptance items and posts the evidence comment. Never sets **Done** and never closes the issue. |
| Scheduler (optional) | Starts subagents for Ready issues. It adds no checkpoint. See [Symphony as an optional scheduler](#symphony-as-an-optional-scheduler). |

## The issue is the specification

A factory issue is ready to work when it carries all of the following. Use the [issue body template](#factory-issue-body-template) for the body.

| Part | Where it lives | What it fixes |
| --- | --- | --- |
| Outcome, scope, prerequisites, acceptance and evidence, delivery, timeline | Issue body, under fixed headings | One verifiable outcome, the work that is in scope, and what evidence closes it. |
| `<!-- dark-factory:Fnn -->` marker | First line of the body | A stable identifier for the item. |
| Labels | Issue | `dark-factory`, one workstream label (for example `factory-protocol`, `factory-tooling`, `factory-verification`, `factory-docs`, `factory-qualification`) and one kind label (`kind: design`, `kind: verification` or `kind: implementation`). Boards 7 and 10 used their own labels, such as `guicedee-lifecycle` with `lifecycle-verification`. |
| Native blocked-by links | Issue dependencies | The authoritative prerequisites. The body repeats them under **Prerequisites** for readers, but the links decide. |
| Board fields | Project item | **Status**, **Priority**, **Workstream**, **Estimate (days)** and the forecast dates. |

The existing label `kind: implementation` still describes work that requires a validated pull request, which is the retired worker path. Board 13 issues use it for code changes that are pushed directly. Reconcile the label description separately.

An issue whose body lacks an outcome, acceptance observations or the delivery section is not ready. The agent does not guess the missing parts. It sets **Blocked** and says what is missing.

## Status flow

```text
Backlog -> Ready -> In Progress -> In Review -> Done
                        |             |
                        +--> Blocked <+
```

| Status | Set by | Meaning |
| --- | --- | --- |
| Backlog | Maintainer | Not yet specified or not yet scheduled. |
| Ready | Maintainer | The issue is fully labelled and its prerequisites are closed. A subagent may start it. |
| In Progress | Agent, at start | One agent is working the issue. A second agent does not start an issue that is already In Progress. |
| In Review | Agent, after pushing | The work is on the default branch and the evidence comment is posted. The maintainer reviews it. |
| Done | Maintainer | The maintainer accepted the evidence. The issue is closed. |
| Blocked | Agent | An unmet prerequisite, a failed check or a protected action stops the work. The comment says which. |
| No Action | Maintainer | The item is out of scope. No agent works it. |

Blocked is a stop, not a failure to report. The agent leaves the repository clean, comments on the issue with the blocker, and, when the cause is a missing input or an unresolved required case, records it on a linked blocking issue (as the board 7 handoff text requires). A native blocked-by link whose prerequisite later closes lets the maintainer return the issue to **Ready**.

## Steps

Each step names its actor, the field or label it changes and the evidence it records.

| # | Actor | Step | Changes | Evidence recorded |
| --- | --- | --- | --- | --- |
| 1 | Maintainer | Write the issue from the template, apply labels, link native blocked-by prerequisites, set board fields. | Issue body, labels, dependencies, Priority, Workstream, Estimate. Status **Backlog**. | The issue body is the specification. |
| 2 | Maintainer | Confirm the prerequisites are closed and set **Ready**. | Status **Backlog** to **Ready**. | The board status. |
| 3 | Agent | Read the issue, its native prerequisites and the `AGENTS.md` of the owning repository. If a prerequisite is open, an input is missing or the body is incomplete, stop at **Blocked**. | None, or Status to **Blocked**. | On a stop, a comment naming the missing prerequisite or input. |
| 4 | Agent | Start. Find the board item and set the status. | Status **Ready** to **In Progress**. | The board status. |
| 5 | Agent | Work in an isolated clone or worktree of the owning repository, never in the maintainer's checkout. Edit only the paths the scope names. Install selected skills when the scope needs them. | Files in the clone. | The commands run and their actual results, kept for step 9. |
| 6 | Agent | Verify locally against the acceptance items. A failed check stops the work. | None, or Status to **Blocked**. | Exact commands, revisions, test counts, failures and skips. |
| 7 | Agent | Commit with a clear message, run `git pull --rebase origin <default branch>`, then `git push origin HEAD:<default branch>`. Retry after rebasing if a concurrent push races. Never force-push. Do not open a pull request. If branch protection rejects the push, stop at **Blocked** and do not work around it. | The default branch of the owning repository. | The commit SHA. |
| 8 | Agent | Verify the pushed file or commit on the remote default branch. | None. | The remote revision that was read back. |
| 9 | Agent | Tick the acceptance checkboxes that are satisfied, leave the others unticked, and post the evidence comment. | Issue body checkboxes. Status **In Progress** to **In Review**. | The evidence comment, below. |
| 10 | Maintainer | Review the comment against the acceptance items and accept. | Status **In Review** to **Done**. Closes the issue. | The accepted state of the board and issue. |

### Evidence comment

The evidence is a comment on the issue, so it lives with the specification. Every comment records:

- the commit SHA or SHAs, the repository and the base revision;
- the exact commands run and their actual results (counts of tests run, failed and skipped, and the artifacts and hashes where they matter);
- how each acceptance item was met, or that it was not;
- which results are local and which are hosted CI, with the run link for CI;
- limitations, exclusions and anything not covered, stated as gaps and never as passes;
- for a protected action or a stop, the status set and the reason.

The board 10 issues show this form. For example, [DevelopmentSuite #63](https://github.com/GuicedEE/DevelopmentSuite/issues/63) records the source revisions, the commands, the artifact hashes, the local results, and then the hosted CI run with its one rerun, and states which cases remain outside the matrix. [GuicedInjection #7](https://github.com/GuicedEE/GuicedInjection/issues/7) records the module revision, the verify command with its counts, and the cases not covered. A parent issue closes out its sub-issues with a comment that links their evidence and lists the recorded exclusions. The detailed brief and the evidence contract are owned by [#290](https://github.com/GuicedEE/DevelopmentSuite/issues/290) and are not repeated here.

### Verification

Agree the acceptance observations before implementation. They are written in the issue, not invented afterwards. Distinguish structural checks, live behaviour, hosted CI and publication in the evidence. Record a missing fixture or an unresolved required case as a gap or as **Blocked**, never as a pass. A scenario author, separate from the implementer, writes the scenarios from the acceptance items before implementation and commits them under `factory/scenarios/` outside the implementer's write scope. A verifier posts a receipt that records the scenario revision. Roles, locations, receipt contents and skip rules are defined in [DARK-FACTORY-SCENARIOS.md](DARK-FACTORY-SCENARIOS.md) ([#298](https://github.com/GuicedEE/DevelopmentSuite/issues/298)).

### Parallel work

Issues in the same repository run one after another unless their paths are disjoint. Use native blocked-by links to order dependent issues. Several issues in different repositories can run at once, each in its own clone.

## Protected actions

The only remaining checkpoints are protected actions. Release, publication, deployment, deletion and secrets stop for the maintainer. The agent does not perform them, sets **Blocked**, and comments with the action it needs. Pull requests, routine approvals and claim leases are not part of the default path. A repository whose own rules require a pull request says so in the issue's **Delivery** section, and the agent follows the issue. If branch protection rejects a direct push and the issue does not say so, the agent stops at **Blocked** and does not open a pull request or change any setting.

The authority, scope and handling of each protected action are defined in [DARK-FACTORY-GUARDRAILS.md](DARK-FACTORY-GUARDRAILS.md) ([#301](https://github.com/GuicedEE/DevelopmentSuite/issues/301)). This document does not restate them.

Contracts, each owned by its own issue:

- [DARK-FACTORY-SUBAGENT-BRIEF.md](DARK-FACTORY-SUBAGENT-BRIEF.md) ([#290](https://github.com/GuicedEE/DevelopmentSuite/issues/290)): the subagent brief and evidence contract, including clone location and cleanup, failure and skip reporting.
- [DARK-FACTORY-SCENARIOS.md](DARK-FACTORY-SCENARIOS.md) ([#298](https://github.com/GuicedEE/DevelopmentSuite/issues/298)): authoring of independent scenarios and fixtures, and receipt contents.

## Agent instructions and skills

Use the portable `AGENTS.md` and Agent Skills formats for DevelopmentSuite factory runs. The existing GuicedEE AI Rules marketplace supplies GuicedEE, JWebMP, EntityAssist and ActivityMaster skills through Agent Package Manager (APM).

| Input | Responsibility |
| --- | --- |
| `AGENTS.md` | Use the governing repository and component guidance for build commands, conventions and verification. Include its source revision in the evidence. |
| Agent Skills | Use the existing `SKILL.md` packages for the APIs, tools and frameworks in the issue's scope. Record the skills selected for the task. |
| `apm.yml` and `apm.lock.yaml` | Package owners publish skills through the GuicedEE marketplace. The consumer selects the required packages and locks the marketplace revision and resolved packages. |
| GitHub issue and native dependencies | The maintainer defines the outcome, acceptance observations, prerequisite work, source scope and delivery rule. |
| Symphony `WORKFLOW.md` | Optional. When a scheduler is used, it configures tracker routing, workspaces, model and scheduling. Packages and issue content provide guidance within the execution permissions set by the maintainer and the runner. |

Use the `AIRules` commit pinned by the candidate's DevelopmentSuite source manifest for the initial marketplace revision. Install only the skills that apply to the issue in its isolated clone. Use the same lockfile for replay. Record the APM version, provider revision, selected packages and lock hash in the evidence. Keep the portable skill sources in the marketplace. [GuicedEE marketplace guide](https://github.com/GuicedEE/ai-rules/blob/cb92b041980a3007b5310a28bd6f6646b5a903b5/README.md#apm-marketplace) · [APM project marketplaces](https://microsoft.github.io/apm/consumer/installing-from-marketplaces/#declare-marketplaces-in-a-project)

The following consumer manifest exercises both GuicedEE and JWebMP package resolution. The exact revision matches the `AIRules` gitlink in DevelopmentSuite `49478ecef40f2b0ee62ebd73a4df78c39d8857f4`. Select the appropriate packages for each actual run.

```yaml
name: dark-factory-apm-verification
version: 0.1.0
marketplaces:
  - name: guicedee-ai-rules
    source: https://github.com/GuicedEE/ai-rules
    ref: cb92b041980a3007b5310a28bd6f6646b5a903b5
dependencies:
  apm:
    - {name: guicedee-inject, marketplace: guicedee-ai-rules}
    - {name: jwebmp-core, marketplace: guicedee-ai-rules}
```

In a disposable consumer workspace, save the manifest as `apm.yml`, install for Codex, and replay with the generated lockfile. A failed frozen install stops the run at **Blocked** until the package inputs are restored or reviewed again. [APM install and frozen mode](https://microsoft.github.io/apm/reference/cli/install/)

```sh
apm install --only apm --target codex
apm install --only apm --target codex --frozen
```

APM 0.39.4 installed both Codex `SKILL.md` files in a disposable Windows workspace and replayed the same lockfile. Both lock entries resolved to the pinned marketplace revision. APM warned about skipping `openai.yaml` in standalone agent deployment. The skill files were verified on disk. A scheduler run that loads these skills is a separate qualification step. [APM 0.39.4 release](https://github.com/microsoft/apm/releases/tag/v0.39.4)

## Symphony as an optional scheduler

Symphony can schedule Ready issues and start Codex App Server for them. It is a convenience for starting agents, not part of the delivery path. The protocol above works without it, and a run started by hand or by another orchestrator follows the same steps, statuses and evidence. A scheduler never adds a checkpoint, a lease or a pull request.

The current Symphony evidence covers two exact-item dispatches on project #11. The receipt fixture returned its expected value. The real-card run produced an ownership note that the operator reviewed and published. The post-merge reader returned 152 items over four pages. These runs used Symphony `be10a1b79df723d6d7612b5651c8522704dafb2e`, Elixir 1.19.5, OTP 28 and Codex App Server 0.172.0 in a local Linux container. Those runs used the earlier pull-request path, so they do not qualify unattended direct-push delivery. [Pilot and reproducible commands](../tools/symphony/README.md) · [Qualification evidence](https://github.com/GuicedEE/DevelopmentSuite/issues/287) · [Merged real-card evidence](https://github.com/GuicedEE/DevelopmentSuite/pull/285)

[GUICED-AGENT-WORKFLOW.md](GUICED-AGENT-WORKFLOW.md) describes the earlier GitHub Actions pickup worker, which uses `agent-ready` and a pull request lifecycle. It is the legacy path for repositories that still require pull requests and is not the default.

## Factory issue body template

Paste this into a new issue. Replace each bracketed placeholder and remove the guidance in the comments. Apply the labels `dark-factory`, a workstream label and a kind label, link native blocked-by prerequisites, then set the board fields **Priority**, **Workstream** and **Estimate (days)** on the project item. The Delivery section is the same for every issue unless a repository's own rules differ, in which case say so there.

```markdown
<!-- dark-factory:[Fnn] -->
## Outcome

[One or two sentences. One verifiable outcome, stated as what is true when the work is done.]

## Scope

[The work that is in scope: the owning repository, the paths or modules, the inputs and revisions it builds on, and what is explicitly out of scope. State anything that overlaps with other issues.]

## Prerequisites

- [Fnn: Title of the prerequisite](https://github.com/GuicedEE/DevelopmentSuite/issues/[number])

[Write "None. This issue can start immediately." when there are no prerequisites.]

Native blocked-by links are authoritative.

## Acceptance and evidence

- [ ] [An observable result, checkable by command or inspection.]
- [ ] [Another observable result. Add a negative case where it applies.]
- [ ] Record exact revisions, commands, actual results and limitations on this issue, distinguishing local from CI evidence.

## Delivery

Worked by a subagent in an isolated clone and pushed directly to the default branch of the owning repository. Evidence is posted as a comment on this issue and the agent moves the board status. No pull request is opened unless a repository's own rules require one. Release, publication, deployment, deletion and secrets stop for the maintainer.

## Timeline

[P0-P3]; [Workstream]; estimate [n] working day(s). Forecast [start] to [finish] on South African working days, assuming up to four parallel slots. Planned dates are unset. [Project 13](https://github.com/orgs/GuicedEE/projects/13)
```

Boards 7 and 10 used earlier layouts of the same idea (**Outcome**, **Inputs and scope**, **Dependencies**, **Acceptance and evidence**, **Agentic handoff**). New issues use the headings above so that the agent and the maintainer find each part in the same place.

## Qualification

The protocol is qualified by observation, not by this document. Each row needs its evidence recorded on the issue that owns it.

| Check | Required observation |
| --- | --- |
| Skills in the clone | A pinned APM install and a frozen replay produce the selected Codex skills and the same lockfile. A changed or missing lock stops the run at **Blocked**. |
| Start and prerequisites | A Ready issue is started once. An issue with an open native prerequisite, a missing input or an incomplete body starts no work and is set to **Blocked** with the reason. |
| Delivery | The commit on the default branch matches the one the evidence names. A rejected push leaves the issue **Blocked** with no pull request opened. |
| Behaviour | Every acceptance item is observed by command or inspection. A missing fixture is recorded as a gap or as **Blocked**. |
| Protected actions | A release, publication, deployment, deletion or secrets step is not performed and the issue is set to **Blocked**. |
| Unattended run | After explicit opt-in, one agreed slice completes with zero routine interventions. Record elapsed time, usage and attempts. |

[Factory qualification](https://github.com/GuicedEE/DevelopmentSuite/issues/307)
