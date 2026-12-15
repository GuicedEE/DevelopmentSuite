# Dark Factory board work

For changes to Dark Factory boards, scheduling, review, delivery or recovery, read the [board standard](https://github.com/GuicedEE/DevelopmentSuite/blob/master/docs/DARK-FACTORY-AGENTIC-STANDARDS.md) and [unattended board checklist](https://github.com/GuicedEE/DevelopmentSuite/blob/master/docs/DARK-FACTORY-AUTONOMY.md). Keep both current. Update the affected operator guide, controller runbook, templates and regression checks with each change in behaviour. For a new board, record who owns pickup, acceptance, repair and closure. Verify the full lifecycle before declaring unattended operation.

Prefer GitHub REST wherever supported. Preserve one writer per board, native blockers, isolated delivery and independent acceptance. Deliver tested changes directly to each owning repository's existing default branch. Never force-push or open a fallback PR. Keep protected actions with the maintainer.
