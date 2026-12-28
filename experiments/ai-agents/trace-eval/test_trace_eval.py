"""AI-assisted offline experiment: python -m unittest -v test_trace_eval."""
import unittest


def evaluate(trace, required, allowed, budget):
    """Evaluate ordered tool names, success and call budget; fail closed."""
    if budget < 0:
        raise ValueError('negative budget')
    violations = []
    completed = []
    for name, ok in trace:
        if name not in allowed:
            violations.append('unexpected_tool')
        if ok is True:
            completed.append(name)
        else:
            violations.append('failed_call')
    if len(trace) > budget:
        violations.append('budget_exceeded')
    cursor = iter(completed)
    if not all(any(actual == expected for actual in cursor) for expected in required):
        violations.append('missing_or_out_of_order')
    return tuple(violations)


class TraceTests(unittest.TestCase):
    def check(self, trace, budget=3):
        return evaluate(trace, ['search', 'verify'], {'search', 'verify'}, budget)

    def test_valid(self):
        self.assertEqual(self.check([('search', True), ('verify', True)]), ())

    def test_wrong_order(self):
        self.assertIn('missing_or_out_of_order', self.check([('verify', True), ('search', True)]))

    def test_failed(self):
        self.assertIn('failed_call', self.check([('search', False), ('verify', True)]))

    def test_unknown(self):
        self.assertIn('unexpected_tool', self.check([('search', True), ('write', True), ('verify', True)]))

    def test_budget(self):
        self.assertIn('budget_exceeded', self.check([('search', True), ('verify', True)], 1))

    def test_empty(self):
        self.assertIn('missing_or_out_of_order', self.check([]))

    def test_repeated_requirement(self):
        self.assertEqual(evaluate([('search', True)], ['search', 'search'], {'search'}, 2), ('missing_or_out_of_order',))

    def test_negative_budget(self):
        with self.assertRaises(ValueError):
            self.check([], -1)
