> **Camera follow-up:** the four-session/two-waves result below qualifies the v2
> simulated-observation workload only. It does not qualify v3 continuous browser
> detection or its observation traffic. Keep human collection closed until the
> camera workload and participant hardware have been assessed.

# OS-12 capacity protocol

Predeclared on 2026-11-15, before the first study capacity probe. Results belong
in RESULTS.md. A compressed probe can diagnose errors; it cannot qualify capacity.

## Candidate and acceptance criteria

- One Java process, scheduled ticks disabled, Hikari maximum 10 connections,
  candidate admission maximum 8, 120-second presence leases renewed every 30
  seconds by visible participant pages. No queued admission. A ninth active
  participant receives HTTP 429 without losing the assignment or private draft.
- At least 1,800 seconds of measured workload: eight complete A/B/C procedures,
  staggered across 24 minutes of interaction, then assessments and export. Each
  has two agreements, the prescribed interruption/revision, private predictions,
  canonical recorder/display receipts, full-history reads, SSE and reconnection.
  Setup and final export are measured separately. Synthetic inference waits one
  second; actual provider results and latency are reported separately in OS-11.
- Zero unexpected 5xx, request timeouts, cross-session leakage, duplicated
  committed effects, missing required snapshots, or exhausted pools. At an idle
  checkpoint all SSE connections remain open while JDBC active/waiting are zero.
- HTTP p95 at most 2 seconds for reads/forms/presence and 5 seconds for turns;
  maximum 30 seconds. Report distributions separately for setup/export. Report
  queue time when instrumented, otherwise explicitly mark it unmeasured rather
  than using total latency as a queue measurement. Sample pool and JVM resources.
- Database reference allowance: 36,000 queries/hour from README's hosting
  capacity documentation. Required headroom: 20%, hence 28,800/hour. Conservatively
  project two complete 30-minute waves per hour, including both setup and export.
  Also report active-interval rate. Reduce admission or optimize/retest if this
  bound fails. Do not change thresholds after observing a failure.
- MySQL GLOBAL Questions includes transaction and other local client traffic;
  run without another test workload and report this conservative limitation.
  Record local account query/connection limits and server connection maximum.
  An unlimited local account is not evidence of the remote hosting allowance.
- Eight-session qualification applies to this scripted workload and one process.
  Human pacing, longer histories and remote hosting remain pilot/deployment checks.
  Estimate provider demand from OS-11 calls/tokens; actual organization/model
  quotas must be checked by the operator before opening a human wave.

## Admission and interaction bounds

Default interaction bounds are 50 new ingress requests and 45 minutes after agent
provisioning, including simulated scene/sign requests. Durable receipt retries
remain readable and do not consume another turn. Reaching a bound blocks new
work with an explanatory 429; Finish interaction and withdrawal remain available,
and assessments preserve a timeout or other selected ending without claiming task
success. The operator can replace a failed attempt with a linked fresh attempt.

`max-active=0` disables admission only for synthetic regression fixtures with
many deliberately unfinished attempts. It prevents human provisioning and is
never a capacity qualification configuration. Production leases are in-memory:
restart clears them and returning pages must reacquire; saved study state is
durable. Hidden/offline pages lose their lease after 120 seconds. No distributed
admission or multi-process deployment is supported.

## External gates

Remote deployment and provider quotas, ethics/institutional arrangements,
participant information/retention policy, actual 4-6-person pilot, support rota,
and frozen main-study protocol remain PENDING. Automated capacity and provider
acceptance do not satisfy these gates.

## Reduced candidate after the initial measurements

The first complete eight-session probe projected 56,188 queries/hour. Direct
shared-storage reads reduced the next probe to 43,518/hour, still above 28,800
before full-length presence renewals. The next candidate is four sessions with
all three scenarios, using `--study-capacity 1800 --study-wave 4`. All original
numeric criteria, durations, complete histories and 20% headroom remain unchanged.
The production default is reduced to four; qualification is recorded in RESULTS.md.

Accepted run `b63e461b75` sustained four sessions for 1,800.263 seconds, with
24,024 projected queries/hour (33.27% headroom), all latency/error criteria met,
and production-JAR recovery/export passed. This qualifies the local scripted
operating envelope only: one process, four concurrent sessions, at most two such
waves/hour. The operator controls intake; admission alone does not cap starts/hour.
External readiness gates above remain pending. See RESULTS.md for retained failures,
resource measurements, exact commands and limitations.

## Camera pilot candidate, 30 November 2026

Measure four local participants (A, B, C, A), the blocked fifth invitation, two
complete waves per hour, one-second synthetic inference, and the existing OS-12
latency, recovery and quota criteria. Use current camera materials and camera
HTTP routes. Each active client submits a derived observation every ten seconds,
plus B's changing counts and C's scoped signs, through the assessment handoff.
Record per-participant frame counts and maximum capture gaps. A gap of 15 seconds
expires the evidence. Require at least one observation per 12 seconds on average.
This measures server workload. Device CPU and recognition require physical rehearsal.

Run a 90-second diagnostic first. Only a run of at least 1,800 seconds can pass.
A sustained wave may fail early if the observed MySQL counter already exceeds
14,400 queries, since two such waves exceed the 28,800/hour limit even if the
remainder did no work. Preserve that counter and elapsed time as a lower bound.

If four fails, test the minimum admission of one, starting with the contextual
scenario and the identical cadence and thresholds. Use `--study-wave 1
--study-scenario context` with the sustained camera command. A failure at one
rules out general single-session qualification for this protocol. A pass for
one task still requires separate guessing and sign runs before using that cap
for randomly assigned participants. Each run includes the blocked extra session,
exports and production restart. Keep participant-device performance separate.

Both camera candidates failed the database allowance. See [the measured pilot
workloads](RESULTS.md#sustained-server-workload) for counts and timing. No
camera wave is qualified for the 36,000-query/hour reference deployment.

## Dedicated coordination app

The hosted Whitetip rehearsal uses the same 30-minute camera procedure with
20 concurrent synthetic participants distributed across A/B/C and one additional
invitation that must be denied while the wave is full. The client runs outside
Heroku over the public HTTPS router. Camera observations are generated, and
scripted model calls take one second. The JVM and database run on Heroku and
JawsDB respectively. This measures the application and hosting path through
assessment, export and restart. Participant devices and provider quotas require
separate evidence.

Use the existing HTTP latency, camera freshness, pool, isolation, completeness
and recovery criteria. Record the MySQL Questions counter. The shared-plan
hourly ceiling applies only to the shared reference, since Whitetip has no
hourly query cap. Inspect sampled pool occupancy and server connection limits.
See [the operator runbook](RUNBOOK.md#dedicated-heroku-deployment) for the
deployment, rehearsal entry point and private recovery outputs.
