# Coordination study handoff

**Checkpoint updated 1 December 2026.** Work on `experiment/hri-2027-coordination` in `zhaw-iwi/prometheus`. The next milestone is institutional review of the student and helper materials. Human collection is closed. On 1 December the hosted operator API reported **0 PILOT and 0 MAIN invitations**.

## Prompt to paste into a new Codex session

> Continue the HRI coordination experiment on `experiment/hri-2027-coordination`. Read `.agents/HANDOFF_COORDINATION_2026-01-12.md` and follow its bootstrap instructions. Help me finish step 2, institutional review and approval of the English participant and helper materials. Start by finding the current materials and identifying the decisions only I or the institution can supply. Draft the review packet from the implemented study while those decisions are pending. Walk me through consent, withdrawal, retention and an equivalent alternative for students who decline. Keep human collection closed. Record the actual decision and approved versions when I supply them. Check with me before sending anything to a reviewer or making a pilot invitation.

## Start on another device

For a fresh checkout, run:

```sh
git clone --branch experiment/hri-2027-coordination https://github.com/zhaw-iwi/prometheus.git
cd prometheus
git status --short --branch
```

In an existing checkout, inspect the branch, worktrees and local edits first. Fetch `origin`, switch to the experiment branch and fast-forward it when safe. Follow the [repository bootstrap](messageinabottle.txt). For this milestone, the [human release checklist](../.doc/papers/hri/RUNBOOK.md#human-release-and-pilot-checklist), [research brief](../.doc/papers/hri/PAPER_BRIEF.md), [v4 task cards and questionnaires](../src/main/resources/hri-study/materials-v4.json), [camera protocol](../.doc/papers/hri/CAMERA.md) and [public privacy notice](../src/main/resources/public/hri-study/privacy.html) are the starting sources. A clone contains everything needed to draft the materials.

## Work through the review with the study owner

1. **Confirm the review route.** Ask for the responsible investigator and participant contact, the reviewing office, its current template, and any existing submission or written determination. If the route is unclear, help the owner prepare a short classification enquiry describing student recruitment, the instructor’s role, camera-derived observations and the fictional check-in. Leave the status pending until the institution gives its decision. [ZHAW guidance on ethics, values and data protection](https://www.zhaw.ch/en/research/ethics-values-and-data-protection)
2. **Draft two documents the people involved can read before deciding.** The student sheet and consent wording should cover purpose, duration, random assignment to one of three tasks, typed dialogue, camera use, questionnaires and the option to stop. The separate helper sheet should explain the brief enter/leave action in the fictional check-in, what the camera can infer and who can see the records. Agree how the adult helper receives the sheet and gives or declines consent **before entering view**. Cover what the student can do if a helper declines or is unavailable. [Scenario descriptions](../.doc/papers/hri/SCENARIOS.md) · [Assessment instruments](../.doc/papers/hri/INSTRUMENTS.md)
3. **Settle withdrawal and retention in operational terms.** The app’s **Withdraw** action stops participation and retains the saved record. Ask who handles a later deletion request, how to locate the pseudonymous record, which deadlines apply and what happens to exports and backups. Agree who may access each dataset, its retention period and who carries out deletion. Explain that camera images stay in the browser, the microphone is unused, derived observations are stored and relevant chat and task context can go to OpenAI. Private preparation, predictions and questionnaire answers are excluded from model prompts. Verify any additional provider or backup retention claims before including them.
4. **Make declining a workable choice.** Ask the course owner to name the alternative activity, how students choose it privately, who sees the choice and how time, credit and assessment stay equivalent, and how the course will ensure that declining or withdrawing carries no grade or credit penalty. Cover students who withdraw, lack a usable camera or cannot arrange a helper. Include the agreed instructions in the recruitment and participant text.
5. **Return a reviewable packet.** Put versioned, blank drafts with the study documents under `.doc/papers/hri/`. Include the participant sheet and consent wording, helper sheet and consent procedure, alternative-activity wording and a short operator procedure for withdrawal and retention. Keep a decision list with an owner for each open item. The owner can then submit through the agreed channel. Keep signed forms, identities and confidential correspondence in approved institutional storage.

**Completion evidence:** record the reviewer or office, dated decision/reference, conditions, versions covered and whether the decision covers PILOT, MAIN or both. Reconcile the approved wording with the public notice and invitation information. If a decision is outstanding, hand back the drafts and name the remaining decision. Pilot activation is a subsequent owner decision.

## Technical state to carry forward

- Pushes to the experiment branch auto-deploy to the Heroku app `coordination`. The SIRA Lab header and study-specific privacy notice are in `d51e6986`. All 16 study browser checks passed. All four camera checks passed on a fresh run after an initial gesture-timing failure. [Study entry](https://coordination-04ee437b1a57.herokuapp.com/) · [Privacy notice](https://coordination-04ee437b1a57.herokuapp.com/hri-study/privacy.html)
- The Whitetip rehearsal completed 20 synthetic sessions with scripted inference. Recovery and assessment export passed. The dedicated app has an `OPENAI_KEY` configured and uses `gpt-6-luna` with effort `none`. Hosted real-provider happy paths and project limits remain separate technical work. The review packet can be prepared without paid calls. [Hosted rehearsal evidence](../.doc/papers/hri/RESULTS.md#hosted-whitetip-camera-rehearsal)
- During review, preserve `PROMETHEUS_STUDY_COLLECTION_ENABLED=false`, the three `ready:false` v4 scenario flags and the empty `StudyMaterials.QUALIFIED` set. After clearance and separate pilot authorization, the runbook calls for a 4–6-person pilot across all three tasks before main-study recruitment.
