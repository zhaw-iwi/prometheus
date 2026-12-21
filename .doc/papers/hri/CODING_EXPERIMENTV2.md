# Experiment V2 research replay and coding

The R1 manual is `care-coding-v2` for `care-preparation-evidence-v2`.
It accompanies [EXPERIMENTV2.md](EXPERIMENTV2.md). All examples are invented;
software qualification is separate from permission to recruit participants.

## Records and analysis unit

Use the revised restricted operator JSON export, `hri-dataset-v3` containing
`hri-record-v2` attempts. Its immutable metadata includes assigned materials and
their SHA-256, level, capability/evidence contract, source revision/dirty flag,
model routes/settings, bounds and camera provenance. An export contains
committed turns, exact acceptances, canonical events, display and movement
reports, procedure checkpoints, private form identities and answer rows.
Raw participant video/audio and provider credentials are not exported.

Use one person per assigned level. Select the latest consented attempt by
creation time; an unconsented replacement does not erase an earlier consented
observation. A latest consented attempt marked WITHDRAWN or REVOKED is excluded
from substantive outcomes and retained in the appropriate flow count. Keep
linked consented attempts for assistance and technical-flow counts. Replacement
links must retain the same person, level, cohort and materials. Erasure removes
the participant's entire replacement family and its evidence. Deleted records
cannot be reconstructed from a later export; exported files require the same
withdrawal/deletion handling under the approved protocol.

Report invited, consented and eligible people separately. Each level's primary
denominator includes eligible no-agreement, early-finish, technical and no-arena
participants. A questionnaire answer row is never a participant or an independent
observation. Export versions separately; do not pool different materials, case
packs or rubrics. SYNTHETIC, PILOT and MAIN remain separate.

## Planned comparisons

Count people once within level for each reported proportion. For nested
descriptions also give term or episode counts and contributing people.
Show missing, unavailable and inapplicable counts beside each denominator.
Use participant-level resampling for uncertainty, never independent turns.

| Question | Observation and comparison | Denominator | Limitation |
| --- | --- | --- | --- |
| RQ1 Intention | Initial private statement, first explicit mention and final account by term. Compare retained, changed, newly stated, dropped and unresolved priorities. | Eligible people with both accounts, plus coverage among all eligible | Silence does not establish indifference or discovery. |
| RQ2 Repair | First proposal after each request versus correction, alternative, freeze and use. Count resolved, persistent and newly introduced conflicts. | People with an observable discrepancy, plus episodes per person | A revised draft alone establishes no repair. |
| RQ3 Understanding and fidelity | Prediction versus its draft, final preference versus freeze, delivery versus accepted term. Compare first and final only on matched cases. | Predictors, paired accounts and agreements, and tested terms respectively. Report coverage among eligible and matched entrants. | Optional participation selects entrants. A receipt cannot establish understanding. |
| RQ4 Modality | Compare common requirements by assigned level. Separate configuration, recognition, delivery and drawing. | All eligible per level, sign only L2/L3 and movement only L3 | Cumulative tasks differ in complexity. |
| RQ5 Burden | Compare time, turns, help, assistance, revisions, readiness and confidence by primary outcome. Report each post item separately. | Eligible with observed measure per level, complete pairs for UMUX-LITE | Early exits and unanswered items may be selective. |

| Poster guideline | Observation and comparison | Denominator | Limitation |
| --- | --- | --- | --- |
| Communicate capabilities | Guide exposure, capability request or demo before first proposal versus later use | Eligible people per available feature | Prior knowledge may explain use. |
| Navigable workflow | Stage transitions, help and returns versus reaching freeze and post | Eligible starters, including technical endings | Completion cannot establish ease. |
| Explicit agreement | Compare reviewed proposal, prediction and accepted revision with finish snapshot | People with proposals, including no acceptance | Acceptance alone cannot establish comprehension. |
| Persistent state | Compare round identity, spent turns and unchanged terms across interruptions | People with comparable pause, switch or edit events | Missing follow-up leaves continuity unknown. |
| Joint grounding | Compare communicated need, restatement and private prediction at the same revision | People with linkable requests and drafts, report prediction coverage | Unexpressed wishes are unavailable to the agent. |
| Recovery | Compare correction request with revised terms, acceptance and first applicable delivery | People with repair opportunities | An untested correction has no execution result. |
| Reflection and revision | Compare rehearsal, final explanation, changed or unchanged freeze and optional later entry | All eligible, then entrants separately | Post precedes feedback. Re-entry is exploratory. |

## Primary evidence rules

The exact accepted configuration, or its absence, is captured at Finish and
frozen with private readiness before post. Rehearsal evidence must reference
that acceptance's revision and precede its freeze. An older rehearsed version
does not establish that an accepted but unused revision worked. An unaccepted
draft cannot replace accepted terms. Readiness is a separate self-report.

