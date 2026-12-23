# V3 text qualification

## Spending boundary

The study owner approved up to USD 25 for the combined local and hosted
tests on 23 December 2026, including failures and retries. The
[dated plan](../../../tests/hri/paid-plan-hri-v3-20261223.json) records the
model, effort, rates and reservations. The technical window expires at
00:00 UTC on 26 December or earlier closure. Prior V2 allocations stay
closed. The ceiling is shared across every selection. A failed call or
interrupted test still consumes its reservation. The public plan alone
cannot authorise a run.

Use the private custodian copy of the plan and the corresponding original
ledger in `target/hri-2027`. The file stems are the allocation followed by
`-plan` or `-budget` and extension `.json`. Back up the ledger privately.
Never rebuild a missing ledger, reset usage or run from another workstation
against the same allocation. The lock, plan digest, expiration, model,
per-mode limits, reservation sum and reconciliation count must all agree.
After a run, compare usage, failures, missing spans, release and artifacts
with its ledger entry. Record the review and advance `reconciledThrough`
only after accounting for the full reservation. A missing usage record
prevents a cost claim. Do not refund unused amounts to the test pool.

## Local text API

Confirm the release model is available with the approved key before
incurring charges. Standard short input and output are priced at USD 0.10
and 0.50 per million tokens. [OpenAI pricing](https://developers.openai.com/api/docs/pricing)
Use the observed prompt and completion counts without assuming cache
discounts. Each local selection reserves USD 0.25, caps the provider at
64 calls and 300,000 cumulative tokens and caps a completion at 2,048.
The journey deadline is 600 seconds. No realtime sessions or speech.
Set `OPENAI_API_KEY` privately for the process. Use the loopback database
file from [LOCAL.md](LOCAL.md). Keep the paid capture logs restricted.

```powershell
$env:HRI_PAID_ALLOCATION = 'hri-v3-20261223'
$level = 'L1'
python tests/gptlive/run_acceptance.py --study --study-camera --study-level $level --paid-core coordination-text --java-tests none --database-properties $db
```

Run L1, L2 and L3 in sequence, reconciling each before the next.
The [driver](../../../tests/hri/provider_journey.mjs) fixes one initial
question and a clarification per condition, explicit acceptance and the
specified rehearsals. No unrecorded rescue turns. It uses generated hand
observations and real provider text calls. The operator worker runs final
cases plus the authorised L3 first version. Check `journey.json`,
`study-provider.json`, the provider records and screenshots against
[the expected evidence](PLAN.md#live-openai-happy-paths). Observe
capability explanations, timings, agreement, trial and revision identities,
actual delivery, contradictions, accidental starts, permission and private
data separation. Retain failed journeys. A semantic problem can exist even
when every execution check passes. The technical reviewer and the independent
research reviewer have separate responsibilities.
