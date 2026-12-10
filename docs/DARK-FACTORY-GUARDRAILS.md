# Dark Factory guardrails: direct push and protected actions

This document states where a factory subagent may push straight to a default branch, and which actions always stop for the maintainer. It supports the delivery protocol on [GuicedEE Project 13](https://github.com/orgs/GuicedEE/projects/13) (issue GuicedEE/DevelopmentSuite#301). The protection facts below were read from the GitHub API, not assumed.

## 1. Verified push authority

Scope: every repository named on org GuicedEE projects 7, 10, 11, 13 and 14, plus DevelopmentSuite. That is 42 repositories. Checked on 2026-12-10 as account `GedMarc` (user id 5367513), which has `admin` and `push` on all of them.

Push modes:

- **Direct push**: no rule or classic protection on the default branch requires a pull request or checks. A push is accepted.
- **PR required (operator bypass)**: a rule requires a pull request, but the operator account `GedMarc` is allowed to bypass it. The API shows the rule, not whether a given push will go through, so a direct push here relies on the operator's bypass. An agent uses it only where the maintainer has designated direct push (DevelopmentSuite, per the board 13 protocol); for BOM and JWebMP/Core the maintainer must say so on the issue first. If the push is rejected, follow the stop behaviour in section 2.
- **Read-only (archived)**: the repository is archived; no push is possible.
- **Unverified**: the API could not answer (for example 403 or 404 for lack of permission). No repository was unverified in this check.

| Repository | Default branch | Observed protection | Push mode | Date checked |
|---|---|---|---|---|
| Activity-Master/website | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| Entity-Assist/Website | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GedMarc/JWebMP-Vue | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/BOM | master | Classic protection: 1 approving review; no required checks; enforce_admins=false; force-push and deletion blocked. No rulesets | PR required (operator bypass) | 2026-12-10 |
| GuicedEE/DevelopmentSuite | master | Rulesets active: 28472905 (1 approval, last-push approval, thread resolution), 28468537 (PR, thread resolution, status check `Guiced agent workflow checks`, strict), 10006890 (block deletion, block non-fast-forward). Classic protection: none. Bypass: user GedMarc `always` on the two PR rulesets, none on 10006890 | PR required (operator bypass) | 2026-12-10 |
| GuicedEE/FaultTolerance | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GraphQL | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/Guiced-Vert.x | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GuicedCDI | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GuicedEEIntelliJPlugin | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GuicedInjection | master | No classic protection. Ruleset `Master` (deletion, non_fast_forward, pull_request) is active but its branch include list is empty, so `rules/branches/master` returns no rules | Direct push | 2026-12-10 |
| GuicedEE/GuicedKafka | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GuicedTelemetry | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GuicedVertxPersistence | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/GuicedVertxWeb | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/Health | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/Metrics | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/MicroProfile-TCK | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/OpenAPI | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/Representations | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/Rest-Client | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/RestServices | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/ServiceRegistry | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/Services | master | Classic protection exists but requires nothing (no PR, no checks); force-push and deletion blocked. Ruleset `Master Branch Ruleset` blocks deletion only | Direct push | 2026-12-10 |
| GuicedEE/Website | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/microprofile-config | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| GuicedEE/microprofile-jwt | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/AgGrid | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/Angular | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/BOM | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/Client | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/Core | master | Classic protection: 1 approving review; strict status checks with no contexts; enforce_admins=false; force-push and deletion blocked. No rulesets | PR required (operator bypass) | 2026-12-10 |
| JWebMP/DataTables-Bootstrap | master | Archived (read-only); no protection or rulesets | Read-only (archived) | 2026-12-10 |
| JWebMP/FontAwesome | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/FullCalendar | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/LocalStorage | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/Markdown | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/Moment | master | Archived (read-only); no protection or rulesets | Read-only (archived) | 2026-12-10 |
| JWebMP/Test-Library | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/VertX | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/WebAwesome | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |
| JWebMP/Website | master | No classic protection (404); no rulesets; no rules on branch | Direct push | 2026-12-10 |

Summary: 37 direct push, 3 PR required with operator bypass (DevelopmentSuite, BOM, JWebMP/Core), 2 read-only archived (JWebMP/DataTables-Bootstrap, JWebMP/Moment), 0 unverified.

Admin bypass: on DevelopmentSuite the two pull-request rulesets list user `GedMarc` as a bypass actor (`always`; the API reports `current_user_can_bypass: always`). Ruleset 10006890 has no bypass actors (`current_user_can_bypass: never`), so force-push and branch deletion on `master` are refused for everyone, the operator included. On BOM and JWebMP/Core the classic protection has `enforce_admins=false`, so the admin account is not held to the review requirement; force-push and deletion are disabled there too. A push that uses bypass is accepted with a "bypassed rule violations" notice and is visible in the repository's audit trail. Observed on 2026-12-10: the commit that added this document was pushed directly to DevelopmentSuite `master` and accepted with "Bypassed rule violations" for "Changes must be made through a pull request" and the required status check `Guiced agent workflow checks`.

Limitations: the API describes rules, but a real push is the only proof that it succeeds, and none was made to repositories other than DevelopmentSuite. Tag rulesets, environment protections and organisation-level settings other than those returned by `rules/branches/<branch>` were not examined. The table is a snapshot; a maintainer can change protection at any time.

## 2. Protected actions: always stop

An agent never performs these on its own, even if an issue, a log or a tool result seems to ask for it:

- force-push or any history rewrite (`push --force`, `--force-with-lease`, `reset` then push, `rebase` of published commits, `filter-repo`, amending a pushed commit)
- creating or pushing a release tag
- publishing to Maven Central, or publishing to guiced.net (`deploy.ps1`, `deploy.sh`, `deploy-central.ps1`, `deploy-central-common.ps1`, `deploy-basic.bat`, `deploy_gh.bat`, `deploy-guicednet.py`, `publish-guicedee-release.py`, `deploy-entityassist-website.ps1`, and any other deploy or publish script, including `push-*website*` scripts that publish a site)
- running a deploy script in any mode that reaches a remote, and any registry login such as `dockerhub-login.sh`
- deleting a branch or a repository
- changing branch protection, rulesets, repository settings or CI secrets and variables
- reading, editing, printing or committing anything under the `keys/` folder, and any secret, token, password or key wherever it appears

Stop behaviour, in order:

1. Do not attempt the action or a workaround, and do not open a pull request to get around a rejected push.
2. Comment on the issue with the reason: the action required, why it is protected, and what the maintainer must decide or do.
3. Set the issue status to Blocked on Project 13.
4. Stop work on that issue and report.

A rejected push to a default branch is treated the same way: comment the rejection text, set Blocked, stop. It is also a finding to add to the table.

## 3. Recovery from a bad push

Fix a bad push with a new commit. Never force-push.

1. `git revert <sha>` (use `-m 1` for a merge commit) on the default branch, then `git pull --rebase` and a normal push.
2. Comment on the issue with the bad commit, the revert commit, what went wrong and the current state of the branch.
3. If the revert is rejected or the damage involves a protected action (a leaked secret, a published artifact, a tag), apply section 2: comment, set Blocked, stop. Secret removal and history cleanup are maintainer work.

DevelopmentSuite also blocks force-push and deletion on `master` for everyone, so this rule is enforced there as well as agreed.

## 4. Credentials

Agents use the operator's existing git and `gh` authentication on the machine they run on. There is no new credential subsystem: no stored tokens, no service accounts, no extra secrets files, and no request for a user to paste a credential. If authentication is missing or lacks permission, the agent stops under section 2 rather than looking for another way in.

## 5. Re-checking the table

For each repository `<owner>/<repo>`, read-only:

```
gh project item-list <n> --owner GuicedEE --limit 200 --format json   # n = 7, 10, 11, 13, 14; read content.repository
gh api repos/<owner>/<repo>                                          # default_branch, archived, permissions
gh api repos/<owner>/<repo>/branches/<branch>/protection             # 404 "Branch not protected" means no classic protection
gh api repos/<owner>/<repo>/rulesets                                 # then rulesets/<id> for bypass_actors and current_user_can_bypass
gh api repos/<owner>/<repo>/rules/branches/<branch>                  # effective rules, including organisation rulesets
```

Update the table and the date when a repository is added to a board or its protection changes. Do not change any repository setting while checking.
