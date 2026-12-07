# GuicedEE Dark Factory agentic standards

Use the portable `AGENTS.md` and Agent Skills formats for DevelopmentSuite factory runs. The existing GuicedEE AI Rules marketplace supplies GuicedEE, JWebMP, EntityAssist and ActivityMaster skills through Agent Package Manager (APM). GitHub Projects holds the work and its approvals. Symphony schedules the approved work and starts Codex App Server. Project #13 tracks design and qualification, while project #11 is the first trial board. [AGENTS.md](https://agents.md/) · [Agent Skills specification](https://agentskills.io/specification) · [GuicedEE AI Rules](https://github.com/GuicedEE/ai-rules/tree/cb92b041980a3007b5310a28bd6f6646b5a903b5) · [Factory work item](https://github.com/GuicedEE/DevelopmentSuite/issues/286)

## Agent instructions and skills

| Input | Responsibility |
| --- | --- |
| `AGENTS.md` | Use the governing repository and component guidance for build commands, conventions and verification. Include its source revision in the run record. |
| Agent Skills | Use the existing `SKILL.md` packages for the APIs, tools and frameworks in the approved scope. Record the skills selected for the task. |
| `apm.yml` and `apm.lock.yaml` | Package owners publish skills through the GuicedEE marketplace. The consumer selects the required packages and locks the marketplace revision and resolved packages. |
| GitHub issue and native dependencies | The maintainer defines the outcome, acceptance observations, prerequisite work, source scope and authorised handoff. |
| Symphony `WORKFLOW.md` | Configure tracker routing, workspaces, model and scheduling. Packages and issue content provide guidance within the execution permissions set by the maintainer and the runner. |

Use the `AIRules` commit pinned by the candidate's DevelopmentSuite source manifest for the initial marketplace revision. Install only the skills that apply to the slice in its isolated worktree. Use the same lockfile for replay and qualification. Record the APM version, provider revision, selected packages and lock hash in the evidence. Keep the portable skill sources in the marketplace. [GuicedEE marketplace guide](https://github.com/GuicedEE/ai-rules/blob/cb92b041980a3007b5310a28bd6f6646b5a903b5/README.md#apm-marketplace) · [APM project marketplaces](https://microsoft.github.io/apm/consumer/installing-from-marketplaces/#declare-marketplaces-in-a-project)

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

