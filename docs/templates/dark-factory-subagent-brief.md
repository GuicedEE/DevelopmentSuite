# Dark Factory subagent brief template

Copy the brief below into the prompt that starts the subagent, and fill every placeholder. Remove the guidance in the comments. The contract that defines each field, the result and the failure rules is [DARK-FACTORY-SUBAGENT-BRIEF.md](../DARK-FACTORY-SUBAGENT-BRIEF.md). The delivery protocol is [DARK-FACTORY-AGENTIC-STANDARDS.md](../DARK-FACTORY-AGENTIC-STANDARDS.md) and the push modes and protected actions are in [DARK-FACTORY-GUARDRAILS.md](../DARK-FACTORY-GUARDRAILS.md).

## Brief

```markdown
You are a factory subagent delivering GitHub issue <owner>/<repo>#<n> ("<issue title>").
Read it first: `gh issue view <n> --repo <owner>/<repo> --comments`. Its Outcome, Scope
and Acceptance sections are your specification. URL: https://github.com/<owner>/<repo>/issues/<n>
It is an item on org project <project number>.

CONTEXT
<One paragraph: what the issue builds on, what has already landed, and anything the issue
body does not say. It never overrides the issue.>

REPOSITORY
- Owning repository: <owner>/<repo>, default branch <branch>, base revision <full SHA>.
- Push mode (guardrails table, checked <date>): <Direct push | PR required (operator bypass) | Read-only (archived) | Unverified>.
  <For PR required: quote the maintainer's authorisation for this issue, for example
  "Direct push is authorised for this issue (comment <URL>)". Without it, set Blocked and do not push.>
- AGENTS.md: <path in the clone, or none>.
- Selected skills: <packages, or none>.
- Scenario: <factory/scenarios/<issue-repo>-<number>/ at commit <SHA>, or the skip comment URL>. Read-only and not in
  your allowed paths. If there is neither, set Blocked and stop; do not write the scenario yourself.

ISOLATION
Work only in an isolated clone or worktree at <path>. Do not touch the maintainer's checkout at
<path of main checkout>, which may have unrelated uncommitted changes. When finished, confirm
`git status` is clean and `git log origin/<branch>..HEAD` is empty, then remove the clone. If a push
is rejected, keep the clone and name its path and the unpushed commit in your comment.

DELIVERABLES (the only paths you may create or edit)
1. `<path>`: <what it contains>.
2. `<path>`: <what it contains>.
Do not touch any other file. <List other paths that belong to concurrent briefs.>

CONCURRENT BRIEFS
<None. | <owner>/<repo>#<m> owns <paths>. Your allowed paths are disjoint from these.>
Issues in the same repository run one after another unless their allowed paths are disjoint and
declared here.

DELIVERY RULES
- Resolve the board identifiers, do not hard-code them:
    gh project view <project number> --owner GuicedEE --format json --jq .id
    gh project field-list <project number> --owner GuicedEE --format json --jq '.fields[] | select(.name=="Status") | {id, options: [.options[] | {name, id}]}'
    gh project item-list <project number> --owner GuicedEE --limit 200 --format json --jq '.items[] | select(.content.repository=="<owner>/<repo>" and .content.number==<n>) | .id'
- Before starting, set the status to In Progress:
    gh project item-edit --id <item id> --project-id <project id> --field-id <status field id> --single-select-option-id <In Progress option id>
- Commit with a clear message ending with the line `Co-Authored-By: <the co-author line for this run>`.
- Then `git pull --rebase origin <branch>` and `git push origin HEAD:<branch>`. Never force-push. No pull request.
  If a push races another agent, rebase and retry.
- If the push is rejected, or a protected action is needed, STOP: do not work around it. Set Blocked,
  post the Blocked comment (Attempted, Stopped by, Needed), and report.
- After the push, verify the commit on origin/<branch>. Then tick the satisfied acceptance checkboxes
  in the issue body (`gh issue edit <n> --repo <owner>/<repo> --body-file <file>`), leave the others
  unticked, and post the evidence comment in the template form.
- Set the status to In Review. Never set Done and never close the issue.
- Never publish, release, tag, deploy, delete, change repository or organisation settings, or read
  secrets or the keys folder.

FINAL REPORT (brief, this form only)
Issue: <owner>/<repo>#<n>
Status: In Review | Blocked
Commits: <full SHA> on <repo> <branch>, or none
Files: <paths changed>
Acceptance: <met>/<total> met; unmet: <items or none>
Evidence: <URL of the evidence comment>
Blocked or surprising: <one or two lines, or none>
```

## Evidence comment template

Post this as one comment on the issue after the push is verified. Replace each placeholder. Keep the headings so the maintainer finds each part in the same place. State gaps as gaps and never as passes. Label each result local or hosted CI and link the CI run.

```markdown
## Evidence for #<n>

Delivered: <what changed, in one sentence, and where it lives>. Pushed directly to <branch>.

- Repository and base: <owner>/<repo> at base `<full SHA>`.
- Revisions: `<full SHA>` (<what it contains>), `<full SHA>` (<what it contains>). Verified on origin/<branch> after `git fetch`: <what was read back>.
- Evidence type: <local | hosted CI (run link) | both>. <State what ran where.>
- AGENTS.md: <path and revision, or none>. Skills: <packages and lock hash, or none>.

### Commands run

<The exact commands, one per line, in the order run. Include `git pull --rebase` and `git push` with the result.>

### Results

<The actual results: exit status, counts of tests run, failed and skipped, artifact names and SHA-256 hashes where they matter, and the output that decides a check. Report a rerun as its own attempt with its cause, or "no cause found".>

### Acceptance

- [x] <Acceptance item as written in the issue>: <how it was met, with the command or section that shows it>.
- [ ] <Acceptance item left unticked>: <not met, and why: failure, skip or missing fixture>.

### Limitations

- <Gap, exclusion, skipped check, missing fixture or anything not covered. Local results that are not CI.>

### Status

Status set to <In Review | Blocked>. Not set to Done and not closed. <For Blocked, the reason and what is needed.>
```

## Blocked comment template

```markdown
## Blocked on #<n>

**Attempted:** <what was done or about to be done, with the exact command or step and the revision>
**Stopped by:** <the protected action, rejected push, failed check, missing input or open prerequisite, with the exact text>
**Needed:** <the decision or input required, who provides it, and what the agent does next once it arrives>

State of the work: <commits pushed or none; clone path and unpushed commit if kept; acceptance items met and unmet>
Status set: Blocked.
```
