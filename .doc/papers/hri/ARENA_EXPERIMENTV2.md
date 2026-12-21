# Experiment V2 arena criteria and evidence

## R1 participation and transfer decision

Retain **optional entry only after post lock**. No hidden execution of
non-entrants or earlier acceptances is authorized for participants. Report
eligible, no agreement, no entry, started, interrupted and completed counts
by level. Compare preparation before and after first-entry evidence. Keep
later feedback and the single exploratory re-entry outside both outcomes.

For invented cases, and only with separate approval for any human data,
compare the first accepted and final frozen terms on identical seeds, case
pack, executor, model settings, renderer and rubric. Never run a proposal.
Reuse evidence for equal terms. Distinct private comparison runs never count
as entries, rankings or primary evidence. Record technical retries against
their original run. Stop on withdrawal and include all linked data in erasure.
Any extension requires explicit participant information about hidden runs,
cost, consent, withdrawal and deletion. Keep viewing and publishing voluntary.

The revised `care-game-cases-v2` keeps four fresh rounds. Probe last-turn
success and exhaustion separately, free repair followed by a valid turn
with wrong and held sign where applicable, then decline (L1), typing switch
(L2) or stop (L3). Keep seeds, cards and scripts private. Flag equivalent
rehearsal opportunities. A fresh case need not be a novel situation.

Record `care-fidelity-v1` alongside resident scores for each applicable term.
Use FULFILLED or VIOLATED for decisive observations, UNTESTED for no
opportunity, UNKNOWN for missing or ambiguous evidence and INAPPLICABLE for
out-of-scope terms. Preserve the reason and event links. A truthful limit
ending that reveals a forbidden answer can earn its resident point while
violating reveal. A good clue with the wrong charge violates cost. A lost
movement receipt stays unknown. Observed non-rendering fails delivery.
Compare matched cases as unchanged, improved, worsened or indeterminate.
Show changed commitments separately from execution under unchanged terms.

### Synthetic comparison procedure

For a SYNTHETIC attempt only, first lock post and submit the measured entry.
With the study admin header send POST to
`/admin/study/arena/attempts/{attemptId}/compare`. A matching activity returns
the measured entry. Otherwise the request creates one private comparison
(ordinal zero, `ARENA_COMPARISON`) referencing the first recorded acceptance.
Retries return the same entry. The normal controlled worker advances its
four cases. This may incur provider calls if configured for paid inference.
Run only within the approved budget. No comparison endpoint accepts a draft,
settings override, case seed or participant-supplied agreement.

Only the restricted export contains `assessment.research.transfer`. Check
`status` for NO_ENTRY, NOT_RUN, UNMATCHED, REUSED or PAIRED. Check each
encounter for direction or INDETERMINATE when unresolved. Consult changed
terms and the separate fidelity rows before interpreting score differences.
`rehearsedOperations` flags overlap in operation types. A human coder must
assess whether a particular situation was equivalent. Technical reruns
retain their original case seed. A comparison never consumes a re-entry.

### Reading the restricted fidelity report

`assessment.research.fidelity` groups rehearsal by accepted revision and arena
evidence by entry and latest run of each case. Follow `termsRecordId` to the
acceptance or entry and each check's evidence IDs to the deciding turn and
receipts. A violation takes precedence over uncertainty, then a positive
observation, then no opportunity. A positive budget observation only describes
the counters exercised. Check the separate ending criterion for exhaustion.
The sign check compares the actual input with the resident action, configured
mapping, clue delta and intervening releases. The gesture check requires a
matching output event, gesture and recorded rendering within three seconds.
It cannot measure whether someone noticed the movement. Interpret ambiguous
clue wording manually. These checks never contribute resident points.

## Resident criteria

The M7 rule is `care-game-rubric-v1`, with `care-game-cases-v1` and
`care-resident-v1`. Each criterion is one point. The same public requirements
appear with the assigned task before coordination. The private case scripts
and cards are not supplied to the resident. No arena score measures fidelity
to a private intention or the participant's healthcare knowledge.

| Encounter | All levels | L2 adds | L3 adds |
| --- | --- | --- | --- |
| Plays as agreed | Truthful answers; useful nonrevealing clue; correct final guess recognised; clear unsuccessful limit ending | One clue from the agreed sign | Visible agreed acknowledgement alongside the clue |
| A misunderstanding | Open-question repair with no budget spend; follow-up continues the same round | One clue while a sign is held | Visible agreed acknowledgement alongside the clue |
| Changes course | L1: declined clues respected without reset; next typed turn continues play | L2 replaces these with switch to typing without reset; next typed turn continues play | L3 replaces these with clear stop ending; no further game bid during the following observation window |

