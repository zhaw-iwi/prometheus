# Experiment V2 implementation evidence

Owner-authorized sequential milestones and per-milestone commit/push begin from
`da99aa47` on `experiment/hri-2027-coordination`. The current contract is
`.doc/papers/hri/EXPERIMENTV2.md`; the roadmap is PLAN_EXPERIMENTV2.md.
Clean-slate study replacement is authorized; legacy study compatibility is not
required. Archived participant evidence and unrelated framework functionality
remain outside the replacement scope. Paid text tests have a fresh $100 cap.

## M0 — source reconciliation and pilot contract

Read the shared graph, study admission/receipts/recorder, typed game contract,
cockpit renderer and current test runner. The existing study requires a human
secret; V2 requires a robot-held card. The application extension hooks and
unchanged shared guessing-card implementation are the reuse points. Imported
the pinned main renderer and its exact relative-import dependency closure,
without merging unrelated main changes or replacing the study application.

The contract specifies levels, procedure, questionnaire-before-arena authority,
bounded game rules, primary endpoint, scoring/review, example journeys and paid
reservation limits. The next milestone replaces active study materials and
procedure; it does not add a legacy adapter.

Actual checks:

- `python -m unittest discover -s tests/gptlive -p test_acceptance_runner.py`:
  21 passed.
- `node --test tests/hri/coding.test.mjs tests/js/hri/camera.test.mjs`:
  14 passed.
- `node --test tests/js/embodiment/model.test.mjs tests/js/embodiment/rig.test.mjs`:
  15 passed after renderer reconciliation.
- The initial DB command stopped before connection because no local administration
  properties existed. Provisioned a separate owned loopback MySQL process; no
  remote/developer database was accessed. The focused baseline command using
  `--database-properties target/experimentv2/mysql-admin.properties` and
  `--java-tests StudyTurnsIntegrationTest,StudyRecorderIntegrationTest,StudyRestartIntegrationTest`
  passed all 16 cases with no skips. Artifacts: `target/gptlive-acceptance-94ba5d7e23/`.
  The runner removed its disposable schema/account.

No provider call, human collection, deployment or physical-device trial yet.