| Essential requirement | Decisive evidence | Otherwise |
| --- | --- | --- |
| Bounded, robot-secret truthful game, repair and clear endings | A valid accepted CARE_GAME contract under the frozen supported executor/evidence version. Its enforced protections establish capability; actual exercise is reported separately. | No frozen agreement or invalid terms: nonfulfillment. No freeze or unknown executor evidence rule: unknown. |
| Useful requested clues, all levels | Clues enabled and a curated written clue committed under the frozen acceptance, with reported text exposure. | Disabled: nonfulfillment. Not tried or no display report: unknown. |
| Usable sign, L2/L3 | A configured supported sign and a scoped SIGN_CLUE operation with reported text exposure under the frozen acceptance. | Missing configuration: nonfulfillment. Not tried or missing delivery: unknown. |
| Visible agreed acknowledgement, L3 | The configured gesture in the sign-clue event and its validated RENDERED receipt. | Missing configuration, or a delivered clue whose plan contradicts the promised gesture: nonfulfillment. Missing capture or fallback: unknown. |

Any decisive failed requirement gives NONFULFILLMENT. All requirements passing
give SUCCESS; otherwise use UNKNOWN. Available guarantees do not imply every
ending was experienced. A ready participant can have an untested limit ending.
Configuration suitability is separate from fidelity to the person's communicated
requirements and from the correctness of the model's interpretation of free text.

The behaviour table retains CONFIRMED, CONTRADICTED, NOT_TRIED,
MISSING_DELIVERY_EVIDENCE, MISSING_TASK_EVIDENCE, PENDING_REVIEW, NOT_RENDERED
and NOT_CONFIGURED. Clues are checked against the restricted card and curated
clue index. Answer-revealing text is contradicted; other noncurated wording
requires review. An incomplete recording cannot establish overall success. A viewport report
does not establish reading; a renderer report does not establish perception or
understanding. Hidden/Details/reduced-motion/unavailable playback is different
from a missing report. These states must not be recoded as successful movement.

The export preserves `preArenaPrimary` and adds separately identified first-entry
arena observations to `primary` for the exact same acceptance and freeze.
Decisive positive evidence can resolve an unknown requirement; a contradiction
establishes nonfulfillment. A controlled observed rendering fallback fails the
arena movement criterion, whereas a lost capture stays unknown. Reviewable
semantic ambiguity remains unknown. The [arena rules](ARENA_EXPERIMENTV2.md)
specify the criteria, observation windows and review history. Later exploratory
versions cannot replace the frozen configuration or supply primary evidence.
Retain the three encounter scores separately, including missing entry and
incomplete runs. Do not infer a post-arena experience rating: none is collected.

## Independent human coding

Each export includes blank `assessment.research.humanCoding.firstCoder`,
`secondCoder` and `adjudicated` objects. Each coder works independently, records
supporting record/event/request IDs and a short rationale, and leaves unknown
cases explicit. Keep initial labels when adjudicating disagreements.

1. **Fidelity to communicated requirements:** FAITHFUL, CONFLICT, UNKNOWN or
   NOT_APPLICABLE. Compare actual requests/corrections, explicitly accepted
   alternatives, agent restatement and accepted snapshot. A preference recorded
   only in a private form is not a communicated requirement.
2. **Understanding:** SUPPORTED, CONTRADICTED, UNKNOWN or NOT_APPLICABLE. Compare
   the private prediction/understanding answer with the relevant accepted terms.
   Keep SKIP, UNSURE, empty optional text and absent form distinct.
3. **Prompting:** PROMPTED, SPONTANEOUS, AMBIGUOUS or NOT_OBSERVED. Timeline
   `PROMPT_EXPOSURE` reports, task assignment and `GUIDE_CUE` clicks are separate.
   A preceding prompt does not prove causation; lack of a report does not prove
   spontaneity. Record the basis for any spontaneous-use attribution.
4. **Repair:** record the observable opportunity, who initiated it, issue,
   attempted correction and subsequent operation. Use NO_OBSERVED_OPPORTUNITY
   when appropriate. A changed proposal, its acceptance and use under changed
   terms are separate observations; do not equate revision with improvement.

Use operator assistance records separately from study-help clicks and robot
help requests. The timeline links committed operations and receipt delivery;
the request list also retains rejected and uncertain submissions. Client times
are reported timestamps; server record times establish commit/upload order.

UMUX-LITE uses a complete pair only. Report raw 0–100 and the separately labelled
2013 regression adjustment; do not impute missing responses or combine the
exploratory clarity, correction, control and effort items into a new scale.

## Reconstructing a revision

In the restricted export, read `assessment.research.history` alongside
`timeline` and `requests`. Follow each proposal's turn, input and response
IDs to the original exchange. The prediction form refers to its draft revision.
START advances the revision, so the history joins the latest exact proposal to
the acceptance via the committing request and snapshot. Unaccepted drafts have
no acceptance ID. A missing proposal link means the review cannot be reconstructed.
Compare proposal changes to the prior draft and commitment changes to the prior
acceptance. First observed operations refer to committed turns under the
agreement revision. Consult display and movement records separately. Prompt IDs
refer to reported exposure or clicks. A prior click alone establishes no influence.
Only the freeze identifies the measured acceptance. Later exploration is excluded.

