# HRI 2027 local release rehearsal

Use a Windows workstation with JDK 21, Maven wrapper, Node 22, the locked
npm dependencies and Playwright Chromium, Python with pymysql, and a disposable
loopback MySQL 8.4 instance. [PLAN.md](PLAN.md#4-verification-recipes) gives the
local tool paths. Keep the machine awake and avoid other browser or database
loads for capacity measurements. Check for sufficient disk and free memory.

## Isolation

Choose a private administration properties file with `spring.datasource.url`,
`spring.datasource.username` and `spring.datasource.password` for the owned
loopback server. Check that no `GPTLIVE_MYSQL_ADMIN_*` override selects a
different instance. Use `$db` for that file. Never commit the file. Each
selection creates its own randomly named schema, limited account, token
and build directory. Startup, database health and cleanup must succeed.
Check the final cleanup line. After an interruption inspect the recorded
schema and process IDs before any manual cleanup.

The runner disables human collection, scheduled ticks, live sessions and
speech for study runs. It discards ambient provider and Spring overrides.
The packaged browser uses a local text stub. No API key or hosting is needed.

```powershell
python -m unittest discover -s tests/gptlive -p test_acceptance_runner.py
python -m unittest discover -s tests/gptlive -p test_paid_budget.py
python tests/gptlive/run_acceptance.py --study-acceptance --database-properties $db
```

Integrated acceptance runs the HRI Node tests, the study Java suites, the
text browser suite, synthetic database replay, the separate generated-camera
browser suite and the package selection. See `cockpit.log`, `camera.log` and
`release-check.log` for the child run IDs. The protocol also lists the
individual selections for diagnosis. Ordinary GPT-Live scenarios are outside
this selection. The three fixture journeys use the invitation UI, typed
negotiation and the controlled worker. L1 reuses its first terms, L2 declines
comparison and L3 authorises a changed first game. Check the substantive
results in each restricted journey file, including history before the lock.

## Packaged recovery

Run `--study-package` alone to exercise the production HTTP adapter with
the local provider stub. Inspect the package manifest for a fresh
`study-release` JAR and approved defaults. Check the dedicated web surface,
health, operator restrictions, closed human modes and private form boundary.

1. Create a synthetic replacement family. Submit the selected game. Commit
   one step, then stop the application while delivery is outstanding.
2. Restart the same JAR with Hibernate validation on the same owned schema.
   Resume the committed step, render the four L1 rounds and inspect the
   participant result and operator review screen.
3. Restart with validation again. Verify the same result, no pending work
   and no further inference. Analyse the two-attempt family once. Reject
   deletion by the invitation holder. Delete the family using the operator
   credential and check the session export is empty.

Use one application process. The in-process ownership registry serializes
new state-machine writes through transaction completion. It does not
coordinate multiple dynos. The worker polls the first 20 outstanding cases,
prioritising measured entries. Use one operator-controlled browser with a
visible 1366 × 768 viewport, local fonts and motion enabled. The test driver
limits the worker to its own synthetic cases. On a separately approved
isolated service, `node tests/hri/arena-worker.mjs` uses privately supplied
`PROMETHEUS_BASE_URL` and `PROMETHEUS_ADMIN_TOKEN` and processes the service's
queue. Do not start a second worker alongside a test driver.

## Load and optional model checks

```powershell
python tests/gptlive/run_acceptance.py --study-camera --study-capacity 60 --study-wave 3 --database-properties $db
python tests/gptlive/run_acceptance.py --study-camera --study-capacity 1800 --study-wave 4 --database-properties $db
```

Verify one measured and one changed private game per participant. Three
people generate 14 + 14 rounds, four generate 18 + 18. Check the setup,
36-second prompt cadence, camera acknowledgements, simultaneous post locks,
final delays, comparison drain, admission probe and restart. The interaction
stops before the first participant's deadline. The rest of the observation
window includes result checks. Reconcile query deltas with elapsed time.
A sampled pool wait count can miss a transient wait. The worker's page size
caps observed outstanding work. Read `capacity.json` with `local-quotas.json`
and `capacity-recovery.json`. Apply [the service targets](PLAN.md#capacity-and-operational-acceptance).
Local synthetic throughput cannot establish hosted headroom.

The optional `--study --study-camera --study-models --browser --java-tests none`
selection downloads detector assets and processes generated frames. Review
network destinations and permission behaviour. Physical camera framing,
lighting, held and released signs, keyboard fallback and a real operator
workstation require a separate device rehearsal.

## Evidence and release decision

Keep `target/gptlive-acceptance-*`, `target/hri-2027` and their contents
restricted. Inspect actual Java suite names and counts, Playwright expected,
skipped, failed and flaky counts, source hashes at start and end, disabled
provider limits, errors and cleanup. Compare desktop and narrow screenshots
to reviewed baselines and inspect changed content manually. Never approve
new baselines by regenerating them blindly. Record deviations and failed
attempts with [results](RESULTS.md). The [analysis guide](ANALYSIS.md)
covers restricted replay and coding. Human collection, live billing and
hosted deployment have separate decisions.
