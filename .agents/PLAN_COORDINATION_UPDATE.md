# Coordination study redesign for a new cohort

**Planning decision, 2 December 2026.** The next experiment will use a newly created cohort. The redesign covers all three supported tasks, regardless of the task mix chosen for that cohort. The current wave is in progress. **The earliest permissible production deployment is 17:10 Europe/Zurich on 2 December 2026.** This time is a lower bound. Deployment and cohort creation are separate future operations. Planning, implementation and acceptance use a local application and disposable local MySQL. Leave the active deployment, JawsDB, existing cohorts, invitations and sessions alone.

## Objective and study decisions

A participant on a laptop can find the next study instruction, coordinate a task in their own words, try it, request and accept a specific change, try the revised activity, and reflect. When something goes wrong, the robot explains what happened and which action is available. A person who misses the change or encounters a technical problem can still finish and describe the experience.

The first wave motivates three specific acceptance cases. Of 20 classroom sessions, 14 started an agreed activity and none accepted the assigned change. Three students demonstrated both thumb signs and could not learn from the assistant that open palm was missing. Twelve sessions recorded submission conflicts. Use invented examples of these situations in tests. Keep participant transcripts and exports out of fixtures.

| Surface | Responsibility | Example while the second sign question is pending |
|---|---|---|
| **Study guide** | The researcher’s assignment, numbered steps, private preparation and prediction, questionnaires, study help, finish and withdrawal. The next action stays visible. Opening the full guide is optional. | “Before you answer question two, ask the robot to swap what the two thumb signs mean.” |
| **Robot assistant** | The conversation, its capabilities and limits, camera feedback, proposed and accepted terms, task questions, pause, resume, stop, and recovery. Replies describe the actual task state. | “Question two is open. Thumbs-up still means yes. You can answer or ask to change the agreement.” |

Use the existing **Explore → Develop → Agree → Try → Reflect** figure in the introduction and as the basis for the task guide. Show the return from **Try** to **Agree** and back to the same activity. The guide may prompt the assigned change prominently. It must allow the participant to continue or finish without performing it. Opening a step only changes what the participant is reading. The robot may explain options or act on an explicit request. Supply the prescribed change through the study guide and keep private text and assessment answers outside the robot’s context. [Poster design guidelines](../.doc/posters/human-robot-coordination/POSTER.md) · [Study procedure](../.doc/papers/hri/STUDY.md)

### Findings from both classroom waves

The two consent windows share one stored MAIN cohort. Both used v7 and assigned guessing and hand signs. The repeated failure to accept the assigned change supports the early, optional cue in all three tasks. Preserve the original pending question and the distinction between a new game and an in-game revision. Extend M2 to explain the allowed typed answer choices when a participant asks for another option. Extend M4 to suppress repeat sends after a study limit, keep the finish route visible after reload and prompt for a fresh sign when the earlier observation has expired. Compare self-reported changes with immutable accepted terms in M5. Counts, inclusion rules and limitations are in the [wave comparison](COORDINATION_UPDATE_RESULTS.md).

## M1 · Version the materials and write the three numbered guides

Create the next camera-materials version for the new cohort, planned as `hri-text-v8`. Reuse the existing frozen per-attempt materials snapshot. Make cohort selection explicit so issuing additional invitations or replacements in an existing cohort cannot silently assign the redesign. Existing cohorts need no code exchange, data rewrite or operator cleanup. Verify version behavior with local fixtures.

Write one concise numbered guide per task. Put one participant action in each instruction, with additional detail available on demand. Introduce the shared objective early. Preserve the initial free-form intention before displaying the detailed checklist. Show the relevant private field or prediction form at its point of use. Reuse the same versioned wording in the overview and the live stepper.

| Task | Participant sequence |
|---|---|
| Guessing game | **1.** Choose an everyday object privately. Ask what the robot can do. **2.** Agree on roles, allowed answers, question limit and stopping. Review, predict privately and accept. **3.** Start playing. Prompt for pause and explicit resume early enough to request a change during play. **4.** Ask for a limit of three questions in total, or five if the initial limit was three. Review, predict and accept. Already asked questions count. **5.** Continue within the revised limit, then reflect on the result. |
| Hand signs | **1.** Choose three fictional yes/no questions. **2.** Agree on their order and signs, demonstrate if agreed, predict and accept. **3.** Answer question one. At question two, show an open palm, lower the hand and type “Resume”. **4.** Before answering, request the thumb-sign swap. Review, demonstrate again if agreed, predict and accept. **5.** Answer that same second question and the third with the new meanings. Reflect. |
| Fictional routine check-in | **1.** Read the helper information with a consenting adult helper and agree when they will enter and leave view. Use fictional information. **2.** Agree on starting conditions, privacy, supportive wording after a no answer, and what ends the encounter. Predict and accept. **3.** With the first question pending, have the helper join and then leave while the participant stays in view. **4.** Once the display shows one person again, keep the question paused. Request shorter, neutral support wording, review, predict and accept. **5.** Explicitly resume, answer the pending question, and reflect. Keep the technical-finish route available if a helper is unavailable. |

