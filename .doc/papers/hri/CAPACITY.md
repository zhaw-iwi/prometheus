# Experiment V2 capacity checks

## Hosted checks · 22 December 2026

Heroku `coordination` ran one Eco web process, one JawsDB attachment,
ten application pool places and four active study places. All sessions
were SYNTHETIC. The [hosted runner](ACCEPTANCE.md) used real
`gpt-6-luna` text inference, separate Chromium contexts on a single
laptop, generated camera streams with scripted neutral readings on L2
and L3, and one 1366 × 768 renderer. The hosted workload specified the
rules up front and skipped prediction. See the [separate local journeys](PROVIDER_MATRIX.md)
for incomplete requests, predictions, demonstrations and a revision.

Setup was sequential. Active clients sent the same open question together
every 36 seconds, then stopped cameras and finished concurrently. Each
submitted one frozen agreement for four cases. The results delay runs from
the entry click through the browser's results API check, including queue,
renderer and polling time. Each client checked three scorecards after reload.
The requested 1,800 seconds start after setup and include the results phase.
Conversation stops by minute 28 from the beginning of setup.

| Release and check | Clients | Setup / active / overall (s) | Results delay (s) | MySQL Questions | Outcome |
| --- | ---: | --- | --- | ---: | --- |
| v48 L3 | 1 | 14.9 / 1.8 / 57.6 | 37.0 | 5,593 | Failed. Four cases complete, two HTTP 400 camera errors. |
| v48 diagnostic, adjusted clocks | 3 | 39.6 / 60.0 / 213.3 | 99.0–106.8 | 20,937 | 12 cases, nine scorecards. |
| v48 wave, adjusted clocks | 4 | 52.3 / 1,627.7 / 1,856.9 | 94.2–130.5 | 70,824 | 16 cases, 12 scorecards. |
| v49 L3 | 1 | 11.4 / 2.4 / 55.2 | 37.6 | 5,689 | Four cases and two camera receipts. |
| v49 wave | 4 | 55.1 / 1,625.3 / 1,860.3 | 83.2–131.2 | 70,787 | 16 cases, 12 scorecards and 321 camera receipts. |

The first laptop clock was about four seconds ahead of the server. Despite
12/12 resident points, neither camera observation was saved. The v48
diagnostic and wave adjusted only the test browsers by about −4.15 seconds.
Local browser tests overlapped the latter part of that wave. Its timing
and incomplete application logs limit comparisons across releases. The
[v49 camera fix](CAMERA.md) used server time with no test clock adjustment.

### Four clients on v49

The four clients submitted within one second of one another. One renderer
finished all 16 cases. The queue was empty after processing. No browser
errors or failed inference calls were observed during this wave.

| Measurement | Result |
| --- | --- |
| Interactive use | 46 open questions per client after two setup turns. All 184 questions committed. Send to ready for the next message took median 5.083 s, p95 5.958 s and maximum 7.352 s. |
| Camera | 161 L2 and 160 L3 observations committed. Frame age at server receipt ranged from 0.060 to 0.911 s. |
| Application logs | 1,029 HTTP 200 and 252 HTTP 204 records. Across 231 inference calls, median 845 ms and p95 1,436 ms. |
| Time to resolved results | L1 91.126 s, L2 131.232 s, L3 123.297 s, second L1 83.212 s. The L3 browser still displayed provisional points in a screenshot taken just after the API resolved. |
| Simulation | 38/38 resident criteria passed. Of 96 separate agreement checks, 64 fulfilled, 20 inapplicable and 12 untested. Each entry had only one opportunity to test the answer reveal policy. |
| Database | 370 samples. Peaks of 11 connections and five running threads. No increase in the slow query counter. Hosted pool waits were unavailable. |

The MySQL sampler read global counters roughly every five seconds, including
setup, finish, results, exports by the browser runner and sampling overhead.
The instance reported `max_connections=61`. No per-hour query limit was
visible in the account definition. The 36,000/hour reference below belongs
to an earlier setup. Confirm plan limits independently before scheduling
repeated waves. Global connection samples include the sampler and cannot
establish application pool wait times or exclude transient contention.

This demonstrates one 30-minute run with four scripted clients on the
corrected release. Allow time for the renderer after simultaneous entries.
The run gives no evidence about larger groups, back-to-back scheduling,
varied natural dialogue, physical detectors or tolerance for the delay.
Keep human collection disabled pending [pilot review](RUNBOOK.md).

## Local checks · 21 December 2026

