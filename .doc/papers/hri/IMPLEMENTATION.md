# Experiment V2 implementation

One invitation binds an attempt to `hri-cockpit-v2`, the assigned brief, the
information shown, procedure, capabilities and recorded settings. See the
[protocol](EXPERIMENTV2.md) and [operations](RUNBOOK.md). Human collection is closed.

## From intention to evidence

| Phase | Authority | Evidence and recovery |
| --- | --- | --- |
| Invitation, consent and background | StudySessions, StudyAllocator, StudyMaterials | Immutable material copy, block assignment, information version, replacement chain and separate SYNTHETIC, PILOT and MAIN modes. |
| Assigned brief and private preparation | StudySessions and StudyProtocol | Initial account and preference status are separate from the preparation prompts. Answers and drafts never instruct the model. |
| Proposal and acceptance | StudyCoordinationAgent and the shared Coordination graph | Review a particular draft, predict or mark unsure/skip, then explicitly agree in chat. StudyHistory links proposal, prediction, acceptance, changed terms and use. Demonstration alone cannot commit a rule. |
| Rehearsal | CareGame, StudyTurns, StudyRecorder | The executor keeps the secret, budget and curated facts. The classifier interprets text. Request IDs, canonical events, receipts and display reports distinguish a committed turn from a visible response. |
| Finish and reflection | StudySessions and StudyResearchContract | Snapshot the last acceptance or its absence. Record a newer draft separately. Final priorities, changes and readiness join one immutable primary freeze. Post locks before any results. |
| Optional arena | StudyArena, ArenaResident, StudyArenaResults | The frozen acceptance drives four fresh cases for three encounters. A controlled browser reports text and movement. An optional later return cannot overwrite the first entry or answers. |
| Restricted analysis | StudyReplay, StudyAssessment, StudyFidelity and StudyTransfer | Reconstruct primary evidence, per-term performance, exposure, review and reruns. Resident points and fidelity are separate. Human interpretation uses the [coding manual](CODING_EXPERIMENTV2.md). |

## Web and storage boundary

`StudyWebDeployment` redirects the dedicated root to the invitation page.
Only the study UI, participant and admin APIs, health, error handling and
allowlisted shared components, hand and embodiment assets are exposed.
The participant uses `X-Prometheus-Study-Token`. Operator calls require
`X-Prometheus-Admin-Token`. Do not put either in a URL or a report.
The server uses a token digest. The browser tab retains the invitation
and drafts for recovery. The operator must save a new invitation when issued.

The reduced Valerian cockpit uses text only, a browser [camera](CAMERA.md)
and Robot or Details. The study serves Space Grotesk, Spline Sans Mono
and Bootstrap Icons locally. Its theme control stores only a light or dark
preference under `coordination-study.theme`. The invitation card links to
the study introduction and privacy statement. In the three-column layout
the private prediction appears above Sensing. The robot appears above
the written preview so that a long reply cannot push it out of view.
The browser timestamps observations from the latest
server page time and monotonic elapsed time. The server checks freshness
on receipt. Delivery receipts track rendering separately from
the action plan. One Spring process owns admission and in-memory execution.
Use a new database for V2. Persist the runtime journal, attempts, operator
records, forms, receipts, evidence and arena tables together.

`GET /admin/study/export?mode=SYNTHETIC` returns restricted `hri-dataset-v3`.
The optional `cohortId` narrows the scope. Per-attempt export is available at
`/admin/study/attempts/{id}/export`. Use the JSON export for participant-level
analysis. CSV repeats participant fields across answer rows. The synthetic-only
`POST /admin/study/arena/attempts/{attemptId}/compare` compares accepted terms
after post lock and entry. It cannot publish a score, use a proposal or add
an execution for a human participant. See [arena rules](ARENA_EXPERIMENTV2.md).
