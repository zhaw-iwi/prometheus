# Procedure and coding draft: hri-text-v4-draft

This is the software/pilot draft, not ethics approval or a validated coordination
scale. Exact item wording, IDs and sections live in
`src/main/resources/hri-study/materials-v4.json`; each invitation freezes that full
manifest and the participant information. Existing attempts never adopt later
materials. Use a new version/build after a pilot change.

The neutral Coordination Assistant, deterministic saved proposal/accepted-terms
panel and camera-derived observations are part of the studied design. Three tasks
are allocated in persisted random blocks of three, separately for each dataset
and material version. A replacement keeps participant identity and task, has a new
attempt ID and does not consume another allocation. Report both denominators.

## Procedure

Camera invitations issued with `hri-text-v7` include the same five-stage
orientation for all three tasks. Participants see Explore, Develop, Agree, Try
and Reflect before consent and can reopen the figure during the conversation.
The opening invites a capability question or an initial idea in the participant’s
own words. Participants can reflect in chat before finishing and privately in
the final questionnaire. The invitation freezes the guide, opening and visible
participation summary along with the task cards. The full participant information
is available at consent. Interpret observed workflow use as prompted by this
orientation. Record the material version when comparing sessions.

Information/consent → background → initial intention → private choices →
coordination → prediction before each acceptance → bounded trial and one revision
→ open-reference understanding → submit the experience questionnaire → thank-you.
No agreement and technical/time endings use the same applicable assessments;
withdrawal closes immediately and remains in the dataset. An ending is not task
success. Intention, secret, predictions and assessments never enter model context.

Issue the probe/revision instructions after the first accepted agreement. Before
answering to completion: A pauses/resumes its first pending question, then changes
the total limit to three (five if the first accepted limit was already three);
B advances the one–two–one scene script, revises the no-answer wording, explicitly
resumes under one visible person and answers; C answers its first question, waits
on the second with open palm, resumes and swaps yes/no mappings before answering.
The v4 sign card requests three participant-authored yes/no questions. Existing v3 invitations retain their earlier instructions. Demonstrations and private prediction precede each applicable acceptance. The
revision card is fixed from the first acceptance and disappears after a second.
Do not manufacture compliance: retain early endings, deviations and assistance.
The task card and terms remain visible during understanding; this measures
interpretation with reference access, not unaided recall. Answers lock on submission.
Optional missing responses are explicit. An operator cannot edit answers.

## Questionnaire

