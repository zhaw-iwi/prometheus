# Experiment V2 research replay and coding

This is the active pilot coding specification, `care-preparation-evidence-v1`.
It accompanies [EXPERIMENTV2.md](EXPERIMENTV2.md). All examples are invented;
software qualification is separate from permission to recruit participants.

## Records and analysis unit

Use the restricted operator JSON export, `hri-dataset-v2` containing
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

## Reproduction

Run `StudyReplayTest,StudyAssessmentTest` through the project test workflow, then:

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
