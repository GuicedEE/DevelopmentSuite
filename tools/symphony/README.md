# GuicedEE Symphony pilot

This adapter lets the OpenAI Symphony reference scheduler read the Status
field on a GuicedEE GitHub Projects v2 board. It delegates admission and hosted
worker checks to [DevelopmentSuite's pickup policy](../../.github/ci/agent-pickup.py).
The pilot workflow watches one designated card on the
[JWebMP Test Quality project](https://github.com/orgs/GuicedEE/projects/11/views/1).

## Build

Use Linux with Elixir 1.19.5, Erlang/OTP 28, Git, Python 3, APM 0.39.4 and an
authenticated Codex CLI. The implementation profile requires a working Codex
workspace-write sandbox and the complete Codex platform distribution, including
the Code Mode host and exec server shipped with the CLI.
Keep the Symphony checkout and the agent workspace outside the DevelopmentSuite
checkout. From the DevelopmentSuite root, set
`SYMPHONY_SOURCE` to the absolute path of a checkout of
[Symphony commit be10a1b](https://github.com/openai/symphony/tree/be10a1b79df723d6d7612b5651c8522704dafb2e).

```sh
repo=$(pwd)
git -C "$SYMPHONY_SOURCE" apply "$repo/tools/symphony/register-github-projects.patch"
cp "$repo/tools/symphony/github_projects.ex" \
  "$SYMPHONY_SOURCE/elixir/lib/symphony_elixir/github_projects_adapter.ex"
(cd "$SYMPHONY_SOURCE/elixir" && mix setup && mix build)
```

Set `SYMPHONY_PROJECT_TOKEN` in the scheduler's environment through a secret
store. The token needs read access to GuicedEE Projects, DevelopmentSuite
issues and DevelopmentSuite Actions runs. The adapter forwards no GitHub
credentials or write tools to the agent.

Use `gh project item-list 11 --owner GuicedEE --format json` to get the exact
`PVTI_` item ID for the pilot. Use a DevelopmentSuite issue authored by GedMarc,
add it only to project #11, and apply `agent-ready` before moving it to Ready.
Give every pilot a fresh directory for its local claim, completion marker and
transcript.

```sh
export SYMPHONY_PROJECTS_BRIDGE="$repo/tools/symphony/github_projects.py"
export SYMPHONY_APM_BOOTSTRAP="$repo/tools/symphony/prepare-workspace.sh"
export SYMPHONY_APM_APP_SERVER="$repo/tools/symphony/apm-app-server.py"
export SYMPHONY_PILOT_ITEM='PVTI_REPLACE_WITH_THE_PILOT_ITEM'
pilot=$(mktemp -d)
export SYMPHONY_PILOT_WORKSPACES="$pilot/workspaces"
export SYMPHONY_PILOT_CLAIM="$pilot/claimed"
export SYMPHONY_PILOT_COMPLETED="$pilot/completed"
export SYMPHONY_PILOT_TRANSCRIPT="$pilot/turn.jsonl"
"$SYMPHONY_SOURCE/elixir/bin/symphony" \
  --i-understand-that-this-will-be-running-without-the-usual-guardrails \
  --logs-root "$pilot/logs" "$repo/tools/symphony/WORKFLOW.md"
```

The receipt workflow uses one read-only Codex turn with `gpt-6.2-sol` and
medium reasoning effort. Both workflows install the checked-in Guiced APM
manifest and lock with `--frozen` inside the worker workspace. App Server
discovers and invokes the canonical workspace copies of `guicedee-inject` and
`jwebmp-core`. The launcher requires both repository-scoped skills before
forwarding the first turn. [GuicedEE marketplace](https://github.com/GuicedEE/ai-rules)

An atomic claim limits the pilot to one attempt. Symphony skips the card after
the attempt marker appears, including after a failed attempt. Check the scheduler
log and App Server transcript for a completed turn before handing off a result.

## Bounded implementation

Use the same exact-item configuration and a fresh pilot directory. The approved
issue supplies the owning repository, allowed source paths, observable
acceptance criteria and regression test. Set the matching public GitHub URL and
exact 40-character source revision below. The worker creates a detached checkout
in `source/` inside its workspace. APM-managed files stay at the workspace root.

```sh
export SYMPHONY_PILOT_SOURCE_URL='https://github.com/JWebMP/Markdown.git'
export SYMPHONY_PILOT_SOURCE_REVISION='<approved-commit>'
"$SYMPHONY_SOURCE/elixir/bin/symphony" \
  --i-understand-that-this-will-be-running-without-the-usual-guardrails \
  --logs-root "$pilot/logs" "$repo/tools/symphony/WORKFLOW.implementation.md"
```

Review the patch with `git -C "$SYMPHONY_PILOT_WORKSPACES/DevelopmentSuite-<issue>/source" diff`.
Run the issue's acceptance checks on the candidate before deciding how to
publish it. The implementation workflow leaves commits and issue transitions
to the operator.

## Scheduled Test Quality cycle

The [GitHub Actions workflow](../../.github/workflows/symphony-jwebmp-cycle.yml)
checks project #11 hourly when the DevelopmentSuite Actions variable
`SYMPHONY_JWEBMP_ENABLED` is `true`. A maintainer can run it without
claiming a card by leaving the manual `execute` input off. Use
`verify_runtime` to exercise the Linux sandbox and build the pinned runtime
even when the board has no eligible cards.

The cycle starts after the default-branch CI and review gates pass. It takes up
to one open DevelopmentSuite implementation issue authored by GedMarc. Add the
issue to project #11, set it to Ready, and apply both `agent-ready` and
`kind: implementation` after recording the source scope and acceptance
checks. Under `## Implementation scope`, start a line with
`Use \`JWebMP/Markdown\` at \`<40-character commit>\`.` and list the paths
the worker may edit. Put the regression checks under `## Acceptance criteria`.
The initial source repositories are `GuicedEE/DevelopmentSuite` and
`JWebMP/Markdown`, with approval pinned to the current commit on `master`.
The selection rules also check dependencies, existing PRs, live workers, and
membership on other visible projects.

Before dispatch, the job checks the runner sandbox and applies the
`agent-started` claim. Once a cycle has claimed an item, a maintainer can
remove the claim to deliberately requeue it after investigating the run.
Successful candidate runs retain a patch and provenance in Actions for 14
days. The Markdown verifier runs in a fresh job with the repository's Java 25
and Maven 4 toolchain. In the Markdown card's scope, list the Java production
paths and `src/test/java/com/jwebmp/plugins/markdown/MarkdownTest.java` in
backticks. Under `## Acceptance criteria`, add
`- Verification profile: \`markdown-jvm-renderer\`` and name two new `MarkdownTest`
methods using `- Regression test: \`methodName\`` and
`- Boundary test: \`otherMethodName\`` lines. Describe which public behavior
each test exercises and give the deterministic fixture.

The verifier runs the untouched baseline, expects the named regression to fail
by assertion with the tests-only patch, and requires the complete candidate to
pass without skips. It records the source commit, candidate tree and patch
digest, Java and Maven versions, commands, and counts. It attaches the
successful result to the claimed issue. Use the manual `replay_markdown_quality`
input to exercise the verifier with the published #312 patch. Replay produces
evidence without opening or modifying a card.

The Markdown profile qualifies the scoped JVM renderer change. Browser,
transport, and licensed variants need their own approved fixtures and evidence
where the card requires them. The app opens a draft PR from the exact tested
tree on a `symphony/` branch, which Markdown's package workflow excludes.
The maintainer handles PR review and merge. The hourly reconciliation closes
the scoped tracking issue when the same tested tree is merged and Markdown's
default-branch CI succeeds for the merge commit. Use `verify_markdown_access`
to verify the app and candidate-branch policy without publishing a PR.
Use `reconcile_markdown` to run the closeout checks on demand.

## Adapter profile

Use `tracker.kind: github_projects`, an integer `provider.project_number`,
and an absolute Python `provider.bridge` path. Set explicit active and terminal
project Status values. Optional `provider.only_item` restricts all reads to one
project item ID. Optional `provider.completed_file` requires that item and
ends local dispatch when the absolute marker path exists. Bridge, item and
marker settings accept `$VARIABLE` references. Missing or invalid configured
settings fail startup or revalidation.

The bridge reads 50 project items per page and refreshes up to 50 exact IDs per
request. It uses the project item ID as dispatch identity and records the
DevelopmentSuite issue number and repository in `native_ref`. Drafts, pull
requests, archived records, other repositories and items without Status are
excluded. GitHub issue state, blockers, sub-issues, labels, existing pull
requests and hosted worker capacity are checked by the shared pickup policy.
GitHub HTTP and transport failures surface as tracker errors. A failed read
allows no new dispatch.
