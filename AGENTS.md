# Shared checkout and default branches

Always work in the existing shared checkout of DevSuite and each owning
repository, including submodules. Use each repository's actual default branch.
Verify it with `git ls-remote --symref origin HEAD` when local information is
missing or stale. Do not create linked worktrees, separate development clones,
task branches or detached checkouts.

Check the branch, status and diffs before editing and again before committing.
Coordinate overlapping edits with other contributors and share changes in place.
Preserve their work. Never reset, clean, stash or overwrite someone else's changes.
If switching to the default branch would disturb existing work, coordinate first.
Stage only your own files or hunks and verify the staged diff. Keep deliveries
isolated by scope on the shared branch. Use separate build output directories
when needed. All publication and acceptance checks below still apply.

# Guiced website publication

Before every Guiced website publication or deployment, including a Website master push,
workflow dispatch or manual image rollout, run the guicedee-dependency-refresh skill
locally. Review the live Versioner audit, apply compatible updates, record retained pins
and verify affected consumers. Keep Apache Maven plugins pinned. A metadata audit or
Maven -U alone does not complete the version update.

Run the local website release checks on the final candidate with
`python tools/guiced-website-release.py` from DevSuite. The local push scripts and the
Website pre-push hook also run these checks. Stop on failures, missing prerequisites
or incomplete validation. Fix regressions and rerun before publishing. Use only the
tested revision and image. Keep this process local and leave CI unchanged.

For a fresh DevSuite checkout, install `tools/guiced-website-pre-push` as the
executable Website repository pre-push hook. Preserve any existing hooks.

# Dark Factory board work

For changes to Dark Factory boards, scheduling, review, delivery or recovery, read the [board standard](https://github.com/GuicedEE/DevelopmentSuite/blob/master/docs/DARK-FACTORY-AGENTIC-STANDARDS.md) and [unattended board checklist](https://github.com/GuicedEE/DevelopmentSuite/blob/master/docs/DARK-FACTORY-AUTONOMY.md). Keep both current. Update the affected operator guide, controller runbook, templates and regression checks with each change in behaviour. For a new board, record who owns pickup, acceptance, repair and closure. Verify the full lifecycle before declaring unattended operation.

Prefer GitHub REST wherever supported. Preserve one writer per board, native blockers, isolated delivery and independent acceptance. Deliver tested changes directly to each owning repository's existing default branch. Never force-push or open a fallback PR. Keep protected actions with the maintainer.
