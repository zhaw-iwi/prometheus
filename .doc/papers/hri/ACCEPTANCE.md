# Experiment V2 acceptance

Use JDK 21, Node/Playwright, Python with pymysql and **local** MySQL administration.
The runner provisions and removes a random schema/account, isolates compiled
classes and binds to loopback. Never use the application or a remote study DB.
All invitations, dialogue, camera frames and private answers below are invented.
Set `$db` to the private absolute path or project-relative path of the loopback
administrator file. Check the effective `GPTLIVE_MYSQL_ADMIN_*` overrides first.
The file uses `spring.datasource.url`, `spring.datasource.username` and
`spring.datasource.password`. Do not put credentials on the command line.

```powershell
python -m unittest discover -s tests/gptlive -p test_acceptance_runner.py
python -m unittest discover -s tests/gptlive -p test_paid_budget.py
python tests/gptlive/run_acceptance.py --study --browser --java-tests StudyTextBoundaryIntegrationTest,StudyCockpitBoundaryTest --database-properties $db
python tests/gptlive/run_acceptance.py --study --study-camera --browser --java-tests none --database-properties $db
python tests/gptlive/run_acceptance.py --study --study-camera --study-models --browser --java-tests none --database-properties $db
```

## Local release and recovery

```powershell
python tests/gptlive/run_acceptance.py --study-package --database-properties $db
node --test tests/hri/pacing.test.mjs
python tests/gptlive/run_acceptance.py --study-camera --study-capacity 60 --study-wave 3 --database-properties $db
python tests/gptlive/run_acceptance.py --study-camera --study-capacity 1800 --study-wave 4 --database-properties $db
```

Run the two capacity checks separately on a quiet server. MySQL Questions
is a global counter. See [interpretation and limits](CAPACITY.md).
For the package selection the runner starts the actual release JAR and
the browser driver serves scripted replies on another loopback port.
The driver checks route denial and approved shared assets, closed human
invitations, operator scope, L1 prediction, acceptance, a free clue, three
turns, post lock, four cases, three scorecards and operator review access.
The second startup uses schema validation. The driver compares persisted
scores and lock identifiers, requires zero new inference calls and analyzes
the recovered export. Review the run's `package.json`, `manifest.json`,
`package-journey.json`, `package-recover.json`, screenshots and `analysis.json`.
Keep the entire directory private. It contains a resume credential.

## Interpreting the results

The study-only commands exclude unrelated live and voice suites. Camera tests
include the three provider journeys with offline replies. Inspect the saved
1366 × 768 and 390 × 844 screenshots with their corresponding state assertions.
Use [coding](CODING_EXPERIMENTV2.md) to regenerate both analysis inputs first. The optional model test downloads actual
detector assets and runs them on generated video; it cannot establish physical
recognition accuracy. Empty, skipped, retried or unexpectedly failing cases fail
acceptance. Each run records source hashes and detects edits during execution.

Focused examples: `--study --java-tests CareGameTest,StudyTurnsIntegrationTest`,
or `--study --browser --java-tests none --study-level L3`. A browser title filter
with `--browser-grep` supports focused reruns. Such runs do not claim full coverage.
The arena browser journeys execute all three encounters per selected level;
pure scorer/resident tests exercise individual encounters and alternate branches.

## Paid tests

The 22 December qualification used the release route and a separate
owner-approved $10 ceiling. The [provider matrix](PROVIDER_MATRIX.md)
records outcomes. The following example documents the local selection.
The command requires an active allocation and its existing ledger.

```powershell
python tests/gptlive/run_acceptance.py --study --study-camera --study-level L1 --paid-core coordination-text --java-tests none --database-properties $db
```

The M7 plan and historical ledger remain closed. The Luna runner checks
`HRI_PAID_ALLOCATION` against the [dated plan](../../../tests/hri/paid-plan-luna-20261222.json)
and `target/experimentv2-luna-20261222-budget.json`. Missing, closed or
unreconciled records block billing. Keep failed reservations. A copy of
the plan alone grants no spending authority. For a subsequent campaign
obtain a new allocation, dated prices and a separate ledger.

The separate hosted runner in `tests/gptlive/hosted_study.py` checks the
app, build, operator credential, model and closed collection setting before
reserving a scenario. It takes `--allow-paid-hosted` with `arena`, `diagnostic`
or `wave` and a new restricted output directory outside Git. It requires the
Heroku CLI, `PROMETHEUS_BASE_URL` and `PROMETHEUS_ADMIN_TOKEN`. Run against an
empty work queue and check the active release first. It uses live inference
and the normal renderer. The local provider interceptor is absent. The
hosted limits count browser actions and elapsed time. Reconcile actual
usage from server inference records. Preserve all earlier failures separately.
Only the v48 baseline used `HRI_SYNC_TEST_BROWSER=1` to align synthetic
browser clocks with the server for the diagnostic and wave. The v49 checks
require this variable to be unset. Keep each `reservation.json`, `result.json`,
invitation file, export and screenshot in the restricted directory. Check
the final queue, committed receipts, recording completeness and scorecards
against a fresh SYNTHETIC export. See [capacity](CAPACITY.md) for the database
and application log measurements taken separately from the browser tests.

Artifacts are under the printed `target/gptlive-acceptance-<id>/`: source and
selection manifest, test reports, canonical journey/export, provider calls and
usage, screenshots, and package fingerprint. Provider artifacts contain invented
conversation and remain local. Review written meanings against agreements,
truth-table answers, display/renderer evidence and exact first-entry freeze;
`semanticReview:PENDING` is not a completed semantic review. Engineering findings
and actual pass/fail/not-run results belong in
[EXPERIMENTV2_RESULTS](../../../.agents/EXPERIMENTV2_RESULTS.md).
