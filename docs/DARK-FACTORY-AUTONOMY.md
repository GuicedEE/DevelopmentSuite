# Unattended Dark Factory boards

> **Retired on 18 December 2026.** The GuicedEE Python worker on Metatron and the Project 16 monitor and journal are offline. Treat their setup, pickup and recovery instructions below as historical. Do not restart them or assign work to the replacement while it is under development.

Use this checklist with the [board standard](DARK-FACTORY-AGENTIC-STANDARDS.md#new-board-checklist) and [operator guide](DARK-FACTORY-OPERATOR.md). For new GuicedEE boards intended for autonomous delivery, configure independent acceptance from the start. Preserve existing manual, qualification and protected-action policies unless explicitly changed.

## Keep the rules current

When a stall exposes a missing rule, fix the implementation and its regression test, update this checklist, and align affected issue templates, operator instructions and the controller runbook in the same change. Record which revisions reached the installed worker and which behaviours were actually observed. Do not copy project IDs, field option IDs, historical exceptions or machine paths into a new board.

## Project README record

Fill in and publish the following before enabling unattended pickup.

| Decision | Record |
| --- | --- |
| Ownership | Organisation, project number, authorised writer, backup operator, pause control and recovery procedure |
| Enrollment | Expected issue keys, owners, default branches, allowed and read-only paths, repository permissions and exclusions |
| Delivery | Direct push to the existing default branch, isolated clones, maximum parallel jobs and the one controller responsible for status changes |
| Acceptance | Independent reviewer, required checks per workstream, test commands, evidence locations, retention, repair budget and escalation owner |
| Scheduling | Native dependency graph, parallel branches and joins, milestones, capacity, forecast, heartbeat interval and maximum expected wait per stage |
| Operations | Runtime and model routes, CLI resolution, startup and reload instructions, logs, last successful rehearsal and protected manual steps |

## Operational ontology and watchdog

Declare each work item by board, owning repository and issue, work type,
capabilities, authorised handler, native blockers, stage, evidence identity,
last progress, deadline, diagnosis and recovery operation. Use the
[versioned controller policy](https://github.com/GuicedEE/DarkFactoryController/blob/master/metatron/ontology.py).
Register a board adapter, status field, ownership checks and tests before
enabling recovery. Watch membership never grants write authority.

Start with observation thresholds of five minutes for pickup or missed
promotion, 45 for execution, 20 for review and three for pending closure.
Record first observation durably. Re-read the ticket, current claim, branch
and holds as applicable. Never infer an abandoned claim from age. Keep
reconciliation attempts separate from implementation repairs. Reserve before
acting, limit to three per unchanged record, and escalate ambiguity or
exhaustion. Track time to actual successor dispatch. A successful API call
alone does not prove recovery.

### Interrupted implementations

Use durable isolated worktrees. On the first idle post-boot scan, consider
any unfinished dispatch before boot, including repair attempts. Verify the
latest owner marker, attempt, base SHA, worktree identity, scope and current
authority. Require positive reboot evidence. Age or a restarted worker alone
is insufficient. Preserve tracked edits, deletions and nonignored new files
before requeue. Require a digest, a clean next clone and a verified restore
before implementation resumes. Stop on ambiguous ownership or drift. Retain
the original and rerun tests, delivery checks and independent acceptance.

## Build the queue

1. Use real issues. Keep native parent and child relationships for rollups. Add native blocked-by relationships only for actual prerequisites and mirror them in the body. Validate the graph for cycles, missing endpoints and external dependencies. A parent waiting for a child must never block that child.
2. Model independent work as branches. For example, a contract releases storage and telemetry together. The snapshot requires both. Assign nonoverlapping write paths, including shared documentation, migrations and fixtures. Serialize conflicting paths. Reserve a separate integration check for the milestone.
3. Keep unscheduled work in Backlog. Put authorised roots in Ready and dependent work in Blocked. Use Status for scheduling. Do not invent queue labels. Use REST where supported, paginate all results, verify option IDs on the target board and read back mutations. Never interpret a partial response as an empty queue.
4. Register one writer for the board. Configure its issue allowlist, routes, workspaces, snapshot reader, dependency checks, promotion, execution, independent acceptance, closure and repair. Use one scheduling pass with enough parallel slots. A watch entry or a successful preview alone proves none of these steps.
5. Preflight the installed service account. Test the configured executable and fallback with the actual launcher, check access to each repository and project, confirm one active supervisor and verify a pause blocks new claims. Restart only when idle. Confirm the running revision from a fresh startup and an observed claim.

## Review and release of dependants

- Use strict completion for unattended boards. Require **Done** and GitHub closure with reason **completed**. Reconcile a partial transition from the recorded acceptance decision and read back both states. Never treat a cancellation, archived item, manual hold or missing approval as completion. Preserve previously delivered commits across restarts.
- Bind the issue, worker, attempt, base, delivered SHA and remote default-branch verification to one receipt. Preserve the exact command, outer exit code, test counts and per-case results. Retain safe reports and hashes of the tested artifact and test script before removing the clone. Distinguish expected negative cases from a failed suite. Exclude secrets, raw prompts, private payloads and unsanitised logs.
- Separate local tests, hosted CI, SonarCloud analysis, publication and deployment. Wait for applicable checks on the delivered revision. Never demand a post-push result from a pre-push agent. Missing or ambiguous evidence stays unverified. On an evidence gap, recover the report or rerun verification against the same SHA before commissioning code changes.
- A separate reviewer checks the scoped criteria. On approval link child evidence to the parent, set Done, close as completed and refresh dependencies. Promote every newly eligible issue with no hold or previous run. A milestone also needs its own integrated verification.
- On rejection record the finding and SHA. For a correctable implementation defect, feed the finding and previous delivery into a bounded repair attempt. Default to two repairs per distinct finding and six total per ticket. Preserve the count through restarts and deduplicate by revision. Exhausted repairs, protected work and unresolved gates go to Blocked with a specific reason, owner and next action. Never let a rejected marker silently strand work in review.
- Keep deployment, publication, releases, destructive actions, credentials and branch protection under maintainer control. Track these explicitly in the forecast. Unattended implementation does not authorise them.

## Parent acceptance and handoff

Model each milestone explicitly. Record its native children, true blockers,
allowed report path, executor, verifier, required suites and next eligible work.
Require completed children and their verified delivery links before integration.
Verify the parent once on its delivered revision. Delegate checks unavailable
in the sandbox to a qualified host through In Review. Preserve the actual
sandbox result. Genuine defects and protected actions remain distinct.

Recover an interrupted handoff only for an authenticated report-only delivery
bound to the latest attempt and an explicit host verification request.
Respect holds, pauses and subsequent operator intervention. Never infer a pass
from a process exit. Post host evidence before independent review. Recheck
child evidence and blockers before closing. Verify the successor dispatch.
Measure time waiting for pickup, verification and review separately from
implementation time, and track the oldest eligible undelivered handoff.

## Browser and database acceptance

Qualify the actual execution identities separately. A successful host test
does not prove that an isolated implementation process can launch a browser
or receive cross-session database notifications. Keep the agent sandbox
enabled. When these capabilities are unavailable, report the limitation
and hand the tested edits to the executor for host verification. Real
assertion failures still require investigation.

For unattended host acceptance, retry once on the same revision. Compare
sanitised diagnoses including the stage, failure class, fixture location
and last passing marker. Only a repeated classified code or fixture fault
may trigger repair. Recheck ownership, blockers, pause state, In Review
status and current revision before returning to Ready. Include the failing
revision and diagnosis in the repair task. Share the six-repair ceiling with review.
Count matching findings across revisions, including nonconsecutive repeats.
Match host stage, exit, failure class, fixture and last passing functional
marker, ignoring revision IDs and line movement. Compare review findings
by normalised text. A new finding can use the remaining overall budget.
Block on the third matching finding or when a seventh repair would be needed. Block unresolved infrastructure, mixed or unclassified
failures after retry. Require fresh verification and independent acceptance
on the corrected revision. Preserve security controls and assertions.
For licensed components verify rendered widgets with real local assets and
exercise keyboard navigation in the same session.

Use a trusted verifier with fixed commands on the verified default-branch
revision. Never execute issue-supplied commands in a privileged worker.
Use disposable local databases and synthetic users. Verify a second
connection can wake a subscriber after commit, and exercise a real browser
through disconnect, duplicate delivery, expired cursors and revocation.
Require all expected check markers, a successful outer process, artifact
identity, and cleanup before independent acceptance. Bound retries and
record the failing stage. Recover a verified push by checking that revision
again instead of replaying implementation. See the
[Project 16 host procedure](https://github.com/GuicedEE/DarkFactoryController/blob/master/README.md#monitor-host-verification).

## Prove the board before scaling

Use reversible, authorised work or an isolated fixture. Attach receipts to the board record. Check each row independently.

| Exercise | Required observation |
| --- | --- |
| Start and restart | One writer, working CLI, current heartbeat and one claim per attempt. Restart after push reconciles delivery without replaying it. |
| Parallel work | Two independent leaves run together. A conflicting leaf waits. The join waits for both. |
| Review | Independent review sees the actual test results. Pending checks wait. A rejected run reaches repair with the original finding. Repeated failure stops at the budget. |
| Closure | Interrupt between Done and closure. Reconciliation repairs the mismatch and releases the next eligible work exactly once. |
| Pause and recovery | Holds survive restart. Resuming the board preserves active work and does not start a second writer. |
| Closeout | Child evidence is linked, integrated checks are recorded, and every remaining open item has an explicit reason. |

For a stall, inspect the last heartbeat, active process, event log, latest review and live native dependency states before changing a card. Compare the installed worker with the published revision. Identify the last successful transition and verify its successor on GitHub. Record any untested step as pending.

## Host prerequisite recovery

Test a missing capability, corrupt download, changed hold and successful recovery on the intended runner. Map known diagnoses to bounded owner operations. Preserve native blockers and the original SHA. Require fresh host evidence or a matching complete receipt. Unrecognised failures, privileged changes, credentials and missing licensed assets require escalation. Test successor dispatch after closure.

Exercise a new check name, moved failure location, unknown provider, stale receipt and cross-board isolation. Confirm the owner consumes the handoff once and preserves blockers. Require browser evidence for both Grafana states on monitor recovery runs.

When operator evidence is required, explicitly scope any unattended preparation to an offline report. Test that dispatch waits for closed prerequisites and that automated acceptance cannot close the qualification. Live checks and sign-off remain with the operator and maintainer.

For integrated comparisons, retain and post the measured windows and individual phase results per profile, scoped regression counts, required markers and machine-validated artifact digests against the exact delivery. Reject incomplete receipts and unexpected measurement fields before publication.

## Delegated release acceptance

When the maintainer explicitly delegates unattended completion for a particular release, record the host, candidate SHA, authorisation scope, actual staging and production observations, source exclusions and rollback result. Require a pinned, independently verified receipt before automated acceptance of qualification and closeout. Retain native blockers and independent review. An issue label or offline checklist alone never grants deployment authority. Test missing and altered receipts, stable invocation identity, protected journal delivery and successor pickup.

Preserve controlled worksheet assertion markers and the outer exit separately from operational receipts. For scoped access qualification, verify anonymous export denial, grant-specific cursor isolation and a positive delivery control after revocation.
