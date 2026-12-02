# Coordination study addendum · Make the robot’s workflow navigable

**Status, 2 December 2026.** The software milestones are recorded below on `experiment/hri-2027-coordination-workflow-map`. The classroom-laptop rehearsal remains pending at the study owner’s request. The [v8 plan](PLAN_COORDINATION_UPDATE.md) and [classroom and v8 acceptance results](COORDINATION_UPDATE_RESULTS.md) are the baseline. Start with the [repository bootstrap](messageinabottle.txt). Production publication and human recruitment are separate decisions.

## Study question and scope

Can a participant recognize when to revisit an agreement, negotiate a change in their own words and continue the same activity under the revised terms? In KK1 and KK2, all ten students who started the sign activity finished its questions. Across the two tasks, zero of the 25 participants who started an agreement accepted the assigned revision. One student tried the swap after finishing. Both waves used v7. The next study can examine **offering a live workflow map** as one identifiable intervention. [Poster guideline 2](../.doc/posters/human-robot-coordination/POSTER.md) · [Paper brief and outcomes](../.doc/papers/hri/PAPER_BRIEF.md#66-outcomes-and-independent-assessment)

The **Study guide** gives the assignment and collects private predictions. The **Robot assistant** shows Explore, Develop, Agree, Try and Reflect, the current stage, the relevant saved fact, and one available action. At question two, for example, the map highlights **Try**, the current mapping is visible, and **Discuss a change** lets the participant write their own request. Browsing **Agree** leaves the question open. Only a committed operation updates the assistant’s stage or terms.

**Proposed comparison.** In a fresh cohort, give both arms the same v8 guide, introduction, wording, instruments, model, sensing, limits, help and recovery. Vary only the live map and its navigation controls. Freeze a new shared protocol/materials version and a separate per-participant condition. The control receives the v8 interaction layout with the common new measurement. Historical v8 attempts retain their original instruments. If the team keeps the paper brief’s single-configuration design, run the map as a descriptive pilot and report associations. The randomized design and the two new ratings are proposed protocol decisions to settle before human invitations.

## A1 · Freeze the conditions and prove assignment survives restart

Extend cohort issuance, the frozen attempt snapshot and exports with the study condition. For the comparison, allocate participants 1:1 in randomized blocks within each task in the same cohort. Assign on first invitation, keep the condition across replacements and reloads, and record participant and attempt identifiers. Allow synthetic fixtures to select an arm deterministically. Specify the new material identifier once and assert it in every new fixture.

**Pass on disposable MySQL.** Through the operator and participant endpoints, issue a complete block per task, retry a batch request, issue concurrent batches, create a replacement and restart the app. Assert balanced completed blocks, one assignment per participant and identical condition, task and materials on replacement. Compare the two arms’ frozen instructions, prerequisites and questionnaire items. Reload and export older v7/v8 attempts and verify their original materials and absence of map instrumentation. Extend [cohort tests](../src/test/java/ch/zhaw/prometheus/application/study/StudyCohortsIntegrationTest.java) and [restart tests](../src/test/java/ch/zhaw/prometheus/application/study/StudyRestartIntegrationTest.java).

## A2 · Derive the map from the saved interaction

Define one mapping from the committed conversation and executor state. Use Explore for initial conversation, Develop for recognized clarification, Agree for preparation or a reviewable proposal, Try for execution, and Reflect for a recorded ending. Show running and paused as distinct states within Try. A replacement draft returns to Agree while preserving the pending question. Show uncertainty and a recovery action explicitly. Expose a current stage only when the stored evidence supports it. Use existing proposal, acceptance, pause, resume and stop guards.

**Pass on disposable MySQL.** For all three tasks, compare the participant-facing state with the saved draft, active terms, run, question ID and budget before and after reload. Cover inspection without a turn, opening and abandoning a draft, missing prediction, incomplete demonstrations, acceptance, an early end and an unresolved delivery. Verify that inspecting a stage or drafting a request spends zero turns and zero answers. For a submitted request, test typed and map-assisted entry through the same handler. While the contextual privacy shield is active, the map, accessible labels and stage details reveal no private question, answer or support wording. Extend the three scenario integration suites and [study procedure](../src/main/java/ch/zhaw/prometheus/application/study/StudyProcedure.java).

## A3 · Build the participant view and verify what fits on screen

Place the compact map in the Robot assistant region. Give the current stage a text label and a visual marker. A stage can be inspected with a keyboard or touch. **Discuss a change** opens and focuses the ordinary composer. Preserve any existing draft, and leave the participant to choose the change and send it. Keep the latest reply, composer and relevant action together. Use the existing five stage names. Carry private predictions and assignment cues in the Study guide.

**Pass in camera-enabled Playwright.** Extend the [camera browser suite](../tests/playwright/hri-camera.spec.mjs). Assert the issued arm and version before each journey. At **1366 × 768** and **390 × 844**, capture and review both arms at the same sign question, a proposed revision awaiting prediction, the same question under accepted terms, and a contextual privacy pause. Assert that browsing Agree leaves Try marked current, creates no robot turn and preserves the question. Then draft, cancel, type, submit and reload. Verify keyboard order, a screen-reader current-stage name, no horizontal overflow and reachable finish controls. At laptop size the latest short reply, current action and Send fit together. A participant who ignores the map must still be able to finish. Mask only volatile preview pixels. Compare against reviewed baselines in a second run with snapshot updates disabled.

## A4 · Measure assignment, use and outcomes independently

Record four distinguishable events: the map was displayed in a visible viewport, a stage was opened, a navigation action was invoked, and an operation committed. Use stable event/request identifiers across retries. Preserve enough ordering and question/revision context to relate an action to a committed outcome. A participant can inspect several stages, abandon a draft, or send an equivalent request entirely through chat. Record the entry route at send time, and preserve ambiguous free text for manual coding. Keep navigation telemetry content-free. Distinguish a control assignment, missing display telemetry and observed interaction. A viewport report establishes display only.

| Outcome | Definition and analysis |
|---|---|
| Primary paper outcome | Proportion of assigned, consented participants reaching a faithful final accepted agreement. Freeze the essential requirements per task. Have two researchers independently code communicated requirements against accepted terms and adjudicate disagreements. Keep uncommunicated private preferences separate. |
| Revision and execution | Report opportunity, request, revised proposal, acceptance, preserved unrelated terms, and first use on the original pending question. Report task-specific outcomes separately. A correctly enforced game limit can coexist with an unsuccessful guess. |
| Participant experience | Keep the existing UMUX-LITE and coordination items. In both new arms add two exploratory seven-point items, “I was satisfied with how the robot and I coordinated this activity” and “The robot carried out the activity according to the rules we agreed.” Offer “We did not reach execution” for the latter. Report the items separately, with applicable and missing counts. |
| Participation and effort | From consent, report initial agreement, time/turns to change, assistance, early finish, technical interruption, withdrawal and questionnaire completion. Count a replacement participant once under their assigned condition. State the attempt-selection rule and missing-outcome policy before collection. |

For the comparison, analyze by **assigned arm** and show counts, denominators, task mix, effect estimates and uncertainty. Among those who reached the revision opportunity, describe where progress stopped. Associations between voluntary navigation and outcomes address how people used the map. A struggling student may be particularly likely to open it. Treat KK1/KK2 as formative evidence.

**Pass on export replay.** Reconcile local operator JSON and assessment CSV against the journal and the participant’s submitted answers. Use fixtures for control, map displayed and ignored, stage inspected only, abandoned draft, successful map-assisted change, typed-only change, duplicate delivery, same-limit second game, technical finish and replacement. Check manually specified expected counts, including missing ratings and historical records without the new fields. The privacy marker belongs in neither navigation events nor provider inputs. Extend [assessment tests](../src/test/java/ch/zhaw/prometheus/application/study/StudyAssessmentTest.java), [coding fixtures](../tests/hri/coding.test.mjs) and [dataset analysis](../tests/hri/analyze.mjs).

## A5 · Rehearse all three tasks against live OpenAI inference

Run after A1–A4 pass with the offline provider. Adapt the existing [invitation and CSV helpers](../tests/hri/complete.mjs) and paid runner checks, which currently assert v8. Each redesigned journey must assert the new frozen version and map condition. Use the local app, disposable MySQL, synthetic private markers, controlled detector observations, the release’s configured text model and the existing per-run budgets. Do not use participant dialogue. The HTTP scripts exercise actual inference and execution. The A3 browser journeys establish what was visible and clickable.

| Live journey | Required evidence after the initial prediction and agreement |
|---|---|
| Guessing | Ask for status, pause and resume early, request the assigned total of three or five as applicable, predict and accept. Restore the original pending question. Count questions already asked under the revised budget. |
| Hand signs | Ask what remains after demonstrating both thumbs, then show open palm. On question two, pause and explicitly resume **before** requesting the swap. Demonstrate again if agreed, predict, accept and answer the same question with the new mapping. |
| Fictional check-in | Execute one person → two → one. Ask for status while two are visible. Keep the question private and paused through the support-wording change, prediction and acceptance. Explicitly resume **after** revision. Answer no and check the actual delivered wording. |

**Pass for each task.** Inspect the transcript, saved agreements, predictions, request receipts, JSON and CSV together. Confirm reflection and questionnaire completion, correct acceptance and first use, no private fixture markers in provider inputs, and zero unresolved receipts. Keep the command, build, arm, version, provider route, calls/tokens, outcome and brief semantic review in the ignored acceptance directory. An endpoint-only journey records no browser display unless a browser actually reported one. Record failures and rerun the affected path after a fix.

## A6 · Rehearse participation and assemble the release evidence

Run the complete offline regression and packaged-app smoke on the candidate build. Link its manifest, export analysis, visual baselines and the three live reviews in the implementation results. Check the full operator path from a fresh invitation to an arm-specific export.

**Pass with people and a physical camera.** On a classroom laptop, give pilot participants the intended invitation and ordinary study directions. Observe whether they can distinguish the study guide from the robot, locate the active terms, initiate a change in their own words and identify which field is private. Record first unaided action, assistance, elapsed time and any blocked step. Try hand recognition under classroom lighting and the one–two–one check-in with a consenting helper. Record whether each task can be completed unaided and whether the privacy shield works. Fix and repeat any blocked or disclosive path before recruitment. Preserve pilot records separately from main-study results. Review whether enrollment supports a comparative analysis or a descriptive pilot before opening the cohort.

## Commands for implementation

Run these from the repository root in PowerShell. The runner owns the temporary loopback schema and account. Commands exercise the addendum once its assertions and fixtures have been added. The [acceptance runner](../tests/gptlive/run_acceptance.py) supports these switches today.

```powershell
# A1, A2 and A4: persisted study behavior, exports and coding fixtures
python tests/gptlive/run_acceptance.py --study --study-camera --java-tests 'Study*Test'
node --test tests/hri/coding.test.mjs

# A3: generate intended visual changes, inspect them, then verify without updating
python tests/gptlive/run_acceptance.py --study --study-camera --java-tests none --browser --update-study-snapshots
python tests/gptlive/run_acceptance.py --study --study-camera --java-tests none --browser

# A5: paid text inference with synthetic participants, after deterministic gates pass
foreach ($studyScenario in @('guess', 'signs', 'context')) {
    python tests/gptlive/run_acceptance.py --study --study-camera --java-tests none --paid-core coordination-text --study-scenario $studyScenario
    if ($LASTEXITCODE -ne 0) { throw "Live study journey failed for $studyScenario" }
}

# A6: full offline regression, dataset analysis and packaged-app startup
python tests/gptlive/run_acceptance.py --study-acceptance
```

## Subsequent experiments

| Priority | Candidate guideline | Testable result for a later cohort |
|---|---|---|
| Next | Make a proposed agreement change explicit | Show the old and proposed value of the changed term. Use the private pre-acceptance prediction to assess which mapping the participant expects. Verify the terms and the next actual answer. Test a rejected proposal as well as an accepted one. |
| Then | Ground a gesture and support recovery | Add a compact receipt that explains what a recognized sign did in this state. Use the same open palm during demonstration and question two. Verify the displayed consequence, the saved question and answer count. Measure attempts to recover after a recognition problem. |

Evaluate these independently of the first map comparison. Either feature could improve coordination on its own and obscure what the map contributed.

## Milestone evidence

- **A1 complete.** The v9 comparison issues randomized MAP/CONTROL pairs per cohort and task, retains the condition in replacements and frozen exports, and preserves historical protocols. Eleven cohort, materials and restart tests passed on disposable MySQL. A Playwright HTTP smoke verified identical frozen materials through both participant and operator endpoints. Local run IDs `f998c65592` and `8c840f5d6c`.
- **A2 complete.** The map arm receives a read-only view of the committed robot phase and relevant saved fact. A pending submission or shielded check-in suppresses the stage. Twelve database tests covering signs, guessing and check-in passed. The HTTP comparison verified that repeated inspection preserves the conversation and the control receives no map. Local run IDs `be7a4560dc` and `01f220efb8`.
- **A3 complete.** Reviewed 16 desktop and narrow-screen baselines across both arms. All 15 camera-enabled Playwright tests passed against fixed baselines in `b44c7dc804`. An earlier run (`fa6877a2ef`) caught an expired camera observation during delayed delivery. The gesture rehearsal now releases the sign and presents a fresh observation if this happens.
- **A4 complete.** Content-free viewport and navigation reports, send routes, committed operations and adjudicated fidelity can be analyzed separately. The operator JSON and CSV support an arm filter. The study suite passed 87 tests in `a72127d798`. Its browser replay found a numeric representation mismatch on duplicate navigation delivery. After the fix, five assessment tests and all seven focused browser/HTTP journeys passed in `7eab06c4c1`, including duplicate and conflicting replays. Eight independent Node coding/denominator fixtures passed. The [coding protocol](../.doc/papers/hri/INSTRUMENTS.md#workflow-comparison-protocol-hri-text-v9) defines selection, missingness and arm comparisons.
- **A5 complete.** Three synthetic MAP journeys reached reflection, used the assigned revised terms on the preserved question and completed both questionnaires. Each export had two predictions, two acceptances, zero unresolved receipts, no reported map viewport and no private fixture marker in provider inputs. The final `gpt-6-luna` runs used 20 calls and 116,420 tokens. Read the [guessing](../target/gptlive-acceptance-9de19cfe53/semantic-review.md), [sign](../target/gptlive-acceptance-f1be1bc868/semantic-review.md) and [check-in](../target/gptlive-acceptance-d9a9df117e/semantic-review.md) reviews. The [first guessing run](../target/gptlive-acceptance-0427893342/semantic-review.md) exposed a valid question followed by commentary that forced participants to repeat their answer. Eight focused guessing tests passed after the fix in `e996dd3c71`. Including that initial run, the four paid rehearsals used 28 calls and 146,918 tokens.
- **A6 software complete. Human rehearsal pending by request.** Candidate run `ff0dfd76dd` passed 1,097 Java tests, 231 JavaScript tests, 19 browser journeys, export replay and packaged JAR startup against MySQL. The camera run `71c08a6bcf` passed 16 browser journeys. The final operator run `04d2952e78` downloaded each arm and verified ongoing sessions have unknown final fidelity. See the [release evidence](COORDINATION_UPDATE_RESULTS.md#candidate-release-checks) and [classroom rehearsal sheet](../.doc/papers/hri/RUNBOOK.md#classroom-rehearsal-for-the-workflow-comparison).
