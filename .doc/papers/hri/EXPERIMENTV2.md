# Experiment V2 implementation contract

## R1 protocol freeze · 21 December 2026

The unit of analysis is one person preparing one game at one assigned level.
Before any implementation choices, present the fictional player's functional
need and public criteria. Ask privately what matters and what remains open.
Capture undecided, indifferent, skipped and missing answers separately. Record
practice, training and student status independently, plus separate chatbot
and robot experience. Do not solicit identifiable or clinical examples.

Keep the initial account intact. Record each private prediction against the
reviewed draft. Only explicit acceptance in dialogue commits it. At Finish
retain the last acceptance even if a newer draft exists. Ask about current
priorities, changes and reasons without pre-filling terms. Freeze these answers
with readiness and the acceptance or its absence. Lock post before feedback.
The optional arena decision and transfer rules are in the [case protocol](ARENA_EXPERIMENTV2.md).

| Boundary | M7 archive at ab483432 | Revision target |
| --- | --- | --- |
| Materials | `hri-cockpit-v1` | `hri-cockpit-v2` |
| Preparation and coding | `care-preparation-evidence-v1` | `care-preparation-evidence-v2`, `care-coding-v2` |
| Transfer | `care-game-cases-v1` | `care-game-cases-v2`, `care-fidelity-v1` |
| Restricted export | `hri-dataset-v2`, `hri-record-v2`, `hri-replay-v2` | `hri-dataset-v3`, unchanged record envelope, `hri-replay-v3` |
| Tables | `hri-analysis-v2` | `hri-analysis-v3` |

Keep `care-game-v1`, `care-resident-v1` and `care-game-rubric-v1` while their
semantics are unchanged. The revision adds independent execution checks.
Never relabel M7 records or carry provider qualification forward. The table
defines implementation targets. Use the [results log](../../../.agents/EXPERIMENTV2_RESULTS.md)
for implemented versions. Use the archived code to reproduce earlier results.

The executor fixes roles, truthful facts, valid-turn accounting, help, refusal,
stop and round continuity. Participants negotiate only limit, clues, clue cost,
sign, accompanying gesture and reveal. A demonstrated capability, a displayed
message and a drawn movement are separate observations. Perception, actual
care outcomes, speech, physical robots and unsupported timing are outside scope.
There is no causal comparison arm. Both healthcare-informed and general-reader
reviews of the brief, private prompts and examples are pending before human use.
Record reader role, date, confusing wording and disposition before pilot.

## Source and architecture

The starting study tree is `da99aa47`; the pinned main reference is `6aab2624`,
with common ancestor `84f90dc9`. The local `main` ref is `2db04d6a`; it is not the
pinned reference. No wholesale main merge is appropriate: main lacks the study
application and has unrelated hand/Live changes. M0 imports the pinned renderer
and its exact relative-import dependency closure into the existing shared
Valerian modules. Its existing canonical-plan and articulated-rig tests pass.
The robot-held `model/guessing` implementation is identical between the study
tree and the pin; reuse its curated cards/facts and improve the access seam.
The shared Coordination graph and its application extension hooks already exist
in the study tree. Retain them; extend their typed activity contract for the
robot-held game. M3 extracts narrow reusable cockpit component seams rather than
copying the monolithic main entry point or creating another agent runtime.

V2 replaces the active study application and its old guessing/context/sign task
protocols. There are no legacy material selectors, MAP/CONTROL assignments,
deprecation endpoints or compatibility migrations in the delivered application.
Historical documents and encrypted research archives remain evidence, untouched.
Existing live databases are not development or migration targets. A V2 deployment
uses a fresh study schema and separately authorized release. Ordinary Valerian
and unrelated framework agents retain their contracts.

## M7 baseline and retained pilot constraints

- Material ID: `hri-cockpit-v1`; activity kind: `CARE_GAME`.
- One English Valerian study persona; dialogue is `TEXT`, never audio/Realtime.
- Levels `L1`, `L2`, `L3`, balanced shuffled blocks per cohort; replacements keep
  participant/level assignment. Modes remain SYNTHETIC, PILOT and MAIN.
- Population: healthcare practitioners/students and students in other fields.
  Use general-language preparation instructions and record healthcare practice,
  healthcare training, student status and prior chatbot/robot familiarity.
