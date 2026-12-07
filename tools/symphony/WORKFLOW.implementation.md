---
tracker:
  kind: github_projects
  provider:
    project_number: 11
    bridge: $SYMPHONY_PROJECTS_BRIDGE
    only_item: $SYMPHONY_PILOT_ITEM
    completed_file: $SYMPHONY_PILOT_COMPLETED
  active_states: [Ready]
  terminal_states: [Done]
polling:
  interval_ms: 15000
observability:
  dashboard_enabled: false
workspace:
  root: $SYMPHONY_PILOT_WORKSPACES
hooks:
  timeout_ms: 120000
  before_run: >-
    mkdir -- "${SYMPHONY_PILOT_CLAIM:?}" &&
    : "${SYMPHONY_PILOT_SOURCE_URL:?}" "${SYMPHONY_PILOT_SOURCE_REVISION:?}" &&
    sh "${SYMPHONY_APM_BOOTSTRAP:?}"
  after_run: 'touch -- "${SYMPHONY_PILOT_COMPLETED:?}"'
agent:
  max_concurrent_agents: 1
  max_turns: 1
codex:
  command: 'python3 -B "${SYMPHONY_APM_APP_SERVER:?}"'
  approval_policy: never
  thread_sandbox: workspace-write
  read_timeout_ms: 20000
  turn_timeout_ms: 300000
---

Implement the approved code slice for {{ issue.identifier }} at {{ issue.url }}.
The pinned owning repository checkout is in `source/`. Read its relevant
repository guidance. Use the GuicedEE and JWebMP skills provided with the turn.

Edit only the source paths listed in the card's implementation scope. Add a
focused regression test for the observable behaviour. Run the specified checks
if their toolchain is available. Leave the patch in the workspace and report
the tests run, failures, and unavailable checks. Make no commits, pushes,
GitHub updates, dependency downloads, or changes outside `source/`.

{{ issue.description }}
