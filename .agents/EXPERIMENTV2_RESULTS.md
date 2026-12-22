# Experiment V2 implementation evidence

Owner-authorized sequential milestones and per-milestone commit/push begin from
`da99aa47` on `experiment/hri-2027-coordination`. The current contract is
`.doc/papers/hri/EXPERIMENTV2.md`; the roadmap is PLAN_EXPERIMENTV2.md.
Clean-slate study replacement is authorized; legacy study compatibility is not
required. Archived participant evidence and unrelated framework functionality
remain outside the replacement scope. The M7 $100 cap was fully reserved.

## Valerian presentation · 22 December 2026

**Deployed to Heroku `coordination` v50** from clean commit
`170621e094eff329543b6664cabd75b030e6cac6` via Heroku Git with owner approval.
One Eco web process was up. Health, root redirect, generic page denial
and unauthenticated export denial passed. Only SYNTHETIC was open.
All 32 table fingerprints matched across the release, including 13 complete
synthetic attempts, 52 cases and 1,057 receipts. The arena queue was empty.

All 23 study assets and three shared assets matched the local release JAR
after text line-ending normalization. Read-only Chromium checks passed for
entry, local fonts, help, dark mode across reload, privacy, operator login
page and idle worker. Desktop light and narrow dark invitation screenshots
matched local PNGs byte for byte. The hosted dialogue and capacity checks
below apply to earlier releases. No new invitations or provider calls.

- Heroku JAR SHA-256 · `1cf999bb5d4c5357a162a843739849ceec71c53f84969cefa9710c1c146b695f`
- Local test JAR SHA-256 · `44e48567b9b8255aa16ecae663260c4fd648bd56343ccca477935f9cd27f0e18`