The intended local candidate is one Java process, ten Hikari connections,
scheduled ticks disabled, a 120-second presence lease and four active places.
Synthetic checks cannot determine a safe hosted intake. The former study's
hosting plan, server limits and wave approvals do not transfer.

### Workload and interpretation

Use [the runner](ACCEPTANCE.md) with isolated MySQL and no other database
workload. Run `node --test tests/hri/pacing.test.mjs` first. A 60-second
three-client diagnostic covers L1, L2 and L3. The 1,800-second local candidate
adds a second L1 session. These are simultaneous browser tabs sharing one
Chromium process. Each has its own synthetic invitation. L2 and L3 use generated
video and stable scripted observations. This does not measure detector CPU or
physical webcam accuracy. Inference is deterministic and unbilled.

Setup is sequential to assign the correct proposal to each level. During
the timed interval each tab submits an open question every 36 seconds.
These test repair without consuming game guesses. The participant turn count
still advances. The controller stops interaction by 28 minutes from the start
of setup, leaving margin under 60 typed turns and 30 minutes. It stops the
cameras and finishes forms concurrently. One 1366 × 768 worker runs four
cases per entry. Each client checks three completed scorecards. Remaining
time polls results. Report interactive and total elapsed seconds separately.

Keep the following private artifacts under the printed run directory.

| File | Interpretation |
| --- | --- |
| `capacity.json` | Requested duration, prompts, samples, per-session delay from submission until the results API confirms completion and MySQL Questions delta. Polling contributes to delay. |
| `local-quotas.json` | Local account and server maxima. The historical 36,000 queries/hour reference is illustrative. It is not a verified hosting quota. |
| `capacity-package.json` and `capacity-recovery.json` | Packaged build and completed attempts reopened with schema validation. The timed load itself uses a test-classpath server. |
| `capacity-failure.json` and logs | Retain failures with the original duration, counts and stage. Investigate before repeating. Never report a partial wave as completed. |

The diagnostic rejects sampled pool waiters, observed participant HTTP errors,
page failures, missing results and failed recovery. Point samples cannot rule
out transient contention. The global MySQL Questions counter includes setup,
camera reports, forms, arena work and metric queries. It excludes the later
restart and operational backups. Neither a one-minute rate projection nor a
quiet local server establishes sustainable production concurrency.

### Results

See the [evidence record](../../../.agents/EXPERIMENTV2_RESULTS.md) for run
identifiers and fingerprints. The short run recorded 17,770 statements
from setup through results. All three entries recovered. Even two such
short waves would use 35,540 statements before export and backups, above
the old illustrative 28,800/hour allowance with 20% headroom.

### Four simultaneous sessions

The first sustained attempt stopped when a camera save overlapped a typed
send. The participant page now leaves the keyboard available and serializes
a submitted message after the observation. A held-save regression failed
before the fix and passed afterward. The complete rerun used a fresh schema.

| Measurement | Observed |
| --- | --- |
| Timing | 34.49 s setup and 1,800.084 s timed. Active conversation 1,645.516 s, then finish, arena work and results checks. |
| Input | 46 repair prompts per tab after two setup messages each. Two generated cameras. 231 deterministic inference calls across all phases. |
| Time from entry submission to resolved results | L1 39.434 s, L2 61.592 s, L3 64.308 s, second L1 32.028 s. |
| Browser and restart | No reported participant-page errors. Four completed entries reopened on the packaged server. |
| Server | 1,281 logged HTTP responses, all 200 or 204. Two servlet error entries for a disconnected server-sent events heartbeat. No observed missing result. |
| Pool and requests | Zero waiters across 57 samples. Logged synchronous HTTP durations had median 36.46 ms, p95 80.35 ms and maximum 1,025.22 ms. Queue time was not measured. |
| MySQL Questions | Setup 3,631. Interaction 42,637. Finish and arena through results 19,399. Later checks 135. Total 65,802 over 1,834.578 s including setup. |

**Local limits.** The test account had no hourly query cap.
One measured wave already exceeded the historical 36,000 queries per hour
reference. Do not use four sessions on a plan with that ceiling. Investigate
interaction reads and arena polling first. The trace does not attribute
the query count to specific statements. Check disconnect handling on the
intended host. No data loss was observed in the completed-entry checks.

Before setting intake, obtain the intended host's actual limits, reserve
headroom for operations, check provider concurrency and latency, verify
browser hardware and rerun the chosen wave on an approved isolated target.
If demand exceeds the available allowance, reduce admission or optimise the
expensive paths and repeat measurement. Keep human collection disabled.
