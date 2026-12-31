"""AI-assisted experiment: fail-closed CI evidence gate, Python 3.10+."""
import unittest


def gate(expected_revision, required, reports):
    """Return rejection reasons; empty means eligible for human review."""
    if not expected_revision or not required:
        return ['invalid policy']
    errors = []
    for name in sorted(required):
        matches = [r for r in reports if r.get('name') == name]
        if len(matches) != 1:
            errors.append(f'{name}: missing or duplicate evidence')
            continue
        r = matches[0]
        if r.get('revision') != expected_revision:
            errors.append(f'{name}: stale revision')
        if r.get('status') != 'passed':
            errors.append(f'{name}: not passed')
    return errors


class GateTests(unittest.TestCase):
    def setUp(self):
        self.report = dict(name='tests', revision='abc', status='passed')

    def check(self, reports):
        return gate('abc', {'tests'}, reports)

    def test_pass(self):
        self.assertEqual(self.check([self.report]), [])

    def test_missing(self):
        self.assertTrue(self.check([]))

    def test_duplicate(self):
        self.assertTrue(self.check([self.report, self.report]))

    def test_stale(self):
        self.assertTrue(self.check([dict(self.report, revision='old')]))

    def test_skipped_or_failed(self):
        for status in ('skipped', 'failed', 'pending', None):
            with self.subTest(status=status):
                self.assertTrue(self.check([dict(self.report, status=status)]))

    def test_empty_policy(self):
        self.assertTrue(gate('abc', set(), []))

    def test_multiple_required(self):
        self.assertTrue(gate('abc', {'tests', 'lint'}, [self.report]))


if __name__ == '__main__':
    unittest.main()
