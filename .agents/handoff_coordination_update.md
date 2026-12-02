# Implement the coordination study redesign

## Prompt for a new Codex session

> In the PROMETHEUS checkout, read `.agents/handoff_coordination_update.md` and implement `.agents/PLAN_COORDINATION_UPDATE.md` through milestones M1–M6. Start from `experiment/hri-2027-coordination`, follow the repository bootstrap, and begin with M1. Work through each milestone’s implementation and acceptance tests. Report what passed, what evidence you inspected, and any checks that still require a person or a physical camera. This is local development for a new cohort. Leave the live study and existing participant records alone.

## Start here

1. Check the branch and working tree. Follow the [repository bootstrap](messageinabottle.txt) and read the [redesign plan](PLAN_COORDINATION_UPDATE.md). The plan contains the agreed scope, task ordering, pass criteria and PowerShell commands. At handoff, the plan is ready for implementation.
2. Begin with how an invitation acquires its materials version and how a returning participant reloads the frozen snapshot. Trace one local attempt through [StudySessions](../src/main/java/ch/zhaw/prometheus/application/study/StudySessions.java) and [StudyProtocol](../src/main/java/ch/zhaw/prometheus/application/study/StudyProtocol.java). Use local fixtures to prove both the new and earlier versions before changing the interaction screen.
3. Apply the design to the guessing game, hand signs and fictional routine check-in. The **Study guide** gives the assigned change and accepts private predictions. The **Robot assistant** describes its saved state and carries out the participant’s requests. The guide is prominent and non-blocking. A student can miss the change and still finish. Preserve the different timing of resumption in the two camera tasks.

## Verification and release

- Use the plan’s disposable loopback MySQL tests and camera-enabled Playwright suite. Inspect the laptop and narrow-screen snapshots. The existing browser fixtures name v7 and the existing paid camera journeys name v4. Assert that each new journey receives the intended materials before counting it as redesign evidence.
- After the deterministic checks pass, exercise each task with the real OpenAI text API against the local application using synthetic participants. Compare the dialogue with the saved agreements, pending question and exported outcome. Record commands, build and materials versions, outcomes and artifact locations. Keep credentials and participant material out of Git.
- Production deployment and live cohort creation are separate release decisions. The classroom wave on **2 December 2026** set an earliest permissible deployment time of **17:10 Europe/Zurich**. Reaching that time does not schedule a release. An ordinary push to the experiment branch triggers the [Heroku deployment workflow](../.github/workflows/coordination.yml). Keep implementation and verification local until publication is requested.
