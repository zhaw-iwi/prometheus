"""Owner-funded study tests require both a priced plan and its existing local ledger."""
import json
from pathlib import Path


def study_allocation(root: Path, allocation: str):
    if allocation != 'luna-20261222':
        raise SystemExit('M7 allocation closed. Select an approved HRI_PAID_ALLOCATION.')
    plan = json.loads((root / 'tests/hri/paid-plan-luna-20261222.json').read_text(encoding='utf-8'))
    ledger = root / 'target/experimentv2-luna-20261222-budget.json'
    if not ledger.is_file():
        raise SystemExit('Missing study reservation ledger. No provider calls permitted.')
    history = json.loads(ledger.read_text(encoding='utf-8'))
    if (plan['allocation'] != allocation or plan['materialsVersion'] != 'hri-cockpit-v2'
            or history.get('allocation') != allocation or history.get('closed') is not False
            or history['reservedUsd'] != sum(a['reservedUsd'] for a in history['attempts'])
            or plan['maximumReservedUsd'] != 10):
        raise SystemExit('Study allocation closed or unreconciled. No provider calls permitted.')
    return plan, ledger
