# SonarCloud coverage reconciliation

From the DevelopmentSuite root, run with Python 3.10 or newer. The tool writes to stdout and uses the standard library.

```powershell
python -B tools/sonar-coverage/reconcile.py
python -B tools/sonar-coverage/reconcile.py --format json
python -B -m unittest discover -s tools/sonar-coverage -v
python -B tools/sonar-coverage/reconcile.py --live --format json
```

The default command reproduces the tables in [SONAR-COVERAGE.md](../../docs/SONAR-COVERAGE.md) from [evidence.json](evidence.json). JSON output includes full Git and analysis SHAs, SonarCloud analysis IDs and timestamps, CI receipt fields, raw SonarCloud values and the derived dispositions. The command exits successfully when a report is rendered. Inspect each row's `exceptions` and `test_gap` for its result.

`--live` refreshes the public GitHub HEAD advertisements and the latest SonarCloud main-branch history and measurements via GET. It reads the analysis before and after the measurement query and suppresses measures if the analysis changes during the read. The GitHub Actions receipts remain pinned to the supplied evidence and are compared against the refreshed SHA and analysis ID. An unavailable live ref or analysis stays unavailable in the live report.

## Refreshing build evidence

Use the owning coverage issue on Project 18 to confirm the project key. For a new default-branch tip, find its build on the repository's Actions page and open the builder job. Inspect the checkout SHA, Maven verification summary and the **Record coverage receipt** log or job summary. Copy the sanitized JSON receipt from that step. Record the run and job URLs and the observed workflow conclusion. Where the builder did not produce a receipt, record only explicit log observations such as the Maven test counts, an XML report goal or a skipped scanner. Keep unavailable fields absent.

Compare the receipt's `analysis_id` with the main-branch history for that project. A later reanalysis on the same SHA needs its own receipt. A successful workflow, scanner invocation or SonarCloud submission does not establish XML import. The quality-gate result and an unrelated later build step can differ from the coverage receipt result.

To reconcile refreshed evidence, use `--evidence <path>` with the same JSON structure. Keep the 22 owning issues and GuicedCDI's read-only row. Each row carries its repository, SonarCloud key and issue URL, default branch and full SHA, the build evidence described above, and an analysis ID, timestamp, full SHA and raw measures when available. Use a UTC `as_of` timestamp from the observation window for reproducible analysis ages. The output includes the input build details, so use redacted excerpts and sanitized receipts.