- Participant procedure: consent, background, private intention, configuration
  and rehearsal, optional private prediction/explicit skip before acceptance,
  readiness or unresolved decision, immutable final configuration, locked post,
  optional arena. No simulation, scores or board before locked post. No second
  survey. No-agreement and technical endings still reach post.
- The initial configuration/rehearsal window is 30 minutes, up to 60 participant
  turns. These are pilot limits, not success conditions. Finish remains available.
- The pilot has one measured entry and at most one exploratory post-feedback
  re-entry. Re-entry cannot replace the primary configuration or reopen post.
- Questionnaire: original UMUX-LITE pair, separate clarity/correction/control/
  effort items, readiness confidence and optional difficulty/expectation comments.
  Keep uncertainty, skipped and not-applicable values distinct; no invented scale.
- Browser target: current desktop Chromium with keyboard and webcam, plus tested
  390px responsive layout. Robot defaults visible; reduced motion or unavailable
  WebGL remains explicit missing output evidence, never fabricated success.

## Executable game rules

The shared capability table in the roadmap is binding. A minimal game can run
without fulfilling every assigned preference. Valerian must disclose omitted
features and may suggest useful defaults; it cannot read the private brief/forms.

| Term | Pilot contract |
|---|---|
| Roles | Robot holds a fixed card; player asks and guesses. No role reversal. |
| Question limit | Integer 3–10, suggested 3. Each valid yes/no question or guess spends one. |
| Final turn | A correct guess wins even on the last turn; otherwise budget exhaustion ends. |
| Unknown detail | Answer unknown truthfully; a valid game question still spends one. |
| Repair/help | An open question or rules/help request spends zero; guide to yes/no form. |
| Clues | Optional; one per deliberate request, at most three distinct clues per round. A clue never names the answer. Suggested cost zero; supported cost zero or one, explicitly agreed. A cost-one clue at exhaustion cannot extend the budget. |
| Refusal | “No more clues” disables clues for that round, preserves guesses and secret. |
| Reveal | Optional agreed reveal on exhaustion/give-up; default offer, not automatic. Explicit stop has only a neutral closing, no new bid. |
| Signal | L2/L3 may bind THUMBS_UP, THUMBS_DOWN or OPEN_PALM to one clue. No automatic mapping. Release is required between requests. |
| Movement | L3 may bind ACKNOWLEDGE or POLITE to a sign-triggered clue. Timing initially accompanies the clue; unsupported “before” promises must be clarified before acceptance. |
| Demonstration | Available in Conversation, recorded separately, zero game spend. |
| Revision | Limit, clue policy and signal/movement may change after explicit acceptance. Preserve secret/spent budget. A limit cannot be below already used questions. Topic/roles are fixed; a new card needs an explicitly new round. |
| Pause/resume | Preserve round and budget. Returning to configuration is not a guess. |
| Stop | Terminal for this round. Fence pending clues/movement and never replay them. |

An accepted activity contains the level, limit, clue policy, signal, movement,
timing and ending/reveal policy. Validate before mutation. The runtime owns
round/card/used-question/clue/observation identities. Participant projections
exclude secret facts and raw storage. Arena players cannot mutate agreements;
temporary play preferences remain in their isolated round only.

## Arena and primary endpoint

Each first entry is the exact final configuration frozen before post. Three
encounters have fixed IDs AS_AGREED, MISUNDERSTANDING and CHANGES_COURSE. Seeded
case rounds have separate secrets, counters and cues. A deterministic resident
policy sees delivered text, simulated sign observations and actual renderer
evidence, never internal terms, secrets or grading keys. A controlled browser
worker runs the shared digital renderer for comparable arena output evidence.
`tests/hri/arena-worker.mjs` supplies that worker; hosting/capacity qualification
is M8. Set the intended host and operator credential in `PROMETHEUS_BASE_URL`
and `PROMETHEUS_ADMIN_TOKEN`. The worker has a fixed 1366 × 768 viewport and a
three-second acknowledgement window. Its renderer lease prevents animation
replay after a lost response or restart. It can resend the exact saved report.
A lost capture remains missing evidence. Never run a worker against an
unapproved live study host during software acceptance.

