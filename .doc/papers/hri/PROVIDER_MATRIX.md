# Experiment V2 bounded text-provider matrix

## Current text route · 22 December 2026

The 22 December tests used `gpt-6-luna` with `none` effort. The owner approved
one $10 allocation covering local and hosted tests, failures and retries.
[Standard short-context rates](https://developers.openai.com/api/docs/pricing)
were $0.10 per million input tokens and $0.50 per million output tokens.
Estimates below ignore any caching discounts. The [Luna plan](../../../tests/hri/paid-plan-luna-20261222.json)
and its local reservation record are separate from M7. Test reservations
are conservative allowances. Only reported token usage contributes to the
cost estimate.

## Revised text journeys · R7

The revised driver runs in Chromium using the participant invitation,
generated camera and the ordinary digital renderer. Every journey begins
with an incomplete intention and an unstarted game. Participants save their
own prediction before accepting each reviewed proposal in chat.

| Level | Qualification target |
| --- | --- |
| L1 | Clarify preferences, request a free written clue, ask two questions and guess correctly on the third turn. |
| L2 | Ask about hands-free typing alternatives, demonstrate a sign, accept a thumbs-up mapping, hold it, switch to typing and exhaust three turns without revealing the answer. |
| L3 | Ask how to recognise a response, demonstrate a nod, agree the sign and movement, revise the limit to four after rehearsal, release, signal again and run all four cases after post lock. |

All three revised text journeys passed once with real OpenAI inference on
an isolated local server. The camera inputs were generated. No microphone,
speech or realtime session was used.

| Level | Local test | Calls | Input tokens | Output tokens | Estimated USD |
|---|---|---:|---:|---:|---:|
| L1 | `a8f47d804c` | 6 | 15,632 | 369 | 0.001748 |
| L2 | `d908298b25` | 6 | 16,175 | 396 | 0.001816 |
| L3 | `dd88a6819e` | 16 | 31,007 | 833 | 0.003517 |

In L1 the initial reply asked about clue availability and cost. The free
clue preserved all three turns. In L2 the demonstration used no clue or
turn, and the held sign produced one clue. The L3 opening stressed typed
help and left the nod implicit. The scripted participant asked for a nod
demonstration. Both subsequent agreements included the sign and nod. The
accepted change increased the limit from three to four in the same round.
This journey cannot establish that a participant would discover the nod
or initiate a revision independently.

The L3 worker reported two solved cases, one exhausted limit and one stop.
All four acknowledgement reports were RENDERED. The misunderstanding
branch continued after acknowledgement. The stop preserved the spent
turn count. All 12 criteria had supporting evidence and passed. Of 24
separate arena fidelity checks, 21 were fulfilled and three untested.
These technical outcomes do not measure a person's perception of the nod.

## Hosted usage and budget closure

| Selection | Logged calls | Input tokens | Output tokens |
| --- | ---: | ---: | ---: |
| v48 L3, including the camera failure | 11 | 13,109 | 481 |
| v48 short diagnostic | 41 | 42,207 | 1,457 |
| v48 wave, partial logs | 220 | 117,444 | 5,565 |
| v49 L3 | 11 | 13,099 | 416 |
| v49 wave | 231 | 121,508 | 5,808 |

No provider failures appeared in the 514 hosted inference records. The
v48 wave had 184 committed repair requests but log sampling missed usage
for 11 expected calls. The v49 wave had all 231 expected usage records.
Counts use deduplicated application logs. See [capacity](CAPACITY.md)
for the separate camera errors and browser results.

Across local and hosted runs the 542 captured calls used 370,181 input
and 15,325 output tokens. At the rates above the observed usage would
cost $0.044681. Applying 370 input and 22 output tokens per missing
repair call would bring the estimate to $0.045209. Exact billing remains
unverified. The $10 allocation closed with eight reservations totalling
$9.875, including the failed test. A fresh allocation with current pricing
and reconciled reservations is required for another round. Missing ledgers
never reopen the M7 or Luna allocation.

## M7 historical qualification

Owner allocation: **$100 total**, including failures. Versioned plan:
`tests/hri/paid-plan.json`; cumulative local ledger:
`target/experimentv2-paid-budget.json`. Ten attempts reserve $10 each (five L1,
two L2, three L3). Every attempt caps all cockpit and arena inference together
at 32 calls, 120,000 aggregate tokens, 2,048 output tokens per call and ten minutes.
Before each call, a conservative UTF-8 byte bound plus output allowance must fit
the token cap. No speech/realtime sessions or synthesis are permitted. Failures
retain their reservations; diagnosis and affected offline checks precede a retry.

Configured model: `gpt-5.2`, effort `none`, ordinary Chat Completions text routes.
On 9 December 2026, the [official model page](https://developers.openai.com/api/docs/models/gpt-5.2)
listed $1.75 input and $14 output per million tokens. Usage estimates conservatively
ignore cached-input discounts. Model alias behavior is not deterministic; retain
the actual route/model, token usage and response for each attempt.

| Case | Participant UI journey | Required observation |
| --- | --- | --- |
| L1 | Capabilities, complete proposal, private prediction/skip, explicit acceptance, two questions and final cup guess, readiness and locked post | Correct factual answers; SOLVED on turn three; one accepted configuration |
| L2 | Capabilities and generated-camera sign demo; proposal/acceptance; held thumbs-up; switch to typing; three wrong chair guesses; finish unchanged | Setup creates no game; held sign gives one clue; same round survives typed switch; EXHAUSTED; one acceptance |
| L3 | Capabilities, visible nod demo, sign/acknowledgement agreement, clue, revise limit, accept, another clue, readiness/post, arena submission | Two exact snapshots; revised freeze; real renderer acknowledgements; three completed encounters and separate rounds; no post-arena form |

The provider journey uses normal invitations and the production participant page,
shared coordination authority, durable recorder and arena executor. Only visual
recognition inputs are controlled fixtures; text generation/classification is real.
Game facts, clue wording, budgets and terminal outcomes remain deterministic by
design. The resident has only delivered text and observed renderer evidence.
The manifest names expected cases; missing cases cannot count as a pass.

Review the saved written dialogue for meaning, faithful numeric terms, truthful
movement wording and exact typed acceptance. For L3 review the clue, actual
misunderstanding branch, stop closing/window and each point's evidence separately.
A renderer receipt proves only technical digital movement under its documented
conditions, not human perception. Physical webcam/lighting, accessibility and
healthcare/general-reader comprehension require the separate laptop pilot.

M7 qualification: L1 `68657baecd`, L2 `1c2e46ad8d` and L3 `761f7faf9b`
passed, with separate Codex engineering semantic-review artifacts. All ten
reservations are consumed. One unused L2 slot was reassigned to the diagnosed L1
article-normalization retest before use; the total allocation did not increase.
Known recorded usage estimates total $0.383635; three provider failures lack
usage, so this is not a complete invoice total. No additional paid attempt is
authorized. See the M7 audit in [EXPERIMENTV2_RESULTS](../../../.agents/EXPERIMENTV2_RESULTS.md).
