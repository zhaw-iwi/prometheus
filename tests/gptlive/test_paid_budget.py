import json
from pathlib import Path
import tempfile
import unittest
from paid_budget import reserve
from study_budget import study_allocation


class PaidBudgetTest(unittest.TestCase):
    def test_luna_requires_reconciled_open_ledger_and_shares_hosted_limit(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            plan_file = root / 'tests/hri/paid-plan-luna-20261222.json'
            plan_file.parent.mkdir(parents=True)
            plan_file.write_bytes((Path(__file__).parents[1] / 'hri' / plan_file.name).read_bytes())
            allocation = 'luna-20261222'
            with self.assertRaisesRegex(SystemExit, 'Missing'):
                study_allocation(root, allocation)
            ledger = root / 'target/experimentv2-luna-20261222-budget.json'
            ledger.parent.mkdir()
            for closed, total in [(True, 0), (False, 1), (False, 0)]:
                ledger.write_text(json.dumps(dict(allocation=allocation, closed=closed,
                                                  reservedUsd=total, attempts=[])), encoding='utf-8')
                if closed or total:
                    with self.assertRaisesRegex(SystemExit, 'closed or unreconciled'):
                        study_allocation(root, allocation)
            plan, path = study_allocation(root, allocation)
            self.assertEqual(path, ledger)
            for mode in ['L1', 'L2', 'L3', 'hosted-arena', 'hosted-arena', 'hosted-wave',
                         'clock-smoke', 'clock-wave']:
                result = reserve(path, plan, mode, root / mode)
            self.assertEqual(result['reservedUsd'], 9.875)
            result = reserve(path, plan, 'L1', root / 'last')
            self.assertEqual(result['reservedUsd'], 10)
            with self.assertRaises(ValueError):
                reserve(path, plan, 'L2', root / 'extra')
            path.unlink()
            with self.assertRaisesRegex(ValueError, 'closed or unreconciled'):
                reserve(path, plan, 'L1', root / 'missing')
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
