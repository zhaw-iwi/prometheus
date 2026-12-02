# Coordination study · classroom comparison and local acceptance

## Classroom waves on 2 December 2026

Both waves support retaining the optional revision cue, state-specific robot help and recoverable drafts. Students could negotiate and execute both tasks. No session in either classroom window produced the assigned in-game change. These observations describe v7. They cannot establish the effect of v8.

### Which records belong to each wave

The Heroku CLI identified the JawsDB attachment used by the coordination release. A TLS-verified, read-only MySQL transaction found one MAIN cohort, **3DMKleinklasse**, containing 50 invitations for guessing and signs. The database has no separate KK1 and KK2 label. The comparison below uses consent time on 2 December in Europe/Zurich. The first 20 consents clustered at 14:15–14:25 and reproduced the handoff counts. The second 13 clustered at 16:02–16:08. One further consent at 14:58 fell between windows. That sign session reached the questionnaire with no acceptance or committed turn and four HTTP 409 error events. Including it with KK1 changes the start count to 14/21 and the conflict count to 13/21. Sixteen invitations had no consent. Synthetic records are excluded.

I compared frozen materials, procedural stages, post forms, text and sign receipts, committed turn journals, pending questions, accepted snapshots, outcomes and browser error events. Counts are sessions unless the row specifies events. KK2 includes one withdrawal in the consent denominator. Optional feedback and ratings use only submitted answers. Individual transcripts, invitation credentials and private answers are excluded from this report. The retained Heroku router sample during the second window included five turn conflicts, two sign conflicts, one presence conflict and 144 unsuccessful receipt lookups. That rolling sample is incomplete and omits cohort identity. The table uses durable session evidence.

| Observation | KK1 | KK2 |
|---|---:|---:|
| Consented, all on v7 | 20 | 13 |
| Guessing / hand signs | 10 / 10 | 7 / 6 |
| Accepted an initial game | 9/10 | 6/7 |
| Accepted an initial sign agreement | 5/10 | 5/6 |
| All agreed sign questions answered | 5/5 started | 5/5 started |
| Confirmed at least one correct guess | 6 | 2 |
| Reached a guessing question limit in at least one game | 2 | 2 |
| Accepted the assigned change | 0/14 started | 0/11 started |
| Submitted final questionnaire | 20/20 | 12/13 |
| Selected technical finish | 6 | 2 |
| At least one recorded HTTP 409 | 12 (69 events) | 9 (45 events) |
| At least one recorded HTTP 429 | 1 (18 events) | 1 (104 events) |
| Both thumbs recorded with no third demonstration | 3 | 1 |
| Robot emitted a blank missing-sign name | 6 | 3 |
| Robot reported failure generating the next game question | 6 | 1 |
| Unresolved receipts at inspection | 0 | 0 |

### What worked

Five sign runs in each wave recorded all agreed answers. In KK2, a sign run paused and explicitly resumed before finishing. Guessing runs demonstrated confirmed guesses, budget exhaustion and explicit stops as distinct stored outcomes. Ten KK2 students chose the activity-ended finish and two chose technical finish. All twelve then submitted the questionnaire. The remaining student withdrew. The first wave had 13 activity-ended, six technical and one no-agreement finish. The latter student had a saved acceptance and reached the game limit, illustrating why a self-reported ending needs its own field.

### Where coordination broke down

