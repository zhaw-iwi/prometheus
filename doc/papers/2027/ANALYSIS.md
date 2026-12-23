# HRI 2027 analysis and coding guide

## Operator handoff

Keep the full export, analysis, coding sheets, screenshots, logs and flow
diagram in approved restricted storage. Use separate permissions for each
role. The scripts generate **no public dataset**. Withhold quotations, small
cells and complementary cells until the disclosure rule and release have
been reviewed. Masked dialogue can still contain identifying text. Never
upload it to the project repository or send private forms to a provider.

At the prespecified cutoff reconcile erasures, family withdrawals, assistance,
unconsented replacements, interrupted calls, pending reviews and outstanding
jobs. Preserve unresolved evidence as unknown. From the authenticated
operator interface download the JSON export for **one mode**. The underlying
request is `GET /admin/study/export?mode=SYNTHETIC` for technical tests. Use
the approved mode for research. Keep the operator secret out of URLs, history
and files. CSV is an inspection aid with one row per attempt. The JSON
contains the full evidence. Record revision, Node version, release settings,
cutoff, allowed exclusion counts and SHA-256 of the original bytes separately.

Run from the repository root using Node 22 with built-in modules. Use new
output names in a restricted directory. The CLI refuses overwrites.

```powershell
node tests/hri/analyze.mjs dataset.json provisional.json
node tests/hri/analyze.mjs dataset.json --sheets sheets
# After independent coding and adjudication, combine the signed-off copies.
node --input-type=module -e "import fs from 'node:fs';const bundle={};for(const name of ['first','second','adjudication'])bundle[name]=JSON.parse(fs.readFileSync('sheets/'+name+'.json','utf8'));fs.writeFileSync('bundle.json',JSON.stringify(bundle),{flag:'wx'})"
node tests/hri/analyze.mjs dataset.json final.json bundle.json
node tests/hri/analyze.mjs dataset.json repeat.json bundle.json
Get-FileHash final.json,repeat.json
```

Run only after the analysis cutoff. Do not monitor recruitment using the
benchmark. Identical ordered inputs and code must produce identical files.
Internal digests use UTF-8 JSON.stringify on parsed objects in export order.
Re-export or recoding requires a new digest and a documented reconciliation.
A stale join, mixed release, missing link or discrepant outcome stops the
analysis. Inspect the source and document the disposition before rerunning.

## Restricted data dictionary

| Path | Unit and interpretation |
| --- | --- |
| `hri-dataset-v4.attempts[]` | One `hri-record-v3`. Session identifies mode, cohort, participant, predecessor, original level, timestamps and locks. Group by participant, follow replacements in order and select the latest consented attempt. Withdrawn or revoked families and never-consented invitations contribute only permitted flow counts. Erased records cannot be reconstructed. |
| `records[]` | Ordered evidence with stable id, kind, sequence and server time. METADATA fixes the exact task and model route. TURN joins requests by requestId. ACCEPTANCE identifies an executable version. ASSESSMENT_REFERENCE, PRIMARY_FREEZE and post lock delimit the final game. ARENA records distinguish measured and private entries, cases, retries, steps, delivery and review. |
| `forms[], answers[]` | Private form id and item. SKIP, NOT_APPLICABLE and NOT_SUBMITTED stay distinct. O1/O2 text stays in the export. Review those accounts separately for help, obstacles and unresolved needs after dialogue coding. Keep a restricted log with source IDs and rationale. |
| `assessment.research` | `hri-replay-v4` with history, effort, transfer, fidelity and `care-fulfilment-v1`. Reconcile each reported pass with the observed step, delivery and any review. Provider service time requires the restricted trace. Turn latency is end to end. |
| `hri-analysis-v4.people[]` | One eligible person. Keys link to the selected attempt and original family. Proposals and commitments preserve record IDs, enabled terms and changed fields. First/final coverage uses W, WS or WSM as full coverage. A missing version is null. An empty enabled set has zero coverage. |
| `levels.*.flow, primary, sensitivity` | Invitations through optional viewing, exclusions and stage counts, all eligible denominator, confirmed and known rates, bounds, unaided rate, reasons and overlapping subgroups. Absent frequency keys mean zero. Null ratios have no denominator. |
| `requirements, execution, coordination` | Term transitions, check opportunities, common complete-case totals, term violations, paired coverage changes and repair counts. A reused result is one execution. Include declined, incomplete and unchanged comparisons. Use contributing people for inference. |
| `burden, questionnaire` | Seconds, turn counts, complete scale summaries, item and experience tables, A3 bands, response by outcome, raw UMUX-LITE, P alpha and inter-item correlations. One person per response. Cross-tab keys use a vertical bar in the order given by the table. |
| `benchmark, designSensitivity, secondary` | Proposed intersection-union decision, exact two-sided intervals and hypothetical power. H2 uses starter message means, H3 uses paired coverage changes, H4 uses complete P and I minus four. 10,000 whole-person within-level draws with seed 20271223. Flag fewer than five contributors, missing replicates and degenerate intervals. |
| `coding` | Eligible, selected and coded counts, raw label-pair counts, agreement and kappa. Null means undefined. The companion `.flow.md` shows milestones reached by level. |