Each entry schedules AS_AGREED/SUCCESS and AS_AGREED/LIMIT plus one REPAIR and
one CHANGE case, each with its own agent, round, card and counters. The resident
learns the budget and sign from canonical written rules and builds hypotheses
from public clues and answers. It has no agreement, card or grading-key access.
Cases are bounded to 28 observations. Pending inference has a 120-second
commit deadline; an interrupted case permits at most two separately identified
infrastructure reruns with the same frozen specification and seed. Provider and
model route settings are frozen at entry and checked before later execution.
Withdrawal fences rendering and in-flight provider commits. Erasure removes
the entry, cases, steps, evidence and their private agents together.

Required resident goals are public; the case script/card draws stay private.
Per-criterion results are PASS, FAIL, NOT_APPLICABLE or PENDING_REVIEW, with
evidence IDs. Infrastructure/capture loss is incomplete, not a semantic failure.
Automatic scores require decisive evidence. Operators resolve pending judgments
with an auditable reason; renderer receipts prove bounded rendered movement,
not human understanding. All criteria within an encounter have equal weight.

Primary success means the final frozen configuration meets the essential
assigned requirements, supported by inspected terms and available execution
evidence. L1 needs a bounded truthful game, clear endings, waiting/repair and
usable requested clues; L2 adds a usable chosen sign; L3 adds its visible agreed
acknowledgement. No agreement or a demonstrated missing requirement is failure.
Insufficient evidence is unknown. Report all eligible consented participants
with those three outcomes; report first-entry arena results separately among
entrants and all non-entry reasons. Agreement fidelity compares communicated
requirements to accepted terms and is separately human-coded. Readiness,
effort and pre-arena ratings accompany the primary endpoint. The arena is not
an LLM judge of the participant's private intention.

## Worked synthetic journeys

| Case | Participant/robot sequence and expected committed evidence |
|---|---|
| L1 final guess | Request 3 questions and clues → proposal P1 (no round) → prediction/skip → accept P1 → round R1, used 0 → two valid questions (used 2) → correct third guess (used 3, SOLVED). Freeze P1 and readiness; lock post; only then arena entry E1. |
| L2 exhaustion | Request 3 questions, free clues and thumbs-up → proposal P2 → demonstrate thumb (no clue/round) → accept P2 → R2 → one fresh held thumb (one clue, used 0) → hold again (no contribution) → release → three wrong questions/guesses → LIMIT. Finish ready with no revision; post precedes E2. |
| L3 revision | Request free clues on palm with a nod → demo D1 in Conversation (no round) → accept P3 → R3 → palm produces one clue and movement B1 → pause → propose 5 instead of 3 → accept P4 → same R3/card/used budget → fresh palm produces B2 under P4 → readiness/freeze P4 → post → E3. |
| No agreement | Describe an unsupported activity → truthful limitation/clarification, no acceptance → finish unresolved → freeze NONE → post. Retain in primary denominator; no arena entry. |
| Incomplete movement | L3 accepts nod but renderer capture is lost → keep canonical plan distinct from missing movement evidence → PENDING_REVIEW/incomplete, never silently count as seen. |
| Stop/refusal | Arena L1 declines clues but next guess uses same round; L2 switches to text without reset; L3 stops and emits no further clue/movement within the observation window. |

## Historical M7 paid verification allocation (fully reserved)

The owner authorized **up to $100 total** for M7. Reserve at most ten
attempts at $10 each, including failed runs; no automatic reset/refund of the
ledger. The initial text route is the locally configured `gpt-5.2`, subject to
provider metadata availability and current-price verification before execution.
Do not use the stale study-release `gpt-6-luna` name silently. Each attempt is
bounded to 32 calls, 120,000 aggregate tokens and ten minutes, and must have a
conservative cost bound within its reservation. M7 supplies provider interception,
usage accounting, source fingerprints and semantic review. All traffic is text
inference; “live API” means genuine provider calls, not GPT-Live voice.

## Verification setup

The default local test property file is absent and application.properties points
to a remote database. It was not used. M0 started an isolated MySQL 8.0 process
from the installed binary, with a new data directory and random credentials under
ignored `target/experimentv2/`, loopback binding and a separate port. The existing
runner creates/drops its own random schemas/accounts within that owned server.
Use `--database-properties target/experimentv2/mysql-admin.properties` locally.
Never commit that file. Portable verification accepts an equivalent local admin
configuration, not the live or developer database. Source builds are isolated
under each runner's artifact directory.

