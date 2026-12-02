# Study operator and pilot handoff

Read PAPER_BRIEF.md and STUDY.md for the research purpose; INSTRUMENTS.md defines
assessment/coding. The dedicated coordination deployment supports PILOT and MAIN
invitations. Software tests use invented SYNTHETIC records only.

## Build and configuration

Use the branch and exact commit reported in RESULTS.md. Run the integrated
acceptance command in ACCEPTANCE.md. Its `release/` JAR excludes local configuration
and test fixtures; retain its SHA-256 and manifest with the protocol version.
Do not distribute the ordinary development JAR, which may contain local properties.
After acceptance, an isolated release can also be built and launched as follows
(the private configuration path is an example to replace, not a supplied file):

```powershell
.\mvnw.cmd -Pstudy-release "-Dprometheus.build.directory=target/hri-release" -DskipTests clean package
java -jar target/hri-release/prometheus-0.0.1-SNAPSHOT.jar --spring.config.additional-location=file:C:/private/prometheus-study/application.properties
```

The explicit build directory keeps this package separate from the editor's
`target/classes`. The private file must contain the settings below, including
credentials and endpoint configuration. The release includes public defaults
in `config/application.properties` for `gpt-6-luna` with effort `none`,
closed persistence contexts after transactions and batched Hibernate reads.
External Spring settings can override these. Remove stale per-purpose model/effort
overrides to use the study default. For a dedicated study process launched from
source, add `src/study-release/resources/config/application.properties` as a
Spring additional configuration location.

Run one Java process against a dedicated MySQL schema. Supply settings through
environment variables or a private external properties file; do not copy secrets
into this document, Git, invitation URLs, or screenshots. Required configuration:

| Setting | Study operating value |
| --- | --- |
| `spring.datasource.url/username/password` | Dedicated deployment schema/account; separately backed up |
| `spring.datasource.hikari.maximum-pool-size` | 40 on the dedicated Whitetip host, minimum idle 4; 10 for the local reference |
| `prometheus.runtime.tick.enabled` | false |
| `prometheus.live.enabled` | false |
| `prometheus.study.max-active` | 20 for the hosted synthetic camera workload; set to the approved intake for human sessions |
| `prometheus.study.presence-seconds` | 120 |
| `prometheus.study.max-turns` | 50 new ingress requests per attempt |
| `prometheus.study.interaction-minutes` | 45 after agent provisioning |
| `prometheus.admin.token` | Dedicated secret; enter only into operator UI |
| `prometheus.study.source-revision/source-dirty` | Actual deployed commit / false for frozen build |
| `prometheus.study.collection-enabled` | true on the dedicated coordination host, false by default elsewhere |
| `prometheus.study.information-version/information-text` | Participant sheet as plain text and its internal consent identifier, frozen for each invitation |
| `openai.*` and optional purpose routes | Exact reviewed model/effort from PROVIDER_MATRIX/RESULTS; 30-second timeout, 2,048 completion-token cap |

The observed bounded A/B/C live scripts used 5-8 calls and about 29,500-31,900
tokens each. Four such sessions suggest roughly 20-32 calls and 118,000-128,000
tokens per wave; two waves/hour suggest 40-64 calls and 236,000-256,000 tokens/hour.
These are planning estimates from short synthetic scripts, not maximum costs.
Bursts and longer human histories require additional provider allowance.

Keep provider/account RPM, TPM, spending limits and hosting DB allowance in a
restricted deployment record. OS-11 gives bounded call/token evidence, not an
account quota or a maximum human-session cost. Configure alerts/spend limits before
opening a wave. Changing models or prompt routes requires affected semantic trials. Longer human
histories or faster intake can exceed the scripted query estimate; inspect pilot
query/turn volume and lower intake further before main collection when needed.

Expose the participant and operator pages over HTTPS on the same origin. Preserve
custom credential headers and SSE streaming through the proxy; disable buffering
and test reconnect. Restrict operator access, configuration and backups. Do not run
another application process or edit study ownership directly in the DB: admission
leases and the ownership index assume one process. Keep invitations private;
participant credentials are removed from the URL and held in tab session storage.

## Dedicated Heroku deployment

