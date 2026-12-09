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

## M1 ? invitation, private procedure and immutable primary checkpoint

The only active material is `hri-cockpit-v1`, with cumulative L1/L2/L3 levels,
plain-language mixed-population preparation and unchanged UMUX-Lite wording.
Removed old material resources, version selectors, MAP/CONTROL assignment and
the legacy final-completion transition. Issuance freezes material, challenge-pack
and rubric versions; replacement preserves them. No assigned revision/helper is
required. Predictions can record unsure/skip against the reviewed draft.

Ending coordination captures the latest acceptance (or explicit absence) and
flags any newer draft. The private readiness response binds to that snapshot
in an append-only PRIMARY_FREEZE before post opens. Post is immutable and locks
once; completed coordination is distinct from optional arena eligibility.
Withdrawal/revocation after completion fence follow-on work. Public projections
contain checkpoint identities, not private responses. Defaults are 60 turns and
30 minutes. Existing agent ownership and receipt transactions remain in place.

Actual checks:

- Isolated MySQL suite `StudyMaterialsTest,StudyCohortsIntegrationTest,StudyOperationsIntegrationTest,StudyV2ProcedureIntegrationTest,StudyRestartIntegrationTest`: **15 passed**, no skips; artifacts `target/gptlive-acceptance-b08281d74a/`.
- Initial run `target/gptlive-acceptance-8039a81988/`: 13 passed, two failures.
  One exposed nanosecond/microsecond differences on idempotent reload; study
  timestamps now use database precision. The other assumed an arbitrary slice
  of partial shuffled blocks must contain equal counts; the concurrency test
  now owns a fresh cohort and checks complete blocks.
- `node --check` on participant and operator modules; `git diff --check` passed.
- Tests cover accepted versus absent configuration, an unaccepted newer draft,
  locked post, private marker isolation, premature eligibility denial, restart,
  concurrent allocation/replay, replacement, erasure and late access fencing.

The V2 CARE_GAME executor, shared cockpit rendering, arena execution/scoring,
full browser journeys and real-provider qualification remain later milestones.
Old task-specific tests/harness selections will be replaced with those features;
the historical all-study suite is not claimed as passing at this checkpoint.
No provider spending or deployment occurred.
