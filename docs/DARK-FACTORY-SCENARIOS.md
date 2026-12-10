# Dark Factory scenarios and evidence receipts

This document says who writes the acceptance scenarios for a factory issue, where they live, what a receipt records and when a scenario may be skipped. It supports the [delivery protocol](DARK-FACTORY-AGENTIC-STANDARDS.md) and respects the push and protected-action rules in [DARK-FACTORY-GUARDRAILS.md](DARK-FACTORY-GUARDRAILS.md). It does not restate either. The work item is [#298](https://github.com/GuicedEE/DevelopmentSuite/issues/298). Fill-in forms are in [templates/dark-factory-scenario.md](templates/dark-factory-scenario.md).

The aim is that the party that checks the work is not the party that did it. An implementer who also writes the check can make the check pass by shaping it. Separating the two costs one extra small commit per issue, and nothing at all where the rules below allow a skip.

Boundaries with the other contracts:

| Owner | Defines |
| --- | --- |
| This document | The roles, the scenario location and versioning, the receipt contents, the skip rules. |
| [#290](https://github.com/GuicedEE/DevelopmentSuite/issues/290) (subagent brief) | How the brief carries the scenario location, the excluded paths and the start condition below. |
| [#299](https://github.com/GuicedEE/DevelopmentSuite/issues/299) (verifier) | How the verifier clones, runs the scenario and posts the receipt, and the status moves on failure or a missing fixture. |

## Roles

| Role | Does | Sees | Writes |
| --- | --- | --- | --- |
| Scenario author | Turns the issue's acceptance items into runnable scenarios and fixtures, before implementation. Decides and records a skip. | The issue body (outcome, scope, acceptance), its native prerequisites, the owning repository's `AGENTS.md`, and the repository at the base revision. | Only `factory/scenarios/<issue>/` in the owning repository, and comments on the issue. Does not change the board status. |
| Implementer | Delivers the change as the protocol describes. Runs the scenario locally as its own check in step 6. | The same inputs plus the scenario, read-only. | The paths the brief allows. Never `factory/scenarios/`. |
| Verifier | Runs the scenario in a separate clone at the pushed commit and posts the receipt. Mechanics: [#299](https://github.com/GuicedEE/DevelopmentSuite/issues/299). | The pushed commit and the scenario. | Nothing except the receipt comment. |
| Maintainer | Accepts the evidence. May override any skip decision. | Everything. | As the protocol says. |

Each role is a separate subagent run with its own clone and context. One run never holds two of the first three roles on the same issue. The maintainer may hold any of them by hand.

### Independence rules

- The scenario author works from the acceptance items alone. It reads the issue and the base revision of the repository. It never reads an implementer's branch, diff, plan or commits, and it starts before any exist. The scenario therefore cannot encode how the change was made.
- Each scenario row quotes the acceptance item it covers verbatim. A row that covers no acceptance item is not added. An acceptance item with no row is a gap and is listed as one.
- The implementer does not edit the scenario or its fixtures. A scenario it believes is wrong is reported on the issue, the status is set to **Blocked** and the scenario author amends it with a new commit.
- The scenario is run, at least once, against the base revision before it is committed, and the observed result is recorded in it. For new behaviour that result is expected to fail. A scenario that passes before the change proves nothing about it. If it cannot be run at the base (for example the fixture needs infrastructure the author does not have), the scenario says so as a gap.

## Where scenarios live

Scenarios live in the owning repository, so they are versioned with the code they check and need no second repository.

```text
factory/scenarios/<issue-repo>-<number>/
    scenario.md        the scenario, from the template
    fixtures/          inputs, expected-output files, scripts (only when needed)
```

`<issue-repo>-<number>` is the repository that holds the issue and its number, for example `GuicedInjection-7` or `DevelopmentSuite-298`, so that issues from different repositories never share a directory. The author creates the `factory/` directory if it does not exist.

Some checks must be executable code that sits in a module's test tree, such as a JUnit class, because the build discovers them there. The author commits that file in the place the build needs and names it in `scenario.md`. The brief then lists that exact path as read-only.

### Excluded from the implementer's write scope

- The brief ([#290](https://github.com/GuicedEE/DevelopmentSuite/issues/290)) lists `factory/scenarios/**`, and any test file the scenario names, as read-only. They are never among the allowed paths. An issue whose own scope is the scenario machinery is the maintainer's call and says so in its Scope.
- The scenario author pushes the scenario directly to the default branch under the same [guardrails](DARK-FACTORY-GUARDRAILS.md#1-verified-push-authority) as any factory push, with the message `Scenario for <issue-repo>#<number>`, then comments on the issue with the path and commit SHA:

  ```text
  Scenario: factory/scenarios/GuicedInjection-7/ at <scenario-sha> (base <base-sha>)
  ```

  The implementer's base revision includes that commit.

### Tamper evidence

The receipt records the scenario commit. The verifier checks that the scenario is unchanged at the pushed commit:

```sh
git diff <scenario-sha> <pushed-sha> -- factory/scenarios/<issue-repo>-<number>/
```

An empty result is recorded as such. Any output is recorded as a change, and a changed scenario fails the receipt unless the diff is a later amendment commit by the scenario author, which the receipt then names with its own SHA. The implementer's evidence comment is not trusted for this. The diff is read from the repository.

## Sequence

| When | Actor | Action |
| --- | --- | --- |
| After the issue is **Ready**, before the implementer starts | Scenario author | Writes and runs the scenario at the base revision, pushes it and comments with the path and SHA, or records a skip. Does not change the status. |
| Start (protocol step 3) | Implementer | Starts only when the issue carries a scenario comment or a skip comment. Otherwise it sets **Blocked** and says the scenario is missing. The brief carries this start condition. |
| Local verification (protocol step 6) | Implementer | Runs the scenario commands and records the results. |
| After the push (protocol step 8) | Verifier | Runs the scenario at the pushed commit and posts the receipt. |
| Review (protocol step 10) | Maintainer | Reads the receipt against the acceptance items. |

Until the verifier exists ([#299](https://github.com/GuicedEE/DevelopmentSuite/issues/299)), the implementer records the same receipt fields in its evidence comment, and says so.

## The minimal scenario

A small issue needs one file with one row per acceptance item. Each row has:

- the acceptance item, verbatim;
- a command or an inspection and the observation that means pass;
- a negative observation where the item has a failure case (a bad input rejected, a stale handle unable to write, a missing file reported), or the words "none applicable";
- a fixture, only when the check needs one.

No fixtures directory, no script and no separate setup are needed when every row is a one-line command. The template adds a base-revision result line and a gaps line. That is the whole ceremony.

## The evidence receipt

The receipt is a comment on the issue, or the section of the evidence comment headed **Receipt** until a verifier posts it ([#299](https://github.com/GuicedEE/DevelopmentSuite/issues/299)). It covers scenario verification only. The remainder of the evidence comment is defined by the [protocol](DARK-FACTORY-AGENTIC-STANDARDS.md#evidence-comment) and [#290](https://github.com/GuicedEE/DevelopmentSuite/issues/290).

A receipt contains at least:

| Field | Content |
| --- | --- |
| Subject | Repository and issue. |
| Revisions | The base revision, the pushed source revision or revisions, the scenario path with its commit SHA and any amendment SHAs, and the tamper-check result. |
| Where it ran | Local or hosted CI, the clone used, the operating system and tool versions that affect the result, and the CI run link for hosted runs. |
| Commands | Every command exactly as run, with its exit status. |
| Counts | Tests run, failed, errored and skipped, copied from the tool output and never computed or rounded. Each count names the command it came from. |
| Per item | For each scenario row: the result (`PASS`, `FAIL`, `NOT RUN`, or `N/A` where a skip rule or a documented unsupported case applies), the success observation and the negative observation actually seen. |
| Skips and missing fixtures | Each skipped case, each missing fixture, each unsupported configuration, with the reason. These are gaps. They are never passes. |
| Limitations | What the run does not cover. |
| Outcome | The status the verifier set and why. |

An item with no executed observation is `NOT RUN`. A receipt with a failed item or a missing fixture for a required row is not a pass. What the verifier does next is owned by [#299](https://github.com/GuicedEE/DevelopmentSuite/issues/299).

## When a scenario may be skipped

A scenario may be skipped only when one of these holds, and only by the scenario author.

| Skip rule | Applies when | The minimal check that remains |
| --- | --- | --- |
| Documentation-only | Every acceptance item is met by a file existing with stated content (a path, a heading, a link, a listed value) and nothing else changes. No code, build file, test, workflow, script or generated output is touched. | The acceptance items themselves, checked at verification by command or inspection (for example `test -f` and `grep` for the stated content). |
| Evidence-only | The deliverable is an observation, inventory or measurement recorded on the issue, and no change to the repository is needed to meet acceptance. | The acceptance items themselves, checked against the recorded observation. |

The following are never skipped: a change to code, tests, build files, workflows, scripts or generated output; any acceptance item that has a negative case; any item whose result depends on running the change.

Recording the decision:

- The scenario author records it as a comment on the issue, using the skip form in the [template](templates/dark-factory-scenario.md). It names the rule, the reason and the acceptance items.
- The implementer and the verifier cannot skip. An implementer who finds the work is larger than the skip assumed (for example a documentation issue that turns out to need a code change) sets **Blocked** and asks for a scenario.
- The maintainer can override at any time, in either direction: require a scenario on an issue the author skipped, or accept a skip the rule does not cover. The override is a comment on the issue and wins over the author's decision. The maintainer may also state the skip in the issue's Acceptance section in advance.
- A skipped scenario is still verified. The receipt lists each acceptance item as `PASS`, `FAIL` or `NOT RUN` with its observation, headed "Scenario: skipped" with a link to the skip comment.

## Worked example: GuicedInjection#7

The example is a reconstruction from a closed issue. [GuicedEE/GuicedInjection#7](https://github.com/GuicedEE/GuicedInjection/issues/7), "Prove the same-JVM destroy and re-initialize contract", predates this document, so it had no independent scenario author and no verifier. The scenario below is what an author would write from its Acceptance section alone. The receipt is populated only with what the issue's own evidence comment (`75b973d`, base `89eef6d`) recorded. A field the comment did not record is shown as not recorded. No scenario commit existed, so none is invented.

### Scenario

Path it would live at: `factory/scenarios/GuicedInjection-7/scenario.md`, with the executable check committed in the module's test tree and named in the scenario.

| # | Acceptance item (verbatim) | Command or inspection | Success observation | Negative observation |
| --- | --- | --- | --- | --- |
| S1 | "Exercise the public Guiced setup entry point with configuration A, await readiness, use DI, destroy, and initialize again with configuration B in the same JVM. Assert a fresh injector, singleton and readiness generation; only B is active; stale handles cannot mutate B." | Run the contract test class from the module with `mvn -o -B -ntp verify`. | The injector, the singleton and the readiness generation after B differ from those after A; only B's hooks run; A's retained handles leave B unchanged. | A handle kept from A that mutates B's state fails the test. |
| S2 | "Cover destroy before setup, repeated/concurrent destroy, initialization during teardown, shutdown-hook ownership, failure and retry after partial startup, failing/timeout destroy hooks, deterministic ordering and completion." | Same command; one test per named case. | Each named case has its own passing test: destroy before setup, repeated destroy, concurrent destroy, setup during teardown, shutdown-hook ownership, startup failure then retry, throwing destroy hook, timeout destroy hook, ordering and completion. | Removing a guard the implementation relies on makes the matching test fail. |
| S3 | "Document the guarantee and any deliberately unsupported concurrency behavior on the public API." | Read the public API javadoc. | The guarantee and each unsupported behaviour is stated there. | None applicable. |

Base-revision result (`89eef6d`): the issue's evidence calls `LifecycleResetContractTest` new, so it does not exist at the base and S1 and S2 fail by absence. The scenario author would have recorded that.

### Receipt

```markdown
## Receipt: GuicedEE/GuicedInjection#7

Scenario: none committed (issue predates the role split; scenario above is a reconstruction)
Base revision: 89eef6d. Source revision: 75b973d.
Tamper check: not applicable (no scenario commit).
Where: local, module directory. OS and tool versions: not recorded in the issue.

| Command | Exit | Counts |
| --- | --- | --- |
| `mvn -o -B -ntp verify` | success | 57 unit and 3 integration tests, 0 failures. Skipped and errored counts not recorded. |

| # | Result | Success observation | Negative observation |
| --- | --- | --- | --- |
| S1 | PASS (reported) | `LifecycleResetContractTest`: A to B swap with a new injector, singleton and readiness generation, only B's hooks active, stale handles unable to mutate B; six alternating cycles. | A mutation check removing the `stopping` guards fails the late-completion scenario. |
| S2 | PASS for the cases listed here. Timeout hook: `N/A`. Ordering: `NOT RUN` | Passing scenarios, each in a fresh module-path JVM: destroy before setup; repeated and 8-way concurrent destroy; setup during teardown; concurrent setup; throwing hooks; synchronous and asynchronous startup failure then retry; destroy during startup; shutdown-hook ownership. | Same mutation check as S1. |
| S3 | PASS (reported) | The `GuiceContext` javadoc states the contract and its limits. | None applicable. |

Skips and gaps:
- Timeout destroy hook: not tested. The context has no destroy timeout, recorded in the javadoc as a deliberate limit.
- Deterministic ordering: no observation recorded in the posted evidence.
- Real classpath and SPI discovery of configuration B: fixtures seed the service cache, so discovery is not exercised.
- Native image and hosted CI: not run.

Limitations: results are as reported in the issue's evidence comment; no independent rerun exists.
Outcome: not applicable (no verifier ran).
```

The example shows the main property of the format. Reading the receipt against S1 to S3 exposes what the implementer's own comment did not: the timeout hook and the ordering item are not passes, and discovery of B is a gap.
