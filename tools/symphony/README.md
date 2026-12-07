# GuicedEE Symphony pilot

This adapter lets the OpenAI Symphony reference scheduler read the Status
field on a GuicedEE GitHub Projects v2 board. It delegates admission and hosted
worker checks to [DevelopmentSuite's pickup policy](../../.github/ci/agent-pickup.py).
The pilot workflow watches one designated card on the
[JWebMP Test Quality project](https://github.com/orgs/GuicedEE/projects/11/views/1).

## Build

Use Linux with Elixir 1.19.5, Erlang/OTP 28, Python 3 and an authenticated Codex CLI.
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

The pilot config uses one read-only Codex turn with `gpt-6.2-sol` and medium
reasoning effort. An atomic claim limits it to one attempt. Symphony skips the
card after the completion marker appears, including after a failed attempt.
Check the scheduler log and the App Server transcript for a completed turn
before moving the card to its handoff status.

## Scheduled Test Quality work

The [project #11 workflow](../../.github/workflows/symphony-jwebmp-cycle.yml)
selects up to two eligible issues across distinct source repositories per cycle.
Each selected repository gets its own isolated Actions job with GPT-6.2 Sol on
medium and the frozen Guiced APM skills. An open claimed issue holds its
source repository's slot until completed or deliberately released.

The source inventory comes from the checked-in `.gitmodules` entries and
Git links under `JWebMP/plugins/`. This includes plugin repositories owned
by JWebMP and GedMarc. Use `GuicedEE/DevelopmentSuite` for in-tree plugin
work, such as the Angular Maven plugin.

Symphony accepts DevelopmentSuite tracking issues originally authored by
GedMarc (GitHub account ID `5367513`). The author ID is checked during
selection, claim and tracker refresh. Queue the issue on project #11 with
Status Ready and the `agent-ready` and `kind: implementation` labels. Under
`## Implementation scope`, include
`Use \`JWebMP/Markdown\` at \`<40-character commit>\`.` with the approved repo,
current default-branch revision and allowed file paths. Define observable
acceptance criteria and applicable boundary cases under `## Acceptance criteria`.

Markdown cards with the `markdown-jvm-renderer` profile must provide separate
`Regression test` and `Boundary test` method names from `MarkdownTest`. The
independent verifier requires the named regression to fail on the original code
and the complete candidate to pass without skips. The App opens a PR ready for
review once those checks pass. Other enabled repositories retain candidates
for separate verification and publication.

The schedule is enabled by `SYMPHONY_JWEBMP_ENABLED`. A maintainer can use
`execute` to start a cycle on demand or `reconcile_markdown` to close approved
tracking issues after the exact tested Markdown tree merges and post-merge CI
passes.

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