In a disposable consumer workspace, save the manifest as `apm.yml`, install for Codex, and replay with the generated lockfile. A failed frozen install blocks qualification until the approved package inputs are restored or reviewed again. [APM install and frozen mode](https://microsoft.github.io/apm/reference/cli/install/)

```sh
apm install --only apm --target codex
apm install --only apm --target codex --frozen
```

APM 0.39.4 installed both Codex `SKILL.md` files in a disposable Windows workspace and replayed the same lockfile. Both lock entries resolved to the pinned marketplace revision. APM warned about skipping `openai.yaml` in standalone agent deployment. The skill files were verified on disk. A Symphony run that loads these skills is a separate qualification step. [APM 0.39.4 release](https://github.com/microsoft/apm/releases/tag/v0.39.4)

## Admission and execution

- Admit an executable leaf or an explicitly approved set of related leaves with one verifiable outcome. Parent issues roll up progress. Use native issue dependencies and sub-issues to resolve prerequisites. Hold work with inaccessible blockers, cycles, overlapping writes or unavailable fixtures. [Capability graph](https://github.com/GuicedEE/DevelopmentSuite/issues/289)
- The initial pickup scope is an open DevelopmentSuite issue from project #11 under the existing maintainer and repository gate. Use **Ready** with `agent-ready`, or the existing `agent-when-unblocked` opt-in once native prerequisites clear. Recheck authority, eligibility and the exact project item before dispatch. Closed, archived, already claimed and **No Action** cards stay outside pickup. [GuicedEE pickup workflow](GUICED-AGENT-WORKFLOW.md)
- Record the immutable repository commits, submodule pins, allowed paths, toolchain, APM lockfile and independent verification scenario for the run. Unknown source revisions, private-project inputs, unresolved authority and changes outside the approved scope stop at an explicit maintainer decision. Keep execution, tracker access and publication permissions with their respective owners. [Executor contract](https://github.com/GuicedEE/DevelopmentSuite/issues/290) · [Credential lifecycle](https://github.com/GuicedEE/DevelopmentSuite/issues/293)
- Acquire an exclusive issue claim and leases for overlapping writes or scarce fixtures. Create the workspace from the recorded inputs, provision the approved skills, and run Symphony with GPT-6.2 Sol at medium reasoning. Freeze the candidate for verification. Revalidate the claim, permissions and source on retry or restart. [Issue claims](https://github.com/GuicedEE/DevelopmentSuite/issues/297) · [Session recovery](https://github.com/GuicedEE/DevelopmentSuite/issues/296)

## Verification, publication and closure

Agree on acceptance observations before implementation. An independent scenario owner versions fixtures and expected results outside the worker's write scope. The verifier exercises the affected public entry point in a separate workspace against the exact candidate. Record commands, source and scenario revisions, actual counts, success and negative observations, failures, skips and missing fixtures. Distinguish structural checks, live behaviour, hosted CI and publication in the result. [Scenario ownership](https://github.com/GuicedEE/DevelopmentSuite/issues/298) · [Independent verification](https://github.com/GuicedEE/DevelopmentSuite/issues/299)

Use the existing protected DevelopmentSuite PR path for repository changes. Required checks and approvals must apply to the candidate being published and the relevant target head. Use separately authorised publication where another repository requires it. Record the actual published ref and reconcile partial results before retrying. Release and deployment each require distinct authority. [Existing review workflow](GUICED-AGENT-WORKFLOW.md) · [Publication authority](https://github.com/GuicedEE/DevelopmentSuite/issues/301)

Use **In Progress** after a verified claim, **In Review** for the evidence or candidate handoff, and **Blocked** for an unresolved dependency or decision. Mark **Done** and close the issue only when the scoped acceptance is verified and any required publication is confirmed. An evidence-only issue can close with its reviewed result. Record each status transition, actor and reason so repeated reconciliation leaves the same result. [Issue lifecycle](https://github.com/GuicedEE/DevelopmentSuite/issues/303)

## Qualification

| Check | Required observation |
| --- | --- |
| Skills in the worktree | A pinned APM install and a frozen replay produce the selected Codex skills and the same lockfile. A changed or missing lock blocks the planned run. |
| Pickup and dependencies | An approved fixture dispatches once. Unapproved, blocked, private, archived and out-of-scope fixtures start zero workers. Rejected or partial tracker reads hold dispatch. |
| Isolation and recovery | The candidate stays within declared paths and pins. A protected action is denied. A worker restart retains one claim and the previous attempt evidence. |
| Behaviour | The independent verifier exercises every required scenario, rejects an injected failure, and records a missing fixture as blocked. |
| Publication and closure | The recorded candidate matches the published result. Changed heads, denied operations and partial outcomes remain recoverable. Reconciliation causes no duplicate closure or publication. |
| Unattended local run | After explicit opt-in, one agreed slice completes with hosted worker minutes disabled and zero routine interventions. Record elapsed time, usage and attempts. Qualify protected PR approval separately. |

The current Symphony evidence covers two exact-item dispatches on project #11. The receipt fixture returned its expected value. The real-card run produced an ownership note that the operator reviewed and published. The post-merge reader returned 152 items over four pages. These runs used Symphony `be10a1b79df723d6d7612b5651c8522704dafb2e`, Elixir 1.19.5, OTP 28 and Codex App Server 0.172.0 in a local Linux container. Workspace-writing execution with APM, shared claims and automatic closure remain qualification work. [Pilot and reproducible commands](../tools/symphony/README.md) · [Qualification evidence](https://github.com/GuicedEE/DevelopmentSuite/issues/287) · [Merged real-card evidence](https://github.com/GuicedEE/DevelopmentSuite/pull/285)

Before a workspace-writing trial, the maintainer approves the exact item, scope, fixture, scenario owner and handoff. The execution owner confirms capacity and credential renewal. Each additional project or repository needs its own onboarding decision. Keep project #13 in planning until those prerequisites are met. [Factory qualification](https://github.com/GuicedEE/DevelopmentSuite/issues/307)
