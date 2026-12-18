# Dark Factory operator guide

> **Retired on 18 December 2026.** The GuicedEE Python worker on Metatron and the Project 16 monitor and journal are offline. Treat their setup, pickup and recovery instructions below as historical. Do not restart them or assign work to the replacement while it is under development.

Use one writer per project.

### Historical assignments

[Project 13](https://github.com/orgs/GuicedEE/projects/13) uses Metatron for qualification. Keep its public caller manual-only. The factory-paused label alone did not reliably stop automatic runs. The hosted setup below applies to other boards. A private Metatron worker serves separately authorised boards. Never point both at the same queue.

## Retired Metatron board worker

Use the [shared Metatron watch list](https://github.com/GuicedEE/DarkFactoryController/blob/master/README.md#watch-projects-on-metatron) to select enrolled projects. On the host run `python "$env:LOCALAPPDATA\GuicedMetatron\board\watches.py" list` in PowerShell. Replace `list` with `watch 18` or `unwatch 18` to change pickup on the next cycle. The workers skip closed projects automatically. Unwatch also prevents pickup after reopening.

The Windows board supervisor handles 7, 16 and [18](https://github.com/orgs/GuicedEE/projects/18). Project 15 has its own worker and uses the same selection. For Project 18 use the [controller enrollment and recovery instructions](https://github.com/GuicedEE/DarkFactoryController/blob/master/README.md#project-18-on-the-existing-board-worker). Do not dispatch a hosted caller or a second local driver. The separate Project 13 qualification procedure below is for a single documentation trial.

For a new board, first identify the current queue owner. A Ready status alone does not enroll the board. Follow the [board checklist](DARK-FACTORY-AGENTIC-STANDARDS.md#new-board-checklist), review the owning repositories, default branches, issue allowlist, permitted paths, dependency graph and routing policy, then validate the live board. Extend the existing worker with a bounded poll and test isolation, pause and blocker handling. Preview without writes, reload only while idle and verify actual pickup in the ledger and on GitHub. A successful preview alone does not prove delivery.

Project 18 permits four repositories per slice. The reporting work in [Parent #4](https://github.com/GuicedEE/Parent/issues/4) and [Workflows #2](https://github.com/GuicedEE/Workflows/issues/2) precedes [DevelopmentSuite #334](https://github.com/GuicedEE/DevelopmentSuite/issues/334). That reconciliation gates the remaining 17 non-CDI coverage issues. Findings remain independent. All 45 non-CDI issues precede CDI coverage, which precedes CDI findings. In Review does not satisfy prerequisites. Verify the remote default-branch commit and current SonarCloud evidence before accepting work. Never open a pull request.

## Set up an empty board

Use the [unattended board checklist and rehearsal](DARK-FACTORY-AUTONOMY.md) for autonomous operation. Record the acceptance owner and required checks in the board README. The documentation trial below tests one delivery. It does not exercise independent review, repair, parallel scheduling or automatic closure.


1. Create an organisation Projects v2 table. Add Status options Backlog, Ready, In Progress, In Review, Blocked, Done and No Action. Add single-select Workstream and Priority fields (start with Delivery and P1), a numeric Estimate (days), date fields Forecast start and Forecast finish, and display the built-in Repository field.
2. Save an unfiltered table, a board grouped by Status, a Ready table filtered by status, a Blocked table and a roadmap using the forecast dates. Show the native dependencies in the tables.
3. For hosted setup, create a tracking issue in the caller repository for run summaries. In each owning repository create labels dark-factory, factory-tooling and kind: implementation. Give each work issue dark-factory, exactly one factory category and one kind. Reserve factory-paused on the tracking issue to suspend pickup.
4. Start with one reversible documentation issue in Backlog. Specify the outcome, exact file, forbidden changes, test command, expected output and an acceptance checkbox. Under Prerequisites write None or link every dependency and add the same native Blocked by relationships. Add the issue to the project. Fill Workstream, Priority and a positive estimate.
5. Use South African working days. Start after every blocker finishes. Count the start as day one, round fractional estimates up and skip weekends and public holidays. For example, two days from 15 December 2026 finish on 17 December. Keep dependent work Blocked until prerequisites close.

For browser or database work, follow the [host acceptance rules](DARK-FACTORY-AUTONOMY.md#browser-and-database-acceptance).
Prove Chromium startup and cross-session PostgreSQL delivery in the verification account before enabling the queue.
Provision required licensed bundles under the verification account and run a clean checkout.
Rehearse a repeatable fixture failure through Ready and a missing prerequisite through Blocked.
Inspect the per-revision diagnosis and repair history. Rehearse A, B, A, A.
The first three findings should return to Ready and the final A should block.
Also test six distinct repair requests followed by a seventh, which must block.
Replaying the latest SHA must consume no additional attempt. After restoring a host prerequisite,
return the ticket to In Review for the same revision. Never bypass verification to release dependencies.

For each parent, rehearse a clean report delivery, an interrupted report after
a verified push, and a manual hold. Confirm a blocked sandbox capability
reaches host verification without repeating the child work. Check the exact
SHA, command results, all child links, exclusions and independent approval.
Verify the next issue reaches dispatch. For Project 16 see the
[controller procedure](https://github.com/GuicedEE/DarkFactoryController/blob/master/README.md#milestone-acceptance).

## Watchdog operations

Follow the [factory watchdog runbook](https://github.com/GuicedEE/DarkFactoryController/blob/master/README.md#factory-watchdog).
Check the observation timestamp and owner first. Separate true dependencies,
protected actions, missing evidence, CI failures and lost handoffs. For each
new adapter rehearse a dry scan, a successful recovery and a repeated scan
after restart. Verify no duplicate claim, no movement during pause or an
active lease, no closure on partial checks and no mutation outside enrollment.
Treat a stale snapshot or held scan as unknown. Check the supervisor log
before intervening. Never delete retry state to force progress.

For [reboot recovery](https://github.com/GuicedEE/DarkFactoryController/blob/master/README.md#reboot-recovery)
rehearse an interrupted second attempt within a minute of boot. Verify tracked
and untracked file contents, deletions, single dispatch, restored receipt and
acceptance. Test a same-boot claim, branch change, manual hold, stale receipt
and corrupt checkpoint. Keep private recovery files on the host.

## Qualify a new board on Metatron

For a single documentation trial on a provisioned Metatron host, skip the hosted setup below. The work issue doubles as the receipt tracker. Use a private GuicedEE project, a GedMarc-authored issue in GuicedEE/DarkFactoryController and a new file. Projects 7 and 16 have separate workers and are excluded.

The signed-in operator needs Git, Python 3.11+, GitHub CLI access to the project, issues and master, native Codex and Ubuntu WSL with the controller's Freehand setup. Use an empty working directory on Metatron.

~~~powershell
git clone https://github.com/GuicedEE/DarkFactory.git engine
git -C engine checkout --detach ac3404b2b83bea637c1b04b00e3e837e9ea26369
git clone https://github.com/GuicedEE/DarkFactoryController.git controller
git -C controller checkout --detach 4070f7457c7aafb4444855e059c7e4b665a6075e
$env:PYTHONPATH = (Resolve-Path engine).Path
$env:QUAL_CODEX = (Get-Content "$env:LOCALAPPDATA/GuicedMetatron/board/codex.path" -Raw).Trim()
~~~

Use this issue body with a fresh lowercase filename. Keep the opening phrases and final periods for enrollment. Set the three labels and board fields above while the issue is in Backlog.

~~~markdown
## Outcome

Explain how a first-time operator checks that Backlog is idle, Ready permits pickup only after blockers clear, and Done requires remote commit evidence.

## Scope

Create only docs/operations/first-queue.md. Write a short heading and three plain sentences. No links, commands, other files, releases or configuration changes. Use Metatron with independent Freehand review.

## Prerequisites

None.

## Acceptance

- [ ] Start listening before this item becomes Ready.
- [ ] Publish one reviewed file on master. Verify git diff --check HEAD^ HEAD and record the commit and SHA-256 digest.
~~~

Replace NUMBER and ISSUE with the new project and issue numbers. Inspect the local plan before running the final command. Its contents authorize exactly one issue. Keep the plan and its state directory private.

~~~powershell
python -m darkfactory.validate NUMBER --owner GuicedEE
python -m darkfactory.queue NUMBER --owner GuicedEE --json
python controller/metatron/enroll.py NUMBER GuicedEE/DarkFactoryController ISSUE trial.json
Get-Content trial.json
python controller/metatron/qualification.py trial.json
~~~

Wait for the Backlog observation. Within 30 minutes move only this issue to Ready. The listener checks the board every 12 seconds while idle. Watch trial.state/ledger.jsonl for the claim, draft, independent approval, push and Done events. Compare the receipt with master and verify the changed path. The process exits after its enrolled delivery.

Use one plan on one host per issue. A file lock excludes another supervisor on that plan. A PAUSED file inside the state directory stops pickup and the pre-push check. If interrupted, inspect the claim, local candidate and remote before restarting with the same plan. A matching remote commit is reconciled without another push. Investigate a changed tip or partial clone before proceeding. For a controlled recovery test only, add --interrupt-after-push to exit the child after the push and have the supervisor restart it before posting evidence.

## Prepare the hosted caller for other boards

Use Git, authenticated GitHub CLI with project access and Python 3.11 or later. From a checkout of GuicedEE/DarkFactory at the reviewed revision, substitute the new board number, owner, tracking issue, repository and local target checkout below. Run init only for a new caller.

~~~sh
python -m darkfactory adopt init ../REPO --board NUMBER --board-owner OWNER --tracking-issue TRACKER --darkfactory-ref SHA --repo OWNER/REPO --secret-convention guiced-agent
python -m darkfactory adopt check OWNER/REPO
python -m darkfactory.validate NUMBER --owner OWNER
python -m darkfactory.queue NUMBER --owner OWNER
~~~

Commit the generated caller only after reviewing the [adoption checklist](https://github.com/GuicedEE/DarkFactory/blob/master/docs/adopt.md). The maintainer installs the App, grants project and repository permissions, confirms default-branch authority and supplies credentials through Actions. Resolve FAIL and UNKNOWN results. Never paste credentials into an issue. Pin both workflow references to the same reviewed commit.

In factory/plan.json declare the repository push mode and date checked, then key each issue by OWNER/REPO#NUMBER and restrict allowed_paths to its files. Use the [existing plan](../factory/plan.json) as a structural example. In factory/routing.json select available models for author, implementer and repair. Delivery starts disabled. A maintainer reviews permissions and approves the profile before use.

## Run and accept one issue

1. Keep automatic triggers disabled during setup. Run the caller manually with dry-run enabled. Confirm board identity, queue, routing and zero writes. Resolve validation errors and investigate warnings. On Project 13 the separate auth-check input makes a live model request without taking work.
2. With one writer enabled, move the trial issue to Ready. Enable issue events and the schedule for unattended delivery. A status change alone does not emit an issue event. Check the next scheduled run for an actual claim. A green run with no-ready delivered nothing.
3. Check the [independent scenario](DARK-FACTORY-SCENARIOS.md) at its recorded revision or an approved skip. Compare the pushed default-branch commit with the allowed paths. Read the verification receipt and repeat the stated test. Move In Review to Done only when the acceptance evidence matches. Recheck downstream blockers.
4. Preserve run IDs, runner kind, revisions, checks, model, elapsed time, tokens, costs and interventions. For a saved event stream run the following command. Treat missing usage as unknown. Count manual restarts as interventions and separate protected decisions.

~~~sh
python -m darkfactory.ledger build --events run.jsonl --out run.md --strict
~~~

See the [protocol](DARK-FACTORY-AGENTIC-STANDARDS.md), [guardrails](DARK-FACTORY-GUARDRAILS.md), [brief](DARK-FACTORY-SUBAGENT-BRIEF.md) and [ledger format](https://github.com/GuicedEE/DarkFactory/blob/master/docs/ledger.md).

## Recover safely

Pause new claims with factory-paused on the tracking issue. Check the last marker, live job, remote tip and evidence before retrying. Reconcile any push already present. Resume an interrupted attempt only after the previous worker has stopped. For a failed author inspect the scenario directory and comments before raising the total author limit. Stop at the repair limit and document the decision needed. Secrets, releases, publication, deployment and destructive actions stay with the maintainer. Remove the pause only when the queue is safe.

## Project 13 on Metatron

Probe #23 passed after one repair. Probe #24 escalated after two repair attempts were blocked because the required file was outside scope. Probe #25 resumed once after an interruption and suppressed a duplicate commit.

The [run ledger](https://github.com/GuicedEE/DevelopmentSuite/issues/307#issuecomment-7701753508) separates operator actions from model work. The local worker used read-only Codex and independent Freehand review. Run the qualification check in an isolated clone with python factory/qualification/check.py. Keep the deliberately failing candidate off master. For interrupted work verify the approved digest, base and remote head before resuming. Repeating recovery must leave the same commit.

For a read-only check, select board-preview in the [private controller](https://github.com/GuicedEE/DarkFactoryController/actions/workflows/dark-factory.yml). Inspect the [VM verification](https://github.com/GuicedEE/DarkFactoryController/actions/runs/49305685365) for guest isolation, queue and dispatch counts. An empty runner list between jobs is expected. Keep the private group restricted to the controller. See the [triage guide](https://github.com/GuicedEE/DarkFactoryController/blob/master/docs/operations/triage.md).

The [Project 13 pickup test](https://github.com/GuicedEE/DarkFactory/issues/27) observed Backlog before Ready, then delivered one commit. After a deliberate post-push exit, the replacement process matched the remote tip, posted one receipt and closed the issue. A further replay found Done. The [fresh-board trial](https://github.com/orgs/GuicedEE/projects/17) repeated the documented setup from an empty project and [delivered one guide](https://github.com/GuicedEE/DarkFactoryController/issues/2) without action after Ready.

The worker is scoped to a single enrollment and runs on a signed-in Metatron host. It does not replace the continuously installed consumers. Leave the protected release Blocked. Symphony remains optional.

## Host prerequisite recovery

Inspect the installed watchdog/PROJECT.json for missing capabilities, attempts and escalation. For Project 16, grafana-loopback uses a pinned per-user archive for comparison, recovery and milestone checks. Check the receipt for upgrade26.grafana_query and cleanup. Confirm Grafana has stopped. If recovery exhausts its budget, inspect disk space, download access and the vendor digest before retrying.

Use the controller runbook to map trusted checks per repository in watchdog/capabilities.json. Inspect the matching diagnosis and ready receipt under the board host directory. A ready receipt confirms provisioning only. Verify the owner reruns checks before allowing closure.

When operator evidence is required, explicitly scope any unattended preparation to an offline report. Test that dispatch waits for closed prerequisites and that automated acceptance cannot close the qualification. Live checks and sign-off remain with the operator and maintainer.

For integrated comparisons, retain and post the measured windows and individual phase results per profile, scoped regression counts, required markers and machine-validated artifact digests against the exact delivery. Reject incomplete receipts and unexpected measurement fields before publication.

## Delegated release acceptance

When the maintainer explicitly delegates unattended completion for a particular release, record the host, candidate SHA, authorisation scope, actual staging and production observations, source exclusions and rollback result. Require a pinned, independently verified receipt before automated acceptance of qualification and closeout. Retain native blockers and independent review. An issue label or offline checklist alone never grants deployment authority. Test missing and altered receipts, stable invocation identity, protected journal delivery and successor pickup.

Preserve controlled worksheet assertion markers and the outer exit separately from operational receipts. For scoped access qualification, verify anonymous export denial, grant-specific cursor isolation and a positive delivery control after revocation.
