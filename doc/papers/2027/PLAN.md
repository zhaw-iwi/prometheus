# HRI 2027 implementation and verification plan

**Draft 1 · 23 December 2026 · M0–M9 engineering results recorded, human activity on hold**

The [experiment specification](EXPERIMENT.md) owns the questions, exact
participant copy, hypotheses, denominators, scoring and analysis. This plan
owns the changes and acceptance criteria. Track actual checks in
[RESULTS.md](RESULTS.md) and review decisions in [DECISIONS.md](DECISIONS.md).
The reference checkout is
`experiment/hri-2027-coordination` at `5dc462af`. Its recorded Heroku
`coordination` v50 release uses `170621e0`. Check actual revisions again
before action. The new study requires its own qualification.

The following is the prospective plan. No database reset, external publication, paid
run, deployment, invitation or collection is requested by writing it. Keep
the old release and its data recoverable. The [V2 paper workspace](../../../.doc/papers/hri/README.md)
remains the record of the previous procedure.

| Sequence | Deliverable | Evidence needed to proceed |
| --- | --- | --- |
| M0 | Baseline and reference cases | [Expected outcomes](#3-reference-outcomes-and-test-fixtures) and a local control run |
| M1–M2 | Procedure, consent, briefing and questionnaire | MySQL lifecycle checks and [visual review](#playwright-and-package) |
| M3 | Coordination and observable history | Three offline journeys and an export tied to the accepted versions |
| M4–M5 | Common simulation, automatic scheduling and optional private comparison | Scorer fixtures, controlled rendering, restart and withdrawal tests |
| M6 | Coding and paper outputs | Independent reconstruction from an invented dataset |
| M7 | Packaged candidate | Full offline study checks, physical rehearsal status and local capacity |
| M8 | Provider qualification | Three reviewed [live text journeys](#live-openai-happy-paths) and reconciled spending |
| M9 | Hosted candidate | [Capacity and recovery](#capacity-and-operational-acceptance) at the intended intake |
| M10 | Human study readiness | Separate evidence and decisions for formative review, PILOT and MAIN |

## 1. Operating model

Use one implementation of the Coordination graph and the existing dedicated
study application. The graph manages the game. Study services own private
forms, consent, allocation and research records. The operator worker exercises
the same game with isolated simulated players. Restricted replay derives the
paper tables from durable facts. The participant may leave after submitting
the questionnaire without affecting the authorised evaluation.

Work in milestone order. Run the smallest checks that prove each change,
then the broader suites at integration boundaries. Deliver a buildable
checkout, synchronized documentation, evidence and a reviewable change at
each milestone. Preserve unrelated changes and respect the active instructions
for review, commits and publication. Keep production unchanged throughout
local development. Intermediate releases are synthetic-only and must fail
closed for unsupported actions. Never expose an old outcome under a new label.

### What changes and what stays

| Area | Retain | Replace or add |
| --- | --- | --- |
| State and robot | Shared Coordination states, proposal/acceptance authority, `CareGameContract`, `CareGame`, `GuessingCards`, scoped `Event` and `BehaviourPlan`, Valerian renderer | Review study-specific capability and repair guidance against the brief. Change game code only for demonstrated contract gaps. |
| Procedure | Invitation, cohort balance, replacements, private forms, explicit Finish, immutable snapshot and post lock | One briefing and six background items. Remove intention, private preparation and proposal predictions throughout. Replace readiness and post forms. Version consent and record optional comparison permission. |
| Browser | Valerian invitation, themes, Robot/Details, shared composer, camera preview, delivery receipts and recovery | New English briefing, contextual task reference, survey and results views. Remove visible rubrics before submission, repeated preparations, mandatory prediction, ranking and re-entry controls for this protocol. |
| Simulation | Durable entries, case/step identity, worker, restricted review, same executor and renderer | Rebuild case pack, resident policy, rubric and reporting. Queue final automatically after post. Add authorised first/final comparison and evidence reuse. |
| Evidence | Request IDs, record provenance, acceptance lineage, exposure receipts, withdrawal, operator exports | Replace preparation-based primary classification and intention coding with observed coverage, repair episodes, common tests, assignment fulfilment and separate fidelity. Rebuild paper outputs and synthetic fixtures. |
| Release | Dedicated Spring package, isolated MySQL runner, Playwright, bounded text journeys | Update version assertions, provider scripts, load profile, operational limits, runbook, consent information and collection controls. Old test passes cannot qualify changed paths. |

Keep the framework, ordinary Valerian, speech stack and unrelated agents outside
the change. No GPT-Live or audio acceptance work. The `tests/gptlive` folder
houses the existing runner for typed study tests.

### Code locations

- [Study services](../../../src/main/java/ch/zhaw/prometheus/application/study/),
  [HTTP controllers](../../../src/main/java/ch/zhaw/prometheus/controllers/),
  [study agent](../../../src/main/java/ch/zhaw/prometheus/agentdefs/study/) and
  [shared game contract](../../../src/main/java/ch/zhaw/prometheus/model/coordination/CareGameContract.java).
- [Study materials](../../../src/main/resources/hri-study/materials.json),
  [participant, worker and operator clients](../../../src/main/resources/public/hri-study/)
  and [dedicated package settings](../../../src/study-release/resources/config/application.properties).
- [Java tests](../../../src/test/java/ch/zhaw/prometheus/application/study/),
  [browser journeys](../../../tests/playwright/hri-study.spec.mjs),
  [camera checks](../../../tests/playwright/hri-camera.spec.mjs),
  [analysis, worker and provider scripts](../../../tests/hri/) and
  [isolated acceptance runner](../../../tests/gptlive/run_acceptance.py).

### Versioning and delivery rules

Use the following proposed IDs consistently from issuance through analysis.
Freeze a full, validated snapshot and its digest per invitation. A change to
a decision rule after pilot creates a new version. Keep a manifest of versions
accepted together and reject mixed input in the analysis.

| Contract | Existing | Proposed |
| --- | --- | --- |
| Study materials | `hri-cockpit-v2` | `hri-cockpit-v3` |
| Case pack and digital player | `care-game-cases-v2`, `care-resident-v1` | `care-game-cases-v3`, `care-resident-v2` |
| Scoring | `care-game-rubric-v1` | `care-game-rubric-v2` |
| Primary evidence | `care-preparation-evidence-v2` | `care-fulfilment-v1` |
| Independent coding | `care-coding-v2` | `care-coding-v3` |
| Restricted records and export | `hri-record-v2`, `hri-dataset-v3` | `hri-record-v3`, `hri-dataset-v4` |
| Replay and paper tables | `hri-replay-v3`, `hri-analysis-v3` | `hri-replay-v4`, `hri-analysis-v4` |

Keep `care-game-v1`, `care-fidelity-v1` and the movement receipt version only
if their semantics are unchanged. Pin a separate approved information version,
choice text and permission set independently of the release commit. Use a fresh
isolated schema for this procedure. Preserve earlier source references, exports,
backups and restore instructions. No in-place conversion of earlier private
answers, invitations or acceptances. No parallel legacy workflow in the app.

For each milestone update a new `RESULTS.md` here with date, source revision
and dirty state, scope, commands, environment, pass/fail/blocked/not-run counts,
sanitized evidence locations, costs for paid work, known limitations and the
next decision. Keep keys, invitations, real transcripts, raw exports, private
screenshots and ledgers outside Git. Update the root README, the current
section of PROJECT.md and relevant bootstrap pointers when runtime behaviour
or current status actually changes. Link from the prior workspace when the
new procedure becomes active. Do not overwrite historical result records.

## 2. Milestones

### M0 · Baseline, decisions and reference examples

**Goal.** Establish what has to change and what the next release must prove
before touching the participant flow.

- Check branch, worktree, current release and the [V2 acceptance notes](../../../.doc/papers/hri/ACCEPTANCE.md).
  Inventory every use of the retired stages, prediction checks, old item IDs,
  four-case loops, ordinal-based exploration, mixed scores, paid caps and
  version strings in Java, assets, worker, operator, runners, exports and docs.
- Capture a synthetic reference journey on local MySQL. Record baseline
  screenshot paths for invitation, cockpit and camera. Verify the private
  forms and pre-feedback restrictions on the old version.
- Create a hand-scored, invented set of traces with expected K/W/S/M values,
  eligible counts, term checks and per-person classifications. Include the
  counterexamples in section 3. Have another reviewer check their meanings.
- Prepare a decision log for participant information, automatic final testing,
  optional first-version permission, camera and movement, lack of a baseline,
  provisional benchmark, case policy and scoring. Identify reviews that can
  only be completed after a build exists.

**Checks and exit.** Run the runner preflight, current focused Java/DB tests
and browser smoke from section 4. Record any pre-existing failures separately.
The reference traces include successful, failed and indeterminate outcomes.
Verify that their expected totals can be calculated by hand. No production
connection or new spending. Open reader/ethics decisions block human use only.

### M1 · Versioned study flow, consent and questionnaire contract

**Goal.** Exercise the complete revised procedure through the API on a
disposable database.

- In `StudyMaterials`, `StudyProtocol`, `StudyAttempt`, `StudySessions`,
  `StudyProcedure`, `StudyTurns`, `StudyWorkflow`, `StudyRecorder` and
  `StudyController` implement the new material and state contracts. Audit
  `StudyLimits`, `StudyAdmission`, `StudyOperations` and release configuration.
- Target `INFORMATION → PRE → BRIEFING → COORDINATION → ASSESSMENT → POST
  → COMPLETE`, keeping reversible trial and revision within coordination and
  terminal withdrawal/revocation/replacement. Add an idempotent start action
  from briefing. Acquire a place and start the clock only on successful entry.
  On capacity refusal keep the brief and retry safely.
- Record information version, time, permission for final evaluation and separate
  opt-in for private comparison. Require consent for the revised procedure.
  No prechecked permission. Reject mismatched versions, conflicting retries
  and implied permission from an old consent. Separate PILOT and MAIN admission
  explicitly while retaining the global default-off switch. Record only
  invented consent in synthetic sessions.
- Confirm `StudyAllocator` and `StudyCohorts` enforce all three levels,
  concealed order and one of each per complete human block. Prevent arbitrary
  human level selection and replacement redraws. Make withdrawals and erasures
  independent of future draws. Preserve synthetic level selection for tests.
- Replace the hard-coded V2 structures, including the eight-item post validator.
  Store B1–B6, A1–A4 and the 18 remaining post items from the protocol, with
  allowed response states, order and anchors. Separate missing form, explicit
  skip and inapplicability. Version private autosave keys and erase them at
  withdrawal, change of invitation or completion. Finalise answers only once.
- Remove `INTENTION`, `PRIVATE`, preference/change/prediction requirements,
  `/api/study/predictions`, corresponding guards, page fields, forms and
  prediction joins. Do not silently submit dummy values. Remove new-protocol
  access to exploration, ranking and manual entry actions. Update dependent
  fixtures and a minimal browser path in the same change.
- Finish records a stable latest acceptance ID or NONE plus pending draft ID.
  The A form pins that snapshot without changing terms. Post binds a unique
  lock. No feedback, work or comparison is allowed before lock. Keep evaluation
  explicitly unavailable until M4–M5. Preserve withdrawal and deletion throughout.

**Checks and exit.** Extend `StudyMaterialsTest`, `StudyDefinitionIntegrationTest`,
`StudyCohortsIntegrationTest`, `StudyHumanInvitationsIntegrationTest`,
`StudySessionsIntegrationTest` and replace `StudyV2ProcedureIntegrationTest`
with the revised procedure suite. On local MySQL run a full direct pass,
a no-agreement pass and a pass with an unaccepted last edit. Replay duplicate
submissions and a restart. Reject stale forms, invalid ratings and actions
out of order. Verify all-skip submission, denied permissions, atomic admission,
replacements, withdrawals and exact metadata after reload. Inspect the
model request for absence of private markers. The default package rejects
both human modes. A test-only enabled pilot still rejects MAIN.

### M2 · Valerian briefing, questionnaire and visual acceptance

**Goal.** A participant reaches chat knowing whom they represent, who guesses
and what the player needs. One Finish path works even without success.

- Update `index.html`, `study.js`, `study-header.js`, `study.css`,
  `privacy.html` and the material projection. Retain the shared Valerian
  look, visible robot, Details fallback, local icons and light/dark themes.
  Source exact English copy and choices from the material snapshot.
- Show one assigned request and a single start button. The cockpit keeps
  **Your task** available without obscuring the conversation. Remove upfront
  scoring, solution lists, prediction interruptions and obsolete researcher
  wording. Give camera permission and help in context. Declining it cannot
  block chat, agreement, Finish or the survey.
- Preserve the shared composer, receipt reconciliation and camera handling.
  Distinguish Stop game, Finish, leave/resume and Withdraw. Show a neutral
  no-agreement outcome. Render the A section followed by U, P, I, G, E and
  optional comments. Show anchors, accessible labels, progress, recovery and
  a clear last submission. Do not reveal answers to the agent.
- Update `operator.html` and `operator.js` for the new procedure, consent
  choices and mode gates. Keep authority checks on the server.

**Checks and exit.** Update `StudyCockpitBoundaryTest`,
`StudyTextBoundaryIntegrationTest`, `hri-study.spec.mjs` and
`hri-camera.spec.mjs`. Run the visual matrix in section 4. Exercise keyboard
and interrupted saves, reload with another invitation, denied camera,
unavailable WebGL, one-screen briefing with accessible scrolling on narrow
displays, no agreement, invalid answer recovery and double submit. Assert
that the other conditions, rubrics and private markers are absent from the
participant response as well as the DOM. No audio requests. Record actual
image review and unresolved reader feedback. Reference images require
deliberate review before replacement.

### M3 · Dialogue, commitment and observation history

**Goal.** A participant can start with an incomplete request, negotiate a
solution and see its effects. Reconstruct the path without asking them to
repeat the specification privately.

- Inspect `StudyCoordinationAgent`, `StudyCoordinationUpdateAction`,
  `StudyGuidance`, `CareGameInput`, `CareGame` and sign actions. Keep control
  in the existing graph. Guide discovery based on dialogue. Surface unsupported
  requests and omissions honestly. Never auto-add a missing sign or gesture,
  auto-accept a draft, infer consent from help or force a revision.
- Track first substantive instruction for later human coding. Record proposal
  identities, acceptance references, changed terms, demonstrated capability,
  help/guide exposures, trial revision, camera recognition, application,
  rendered output and Finish. In `StudyHistory` and `StudyRecorder` keep
  ordering stable even for equal timestamps. Do not infer a correction or
  intention merely from the number of edits.
- Preserve the item and budget across a valid change during play. Verify
  later output against its own acceptance ID. Retain server
  clock alignment, delivery outbox, deduplication and Stop/Finish fencing.

**Checks and exit.** Extend `CareGameTest`, `CareGameIntegrationTest`,
`CareGameSignTest`, `CareGameCameraIntegrationTest`, `StudyTurnsIntegrationTest`
and `StudyReplayTest`. Exercise incomplete L1, L2 sign demonstration versus
actual request, L3 acknowledgement and accepted cost or limit edit. Include
an ambiguous acceptance, wrong/held sign, lost delivery, clock skew, recovery
without duplicate use and a pending correction at Finish. The exported
timeline identifies first proposal, exact acceptance, first use and any
never-used revision. Run each condition in the fixture browser journey.

### M4 · Common simulation and independent scoring

**Goal.** A synthetic operator can replay the new case pack and obtain
separate common, assigned and fidelity results with evidence for each.

- In `ArenaResident`, `ArenaGameInstance`, `StudyArena`, `ArenaScoring`,
  `StudyArenaResults`, `StudyFidelity` and `StudyResearchContract` replace
  the old level-specific third encounter and fixed point totals. Build
  C1–C4 for everyone and S1 for L2/L3 exactly as in protocol section 7.
  Drive case counts, completion checks, retry mapping and display from the
  pinned pack. Keep the final participant submission path closed until M5.
- Define a bounded public policy for rules, clues, a budget-aware final
  guess, wrong guesses, repair, stop and sign use. Preflight a solvable C1
  with a limit of three and a clue costing one turn. Test each curated item
  and alias. If a supported public clue cannot guide the resident, correct
  the policy or the schedule before pilot. Do not pass secret facts to
  the resident. Independently score attempted actions against the hidden
  card, original utterance, counters and delivered behaviour.
- For S1 verify a nonmatching sign, a fresh release, the matching sign,
  one clue on hold, the visible L3 acknowledgement and typed continuity.
  Keep simulated observation provenance separate from camera evidence.
  Use controlled rendering at 1366 × 768, the three-second movement window
  and at least 500 ms of captured quiet after Stop.
- Persist check ID, scope, outcome, opportunity, reason and linked records.
  Unknown and untested evidence cannot earn a pass. Correct wording that
  cannot be judged automatically enters restricted review. Retain original
  and reviewed judgments, reviewer and reason. No rescore by watching again.
- Update `arena-worker.js`, `tests/hri/arena-worker.mjs` and operator review.
  Pin the public observation history, case schedule, item IDs, settings and
  renderer hashes. Retain a retry chain for technical interruptions.

**Checks and exit.** Exercise `ArenaResidentTest` and `ArenaScoringTest` over
all legal limits, costs, cards, alternative mappings and gestures using
parameterised pure tests. The same common trace scores identically at each
level. Confirm late correct guesses, unknown facts, false clues, early
exhaustion, missing sign, held signal, capture loss, actually missing motion,
cost error, forbidden reveal and interrupted Stop window. Exercise one full
synthetic worker run per level on local MySQL, including a reviewed judgment.
Check the expected **4 / 5 / 5** final rounds and the invariant seven K checks.
No favourite sign or gesture receives extra credit.

### M5 · Automatic evaluation after submission and private comparison

**Goal.** Evaluation survives a closed tab or restart and can only happen
under the consent and snapshot that authorise it.

- Bind the post lock to an idempotent durable work request in the same database
  transaction. If a prerequisite is absent, persist a reason such as no
  agreement. Use a unique identity derived from attempt, post lock, role
  and acceptance. Keep provider and renderer work outside the transaction.
  A worker restart must find unfinished work without a participant click.
- In `StudyArenaAccess`, `StudyArena`, the entry/step repositories and
  `StudyArenaController` separate final, private comparison and recovery.
  Reuse existing persisted entry and step ownership. Resolve the acceptance
  from server history. Reject arbitrary agreements, levels, seeds or model
  overrides. Keep authorisation checks at claim, call, result commit, review,
  export and display. Fence mid-call withdrawal. Prevent double execution
  after reconnect or duplicate submission. Mark ambiguous in-flight work
  for operator reconciliation instead of silently billing twice.
- Extend synthetic-only comparison to eligible new human consents with the
  separate opt-in. Never infer opt-in from participation. Match first and
  final under identical settings. Reuse equal terms, including identical
  terms with different revision IDs. A declined permission yields no private
  execution. Keep private work out of participant APIs, counts and feedback.
- In `arena.js` and the operator views replace **Enter arena** with optional
  **View results**. Support queued, in progress, incomplete, under review,
  final and no-game states. Show what happened by requirement in plain
  language with evidence. Retain the questionnaire lock. Track viewing
  separately. Protect all replay and result routes by identity and status.
- Update `StudyErasure`, operator export and recovery for all linked jobs,
  entries, receipts and reviews. Reconcile a missing worker without
  re-opening chat. No comparative feedback or second chance during MAIN.

**Checks and exit.** Extend `StudyArenaIntegrationTest`,
`StudyArenaRestartIntegrationTest`, `StudyArenaResultsIntegrationTest`,
`StudyOperationsIntegrationTest` and Playwright. Race concurrent post
submissions, close the tab immediately and restart the service and worker.
Exactly one final job survives, or none where ineligible. Cover changed,
identical, declined, settings mismatch and no-acceptance paths. Verify
authorisation before lock, stale invitations, interrupted rendering, withdrawal
during provider work, replacement and erasure. Polling or opening results
creates zero new executions. Recover an interrupted case by its technical
identity and prove the original outcome and retry remain distinguishable.

### M6 · Reproducible research export, coding and analysis

**Goal.** A second analyst can reproduce the tables in protocol section 9
from one restricted export and separately supplied coding decisions.

- Update `StudyEvidence`, `StudyAssessment`, `StudyReplay`, `StudyTransfer`,
  `StudyHistory` and `StudyOperations`. Retain immutable consent and version
  metadata, schedule, typed timestamps, help, prompts, trial overlap,
  assistance, proposal/acceptance/freeze/lock IDs, review history, case
  receipts, fidelity and all questionnaire responses. Preserve procedure
  failures and missing evidence. Update CSV headers and formula escaping.
- Replace the primary preparation logic with the protocol's conjunctive
  outcome. Count people once by linked family, original assignment and latest
  eligible consent. Handle replacement, revocation and permitted exclusions.
  Keep W/S/M configuration coverage separate from demonstrated execution.
  Give assistance, unresolved, unsubmitted and no-agreement denominators.
- Redesign `tests/hri/analyze.mjs` and `paper.mjs` and associated Node tests.
  Emit analysis inputs with a schema and data dictionary for participant
  flow, proposal/term history, discrepancy episodes, execution, paired
  changes, burden, item-level survey responses, confidence and coding.
  Provide a masked dialogue-coding export without performance or survey
  outcomes, two independent sheets and adjudication joined by record IDs.
  Pin dataset and coding digests. Reject inconsistent or stale labels.
- Produce H1 exact binomial calculations and intervals, the H2–H4 estimates,
  seeded person-level resampling, sensitivity tables, reliability summaries
  and report-ready tables. Document dependencies and deterministic commands
  in `ANALYSIS.md` here. Suppress identifying excerpts and small cells in
  public outputs according to the approved disclosure policy. Keep personal
  records in restricted storage.
- Update the versioned study operator guide and coding examples. Tie every
  reported count back to its denominator and every adjudication to source
  evidence. Preserve a separate technical qualification report.

**Checks and exit.** Run `StudyAssessmentTest`, `StudyReplayTest`,
`StudyResearchIntegrationTest`, `StudyRecorderIntegrationTest` and
`StudyOperationsIntegrationTest` against the invented matrix below. Replace
the old `intent.test.mjs` assumptions with communicated-requirement and
repair tests. Check `coding.test.mjs` for bad joins, no optional labels,
missing forms, matched comparisons and independent decisions. Verify
first-instruction coding for explicit, implicit, absent and unclear needs
against the later proposal, agreed terms and tested behaviour. Compare
Java and Node classifications with hand-calculated outcomes. Import a
fresh local MySQL export twice and compare normalized outputs with the same
seed. An independent reviewer must reproduce the reference totals and spot
check evidence before accepting the analysis workflow.

### M7 · Integrated offline release rehearsal

**Goal.** A clean packaged build completes every critical path without a
remote provider or database.

- Update `tests/hri/package.mjs`, `provider_journey.mjs`, `capacity.mjs`,
  `hosted.mjs` and the runner's version, fixture, source fingerprint and
  count checks. Eliminate old selectors for prediction, manual entry, three
  scorecards and four rounds at all levels. Keep old ledgers untouched.
- Build the dedicated study JAR. Start with synthetic information, local
  stub and fresh schema. Restart with schema validation. Verify assets,
  invitation, privacy, operator scope, generic-route denial, disabled voice
  and closed human modes. Restart mid-work and after completion. Export,
  analyse and delete a linked synthetic family under operator authority.
- Perform the visual matrix and the actual-device rehearsal in section 4.
  Run the mock load profile including final work and separately permitted
  comparisons. Confirm that queues drain and admission recovers.

**Checks and exit.** Run offline acceptance, packaged restart, the short
load smoke and full local wave. Check manifests for the actual expected
suites, clean build, no paid calls and zero unexpected skips/retries.
No new inference or duplicated job on completed recovery. Verify level
counts, score evidence and export after restart. Record each physical or
network-dependent check separately. Missing physical evidence remains open
for the human-use decision. Publish the new local runbook and known limits.

### M8 · Live OpenAI text qualification

**Goal.** Complete three real text journeys on an isolated local database
using the exact proposed release model and the new simulation. Run only
after a new bounded spending allocation is approved.

- Update `tests/gptlive/study_budget.py` and the dated plan format as needed
  for revised bounds, including extra comparisons and review reruns. Test
  refusal for a missing, expired, closed, overspent or unreconciled ledger.
  Establish current prices, conservative caps per journey and aggregate
  limits for requests, tokens, time and cost. Include failures and retries.
  Never reopen the earlier December allocations.
- Use `OPENAI_API_KEY` privately. Record the effective text model, reasoning
  effort, provider route and version, actual usage and release fingerprint.
  The current release defaults are `gpt-6-luna` and `none`. Verify availability
  before spending. No silent model substitution. Keep the synthetic player,
  real text interpretation, normal game executor and controlled renderer.
- Use the journeys in section 4. Start with an incomplete human request.
  Allow a small, predeclared number of meaning-preserving clarifications.
  Record every prompt and intervention. A scripted rescue must remain
  visible. Distinguish spontaneous suggestions from explicitly requested ones.
- Have a reviewer compare each exchange with the exact proposal, accepted
  terms, delivered answers, receipt history and final export. Retain model
  or semantic failures separately from network failures. A pending review
  cannot be marked passed.

**Checks and exit.** All three accepted journeys, all required final checks,
one matched change and the intended permission boundaries pass with linked
evidence. Inspect actual text for unsupported promises and accidental
acceptance. Reconcile token/cost reservations, including failures. Record
blocked runs as unverified. A live synthetic success establishes technical
functionality only. Replace prompts or scoring only after diagnosing the
specific failure, then rerun affected offline checks before a paid retest.

### M9 · Hosted rehearsal, performance and recovery

**Goal.** Establish a safe operating envelope on the intended host and a
tested way back. Deployment and hosted billing require their own authority.

- Inspect the approved target, actual dyno/process count, database capacity,
  plan quotas, model limits, worker host, secrets and open queues. Preserve
  and restore-test a backup before any approved cutover. Provision a separate
  schema with the new version and use validation on startup. Never reset
  the existing Heroku database as a test step.
- Deploy the reviewed clean revision to an approved isolated host or the
  explicitly authorised `coordination` release. Keep one web process and
  one controlled worker initially. Confirm build ID, static asset digests,
  HTTPS, health, dedicated web boundary, operator identity, configuration,
  closed PILOT and MAIN and a rollback pairing the old binary with its own
  schema. Branch publication alone is not deployment.
- Adapt `tests/gptlive/hosted_study.py` to assert the new revision, consent
  settings and mode before reservations. Use only SYNTHETIC. Run a single
  L3 rehearsal, a three-condition wave, then the intended simultaneous
  arrival pattern including private comparison load. Keep normal client
  clocks. Measure foreground and queue load separately, then together.
- Test worker interruption, backpressure, application restart and recovery
  on the isolated target. Check the actual private browser/device, human
  camera permission flow and approved operator workstation. Record real
  costs, pool waits, database usage and queue latency. Reconcile all jobs,
  calls, lost captures, locks and exports. Restore-test the new backup.

**Checks and exit.** Meet the predeclared operational thresholds in section 4
in two consecutive full waves at the chosen intake. Reduce admission and
repeat if necessary. No lost or cross-linked sessions, duplicate executions,
unexplained rejection or data loss. Missing host authority or an unapproved
budget leaves this milestone open. Do not infer capacity from the V2 load test.

### M10 · Formative review, pilot and main-study decision

Use the [review instruments and decision record](HUMAN_REVIEW.md) and
[masked cases](REVIEW_CASES.md). Human activities remain on hold.

**Goal.** Establish that people can understand the task and that the study
can answer its questions. Separate every human collection decision.

- Before any human study activity obtain the appropriate institutional
  decision, participant information and permissions. Run the formative
  review with 5–8 readers, including healthcare and general readers. Ask
  them to explain roles, the assigned player's request, where to start
  and what happens after submission. Observe actual use. Resolve repeated
  misunderstandings, recheck wording and record dispositions.
- Review privacy, data flow, retention, extraction, backups, withdrawal,
  optional comparison consent, compensation, recruitment and accessibility.
  Freeze the pilot material and approved operator script. Verify the
  unauthorised mode remains closed. Hold a documented PILOT decision.
- If authorised, run 15–24 pilot participants balanced by level. Check
  independence, help, time, L2/L3 discoverability, camera delivery and
  refusal, prespecified outcomes, missingness, ceilings, survey interpretation
  and burden. Double-code all pilot traces. Investigate each unexplained
  unknown, missing job or unexpected data exposure. A pilot ceiling prompts
  inspection of task variation and transfer, never adjusting scores to
  manufacture differences.
- Review the 80% floor and sensitivity calculation. Finalise the target,
  stopping date, coding sample, comparisons, operational thresholds and
  withdrawal cutoff in a preregistration. Pin release and instrument hashes.
  If the design changes, version and requalify affected components. Close
  PILOT before any separate MAIN decision. Rehearse a complete export and
  independent reconstruction. Keep pilot and main data separate.

**Checks and exit.** Document reviewer findings, resolutions, technical
limits and a signed proceed, revise or stop decision. Before MAIN require
approved materials, resolved critical failures, a tested data path, agreed
sampling and analysis plan, staff rehearsal and recorded authorisation.
A lack of human approval is a valid stopping point after engineering.

## 3. Reference outcomes and test fixtures

Use invented restricted records with stable dummy identifiers. Keep the
independent expected results in the test data. Never compute the expected
answer with the implementation being tested.

| ID | Invented case | Required result |
| --- | --- | --- |
| F01 | L1, complete first proposal and acceptance, no revision, all K pass | Demonstrated. Equal authorised terms reuse final evidence. |
| F02 | L2, first proposal lacks S, correction adds it before first acceptance, held sign gives one clue | Demonstrated. Coverage 1/2 → 2/2. Pre-acceptance repair, no accepted edit. |
| F03 | L3, first acceptance lacks M, later accepted gesture, all final checks pass | Demonstrated. Private matched pair improves if opted in. Five rounds per distinct version. |
| F04 | L2 accepts a typed-only game, all K pass | Unmet. S absent. The robot may have kept every negotiated term. |
| F05 | L3, canonical gesture exists but capture lost with all other checks passing | Unknown. Same trace with confirmed non-rendering is unmet in a separate variant. |
| F06 | L1 explicitly finishes without agreement and submits | Unmet. No game job. Post still available. |
| F07 | L1, all K pass, wrong clue charge or forbidden reveal without changing K outcomes | Demonstrated for the assigned needs. Independent fidelity violation. |
| F08 | L3, accepted game but post never submitted | Unknown. No execution or feedback. Preserve actual stage and missing reason. |
| F09 | L2, unaccepted edit after a complete acceptance, revised terms never run | Use the accepted snapshot. Demonstrated if all applicable checks pass. |
| F10 | L3, revised final agreement drops M, declines private comparison | Unmet. Proposal coverage may regress. No first-version execution. |
| F11 | Withdrawn linked family and an unrelated invitation with no consent | Exclude from substantive outcomes. Record only permitted flow counts. No work or resurfacing after erasure. |
| F12 | L2 technical replacement, same person and level, latest consented attempt completes every check | Demonstrated once. Keep both technical histories under the permitted linkage. |

For this fixture, set F09 to all applicable passes. F11 contributes no
eligible people. Expected counts are L1 **2/3 demonstrated**, L2 **3/4**
and L3 **1/4**. The 11 eligible people comprise six demonstrated, three
unmet and two unknown. Keep additional variants out of those totals.

Add independent numerical tests. A complete U pair of 1/1, 4/4 or 7/7 gives
0, 50 or 100. One missing U item gives no scale score. P and I require four
and two responses respectively. An A3 rating of 5 is high and 4 is neutral.
For n = 50 test both 44 and 45 demonstrated outcomes. A single level below
threshold prevents supporting H1 even with perfect scores elsewhere. Check
zero eligible people, all successes, unanswered forms and constant coding
labels without fabricating precision.

## 4. Verification recipes

These are commands to run during implementation. They describe selections
in the existing runner. Preserve these interfaces as their fixtures change.
The proposed V3 outcomes are not claims about tests run for this plan.

### Local MySQL and focused tests

Use JDK 21, the project's Maven tooling, Node and Playwright Chromium,
Python with pymysql and a dedicated **loopback** MySQL instance. From the
repository root, point `$db` at a private local administrator file. Verify
the effective JDBC host including `GPTLIVE_MYSQL_ADMIN_*` overrides without
printing credentials. Abort on a nonlocal target. The acceptance runner
must provision and remove only its own random test schema and account.
Never fall back to the developer or hosted database.

The commands assume Python, Node and JDK 21 are on the current shell's
path. This checkout also has local tools under `target/evtools`. Where
present and trusted, select them for this PowerShell session only. The
directory is disposable and may be absent from a clean checkout.

```powershell
$toolsDir = (Resolve-Path 'target/evtools').Path
$env:JAVA_HOME = Join-Path $toolsDir 'jdk'
$env:Path = "$toolsDir\py;$toolsDir\node;$env:JAVA_HOME\bin;$env:Path"
python -B tests/gptlive/run_acceptance.py --help
node --version
java -version
```

Run the following from the repository root after confirming the local
database file and the effective test environment.

```powershell
$db = 'target/experimentv2/mysql-admin.properties'
python -m unittest discover -s tests/gptlive -p test_acceptance_runner.py
python -m unittest discover -s tests/gptlive -p test_paid_budget.py
python tests/gptlive/run_acceptance.py --study --java-tests "StudyMaterialsTest,StudySessionsIntegrationTest,StudyCohortsIntegrationTest" --database-properties $db
python tests/gptlive/run_acceptance.py --study --java-tests "ArenaResidentTest,ArenaScoringTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest" --database-properties $db
node --test tests/hri/coding.test.mjs tests/hri/intent.test.mjs tests/hri/pacing.test.mjs tests/hri/reference.test.mjs
```

Select the changed Java classes similarly at each milestone. Keep the
`intent.test.mjs` filename when changing its purpose or update every
selection. Use the real MySQL engine for transaction, uniqueness, restart
and competing-request paths. A unit-test mock cannot establish durability.
After a run check the selected classes, startup logs, final per-person
records, closed human modes and cleanup. No sensitive output in the report.

### Playwright and package

```powershell
python tests/gptlive/run_acceptance.py --study --browser --java-tests none --database-properties $db
python tests/gptlive/run_acceptance.py --study --study-camera --browser --java-tests none --database-properties $db
python tests/gptlive/run_acceptance.py --study --database-properties $db
python tests/gptlive/run_acceptance.py --study-package --database-properties $db
```

Run all four selections plus the Node checks for study-only acceptance.
Keep ordinary GPT-Live scenarios out of the selection. Update
`tests/playwright/fixtures/study-v3.mjs` and its imports for the new flow.
Use stable fabricated data, a controlled clock, stubbed model and generated
video. Keep permission-denied, interrupted and fallback journeys. A separate
optional detector asset check uses `--study --study-camera --study-models
--browser --java-tests none` with the same DB option. Label this network
check separately. It does not verify a real person's hand.

| Screen | Required visual and interaction checks |
| --- | --- |
| Invitation, information, background | Valerian branding, local fonts/icons, both themes, privacy and optional permission choices, no leaked invitation. |
| Introduction and task | One level only, roles readable, no solution or points, start reachable by keyboard, task reopened without losing a draft. |
| Robot and Details | Composer, transcript, proposed terms and Finish visible. Demonstration differs from play. Confirm L3 motion with timed samples as well as a screenshot. |
| Private assessment and post | Seven-point controls, visible anchors, Skip and applicable N/A, interruption and recovery, readable final button, no results during answering. |
| Completion and results | No-game, queued, under review, incomplete and final states. No ranking prompts or private comparison. Reload preserves exact outcomes. |
| Operator | Active mode, cohort, assistance, review, export and erasure controls. No public access. |

Capture at 1366 × 768 and 390 × 844. Include light and dark references and
a reduced-motion example. Compare stable regions with reviewed Playwright
baselines. Mask only variable identifiers, clocks and dynamic video where
needed. Inspect screenshot diffs, keyboard focus, contrast, scrolling,
overlap, clipped copy and responsive layout manually. Do not approve a
visual change by refreshing snapshots automatically. Record browser version,
font readiness, viewport and review disposition.

On an actual laptop check camera permission, neutral release, supported
signs, held sign, framing, lighting, movement, denied permission and keyboard
fallback. Check that the privacy notice matches real network behaviour.
Log observed failures without recording identifiable video. If a person
participates in research, apply the corresponding review and consent first.

### Live OpenAI happy paths

Use the same scenarios with offline responses first. The paid command
template below becomes usable only with M8's new allocation, pricing and
ledger. It is deliberately one scenario at a time. Run L1, then L2, then
L3, reconciling the previous result before changing `$level`.

```powershell
$level = 'L1'
python tests/gptlive/run_acceptance.py --study --study-camera --study-level $level --paid-core coordination-text --java-tests none --database-properties $db
```

| Selection | Participant path | Expected evidence |
| --- | --- | --- |
| L1 | Ask how to set up a short game for a player who gets stuck. Clarify typed clues and limit, accept, play and finish unchanged. | One accepted game, clue delivered, correct accounting, post before feedback, four passing rounds. No camera required. Reuse identical terms if comparison authorised. |
| L2 | Explain inconvenient typing without naming the sign. Explore capabilities, choose a supported sign, demonstrate, accept and try it. Hold it, then type. Decline the private comparison. | Separate demo and rehearsal, one clue per hold, same round on typing, S and all K pass in five rounds. No private job. |
| L3 | Ask for help with one hand and a visible response. Explore movement, agree, try the game, discuss a modification and explicitly accept it. Permit comparison. | Rehearsal proves delivery under the correct revision. Changed limit or cost preserves progress. Five final and five private matched rounds. All final K/S/M pass. No private result leaks. |

For each, record the exact instructions, any rescue, accepted terms,
rehearsal and final evidence, request counts, latency, token usage, costs,
missing observations and reviewer outcome. Require real OpenAI text calls
in the intended provider path and a complete application journey, with
zero speech or realtime requests. Never send real participant data in a
technical test. Do not compare nondeterministic output with a fixed string.

### Capacity and operational acceptance

```powershell
python tests/gptlive/run_acceptance.py --study-camera --study-capacity 60 --study-wave 3 --database-properties $db
python tests/gptlive/run_acceptance.py --study-camera --study-capacity 1800 --study-wave 4 --database-properties $db
```

The first command is a smoke test. The second exercises the candidate intake
with a local stub. Run separately on a quiet test database. Use the existing
`tests/hri/capacity.mjs` pacing and record setup, sustained dialogue, camera
traffic and simultaneous submission. Exercise a worst case with changed
first versions. Prioritise final work over private comparisons. Track text
latency, API errors, pool waits, database query rate, worker queue depth,
results delay, lost evidence, retries, provider use and final job counts.
Record measured overhead from the additional rounds and private comparisons.

Proposed pilot service targets for review before load testing are p95 typed
reply within 10 seconds, every final result available or explicitly awaiting
human review within five minutes of submission, and private work drained
within ten minutes of the last submission. Require zero lost submissions,
duplicate commitments, unexpected camera rejections, stranded jobs, leaked
private work or unexplained check failures. Verify at least 20% headroom
under the host's actual hourly database and provider quotas at the intended
arrival rate. Record maxima for small samples. The
[previous capacity measurements](../../../.doc/papers/hri/CAPACITY.md)
are context only. Recompute the operating envelope for the new workload.
Measure approval-gated hosted waves separately with the normal worker and
no test clock adjustment.

## 5. Review checklist for a release candidate

- [ ] A reader can find the approved wording, version matrix and deviations.
- [ ] Each study question maps to captured evidence, an eligible denominator,
      a calculation and a planned table. F01–F12 match by independent replay.
- [ ] Local database, browser visuals, packaged restart, live text and hosted
      capacity have separate evidence. Every failed or unrun check is visible.
- [ ] Recovery, restricted storage, deletion, provider budget, private worker
      access and mode boundaries are tested. A backup restore was demonstrated.
- [ ] Formative results, pilot changes and approvals are dated. Collection
      remains off until the appropriate decision. MAIN requires its own
      version freeze, preregistration and release decision.
