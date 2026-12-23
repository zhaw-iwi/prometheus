# HRI 2027 decision log

## 23 December 2026 · M10 preparation

**Hold.** The [human review record](HUMAN_REVIEW.md) is ready for review.
No institutional decision, reader data, physical device approval, independent
coding review or human release decision has been recorded here. PILOT and
MAIN remain closed. See [technical results](RESULTS.md) for the limits of
the synthetic evidence and the unresolved first-wave restart.

## 23 December 2026 · M0

The [protocol](EXPERIMENT.md) is the working specification for development.
Collection remains closed. The V2 release stays separate. These decisions
do not apply retrospectively.

| Topic | Engineering decision | Evidence still needed |
| --- | --- | --- |
| Information | One role briefing and one assigned player's request. Describe automatic evaluation before consent. Preserve optional camera use and early Finish. | General and healthcare reader review, institutional decision, privacy and retention terms, actual laptop and withdrawal rehearsal. |
| Authority | Final testing follows consent and locked submission. Private first-acceptance testing requires an independent affirmative choice. A newer draft cannot replace an acceptance. | M1 consent snapshot and negative API checks. M5 closed-tab, recovery, revocation and deletion evidence. |
| Interpretation | Use the first substantive request and its subsequent clarification. Do not reconstruct private intention from silence. | M6 masked coding examples and a second researcher's judgments. |
| Camera and movement | Recognition, simulated input, game event and visible output are separate observations. Missing evidence stays unknown. | Actual hardware review after the build. Verify the robot and Details views and denied permission. |
| Comparison | Conditions add requirements. There is no direct-LLM control group. Paired versions describe observed change. | Report any assistance, missing pairs and differences in exposure. |
| Simulation | Four common rounds with K1–K7. S1 adds S for L2 and S/M for L3. Agreement fidelity is reported independently. | Validate the item and cost combinations in M4. Adjudicate unknown opportunities before outcome lock. |
| Benchmark | The 80% floor, 150 consents and service targets are proposals. | Ratify the scientific rationale, power, feasible recruitment and operating envelope after pilot, before MAIN. |

### Change inventory at 5dc462af

Use the reference revision for the old implementation. Search by the following
keys across the listed consumers when retiring a contract. Keep raw V2
fixtures, signed-off results and closed spending records version-specific.

| Contract and search keys | Consumers to change or check |
| --- | --- |
| `INTENTION`, `PRIVATE`, `privatePrompt`, `prediction`, `permitsStart`, `.priorities`, `.preference`, `.changes`, `.understanding`, `.readiness`, `.confidence` | materials.json, StudyMaterials, StudyProtocol, StudySessions, StudyAttempt, StudyProcedure, StudyTurns, StudySubmissionConflict, StudyController, StudyCoordinationAgent, StudyCoordinationUpdateAction, StudyHistory, StudyAssessment, StudyReplay. Inspect every preparation helper and caller in the Java study tests. |
| `pre.`, `post.`, `readiness`, `arena-criteria`, `private-form`, `task-details` | study.js, index.html, study.css, privacy.html, operator.html/js, study-header.js, arena.js, study-v2.mjs, hri-study.spec.mjs, hri-camera.spec.mjs, package, provider_journey, capacity, hosted. Check human and synthetic information strings. |
| `ordinal`, `explor`, `ranking`, `compareSynthetic`, `postLockId` | StudyArenaController, StudyArenaAccess, StudyArena, entries and repositories, StudyArenaResults, StudySessions, StudyRecorder, StudyLimits, StudyErasure, StudyOperations, StudyTransfer and operator views. Preserve allocation ordinals independently of entry roles. |
| `AS_AGREED`, `MISUNDERSTANDING`, `CHANGES_COURSE`, `available`, `earned`, `completedCases` | ArenaResident, ArenaScoring, ArenaGameInstance, StudyArena, StudyArenaResults, StudyResearchContract, StudyFidelity, StudyAssessment, StudyReplay, browser worker, arena-worker.mjs, all package, provider, capacity and hosted assertions. Replace fixed counts and mixed denominators. |
| `hri-cockpit-v2`, `care-game-cases-v2`, `care-game-rubric-v1`, `care-preparation-evidence-v2`, `hri-record-v2`, `hri-dataset-v3`, `hri-replay-v3`, `hri-analysis-v3`, `care-coding-v2` | Material snapshots, metadata, recorder, assessment and export services, browser fixtures, analyze.mjs, paper.mjs, coding.test.mjs, intent.test.mjs, study_budget.py, runner and provider scripts. Pin changes per the PLAN version matrix. |
| `HRI_PAID_ALLOCATION`, `paid-plan`, `--paid-core`, `--allow-paid-hosted` | run_acceptance.py, study_budget.py, paid_budget.py, hosted_study.py, provider_journey.mjs and hosted.mjs. Update future limits including first-version calls. Prior dated allocations remain closed. |
| V2 references and instructions | Root README, current PROJECT.md, .agents/CONTEXT.MD and prior paper index. Preserve the old protocol, results and restore guidance. Point active readers to the new instructions when implemented. |

### Reference-case review

[Invented examples](../../../tests/hri/fixtures/2027-reference.json) use
seven K positions in order. Separately check the assigned terms and term
fidelity. F01/F07, F02/F09/F12 and F03 demonstrate success. F06/F04/F10
are unmet and F05/F08 are unknown. F11 supplies only flow counts. The
denominators are 3 + 4 + 4 = 11. F12 counts once. A confirmed absent
movement, lost capture and missed last-guess opportunity have separate
variant judgments outside these totals.

The engineering arithmetic check is executable with
`node --test tests/hri/reference.test.mjs`. Independent research review
remains pending. A reviewer should classify the traces with expected labels
hidden, explain F04, F05 and F07, and record initials, date and disagreements
before relying on the fixture for human analysis.
