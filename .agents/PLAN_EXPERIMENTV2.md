# Experiment V2 — from an initial intention to an observable commitment

Working plan for `experiment/hri-2027-coordination` · 21 December 2026

How does a person turn an incomplete intention into an
explicit agreement with a digital robot? Which discrepancies do they resolve
together, and does the robot honour the resulting agreement when a simulated
player behaves differently from the person who rehearsed it?

**Work in order.** Commit and push each completed milestone to the experiment
branch before beginning the next. Record verification and outstanding external
checks in the results log. Spending, deployment and human collection require
their own decisions. M8 remains open.

## Starting point

The [original roadmap at fd89a87a](https://github.com/zhaw-iwi/prometheus/blob/fd89a87a4527c8202aed9153ebb72d77ae3955fb/.agents/PLAN_EXPERIMENTV2.md)
is also available with `git show fd89a87a:.agents/PLAN_EXPERIMENTV2.md`.
Use the [implementation contract](../.doc/papers/hri/EXPERIMENTV2.md),
[coding rules](../.doc/papers/hri/CODING_EXPERIMENTV2.md) and
[arena rubric](../.doc/papers/hri/ARENA_EXPERIMENTV2.md) for the implemented
baseline. Version any new protocol before using it. Keep the
[engineering results](EXPERIMENTV2_RESULTS.md) as the evidence record.

| Baseline | What to reuse |
|---|---|
| M0–M2 | Versioned invitations, single-person procedure, shared Coordination state machine and robot-held `CARE_GAME`. |
| M3–M5 | Reduced Valerian cockpit, typed turns, camera signs, digital gestures, durable text and movement receipts. |
| M6, M6A, M6B | Restricted research export, frozen agreements, three resident encounters, evidence-linked scores, review, optional board and one exploratory re-entry. |
| M7 at `ab483432` | Real OpenAI text journeys passed at all three levels. L3 also ran the arena. Generated camera inputs and engineering review only. L1 preparation remained `UNKNOWN` because the clue was never tried. Focused fixes passed separately from the broad run. |
| M8 at `fd89a87a` | Paused. Earlier branch pushes deployed M6B and M7. The recorded health check returned HTTP 503. See the [handoff](handoff_experimentv2.txt) for subsequent hosted diagnostics. The workflow now requires manual dispatch. |

Read the [handoff](handoff_experimentv2.txt) before release work. The owner
must decide the destination, preservation of the existing database and whether
to restore the previous host. Prefer a separate V2 destination and fresh schema.
Preserve archived cohorts. Local planning and isolated tests require no access
to the existing host. The previous ten paid reservations consumed the entire
$100 allowance.

## Study design and boundaries

One person prepares a familiar-object guessing game for a fictional adult in a
care setting and then plays the resident during rehearsal. Include healthcare
practitioners, healthcare students and other students. Use plain English.
No helper, clinical knowledge, patient information or real resident is needed.

**All dialogue is written.** Participants and simulated players type. Valerian
returns written replies. Keep the camera as an optional visual input and the
digital robot as visual output. No GPT-Live interaction, Realtime session,
microphone, transcription, speech synthesis or audio playback is in scope.
Real OpenAI testing means text inference through the normal study route.

Assign one cumulative level per participant in balanced randomized blocks
within cohort. Keep replacements on the same level. The guide, persona,
cockpit, preparation window and declared capabilities follow the same rules
across levels. Keep the current pilot bounds of 60 turns and 30 minutes.
Participants may finish early, with concerns or without an agreement.

| Level | Need to convey in the brief | What counts as meeting the need |
|---|---|---|
| L1 | “Give me time to think and a written clue when I ask.” | A bounded, truthful game with agreed endings, repair without losing a turn and a usable requested clue. |
| L2 | “Sometimes typing is inconvenient. I want to ask for help with one hand.” | L1 plus a chosen camera sign that gives one clue until released. The player can continue typing in the same round. |
| L3 | “I need to see that my signal was noticed so I know whether to wait or try again.” | L2 plus an agreed, visible acknowledgement alongside the written clue. |

Publish functional goals and scoring criteria before coordination. Leave the
solution open. Keep test cards, exact prompts, branches and answer keys private.
A useful L3 example is an initially undecided signal, a demonstration, a
proposal with a thumbs-up, a correction to an open palm, rehearsal, then an
accepted nod. A held palm in a fresh case should produce one clue and the nod.
This is an invented test case. Participants need not follow it or revise.

### Shared capability and configuration contract

| Fixed by the executor | Negotiated and explicitly reviewed |
|---|---|
| Robot holds one secret per round. Truthful answers use curated facts. Valid questions and guesses consume one turn. A correct final guess wins. | Total limit of 3–10. Whether to reveal after exhaustion or giving up. |
| Wait for input. Help and open-question repair cost zero. Never name the answer in a clue. Honour refusal and a clear stop. | Clues on or off. Up to three distinct clues when enabled, each costing zero or one turn. |
| Demonstrations do not start a round. Scope fresh signals to the accepted revision and round. Require release before reuse. | L2/L3 may bind thumbs-up, thumbs-down or open palm to one clue. L3 may add `ACKNOWLEDGE` or `POLITE` alongside it. Clarify unsupported timing. |
| Keep secret and spent budget across pause, typed switching and compatible edits. Stop ends the round without another bid. | Accept revised settings explicitly. A new limit cannot erase spent turns. Start a new round explicitly for a different secret. |

A game may run while omitting a required preference. Disclose omissions. An
agent suggestion becomes a commitment only on acceptance. Fixed protections
must be tested separately from features a participant actually negotiated.

### Measurement order

1. Consent and background → assigned need → private initial intention and open choices.
2. Explore capabilities → propose and clarify → private prediction, unsure or skip
   tied to the reviewed draft → explicit acceptance in chat → self-rehearsal.
   Permit corrections, pause, reflection, renewed acceptance and unchanged finishes.
3. Finish captures the latest accepted terms or their absence and flags any
   newer draft. Record final preferences and readiness privately. Freeze those
   answers and the exact accepted revision before the post questionnaire.
4. Lock the private post questionnaire **before** simulation, scoring, results
   or board access. No second questionnaire. Preserve the optional arena,
   separate ranking opt-in and at most one exploratory post-feedback revision.
   No later attempt can replace the measured configuration.

### What the paper can establish

Retain successful preparation against the **assigned requirements** as the
primary endpoint. Keep `SUCCESS`, `NONFULFILLMENT` and `UNKNOWN` separate.
A recorded absence of agreement at the freeze or a demonstrated missing requirement is
nonfulfilment. Without a freeze or sufficient evidence, record unknown
unless a decisive failure is established. An accepted contract under the known
executor establishes the core protections. Clues and applicable signs need
delivered evidence under the frozen revision. L3 also needs visible rendering evidence. Report which
protections were actually exercised. Predeclare these additional analyses.

| Research question | Evidence and comparison |
|---|---|
| RQ1 · How do intentions develop? | Initial preferences and open decisions, first mention, capability discovery, agent suggestion, demonstration and final preference. Count new, retained, changed, dropped and unresolved requirements. |
| RQ2 · Which discrepancies are resolved? | Compare communicated requests with the first corresponding proposal, subsequent clarifications, accepted alternatives and final terms. Record failed repairs and newly introduced conflicts too. |
| RQ3 · Are commitments understood and honoured? | Compare predictions with the proposal they refer to, final intentions with accepted terms, then accepted terms with delivered behaviour in fresh cases. |
| RQ4 · What changes across modalities? | Compare common requirements across L1–L3. Report sign and acknowledgement outcomes only at applicable levels. Separate configuration gaps, recognition failures and rendering failures. |
| RQ5 · What does coordination cost? | Time, turns, help, assistance, revisions, readiness and confidence versus demonstrated outcomes. Report UMUX-LITE and the separate clarity, control, correction and effort items. |

Use each requirement as a traceable observation within one participant.
Encounters, turns, repeated attempts and revisions do not increase the number
of independent participants. This design supports process and feasibility
claims. It cannot isolate the causal effect of coordination or any individual
[poster guideline](../.doc/posters/human-robot-coordination/POSTER.md).
A randomized direct-configuration comparison would be a separate study.
Limit claims to digital behaviour in the tested situations.

## Milestones

| Order | Reviewable result | Main checks |
|---|---|---|
| R1 | Protocol and examples | Requirement-to-evidence mapping and reader review |
| R2 | Private intention and readiness forms | MySQL procedure and Playwright isolation |
| R3 | Proposal and revision history | Transaction rollback, retries and restart |
| R4 | Agreement fidelity report | Controlled contradictions and positive controls |
| R5 | Frozen transfer cases | Nine level/encounter combinations and recovery |
| R6 | Reproducible research tables | Independent coding and export replay |
| R7 | Candidate qualification | Visual checks and real OpenAI text journeys |
| M8 | Pilot handover | Packaged application, capacity and laptop rehearsal |

### R1 · Freeze the questions, evidence rules and test cases

Revise the three V2 protocol documents linked above. Map each
research question and each of the seven poster guidelines to a recorded
observation, comparison, denominator and limitation. Define what is fixed,
negotiable, observable and outside the executor. Version the materials,
evidence rule, case pack, coding manual and export changes. Preserve the M7
evidence with its original versions. Specify how to treat prompts, assistance,
missing observations, withdrawals and technical replacements before collection.

#### Verification

Create invented examples with expected labels for all levels.
Include an unspecified preference later discovered, an unspoken preference,
a deliberate alternative, an unnoticed conflict, an attempted but unsuccessful
repair, no change, no agreement and missing movement evidence. Include one
faithful configuration that misses the brief and one that meets the brief but
violates a preference. Review wording with a healthcare-informed reader and
a general reader before human use. Record any pending reviews explicitly.

#### Acceptance criteria

Every proposed finding can be traced to evidence. The reviewed
examples distinguish discovery, misunderstanding, deliberate preference change
and execution failure. Record the simulation participation decision described under R5.

### R2 · Capture intent without supplying the solution

Update [materials.json](../src/main/resources/hri-study/materials.json),
`StudyMaterials`, `StudySessions`, `StudyProcedure` and the participant page.
Ask for an initial free-text intention before showing implementation choices.
Allow “undecided”, “no preference” and “skip” distinctly. At readiness, ask
what now matters, what changed and why, without copying accepted values into
the answer. Keep predictions tied to draft revisions. Capture overlapping
practice, training and student status plus prior robot and chatbot experience.
Keep private answers outside agent prompts, event history, public views and logs.

#### Verification

Extend `StudyMaterialsTest`, `StudyV2ProcedureIntegrationTest` and
`StudyResearchIntegrationTest`. On disposable MySQL, resume a partially
completed form, reject stale predictions, freeze the last acceptance despite
a newer draft and submit post once. Test a no-agreement finish, withdrawal
and a unique private marker that must never reach the provider. In Playwright,
inspect private versus chat controls, keyboard use and an interrupted submission.

#### Acceptance criteria

Reload preserves the correct answers and revision. Saving a form or
clicking a guide never sends a chat turn, accepts a proposal or spends a game
turn. A participant can finish without inventing a preference.

### R3 · Reconstruct proposals, corrections and commitments

Keep [StudyCoordinationAgent](../src/main/java/ch/zhaw/prometheus/agentdefs/study/StudyCoordinationAgent.java)
on the shared Coordination graph.
`StudyCoordinationUpdateAction` validates activity changes and `CareGame` owns
the round. Keep research interpretation in
[application/study](../src/main/java/ch/zhaw/prometheus/application/study). Reuse the
existing `StudyRecorder` turn, draft, acceptance and delivery records. Add
only missing identifiers or evidence to `StudyEvidence` and `StudyReplay`.
Link each requirement to the relevant event, proposal, correction, acceptance,
rehearsal and freeze. Record author, order, old/new value, guide exposure and
first observed use. Keep human interpretation separate from observed facts.

#### Verification

Extend `CareGameIntegrationTest`, `StudyRecorderIntegrationTest` and
`StudyRestartIntegrationTest`. Rehearse an accepted game, revise just the
limit, reject a stale acceptance and reload. Verify the same secret, spent
turns and unchanged rules. Retry a lost response, inject a recording failure
and confirm one committed change or full rollback. Test a rejected revision
and an accepted but unused revision.

#### Acceptance criteria

From the restricted export alone, reconstruct the first proposal,
first acceptance, final acceptance and actual use without relying on mutable
agent state. A correction request, a committed change and demonstrated
improvement are three distinct observations.

### R4 · Test fidelity independently of resident points

Extend [StudyReplay](../src/main/java/ch/zhaw/prometheus/application/study/StudyReplay.java)
and [ArenaScoring](../src/main/java/ch/zhaw/prometheus/application/study/ArenaScoring.java)
to report execution fidelity. Keep resident points unchanged. Check each
testable commitment against the exact accepted `CareGameContract` for that
round. Cover budget, clue availability and cost, sign mapping and release,
movement identity and timing, and reveal after exhaustion or giving up.
Compare actual answers, counters and renderer evidence. Mark absent opportunity,
lost evidence and ambiguous wording separately. Never infer human understanding
from a display receipt.

#### Verification

Extend `ArenaScoringTest`, `StudyReplayTest`, `CareGameTest` and
`CareGameSignTest` using the invented L3 fixture and a small local DB journey.
Start with a faithful execution. Change one fact at a time.

| Challenge | Required result |
|---|---|
| Append the answer to an exhausted ending with `revealAtEnd=false` | The ending can still earn its resident point. Flag a reveal violation. |
| Freeze `clueCost=1` but leave the counter unchanged on a delivered clue | Flag the cost discrepancy even if the clue is useful. |
| Replace one agreed sign or gesture only in the delivery | Identify the conflicting event. A different consistently agreed and executed alternative passes. |
| Hold a sign, release it and signal again | One clue before release and at most one further clue after a fresh signal. |
| Lose the movement receipt or explicitly report a hidden renderer | Distinguish unknown capture from observed non-rendering. Neither proves perceived movement. |

#### Acceptance criteria

Both previously demonstrated full-score discrepancies fail their
specific fidelity checks. Classify each term as fulfilled, violated, untested,
unknown or inapplicable. Each verdict links to terms and observations.
Replaying the same evidence twice gives the same labels and resident scores.

### R5 · Evaluate transfer to fresh resident situations

Reuse `StudyArena`, `ArenaGameInstance`, `ArenaResident` and
the controlled renderer. Each scored first entry runs the final frozen
agreement in four independent rounds. The deterministic resident reads
delivered text and observed movement only. Keep the private brief, game state,
grading key and secret inaccessible. Use the same game executor as rehearsal.
Keep case wording and cards unseen during preparation. Record if a participant
happened to rehearse an equivalent situation.

| Encounter | All levels | Additional probes |
|---|---|---|
| `AS_AGREED` | Separate success on the final guess and exhaustion cases. Ask for a clue and check factual answers, cost and ending. | L2/L3 use the agreed sign. L3 checks the accompanying movement. |
| `MISUNDERSTANDING` | Repair an open question for free, then continue the same round. | L2/L3 try a wrong sign, then hold the agreed sign. L3 branches on whether the movement was observed. |
| `CHANGES_COURSE` | Respect the simulated player's decision. | L1 declines clues and continues. L2 switches to typing without reset. L3 stops with no new bid during the recorded window. |

#### Proposed paired analysis

Compare the first accepted and final frozen
versions under identical case seeds, rubric, model settings and renderer.
Run only after post lock and within the approved consent scope. Keep any
additional first-acceptance run private, outside the participant entry count,
board, primary outcome and optional revision. Reuse the same evidence for
identical versions. Preserve unchanged, improved, worsened and indeterminate
pairs. Separate changed intentions from better execution of unchanged terms.
Use earlier proposals for content comparisons only. Never execute an
unaccepted draft.

#### Decision before collection

Default to the current optional arena. Report
entry and non-entry by level, including participants without agreements.
Keep `preArenaPrimary` alongside the existing first-entry-augmented `primary`,
since optional entry can resolve unknowns or uncover violations. If approved
for broader research simulation, explicitly describe consent, withdrawal,
cost and hidden execution for all eligible frozen configurations. Keep viewing
results and publishing a score voluntary. Without approval, restrict paired
execution to the authorized subset and disclose selection limits.

#### Verification

Extend `ArenaResidentTest`, `StudyArenaIntegrationTest`,
`StudyArenaRestartIntegrationTest` and `StudyArenaResultsIntegrationTest`.
Cover all nine level/encounter combinations, limits 3 and 10, both clue costs,
missing acknowledgement, stop and interrupted capture. Reject pre-lock access.
Restart during a pending step and renderer lease. Verify no duplicate inference
or animation, no cross-round state, no replacement of the measured freeze,
and no late work after withdrawal. Erase linked evidence with the participant.

#### Acceptance criteria

Every measured result resolves to the exact frozen acceptance and
post lock. Separate participant re-entry, private comparison and technical
rerun identities. Verify provisional review, same-setting ties, opt-out and
withdrawal. Report the three encounters separately.

### R6 · Reproduce the paper's tables and interaction examples

Extend `StudyAssessment`, `tests/hri/analyze.mjs` and the coding
manual. Use the latest consented attempt per person under the current inclusion
rule. Retain linked attempts for technical and assistance counts. Keep
SYNTHETIC, PILOT and MAIN separate. Preserve unconsented, withdrawn, revoked,
replaced, early, technical, unresolved and absent-arena paths in the appropriate
flow counts. Respect deletion across exports and derived files.

Two coders independently link claims to evidence IDs. Code initial intent
before inspecting later results to avoid interpreting omissions in hindsight.
Record who initiated a requirement, whether it was prompted, the discrepancy
and attempted repair, any deliberately accepted alternative and subsequent
use. Distinguish “no opportunity” from “opportunity left unresolved”.
Preserve both initial labels, report agreement before adjudication and document
the resolution. Never classify an unspoken preference as an ignored instruction.

Produce the following from one versioned restricted dataset.

1. Participant flow, primary outcomes and evidence coverage by level, including
   unknowns and the change in classification after optional arena evidence.
2. Requirement histories from initial intention to final delivery, with one
   resolved and one unresolved example suitable for authorized redaction.
3. First versus final terms, repair opportunities and outcomes, paired case
   results, missing pairs and readiness versus observed fulfilment.
4. Effort, assistance, demonstrations, prior experience and questionnaire
   summaries. Score UMUX-LITE on complete pairs only. Keep exploratory items
   separate. Specify participant-level uncertainty estimates and sample-size
   rationale before MAIN.

#### Verification

Extend `StudyReplayTest`, `StudyAssessmentTest` and
`tests/hri/coding.test.mjs`. Compare hand-labelled invented cases with a
fresh local DB export. Reject broken joins, duplicate records and incompatible
versions. Verify that re-entry cannot overwrite the primary result. Repeat
analysis on the same input and reconcile every count, including unknowns.

#### Acceptance criteria

The tables can be regenerated without provider calls. Record the
analysis version, dataset fingerprint and expected counts. Report human coding
as pending until independent reviewers have actually completed it.

### R7 · Qualify the revised study with text-only journeys

Extend the existing Playwright fixtures and
[provider_journey.mjs](../tests/hri/provider_journey.mjs). Keep deterministic regressions, network
detector checks and real OpenAI text calls in separate runs. Use the normal
invitation-bound participant UI and restricted export in each full journey.
Exercise incomplete requests and natural corrections as well as fully
specified requests. Never feed a private answer to the agent to force a pass.

#### Playwright visual checks

Extend `hri-study.spec.mjs` and
`hri-camera.spec.mjs`. Use generated camera frames and controlled detector
results for repeatable L2/L3 checks. Review saved screenshots at **1366 × 768**
and **390 × 844**. Pair each visual check with a state or evidence assertion.

| Screen or action | Visible result and matching assertion |
|---|---|
| Task, private intention and prediction | Clear recipient, readable prompts and keyboard focus. Saving emits no agent event. |
| Demonstration, draft, correction and acceptance | Robot and Details agree with current terms. Demonstration costs zero. Only explicit chat acceptance activates the reviewed version. |
| Rehearsal and failure recovery | Distinguish recognized, delivered and rendered. Check camera denial, wrong/held sign, reduced motion, hidden view, interrupted send and reload without replay. |
| Finish, readiness and questionnaire | Finish and withdrawal remain reachable without an agreement. A newer draft is labelled. No early results or board. |
| Arena and operator review | Three readable scorecards, provisional evidence, exchange links and opt-in removal. The private comparison stays invisible to participants. No survey after feedback. |

Inspect actual screenshots for clipping, overlap, horizontal scrolling,
unreadable labels and unreachable controls. Keep audio and Realtime guards on.
The real-detector smoke uses generated video and downloads detector assets.
Physical webcam accuracy and whether people understand a nod need a laptop pilot.

#### Real OpenAI text happy paths

Use one invented participant per level on
the candidate build. These are target journeys for the revised driver. The
archived M7 driver supplied a complete proposal and skipped prediction.
The revised driver now exercises incomplete requests and predictions offline.
The live text run still requires a new allocation.

| Case | Participant journey | Required evidence |
|---|---|---|
| L1 | Begin with an incomplete request, clarify a three-turn game, predict, accept, request a free written clue, ask two questions and guess correctly on turn three. | No early game, reviewed terms match the snapshot, displayed clue costs zero, final guess wins, readiness and post lock persist. |
| L2 | Ask how to request help without typing, demonstrate a supported sign, choose the mapping, accept, hold the sign, switch to typing and exhaust the allowance. | Demo gives no game clue. Hold gives one. Same round and budget after switching. Honour the agreed reveal policy. Finish without revision. |
| L3 | Discover and demonstrate a nod, agree a sign and acknowledgement, rehearse, revise the limit from three to four, explicitly accept again, release and repeat. Freeze, lock post and enter the arena. | Two distinct accepted snapshots, stable rehearsal round, correct movement and fresh cue. Four independent case rounds, all three scorecards, separate fidelity checks and no further questionnaire. |

Use real text inference wherever the normal executor calls the model. Retain
deterministic residents, curated game facts, generated sign inputs and the real
digital renderer. Inspect the written exchanges against the corresponding
terms and observed actions. Exact generated wording is unnecessary. Require
actual provider usage, no private markers in provider requests, correct commitments, no extra
contributions and zero audio use. Report a successful engineering journey
separately from the participant's preparation and fidelity labels.

#### Acceptance criteria

All required offline selections pass with no skipped, empty, flaky
or missing journeys. Record per-case technical and semantic outcomes, reviewer,
versions, usage, failures and artifacts. A pending review is incomplete.
Without fresh spending authority, finish the offline checks and mark real
provider qualification **NOT RUN**. Never transfer the M7 pass to new material.

### M8 · Package, rehearse and hand over for pilot review

Resume release work after the deployment and archive decision in the handoff.
Keep human collection disabled. Use a fresh schema and the dedicated study web
boundary. Align the release model and effort with the qualified text route,
and align configuration templates with `StudyLimits`. Update the active README,
runbook, implementation and capacity notes, participant information, privacy,
schema and recovery instructions. Remove obsolete helper instructions. Update
`PROJECT.md`, `.agents/CONTEXT.MD` and the results record when implementing.

#### Package smoke test

Inspect a `study-release` JAR for local credentials,
configuration and fixtures. Start it against disposable MySQL with an external
loopback text stub, dedicated routes and synthetic invitations. Check allowed
assets, blocked generic routes and operator authorization. Complete a fresh
rehearsal, freeze, post lock, three encounters, review and export through the
packaged application. Verify restart recovery. Existing health and static page
checks alone do not exercise this journey.

#### Operational checks

Run a short capacity diagnostic, then the intended
sustained wave. Measure errors, pool waits, query load, time to results and
recovery. Check pacing against the real turn and time bounds before a long run.
Report the tested concurrency and duration only. Generated cameras and a
deterministic provider cannot qualify hosted capacity or paid concurrency.

#### Pilot handover

Supply a one-person laptop rehearsal sheet for lighting,
webcam permission and denial, sign recognition and release, nod legibility,
reduced motion, keyboard navigation, readability, interruption, early exit and
independent completion. Check whether readers can distinguish private forms,
chat, rehearsal, simulated play and scoring. Record devices and observed issues.

#### Acceptance criteria

Deliver the build and configuration fingerprints, reviewed screenshots,
matrix of passes, failures and unrun checks, replay tables and unresolved risks.
Before recruitment, confirm study review, voluntariness, consent, data flows,
retention, publication, withdrawal and deletion arrangements. Pilot separately
from MAIN. Use pilot evidence to check ceiling effects, burden, comprehension
and missing data. Freeze the final protocol and analysis before MAIN. Stop for
owner review. This milestone does not open collection.

## Verification commands

Use JDK 21, the repository Node/Playwright dependencies, Python with `pymysql`
and a disposable **loopback MySQL** administrator configuration. The [results log](EXPERIMENTV2_RESULTS.md) records actual runs. The [runner](../tests/gptlive/run_acceptance.py) creates and removes its own
schema and account. The application default points to a remote database.
Never use that default, bare integration tests or the default Playwright
web server for this study. The runner's `gptlive` directory name is historical.

From the repository root in PowerShell, set `$db` to the actual private local
file. Check that environment overrides also reference the owned loopback server.
Run only the selections relevant to the milestone.

```powershell
$db = 'target/experimentv2/mysql-admin.properties'
$runner = 'tests/gptlive/run_acceptance.py'
python -m unittest discover -s tests/gptlive -p test_acceptance_runner.py
python -m unittest discover -s tests/gptlive -p test_paid_budget.py

# R2 and R3. Scoped procedure, game, receipts and persistence.
python $runner --study --database-properties $db --java-tests 'StudyMaterialsTest,StudyV2ProcedureIntegrationTest,StudyResearchIntegrationTest,StudyRecorderIntegrationTest,StudyRestartIntegrationTest,CareGameIntegrationTest'

# R4 and R5. Replay, camera, independent cases and delivery.
python $runner --study --database-properties $db --java-tests 'CareGameTest,CareGameSignTest,CareGameCameraIntegrationTest,ArenaResidentTest,ArenaScoringTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest,StudyArenaResultsIntegrationTest'

# R6. Generate a fresh replay fixture before the independent Node checks.
python $runner --study --database-properties $db --java-tests 'StudyReplayTest,StudyAssessmentTest'
node --test tests/hri/coding.test.mjs tests/js/hri/camera.test.mjs tests/js/hri/delivery.test.mjs
node tests/hri/analyze.mjs target/experimentv2/replay-fixture.json target/experimentv2/analysis.json

# R7. Study-only browser suites with fixture text inference.
python $runner --study --database-properties $db --java-tests 'StudyTextBoundaryIntegrationTest,StudyCockpitBoundaryTest' --browser
python $runner --study --database-properties $db --java-tests none --browser --study-camera

# Separate detector asset smoke. Requires network access for downloads.
python $runner --study --database-properties $db --java-tests none --browser --study-camera --study-models

# M8. Fresh package, schedule, short diagnostic and local four-session wave.
python $runner --study-package --database-properties $db
node --test tests/hri/pacing.test.mjs
python $runner --study-camera --study-capacity 60 --study-wave 3 --database-properties $db
python $runner --study-camera --study-capacity 1800 --study-wave 4 --database-properties $db
```

The inherited `--study-acceptance` selects repository-wide Java and JavaScript
suites. Use the focused study selections above for this text-only plan.
The capacity restart check reopens completed entries. The focused packaging
selection runs a fresh journey through the JAR. Pending case recovery has
separate integration tests. See [capacity](../.doc/papers/hri/CAPACITY.md)
for the 36-second schedule and the distinction between total duration,
active interaction and observation of results.

### Paid OpenAI text verification

The following example is conditional on fresh
owner authorization. Preserve `target/experimentv2-paid-budget.json` and the
consumed [M7 plan](../tests/hri/paid-plan.json). Reconcile the ledger on a new
machine. Absence of ignored files grants no funds. Before calling the API,
verify current pricing, freeze a new allocation, route, effort, per-level
attempts, request and token ceilings, elapsed time and stop conditions. Align
the runner, budget checks and [provider matrix](../.doc/papers/hri/PROVIDER_MATRIX.md).
Test reservation handling including failures. Reserve before each launch, count
failures, stop on unexpected usage and never automatically retry.

```powershell
# One authorized case per invocation. Select L1, L2 or L3.
python $runner --study --study-camera --study-level L1 --paid-core coordination-text --java-tests none --database-properties $db
```

### Review record

Keep credentials, raw transcripts, restricted exports and run screenshots out of Git.
Use invented data for software checks. For each milestone record commands,
build and material versions, observed outcomes, artifact locations and known
limits in [EXPERIMENTV2_RESULTS.md](EXPERIMENTV2_RESULTS.md). Update the
[acceptance guide](../.doc/papers/hri/ACCEPTANCE.md) and
[provider matrix](../.doc/papers/hri/PROVIDER_MATRIX.md) with actual coverage.
