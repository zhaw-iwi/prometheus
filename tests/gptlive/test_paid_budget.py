import json
from pathlib import Path
import tempfile
import unittest
from paid_budget import reserve
from study_budget import study_allocation


class PaidBudgetTest(unittest.TestCase):
    def test_v3_rejects_closed_missing_stale_mismatched_or_unreconciled_funds(self):
        from study_budget import digest
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            allocation = 'hri-v3-invented'
            data = root / 'target/hri-2027'
            data.mkdir(parents=True)
            ledger = data / (allocation + '-budget.json')
            price = data / (allocation + '-plan.json')
            for invalid in [None, 'luna-20261222', 'hri-v3-../outside', allocation]:
                with self.assertRaises(SystemExit):
                    study_allocation(root, invalid)
            plan = dict(authorization='Invented fixture only', allocation=allocation,
                        model='gpt-6-luna', reasoningEffort='none', maximumOutputTokensPerCall=2048,
                        materialsVersion='hri-cockpit-v3', pricingSource='https://example.invalid',
                        pricingChecked='2026-01-01', expiresAt='2099-01-01T00:00:00Z',
                        inputUsdPerMillion=1, outputUsdPerMillion=2,
                        maximumCalls=64, maximumTokens=300000, maximumSeconds=600, maximumAttempts=5,
                        reserveUsdPerAttempt=1, maximumReservedUsd=3,
                        maximumAttemptsByMode={'L1':1, 'L2':1, 'L3':1, 'hosted-arena':1},
                        reserveUsdByMode={'hosted-arena':2})
            empty = dict(allocation=allocation, closed=False, attempts=[], reservedUsd=0,
                         planSha256=digest(plan), reconciledThrough=0)
            for changes in [dict(expiresAt='2001-01-01T00:00:00Z'), dict(maximumTokens=999999),
                            dict(reserveUsdPerAttempt=.01), dict(model='wrong'), dict(maximumSeconds=-1)]:
                changed = {**plan, **changes}
                price.write_text(json.dumps(changed))
                ledger.write_text(json.dumps({**empty, 'planSha256':digest(changed)}))
                with self.assertRaises(SystemExit):
                    study_allocation(root, allocation)
            price.write_text(json.dumps(plan))
            for changes in [dict(reservedUsd=1), dict(closed=True), dict(planSha256='wrong'), dict(reconciledThrough=1)]:
                ledger.write_text(json.dumps({**empty, **changes}))
                with self.assertRaises(SystemExit):
                    study_allocation(root, allocation)
                with self.assertRaises(ValueError):
                    reserve(ledger, plan, 'L1', root/'x')
            ledger.write_text(json.dumps(empty))
            actual, path = study_allocation(root, allocation)
            first = reserve(path, actual, 'L1', root/'first')
            with self.assertRaises(SystemExit):
                study_allocation(root, allocation)
            with self.assertRaises(ValueError):
                reserve(path, actual, 'L2', root/'pending')
            ledger.write_text(json.dumps({**first, 'reconciledThrough':1}))
            with self.assertRaises(ValueError):
                reserve(path, actual, 'L1', root/'repeat')
            full = reserve(path, actual, 'hosted-arena', root/'second')
            self.assertEqual(full['reservedUsd'],3)
            ledger.write_text(json.dumps({**full, 'reconciledThrough':2}))
            with self.assertRaises(SystemExit):
                study_allocation(root, allocation)
            with self.assertRaises(ValueError):
                reserve(path, actual, 'L3', root/'excess')
            path.unlink()
            with self.assertRaises(ValueError):
                reserve(path, actual, 'L3', root/'missing')
            self.assertFalse(path.exists())

    def test_v2_cap_includes_all_failed_reservations(self):
        plan=json.loads((Path(__file__).parents[1]/'hri/paid-plan.json').read_text(encoding='utf-8'))
        with tempfile.TemporaryDirectory() as directory:
            ledger=Path(directory)/'budget.json'
            for index,mode in enumerate(['L1']*5+['L2']*2+['L3']*3):
                self.assertEqual((index+1)*10,reserve(ledger,plan,mode,Path(directory)/str(index))['reservedUsd'])
            with self.assertRaisesRegex(ValueError,'budget exhausted'):
                reserve(ledger,plan,'L3',Path(directory)/'extra')
            self.assertEqual(100,json.loads(ledger.read_text())['reservedUsd'])
    def test_failures_keep_reservations_and_followups_cannot_exceed_the_plan(self):
        plan = json.loads(Path(__file__).with_name('gptlivefix-paid-plan.json').read_text(encoding='utf-8'))
        with tempfile.TemporaryDirectory() as directory:
            ledger = Path(directory) / 'budget.json'
            for attempt in range(9):
                result = reserve(ledger, plan, 'repair-continuous', Path(directory) / str(attempt))
                self.assertEqual((attempt + 1) * 5, result['reservedUsd'])
            with self.assertRaisesRegex(ValueError, 'budget exhausted'):
                reserve(ledger, plan, 'repair-continuous', Path(directory) / 'over-budget')
            self.assertEqual(45, json.loads(ledger.read_text())['reservedUsd'])
            result = reserve(ledger, plan, 'repair-text', Path(directory) / 'bounded-text')
            self.assertEqual(46, result['reservedUsd'])
            self.assertEqual([5] * 9 + [1], [v['reservedUsd'] for v in result['attempts']])
            previous_plan = dict(plan, maximumAttempts=11, maximumReservedUsd=48,
                                 reserveUsdByMode={'repair-text': 1, 'repair-live': 2})
            result = reserve(ledger, previous_plan, 'repair-live', Path(directory) / 'transport-native')
            self.assertEqual(48, result['reservedUsd'])
            result = reserve(ledger, plan, 'repair-live', Path(directory) / 'role-native')
            self.assertEqual(49.5, result['reservedUsd'])
            self.assertEqual([5] * 9 + [1, 2, 1.5], [v['reservedUsd'] for v in result['attempts']])
            with self.assertRaisesRegex(ValueError, 'budget exhausted'):
                reserve(ledger, plan, 'repair-text', Path(directory) / 'thirteenth')

    def test_concurrent_or_stale_lock_cannot_reset_reservations(self):
        with tempfile.TemporaryDirectory() as directory:
            ledger = Path(directory) / 'budget.json'
            ledger.with_suffix('.lock').touch()
            with self.assertRaises(FileExistsError):
                reserve(ledger, {}, 'live', Path(directory))


if __name__ == '__main__':
    unittest.main()
