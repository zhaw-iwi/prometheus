# HRI 2027 engineering evidence

## M0 · Local baseline on 23 December 2026

**Scope.** V2 code at `5dc462af` on `experiment/hri-2027-coordination`.
The pre-existing untracked files were EXPERIMENT.md and PLAN.md. GitHub
origin matched the local commit. The most recent documented release is
Heroku `coordination` v50 from `170621e0`. No production queries, changes
or paid requests. Human invitations stay closed. See the
[change inventory and decisions](DECISIONS.md) and [milestones](PLAN.md).

**Environment.** Local JDK 21, Node 22, Python 3.12 and MySQL 8.4 on
loopback. The acceptance runner created independent random schemas.
Each run retained a version manifest and private test outputs under
`target/gptlive-acceptance-<id>/`. No credentials, images or raw records
belong in this report. Use the [PowerShell setup](PLAN.md#local-mysql-and-focused-tests).

| Check | Result |
| --- | --- |
| Runner and budget unittest discovery from PLAN | 25 + 4 passed |
| Node coding, intention and pacing tests | 23 passed |
| `node --test tests/hri/reference.test.mjs` | 2 passed, covering 12 synthetic cases plus three variants |
| Java study selection below | 60 passed, zero skipped, including private-form isolation, turn authority, post lock, case resume and withdrawal |
| Playwright study `017263f460` | 15 passed, no skips or retries. Includes the three V2 simulations, interrupted inputs, closure and operator checks. Both disposable schemas were removed by their runners. |
| Playwright camera `31a59bd0f4` | 10 passed, no skips or retries. Includes L1–L3 with fixture text, simulated video, clock differences and camera refusal. |

### Local screenshot locations

Paths are relative to the corresponding private run directory. The wildcard
selects the Playwright test's generated folder.

- `017263f460/browser-false/*/invitation-desktop.png`
- `017263f460/browser-false/*/intention-desktop.png`
- `017263f460/browser-false/*/cockpit-desktop.png`
- `31a59bd0f4/browser-false/*/L3-robot-desktop.png`
- `31a59bd0f4/browser-false/*/L2-details-desktop.png`

Desktop intention and cockpit screenshots were visually inspected.

The runner selections were

```powershell
python tests/gptlive/run_acceptance.py --database-properties $db --study --browser --java-tests "StudyMaterialsTest,StudySessionsIntegrationTest,StudyCohortsIntegrationTest,StudyV2ProcedureIntegrationTest,StudyTextBoundaryIntegrationTest,StudyCockpitBoundaryTest,ArenaResidentTest,ArenaScoringTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest"
python tests/gptlive/run_acceptance.py --database-properties $db --study --study-camera --browser --java-tests none
```

### Interpretation

The desktop intention screenshot reproduces the issue raised in review.
The scoring checklist takes up most of the first task panel. The
preference question follows a separate open response and sits below the
initial viewport. M1–M2 replace this procedure. Synthetic browser input
cannot establish human comprehension, independent discovery or physical
camera accuracy. Independent human interpretation of the invented
reference cases is still pending. This does not prevent engineering work.

## M1 · Procedure and consent on 23 December 2026

V3 has one background form, an assigned briefing and an explicit start.
The stage transition provisions the game exactly once. A stored choice
for private comparison is independent of consent to final evaluation.
A candidate release requires a fresh schema. The old prediction and
preparation stages and the participant's manual simulation, ranking and
exploration actions have been removed. Human collection remains off.
The new evaluation worker path and paper tables are later milestones.
The previous simulation checks still exercise the internal V2 case logic
with synthetic data. They confer no V3 qualification.

- The first local `--study` run (`6ecdb20ef0`) exposed six assertions
  tied to prediction gating, the retired private form, early disclosure
  of the level or V2 response IDs. The revised tests check draft authority,
  hidden assignment, actual private background evidence, rejected old forms
  and absent rather than invented V3 answers on an old fixture.
- `python tests/gptlive/run_acceptance.py --study --browser --database-properties $db`
  ran on disposable loopback MySQL. The Java selection in `5ea7f11542`
  passed 127 tests, zero skips. This includes concurrent starts, rollback,
  restart, consent retries, PILOT/MAIN separation, allocation, replacements,
  questionnaire locking, omitted agreement, private answers and later drafts.
  The separate provider journey driver was edited during the run. It was
  outside this Java and non-camera browser selection.
- Browser run `5ea7f11542` passed 10 of 12. Restored the missing revision
  fixture import and corrected the operator materials value. The Windows
  command wrapper treated a focused regex pipe as shell syntax (`9ddeb894a0`,
  no tests executed). The full `--study --browser --java-tests none` rerun
  `9f7434f783` then passed all 12. All disposable databases were removed.
  No paid calls or hosted changes. M2 will improve the briefing fold and
  verify the remaining viewport, recovery and camera paths.

## M2 · Participant and operator interfaces on 23 December 2026

On `23f59a43` with the interface, tests and documentation edited locally.
Same loopback tools as M0. No provider requests, deployment or collection.
Artifact IDs below refer to ignored `target/gptlive-acceptance-<id>` directories.

- `--study --browser --java-tests "StudyCockpitBoundaryTest,StudyTextBoundaryIntegrationTest"`
  stopped at compile on a test quote escape (`0bc2d9b0c7`). After correction
  `3946ac2424` passed 3 Java tests and 12/13 Playwright cases. Fixed an
  unbound mode in cohort creation. `db57ddbbc7` passed that operator case.
  Its dark reference differed on the toolbar while the theme was changing.
  I inspected the 676 changed pixels and the settled image before adopting
  that reference. Screenshot capture now disables transitions.
- `--study --study-camera --browser --java-tests none` (`222607a1da`)
  passed 10/10 with generated frames, including denial, reduced motion,
  both clock offsets and L1–L3 text fixture journeys. Operator and briefing
  tests were being updated separately. No real hands or live model calls.
- Chromium 149.0.7827.55. Waited for local fonts. Reviewed the full L3
  briefing at 1366 × 768 light and 390 × 844 dark. The start action fits
  on desktop. On a phone, scroll or tab to the button. Reviewed the narrow
  private assessment and visible robot acknowledgement. Kept synthetic
  briefing references for Windows Chromium. Other systems retain geometry
  and interaction assertions. No participant data in reference images.
  Reader comprehension and actual camera performance await human review.
- Final `--study --browser --java-tests none --browser-grep "V3.[bon]"`
  (`fe2fb1e127`) passed 3/3 with both reviewed snapshots, the closed MAIN
  gate, no agreement, WebGL unavailable, keyboard and required-field checks,
  interrupted form recovery, invitation change and duplicate submission.
  No skips or retries within the selections. Disposable schemas removed.

## M3 · Agreement and observation history on 23 December 2026

Local changes on `fd9ead7f`. Same disposable loopback MySQL, tools and
synthetic browser setup. The database now orders records by an insertion
key. Restricted exports number each attempt locally and retain UUID links.
Reviewers choose the substantive instruction from ordered candidate turns.
A proposal, use and reported exposure are separate observations.

- An initial compile (`9022002509`) found a duplicate local variable. After
  renaming it, `--study --java-tests "CareGameTest,CareGameIntegrationTest,CareGameSignTest,CareGameCameraIntegrationTest,StudyTurnsIntegrationTest,StudyReplayTest,StudyRecorderIntegrationTest,StudyV3ProcedureIntegrationTest"`
  passed 48/48 (`21b0f77b7f`). Includes ambiguous start despite a scripted
  START, a pending change, revised limit preserving progress, movement
  linked to a sign, unused revisions and an equal-time freeze boundary.
- `--study --study-camera --browser --java-tests none --browser-grep qualification`
  passed 3/3 (`fd3e9a7228`). L1 incomplete request, L2 sign, L3 acknowledgement
  and accepted revision all linked to delivered events and the saved Finish.
  No skips, paid calls, deployment or human data. The runner removed the
  databases. These paths use fixture replies. Human intent coding remains
  independent and live text still requires later qualification.

## M4 · Controlled simulation on 23 December 2026

Local changes from `bc13e941` on the same MySQL and Chromium setup. Only
invented records and fixture provider replies. No provider costs or hosted
changes. V3 pins `care-game-cases-v3`, `care-resident-v2` and
`care-game-rubric-v2`. The reduced synthetic scorer fixture comes from the
local L3 case run. It excludes credentials, invitation, questionnaire,
provider settings and participant chat.

- `--study --java-tests "StudyMaterialsTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest"`
  (`bec24cb7ac`) passed 10/10. The pure resident tests additionally check
  every combination of five cards, eight budgets, two costs and three levels.
  Sign tests include alternate signs and movements. Common checks are
  invariant on the same trace. Separate fidelity assertions catch a
  forbidden reveal and incorrect clue cost even with full common credit.
- `--study --java-tests "ArenaResidentTest,ArenaScoringTest,StudyArenaResultsIntegrationTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest"`
  (`386f1a110e` and `809f480887`) passed 27/28 each. A diagnostic contained
  evidence references in a retired internal leaderboard. Removed that logic
  entirely. The second run exposed that L2 and L3 shared a settings digest
  despite differing requirements. Added level to the pinned settings and
  made a reviewer code mandatory on semantic decisions.
- `--study --browser --java-tests none --browser-grep controlled`
  (`8956611a56`) passed 3/3 with the actual 1366 × 768 browser renderer,
  4/5/5 rounds, K1–K7 in each, S for L2/L3, M for L3, and typed continuity.
  A test-only controller started work after post lock. These are separate
  from provider qualification. Server-side review and settings work
  continued during the browser run. M5 replaces that controller with
  automatic scheduling and repeats the rendered paths.
- The final `--study --java-tests StudyArenaResultsIntegrationTest` rerun
  (`19909236e3`) passed 3/3, including reviewer history, model/level pinning
  and cross-session denial. No skipped tests. All schemas were removed.

## M5 · Automatic evaluation on 23 December 2026

Local edits from `34478b8f`. The final form transaction writes the decision,
unique entry identities and durable case rows. The worker performs inference
and rendering separately. The comparison requires its own permission and
reuses identical effective terms. No participant submission or ranking route.
Same offline environment, no spending or public deployment.

- `--study --java-tests "StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest,StudyArenaResultsIntegrationTest,StudyV3ProcedureIntegrationTest,StudyOperationsIntegrationTest"`
  passed 18/18 (`7e2fbe10d3`). Includes concurrent posts, a real application
  restart with a pending renderer lease, interrupted retry, withdrawal during
  inference, scoped results, erasure and no agreement.
- `--study --browser --java-tests none --browser-grep "V3.[cn]"`
  (`de09645e6d`) passed 4/4. The three participants left the cockpit before
  the worker claimed any work. The renderer completed all rounds. Reopening
  the page, viewing, reading and refreshing preserved the result identity.
  Also passed a no-agreement exit. Inspected narrow queued and final L3
  captures. Simplified one technical movement explanation after inspection.
  Final authority and reviewer redaction tests were added during this run.
- `--study --java-tests "StudyArenaIntegrationTest,StudyArenaResultsIntegrationTest"`
  (`4c80524ea5`) passed 10/10 after adding the pre-call authority check,
  removal of review notes from participant JSON, and a three-acceptance
  return to the original terms with no redundant first game. All temporary
  databases removed. No skips. `node --check` passed for the results client.
  The renderer remains an operator process. No automatic process supervisor
  or human collection is implied.

## M6 · Restricted replay, coding and analysis

- Focused local MySQL `--study --java-tests "StudyAssessmentTest,StudyReplayTest,StudyResearchIntegrationTest,StudyRecorderIntegrationTest,StudyOperationsIntegrationTest,StudyArenaIntegrationTest"`
  initially exposed four fixtures without a level (`052e9d82f5`). Added the
  assignments. Repeated 29/29 (`af6a3c727e`), then 29/29 after fencing
  replacements of withdrawn or revoked invitations (`f8f3da0cb1`).
  Zero skipped. The temporary schemas were removed.
- `node --test tests/hri/*.test.mjs` passed 11/11. The independent
  classification reproduced 2/3, 3/4 and 1/4 confirmed fulfilment and
  the ambiguous and adverse variants. The proposed threshold requires
  45/50 in each equal-sized group and 28/30 at the smaller sample.
- `node tests/hri/rehearse-analysis.mjs` passed. Two serializations from
  the fresh synthetic database export matched with 10,000 draws each.
  26 attempts yielded 25 families and 13 eligible records. A separate
  completed L3 matched all nine checks with unchanged paired evidence.
  Tampered records, settings, forms and replacement links were rejected.
  Exercised CLI analysis and masked sheet creation locally. No records
  published. These are technical fixtures with no empirical findings.
- [Guide](ANALYSIS.md). Independent analyst replay, manual evidence
  inspection, coder training, disclosure policy and research approval
  remain open. The code emits restricted results only.

## M7 · Offline release rehearsal on 23 December 2026

Worktree based on `3347014c` with M7 changes. Local software and private
artifact paths as in M0. Chromium 149.0.7827.55. No OpenAI calls or hosting
changes. [Commands and limits](LOCAL.md).

- The first 60-second three-person smoke (`45d85062ad`) exposed MySQL error
  1213 on simultaneous post submissions. The held and requested locks were
  on the new transition and policy graph rows. The single-process ownership
  registry now serializes graph creation until transaction completion. An
  added concurrent database test checks all 28 distinct rounds. Measured
  entries precede private work in the worker query.
- The repeat (`68bcc35934`) completed 14 measured and 14 private rounds.
  Six messages each, p95 6.291 s, slowest result 67.222 s, drain 120.83 s.
  Admission recovered. Packaged validation recovered all three sessions.
  Regression compilation and Java tests overlapped, so the MySQL global
  question count cannot estimate capacity. Test scripts changed during
  development. Treat this as a functional smoke.
- Package development run `055e9fc81f` passed the three launches, five
  stub calls before interruption, nine after resuming and zero on completed
  recovery. Analysis and deletion of both linked attempts passed.
- The first real-asset browser smoke (`0811580e87`) displayed zero people.
  A delayed sample produced a 17-second-old observation rejected by the
  server. Preserve the closest server-time bound observed in this session
  and retain capture timestamps before detector work. Added a delayed-page
  regression alongside positive and negative laptop clock skew. Existing
  15-second freshness and two-second future limits remain in force.

- Development run `2079bcd153` passed but the first worker also saw
  outstanding synthetic Java jobs. Separated cockpit, camera and package
  databases. Final `--study-acceptance` (`f70ce63c40`) passed 11 Node tests,
  121 Java tests from 26 suites, 16 cockpit tests (`5a26bd6bf6`), 10 camera
  and fixture-provider tests (`ebbb9fea5a`) and three package launches with
  recovery and erasure (`e87dfbdedd`). Reproduced the database analysis
  on 59 attempts, 51 families, 27 eligible records plus the nine L3 checks.
  No skips, flaky retries or source changes in these manifests. Inspected
  the dark narrow L3 briefing and confirmed the previously reviewed layout.
  The runner and budget Python tests passed 25 and 4 respectively.
- `--study --study-camera --study-models --browser --java-tests none`
  (`428f699a00`) passed 1/1 with real downloaded detectors and generated
  video. Confirmed server receipt, no failed observation, no remote media
  upload and ended tracks. The physical laptop, lighting, hand, permission
  and withdrawal rehearsal remains a separate decision.
- `--study-camera --study-capacity 1800 --study-wave 4` (`f162140f2b`)
  completed 1,800.073 seconds after setup. Four clients, L1/L2/L3/L1,
  each sent 49 text messages. L2/L3 saved 160/157 camera receipts.
  288 fixture calls, 18 final and 18 private rounds. Typed p95 6.521 s,
  maximum 7.203 s. Final delays by client 46.403, 77.098, 61.582 and
  30.898 s. Drain after last submit 140.862 s. Queue page reached 20.
  No recorded browser errors or sampled pool waits. Admission recovered.
  MySQL Questions increased 80,164 including 4,485 setup and 40,597
  interaction. This exceeds the illustrative historical 36,000 per hour
  reference. Local limits were unrestricted. Verify actual hosted limits
  before approving intake.
  All four completed sessions reopened after packaged schema validation.
  The final wave manifest had no source drift. All owned schemas removed.

## M8 · Live text qualification on 23 December 2026

Working tree based on `189ff2ae`. The owner approved a new USD 25 total
including hosted work and failures. Used [the bounded command and ledger](QUALIFICATION.md)
one level at a time. Confirmed API access to `gpt-6-luna`. Chat completions,
effort `none`, synthetic camera input, controlled renderer, local disposable
MySQL. No realtime, microphone or speech requests. The runner and budget
tests passed 25/25 and 4/4, including expiry, missing, mismatched and
unreconciled ledgers. Technical dialogue and evidence inspection follows.

| Level and run | Calls | Input / output tokens | Final worker time | Result |
| --- | ---: | ---: | ---: | --- |
| L1 `a932a039fc` | 15 | 19,039 / 567 | 25.799 s | Typed clue, correct last guess and 4/4 rounds. Reused. |
| L2 `a0339c1ac8` | 16 | 20,123 / 633 | 29.798 s | Separate demonstration, one clue per hold, typing and 5/5 rounds. Comparison declined. |
| L3 `3dde1f0178` | 27 | 35,160 / 1,040 | 33.875 s | 5/5 final and 5/5 first. Opening capability explanation incomplete. |
| L1 `59bfb6b56a` | 15 | 19,251 / 570 | 23.748 s | Suggested five turns, agreed three, respected clue cost. 4/4, reused. |
| L2 `cb3b3a692d` | 16 | 20,361 / 587 | 29.957 s | Offered a nod, respected the choice of no movement. 5/5, declined. |
| L3 `b4d068debb` | 27 | 35,480 / 1,031 | 33.846 s | Explained sign feedback, separate nod demo, sign and delivered nod. 5/5 final and 5/5 first. |

The first L3 response mentioned lack of current detection and typing. It
missed the option to configure visible feedback. Clarified that capability
in the agent instructions, checked the initial response in the journey and
removed duplicated punctuation at the proposal boundary. Rechecked
`CareGameTest,CareGameSignTest,StudyDefinitionIntegrationTest` and the three
fixture journeys (`a7f444d5f8`), 17 Java and 3 browser passes. Then repeated
all three live journeys. The revised L3 choice question repeated the
clue-only option. Wording and suggestions vary. Code their origin.

The second set met the technical gates. All final checks demonstrated,
no early starts, no leaked private entry, no retries, missing usage,
audio calls or source drift. Three to four turns was the only changed L3
term. The same trial continued and both versions passed every matched
check, so this trace supplies no improvement in score. The times above
cover final execution, excluding private drain. All six runs reserved USD
1.50 cumulatively. 116 calls at uncached short rates estimate USD 0.0171554.
The restricted records include the exact prompts, outputs, delivery and
timing. All local acceptance schemas removed. Independent human review and
hosted qualification remain separate.

## M9 · Heroku qualification on 23 December 2026

**Operating decision.** Two consecutive synthetic waves passed at four
active sessions using one Eco web process and one controlled Chromium
renderer. Treat four as the tested upper bound for this arrival pattern.
Keep both human modes closed. A hardware and staff rehearsal, institutional
decision and review of the first interruption remain outstanding.

### Release and recovery

- Candidate `a7c2978e`. Local `c1ce66a324` passed 13 Java tests across
  qualification, operations and the gateway. `test_hosted_study.py` passed.
  `42360a7f5d` passed the packaged browser journey, pending delivery after
  restart, completed-result reload, analysis and erasure. No source drift.
- Checked the original v50 slug and commit `170621e0`, Git ancestry,
  attachment, user quotas and queue. An encrypted transaction-consistent
  dump restored 31,705 rows across 32 tables into an isolated local account.
  Rebuilt v50 and started it there with schema validation, 16 synthetic
  attempts, zero human attempts, no outstanding work and health UP.
  This tests rollback by restoration and startup. No live rollback was needed.
- Loaded 32 empty tables into a new schema on the same MySQL 8.4 service.
  v51 configured isolation while V2 still used its original attachment.
  v52 deployed the candidate. v53 retained the binary and suppressed
  INFO-level model state and transition logging. Both releases passed
  HTTPS health, access restrictions, operator authentication, closed modes,
  revision and 19 static asset comparisons. No reset, extra dyno or new add-on.
- A committed L3 step was recovered once by the worker. After results viewing
  and reload, the export had three additional client and feedback records.
  A web restart preserved all 209 events, the submission and acceptance
  references, and the outcome. No repeated inference.
- Rechecked every V2 table fingerprint after the waves. All matched.
  Restored the encrypted V3 dump locally, matching 69,419 rows in 32 tables.
  The packaged candidate on that restore reported UP and no outstanding work.
  Sessions, histories and primary outcomes for all completed attempts
  matched the hosted export. Keep encrypted dumps, keys in a separate
  directory, reports, operator artifacts and ledgers outside Git.

### Live synthetic workload

Normal clocks, generated camera streams and observations, live Luna text,
ordered entry, repeated open questions every 36 seconds and concurrent
submission. The 30-minute profile stops conversation 28 minutes after
the first start to preserve time for submission. Times below are seconds.
Final delay is the slowest completion from its own submission. Drain time
starts at the last submission and includes private work and verification.

| Run | Text / camera receipts | Final + private | Reply p95 / max | Last final | Drain | Provider calls | Result |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| v52 L3 | 5 / 2 | 5 + 5 | 5.438 / 5.438 | 40.971 | 76.946 | 26 | Passed |
| v52 L1–L3 diagnostic | 18 / 17 | 14 + 14 | 6.139 / 6.139 | 104.693 | 195.499 | 82 | Passed |
| v52 wave 1 | 196 / 305 | 18 + 18 recovered | See interruption | Unqualified | Unqualified | 280 | Failed |
| v53 wave 2 | 192 / 308 | 18 + 18 | 7.531 / 9.030 | 132.284 | 245.800 | 276 | Passed |
| v53 wave 3 | 192 / 305 | 18 + 18 | 7.448 / 9.339 | 132.952 | 244.575 | 276 | Passed |

**Interruption.** The first wave changed process identity about nine minutes
in. One camera POST returned 400 and subsequent same-process samples failed
the identity check. The retained platform log started after the event.
The restart cause and the specific rejected payload remain unresolved.
All sessions continued. The runner refused to start the renderer on the new
boot. A separate bounded recovery used only the original four invitations
and the remaining action allowance. All 36 jobs finished. Reconciled 68
typed calls on the original process, 128 on the next and 84 worker calls.
Keep the whole attempt and its reservation. Do not count it as a pass.

**Logging.** During investigation, INFO logs contained synthetic utterances
and derived vision labels. Set `LOGGING_LEVEL_CH_ZHAW_PROMETHEUS_MODEL=WARN`.
A 1,041-line sample on v53 covering 24 text and 25 vision requests contained
no state or transition messages or tested payload markers. This is a sample.
Inspect all logging, error, processor and retention paths before human use.
Track process identity separately on future runs. No causal explanation of
the restart follows from the logging change.

**Capacity.** Each wave admitted four and returned 429 to the fifth at
Start. The assignment stayed at briefing and was withdrawn. No unexpected
rejection, missed delivery, unresolved request or stranded work on either
v53 wave. Submission spans were 6.2 and 6.3 seconds. One renderer drained
84 provider calls after 192 foreground calls per wave. The operator's
queue page shows up to 20 cases. The global MySQL Questions deltas were
81,356 and 81,101 over 1,948 and 1,945 seconds. Queries rose by 84,482 and
84,265 respectively. One global aborted connection increment in wave 2
had no matching app failure. The account had no hourly query, update or
connection cap. Global peak since server startup was 34 of 61 connections.
The application pool peaked at 4 of 10 with zero observed waiters over 391
samples per wave. Shorter waits could go unobserved. Reported provider
limits were 30,000 requests and 180 million tokens. The observed headroom
exceeded 20% on both. No hourly provider limit was exposed. These
measurements cover this shared host and workload only.

**Evidence and spend.** The restricted synthetic export holds 16 complete
sessions and three withdrawn admission probes. Two analysis runs produced
identical JSON and flows. Generated the masked coding package. Reconciled
603 text and 937 camera receipts, 16 freezes, 16 post locks, 73 final
and 73 private rounds, 656 unique steps and 656 matching deliveries
(620 observed outputs and 36 with no output). The replay classified
7 L1, 4 L2 and 5 L3 scripted completions as demonstrated. This tests
software and evidence recovery. It supplies no participant performance data.

The [allocation](QUALIFICATION.md) closed after six local and five hosted
runs. All 1,056 calls accounted for, including recovery. USD 19.50 reserved
against USD 25, estimated USD 0.0968819 total at uncached rates. The amount
is calculated from token counters and is subject to billing reconciliation.
The closed ledger rejected reuse. No speech or realtime runs.

## M10 · Preparation only on 23 December 2026

[Review materials](HUMAN_REVIEW.md) and the [independent worksheet](REVIEW_CASES.md)
are available. Verified that the 12 invented cases preserve level, accepted
versions and observed checks without the expected classifications. All
11 Node analysis tests passed. Compared the four hypothetical joint power
estimates and minimum passing count with an independent sum of binomial
probabilities. Checked the local document links. Removed the three temporary
local restore schemas and accounts and stopped the owned MySQL instance.

No reader review, physical webcam and staff rehearsal, human coding,
institutional decision, preregistration, PILOT or MAIN took place. Keep
the human gates closed. The [decision log](DECISIONS.md) records the hold.
