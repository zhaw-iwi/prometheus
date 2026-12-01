# Coordination study handoff

**Checkpoint updated 1 December 2026.** The study owner requested opening both PILOT and MAIN on the dedicated Heroku app `coordination`. Participants in the fictional check-in arrange an adult helper and obtain their consent before the helper enters camera view. Alexandre de Spindler is the contact in the privacy notice.

## Prompt for a new Codex session

> Work on `experiment/hri-2027-coordination`. Follow the repository bootstrap, read the operator runbook and check the deployed invitation status before changing configuration. Use SYNTHETIC for software checks. The operator selects PILOT or MAIN when creating participant invitations.

## Start on another device

For a fresh checkout, run:

```sh
git clone --branch experiment/hri-2027-coordination https://github.com/zhaw-iwi/prometheus.git
cd prometheus
git status --short --branch
```

In an existing checkout, inspect the branch, worktrees and local edits first. Fetch `origin`, switch to the experiment branch and fast-forward it when safe. Follow the [repository bootstrap](messageinabottle.txt).

The [operator runbook](../.doc/papers/hri/RUNBOOK.md#human-release-and-pilot-checklist) covers creating and saving codes and operating the pilot. See the [participant and helper information](../.doc/papers/hri/review/v0.1/REVIEW.md) and the [hosted rehearsal evidence](../.doc/papers/hri/RESULTS.md#hosted-whitetip-camera-rehearsal). The hosted 20-session rehearsal used scripted inference. Actual participant-device performance and hosted real-provider capacity remain unverified.