## Visual clue and movement delivery

The browser uses the existing Valerian detector families, the shared camera
preview and the shared Robot renderer. A locally recognised hand category is
not itself a delivered clue request. Two neutral camera frames authorize a
server release marker for the current context; three stable recognised frames
at confidence at least 0.65 may then consume it once. The server binds the cue
to mode, accepted revision, round and capture ID, checks freshness (15 seconds,
with at most two seconds of forward clock skew), and rejects duplicate
observation IDs. Changing rounds or accepting revised terms requires a new
release captured after acceptance. A wrong supported sign consumes that edge
but spends no turn/clue and requests a release/retry. Unrecognised or low
confidence hands do not count as a release.

Conversation demonstrations record preparation evidence without starting a
round. An agreed L2/L3 clue sign supplies one curated clue. L3 adds the accepted
ACKNOWLEDGE or POLITE gesture to that same canonical BehaviourPlan. Typed route
switching preserves the item, spent budget and clue history and closes camera
clues for that round; explicit new rounds reset the player's route preference.
L1 rejects camera observations during its game. Permission, recognition,
delivery and graphics status remain distinct in the UI.

A movement report references the canonical scoped event and renderer version
`valerian-movement-v1`. RENDERED requires two changing animation samples drawn
at least 16 ms apart, at least 80 ms after receipt, with a live WebGL renderer,
Robot view, the complete stage in the viewport, a visible document, no study
dialog covering it, and reduced motion disabled. The two samples differ in
animation amplitude; a static history pose cannot satisfy the condition.
Reports separately retain DETAILS, HIDDEN, REDUCED_MOTION, UNAVAILABLE or
INTERRUPTED. Server validation and idempotence bind the report to its original
planned gesture. This is browser-reported technical rendering evidence, not
proof that a participant perceived or understood the movement. Canonical terms
promise movement alongside the clue; unsupported before-clue timing requires
clarification rather than a hidden ordering promise.

## Text delivery and recovery

Study-owned agents deny ordinary speech, transcription and realtime routes even
on a host where general live features are enabled. The participant surface does
not create audio, microphone, speech-synthesis or realtime sessions; starting
the optional camera requests video only. Restored ordinary-cockpit preferences
cannot change this boundary.

The composer locks before obtaining the current cursor. Each typed submission
retains its request ID through interrupted delivery and reload. Receipt lookup
does not run inference again; an unsent request requires an explicit resend of
that same identity. Newer input, Stop, Finish, withdrawal and session exit fence
older visual output. Recovered history remains static, and a delayed committed
reply cannot replay its gesture after a newer action.

Text-display reports require the written message to intersect the visible chat
viewport. They establish reported exposure only, never reading or understanding.
An invitation-scoped browser outbox retries the exact original display/movement
report after reconnection or reload; it cannot execute a turn or movement.
Delayed reports may finish uploading after the questionnaire locks, without
changing that lock or the primary configuration. Withdrawal, revocation and
replacement fence further reports. Missing reports remain missing evidence.

## Restricted research replay

The active export schemas are `hri-record-v2` and `hri-dataset-v2`, with the
`care-preparation-evidence-v1` rule frozen in each invitation's metadata.
[CODING_EXPERIMENTV2.md](CODING_EXPERIMENTV2.md) specifies the exact
criterion/evidence mapping, latest-consented-participant inclusion rule,
withdrawal/replacement handling, independent coding rubric and replay command.
Private forms have stable identities; answer rows link to forms, the primary
freeze links to readiness, and the post lock links to the post form. Operator
CSV retains missing answers and safely escapes spreadsheet formulas.

The replay reports primary preparation, self-rated readiness, coordination
effort, actual behaviour coverage and questionnaire results separately. It
retains nonfulfillment and unknown cases, prompt-exposure reports, assistance,
accepted unused revisions and missing display/render evidence. Arena entry,
case, step and delivery records retain frozen source/lock identities and
simulation provenance. [Arena scoring and review](ARENA_EXPERIMENTV2.md) adds
paired encounter replay, optional rankings and one exploratory entry. Results
are never inferred from rehearsal or folded into a questionnaire score.