Push `experiment/hri-2027-coordination` to GitHub to deploy that revision to
`coordination`. The branch workflow uses the repository's Heroku deploy secret.
For the equivalent CLI deployment, `heroku git:remote -a coordination -r coordination`
adds the remote, then `git push coordination experiment/hri-2027-coordination:main`
deploys the experiment branch. The [study entry](https://coordination-04ee437b1a57.herokuapp.com/)
and [operator page](https://coordination-04ee437b1a57.herokuapp.com/hri-study/operator.html)
use the same origin. The operator credential is the app's `PROMETHEUS_ADMIN_TOKEN`.
Both pages offer the [study privacy statement](https://coordination-04ee437b1a57.herokuapp.com/hri-study/privacy.html)
in the header, including the study contact. Configure the [participant sheet](review/v0.1/PARTICIPANT.md) as the information text for new invitations.
For the numbered guides, first apply the [additive guide schema](schema-guide.sql) during an approved release using schema validation. Create a **new cohort**, select **Numbered task guides (v8 camera)** and issue invitations from that cohort. Verify the cohort ID and frozen version in a synthetic export before issuing human invitations. Additional invitations in the classroom cohort use its earlier condition. A replacement inherits the predecessor’s snapshot.

The December classroom protocol used fresh camera invitations with material version `hri-text-v7` for both
waves to show the workflow orientation. Previously issued invitations retain
their original materials. Before consent, check the short summary and expand
“Study information and privacy” to see the full information for that invitation.
For simultaneous agent creation, configure this app's Hikari pool with
`SPRING_DATASOURCE_HIKARI_TRANSACTION_ISOLATION=TRANSACTION_READ_COMMITTED`.

Use one Java 21 web dyno, the `heroku/java` buildpack and Maven options
`-DskipTests -Pstudy-release`. Enable Heroku runtime dyno and build metadata.
The launcher reads the attached Whitetip credentials at startup and verifies the
database hostname using the [AWS Ireland RDS trust bundle](https://truststore.pki.rds.amazonaws.com/eu-west-1/eu-west-1-bundle.pem).
Keep `PROMETHEUS_STUDY_DEDICATEDWEB=true`. For real inference, supply the approved
OpenAI project key as `OPENAI_KEY` in Heroku config and verify account RPM/TPM.

For an operator-run **synthetic** capacity rehearsal, additionally build with
`study-rehearsal` and temporarily set `STUDY_REHEARSAL=true`. This launches the same
study code with scripted one-second inference. Only the authenticated rehearsal
endpoints are available alongside the study. Set the test admission cap to the
wave size. Run `node tests/hri/capacity.mjs <private-output-directory> 1800` with
`PROMETHEUS_BASE_URL` set to the exact coordination HTTPS origin (no trailing slash),
`PROMETHEUS_HOSTED_REHEARSAL=whitetip`, `PROMETHEUS_STUDY_SENSING=camera`,
`PROMETHEUS_STUDY_WAVE=20` and the admin token in the environment. The output
contains private synthetic recovery credentials and belongs outside version control.
Restart into the release entry point, use the same command with `--recover` in
place of the duration, and return the admission cap to its approved operating value.

## Schema and upgrade

For an existing pre-cohort deployment using schema validation, apply the
[additive cohort schema](schema-cohorts.sql) before starting the new build.
The three statements create the cohort table and add nullable membership columns
and lookup indexes. Existing sessions remain accessible in **All sessions in this dataset**.

The repository uses Hibernate schema generation, with no migration framework.
For a new empty dedicated schema, initialize with `spring.jpa.hibernate.ddl-auto=update`,
inspect startup/health, then use `validate` for the frozen deployment. Back up and
rehearse any upgrade on a restored copy before changing a populated study schema.
No destructive migration or historical-data conversion has been authorized.

Study tables are `study_attempt`, `study_form`, `study_turn`, `study_record`,
`study_allocation`, `study_batch`, and `study_cohort`, alongside the existing agent runtime tables.
Attempt ownership is unique; token hashes are unique; form kinds, turn request IDs
and recorder keys are unique within attempts. OS-12 adds nullable
`study_attempt.interaction_started_at` (microsecond timestamp), populated when a
fresh agent is provisioned. Old synthetic fixtures can have null start times;
the ingress-count bound still applies. Create fresh invitations for the pilot.

Do not manually modify frozen metadata, snapshots, forms, receipts or material
versions. Each invitation freezes its information/materials. A changed protocol
requires a new material version and new invitations, with affected verification.
Database backups are the recovery source; JSON exports support analysis/audit and
are not a complete runtime restore format.

## Before each wave

1. Check DB health, provider availability, quota/headroom, disk space, HTTPS/SSE
   and the deployed revision/configuration. Use synthetic mode for the smoke.
2. In `/hri-study/operator.html`, provision a small synthetic batch. Complete one
   assigned scenario, including prediction, acceptance, revision, probe and forms.
   Reload/reconnect; ensure the draft and receipt survive. Check JSON completeness
   and answer CSV. Do not call synthetic records participant results.
3. Choose the dataset and cohort for the wave. Each cohort balances its own
   selected tasks. Ungrouped invitations use balanced blocks of all three tasks.
   Keep the assigned task when issuing a replacement. Invitation
   credentials are returned once. Save/distribute them securely. Batch retries
   return identities, not secrets; a lost invitation needs a linked replacement.
4. Admit no more than the approved wave cap. The shared reference supports
   two four-person waves/hour for simulation only. For the dedicated camera
   host, use the [Whitetip measurements](RESULTS.md#hosted-whitetip-camera-rehearsal)
   and the study's actual provider limits to choose the intake schedule. For
   asynchronous participation, the operator must enforce this intake schedule;
   the automatic cap limits simultaneous presence, not starts per hour. Leave
   time between waves for export and recovery, and name the available operator/support contact. An issued
   invitation is not an admitted interaction; private preparation saves only once
   a slot is available. Keep the page open while retrying a full wave.

## During and after interaction

- Participants use typed dialogue and real camera-derived observations. No microphone,
  raw-image upload, real patient data or actual medication recommendation is involved.
  Scenario B requires a participant-arranged consenting adult helper; see CAMERA.md.
- Visible pages renew presence every 30 seconds. After 120 seconds hidden/offline,
  a slot may be reassigned. Returning pages reacquire; assignment/history stay saved.
  The UI explains a full wave and retains Finish/withdrawal. There is no queued
  background inference waiting for capacity.
- Pending/uncertain turns retain their request identity. Check the saved receipt;
  do not recreate or automatically resend an uncertain request under a new ID.
  Cancel/reconcile explicitly. Technical failure or no agreement still proceeds
  to understanding and post-interaction questions; preserve the ending reason.
- At 50 ingress requests or 45 minutes, further interaction is bounded. Use Finish
  and the timeout ending, then complete assessments. This does not claim success.
- Log assistance as TECHNICAL, PROCEDURAL or CONTENT. Content help can affect the
  research outcome and must remain visible in analysis. Keep unsuccessful attempts.
- Revoke lost/compromised invitations; replacement retains participant/task linkage.
  Do not overwrite an existing attempt or count replacements as independent people.
- Export JSON/CSV outside active waves. Check recording, procedure, configuration,
  display and unresolved-request indicators separately. Save the exact build,
  materials, operator assistance and failure records with the dataset.

Dataset `participants` counts issued pseudonymous identities, including invitations
that never consented. Research denominators must filter by mode/consent and declared
inclusion rules; report invited, consented, started, completed, withdrawn and failed
separately. Do not treat all provisioned identities as N or discard failed sessions.

## Recovery

Stop admission during maintenance. Restart the same build/schema/configuration;
ownership reloads from persisted attempts and leases begin empty. Returning active
pages reacquire up to the cap. Verify assignment, forms, accepted terms, pending
question, request replay and export before reopening a wave. A provider call cut
off by restart is uncertain; absence of a saved commit is not permission to rerun it.

If the canonical agent is missing, export retained evidence and preserve
`canonical_agent_missing`; do not fabricate continuity. Replace explicitly when
appropriate and record assistance. Restore from a verified backup only with an
operator-controlled recovery plan. Session and cohort erasure are available on the operator page.
Direct participant questions to Alexandre de Spindler using the privacy notice.

## Human release and pilot checklist

On 1 December 2026 the study owner requested opening both PILOT and MAIN to participants.
In the fictional check-in, the participant arranges the adult helper, shares the
helper sheet and obtains agreement before the helper enters view.
See the [participant and helper information](review/v0.1/REVIEW.md).

Open the [operator page](https://coordination-04ee437b1a57.herokuapp.com/hri-study/operator.html)
and enter the operator credential. Choose PILOT or MAIN and expand **Create a cohort**.
Name the cohort and select its tasks. For participants without a helper, select
**Guessing game** and **Hand-sign questionnaire**. For a helper cohort, select only
**Fictional check-in**. Choose **Create cohort**, enter 1–50, choose **Create invitations**,
then copy the codes or choose **Download access codes** for a plain-text file with
one code per line. Share the study URL separately and give each participant one code to enter.

After copying any newly issued codes, use **Log out** in the operator navbar to return to
the credential field. Participants can use **Exit session** in their navbar at any stage.
The landing page accepts the same code to resume saved progress or a different code to
open its session. Unsent drafts stay with the original session in the same browser tab.

Select the same cohort to add another batch, see its sessions or export its JSON or CSV.
Each invitation goes to a randomly chosen least-assigned task in that cohort. Replacements
keep their assignment. Deleted sessions stop counting toward future allocations.
The dataset-wide selection also supports the original three-task invitation workflow.

**Delete session** permanently removes the selected participant's attempt and all linked
replacement attempts from the running study database. **Delete cohort** removes the
cohort, its batches and all member sessions. Both actions require confirmation.
Codes stop working and subsequent exports omit the erased records. **Revoke** remains
available when the record should be kept. Previously downloaded files and independent
backups have their own lifetimes.

- [x] Rehearse the deployed Whitetip host with 20 synthetic camera sessions;
  verify HTTPS, admission, exports and recovery into the production entry point.
- [x] Install the study's provider credential in the dedicated Heroku app.
- [ ] Verify the provider budget and model RPM/TPM, and smoke-test the three tasks
  on the hosted app with real text inference.
- [ ] Run an actual 4-6-person pilot across all three scenarios. Observe role
  comprehension, task wording, revision/probe timing, physical sign recognition, person detection and helper feasibility,
  questionnaire clarity, duration, accessibility, admission/reconnect and export.
- [ ] Review unsuccessful/uncertain cases and operator help, resolve pilot issues,
  version changed code/materials and repeat affected automated/live checks.
- [ ] Freeze analysis/inclusion/missingness and coding rules; train human coders.
- [ ] Set intake times for the main cohort using the provider capacity and pilot observations.

## Camera condition

New camera invitations use v6 materials. Their hand-sign task card explains the roles and the pause and sign swap at question two. Existing v3, v4 and v5 camera invitations keep their original wording.
`simulation` is for legacy synthetic regression only; it creates v2 attempts.
Use HTTPS for participant camera access (localhost is sufficient in local tests).
Camera permission and model availability are visible requirements. Permit the
Valerian detector asset hosts documented in CAMERA.md. Do not expose raw recordings.
The shared reference exceeded its database budget. The [dedicated Whitetip
rehearsal](RESULTS.md#hosted-whitetip-camera-rehearsal) covers 20 simultaneous
synthetic camera sessions. Physical-device verification with participants remains to be done.

### Workflow comparison cohorts

For a new comparison cohort, apply [the workflow schema](schema-workflow.sql) after the v8 schema during its release. Select **Workflow map comparison (v9 camera)**. The system assigns MAP and CONTROL in randomized pairs within each task in that cohort. Both arms receive the same frozen v9 instructions and questionnaire. Replacements retain their participant’s arm. The participant session, operator export manifest and creation record carry the assigned condition. For deterministic synthetic testing, issue two invitations for one task and select by the returned condition.

### Classroom rehearsal for the workflow comparison

**Pending, 2 December 2026.** Use a dedicated PILOT cohort on the tested v9 build. Keep its data separate from MAIN. Give the participant the ordinary invitation and directions. Use a classroom laptop at its normal zoom and lighting. For the fictional check-in, use a consenting adult helper who has read the helper information. Record the assigned task and condition, build, viewport and camera permission outcome.

1. From the invitation, observe the participant's first unaided action. Ask them to point to the study directions, the private prediction and the message sent to the robot. Record what they distinguish in their own words.
2. Let them form and accept the initial agreement. Observe how they find the current terms, recognize the opportunity to revise and phrase their request. In the map arm, record whether they discover the overview, what they inspect and whether they use **Discuss a change**. Give the same ordinary directions in both conditions.
3. In guessing, check whether the participant can pause, resume and revise the total while keeping the pending question. In signs, check recognition of both thumbs and an open palm, then the pause, resumption, swap and answer at question two. In check-in, privately verify that the question disappears when the helper enters, stays paused when the helper leaves, and resumes only on request. Record any disclosure or failed recognition and the scene in which it occurred.
4. Let the participant finish, including when the task stalls. Record elapsed time from consent, the first blocked step, each help intervention and whether the study questionnaire was completed. Use the operator's assistance categories for procedural, technical or content help. Mark completion for each task as unaided, assisted or blocked.
5. In the operator, select the cohort. Under **Export condition**, download both conditions together for the comparison, or select **Control** or **Workflow map** for the arm-specific JSON or CSV. Reconcile the recorded attempt, arm, finish reason, cue and questionnaire against the observation sheet.

Use one row per pilot attempt. Keep identifiable contact details outside the worksheet.

| Attempt / task / arm | First unaided action | Guide, terms and private field identified | Change attempted / same question continued | Camera or privacy observation | Help / blocked step | Elapsed / finish |
|---|---|---|---|---|---|---|
| | | | | | | |

Repeat a blocked or disclosive path after a fix, and record the build used for the repeat. Before opening the main cohort, review the observed assistance and duration, the task mix and expected enrollment, and decide whether the study supports an arm comparison or a descriptive pilot.