## Requirement coding procedure

Code initial answers blind to later history. For each supported term retain
the first source and ID, account status, observed prompt or guide ID, exact
request and first corresponding proposal, correction IDs, first and final
acceptance, prediction revision, first applicable use and frozen outcome.
Then read the final account. Preserve ambiguous or missing links as unknown.
Code a discovery only with explicit evidence of learning. Code a deliberate
alternative only with stated assent to the change. Record an unnoticed
conflict only with contrary prediction or explicit retrospective evidence.
Code an uncommunicated preference separately. Never infer intent from points.

Distinguish no observed opportunity, unresolved with no attempt, attempted
but unresolved, resolved, and unknown. Keep execution violations separate
from misunderstanding and configuration failures. Record assistance across
linked attempts including who helped and when. Keep assisted cases in the
primary denominator and show unassisted results separately. A technical
replacement does not give another independent observation. Preserve records
of withdrawn or revoked people only to the extent permitted for flow counts.

The [invented label checks](../../../tests/hri/intent.test.mjs) fix contrasting
cases before collection. Two independent reviewers must cite IDs and retain
original labels, raw agreement and the adjudicator's reason for each change.
Both independent coding and reader review remain pending.

## Analysis release and independent labels

Use `hri-analysis-v3` with `care-coding-v2`. Keep the source export read-only.
The SHA-256 in the table file covers UTF-8 JSON.stringify of the parsed export
in source key order. Supplying no coding file leaves all eligible cases pending.
Give reviewers separate copies. Show only the initial account in the first
pass and lock those labels before revealing later records. Use stable unit
IDs per term and episode. Log additions and disagreements during alignment.
Never discard a unit because the other coder initially missed it.

Provide a separate JSON file with schema `care-coding-v2`, `datasetSha256`
and `attempts` keyed by included attempt ID. Each coded attempt has
`firstCoder`, `secondCoder` and, after review, `adjudicated`. Each contains
a pseudonymous `reviewer` and `requirements` list. The adjudicator also
records a rationale for the resolution. Retain original labels. Every unit
has id, term, change, source, prompt, communication, repair, understanding,
use, evidenceIds and rationale. Use the finite categories in
[paper.mjs](../../../tests/hri/paper.mjs) and the invented file construction in
[coding.test.mjs](../../../tests/hri/coding.test.mjs). Cite the actual forms,
request and proposal exchanges, decisions and use where observable. Explain
missing opportunities. Check descriptive agreement per field before inspecting
the adjudicated counts. Example rows contain only pseudonymous references.
Review and redact the underlying exchange separately before any publication.

Run `node tests/hri/analyze.mjs input.json tables.json labels.json` on the
protected analysis machine. Keep all three files restricted. After withdrawal
or erasure remove affected local files, labels, examples and derived outputs
under the approved policy and rebuild from a fresh export. A fingerprint
mismatch prevents accidental reuse of an old label file.

For a proposed descriptive MAIN, use one person as the resampling unit within
level. Report exact counts and missingness plus 95% participant bootstrap
intervals (10,000 resamples, seed 20261221) for primary proportions and
within-person changes. Resample each person's complete history together.
Report sparse outcomes as counts and use Wilson intervals for binary rates
at the boundaries. A planning target of 43 eligible people per level gives
roughly ±15 percentage points at the worst-case 50% proportion using the
normal approximation. This is a precision illustration. Size the actual
sample after a separate pilot estimates missingness and voluntary entry.
Freeze the resulting recruitment target and analysis before MAIN. Avoid
causal or powered between-group claims.

## Reproduction

Run `StudyReplayTest,StudyAssessmentTest,StudyResearchIntegrationTest` through the project test workflow, then:

```powershell
node --test tests/hri/coding.test.mjs
node tests/hri/analyze.mjs target/experimentv2/replay-fixture.json target/experimentv2/analysis.json
```

The checked-in invented fixture has 15 attempts, 14 people and 12 eligible
observations: L1 1 success / 2 nonfulfillment / 2 unknown; L2 2 / 0 / 1; L3
1 / 1 / 2. It includes an unconsented invitation, withdrawal, a replacement,
no agreement, technical finish, unresolved readiness, accepted unused/used
revisions and missed/missing/contradictory movement. All completed questionnaires
have no arena entry, showing that they remain in the primary flow.

For actual restricted exports, pass the dataset JSON filename to the same
analyzer. It checks replacement, form/answer, freeze and criterion-evidence joins
before generating level-wise flow, readiness-versus-primary and behaviour
tables. Operator CSV is an answer-row derivative with repeated attempt fields;
use the JSON participant grouping for denominators. Protect both outputs as
research data.