- The sign swap was easy to miss. In KK2 a student finished the questions and then tried to reverse the mapping. The robot discussed another proposal without saving one. In each wave at least one understanding response described a swap that the accepted mapping history did not contain. Describing the intended procedure is different evidence from using it.
- An affirmative reply to a robot offer sometimes received only a generic acknowledgment. This happened in eight KK1 and six KK2 sessions under the narrow criterion of a short affirmative immediately answered with a bare acknowledgment. The count includes ordinary acknowledgments. In KK2, dialogue showed students repeatedly asking the assistant to produce the proposal it had offered.
- In a KK2 guessing game, the assistant offered an additional answer word during negotiation, but the saved executor supported yes, no and optionally unknown. Another student explained that a guess had been correct after the executor had recorded a stop. Preserve the participant’s account alongside the recorded outcome. Give clear guidance on accepted answers and recognize a natural confirmation while a specific guess is pending.
- One student in each wave started two guessing games with identical initial and second limits (15 in both cases). Neither pair establishes an assigned revision. In KK2 one understanding response described a different limit, illustrating the distinction between negotiating an initial limit and changing it during play.
- Among questionnaire respondents, median ease was 4/7 in both waves (20 and 12 responses). Median agreement clarity was 5/7 and 4/7 respectively. Some students reported smooth interactions even though they had skipped the change. The small, nonrandomized groups and different task mixes limit comparisons of rates.

### Technical findings and plan changes

1. **Show the remaining demonstration in both places.** The robot returned an empty sign name even in sessions that ultimately succeeded. One KK2 student described a stuck camera-sign submission, and another described an unhelpful resume rejection during preparation. The stored evidence establishes which signs were recorded. It cannot establish what the physical camera saw.
2. **Recover individual submissions and terminate a limit cleanly.** Both affected 429 sessions had 50 non-vision receipts, including cancelled-before-receipt reservations. The KK2 session had 48 committed text turns and two cancellation reservations. It later withdrew. The concentration of 104 error events in one session supports persistent limit feedback and suppressing repeated keyboard submissions. It gives little evidence for increasing everyone’s limit. A 409 alone does not distinguish stale text, camera freshness, or missing prediction. Keep the original request ID for unknown outcomes and record specific reasons for known refusals.
3. **Cue the change before the next answer.** Keep both the cue and the composer in view. Show which terms are active after resumption. Let participants complete the questionnaire if they play through the cue. Count an opportunity, a browser-reported cue, a request, acceptance, use and a self-report separately.
4. **Keep the contextual task in local acceptance.** Neither wave assigned it. The one–two–one privacy sequence and its different resume timing therefore need separate synthetic and physical rehearsal.

## Local redesign and verification

The worktree is based on `a902b038` on `experiment/hri-2027-coordination`. Each runner manifest records the revision, working-tree state and source hashes. The camera condition under test is `hri-text-v8`. The production study was accessed for read-only analysis. Test cohorts, the application and disposable databases ran locally. The live model received synthetic study dialogue through the OpenAI text API.

| Milestone | Implemented and exercised |
|---|---|
| M1 | A new cohort can opt into the numbered guide. Each invitation freezes its materials. Replacements, returning participants and historical exports retain the recorded version. The private initial intention precedes the detailed task checklist. |
| M2 | The robot answers from the saved proposal, remaining demonstrations, pending question, budget, phase and outcome. Explicit acceptance uses the saved prerequisites. A confirmation can close a specific pending guess once. Contextual help omits the private question when others are visible. |
| M3 | The Study guide owns the private prediction and the optional assigned-change cue. The Robot assistant owns the chat. Browser coverage includes skipping the cue through questionnaire completion, and viewing future steps without modifying the agreement. |
| M4 | Pre-receipt conflicts identify the required recovery. The browser keeps the draft and reconciles uncertain outcomes by the original request ID. Expired signs require a fresh observation. The study limit persists across reload and blocks repeat sends while leaving finish accessible. |
| M5 | JSON and assessment CSV track the opportunity, reported cue, request, proposal, acceptance, use, task outcome and questionnaire. Replay compares accepted terms and the pending question. Unrecognized requests and contextual tone can receive manual review. Mixed-version analysis attributes each result to its frozen materials. |
| M6 | Synthetic participants used the locally configured release model, disposable MySQL, the participant endpoints and the operator exports. The live journeys use synthetic detector observations. Browser tests separately exercise the interface and report cue delivery. |