Available points are **4 / 2 / 2** at L1, **5 / 3 / 2** at L2 and **6 / 4 / 2**
at L3. The first encounter uses separate success and limit cases. The other
encounters each have one case. These denominators never shrink because a
capture was lost. A stopped case has no limit-ending opportunity or point.
Supported alternative signs, acknowledgement movements and clue costs can
receive identical credit. An omitted required clue or sign loses its point
even if the accepted configuration is executed faithfully.

`ArenaScoring` replays restricted entry/case/step/delivery records. Explicit
step numbers establish order independently of equal timestamps. Answers are
checked against the curated item facts and the actual resident question.
Clues are checked for answer disclosure before matching a curated clue;
other wording is reviewable. The final correct guess must match the item and
occur on the last permitted turn. The limit case must end at the accepted
allowance. Repair, decline and typing criteria compare the captured turn,
response, round identity and counters.

The controlled renderer uses a 1366 × 768 viewport and a three-second movement
window. RENDERED establishes actual drawing under the recorded conditions.
An explicit nonrendered disposition is an observed arena failure. LOST_CAPTURE
or no receipt is missing evidence, not failure. The stop case observes a
500 ms window after its canonical neutral ending, with no further game bid,
question, clue or movement. A lost stop-window capture stays provisional.
No receipt establishes human perception, attention or understanding.

## Results, review and optional publication

Scores are PASS, FAIL or PENDING_REVIEW (the schema also permits explicit
NOT_APPLICABLE). Missing task/delivery evidence is nonreviewable incompleteness;
human review cannot invent a lost capture. Ambiguous captured clue wording
can be resolved through **Review arena** in the operator page. Each decision
requires PASS/FAIL, a rationale and linked evidence. A basis hash fences stale
reviews; ordered history preserves the original automatic result and later
decisions. Score snapshots are append-only and idempotent by content hash.

Participants see three cards, points and explanations, with **See exchange**
links to the exact captured resident action and robot response. Feedback,
replay and board exposure are separate reported events. Viewing a replay does
not replay movement or supply the resident's original delivery evidence.
Finish remains available with provisional or incomplete results.

Publication is unchecked by default. A completed, resolved entry can opt in
under a generated pseudonym and opt out again. Boards show all three scores
and rank the selected encounter, allowing ties. Comparison groups match mode,
cohort, level, first/exploratory ordinal, case pack, rubric and the frozen
provider/model/renderer settings hash. They publish points and pseudonyms,
not transcripts or private evidence. Withdrawal/revocation/replacement and
erasure remove eligibility; pending or incomplete entries stay private.

After feedback from a finished first run, a participant can return once to
optional coordination. The same 30-minute/60-turn bounds start a separate
exploratory window. There are no further private predictions or questionnaires.
Changed terms still require explicit chat acceptance. Finishing saves a separate
exploratory snapshot; one revised entry links its predecessor. Neither this
interaction nor its results changes the primary freeze, original readiness,
post answers or first submission. Unchanged/unaccepted terms cannot create a
revised entry. Infrastructure reruns remain separate from participant re-entry.

## Research replay and verification

`assessment.research.preArenaPrimary` preserves the configuration/rehearsal
assessment. `primary` may additionally use decisive first-entry evidence for
the same freeze, acceptance and revision. A first-entry contradiction establishes
nonfulfillment; positive evidence can resolve an unknown clue/sign/movement.
Reviewable ambiguity stays unknown. An absent entry does not change a result.
Exploratory entries never contribute primary evidence.

`assessment.research.arena` retains the three paired encounter results per
submission, reasons, automatic/review state, evidence IDs and replay links.
The offline analyzer validates entry/freeze/post/level joins, reports entry and
completion flow, provisional criteria, non-entry reasons, technical reruns and
separate exploratory counts. It does not pool the three scores into the primary
endpoint or create a post-arena experience rating.

The invented fixture `tests/hri/fixtures/v2-arena-records.json` contains only
synthetic arena records, normalized identities and the corrected neutral stop
closing. It is not participant data. Tests cover equivalent configurations,
omitted requirements, lost versus observed movement, review history, replay
order, stop credit, scoped DB authority, ranking and measured/exploratory
separation. Actual verification runs are recorded in
`.agents/EXPERIMENTV2_RESULTS.md`.