## Independent dialogue coding

Train on invented cases from [the reference set](../../../tests/hri/fixtures/2027-reference.json)
and [the protocol](EXPERIMENT.md#8-outcomes-and-coding-manual). The custodian
retains the mapping. Give each coder only their assigned masked cases and
blank sheet. Use unique pseudonymous coder codes. Do not share a completed
sheet until both independent copies have been locked. Double-code all pilot
cases and a seeded quarter per level rounded up for MAIN, stratified by post
completion. Preserve order, IDs and hashes. Assign the third reviewer all
doubly rated cases, including agreements. A null labels field is missing
coding. Unadjudicated double-coded cases do not enter resolved counts.

Replace `labels` with an object such as this invented L2 example. Substitute
actual event IDs. The participant asks for written clues, mentions awkward
typing and later selects a palm. No sign had been explicitly requested when
the first proposal omitted one.

```json
{
  "instructionId": "turn1", "capabilityId": "turn2",
  "rationale": "The first instruction mentions typing difficulty.",
  "requirements": {
    "W": {"initial":"EXPLICIT","introducedBy":"PARTICIPANT","explicitId":"turn1"},
    "S": {"initial":"IMPLICIT","introducedBy":"VALERIAN","explicitId":"turn2"}
  },
  "opportunity": "OBSERVED",
  "episodes": [{
    "term":"S","kind":"OMISSION","initiator":"PARTICIPANT",
    "startId":"turn1","repairId":"turn3","acceptanceId":"agreement4",
    "useId":"turn5","outcome":"RESOLVED",
    "rationale":"A palm was chosen and explicitly accepted."
  }]
}
```

Use the first substantive instruction, excluding greetings and requests for
help alone. Use null for absent links. Label each applicable W/S/M as
EXPLICIT, IMPLICIT, ABSENT or UNCLEAR. Identify the first explicit mention
by PARTICIPANT, VALERIAN, INTERFACE or UNKNOWN. Silence cannot establish a
preference. Compare guide exposures and actual utterances with the proposal.
Code NONE or UNCLEAR with an empty episode list when appropriate.

For an OBSERVED discrepancy use W, S, M, LIMIT, COST, REVEAL or UNSUPPORTED.
Choose OMISSION, CONTRADICTION, UNSUPPORTED, CHANGED_MIND or EXECUTION.
A contradiction also needs the earlier participant `requestId` (a dialogue
event id). Record RESOLVED only after correction and acceptance. Otherwise
select PERSISTENT, INTRODUCED or INDETERMINATE. Cite the first applicable use
when observable. Keep repeated discussion in one episode. A reopened issue
links `reopens` to the earlier `term:startId`. Preserve each rationale. Inspect
the actual final execution and corresponding fidelity checks separately,
including contrary evidence and G1–G7 responses after unmasking.

## Replication gate

Run `node --test tests/hri/*.test.mjs`. Run the M6 local database suites
in [RESULTS.md](RESULTS.md) then `node tests/hri/rehearse-analysis.mjs`.
This checks only invented exports. A second analyst must independently
reproduce F01–F12, inspect evidence links and approve the coding manual,
analysis assumptions and disclosure rules before research use.