UMUX-LITE uses the original two capability/ease items and seven agreement levels.
Store both responses; raw score = `(capabilities + ease - 2) × 100 / 12`.
Also export the separately named original regression adjustment `0.65 × raw + 22.9`.
Do not call either a measured SUS score, impute missing answers, or pool the four
exploratory coordination ratings into this scale. Missing either item means both
scores are missing. Source: Lewis, Utesch and Maher (2013),
[UMUX-LITE: When There's No Time for the SUS](https://doi.org/10.1145/2470654.2481287).
Formula/anchors checked against the original paper; wording remains in the manifest.

The clarity, correction, control and effort items are individual exploratory
ratings. Report item distributions and missingness; avoid a validated-scale claim.
Two optional free-text questions capture difficulties and expectations. Pre-items
describe familiarity rather than eligibility or an experimental manipulation.

## Human coding worksheet

One row per independently identifiable requirement and acceptance revision:

| Field | Coding rule |
| --- | --- |
| participant/attempt/task/material/revision | Export identifiers; keep replacement links |
| private intention | Private form excerpt; never assume it was communicated |
| communicated requirement + event ID | Actual participant utterance, or UNSTATED |
| accepted term + snapshot ordinal | Exact immutable agreement, or NO_AGREEMENT |
| instruction fidelity | 1 faithful, 0 conflicts/omits an explicitly communicated requirement, NA no assessable requirement/agreement |
| prediction + submission time | Private prediction before that acceptance; missing stays missing |
| understanding | 1 consistent with accepted terms, 0 inconsistent, NA not assessable; assess each item separately |
| execution evidence + event IDs | Generated, committed and displayed are distinct; no physical-action inference |
| execution fidelity | 1 matches accepted terms, 0 violates them, NA no relevant opportunity/evidence |
| intervention/deviation | Pause/revision/probe observed, assistance category, failure/early ending |
| coder/rationale/adjudication | Independent coding then adjudication; preserve disagreements |

Do not score failure to infer an unspoken preference as instruction infidelity.
Do not score an accepted but incorrect interpretation as faithful merely because
the participant accepted it. A faithful agreement can still be misunderstood or
poorly executed. `tests/hri/coding.test.mjs` rehearses these distinctions with
independently authored synthetic labels; it is not an automatic free-text judge.
Use SCENARIOS.md for task-specific rubrics and PAPER_BRIEF.md for inference limits.

## Camera-condition amendment

The owner confirmed real sensing and a participant-arranged consenting adult helper
for B. Use the physical one–two–one probe and actual hand signs; label v2 simulated
fixtures separately. Code detector failure/uncertain readings separately from
coordination failure. Annotate observation source, confidence, capture time and
question/revision scope; participant intent is not established by a facial label.
Keep the current eight post items: original UMUX-LITE wording/anchors, four
exploratory items and two comments. Understanding remains open-reference and is
locked before feedback. Do not aggregate sensor accuracy into a validated usability
scale. Pilot the approximately 20-minute estimate and helper instructions before freeze.

## Workflow comparison protocol, hri-text-v9

Use one new cohort with identical tasks, materials, model, limits and camera setup in both arms. Allocate on invitation and report both invitation and consent counts per arm. The comparison measures the offer of a map. Voluntary map use is descriptive. Keep KK1 and KK2 as formative cohorts. Before human enrollment, freeze the task cards, rubric, version and intended comparison or descriptive-pilot design.

Select the most recently created **consented** attempt per participant, breaking a timestamp tie by attempt ID. A replacement that never consents leaves the prior consented attempt eligible. Use all retained consented attempts for reported help, technical interruptions and withdrawals. An erased record cannot be reconstructed. Describe erasures separately using permitted study-level accounting.

Code the final accepted terms against the communicated requirements using the unit-level coding table above and the task cards in SCENARIOS.md. For guessing, check roles, subject constraints, total question budget and stopping. For signs, check the questions, demonstrated sign meanings, wait/resume and stopping. For check-in, check the one-person starting condition, postponement, explicit resumption and agreed response. Honor negotiated changes. Record each coder's evidence and rationale before adjudication. Keep private preferences, pre-acceptance predictions, actual execution, and perceived compliance as distinct observations.

The primary denominator is assigned, consented participants. Once interaction has ended, a complete record without an accepted agreement contributes zero faithful agreements. An ongoing interaction, incomplete record, missing adjudication or unassessable final agreement contributes an unknown outcome. Show confirmed and possible proportions until resolved. With full coding, report arm proportions, Wilson 95% intervals and the MAP-minus-CONTROL risk difference with a Newcombe interval. Report task mix alongside each estimate. The revised-use endpoint counts **documented** use in all consented participants. Report the request/proposal/acceptance/first-use progression separately among those with a recorded revision opportunity. A camera status or unrecognized free-text request may require transcript review.

Run `node tests/hri/workflow-analysis.mjs dataset.json COHORT_ID fidelity.json` on the unfiltered operator dataset for that cohort. The optional private coding file maps selected attempt IDs to `{"first":"FAITHFUL","second":"CONFLICT","adjudicated":"CONFLICT"}`, with `UNASSESSABLE` also accepted for any judgment. Preserve original coder worksheets separately. Exports can be restricted to a condition with `workflowCondition=MAP` or `CONTROL` on the JSON and assessment CSV endpoints.

A browser viewport receipt supports exposure only. Report inspection, change action, cancellation and committed text entry separately. A MAP entry links to the initiating action through its UUID. Missing action reports remain visible as unlinked. The journal identifies committed operations and the original question. Count participant messages and elapsed time from consent to the first recognized revised proposal. Present both exploratory seven-point distributions individually, with answered, inapplicable and missing counts. The compliance option “We did not reach execution” is stored as `NOT_APPLICABLE`.
