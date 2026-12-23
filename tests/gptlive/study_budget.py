"""Gate V3 text calls on a separately approved, dated allocation and reconciled ledger."""
from datetime import date, datetime, timezone
import hashlib
import json
import math
from pathlib import Path
import re


def digest(plan):
    return hashlib.sha256(json.dumps(plan, sort_keys=True, separators=(',', ':')).encode()).hexdigest()


def validate_v3(plan, history):
    def check(condition):
        if not condition:
            raise ValueError('Missing, expired, closed, exhausted or unreconciled V3 allocation')

    def positive(value):
        return type(value) in (int, float) and math.isfinite(value) and value > 0

    now = datetime.now(timezone.utc)
    check(plan['materialsVersion'] == 'hri-cockpit-v3' and plan['model'] == 'gpt-6-luna'
          and plan['reasoningEffort'] == 'none' and plan['maximumOutputTokensPerCall'] == 2048)
    check(plan['authorization'].strip() and plan['pricingSource'].startswith('https://')
          and date.fromisoformat(plan['pricingChecked']) <= now.date()
          and datetime.fromisoformat(plan['expiresAt']) > now)
    check(history['allocation'] == plan['allocation'] and history['closed'] is False
          and history['planSha256'] == digest(plan))
    check(all(positive(plan[k]) for k in ('inputUsdPerMillion', 'outputUsdPerMillion',
                                         'reserveUsdPerAttempt', 'maximumReservedUsd')))
    check(all(type(plan[k]) is int and 1 <= plan[k] <= ceiling for k, ceiling in
              [('maximumCalls', 64), ('maximumTokens', 300000), ('maximumSeconds', 600),
               ('maximumAttempts', 100)]))
    check(plan['reserveUsdPerAttempt'] * 1_000_000 >=
          plan['maximumTokens'] * max(plan['inputUsdPerMillion'], plan['outputUsdPerMillion']))
    modes = plan['maximumAttemptsByMode']
    check(modes and set(modes) <= {'L1', 'L2', 'L3', 'hosted-arena', 'hosted-diagnostic', 'hosted-wave'})
    check(all(type(v) is int and 0 <= v <= plan['maximumAttempts'] for v in modes.values()))
    custom = plan.get('reserveUsdByMode', {})
    check(all(k in modes and k.startswith('hosted-') and positive(v) for k, v in custom.items()))
    check(all(k in custom for k in modes if k.startswith('hosted-')))
    attempts = history['attempts']
    check(isinstance(attempts, list) and len(attempts) < plan['maximumAttempts']
          and len(attempts) == history['reconciledThrough'])
    check(all(a['mode'] in modes and a['reservedUsd'] == custom.get(a['mode'], plan['reserveUsdPerAttempt'])
              and a['artifact'] for a in attempts))
    check(all(sum(a['mode'] == mode for a in attempts) <= limit for mode, limit in modes.items()))
    check(history['reservedUsd'] == sum(a['reservedUsd'] for a in attempts) < plan['maximumReservedUsd'])


def study_allocation(root: Path, allocation: str):
    if not re.fullmatch(r'hri-v3-[a-z0-9-]+', allocation or ''):
        raise SystemExit('M7 allocation closed. Select a newly approved V3 HRI_PAID_ALLOCATION.')
    directory = root / 'target/hri-2027'
    plan_path = directory / (allocation + '-plan.json')
    ledger = directory / (allocation + '-budget.json')
    if not plan_path.is_file() or not ledger.is_file():
        raise SystemExit('Missing study plan or reservation ledger. No provider calls permitted.')
    try:
        plan = json.loads(plan_path.read_text(encoding='utf-8'))
        history = json.loads(ledger.read_text(encoding='utf-8'))
        if plan['allocation'] != allocation:
            raise ValueError('Mismatched allocation')
        validate_v3(plan, history)
    except (KeyError, TypeError, ValueError, AttributeError, OverflowError) as exc:
        raise SystemExit('V3 allocation expired, closed, exhausted or unreconciled. No provider calls permitted.') from exc
    return plan, ledger
