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

## M1 - invitation, private procedure and immutable primary checkpoint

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

## M2 - robot-secret care game in the shared graph

Added the strict CARE_GAME agreement, a persisted round executor and public
allowlisted round projection. Extracted the existing shared cards unchanged for
ordinary guessing; the study adds curated boolean facts and three nonrevealing
clues per card. The model classifies player messages without receiving the
secret; application rules choose the truthful response and spend the budget.
Human attempts choose a card at round creation; synthetic fixtures have a pinned
card offset. Compatible accepted revisions retain the secret, round ID, spent
budget and clue preferences. Explicit new rounds have a new identity and budget.

The study distinguishes questions, guesses, unsupported details, repair/help,
clues, clue refusal, typed-route switching, giving up and stopping. Final-turn
success precedes exhaustion. No-clue configurations remain executable. Typed
terms govern the readable restatement. Explicit null capabilities survive
agreement serialization. Removed the human-secret study executor/contract/tests
and obsolete assigned-revision tracker; no compatibility adapter was added.
A narrow shared control hook recognizes domain stop/pause/resume wording while
retaining Coordination transitions. A clear stop fences an in-flight receipt
before its candidate can commit, even at the interaction limit.

Actual checks:

- `CareGameTest, CareGameIntegrationTest, CoordinationLifecycleUnitTest,
  CoordinationRevisionUnitTest, GuessingGameUnitTest,
  StudyV2ProcedureIntegrationTest, StudyAssessmentTest`: **42 passed**, no skips,
  on isolated MySQL. Artifacts: `target/gptlive-acceptance-a68c4ae015/`.
- After adding the explicit zero-cost example-clue demonstration, the focused
  seven `CareGameTest` tests passed again (`target/experimentv2/m2-final-unit.log`).
- The HTTP/DB smoke negotiates/corrects, predicts/skips, accepts, plays,
  pauses/reloads/resumes, revises, wins on its final turn and exports exact
  acceptances. Separate fixtures exhaust the budget, replay duplicate inputs,
  inject recorder failures and fence a pending response with stop. No private
  card facts or form markers enter classification/negotiation requests or public
  round views.
- The first unit run exposed dropped null fields; corrected it and all 32
  initial unit/regression cases passed. An initial DB run stopped at test
  compilation due to a helper name collision; the corrected 39-case run passed
  (`target/gptlive-acceptance-8781d3f0cb/`) before final cleanup/assessment checks.
- `git diff --check` and test compilation passed. No paid provider calls.

Camera-to-clue grounding, digital movement delivery, the reduced shared cockpit
and arena remain the next milestones. Curated facts and classification are a
bounded game vocabulary, not open-domain factual reasoning. Physical camera,
human understanding, recruitment and deployed capacity remain unverified.

## M3 - shared invitation-bound cockpit

Extracted Valerian's concrete camera preview, text conversation and behaviour
board into shared custom elements and markup. Both ordinary and study entry
points mount them. The study uses one camera and renderer, text-only transport,
a Robot default independent of general preferences, and a Details fallback.
The private assigned task is visible during intention/preparation; guide,
prediction, finish, readiness and questionnaire controls remain outside the
robot conversation. Raw event/display inspection is absent in participant mode.
The dedicated study host serves the shared assets and closes generic routes.

Replaced the old participant controller and task journeys. Pending text retains
its original request identity and draft across reload. Receipt checks never
resubmit automatically or animate recovered history. Canonical history renders
inputs and replies in saved order. Finish/withdraw remain separate controls.
Camera use is unavailable during L1 play. Ordinary Valerian retains its richer
controls and diagnostics around the shared views.

Actual verification:

- Three real-app/disposable-MySQL Playwright journeys passed in
  `target/gptlive-acceptance-0381c8813a/`: L1 proposal/prediction/acceptance/full
  round/reload/readiness/post lock, aborted send/reload/same-identity recovery
  and no-agreement finish, and three-level operator allocation/authorized erasure.
  Assertions include guide clicks causing zero turns, foreign receipt and
  operator-export denial, one acceptance, private task exposure, saved event
  order, both behaviour views and immunity to saved audio/mode preferences.
- Four HTTP/MySQL cases passed (`StudyCockpitBoundaryTest` and
  `StudyV2ProcedureIntegrationTest`), artifacts
  `target/gptlive-acceptance-ad63e3c35d/`. This includes dedicated static-asset
  availability, generic-route closure and invitation/operator authentication.
- Fifteen existing renderer JS unit tests passed with
  `node --test tests/js/embodiment/*.test.mjs`.
- Seven focused ordinary Valerian browser regressions passed with voice features
  disabled in `target/gptlive-acceptance-a26ee15f32/`: initial history, live plan,
  detached view, WebGL fallback, desktop/narrow service recovery and replay
  deduplication. The detached-view case also passed with voice features enabled
  in `target/gptlive-acceptance-6f818f8a09/`.
- Reviewed the actual `cockpit-desktop.png` (1366x768 viewport) and
  `cockpit-narrow.png` (390x844 viewport) under
  `target/gptlive-acceptance-0381c8813a/browser-false/` in the first journey's
  directory. They show the shared robot, separate guide, readable terms and no
  horizontal overflow. The task collapses during coordination and the duplicate
  written preview has bounded height to keep the robot reachable.
- The first study run exposed a test race between private-form stages; explicit
  stage waits fixed it. An intermediate review found premature reply rendering;
  reading the canonical ordered events fixed it and gained a chronology assertion.
  One ordinary detached-window test timed out during concurrent builds in
  `target/gptlive-acceptance-fb87c3413e/`; both subsequent focused runs passed.
  `git diff --check` and JS syntax checks passed. No paid provider calls.

The camera-to-clue and movement-receipt paths are M4/M5. No physical camera,
human motion legibility, deployed capacity or recruitment qualification is
claimed. Arena execution and scoring remain later milestones.