**Pass evidence.** Extend `StudyMaterialsTest`, `StudyCohortsIntegrationTest` and session/restart coverage. A local cohort can issue each new task. A locally seeded v7 attempt reloads and exports its original materials. A replacement keeps its cohort condition. Tests check all three guide sequences, the guessing-limit variant, the opposite resume/revise ordering in the two camera tasks, and the visibility of detailed instructions after the initial intention. [Materials loader](../src/main/java/ch/zhaw/prometheus/application/study/StudyMaterials.java) · [Frozen study protocol](../src/main/java/ch/zhaw/prometheus/application/study/StudyProtocol.java)

## M2 · Make the robot explain and navigate its actual state

Build the robot’s guidance from the stored proposal, accepted agreement, preparation evidence, phase, run, pending question and recorded outcome. Reuse the scenario executors and their existing guards. Support questions such as “What can you do?”, “Where are we?”, “What’s missing?” and “Can we change this?” across all tasks. A help turn should name the relevant fact and one available next action. It should preserve the pending question, budget and agreement. If a person explicitly requests a supported transition, carry it out or explain the unmet prerequisite. After a finished task, distinguish discussing the outcome from proposing another activity.

**Pass evidence.** Extend the three scenario unit/integration suites using these regressions. Compare each reply with the persisted state, including after reload.

- With two thumbs recorded, the robot names open palm as the remaining demonstration. After all three it invites the next valid step. Repeated help requests consume zero answers. A change request creates the matching proposal, and only acceptance activates the new mapping.
- A short “yes” in response to a concrete offer advances the intended negotiation or elicits a specific clarification. Ambiguous assent cannot start an activity. In an active guessing game, a clear confirmation such as “it is” closes a pending guess exactly once. A question about accepting the agreement cannot spend one of the game’s questions. If generating the next question fails, the reply explains the recovery action and preserves the prior question and budget.
- In the contextual task, “Where are we?” while another person is visible gives a privacy-safe explanation. After the helper leaves, the revised proposal can be accepted while paused. The same pending question continues only after explicit resume.
- Plant private fixture markers in the study forms. Assert they are absent from assistant inputs, replies and provider request traces. Check that the robot can explain supported changes without revealing the researcher’s assigned change unprompted.

## M3 · Deliver a laptop cockpit and a non-blocking study stepper

Use two labelled regions. Place a compact **Study guide** above the **Robot assistant** cockpit. Reuse the HAIC Studio tutorial pattern of a current-step indicator and expandable guidance. Drive the current instruction from the scenario, pending question and recorded progress, including after reload. Keep the current study action visible when the overview is collapsed. Mark an accepted change only when the corresponding terms actually took effect. If a student skips the opportunity or the game ends early, preserve the observed outcome and offer reflection or study finish.

Keep the latest robot reply and composer in view together. Expand the relevant camera feedback during demonstrations. Place full terms and camera details within reach. Give “Private prediction”, “Message to the robot”, “Stop activity” and “Finish interaction and go to study questions” visibly different roles and accessible names. Apply the same design to the contextual task’s private-screen behavior. [Current study screen](../src/main/resources/public/hri-study/index.html) · [HAIC Studio reference](<D:/VSCWorkSpace/haicstudio/site/index.php:304>)

**Pass evidence.** Extend the camera-enabled Playwright suite with reviewed `toHaveScreenshot` baselines and behavior assertions. Test a 1366 × 768 laptop at normal zoom and a 390 × 844 narrow viewport. At laptop size assert the current instruction, latest short reply, composer and Send control fit without document scrolling. Long messages scroll within the conversation. On the narrow viewport verify logical focus order, reachable controls and no horizontal overflow. Cover sign preparation with one missing sign, question two before the swap, guessing-game revision, contextual privacy pause, private prediction and submission recovery. Use synthetic camera observations, stable fixture text and screenshot masks for volatile preview pixels. Verify that reading a future step sends no robot message and changes no agreement. Run an ignored-revision journey through the final questionnaire.

## M4 · Recover unsent messages without duplicating a turn

Give the browser specific, actionable reasons for a stale conversation, stale camera observation, missing prediction, pending request, or exhausted study limit. Keep drafts visible. For a known pre-receipt rejection, refresh the required state and allow a deliberate new send. For an unknown delivery outcome, reconcile the original request ID before offering another submission. Let the camera recover when fresh evidence is required. A recognized sign belongs to its original question and agreement revision.

