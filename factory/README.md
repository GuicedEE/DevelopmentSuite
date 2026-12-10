# Dark Factory in this repository

Written by `python -m darkfactory adopt init`; the full procedure, with every protected step and its revert, is
[docs/adopt.md](https://github.com/GuicedEE/DarkFactory/blob/master/docs/adopt.md) in DarkFactory.

## Board variables

| Setting | Value | Where |
| --- | --- | --- |
| Project board | 13 | `board:` in `.github/workflows/dark-factory.yml` |
| Board owner | GuicedEE | `board-owner:` |
| Tracking issue | 307 | `tracking-issue:` (receives the board status and Blocked comments; the label `factory-paused` on it pauses the board) |
| Reusable workflow | `GuicedEE/DarkFactory@9906a1475f19775c981e11507c94d12042c994a2` | `uses:` and `darkfactory-ref:` |
| Runner labels | none: GitHub-hosted (`ubuntu-latest`) only | `runner-labels:` or the variable `DARK_FACTORY_RUNNER_LABELS` |
| Pause switch | variable `DARK_FACTORY_PAUSED` = `true`, or the label `factory-paused` on the tracking issue | maintainer |

## Names the reusable workflow gets

| Input of the workflow | Taken from |
| --- | --- |
| `DARK_FACTORY_APP_ID` | `GUICED_AGENT_APP_ID` (repository or organisation variable) |
| `DARK_FACTORY_APP_PRIVATE_KEY` | `GUICED_AGENT_APP_PRIVATE_KEY` (Actions secret) |
| `CODEX_API_KEY` | `CODEX_API_KEY` (Actions secret) |

Only names are written here. No value is ever stored in this repository.

## Gate (lifted by DevelopmentSuite#307 on 10 Dec 2026)

The text below describes the earlier hold. The condition was replaced by the dark-factory label filter when #307 started the qualification run; the Codex `delivery` profile is approved and `factory/plan.json` names the four qualification issues.

The caller keeps every trigger the DarkFactory caller check requires (`issues`, the 15-minute `schedule` and `workflow_dispatch`), but
the `drive` job carries `if: github.event_name == 'workflow_dispatch'`, so only a manual dispatch can start the factory. A manual
dispatch defaults to `dry-run: true`, which prints the queue and the chosen provider and model and changes nothing. Issue events and
the poll still create a workflow run, and that run shows as **skipped** every 15 minutes; that is expected and starts no work.

To let events and the poll start work, DevelopmentSuite#307 removes that one condition from the `drive` job and, to restore the
generated filter, replaces it with `if: github.event_name != 'issues' || contains(github.event.issue.labels.*.name, 'dark-factory')`
(the restore line is kept as a comment next to it). It must also see that the Codex `delivery` profile in `factory/routing.json` is
approved by the maintainer and that `factory/plan.json` names the allowed paths of the issues in the qualification slice.

## Files

- `.github/workflows/dark-factory.yml`: the caller. Merge it to the default branch (scheduled runs only start from there).
- `.github/ISSUE_TEMPLATE/dark-factory.md`: the issue template.
- `factory/routing.json`: the routing policy. Claude is unavailable; every role routes to Codex. The Codex `delivery` profile is
  `approved: true` since 10 Dec 2026 (maintainer decision, DevelopmentSuite#307).
- `factory/plan.json`: operator inputs per repository and issue (push mode, allowed paths). Empty: issues are held until it says
  where each may write.
- `factory/.adopt-manifest.json`: hashes of the generated files, so a re-run can tell an edited file from an untouched one.

## What the maintainer still does (protected, never done by the factory)

Install the App on this repository, create the secrets and variables above, let the App push to the default branch (ruleset bypass
or no protection), approve the Codex `delivery` profile. Check progress, read-only:
`python -m darkfactory adopt check OWNER/REPO`.
