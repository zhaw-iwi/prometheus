# HRI 2027 engineering evidence

## M0 · Local baseline on 23 December 2026

**Scope.** V2 code at `5dc462af` on `experiment/hri-2027-coordination`.
The pre-existing untracked files were EXPERIMENT.md and PLAN.md. GitHub
origin matched the local commit. The most recent documented release is
Heroku `coordination` v50 from `170621e0`. No production queries, changes
or paid requests. Human invitations stay closed. See the
[change inventory and decisions](DECISIONS.md) and [milestones](PLAN.md).

**Environment.** Local JDK 21, Node 22, Python 3.12 and MySQL 8.4 on
loopback. The acceptance runner created independent random schemas.
Each run retained a version manifest and private test outputs under
`target/gptlive-acceptance-<id>/`. No credentials, images or raw records
belong in this report. Use the [PowerShell setup](PLAN.md#local-mysql-and-focused-tests).

| Check | Result |
| --- | --- |
| Runner and budget unittest discovery from PLAN | 25 + 4 passed |
| Node coding, intention and pacing tests | 23 passed |
| `node --test tests/hri/reference.test.mjs` | 2 passed, covering 12 synthetic cases plus three variants |
| Java study selection below | 60 passed, zero skipped, including private-form isolation, turn authority, post lock, case resume and withdrawal |
| Playwright study `017263f460` | 15 passed, no skips or retries. Includes the three V2 simulations, interrupted inputs, closure and operator checks. Both disposable schemas were removed by their runners. |
| Playwright camera `31a59bd0f4` | 10 passed, no skips or retries. Includes L1–L3 with fixture text, simulated video, clock differences and camera refusal. |

### Local screenshot locations

Paths are relative to the corresponding private run directory. The wildcard
selects the Playwright test's generated folder.

- `017263f460/browser-false/*/invitation-desktop.png`
- `017263f460/browser-false/*/intention-desktop.png`
- `017263f460/browser-false/*/cockpit-desktop.png`
- `31a59bd0f4/browser-false/*/L3-robot-desktop.png`
- `31a59bd0f4/browser-false/*/L2-details-desktop.png`

Desktop intention and cockpit screenshots were visually inspected.

The runner selections were

```powershell
python tests/gptlive/run_acceptance.py --database-properties $db --study --browser --java-tests "StudyMaterialsTest,StudySessionsIntegrationTest,StudyCohortsIntegrationTest,StudyV2ProcedureIntegrationTest,StudyTextBoundaryIntegrationTest,StudyCockpitBoundaryTest,ArenaResidentTest,ArenaScoringTest,StudyArenaIntegrationTest,StudyArenaRestartIntegrationTest"
python tests/gptlive/run_acceptance.py --database-properties $db --study --study-camera --browser --java-tests none
```

### Interpretation

The desktop intention screenshot reproduces the issue raised in review.
The scoring checklist takes up most of the first task panel. The
preference question follows a separate open response and sits below the
initial viewport. M1–M2 replace this procedure. Synthetic browser input
cannot establish human comprehension, independent discovery or physical
camera accuracy. Independent human interpretation of the invented
reference cases is still pending. This does not prevent engineering work.