Compared the [Valerian reference](https://valerian-e613edef27a0.herokuapp.com/valerian)
with the study invitation in Chromium at 1366 × 768. The reference inline
CSS matched the repository cockpit. The access card, header, theme button,
input and submit button matched in position, dimensions, background, font
family, size and corner radius in light and dark mode. The study keeps its
invitation label, About the study and Privacy. The reference comparison
used its public access page and the stored dark preference.

The participant, private forms, arena, operator and privacy pages use the
local Space Grotesk and Spline Sans Mono fonts and the pinned Bootstrap
Icons 1.11.3 font. The guide and prediction remain separate from chat.
The three-column layout puts the robot above the variable-length written
preview. Resizing the conversation keeps the latest message in view when
following and allows a reader to stay earlier in the conversation.

- `8a702df20d` passed StudyCockpitBoundaryTest. The first browser run
  passed 14/15. Only 70% of the robot stage fit with the long proposal.
  After adjusting the layout, `f879558d93` passed the focused rerun.
- `a630d35dfb` passed all ten camera and offline text journeys. The L3 sign,
  visible movement, revision and new cue were exercised. These checks use
  generated video. They preceded the conversation resize fix.
- `aa61f779f0` passed all 15 study journeys after the resize fix, including
  the full-stage, Send, scroll, theme, keyboard, recovery, exposure,
  three-level arena and operator checks. Reviewed 1366 × 768 and 390 × 844
  screenshots. Both full suites ran without skips or retries on disposable
  loopback MySQL. Final card color and spacing adjustments were checked
  against the reference separately.
- On the final files, `98a47d60e3` passed the packaged journey, simulation,
  restart, recovery and analysis with the loopback stub. All 23 packaged
  study files matched their sources byte for byte. The invitation and
  shared cockpit rerun `b7fb92d195` passed both checks. The L3 camera,
  movement and revision rerun `cabe1b2bf8` also passed.

The ordinary Valerian application, backend study protocol, invitations
and collection settings are unchanged. No live provider or participant
sessions were used for this visual work.

## R7 live text and M8 hosted checks · 22 December 2026

**The software passed one four-client wave on Heroku v49. Human
collection remains closed.** See the [text journey matrix](../.doc/papers/hri/PROVIDER_MATRIX.md)
and [capacity measurements](../.doc/papers/hri/CAPACITY.md) for per-run
evidence, delays, budgets and limits.

| Check | Result |
| --- | --- |
| Live text on isolated MySQL | L1 `a8f47d804c`, L2 `d908298b25`, L3 `dd88a6819e` passed on `gpt-6-luna`, effort `none`. Codex reviewed the synthetic exchanges, agreements and execution. L3 needed a prompt to demonstrate the nod. The scripted participant explicitly accepted a change from three to four turns in the same rehearsal round. The resulting robot earned 12/12 across four new cases. |
| Hosted v48 | Initial L3 failed despite 12/12. Two camera requests returned HTTP 400 with a laptop clock about four seconds fast. A three-client diagnostic and four-client baseline passed with adjusted test clocks. |
| Clock regression | Both +4.5 s and −30 s failed before the fix in `1b222a55ac`. An intermediate test in `ce589fe815` included client wait time. Using server receipt time, all 10 camera tests passed in `4dcd25c8fa`. Server freshness limits are unchanged. |
| Package | `f23f44c57f` passed the packaged journey, simulated play, restart, recovery and analysis on disposable MySQL. |
| Deployment | The owner approved Heroku v49 from `359720378a9b1ba4bfc21e0e69cfaad7da3f01a1`. Only the participant script changed at runtime. All 32 table fingerprints matched across deployment, including eight completed synthetic attempts. Health UP, PILOT and MAIN invitations returned HTTP 409. |
| Hosted v49 | No test clock adjustment. L3 saved both observations and earned 12/12. The 30-minute wave with four clients committed 184 repair messages and 321 camera observations. All 16 cases completed, all 38 resident criteria passed and 64 separate agreement checks were fulfilled. Another 20 checks were inapplicable and 12 had no opportunity to test the reveal policy. |
| Visual check | An L3 screenshot still showed provisional points just after API completion. The runner now checks actual points. Reopening all five v49 sessions with writes blocked confirmed all 15 final scorecards on open and reload. The strengthened check ran on saved results only. Time to automatic on-screen resolution was not measured. |
| Restricted replay | The MySQL inventory and `hri-dataset-v3` agreed on 13 synthetic sessions and 52 complete cases. All first entries matched their frozen acceptance, revision and post lock. No unresolved requests or queued work. The two client errors belonged to the initial v48 L3 check. Replaying `hri-analysis-v3` reproduced all denominators and 39 scorecards across L1/L2/L3 counts of 5/3/5. |
| Spending | The separate $10 ledger closed with all eight reservations retained ($9.875). The 542 reported calls cost an estimated $0.044681 at uncached rates. Eleven expected baseline usage records were missing. No further calls authorised. |
| Runner | 29 Python budget and acceptance tests and the Node pacing test passed. No GPT-Live, voice or physical webcam trials. |

SHA-256 fingerprints for v49 and the restricted replay

- Heroku JAR · `30dd2817fab77f254951bfcdba57de6170656d21be1ae6671deabf5e005706b8`
- Local test JAR · `d0998343c975aef73e9a027c958f81790a5152444aeccbf6ff0c280cd3084eab`
- Shared public defaults · `9174f6e8ce0726be8cfff751cf85d8a8b253bc522bcfcd86e90a92a43242721f`
- Export bytes · `5711f6b85985d81cb759aac9eef90578c0ec36b014fcddd74812b2f632e2fe9f`
- Parsed dataset using `paper.mjs` · `dcadf7295c64419fc6cc8192efa9616c853401c3c9630e2d8b53059d09064dac`

The scripted hosted requests specified the rules and the scripted local
revision supplied the desired change. Perfect resident scores occurred
even when camera evidence was missing. Evaluate independent discovery,
unprompted revision, physical recognition, score ceilings and delay
tolerance during pilot review. Pool waits, repeat waves and larger groups
remain unverified. M8 remains open for the laptop and human review steps.

## Hosted V2 release · 22 December 2026

The owner authorised reuse of the Heroku `coordination` app and its JawsDB
attachment after preservation of the 2 December study. The recovery archive
downloaded from private storage was restored on isolated MySQL. All 29 table
counts and row contents matched across 36,825 rows. The separate research
export reconciled with all published cohort counts. The original partial
router log sample had expired. No participant files belong in this checkout.

During the 08:33–08:39 UTC rollout the app was put into maintenance and
scaled down. Collection was disabled and the old information text and
version were removed. The study-release build succeeded before reset.
With the app stopped, the source still matched the verified recovery copy.
Only the predecessor tables were cleared. The 32 V2 definitions generated
on empty loopback MySQL were tested in a second empty schema and compared
with the hosted definitions. The app started with Hibernate validation.

| Check | Result |
| --- | --- |
| Build | Heroku v48 from clean `b2dee9f83a817f56402141af5240a68b48e59062`, deployed directly through Heroku Git. One Eco web process. |
| Settings | Dedicated web, tick and live disabled, collection false, four active sessions, pool maximum ten and minimum idle one. Text route set to `gpt-6-luna` with effort `none`. |
| Local package | `--study-package` run `fd69a4055d` passed the scripted browser journey, arena, restart, recovery and analysis. |
| Hosted smoke | Health UP, root redirect, nine static assets matched after line-ending normalisation, five out-of-scope paths returned 404 and unauthenticated export returned 401. Playwright loaded participant, operator and privacy pages without errors. |
| Admission | Authenticated listings showed SYNTHETIC open and PILOT and MAIN closed. Both human invitation requests returned 409. All 32 tables still contained zero rows. |
| Outstanding | No hosted dialogue, paid provider calls, hosted arena worker run, capacity trial, physical rehearsal or human collection. Retain the separate approval and funding decisions in the runbook. |

SHA-256 fingerprints for this revision

- Heroku JAR · `247db04679723d0961572ad42e04392fddd78c173655b31210491979835095f1`
- Local test JAR · `29df4aeac4a01905295a6f76e2adc61742908ba29837e72c65da52f94d4687d7`
- Shared public defaults · `9174f6e8ce0726be8cfff751cf85d8a8b253bc522bcfcd86e90a92a43242721f`

## R1 · Protocol and evidence freeze, 21 December 2026

Base fd89a87a. The revised implementation contract, coding manual and arena
rubric define version boundaries, five questions, seven guidelines, evidence
joins and optional entry. Current M7 software and evidence are unchanged.
No human comparison runs, provider calls or hosting actions. Healthcare-informed
and general-reader reviews, independent coding and human approval remain pending.
The invented cases check label consistency only. No transcript interpretation
or executor qualification is claimed.

`node --test tests/hri/intent.test.mjs` passed 10/10 on Node 22.17.
`git diff --check` passed. No generated data required.

## R2 · Private accounts

Base 6bbfca1e. The invitation freezes both account prompts. Partial answers
survive reload in the same tab. The recorded proposal gates predictions.
Disposable MySQL 8.4.5, JDK 21, Node 22.17, local inference only.
`run_acceptance.py --study --java-tests StudyMaterialsTest,StudyV2ProcedureIntegrationTest,StudyResearchIntegrationTest,StudyOperationsIntegrationTest,StudyAdmissionIntegrationTest,StudySessionsIntegrationTest,StudyCohortsIntegrationTest,StudyTurnsIntegrationTest --browser --browser-grep 'private intention|shared cockpit completes'`
with the private loopback properties passed 38 Java and two Chromium cases
in `target/gptlive-acceptance-c430199831`. Inspected both intention screenshots,
1366 × 768 and 390 × 844. No clipping. Long narrow brief requires scrolling.
No private markers found in application logs. Tests cover stale prediction,
no agreement, superseded draft, frozen priority answers, duplicate lock,
withdrawal, interruption and chat isolation. No human or paid qualification.

## R3 · Proposal and commitment history

Base cfa2fdf7, materials hri-cockpit-v2. StudyHistory uses existing records.
No database or agent changes. `run_acceptance.py --study --java-tests CareGameIntegrationTest,StudyRecorderIntegrationTest,StudyRestartIntegrationTest,StudyResearchIntegrationTest,StudyReplayTest`
passed 19 tests in 16a9ebb822. Added a restart across a revised acceptance
and reran StudyRestartIntegrationTest, 3/3 in 4cf5d95f39. Both used disposable
loopback MySQL and ignored target/gptlive-acceptance-* artifacts. The export
distinguishes an unaccepted proposal, a changed accepted limit and an unused
revision. Retry, recording rollback, exact secret and spent turn checks passed.
No automated classification of conversational intent.

## R4 · Contract fidelity

Base e90a8c42, hri-cockpit-v2, rubric v1. `run_acceptance.py --study --java-tests ArenaScoringTest,StudyReplayTest,CareGameTest,CareGameSignTest,CareGameCameraIntegrationTest,StudyResearchIntegrationTest`
on disposable MySQL passed 35/35 in target/gptlive-acceptance-9535fcf7be.
Initial a1acdbb432 had one test error selecting a typed input as JSON. Fixed
the mutation to target the response event and reran all six suites.
Full-credit L3 still scores 6/4/2 after either forbidden reveal or wrong cost.
Both are flagged independently. Sign, gesture, receipt loss, hidden output,
timing, give-up, held sign, release and fresh rehearsal checks passed.
Evidence covers recorded opportunities only. No physical sensing validation.

## R5 · Matched transfer cases

Base 2211517d. Synthetic comparisons only, initiated by the operator after
the measured submission. Four independent rounds reuse the existing worker.
Matching terms reuse evidence. Changed terms get a private run. Rehearsed
operations flag possible overlap, pending human assessment.
`run_acceptance.py --study --java-tests StudyMaterialsTest,ArenaResidentTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest,StudyArenaResultsIntegrationTest,ArenaScoringTest,StudyReplayTest`
on disposable MySQL passed 49/49 in target/gptlive-acceptance-2895f32c1f.
Initial 4bb2085fe1 exposed an ordering bug in the comparison projection.
Constructing history before comparing fixed both unmatched results.
Tests cover setting mismatch, all levels, both clue costs, limits 3/10,
missing output, retry, restart, withdrawal, erasure, ties, opt-out, private
run isolation and unchanged measured outcome. No extra human execution.

## R6 · Reproducible tables

Base f7376e88. Revised the invented exercise for the new evidence version.
Original M7 material and evidence remain in the archive. The old ignored
exports were correctly rejected until regenerated. On loopback MySQL
`run_acceptance.py --study --java-tests StudyReplayTest,StudyAssessmentTest,StudyResearchIntegrationTest,StudyOperationsIntegrationTest`
passed 15/15 in target/gptlive-acceptance-7af8ad3c2d. Node 22.17 passed
30/30 with `node --test tests/hri/intent.test.mjs tests/hri/coding.test.mjs tests/js/hri/camera.test.mjs tests/js/hri/delivery.test.mjs`.
Running tests/hri/analyze.mjs on both target/experimentv2 inputs and
repeating analysis reconciled these SHA-256 fingerprints and primary
counts in SUCCESS / NONFULFILLMENT / UNKNOWN order.

- replay-fixture.json · e2e921d64b1f0ee8812ba8013a006aee11b2e953721f77b6dae8034e70c9ee40
  · 14 people, 12 eligible. L1 1/2/2, L2 2/0/1, L3 1/1/2.
- research-db-dataset.json · 5e2e722766c0daffd01642486a4d9552416cfb54302bc18e5b4b33ab3a9e179a
  · ten synthetic people in the combined suite, three eligible.
  L1 0/1/1, L2 0/0/0, L3 1/0/0. Reruns generate fresh identities.

Human reviews and coding are pending. Only invented codes exercise
disagreement, adjudication, resolved and unresolved examples. The illustrative
precision target requires pilot evidence and owner review before MAIN.

## R7 · Revised text journeys, offline

Base 3623095d, hri-cockpit-v2, care-game-cases-v2. Ran the three R7 runner selections in PLAN_EXPERIMENTV2 on isolated MySQL 8.4.5. Boundary Java 3/3 and participant/operator Chromium 14/14 (221d52868a), generated camera and all three fixture journeys 7/7 (4efbfb2744), real detector assets with generated video 1/1 (d1aa8fe18d). The first detector attempt 76bce16e9e timed out clicking Stop camera during concurrent tests. Passed unchanged alone. An earlier invalid Java selector ran no tests. Python runner 23/23 and budget 3/3. No skipped or flaky cases in passing browser reports.

Codex engineering review of the synthetic journey reports and screenshot selections under ignored target/gptlive-acceptance-*/browser-false. L1 free clue then correct on turn three. L2 held sign, typed exhaustion, no reveal. L3 3→4 revision, two sign clues and fresh cases scoring 6/4/2. All primary checks succeeded with scripted responses. Inspected desktop and narrow intention, prediction, robot, readiness, post, denial, reduced motion, operator and results views. Narrow pages require vertical scrolling, especially to see the robot. No observed overlap. Physical recognition, human understanding and independent semantic review pending. Live OpenAI qualification NOT RUN, zero paid requests, no voice. The consumed M7 plan is rejected even if its local ledger is missing.

## M8 · Local packaging and pilot handover

Local software and handover only, 21 December 2026. Based on e18594b0
with the M8 working changes. The source manifests record dirty builds.
No change to tested files during the passing runs. Artifacts are private
under target/gptlive-acceptance-<id>. Commands in the [acceptance guide](../.doc/papers/hri/ACCEPTANCE.md)
use Java 21, Node 22.17, Chromium, Python 3.12 and loopback MySQL 8.4.5.

| Selection | Outcome |
| --- | --- |
| Python runner and paid guard | 24/24 runner, 3/3 budget. Unsafe combined selections rejected. Local historical paid ledger absent, previous allocation still closed. |
| Node coding, intent, camera, delivery and pacing | 31/31. Regenerated R6 summaries from both local inputs with unchanged denominators and outcomes. |
| --study-package | 99de074950 and final 9662d93f20 passed. Dedicated UI, generic route denial, blocked human invitations, credential isolation, a fresh L1 run and operator review access. Final export replayed SUCCESS, one rehearsal and four cases, 4/2/2 resident points. Fifteen stub calls and zero on recovery. Same freeze ID, questionnaire lock and full results after validation restart. |
| --study-camera --study-capacity 60 --study-wave 3 | 31fb9f8456 passed. Three completed entries recovered, 60.015 active seconds, zero pool waiters at four samples. |
| --study-camera --study-capacity 1800 --study-wave 4 | 4f1276d024 failed during typed send after twelve batches. Held camera request reproduced the disabled input in 042de04ca0. Kept chat editable during observation, serialized one explicit send and retained stop and exit handling. The complete rerun 539a298369 passed all four sessions and restart. |
| StudyTextBoundaryIntegrationTest, StudyCockpitBoundaryTest, StudyHumanInvitationsIntegrationTest and camera Playwright | c71f9bea1a passed 6 Java and 8 browser cases including held save and all revised fixture text journeys. |
| Focused participant and operator browser rerun | e56385f990 passed 6/6, covering private intention, completion, interrupted and duplicate sends, newer drafts and operator permissions. |
| Physical webcam, readers, live OpenAI, hosted load, human pilot | NOT RUN. No deployment, archival operation, human invitation or voice run. |

Codex inspected the final desktop privacy and three-scorecard screenshots.
The release UI matches the working files byte for byte. Reviewed R7 visual
evidence separately. Final package SHA-256 fingerprints from 9662d93f20 follow.

- JAR · 34053dbdb9daa67f95c8f218ee5fd9271ea8201d19b25e0eae4c5e6faa00065a
- Public defaults · 9b5cf630e3623581f4e0dba2939d8ec65d26a73f4192f51e9657f5ab5f72c0a6
- Materials · 42cb8ba60859d82e0cead4de7b36f2aecfbb5d15447b892d455be3c54950486c
- Analyzed dataset · ee8964c9c01483b2273ab54b2b62024ad2619e82f03825dd05c11a94f8c5b4a7

The [capacity report](../.doc/papers/hri/CAPACITY.md) records 1,800.084 seconds
including 1,645.516 s active, 32–64 s to results, zero sampled pool waiters
and 65,802 global MySQL Questions including setup. Two error entries trace
to a disconnected SSE heartbeat. The browser reported no errors and all four
completed entries recovered. The old hourly query reference would be exceeded
in one wave. No hosting or paid concurrency qualification.

[Runbook](../.doc/papers/hri/RUNBOOK.md), [draft participant information](../.doc/papers/hri/PARTICIPANT_V2.md)
and [rehearsal sheet](../.doc/papers/hri/REHEARSAL.md) are ready for owner review.
Destination, prior data preservation, cost authorisation, independent reviews,
real devices, approved information, collection and analysis gates remain open.

## GPT-6 Luna defaults · 21 December 2026

Based on ebca2b9b. The local template, production profile and study release
use `gpt-6-luna` with `none` effort. The private local copy references
`OPENAI_API_KEY`. A configuration-only Spring check matched the Windows
user variable and resolved all five purpose routes. The existing hosted
key stayed separate. Both credentials returned the expected ID from
the OpenAI model metadata endpoint. No prompts were sent to OpenAI.

- `run_acceptance.py --study --java-tests InferenceRoutingUnitTest,OpenAILanguageModelGatewayHttpUnitTest,SpeechArchitectureSourceContractTest,StudyTextBoundaryIntegrationTest,StudyCockpitBoundaryTest`
  passed 18/18 in 97178cc6c5. Python runner tests 25/25, budget tests 3/3.
- `--study-package` d2d77389a2 checked all 15 loopback requests for the
  model and effort, replayed one successful L1 session and recovered the
  frozen results with zero extra calls. Both runs used disposable loopback
  MySQL. The JAR SHA-256 was
  `4be9f05f77d00912c2b2d01e7463ed192c961bad2b641345021223065b020b2a`.
- Heroku CLI confirmed the old M7 study release already bundled Luna.
  The explicit model and effort override created v45 on the same commit.
  The web dyno failed startup on both v44 and v45. Logs report missing
  `study_arena_case` during schema validation. Health remained HTTP 503.
  No database or human collection change. The pre-existing collection flag
  remains true. Resolve the [hosting decision](handoff_experimentv2.txt)
  and verify collection is disabled before recovery.
- Prior GPT-5.2 evidence remains historical. Live Luna qualification is
  NOT RUN. A new, matching priced allocation is required.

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

## M4 - scoped camera clues and visible acknowledgement

Replaced the former SIGN_ANSWERS/CONTEXT_CHECKIN activities, contracts, task
executors and tests with the care-game sign path. Neutral release evidence
creates a server capture marker under the current round/accepted revision;
one stable recognised cue consumes it. Wrong signs, stale scopes, duplicate
observations and held hands cannot spend another clue. Demonstration evidence
never starts a round. L1 play rejects visual input. Switching to typing closes
camera clues while retaining the secret, round and spent budget.

An agreed L3 cue emits one canonical clue-plus-gesture BehaviourPlan. Explicit
Conversation movement demonstrations use the same renderer without game spend.
Unsupported before-clue timing is clarified. The shared Robot view reports
RENDERED only after two changing visible WebGL animation samples under the
versioned conditions in the pilot contract. Details, reduced motion, unavailable
graphics, hidden views and interrupted playback are separate outcomes. Reports
are scoped, canonical-event-bound and immutable, and do not establish human
perception. The dedicated participant UI has no manual observation injection.

Actual verification:

- `CareGameTest` (7), `CareGameSignTest` (7),
  `CoordinationLifecycleUnitTest` (9), `CoordinationRevisionUnitTest` (11), and
  `StudyCockpitBoundaryTest` (1): **35 passed** in
  `target/gptlive-acceptance-8db75f8cf6/`. Its three L1/operator browser journeys
  also passed after the camera transport changes. An earlier 13-case game/sign
  unit run passed before adding the unsupported-timing clarification case.
- `CareGameCameraIntegrationTest` (3) and `CareGameIntegrationTest` (4):
  **7 passed**, twice, on disposable MySQL; latest combined camera run is
  `target/gptlive-acceptance-ebd0d549d8/`. This covers one clue/one response,
  request retry, held-cue rejection, recording failure rollback without consuming
  the release, scoped movement reports, typed switching and withdrawal/L1 fences.
- **21 JS units passed**: six camera lifecycle/edge cases and fifteen existing
  renderer/model cases (`node --test tests/js/hri/camera.test.mjs
  tests/js/embodiment/*.test.mjs`).
- **Seven ordinary embodiment browser cases passed** in
  `target/gptlive-acceptance-5fd739eab9/`, including real WebGL, hidden/history
  replay semantics, native speech preservation, reduced motion, narrow/maximized
  views, detached windows and unavailable-graphics fallback.
- Three generated-camera browser journeys passed in
  `target/gptlive-acceptance-ebd0d549d8/`: L2 demonstration then wrong/unrecognised
  cue/release/correct clue/held cue; L3 visible movement and saved receipt;
  reduced-motion/Details demonstration fallback. Both game journeys reload
  without animation replay, switch to typing within the same round, finish and
  lock post. The frames and detector results are disclosed synthetic fixtures;
  they exercise the actual browser pipeline, transport and WebGL renderer.
- The initial camera run (`target/gptlive-acceptance-4fbdc59cc3/`) exposed an
  L2 refresh race: input reopened before the new server cursor was loaded. The
  client now keeps the lock through refresh and drains queued refreshes before
  resolving them. All three subsequent camera journeys passed.

Final camera browser run `target/gptlive-acceptance-b95e964e04/` passed all
three journeys after the UI status/copy cleanup, with both Robot and Details
captures at 1366x768 and 390x844 and reduced-motion fallback at both sizes.
Reviewed those view combinations across the camera runs, including the live
acknowledgement frame; the latest captures are under that run's `browser-false/`
journey directories. Obsolete v7-v9 camera screenshot baselines were removed.

Physical detector accuracy and human movement legibility remain unverified.
The real-detector network smoke was updated to V2 but has not been run here.
M5 extends interrupted-delivery verification; M6 adds the complete research
analysis/export and arena evidence. No paid provider calls have been made.


## M5 - text-only boundaries and reliable delivery

The composer now acquires its lock before cursor lookup. A newer action fences
old visual output; committed responses arriving after Stop, Finish, withdrawal
or session exit cannot replay movement. Recovery looks up the original durable
receipt and renders static history. Browser display evidence requires an actual
viewport intersection, not just insertion into the transcript. A scoped outbox
persists exact display/movement reports and retries evidence only; post may
finish before upload, but withdrawal/revocation/replacement fence callbacks.
The synthetic information text now accurately describes optional derived camera
observations and the absence of audio.

Verification on owned disposable local MySQL:

- `target/gptlive-acceptance-71f3bcbcf0/`: seven Java/API cases passed
  (`StudyTextBoundaryIntegrationTest`, `StudyCockpitBoundaryTest`,
  `CareGameIntegrationTest`). These cover generic voice denial with general live
  enabled at all levels, private-field isolation/explicit acceptance, atomic
  game operation and late evidence after post without changing frozen data.
- `target/gptlive-acceptance-9f12f33d59/`: nine browser cases passed. They cover
  L1 completion, lost pre-send and post-commit responses, duplicate send events,
  stale cursors, reload, no-agreement finish, delayed movement after Stop/Finish/
  Withdraw, exact movement-report resend, viewport exposure and operator erasure.
- `target/gptlive-acceptance-84fc4f0b23/`: three camera browser cases passed,
  including L2/L3 text-plus-sign journeys and actual L3 renderer delivery.
- Eight JS camera/outbox cases passed. Browser guards detect Audio/AudioContext,
  speech synthesis, speech recognition, MediaRecorder, peer connections and
  voice/realtime/transcription network routes. General voice preferences are
  restored before every page load. Generated camera streams require video only.

The initial Stop browser assertion counted any renderer activity, including the
new Stop response's normal settling, as a stale nod. It was corrected to inspect
the delayed event identity and ACKNOWLEDGE gesture; the canonical movement
record assertion remains independent. The final nine-case run passed.

Arena audio/round-opening checks will use the same fixture in M6A/M6B because
those surfaces are not implemented yet. No physical webcam/human qualification
or real-provider execution is claimed. Paid API usage remains $0 against the
user-authorized $100 total cap.


## M6 - restricted research export and reproducible replay

Every invitation now freezes the assigned level/material hash, TEXT channel,
capability contract, executor and evidence-rule versions alongside the existing
source/model/bounds metadata. `hri-record-v2` and `hri-dataset-v2` join private
forms/answers by identity and link readiness, primary freeze and post lock.
The pure replay reports frozen preparation, rehearsal coverage, readiness,
background, effort, operation/delivery timeline and blank independent-coder
rubrics. The exact pilot criterion/evidence mapping and inclusion rules are in
`.doc/papers/hri/CODING_EXPERIMENTV2.md`.

Primary evidence uses the exact frozen acceptance, never a newer draft or unused
revision. Missing clues/sign/movement configuration fails the applicable task;
untested or missing delivery stays unknown. Curated clue text is checked against
the restricted card/index; revealing clues fail and other noncurated wording
requires review. Incomplete recording cannot establish success. Behaviour
coverage separately retains untried endings, missing capture, observed fallback,
contradiction and absent configuration. The initial arena extension is still
pending M6A/M6B, and no arena result is fabricated from rehearsal.

The analyzer groups the latest consented attempt per person and level, preserves
replacement/assistance flow, excludes withdrawn/revoked substantive observations
and validates joins/version boundaries. Its CSV derivative has V2 fields and
keeps formula escaping. The old MAP/CONTROL analysis, navigation endpoint,
scene-sensitive withholding and unused probe fields were removed. Task/guide
prompt exposure is now reported when visible, distinct from selecting a guide
cue; queued exposure reports may upload after post while withdrawal still fences
them.

Verification:

- `target/gptlive-acceptance-85bf8a34ba/`: ten application/DB cases passed:
  care-game (4), camera/atomic evidence (3), text boundary (2), research export
  and erasure (1).
- `target/gptlive-acceptance-368e79ac8a/`: eight then-current replay/assessment
  unit cases and the L1 shared-cockpit browser journey passed. The UI assertion
  checks actual task-prompt exposure and keeps an unrequested clue unknown.
- `target/gptlive-acceptance-7032e65ba1/`: final six replay + three assessment
  units and one research DB case passed after clue/completeness checks.
- `target/gptlive-acceptance-68d233aa3d/`: the final research DB case passed,
  including delayed prompt evidence after locked post, actual form identities,
  private-marker isolation and erasure fencing.
- Nine independent coding/aggregation checks and two outbox tests pass. The
  invented dataset replay has 15 attempts, 14 people and 12 eligible observations:
  L1 success/failure/unknown = 1/2/2; L2 = 2/0/1; L3 = 1/1/2.
  Output: `target/experimentv2/analysis.json`.
- The exported application-generated L3 dataset also passed the standalone Node
  analyzer with one eligible successful preparation:
  `target/experimentv2/research-db-analysis.json`. The reported movement in this
  Java case is an explicit synthetic receipt; M4/M5 browser checks establish the
  real renderer path separately. Final compilation and diff whitespace checks
  passed.

No human coding, physical-camera qualification, human-study data or paid API
execution is claimed. First-entry arena evidence and the separate encounter
results extend this replay in M6A/M6B; exploratory entries must remain separate.

## M6A - frozen entries and independent resident execution

The participant completion page offers an optional entry of the exact accepted
configuration frozen before post, names its revision and distinguishes an
unaccepted newer draft. Entry creation is duplicate safe and captures the
acceptance, primary freeze, questionnaire lock, level, pack, rubric and current
provider/model/renderer settings. Changed model routes cannot silently resume
under an older entry. No private form enters an arena specification.

Four private game instances implement three encounters: AS_AGREED has separate
success and limit cases; MISUNDERSTANDING and CHANGES_COURSE each have one case.
The deterministic resident receives canonical delivered text and actual
renderer disposition, learns rules/signs from those replies and receives no
secret or internal agreement. Simulation signs are explicitly scoped to an
arena instance. A fixed viewport worker runs the shared renderer; leases,
committed steps and exact delivery reports survive interruption without
repeating inference or animation. Infrastructure reruns retain their original
case and link a new bounded run. The ordinary rehearsal remains unchanged.

Verification:

- `target/gptlive-acceptance-c5a116e41a/`: 25 Java cases passed: 13 resident
  units (all nine cells and alternate branches), seven sign units, four arena
  database cases and one complete application-context restart case. The DB
  coverage includes all levels, clean independent rounds, exact frozen terms
  despite a newer draft, duplicate entries/steps/reports, post gating,
  withdrawal during provider inference and rendering, linked reruns, scoped
  access and erasure. Restart reconstructs services from the same disposable
  MySQL schema and resumes the existing committed event/render lease.
  The final browser journey also passed (44.4 seconds), now entering through
  the normal participant completion page before running the renderer worker.
- `target/gptlive-acceptance-17fee735d6/`: the first L3 browser worker journey
  passed with actual RENDERED receipts and ACK_SEEN_CONTINUE. Its 1366 × 768
  screenshot was inspected: text and robot are visible without overflow.
  Browser audio/microphone/realtime guards reported no use, including fresh
  arena case creation. Java receipts remain explicitly synthetic where used.
- Final JS syntax and diff whitespace checks passed. Test-fixture errors in
  earlier runs (dependency wiring and Mockito restubbing) were fixed and are
  retained in their failed-run artifacts; they are not counted as passes.

M6B supplies scoring, human review, paired result/export replay, rankings and
the one optional exploratory re-entry. No human perception, physical webcam,
production capacity or recruitment qualification is claimed. Paid API use
remains $0 of the authorized $100 total; genuine provider journeys are M7.

## M6B - criterion scores, results, review and exploratory entries

`ArenaScoring` now evaluates the frozen assigned goals from recorded canonical
exchanges, item facts and renderer delivery. The three available point totals
are 4/2/2 (L1), 5/3/2 (L2) and 6/4/2 (L3). Missing required configuration loses
its point even when faithfully executed. Different supported configurations
can earn the same credit. Missing evidence stays provisional; ambiguous
captured clue wording is explicitly reviewable. An observed renderer fallback
differs from a lost capture. A 500 ms stop window checks the neutral ending and
absence of a further game bid. Public goals are displayed with the assigned
task and retained in invitation metadata.

Scores retain evidence identities and per-point replay links. Content hashes
make repeated reads idempotent; explicit step numbers avoid timestamp-order
ties. Operator decisions retain the original automatic state, rationale,
linked evidence, basis hash and ordered history. Ranking consent also has
ordered history. Boards require resolved complete entries and explicit opt-in,
use generated pseudonyms, preserve ties, and separate level, mode/cohort,
pack/rubric/settings and first/exploratory ordinal. Withdrawal/erasure removes
eligibility. The participant can finish with a provisional result.

After first feedback, one optional coordination window permits a changed,
explicitly accepted exploratory entry. It preserves the primary freeze and
locked readiness/post forms, adds no prediction or other questionnaire, and
links its predecessor. The research replay keeps pre-arena evidence separately
and uses only the exact first-entry configuration to resolve a primary evidence
gap or establish a contradiction. The analyzer retains three paired scores,
non-entry/incomplete flow, pending judgments and separate later/rerun counts.

Verification:

- `target/gptlive-acceptance-92996c5bf5/`: 30 combined Java cases passed:
  four real arena DB journeys, three DB result/review/ranking/re-entry cases,
  seven then-current scorer, seven care-game, six replay and three assessment
  cases. Board/review fixtures seed invented captured exchanges; the separate
  arena tests execute actual independent agents at all levels. Scoped gating,
  preserved forms/primary result, duplicate review, opt-out, ties, level/model
  separation, withdrawal and erasure are covered.
- `target/experimentv2/m6b-final-replay.log`: the final eight scorer and six
  research replay cases passed, including shuffled record order, useful versus
  answer-revealing clues, equivalent configurations, missing versus observed
  movement, original/reviewed judgments and a renewed bid after stop.
- `target/gptlive-acceptance-c3a5a7dd5c/`: L1, L2 and L3 invitation-to-result
  browser journeys passed (29.8 s, 33.7 s and about one minute). All enter only
  after locked post, run three encounters through the renderer worker, show
  provisional/final scorecards, link a clue point to its exchange, and exercise
  ranking opt-in/opt-out and finish. L3 also returns to coordination, accepts
  revised terms and submits a separately linked entry with no new private form.
  Audio guards reported no microphone, speech, transcription or realtime use.
- Desktop and 390 px scorecard screenshots were inspected: three side-by-side
  cards on desktop, stacked readable cards on narrow screens, no horizontal
  overflow, with finish and ranking controls reachable. These are digital
  renderer/layout checks, not physical-webcam or human-perception qualification.
- Nine independent Node analysis tests passed. The new application-generated
  restricted L3 export reconciles as pre-arena UNKNOWN and final SUCCESS using
  its exact completed first entry; the three scores remain separate. Artifacts:
  `target/experimentv2/arena-db-export.json`, `arena-db-dataset.json` and
  `arena-db-analysis.json`. Syntax and diff whitespace checks passed.

Earlier failed checks exposed duplicate score writes, timestamp-tied fixture
ordering and a ranking-save/render race; those were corrected and rerun.
Reviewing stop text also found the shared control closing's new-activity offer.
The study now uses a neutral closing, and the scorer rejects a renewed game bid.
The synthetic fixture records that corrected closing explicitly. Paid API use
is still $0. M7 supplies genuine provider qualification; M8 packages the build
and distinguishes engineering readiness from permission to recruit.

## M7 — genuine text-provider acceptance

The clean V2 runner now exercises normal invitation-bound participant pages,
coordination proposals/acceptance, private checkpoints, camera evidence, durable
exports and L3's complete arena. Removed obsolete guess/context/sign journeys
and the study foundation bypass. Study tests always install the care game.
Provider diagnosis corrected the final study-specific agreement schema prompt,
supported camera/nod capability wording, JSON extraction instruction and narrow
guess normalization (`a cup` -> `cup`). Deterministic game authority is preserved.
The shared coordination hook is empty for ordinary agents. Camera-release
fixtures now wait for the current capture scope; viewport checks wait for a
committed response before testing visibility.

Actual verification (local artifacts use execution-host timestamps):

- `f538c8cc71`: 234 JavaScript checks passed. Broad Java regression ran 1,120
  cases across 205 suites, with 1,116 passing and four obsolete index-only
  static markup assertions failing. The static contract now reads the shared
  component templates. This was not an uninterrupted integrated acceptance pass.
- `59e1f4dd9a`: all 40 focused Java checks passed (19 resident, seven care-game,
  14 static contracts); all three camera browser cases passed, including an L3
  revision while the camera remains active, held-sign suppression and a new
  clue after release in the same round. `761f7faf9b` also passed seven final
  sign tests, including the new deterministic sign-demo help.
- `681eff846f`: 11 of 12 participant/operator browser cases passed, including
  every level's three arena encounters, retries/fences, lost delivery, allocation
  and erasure. The remaining viewport test raced a pending receipt; after the
  harness correction it passed separately in `35d95bfebc`. Audio guards stayed
  clear. Earlier diagnostic failures remain in their artifact directories.
- Runner argument/boundary tests: 22 passed; paid reservation tests: three
  passed. The separate analysis of the three actual provider exports passed.

All genuine provider attempts used gpt-5.2, effort none, real text inference,
generated camera observations and the real digital renderer. Each reserved $10
with combined cockpit/arena limits of 32 calls, 120,000 tokens, 2,048 output per
call and ten minutes. Five L1, two L2 and three L3 slots consumed the complete
$100 authorization; one unused L2 slot moved to a diagnosed L1 retest. The
persistent ledger must not be reset and no further paid calls are authorized.

| Artifact suffix | Level | Result / diagnosed issue |
| --- | --- | --- |
| ab7d4693d0 | L1 | Incomplete proposal: generic schema omitted activity |
| 792b3c529b | L1 | Unnecessary secret-category question |
| 7b404538e0 | L1 | JSON-object request lacked explicit JSON instruction |
| f7ecec974b | L1 | Extracted `a cup` did not match the cup alias |
| f1cc8961ab | L2 | Participant flow complete; harness read absent export.events |
| 68657baecd | L1 | PASS: factual answers and correct final guess; locked post |
| 2db1038eec | L3 | Proposal substituted typed sign words for camera capability |
| 1c2e46ad8d | L2 | PASS: setup, one held-sign clue, same-round typing, exhaustion |
| 88cb21e21c | L3 | Correct revision; harness sign preceded fresh local release scope |
| 761f7faf9b | L3 | PASS: revised rehearsal/freeze, post, all three arena encounters |

Successful L1/L2/L3 used 6/7/16 provider calls respectively. All ten attempts'
known token usage estimates total $0.383635 at uncached list rates. Three failed
calls have no usage, so this is not a complete invoice total. Failed attempts
retain their reservation regardless of actual cost. Summary:
`target/experimentv2/provider-cost-review.json`.

Saved dialogue was reviewed against actual agreements and game facts. L1's
third-turn cup guess wins. L2's setup creates no game and held sign yields one
clue; its initially generic demo help was improved after that paid pass and
verified offline. L3 accepts both exact snapshots, preserves the rehearsal
round, renders the agreed nod, freezes the revision before post, and receives
separate scores 6/6, 4/4 and 2/2. Its misunderstanding includes open-question
repair, wrong-sign repair, held-sign suppression and typing; stop is neutral
with no renewed bid. Each passing artifact has `semantic-review.json` identifying
Codex engineering review, not an independent human review or participant coding.
Minor double punctuation in generated task labels remains a fluency limitation.

`target/experimentv2/provider-dataset.json` and `provider-analysis.json` reconcile
three synthetic participants. L1 primary is UNKNOWN (requested clue untried),
L2 and L3 are SUCCESS; this deliberately differs from happy-path test status.
The arena's three scores remain separate. Provider output and synthetic
transcripts stay local. Physical webcam, human movement perception, accessible
use and healthcare/general-reader review are NOT RUN. M8 covers package and
pilot-review handover; no recruitment or deployment is implied.

## M8 checkpoint — unforeseen automatic deployment

During release/runbook inspection after the M7 push, the existing
`.github/workflows/coordination.yml` was found to deploy every experiment-branch
push to Heroku `coordination`. Public GitHub Actions metadata confirms successful
deploy jobs for M6B `66e36c5a` (run 48606051919) and M7 `ab483432` (run
48612175958). A subsequent GET of the public `/actuator/health` returned HTTP
503. A successful push job therefore does not establish application health.
The cause of the 503, hosted schema contents, collection settings and any data
impact have not been determined. No authenticated remote inspection, rollback,
schema reset or collection change was performed.

This conflicts with V2's fresh-schema boundary and the roadmap's requirement
that historical deployment/collection authority not transfer to V2. The push
trigger is removed; manual dispatch remains for an explicitly reviewed release.
This prevents the handoff checkpoint from starting another deployment but does
not undo the completed deployment. Per the owner's halt condition, M8 stops
pending the deployment/data-preservation decision. Detailed continuation prompt:
`.agents/handoff_experimentv2.txt`. Local package/capacity, current participant
materials and M8 qualification remain unfinished; do not label M8 complete.
