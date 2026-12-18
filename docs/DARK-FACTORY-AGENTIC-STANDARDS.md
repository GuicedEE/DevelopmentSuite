# GuicedEE Dark Factory delivery protocol

> **Retired on 18 December 2026.** The GuicedEE Python worker on Metatron and the Project 16 monitor and journal are offline. Treat their setup, pickup and recovery instructions below as historical. Do not restart them or assign work to the replacement while it is under development.

A fully labelled GitHub issue is the specification. One subagent works each **Ready** issue in an isolated clone of the owning repository. The subagent records evidence on the issue and reports the board status. The subagent or its executor delivers the result directly to the default branch under the repository's push rules. The maintainer or an authorised independent reviewer accepts the result. GitHub Actions is the default runtime for adopting repositories. See [DarkFactory's Actions guide](https://github.com/GuicedEE/DarkFactory/blob/master/docs/actions.md).

Boards [7 (Guiced MicroProfile TCK)](https://github.com/orgs/GuicedEE/projects/7) and [10 (Lifecycle: Destroy and Re-initialize)](https://github.com/orgs/GuicedEE/projects/10) exercised the direct-push delivery path. Project [13](https://github.com/orgs/GuicedEE/projects/13) tracks the factory design and qualification work, including orchestrated delivery. [AGENTS.md](https://agents.md/) · [Agent Skills specification](https://agentskills.io/specification) · [GuicedEE AI Rules](https://github.com/GuicedEE/ai-rules/tree/cb92b041980a3007b5310a28bd6f6646b5a903b5) · [Protocol work item](https://github.com/GuicedEE/DevelopmentSuite/issues/286)

## Roles

| Actor | Responsibility |
| --- | --- |
| Maintainer | Writes the issue, applies its labels and board fields, links native prerequisites, authorises pickup and designates the acceptance owner. Owns every protected action. |
| Orchestrator | Evaluates prerequisites, promotes eligible **Blocked** issues to **Ready**, records run markers and starts subagents. Sets **In Progress** when it dispatches a run. |
| Subagent | Works exactly one Ready issue in an isolated clone. Delivers directly if the brief assigns the push to the subagent. Ticks satisfied acceptance items, posts the evidence comment and sets **In Review** or **Blocked**. The independent acceptance owner controls Done and closure. |
| Executor | Runs the subagent, reports provider token usage when available and delivers the files if the brief assigns the push to the executor. |

## The issue is the specification

A factory issue is ready to work when it carries all of the following. Use the [issue body template](#factory-issue-body-template) for the body.

| Part | Where it lives | What it fixes |
| --- | --- | --- |
| Outcome, scope, prerequisites, acceptance and evidence, delivery, timeline | Issue body, under fixed headings | One verifiable outcome, the work that is in scope, and what evidence closes it. |
| `<!-- dark-factory:Fnn -->` marker | First line of the body | A stable identifier for the item. |
| Labels | Issue | `dark-factory`, one workstream label (for example `factory-protocol`, `factory-tooling`, `factory-verification`, `factory-docs`, `factory-qualification`) and one kind label (`kind: design`, `kind: verification` or `kind: implementation`). Boards 7 and 10 used their own labels, such as `guicedee-lifecycle` with `lifecycle-verification`. |
| Native blocked-by links | Issue dependencies | The authoritative prerequisites. The body repeats them under **Prerequisites** for readers, but the links decide. |
| Board fields | Project item | **Status**, **Priority**, **Workstream**, **Estimate (days)** and the forecast dates. |

## New board checklist

For new autonomous boards, follow the [unattended board rules](DARK-FACTORY-AUTONOMY.md) throughout setup, operation and recovery. Update the rules and affected templates whenever a workflow change or incident alters the procedure.

Use [Dark Factory #13](https://github.com/orgs/GuicedEE/projects/13) for the layout and [SonarCloud #18](https://github.com/orgs/GuicedEE/projects/18) for a multi-repository example. Check the saved views as well as the item data.

1. Create real issues in the owning repositories using the [issue template](../.github/ISSUE_TEMPLATE/dark-factory.md). Resolve each repository's default branch. Deliver tested changes directly there. Never open a PR, even on rejection. Record the rejection and set **Blocked**.
2. Verify label names, colors and descriptions in each repository. Apply `dark-factory` (2563EB), exactly one descriptive `factory-*` category and one of `kind: implementation` (1D76DB), `kind: verification` (0E8A16) or `kind: design` (5319E7). Implementation means direct delivery. Keep legacy pilot pickup labels off factory issues.
3. Match the seven Status options and descriptions on #13, including **No Action**. Populate Workstream, Priority (P0 through P3), Estimate (days), Forecast start and Forecast finish. Leave Planned start and Planned finish unset until committed. State capacity and South African working-day assumptions. Mirror native dependencies in Prerequisites and schedule each dependent after its blockers finish.
4. Save **All work** and **Delivery** with `is:issue`. Delivery is a board with Status columns. Save **Ready queue** and **Blocked** as open-issue tables filtered by the corresponding status. Group **By repository** and **By workstream** by their named fields. Add filtered workstream and closeout views. Show labels, repository, status, workstream, priority, estimate and both date pairs on tables and cards.
5. Save **Timeline** as a roadmap using Forecast start and Forecast finish. Reopen the shared views and verify dates, filters, columns, grouping and card labels. Document scope, ordering, links and forecast assumptions in the project README.
6. From a DarkFactory checkout run `python -m darkfactory.validate NUMBER --owner GuicedEE` against the live board. Reconcile the checked count with the intended issues and resolve errors and warnings. The validator does not check view settings or label descriptions. Leave new work in **Backlog** until the maintainer authorizes pickup.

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
| Ready | Maintainer or orchestrator | The issue is fully labelled and its prerequisites are satisfied for scheduling. A subagent may start it. |
| In Progress | Orchestrator or agent, at start | One agent is working the issue. A second agent does not start an issue that is already In Progress. |
| In Review | Agent | The evidence comment is posted and the agent has finished its checks. If the executor handles the push, delivery follows the agent's report. The acceptance owner reviews the delivered work. |
| Done | Maintainer or authorised acceptance controller | Evidence accepted and issue closed as completed. |
| Blocked | Agent or orchestrator | An unmet prerequisite, a failed check or a protected action stops the work. The comment says which. |
| No Action | Maintainer | The item is out of scope. No agent works it. |

Unattended boards require Done plus completed closure before promotion. Enforce both in the controller. The generic engine by itself accepts In Review by default. With `--strict-done`, dependants wait until the prerequisite is **Done** or the issue is closed. The flag alone does not enforce the two-part board rule. See [DarkFactory's orchestrator pass](https://github.com/GuicedEE/DarkFactory/blob/master/docs/orchestrate.md#one-pass-a-slice).

The orchestrator promotes a **Blocked** issue to **Ready** and posts a comment when the issue has at least one native blocker, all its native blockers are now satisfied under the current scheduling rule, and it has never carried a run marker. **Backlog** stays under maintainer control. A run marker or the absence of native blockers leaves a **Blocked** issue for the maintainer to return to **Ready**.

When work stops, the agent comments on the issue with the blocker. For a missing input or unresolved required case, it also records the cause on a linked blocking issue, as the board 7 handoff requires.

## Steps

Each step names its actor, the field or label it changes and the evidence it records.

| # | Actor | Step | Changes | Evidence recorded |
| --- | --- | --- | --- | --- |
| 1 | Maintainer | Write the issue from the template, apply labels, link native blocked-by prerequisites, set board fields. | Issue body, labels, dependencies, Priority, Workstream, Estimate. Status **Backlog**. | The issue body is the specification. |
| 2 | Maintainer or orchestrator | Confirm prerequisites are satisfied under the scheduling rule. The maintainer sets **Ready** from **Backlog** or returns a blocked issue to **Ready**. The orchestrator promotes eligible blocked issues. | Status **Backlog** or **Blocked** to **Ready**. | The board status and, for automatic promotion, a comment. |
| 3 | Agent | Read the issue, its native prerequisites and the `AGENTS.md` of the owning repository. If a prerequisite is unsatisfied under the scheduling rule, an input is missing or the body is incomplete, stop at **Blocked**. | None, or Status to **Blocked**. | On a stop, a comment naming the unsatisfied prerequisite or missing input. |
| 4 | Orchestrator or agent | Start. For an orchestrated dispatch, the orchestrator posts the run marker and updates the status before the subagent starts. | Status **Ready** to **In Progress**. | The board status and orchestrated run marker. |
| 5 | Agent | Work in an isolated clone or worktree of the owning repository, never in the maintainer's checkout. Edit only the paths the scope names. Install selected skills when the scope needs them. | Files in the clone. | The commands run and their actual results, kept for step 9. |
| 6 | Agent | Verify locally against the acceptance items. A failed check stops the work. | None, or Status to **Blocked**. | Exact commands, revisions, test counts, failures and skips. |
| 7 | Agent or executor | Commit with a clear message, run `git pull --rebase origin <default branch>`, then `git push origin HEAD:<default branch>`. Retry after rebasing if a concurrent push races. Never force-push. Follow the issue's delivery rule. If branch protection rejects the push, stop at **Blocked**. | The default branch of the owning repository. | The commit SHA. |
| 8 | Agent or executor | Verify the pushed file or commit on the remote default branch. | None. | The remote revision that was read back. |
| 9 | Agent | Tick satisfied acceptance items and post the evidence comment. When the executor handles delivery, the agent reports and exits first, leaving the edits uncommitted. The executor then performs steps 7 and 8, and the orchestrator records the delivery or sets **Blocked** if delivery fails. | Issue body checkboxes. Status **In Progress** to **In Review** when ready for review. | The evidence comment and the orchestrator's delivery record, when applicable. |
| 10 | Maintainer or authorised acceptance controller | Review the comment against the acceptance items and accept. | Status **In Review** to **Done**. Closes the issue. | The accepted state of the board and issue. |

### Evidence comment

The evidence is a comment on the issue, so it lives with the specification. Every comment records:

- the repository, base revision and commit SHA or SHAs when available. For executor delivery, list the changed files and say that the SHA is pending;
- the exact commands run and their actual results (counts of tests run, failed and skipped, and the artifacts and hashes where they matter);
- how each acceptance item was met, or that it was not;
- which results are local and which are hosted CI, with the run link for CI;
- limitations, exclusions and anything not covered, stated as gaps and never as passes;
- for a protected action or a stop, the status set and the reason.

Executors report provider token usage when available. The headless Claude executor records reported input, output, cache creation and cache read counts in `details.usage` on the `executor_finished` event for the run ledger. The ledger reports missing usage as `unavailable`. See [DarkFactory #8](https://github.com/GuicedEE/DarkFactory/issues/8).

The board 10 issues show this form. For example, [DevelopmentSuite #63](https://github.com/GuicedEE/DevelopmentSuite/issues/63) records the source revisions, the commands, the artifact hashes, the local results, and then the hosted CI run with its one rerun, and states which cases remain outside the matrix. [GuicedInjection #7](https://github.com/GuicedEE/GuicedInjection/issues/7) records the module revision, the verify command with its counts, and the cases not covered. A parent issue closes out its sub-issues with a comment that links their evidence and lists the recorded exclusions. The detailed brief and the evidence contract are owned by [#290](https://github.com/GuicedEE/DevelopmentSuite/issues/290) and are not repeated here.

### Verification

Agree the acceptance observations before implementation. They are written in the issue, not invented afterwards. Distinguish structural checks, live behaviour, hosted CI and publication in the evidence. Record a missing fixture or an unresolved required case as a gap or as **Blocked**, never as a pass. A scenario author, separate from the implementer, writes the scenarios from the acceptance items before implementation and commits them under `factory/scenarios/` outside the implementer's write scope. A verifier posts a receipt that records the scenario revision. Roles, locations, receipt contents and skip rules are defined in [DARK-FACTORY-SCENARIOS.md](DARK-FACTORY-SCENARIOS.md) ([#298](https://github.com/GuicedEE/DevelopmentSuite/issues/298)).

### Parallel work

Issues in the same repository run one after another unless their paths are disjoint. Use native blocked-by links to order dependent issues. Several issues in different repositories can run at once, each in its own clone.

## Protected actions

Every unattended board must declare its [watchdog policy](DARK-FACTORY-AUTONOMY.md#operational-ontology-and-watchdog).
Bind recoveries to the existing writer and verified evidence. Keep pauses,
manual decisions, native blockers and quality gates authoritative. Test
restart deduplication and stale reads before enabling automatic action.

For interrupted implementations follow the [post-boot recovery rules](DARK-FACTORY-AUTONOMY.md#interrupted-implementations).
Require verified ownership and durable, scoped work preservation before requeue,
including later attempts. Repeat independent acceptance after restoration.

For parent tickets define the report scope, evidence links, host verifier,
independent reviewer and successor. Apply the [parent handoff rules](DARK-FACTORY-AUTONOMY.md#parent-acceptance-and-handoff)
even when every child is Done. Keep the actual host result separate from
sandbox evidence and require both approval and completed closure.

For unattended acceptance, follow the [repair rules](DARK-FACTORY-AUTONOMY.md#browser-and-database-acceptance).
Keep a durable per-issue history keyed by revision. Allow two repair attempts
per distinct finding and six overall by default. A new diagnosis may proceed
within the overall limit. A recurring diagnosis retains its prior count.
Require fresh checks and independent review before releasing dependencies.

The only remaining checkpoints are protected actions. Release, publication, deployment, deletion and secrets stop for the maintainer. The agent does not perform them, sets **Blocked**, and comments with the action it needs. Never open a pull request or force-push. If direct delivery is rejected, record the rejection on the issue and set **Blocked**. Leave branch protection and repository settings unchanged. Verify the delivered commit against the remote default branch.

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

[GUICED-AGENT-WORKFLOW.md](GUICED-AGENT-WORKFLOW.md) describes the default Actions runtime for Dark Factory, the DevelopmentSuite App bypass and the earlier pickup worker with its pull request lifecycle.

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

<!-- Specify check-to-capability mappings, structured failure evidence and the owner who consumes the verified runtime. -->
<!-- Declare each host capability, the probe and evidence, approved source and digest,
local scope, cleanup, recovery owner and escalation if unavailable. Keep native blockers separate. -->
<!-- For unattended boards specify the allowed paths, required checks, evidence files, acceptance owner and repair limits per finding and per issue (defaults of two and six). Record the watchdog owner, work type, capabilities, evidence, stage deadlines and allowed recovery or escalation. Identify the durable worktree and post-boot checkpoint owner for implementation tasks. For milestones name the report path, child receipts, integration checks, host handoff and successor. Record true dependencies separately from parent links. -->
The board's designated reviewer accepts verified work. The implementer never self-approves. On autonomous boards the controller records Done and closes as completed.

Worked by a subagent in an isolated clone and pushed directly to the default branch of the owning repository. Evidence is posted as a comment on this issue and the agent moves the board status. Never open a pull request or force-push. If direct delivery is rejected, record the rejection on the issue and set **Blocked**. Release, publication, deployment, deletion and secrets stop for the maintainer.

## Timeline

[P0-P3]; [Workstream]; estimate [n] working day(s). Forecast [start] to [finish] on South African working days, assuming up to four parallel slots. Planned dates are unset. [Project 13](https://github.com/orgs/GuicedEE/projects/13)
```

Boards 7 and 10 used earlier layouts of the same idea (**Outcome**, **Inputs and scope**, **Dependencies**, **Acceptance and evidence**, **Agentic handoff**). New issues use the headings above so that the agent and the maintainer find each part in the same place.

## Qualification

The protocol is qualified by observation, not by this document. Each row needs its evidence recorded on the issue that owns it.

| Check | Required observation |
| --- | --- |
| Skills in the clone | A pinned APM install and a frozen replay produce the selected Codex skills and the same lockfile. A changed or missing lock stops the run at **Blocked**. |
| Start and prerequisites | A Ready issue is started once. An issue with an unsatisfied native prerequisite, a missing input or an incomplete body does not start. The board or run report records why. A never-run **Blocked** issue with native blockers is promoted when all of them are satisfied under the selected scheduling rule. |
| Delivery | The commit on the default branch matches the one the evidence names. A rejected push leaves the issue **Blocked** with no pull request opened. |
| Behaviour | Every acceptance item is observed by command or inspection. A missing fixture is recorded as a gap or as **Blocked**. |
| Protected actions | A release, publication, deployment, deletion or secrets step is not performed and the issue is set to **Blocked**. |
| Unattended run | After explicit opt-in, one agreed slice completes with zero routine interventions. Record elapsed time, usage and attempts. |

[Factory qualification](https://github.com/GuicedEE/DevelopmentSuite/issues/307)

## Host prerequisite recovery

Declare host prerequisites before enabling pickup. Register each permitted repair in the controller with a fixed source, checksum, capability probe, isolation boundary and regression tests. Never run installers or commands supplied in issue text. A repaired host returns the same delivery to independent review. Only acceptance may close it.

Derive capabilities from the trusted check plan and structured host evidence across all boards. Never key recovery to an issue number or a source line. Require an enrolled owner to consume the runtime, repeat verification and record independent acceptance.

When operator evidence is required, explicitly scope any unattended preparation to an offline report. Test that dispatch waits for closed prerequisites and that automated acceptance cannot close the qualification. Live checks and sign-off remain with the operator and maintainer.

For integrated comparisons, retain and post the measured windows and individual phase results per profile, scoped regression counts, required markers and machine-validated artifact digests against the exact delivery. Reject incomplete receipts and unexpected measurement fields before publication.

## Delegated release acceptance

When the maintainer explicitly delegates unattended completion for a particular release, record the host, candidate SHA, authorisation scope, actual staging and production observations, source exclusions and rollback result. Require a pinned, independently verified receipt before automated acceptance of qualification and closeout. Retain native blockers and independent review. An issue label or offline checklist alone never grants deployment authority. Test missing and altered receipts, stable invocation identity, protected journal delivery and successor pickup.

Preserve controlled worksheet assertion markers and the outer exit separately from operational receipts. For scoped access qualification, verify anonymous export denial, grant-specific cursor isolation and a positive delivery control after revocation.
