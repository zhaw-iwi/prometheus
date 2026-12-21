# Experiment V2 acceptance

Use JDK 21, Node/Playwright, Python with pymysql and **local** MySQL administration.
The runner provisions and removes a random schema/account, isolates compiled
classes and binds to loopback. Never use the application or a remote study DB.
All invitations, dialogue, camera frames and private answers below are invented.

```powershell
python -m unittest discover -s tests/gptlive -p test_acceptance_runner.py
python -m unittest discover -s tests/gptlive -p test_paid_budget.py
python tests/gptlive/run_acceptance.py --study --browser --java-tests StudyTextBoundaryIntegrationTest,StudyCockpitBoundaryTest --database-properties <local-admin.properties>
python tests/gptlive/run_acceptance.py --study --study-camera --browser --java-tests none --database-properties <local-admin.properties>
python tests/gptlive/run_acceptance.py --study --study-camera --study-models --browser --java-tests none --database-properties <local-admin.properties>
```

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

The following historical invocation is disabled for R7 until a new budget is
approved and priced for the revised materials. No real API calls were run for R7.

```powershell
python tests/gptlive/run_acceptance.py --study --study-camera --study-level L1 --paid-core coordination-text --java-tests none --database-properties <local-admin.properties>
```

See [the paid matrix](PROVIDER_MATRIX.md) and `tests/hri/paid-plan.json` before
billing. The previous $100 allocation is fully reserved. No current paid
authorization has been recorded. Local credentials are read without
copying them into the package. A persistent `target/experimentv2-paid-budget.json`
reserves $10 per attempt including failures; never delete it to reset an allocation.
Model/effort overrides inconsistent with the priced plan fail before billing.

Artifacts are under the printed `target/gptlive-acceptance-<id>/`: source and
selection manifest, test reports, canonical journey/export, provider calls and
usage, screenshots, and package fingerprint. Provider artifacts contain invented
conversation and remain local. Review written meanings against agreements,
truth-table answers, display/renderer evidence and exact first-entry freeze;
`semanticReview:PENDING` is not a completed semantic review. Engineering findings
and actual pass/fail/not-run results belong in
[EXPERIMENTV2_RESULTS](../../../.agents/EXPERIMENTV2_RESULTS.md).
