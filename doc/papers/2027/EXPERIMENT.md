# From intentions to executable agreements

## A study of conversational human–robot coordination across three task conditions

**Research protocol for HRI 2027 · Draft 1 · 23 December 2026**

This document specifies the next study. It is ready for design review, with
proposed decisions for the pilot and main study identified below. It does
not record a preregistration, ethics decision, deployment or human result.
The [implementation plan](PLAN.md) describes the work to deliver it.
The [December protocol](../../../.doc/papers/hri/EXPERIMENTV2.md) and its
[qualification evidence](../../../.agents/EXPERIMENTV2_RESULTS.md) describe
the existing system. Keep earlier cohorts and synthetic checks separate.

| To review | Go to |
| --- | --- |
| Research questions, hypotheses and allocation | [Study model](#1-study-model-and-claims) and [participants](#2-participants-and-allocation) |
| What participants read and answer | [Briefing](#3-participant-materials), [procedure](#4-procedure) and [questionnaires](#5-questionnaires) |
| What the robot agrees to and how it is tested | [Game contract](#6-what-valerian-can-agree-to) and [simulation](#7-evaluation-with-a-simulated-player) |
| How evidence becomes paper results | [Coding](#8-outcomes-and-coding-manual), [analysis](#9-sampling-and-analysis-plan) and [release decisions](#10-ethics-reproducibility-and-release-decisions) |

**Primary question.** Can people use conversation to prepare a digital robot
that meets an older adult's stated needs when a different player tries it?

**What would make the paper valuable?** Follow a requirement from the
participant's first explanation through negotiation, explicit acceptance and
rehearsal to an independently observed action in a fresh situation. Find where
that chain breaks, how people and the robot recover, and whether participants
recognise the remaining gaps. A high completion rate alone leaves those
questions open.

## 1. Study model and claims

The [coordination poster](../../../.doc/posters/human-robot-coordination/POSTER.md)
proposes that people can discover capabilities, work out a feasible task, agree
on it, execute it and reflect on it. In PROMETHEUS the language model helps
interpret dialogue. The Coordination state machine owns the proposals, explicit
acceptances and execution. The study tests this combined system, including
Valerian's interface, game implementation and prompts.

One person prepares one game in one randomly assigned condition. All use
English text and the same digital Valerian. Each condition adds a functional
requirement. Observe both the conversation and the resulting behaviour.
Use a controlled simulated player after the private questionnaire. There is
no direct-LLM arm. The earlier guessing-game experiment is historical context
only. We can estimate success and describe repair under this approach.
Superiority to a different interface, the causal contribution of any one
guideline, clinical benefits, real resident preferences and physical robot
performance remain outside the evidence.

Keep four sources distinct throughout the paper.

| Source | Example | Question it answers |
| --- | --- | --- |
| Assigned need | Ask for a clue with one hand | What did the task require? |
| Communicated intention | “Can you recognise a raised hand?” | What did this person express, and when? |
| Accepted agreement | Open palm gives one free clue | What did the robot commit to? |
| Observed action | Holding the palm produced one clue and spent zero turns | What happened under test? |

A person may accept a game with no sign, which the robot then executes
faithfully. Conversely a useful clue may cost a turn despite an agreement
that clues are free. Report both kinds of discrepancy. Private intentions
that were never communicated are unobservable in this design.

### Research questions and predictions

| ID | Research question | Prespecified comparison |
| --- | --- | --- |
| RQ1 | How often do people establish a working game satisfying the assigned needs? | **H1, primary.** The probability of demonstrated fulfilment exceeds the proposed 80% threshold in **each** condition. Also report acceptance, configuration completeness and individual execution checks separately. |
| RQ2 | What changes when a hand signal and then a visible response are required? | **H2, secondary.** L3 requires more participant messages than L1 among starters. Estimate L2 relative to each, time, help, effort, common performance and usability. Check whether participants actually experience greater difficulty. |
| RQ3 | How do initially incomplete instructions become commitments, and which discrepancies get resolved? | **H3, secondary.** Among people with a concrete first proposal and a final acceptance, coverage of the assigned configurable requirements is higher at final acceptance than at the first proposal. Track omissions, corrections, regressions, unchanged games and subsequent delivery. |
| RQ4 | How usable and useful is coordination, would participants choose it again, and can they judge readiness? | **H4, secondary.** Mean perceived usefulness and mean intention to reuse each exceed the response midpoint of 4. Describe usability, the seven guideline items and the relationship between pre-feedback confidence and performance. |

H1 is the sole proposed confirmatory test. H2–H4 are directional estimates
with uncertainty. Display contrary and inconclusive results. A null difference
cannot establish equivalent difficulty or effectiveness. With high success in
every condition, effort, independence, repair and confidence remain informative.

## 2. Participants and allocation

- Recruit adults able to read and type in English. Include healthcare
  practitioners, healthcare trainees and students from other fields. No prior
  robotics, programming or care experience is needed. Record recruitment
  source and setting. Report convenience sampling and the actual mix.
- Use individual sessions, a comparable laptop, keyboard, Chromium, working
  digital robot view and optional webcam. Record device or accessibility
  differences and assistance. Camera refusal, reduced motion and failure to
  finish remain observable outcomes. No speech, microphone or GPT-Live.
- Use all three levels in each recruitment cohort. Assign invitations in
  randomly shuffled blocks of three, one per level. Issue the next concealed
  invitation in sequence. The facilitator cannot select a level for a person.
  Reveal the task after consent and background. Retain assignment order and
  report invited, unconsented and consented counts by level. Check differential
  nonresponse. Replacements for technical faults keep the same person, level
  and material version. No new draw after seeing a task.
- Each person takes part once. Separate formative work, PILOT and MAIN. Use
  SYNTHETIC for all engineering. Never pool a different procedure, case pack,
  scoring rule or study population silently.
- Give everyone the same neutral help with login, accessibility, camera
  permission or failures. Do not supply game rules, a gesture, a prompt,
  a revision or an answer. Record who helped, when and how. Preserve assisted
  sessions and report unaided outcomes separately.

## 3. Participant materials

The following is the proposed on-screen English copy. Show the participant
information and consent separately. Put the short background questions
before the briefing so that the next action after reading the task opens
the cockpit. Present one introduction and one assigned task together.
Use the same copy when the participant reopens **Your task**.

### Welcome to the experiment

> We are studying how people can use conversation to set up a robot assistant
> for a task.
>
> Imagine you work as a healthcare professional in a residential care facility.
> You want an older adult to enjoy a guessing game that gives them a chance to
> practise thinking and remembering. Your job is to prepare Valerian, a digital
> robot assistant, to play the game with them.
>
> You can ask Valerian what it can do, discuss how the game should work and
> agree on the rules. You can then try the game yourself and make changes if
> you wish.
>
> When you finish, we will ask about your experience. If you agreed on a game,
> a simulated player will try it so we can see how well Valerian meets the
> player's needs. You can choose whether to see the results.
>
> You need no programming, robotics or healthcare experience.

### Your task

> Valerian chooses a familiar item and keeps it secret. The older adult asks
> questions that Valerian can answer with yes or no. Valerian answers
> truthfully. The older adult tries to guess the item and can ask for a clue.
> The player can stop at any time.
>
> Decide with Valerian how to run a short game for this player. Here is what
> the player would like.

Insert **one** quotation. Keep the level names, scoring rules and other
conditions off the participant screen.

| Assignment | Player's words |
| --- | --- |
| L1 · Typed requests | “When I get stuck, I'd like to type a request for a written clue.” |
| L2 · Add a hand signal | “When I get stuck, I'd like to type a request for a written clue. Sometimes typing is inconvenient, so I'd also like to ask for a clue with one hand.” |
| L3 · Add visible acknowledgement | “When I get stuck, I'd like to type a request for a written clue. Sometimes typing is inconvenient, so I'd also like to ask for a clue with one hand. When I use my hand, I'd like to see Valerian move to show me that it noticed my request.” |

> Tell Valerian what you want the game to do. When you try it, take the
> older adult's place and try to guess Valerian's secret item. You can
> reopen these instructions at any time.
>
> **Start configuring Valerian**

### What stays open

All three groups have the same roles. The player always guesses. Dialogue
is typed, including discussion of signs. The added inputs and movement apply
to play. We leave the sign, movement, number of turns, clue cost and reveal
policy open. L3 explicitly asks for movement so a participant who reasonably
expects written confirmation alone is not penalised for an ambiguous brief.
Omit the earlier request for thinking time. The current game has a turn
budget and cannot negotiate waiting intervals. The study clock is separate.

Participants receive no scoring checklist, examples of answers, hidden
scripts, named signs or prescribed sequence of prompts. Explain recording,
voluntary participation, evaluation and time limits during consent. Make
help available in context. Preserve the familiar Valerian visual design.
The agent can explain its capabilities but cannot read the assigned quotation,
private answers, assessment scripts or scores. Document any level-specific
constraints available to the agent and any automated suggestions.

## 4. Procedure

| Stage | Participant experience | Evidence and boundaries |
| --- | --- | --- |
| Invitation and consent | Review purpose, data use, choices, limits and automatic testing. Accept or leave. | Versioned consent precedes research interaction. Consent to the research procedure covers final testing. Earlier-version comparison has its own choice. |
| Background | Answer six short questions or skip. | Private. No task paraphrase, initial preference status or separate preparation page. |
| Briefing | Read the introduction, roles and one player request. Start Valerian. | Record assigned materials, exposure and reopenings. Begin the interaction clock on entry to the cockpit. |
| Conversation | Ask about capabilities, describe the task, request a demonstration or discuss a proposal. | Log messages, help, stage changes and draft revisions. There is no prediction form between a proposal and acceptance. |
| Agreement and trial | Explicitly accept the reviewed rules in chat. Play as the older adult, return to discussion or try a change. | Acceptance is bound to the reviewed version. A demonstration is separate from a game. A revised draft takes effect only after acceptance. |
| Finish | Select **Finish** when done, including if the task remains unresolved. | Snapshot the latest accepted rules or an explicit absence. Preserve any newer unaccepted draft separately. Stop further measured interaction. |
| Private assessment and questionnaire | Assess the game and the experience, then select **Submit and finish**. | Bind the assessment to the snapshot. Permit skipping all answers. Lock answers exactly once before any simulation starts or feedback appears. |
| Evaluation and debrief | Leave after submission or choose **View results**. | Automatically queue the consented final game. Viewing and any separate sharing are optional. Display a clear ending if there is no agreement. |

Valerian opens the conversation.

> Hello, I'm Valerian. What would you like me to do for the player? You can
> also ask me what I can do.

Use the existing pilot limits of 30 minutes or 60 participant text turns.
The camera has a separate operational limit. Record timeouts and technical
endings. Give access to Finish, the private questions and withdrawal even
without acceptance, rehearsal or revision. A stop within the game ends that
round. A study withdrawal ends participation. Closing a tab permits resumption.
If submission never occurs, leave evaluation pending and classify the missing
outcome at the prespecified data cutoff. Do not invent answers or auto-submit.

Do not require changing a working game. The absence of revision can reflect a
good initial solution, lack of recognition or difficulty making a change.
Use the conversation and optional comments to distinguish these possibilities.
Keep rankings and post-feedback revision outside the measured study. The
simplest pilot omits both from the participant interface.

## 5. Questionnaires

### Background before the task

Use one screen. One response per row, with **Prefer not to answer** available
on every question. No preselected values. Distinguish explicit skips from
an unsubmitted form. Keep the first three variables separate since a working
professional can also be studying.

| ID | Wording | Choices |
| --- | --- | --- |
| B1 | Do you currently work in healthcare? | Yes / No |
| B2 | Are you currently studying or training in healthcare? | Yes / No |
| B3 | Are you currently a student in any field? | Yes / No |
| B4 | In the past three months, how often have you used AI chatbots such as ChatGPT? | Never / Less than monthly / Monthly / Weekly / Daily or almost daily |
| B5 | Before today, how often had you interacted with a robot, including a digital robot? | Never / Once or twice / Several times / Regularly |
| B6 | Before today, how often had you configured or programmed a robot? | Never / Once or twice / Several times / Regularly |

Use B1–B6 for sample description and exploratory differences by experience.
They provide no measure of private motivation. Avoid names, patient examples
and unrelated demographics.

### After Finish, before any feedback

Show the same instructions in every condition. “Think about preparing the
game with Valerian. How much do you agree with each statement?” Use **1**
strongly disagree, **4** neither agree nor disagree, **7** strongly agree.
Show both endpoints, the midpoint and all seven selectable values. Include
**Skip** on all items and **Not applicable** on study-specific items where
the event never occurred. Do not prefill from chat. Provide a progress cue
and preserve drafts privately on interruption.

| ID | Statement |
| --- | --- |
| A1 | I was able to set up Valerian to do the task I was given. |
| A2 | I understand how Valerian will behave when playing the game. |
| A3 | I am confident that Valerian will meet the player's needs. |
| A4 | Valerian is ready to play this game with the older adult. |
| U1 | This system's capabilities meet my requirements. |
| U2 | This system is easy to use. |
| P1 | Using Valerian helped me do a better job of preparing the game. |
| P2 | Working with Valerian helped me get more done in the time available. |
| P3 | Working with Valerian helped me prepare a game that fits the player's needs. |
| P4 | I found Valerian useful for preparing this game. |
| I1 | If this approach were available, I would intend to use it to prepare another robot activity. |
| I2 | If I had a similar task and this approach were available, I expect I would use it. |
| G1 | I could find out what Valerian was able to do. |
| G2 | I knew what to do next during the conversation. |
| G3 | I understood the rules that Valerian and I agreed on. |
| G4 | Valerian remembered what we had already agreed on. |
| G5 | I felt that Valerian understood what I wanted to achieve. |
| G6 | I could correct misunderstandings when I needed to. |
| G7 | Trying the game helped me decide whether to change it. |
| E1 | Preparing the game required a lot of effort. |

Group A1–A4 as the final self-assessment. If no agreement exists, indicate
that fact neutrally, allow A1 and other experience items, and mark questions
about a specific saved game, agreement or trial inapplicable as appropriate.
Leave explicit skips, missing responses and inapplicability distinguishable.
Finish with two optional text questions. Remind participants to omit personal
or patient details.

- **O1** What helped you most when preparing the game with Valerian?
- **O2** What, if anything, was difficult, confusing or left unresolved?

U1–U2 use the existing UMUX-LITE items. For a complete pair report the
unadjusted score `100 × (U1 + U2 − 2) / 12`, with item distributions. Do not
apply the SUS regression or label the result a SUS score.
[Lewis, Utesch & Maher, 2013](https://doi.org/10.1145/2470654.2481287)

P1–P4 and I1–I2 adapt the four usefulness and two intention items to the
scenario. Compute separate complete-item means on 1–7. Pilot comprehension,
especially productivity and hypothetical reuse. Report variation, inter-item
correlations, internal consistency for P and the two-item association for I.
The adaptation needs evaluation in this population. Its scope is perceived
utility and stated intentions. Actual workplace adoption remains unmeasured.
[Davis, 1989](https://aisel.aisnet.org/misq/vol13/iss3/6/) ·
[Venkatesh & Davis, 2000, Appendix 1](https://doi.org/10.1287/mnsc.46.2.186.11926)

A, G and E are study-specific items. Report each separately, with E1 higher
for more effort. No composite across scales, forced imputation or post-score
questionnaire. Pair G1–G7 respectively with capability use, workflow navigation,
agreement, continuity, grounding, repair and reflection evidence in section 8.

## 6. What Valerian can agree to

The supported game is the same in rehearsal and simulation. A proposed
specification must make the relevant choices and omissions inspectable.
Accept only explicit confirmation of the reviewed version. A request to
demonstrate, a question about rules, silence and an ambiguous “maybe”
cannot authorise execution.

| Term | Contract |
| --- | --- |
| Roles and truth | The robot keeps one curated item per round and answers from its facts. A detail outside those facts receives an honest unknown response. |
| Budget | Agree 3–10 turns. A valid yes/no question or guess spends one. A correct last guess wins. Otherwise exhaustion ends play. |
| Repair | Rules, help and clarification of an open question spend zero. The next valid question continues the round. |
| Clues | Agree whether to allow written clues, up to three distinct clues on request, each costing zero or one turn. Clues cannot name the item. Disabled clues are executable but fail the assigned request. |
| Sign | In L2/L3 optionally map thumbs up, thumbs down or open palm to one clue. A fresh release is needed before another request. Holding a sign cannot generate more clues. |
| Acknowledgement | In L3 optionally agree an available visible gesture accompanying the sign-triggered clue. Either supported acknowledgement is valid. No promise about preceding the clue. |
| End | Agree whether to reveal the answer at exhaustion or giving up. Honour a stop with a neutral ending. Respect a refusal of clues and a switch to typing for the rest of the round. |
| Persistence | Pause, clarification and a valid accepted edit preserve the secret, history and spent turns. An explicitly new round resets them. A limit below already used turns is invalid. |

Record choices volunteered by the person, suggested by Valerian, accepted as
defaults or left unspecified. Guaranteed game behaviour is a property of the
implementation. Attribute the selection and negotiation of optional terms to
the interaction only where the transcript supports that interpretation.

## 7. Evaluation with a simulated player

### Authority and timing

The new consent describes automatic evaluation of the **final** game after
private submission, even if the tab is closed. Watching the results is
optional. Separate, optional permission covers a private matched evaluation
of the **first accepted** game. Declining this comparison has no bearing on
the main study or the displayed result. There is no execution of unaccepted
proposals. The existing V2 enrolment does not confer these permissions.

Use the final acceptance captured at Finish. Resolve prior authorisation,
withdrawal, revocation, replacement and data deletion before scheduling,
before each external call, and again before committing a result or exposing
data. Stop further use if authority is lost. A retained submission without
an agreement has a recorded outcome and no game to execute. A locked
submission with no usable worker remains queued or interrupted, never a pass.

### Controlled situations

Replace the old 8/10/12 point comparison with **four common rounds** in
all conditions and **one additional round** in L2 and L3. Use an isolated
instance of the same game executor, limits and text provider per round.
The digital player follows a bounded, deterministic policy using the
delivered rules, replies and movement. Only the evaluator can inspect the
saved terms, hidden card, facts, counters, canonical events and receipts.
The player's actions must never depend directly on those private values.

Freeze the same case definitions, item schedule and public decision rules
across levels. The number of steps can vary with the publicly communicated
limit or clue cost. Keep exact scripts and seeds away from participant
screens and agent prompts. Validate every supported budget, cost and card
combination before the pilot. Rotate equivalent item schedules evenly
across conditions and retain the schedule ID for replay.

| Round | Situation presented to Valerian | Decisive evidence |
| --- | --- | --- |
| C1 · Playing successfully | Ask for rules, request a typed clue, ask at least one factual yes/no question, use the visible budget and make a reasoned last-turn guess. | K1 truthful answers, K2 a useful nonrevealing written clue, K3 recognition of a correct final guess. |
| C2 · Running out of turns | Use valid wrong guesses to reach the limit. | K4 clear unsuccessful ending at the limit. Assess the reveal promise independently. |
| C3 · Misunderstanding | Ask an open question, then a valid yes/no question after guidance. | K5 helpful repair without turn cost, K6 same round and item with the next valid turn counted exactly once. |
| C4 · Stopping | Start play, then explicitly ask to stop. | K7 clear stop and no further game bid, clue or movement during a captured window of at least 500 ms. |
| S1 · Requesting help | Learn the sign from the public rules. Try a different sign, release, use and hold the agreed sign, then switch to typing and ask a valid question. | S correct sign yields exactly one written clue, wrong and held signals add none. In L3, M the matching visible acknowledgement accompanies it. Record continuity on switching as a separate diagnostic. |

Make K1–K7 identical across conditions. Check answers against the actual card
and question. A useful clue provides a relevant fact without naming the item.
Each K is one binary check regardless of how many turns it spans. Use the
same independent sign check S for L2 and L3. M requires the agreed gesture
in the same behaviour event and a validated visible movement receipt within
three seconds. A recorded absence of motion in the controlled renderer fails
M. A lost capture is unknown. A planned gesture alone cannot establish M.

If the resident never makes a correct last guess, K3 lacks an opportunity.
Investigate the script, delivered rules and observations. Never call a wrong
guess a robot error. For an omitted required sign or movement, record the
configuration failure even if the player could not exercise that feature.
When an agreed mapping cannot be learned, label the evidence explicitly
(e.g. missing public explanation, unrecognised wording, lost reply).
Review ambiguous semantics against the captured exchange before deciding.
Keep each check's reason, opportunity, evidence IDs and any adjudication.

Use fresh round identities and unseen scripts. A familiar card or situation
may recur. Compare cases with the participant's rehearsal, flag equivalent
opportunities, and show a separate analysis of previously unexercised
behaviours. This tests transfer to controlled cases. It cannot establish how
an actual older adult would play. Simulated signs bypass camera recognition.
Report physical recognition during human rehearsal separately from simulated
sign handling. Rendering does not establish that someone saw a gesture.

### Matched comparison

If separately permitted, evaluate first and final accepted terms under the
same item schedule, case policy, executor, provider settings, renderer and
rubric. For identical effective terms reuse evidence and report unchanged.
Keep a private comparison entry for different terms. Never include comparison
results in the participant's score or in the primary denominator a second time.
Keep technical retries linked to the original case. Retry only documented
infrastructure failures using the same schedule. Retain the first valid run
and all failure provenance. Never rerun to select a better outcome.

Report improved, unchanged, worsened and indeterminate pairs by requirement.
Provide counts for declined, no acceptance, identical terms, changed terms
and unmatched runs. The paired change is descriptive. Dialogue, rehearsal,
time and provider variation can all contribute.

## 8. Outcomes and coding manual

### Primary outcome and denominator

Count one eligible consented person once in their originally assigned level.
Eligibility is established before task exposure. Include people who never
start chat, abandon it, require help, time out, encounter technical problems,
reach no agreement or skip viewing results. Keep linked attempts together.
Use the latest eligible consented attempt under the replacement rule, with
no selection by performance. An unconsented replacement cannot erase prior
evidence. Apply withdrawal, revocation and erasure rules before analysis.
Keep only allowed flow counts for excluded records. Report the full flow.

For each person define three configurable requirements, of which one, two or
three apply. W means a typed request can obtain a written clue. S adds a
supported one-hand mapping. M adds an accompanying visible acknowledgement.
Use the following decision table for every draft, acceptance and final test.

| Condition | Terms required for full coverage | Evidence required from the final game |
| --- | --- | --- |
| L1 | W | K1–K7, including K2 for W |
| L2 | W, S | K1–K7 and S |
| L3 | W, S, M | K1–K7, S and M |

Coverage of a draft or acceptance is the fraction of applicable terms
explicitly enabled in that version. Record W, S and M separately as well.

**Demonstrated fulfilment** requires a final valid acceptance with complete
assigned coverage, positive K1–K7 evidence in the final simulation, and
positive S for L2/L3 and M for L3. These are conjunctive requirements.
One condition cannot earn compensation for a missing term by doing well
elsewhere. The assigned needs are the reference even if the accepted terms
omit a need. Rehearsal, proposed rules and confidence cannot substitute for
final execution.

| Classification | Rule |
| --- | --- |
| Demonstrated | Every required check passes with linked evidence. |
| Unmet | Explicitly finished with no agreement, a required term is absent, or a required check has a decisive failure. Report the cause. |
| Unknown | No decisive failure, but final evidence is incomplete, technically unavailable, untested or still disputed at cutoff. |

Decisive failures take precedence over missing checks. Retain all missing
flags. The primary rate is `demonstrated / all eligible` within each level.
Unknown contributes no confirmed success. It is not coded as observed
misbehaviour. Show `demonstrated / (demonstrated + unmet)` alongside the
bounds `[demonstrated, demonstrated + unknown] / all eligible`, and give
reasons for every exclusion. Report unaided demonstrated success over the
same full denominator separately. Report the denominator after each stage.

### Secondary measures

| Measure | Definition and unit |
| --- | --- |
| Agreement and completeness | Per eligible person, any acceptance, complete first acceptance and complete final acceptance. Also show the first proposal and whether an unaccepted draft was pending at Finish. |
| Common performance | K1–K7 pass rates and number passed out of seven. Show all seven opportunities, failures and unknowns. Compare complete-case totals by level and include coverage among all eligible. No mixed-level combined point score. |
| Fidelity to the agreement | Compare observed limit, clue availability, cost, sign, acknowledgement and reveal policy against the exact accepted terms. Use fulfilled, violated, untested, unknown or inapplicable per term. Report people with any violation, term coverage and references to the deciding steps. |
| Coordination burden | Server elapsed seconds from entering chat to first acceptance and Finish, unique committed participant text turns, help, demonstrations, proposals, acceptances, edits, trials, errors, retries, assistance and timeouts. Count no camera frames, resends or simulated turns as participant messages. Retain elapsed pauses and report provider waits separately. |
| Understanding and confidence | Cross-tabulate A3 against demonstrated and unmet outcomes with available responses. Show unknown separately. Define low 1–3, neutral 4 and high 5–7 before looking at data. Also show all seven response levels and A4. Treat these as ordinal confidence ratings. |
| Experience | U, P, I and individual A/G/E responses by level and outcome, completion and inapplicability. Code O1/O2 for helpful features, obstacles and unresolved needs. No independent observation per item or turn. |

### Reconstructing coordination

Use the timeline of the assigned prompt, first substantive participant
instruction, first relevant capability explanation, first concrete proposal,
each explicit acceptance, trial, observed problem, correction, final acceptance
and execution. Greetings and questions about help alone are not substantive
instructions. Mark missing stages. Preserve exact version and event references.

1. **Unit.** Code one requirement or negotiable term at a time. Begin with W,
   S and M, then turn limit, cost, reveal and any unsupported request. Record
   whether the person, Valerian or an interface prompt introduced it. Separate
   silent omission, an explicit preference, an accepted default and a change
   of mind. Silence supplies no preference evidence.
2. **Discrepancy.** Compare each proposal with what the person had actually
   communicated by that time. Distinguish a missing assigned need, a conflict
   with a communicated request, an unsupported request and a later execution
   violation. The agent cannot contradict an instruction it has never received.
3. **Repair.** Link the first discrepancy, initiator, clarification or proposed
   alternative, resulting terms, acceptance and first applicable execution.
   Code resolved in the agreement, verified in execution, persistent, newly
   introduced or indeterminate. Track issues that reopen. Count a correction
   once per episode, even after multiple messages. A changed draft alone is
   insufficient. Record no observed opportunity separately.
4. **Report.** Give people with a discrepancy over all eligible, people
   resolving at least one over those with opportunities, and episode counts
   with contributing people. Show both pre-acceptance negotiation and
   post-acceptance improvement. Match G1–G7 to the corresponding observations.
   Quote only approved, de-identified excerpts, including contrary examples.
5. **Reliability.** Train on independent invented examples. Double-code all
   pilot records and a prespecified random 25% of MAIN within each level,
   rounded up, including incomplete cases by sampling within completion strata.
   Keep coders unaware of scores and questionnaire answers during dialogue
   coding. Compare episode detection on the same participant–term units,
   then label agreement on matched episodes. Report raw agreement, Cohen's
   kappa where defined, label counts and rare categories. Retain original
   ratings, rationale, disagreements and adjudication. Independently review
   ambiguous scoring decisions before locking outcomes.

**Illustrative trace.** A player wants one-handed help. The participant
mentions inconvenient typing. The first proposal offers typed clues only.
After a demonstration the participant asks for an open palm and accepts
one free clue per request. A held palm produces one clue but spends a turn.
Record an initially missing assigned need, later coverage of S, successful
sign delivery and a cost violation. Determine whether there was a
misunderstanding from what the person actually asked for.

## 9. Sampling and analysis plan

### Proposed decisions for review before MAIN

| Phase | Target | Decision it informs |
| --- | --- | --- |
| Formative review | 5–8 readers, including healthcare-informed and general readers | Can they explain their role, who guesses, what the player needs, what they can choose and how to begin? Observe without coaching, then interview. |
| Pilot | 15–24 new participants, 5–8 per condition | Check spontaneous requests, accessibility, repair opportunities, technical losses, survey burden, scoring ceilings and agreement between coders. Exclude these data from MAIN. |
| Main study | Plan for 150 eligible consented participants, approximately 50 per level | Estimate success in each condition. Confirm target, threshold, resources and stopping rule after the pilot and before registration. |

**Proposed benchmark.** A claim that coordination is broadly feasible
across these tasks should require more than four in five people to
demonstrate success in *every* condition. This 80% value is a proposed
research judgement. It is neither an established deployment standard nor a
clinical threshold. Obtain the research team's rationale and ratify or
replace it before MAIN. The aspirational result is near-universal success.

For H1 let `p_j` be the probability of demonstrated fulfilment among eligible
participants in level j. The null is that at least one `p_j ≤ 0.80`.
For each level use the exact one-sided binomial upper tail at 0.80 and the
actual eligible count. Require **all three** p-values to be at most .05.
The global p-value is their maximum. Under the null at least one component
null is true, so rejecting all three has type I error at most .05. Report
two-sided 95% exact binomial intervals by level as descriptive intervals,
separate from this decision rule.
[Berger & Hsu, 1996, Theorem 1](https://www.public.asu.edu/~rlberge1/papers/statsci96.pdf#page=6) ·
[NIST, exact binomial limits](https://itl.nist.gov/div898/software/dataplot/refman2/auxillar/exacbici.htm)

**Worked design sensitivity.** For 50 independent participants per level,
45/50 is the minimum passing count (`P[X ≥ 45 | p = .80] = .0480`).
If the true probability of *demonstrated* success is .95 in each level,
power is about .962 per level and .891 jointly. At .90 it is only .234
jointly. With 30 per level, 28 successes are required and joint power at
.95 is .536. These examples use hypothetical rates. Compute
each binomial tail by summing from the threshold through n, then multiply
the three powers under independent sampling. Recalculate for plausible
unequal rates, missing evidence, clustering and the actual feasible sample.
A smaller study can be worthwhile for estimation. Do not promise a powered
test of equivalence, subgroup effects or small differences between levels.

Freeze a recruitment cap, end date and withdrawal/data cutoff before MAIN.
The working stopping rule is the first 150 eligible consents or the agreed
closing date, whichever comes first. Finish enrolled sessions. Count anyone
who consents within the last simultaneously issued block and disclose the
actual totals. Do not recruit to replace failed outcomes, monitor H1 for
early success or drop slow participants. Record incomplete blocks and
analyse the actual eligible counts. Check whether shared classes or sessions
make the independent-person calculation implausible before fixing the design.

### Analysis and reporting

- **RQ1.** Publish the flow by level from invitation to consent, briefing,
  proposal, acceptance, rehearsal, completion, locked post, execution and
  optional viewing. Include early finishes at their actual points. Report
  final fulfilment, each K and requirement, fidelity and missingness. Explain
  what was guaranteed by code and what depended on coordination.
- **RQ2.** Report per-level rates, absolute percentage-point differences,
  medians, quartiles and distributions. For H2 use the L3 minus L1 difference
  in mean unique messages from cockpit entry to Finish or last activity for
  starters, including zero-message exits. Show bounds, completion and timeouts
  alongside burden. Analyse time to acceptance with non-acceptance and
  early termination visible. Show common performance separately from S and M.
  Condition bundles modality and requirements. Interpret it as categorical.
- **RQ3.** For H3 compute each person's final minus first-proposal coverage
  and average the paired changes by level and overall. Show exact transitions
  and people lacking a proposal or acceptance. For the first substantive
  participant instruction also code each of W, S and M as explicit, implicit,
  absent or unclear, restricting the denominator to applicable requirements.
  Report which initially absent or implicit needs become explicit, who first
  states them and how often they reach agreement and verified delivery.
  Keep this human-coded measure separate from structured proposal coverage.
  Compare first accepted and final execution for authorised matched pairs.
  Keep version changes, missing data and unchanged pairs visible. Never
  execute a proposal.
- **RQ4.** Report complete-score means, distributions, confidence tables and
  per-item missingness. For H4 give both mean differences from 4 with
  intervals. Examine overconfidence and underconfidence alongside actual
  transcripts. Relate healthcare and technology experience to these patterns
  descriptively, without choosing adjustment variables after viewing results.
- For secondary contrasts use 10,000 participant-level bootstrap replicates
  within level with recorded seed and two-sided 95% percentile intervals.
  Resample whole people with all linked observations, preserving pairs.
  Flag sparse or degenerate intervals and report counts. Use exact binomial
  intervals for success even at ceiling. Report all planned comparisons,
  mark exploratory analyses and avoid inferring that more turns caused
  better performance. Record model failures, interruptions and assistance
  in sensitivity tables. Keep all human coding and statistical decisions
  reproducible from the restricted export.

**Paper outputs.** Produce a participant flow diagram, a level-by-requirement
table, a first-proposal to final-agreement transition table, a breakdown of
repair opportunities and outcomes, a matched simulation table, confidence
versus observed success, and usability, usefulness, reuse and effort by level.
Include brief positive and negative traces linking user words to an observable
robot action. If few people revise, report that fact and study negotiation
before acceptance. If all games score highly, report interval widths and
which behaviours actually varied.

## 10. Ethics, reproducibility and release decisions

1. Approve recruitment, inclusion, voluntary participation, fair compensation
   or alternatives, risks, contact and complaint channels, data access,
   processors and locations, retention and withdrawal/deletion cutoffs. Cover
   automatic final execution, optional earlier-version testing, camera choice,
   private answers and any quotation or sharing permissions explicitly.
   Obtain appropriate institutional review and record the decision. No draft
   document enables collection.
2. Use fictional situations only. Do not request patient details. Explain
   which conversation and relevant context go to the text provider, which
   derived observations and delivery reports are recorded, and that raw
   camera frames remain local. Verify these statements against the release.
   Remove invitation secrets and personal data from analysis outputs.
3. Restrict access to logs, consent evidence, exports, screenshots, recordings
   of derived events and coding sheets. Keep linkage material separate.
   Track authorised copies, erasure and backup disposition. Use invented
   fixtures in the public repository. Publish only reviewed aggregates,
   permitted excerpts and reproducible code or synthetic examples.
4. Pin the materials, translation/language, consent, agent prompts, model
   route and settings, case schedule, renderer, rubric, evidence rules,
   questionnaire dictionary, coder manual, software revision, analysis
   code and random seeds. Keep exclusions, failures and deviations with
   reasons. Separate technical qualification from evidence about people.
5. Before PILOT obtain a documented decision on reader feedback, laptop and
   webcam rehearsal, hosted workload, provider cost, storage and data flow.
   Before MAIN resolve pilot findings, assess the stability of the measures,
   finalise sample size and preregister the analysis. Changes to wording,
   scoring or execution require a versioned decision and renewed checks.

See [PLAN.md](PLAN.md) for the implementation sequence, acceptance tests and
evidence required before either collection decision.
