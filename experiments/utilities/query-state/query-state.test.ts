// AI-assisted experiment. Run: node --experimental-strip-types --test query-state.test.ts
import { test } from 'node:test';
import assert from 'node:assert/strict';
type QueryState = { page: number; sort: 'newest' | 'oldest'; q: string };
function parseQuery(params: URLSearchParams): QueryState {
  const raw = params.get('page') ?? '';
  const n = /^[1-9][0-9]*$/.test(raw) ? Number(raw) : 1;
  return { page: Number.isSafeInteger(n) && n <= 1000 ? n : 1, sort: params.get('sort') === 'oldest' ? 'oldest' : 'newest', q: Array.from((params.get('q') ?? '').trim()).slice(0, 100).join('') };
}
function serializeQuery(state: QueryState): string {
  const p = new URLSearchParams();
  if (state.page !== 1) p.set('page', String(state.page));
  if (state.sort !== 'newest') p.set('sort', state.sort);
  if (state.q) p.set('q', state.q);
  return p.toString();
}
test('invalid pages', () => {
  for (const page of ['', '0', '-1', '1e2', '2.5', '1001', '99999999999999999']) assert.deepEqual(parseQuery(new URLSearchParams({page, sort:'bad'})), {page:1, sort:'newest', q:''});
});
test('canonical round trip', () => {
  const state = parseQuery(new URLSearchParams({page:'3',sort:'oldest',q:'  한글 & +  '}));
  assert.deepEqual(parseQuery(new URLSearchParams(serializeQuery(state))), state);
  assert.equal(state.q, '한글 & +');
});
test('first duplicate wins', () => assert.equal(serializeQuery(parseQuery(new URLSearchParams('page=2&page=3&unknown=x'))), 'page=2'));
test('Unicode code point limit', () => assert.equal(parseQuery(new URLSearchParams({q:'😀'.repeat(101)})).q, '😀'.repeat(100)));
test('default query', () => assert.equal(serializeQuery(parseQuery(new URLSearchParams())), ''));