The [verification commands](PLAN_COORDINATION_UPDATE.md#verification-commands) include the full offline regression, the camera study Java and browser suites, and the three live text scenarios. The browser baselines cover the missing open palm, question two, a guessing revision, a contextual privacy pause, a private prediction and recovery after a conflict, at both 1366 × 768 and 390 × 844. Only the volatile camera preview is masked.

The nine [camera browser journeys](../target/gptlive-acceptance-a48f059cad/study-browser.json) passed against the [reviewed screen baselines](../tests/playwright/hri-camera.spec.mjs-snapshots). They exercised the guide on both viewport sizes, the real browser camera pipeline with controlled observations, preserved drafts and the unanswered revision cue through questionnaire completion. The [85 camera study Java tests](../target/gptlive-acceptance-1898d63f35/study-tests.json) also passed, including the corrected contextual export.

The final `--study-acceptance` run passed 1,093 Java tests, 230 JavaScript tests and 19 browser journeys. Export analysis checked five completed journeys and a 105-attempt dataset. The packaged application started with database health UP. Its SHA-256 was `8df2a6141c4eda4a263c82d10c6b134381c4ea78c5c797bb210630a920a139a1`. The runner removed its disposable schema and account. [Full manifest](../target/gptlive-acceptance-fcd7ae8956/manifest.json) · [Export analysis](../target/gptlive-acceptance-fcd7ae8956/analysis.log) · [Packaged application check](../target/gptlive-acceptance-fcd7ae8956/package.json)

### Live inference and research evidence

Each successful journey must show the frozen v8 assignment, two private predictions, two accepted agreements, continuation under the changed terms, questionnaire completion and zero unresolved receipts. The assistant request traces were checked for private fixture markers. The endpoint scripts do not render the browser guide, so their cue value is `NO_REPORT`. The browser journeys supply the separate display evidence.

| Local live journey | Real calls | Tokens | Transcript and export review |
|---|---:|---:|---|
| Guessing | 8 | 35,565 | After pause, resume and acceptance, the first question remained pending. The new total of three included that question and a final rejected guess. The executor recorded `QUESTION_LIMIT_REACHED`. [Review and artifacts](../target/gptlive-acceptance-315856cfb4/semantic-review.md) |
| Hand signs | 6 | 41,384 | The robot named open palm after two demonstrations. After explicit Resume, revision and acceptance, thumbs-down recorded yes on question two and thumbs-up recorded no on question three. The executor recorded `ANSWERS_RECORDED`. [Review and artifacts](../target/gptlive-acceptance-935af4d86e/semantic-review.md) |
| Fictional check-in | 6 | 39,624 | With two people visible the status reply hid the question. After the helper left, the question stayed paused through the revision until explicit Resume. A no delivered the shorter neutral wording and closed the encounter. The export recorded postponement, resumption and `FICTIONAL_NO_REPORTED`. [Review and artifacts](../target/gptlive-acceptance-2d8be7e090/semantic-review.md) |

The three final `gpt-6-luna` journeys used 20 calls and 116,573 tokens. Including initial runs and reruns after fixes, the seven live runs used 43 calls and 250,688 tokens in total. The raw traces, CSV files and synthetic exports are retained under the ignored local `target` directory. The guessing and browser manifests note a concurrent edit to the contextual export. Its final focused suite and live check-in ran after the edit.

The live review exposed two check-in issues. In the [first run](../target/gptlive-acceptance-f7e0ba8bca/semantic-review.md), the model inferred a missing private prediction after the service had saved it. The service now owns that decision when the participant explicitly accepts. In the [next run](../target/gptlive-acceptance-4408d5733e/semantic-review.md), the execution journal showed the correct pause and resume while the export summary omitted both. The export now derives them from the recorded postponement and explicit resume.

Before recruitment, a person still needs to try all three tasks on a classroom laptop with a physical camera, including arranging an adult helper for the check-in. Observe whether the participant finds the assigned change before answering and can tell who receives the prediction and the chat message. The classroom waves observed v7 and assigned no contextual check-ins. Synthetic v8 journeys establish the software behavior under the tested inputs. A new human cohort is needed to measure the effect on coordination.
