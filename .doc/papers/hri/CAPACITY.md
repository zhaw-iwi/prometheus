# Experiment V2 local capacity checks

The intended local candidate is one Java process, ten Hikari connections,
scheduled ticks disabled, a 120-second presence lease and four active places.
Synthetic checks cannot determine a safe hosted intake. The former study's
hosting plan, server limits and wave approvals do not transfer.

## Workload and interpretation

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

## Results

See the [evidence record](../../../.agents/EXPERIMENTV2_RESULTS.md) for run
identifiers and fingerprints. The short run recorded 17,770 statements
from setup through results. All three entries recovered. Even two such
short waves would use 35,540 statements before export and backups, above
the old illustrative 28,800/hour allowance with 20% headroom.

### Four simultaneous sessions, 21 December 2026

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

**Hosting remains unqualified.** The test account had no hourly query cap.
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