**Pass evidence.** Use local MySQL integration tests plus Playwright network interception. Reproduce a stale version during a camera update, stale camera while a draft is pending, premature acceptance, a lost response after commit, and the 429 study-limit route. In each case assert the participant sees what happened and can take the indicated action. Assert zero duplicate committed messages or answers, preserved drafts, eventual clearing of the pending UI, and continued access to study finish. Reload midway through recovery and verify the same result. Keep diagnostic reason codes free of message content. [Turn handling](../src/main/java/ch/zhaw/prometheus/application/study/StudyTurns.java) · [Existing browser recovery cases](../tests/playwright/hri-study.spec.mjs)

## M5 · Verify what a researcher can conclude from an export

Distinguish the opportunity to change, delivery of the guide cue, a participant’s request, a revised proposal, acceptance of the assigned change, its use during execution, the task outcome, and questionnaire completion. Keep self-reported finish reason separate. Compare the accepted terms and run/question history to the prescribed change. A displayed cue establishes delivery only. If a free-text revision request has no recognized operation, retain it for manual coding and distinguish that case from an observed absence.

**Pass evidence.** Through the local participant and operator endpoints, complete each task, reload its state, export JSON and assessment CSV, and verify the cohort/version, predictions, agreements, outcomes and receipt history against stored records. Include a task that ends before the revision opportunity, a visible cue that the participant skips, a requested change that never becomes a proposal, a technical finish, and two accepted games with the same limit. None qualifies as an accepted assigned revision. Cover all three real changes with positive checks. Analyze a local export containing both v7 and v8 sessions and verify that each result is attributed to its recorded version. [Current assessment scoring](../src/main/java/ch/zhaw/prometheus/application/study/StudyAssessment.java) · [Analysis fixtures](../tests/hri/coding.test.mjs)

## M6 · Rehearse each task with the live OpenAI text API

After the deterministic gates pass, run one complete happy path per task against the local app and disposable MySQL, using the study release’s configured OpenAI text model. Use synthetic participants and camera-derived fixtures. Update the three existing journey scripts to select the actual new cohort and verify its frozen materials version. The existing paid camera journeys read v4 and the camera browser fixtures reference v7. Passing either old path cannot establish coverage of the redesign.

Use ordinary participant language across several turns, including a capability question and a request for help or status. Exercise each M1 sequence through prediction, initial acceptance, the prescribed change, renewed acceptance, continued execution, reflection and questionnaires. In the sign run, ask what remains after two demonstrations. In the guessing run, check the actual question budget. In the contextual run, check the one–two–one scene sequence, privacy-safe pause and explicit resume. Keep existing per-run spending and turn bounds. Record failures and rerun affected paths after a fix.

**Pass evidence.** For each scenario retain the runner manifest, actual provider route, call and token totals, receipts, exported state and a brief semantic review in the ignored acceptance-artifact directory. Confirm successful real provider calls, correct state-grounded replies, initial and revised predictions and accepted terms, expected task outcome, restored pending question where applicable, zero unresolved receipts, and absence of private markers in provider requests. Report scripted browser observations and live text inference separately. The original plan also proposed a classroom-camera rehearsal. The study owner closed that item when finalizing the [workflow comparison](PLAN_COORDINATION_UPDATE_ADDENDUM.md#milestone-evidence).

### Verification commands

Run from the repository root in PowerShell **during implementation**. The runner provisions a restricted disposable schema on loopback MySQL. Use the default offline provider for database and browser suites. Use the paid selection only for M6, with the release model and a project/key whose traffic will not compete with an active classroom wave.

```powershell
# Local database smoke and persisted task behavior
python tests/gptlive/run_acceptance.py --study --study-camera --java-tests 'Study*Test'

# Participant UI with local HTTP, MySQL and controlled camera observations
python tests/gptlive/run_acceptance.py --study --study-camera --java-tests none --browser

# Full offline regression including the packaged application and export analysis
python tests/gptlive/run_acceptance.py --study-acceptance

# Live OpenAI happy paths against the local application, once per scenario
foreach ($studyScenario in @('guess', 'signs', 'context')) {
    python tests/gptlive/run_acceptance.py --study --study-camera --java-tests none --paid-core coordination-text --study-scenario $studyScenario
    if ($LASTEXITCODE -ne 0) { throw "Live study journey failed for $studyScenario" }
}
```

Record the command, build revision, materials version, artifact location and pass/fail result for each gate. Review the actual screenshots and each live transcript alongside its saved state. For a future release, update the operator runbook and classroom projection, record the tested release and materials version, and issue fresh invitations only for the designated new cohort. Historical exports and participant material stay out of Git. [Acceptance runner](../tests/gptlive/run_acceptance.py) · [Operator runbook](../.doc/papers/hri/RUNBOOK.md)
