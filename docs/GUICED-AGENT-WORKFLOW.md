# GuicedEE agent workflow

GitHub Actions is the default runtime for repositories adopting Dark Factory. GitHub issues define the work, and the factory records evidence on those issues. DevelopmentSuite's factory uses the `guiced-agent-automation` App to deliver directly to `master` under the maintainer's approved bypass. See the [delivery protocol](DARK-FACTORY-AGENTIC-STANDARDS.md), [push guardrails](DARK-FACTORY-GUARDRAILS.md) and [DarkFactory's Actions guide](https://github.com/GuicedEE/DarkFactory/blob/master/docs/actions.md).

## DevelopmentSuite ruleset exception

On 10 December 2026 the maintainer added the `guiced-agent-automation` GitHub App (ID `6007437`) as an `always` bypass actor on `Guiced PR approvals` (28472905) and `Guiced PR checks and conversations` (28468537). These rulesets stay active for pushes outside the bypass. The `master` ruleset (10006890) has no bypass and blocks force-push and deletion for every actor. [Maintainer decision](https://github.com/GuicedEE/DevelopmentSuite/issues/332#issuecomment-7587572093)

To revert the exception, the maintainer removes the `guiced-agent-automation` Integration actor (ID `6007437`) from `bypass_actors` on rulesets 28472905 and 28468537 and saves both rulesets. Verify that both actor lists omit the App and that ruleset 10006890 still blocks force-push and deletion with an empty bypass list.

## Setting up a Dark Factory board

Follow the [new board checklist](DARK-FACTORY-AGENTIC-STANDARDS.md#new-board-checklist). Push tested changes directly to the owning repository's default branch. Never open a pull request. Record a rejected push as **Blocked**.

## Legacy pull request pilot

The instructions below apply only to the legacy pilot. Do not use its labels, dispatcher or merge workflow for new Dark Factory boards.

The earlier NE1.World pilot uses a separate pickup, isolated issue worker and pull request lifecycle. It reads the Guiced MicroProfile TCK (#7), Native Image and Examples (#8), and Guiced Browser WebAssembly (#9) projects. The pilot dispatcher and worker accept GuicedEE work from DevelopmentSuite issues created by `GedMarc`. The pilot requires onboarding for issues owned by child repositories, even when they appear on those projects.

### Issue pickup and review

- Define one outcome, the affected Guiced paths, acceptance checks, and required inputs in the issue. Link blockers using GitHub issue dependencies. Set the project status to **Ready**, then add `agent-ready` to authorize pickup. Add `kind: implementation` for work that must produce a PR.
- For a **Blocked** issue that should start as soon as its tracked prerequisites clear, add `agent-when-unblocked`. Use this for work whose blockers are recorded as GitHub dependencies or sub-issues. The next pickup can dispatch it once all those issues are closed. The worker rechecks the same conditions and applies `agent-started` when it claims the issue. A **No Action** card stays outside pickup.
- Pickup runs every 45 minutes and after green Guiced agent CI on the current `master` revision. It waits for existing agent PRs to merge. It selects up to two issues, including workers already queued or running, and verifies eligibility again before applying `agent-started`.
- The worker uses Java 25 and `./mvnw` for Maven checks against the [Guiced Maven endpoints](../GUICEDNET-PUBLISHING.md). Add `agent-native-toolchain` for issues that need the [pinned GraalVM](../tools/native-toolchain/README.md), which the workflow installs before the agent starts.
- PRs that change `tools/native-fixtures/` run the Docker fixture suite in GitHub Actions. The required workflow check waits for the fixture result. Native verification PRs can use the [executable verification workflow](../.github/workflows/native-verification.yml) to collect candidate evidence. The agent records local validation and names any expected hosted checks in its PR.
- The protected PR output permits GuicedEE paths, native verification tools, and documentation, including the specifically listed component POMs and READMEs. Registry writes use the existing publishing workflows. The PR links the issue with a closing keyword when the acceptance criteria are complete.
- The lifecycle asks Codex to review each revision with resolved threads and recommend approval when it is ready to merge. Submit **Approve** as `GedMarc` on the current head to trigger the merge workflow immediately. A second approval is optional. GitHub requires resolved conversations, approval after the last push, and a passing `Guiced agent workflow checks` check on an up-to-date branch. The merge job also checks the CI run's head and base plus the checks reported for the head commit. Changing the head or base can require a branch update, a new CI run, and fresh approval.
- A blocked worker reports its blocker in Actions. Review the result and remove `agent-started` to requeue intentionally. Completed evidence-only work can leave its result in the worker summary. GitHub closes a linked issue when an approved PR with a closing keyword merges.

### Model selection and cost

Mark a Markdown-only issue with `agent-docs-only` to pilot `gpt-6-luna`. The worker rechecks that label during admission and records the selected model in the run summary. Other issues use `gpt-6.2-sol`. If the work requires code, build, workflow, or configuration changes, remove the docs label before intentionally requeuing it.

`gpt-6.1-terra` checks the proposed patch before publication. Compare the worker and detection AIC in Actions against the initial Sol documentation runs, and review the resulting PRs before expanding the pilot. GitHub approval and merge checks use repository rules and CI evidence.

### Activation

The workflows use a GuicedEE-owned GitHub App installed on DevelopmentSuite. Give the App organization **Projects** read access and repository **Contents**, **Issues**, and **Pull requests** write access. Set the repository Actions variable `GUICED_AGENT_APP_ID` to the client ID, and configure `GUICED_AGENT_APP_PRIVATE_KEY` as a repository Actions secret. Enable Codex reviews on the repository for optional advisory reviews.

Supply `CODEX_API_KEY` through a GuicedEE organization Actions secret available to DevelopmentSuite or through a DevelopmentSuite repository Actions secret. If both secrets exist, GitHub uses the repository secret. See [GitHub's Actions secrets reference](https://docs.github.com/en/actions/reference/security/secrets).

The pilot pickup and reconciliation verify the review and check rules on `master` before proceeding. Those rules include dismissing stale approvals, requiring an independent approval after the last push, resolving review threads and requiring the `Guiced agent workflow checks` status with strict up-to-date enforcement.

After the workflow files reach `master`, `GedMarc` can run **Dispatch ready Guiced issues** from the Actions tab to verify setup. Manual pickup, merge reconciliation, and reruns are restricted to `GedMarc`. GitHub Actions handles scheduled runs and the post-CI handoff. Disable that workflow to pause pickup and **Review and merge Guiced agent pull requests** to pause automated merging.

Regenerate the worker lock with `gh aw compile agent-issue-worker --strict` using gh-aw v1.2.2. Run the gate tests with `python3 -B -m unittest discover -s .github/ci -p 'test_agent_*.py'`.
