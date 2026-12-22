# Experiment V2 operator runbook

**Use SYNTHETIC with invented information.** Heroku `coordination` v50
serves the [study](https://coordination-04ee437b1a57.herokuapp.com/hri-study/)
and [operator page](https://coordination-04ee437b1a57.herokuapp.com/hri-study/operator.html)
from `170621e0`. On 22 December 2026, the owner authorised replacing the
archived predecessor with a fresh V2 schema on v48. The [camera fix](CAMERA.md)
on v49 and Valerian layout on v50 preserved the V2 records.
See the [release checks](../../../.agents/EXPERIMENTV2_RESULTS.md)
and [hosted measurements](CAPACITY.md). Human collection stays disabled.
Hosted dialogue and arena inference can incur charges even with synthetic
invitations. Additional paid calls require a fresh allocation.

## Reproduce the candidate locally

Use JDK 21, Python with pymysql, the locked Node dependencies and Chromium.
Follow [acceptance](ACCEPTANCE.md) with an owned loopback MySQL administrator
file. The normal application datasource points off-machine. Do not run the
ordinary server or database tests against it.

The `--study-package` selection builds the `study-release` Maven profile
in an isolated output directory. It checks the packaged configuration,
boots a new database, runs a synthetic participant and arena worker, then
restarts against that schema in validation mode. Use the JAR and fingerprints
in the same run directory together. The local stub is outside the JAR.
Starting the JAR separately requires explicit configuration and could incur
provider charges. Do not distribute the run directory. It includes credentials
for the disposable session, screenshots and restricted evidence.

## Future releases and recovery

The 22 December reset was a one-time operation. Preserve V2 data on
subsequent releases. Check the target and schema before dispatching the
manual workflow. A branch push alone leaves the running release unchanged.

1. Confirm the release destination and ownership. Preserve the previous
   revision, database, restricted exports, keys and access controls under
   the approved data plan. Test the backup by restoring it in isolation.
2. Never point V2 at a populated predecessor. The historical guide, cohort and
   workflow SQL files apply only to retired versions. There is no V2 conversion.
   A new cohort on the old schema is insufficient.
3. For an approved destination, record the reviewed commit and JAR hash,
   public defaults hash, provider settings, database identity, rollout window
   and rollback owner. For a new installation, use an empty, dedicated
   MySQL schema. The runner
   uses Hibernate update only on its own disposable database. Review the
   generated DDL against a fresh database before provisioning a release.
   Start the operational account with schema validation and only required
   application privileges. Never use create-drop on a retained database.
4. Keep predecessor archives isolated. Roll back to a matched application
   and database snapshot. Stop the worker and admissions first and reconcile
   submissions made after the backup. Never roll an old binary over a V2 schema.

## Effective settings to verify

| Setting | Candidate |
| --- | --- |
| `spring.datasource.url`, `username`, `password` | Explicit dedicated schema and account. Inject secrets outside the build. |
| `spring.jpa.hibernate.ddl-auto` | `validate` after provisioning. Database backups are the recovery source. |
| `prometheus.study.dedicated-web` | `true`. Check root redirect, UI, shared renderer, health, generic route denial and operator authorization. |
| `prometheus.study.collection-enabled` | `false`. Leave information version and text unset during software checks. Verify PILOT and MAIN reject invitations. |
| `prometheus.runtime.tick.enabled`, `prometheus.live.enabled` | Both false. Run one application process. |
| `prometheus.study.max-turns`, `interaction-minutes` | 60 and 30. The camera has a separate 400-receipt limit. |
| `prometheus.study.max-active`, `presence-seconds` | Four active places, 120-second lease, pool maximum ten. Review [measured delays and limits](CAPACITY.md) before planning a wave. |
| `prometheus.study.source-revision`, `source-dirty` | Exact build commit and actual dirty state. A release must be reproducible from a clean revision. |
| `prometheus.admin.token` | Private operator secret, separate from invitation codes. Use HTTPS on any approved host. |
| `openai.openaivsazureopenai`, `url`, `key`, `model`, `reasoning-effort` | Local package tests use a loopback stub. Heroku pins `gpt-6-luna` and `none` with real provider credentials. See [text journeys and spending limits](PROVIDER_MATRIX.md). |

## Operator session

1. Open `/hri-study/operator.html` on the intended host. Authenticate in the
   page, choose SYNTHETIC and create a named cohort balancing L1, L2 and L3.
   Check the selected mode and cohort before every action. Store issued codes
   privately at creation. A repeated batch request cannot retrieve lost codes.
2. Use separate browser sessions for each invitation at `/hri-study/`.
   Confirm the assigned brief and information before consent. Check the recorded
   material, provider, admission and source metadata on an invented export.
   Use Record help for assistance. Keep notes free of identifying details.
3. After readiness freeze and post lock, submit an eligible accepted game.
   Entry is optional. Only a controlled renderer can process queued cases.
   Run `node tests/hri/arena-worker.mjs` with the intended
   `PROMETHEUS_BASE_URL` and private `PROMETHEUS_ADMIN_TOKEN` in its environment
   on an authorised test route. Verify 1366 × 768, graphics and normal motion.
   Never paste the credential into a participant page. A worker can trigger
   billable inference if a live provider is configured.
4. Use **Review arena** on the corresponding attempt. Inspect each criterion
   and its cited exchanges. Record a PASS or FAIL only for a reviewable
   ambiguity supported by captured evidence. Include the rationale. The service
   checks the basis hash and evidence IDs and retains the provisional result.
   Missing observations remain unresolved. Do not award points on intentions.
5. Export restricted JSON for a single mode and cohort. Verify participant
   counts, locks, evidence joins and software versions with the
   [analyzer](CODING_EXPERIMENTV2.md). Preserve the original and its hash.
   Keep CSV, exports, logs and screenshots in approved restricted storage.

## Interruptions and recovery

- **Lost participant response.** Reload the same tab. Check the saved
  result for the original request ID. Resend only the original submission
  when offered. If still uncertain, record the issue and allow a technical
  finish. A full admission pool can return 429. Keep the original assignment.
- **Restart.** Stop processing and preserve the database, logs and pending
  IDs. Restore the same build, settings and valid schema. Check health and
  resume using existing credentials. Presence renews from connected clients.
  Confirm the same freeze, post lock, entry, cases and scores. An analysis
  export alone cannot restore the application.
- **Pending case.** Resume work with the same case and step number. Restore
  the frozen routes before continuing. The 120-second inference deadline
  yields an uncertain step and interrupted case on recheck. Keep the original
  evidence. For an authorised technical rerun use the operator API
  `POST /admin/study/arena/cases/{caseId}/rerun` with a stable UUID in
  `requestId`. Only the latest interrupted run qualifies, up to two linked
  retries. Retain failures, seeds and reasons. Never retry to improve a score.
- **Lost render receipt.** Resume the same worker tab and flush its pending
  report. A lost capture stays lost. Do not replay a gesture to create evidence.
- **Lost invitation or withdrawal.** Use Replace attempt only for a justified
  replacement. It keeps identity and assignment. Revocation or withdrawal
  closes access while retaining records. Deletion is a separate irreversible
  action. Verify the authorised scope, replacements, arena records, external
  copies and backup policy first. Do not use cohort deletion for a single request.

## Human release and pilot checklist

Resolve hosting, privacy, provider qualification and workload risks first.
Review the [participant information draft](PARTICIPANT_V2.md) and published
privacy page with healthcare-informed and general readers. Confirm review
status, voluntariness, risks, consent, publication, data flow and storage,
retention, withdrawal and erasure arrangements. Record required changes
and approval. Only the approved version and exact information text may be
configured for a future pilot. The application has one shared human gate
for PILOT and MAIN. Enforce separation operationally and check issued modes.

Use the [one-person sheet](REHEARSAL.md) to assess laptop use. Verify
independent completion, burden, comprehension, recognition, missing data,
entry selection, score ceilings and coding agreement. Decide the sampling
and precision plan. Freeze the final materials and analysis separately
before MAIN. Neither a local package pass nor this checklist opens collection.
