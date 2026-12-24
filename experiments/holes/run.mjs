import { link, store, h, u, s } from './link.mjs';
import { execFileSync } from 'node:child_process'; import { writeFileSync, mkdtempSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { strict as A } from 'node:assert';
const i32 = 0x7f, r = ref => ({ ref }), L = i => h('local', i), Ty = t => h('type', t), H = t => h('heap', t), call = (m, line) => h('call', m, line), ret = d => h('return', d);
const get = i => [0x20, L(i)], set = i => [0x21, L(i)], fld = (t, f) => [0xfb, 2, Ty(t), f], cast = t => [0xfb, 0x16, H(t)], c = n => [0x41, ...s(n)];
const fn = (p, q) => (T, v) => [0x60, ...u(p.length), ...p.flatMap(v), ...(q == null ? [0] : [1, ...v(q)])];
const types = pad => [...Array(pad).fill(0).map((_, i) => ({ name: 'pad' + i, def: fn([], null) })),
  { name: 'Object', def: () => [0x50, 0, 0x5f, 2, i32, 0, i32, 1] },
  { name: 'Box', def: T => [0x4f, 1, ...u(T.Object), 0x5f, 3, i32, 0, i32, 1, i32, 0] },
  { name: 'Arr', def: (T, v) => [0x5e, ...v(r('Object')), 1] },
  { name: 'List', def: (T, v) => [0x4f, 1, ...u(T.Object), 0x5f, 4, i32, 0, i32, 1, ...v(r('Arr')), 1, i32, 1] },
  { name: 'sig:equals', def: fn([r('Object'), r('Object')], i32) }, { name: 'find', def: fn([r('List'), r('Object')], i32) },
  { name: 'get', def: fn([r('List'), i32], r('Object')) }, { name: 'sum', def: fn([r('List'), i32], i32) }, { name: 'box', def: fn([i32], r('Object')) },
  { name: 'list', def: fn([i32], r('List')) }, { name: 'put', def: fn([r('List'), i32, r('Object')], null) }, { name: 'thr', def: fn([], null) }, { name: 'narrow', def: fn([r('Box'), r('Object')], i32) }, { name: 'ii', def: fn([i32], i32) }];
const O = r('Object'), LI = r('List'), all = [1, 2, 3, 4, 5, 6];
const defs = [
  // indexOf(o): o == null finds null, else o.equals(data[i]); lines 10..12
  { name: 'indexOf', sig: 'find', params: [LI, O], locals: [i32], result: i32, code: [c(0), set(2), 0x02, 0x40, 0x03, 0x40,
    get(2), get(0), 0xd5, 1, fld('List', 3), 0x4e, 0x0d, 1,
    get(1), 0xd1, 0x04, i32, get(0), fld('List', 2), get(2), 0xfb, 0x0b, Ty('Arr'), 0xd1, 0x05,
      get(1), get(0), fld('List', 2), get(2), 0xfb, 0x0b, Ty('Arr'), h('virtual', 'equals', [11, 1]), 0x0b,
    0x04, 0x40, get(2), ret(3), 0x0b, get(2), c(1), 0x6a, set(2), 0x0c, 0, 0x0b, 0x0b, c(-1)] },
  { name: 'get', sig: 'get', params: [LI, i32], result: O, code: [0x02, 0x40, 0x02, 0x40, get(1), get(0), 0xd5, 1, fld('List', 3), 0x4f, 0x0d, 0,
    get(0), fld('List', 2), get(1), 0xfb, 0x0b, Ty('Arr'), ret(2), 0x0b, call('oob', 21), 0x00, 0x0b, call('npe', 20), 0x00] },
  // two copies per step, with a value waiting on the operand stack
  { name: 'sum', sig: 'sum', params: [LI, i32], locals: [i32, i32], result: i32, code: [c(0), set(2), c(0), set(3), 0x02, 0x40, 0x03, 0x40,
    get(2), get(1), 0x4e, 0x0d, 1, get(3), get(0), get(2), call('get', 31), cast('Box'), fld('Box', 2), 0x6a,
    get(0), get(1), c(1), 0x6b, get(2), 0x6b, call('get', 32), cast('Box'), fld('Box', 2), c(3), 0x6c, 0x6a, set(3),
    get(2), c(1), 0x6a, set(2), 0x0c, 0, 0x0b, 0x0b, get(3)] },
  { name: 'find2', sig: 'find', params: [LI, O], result: i32, code: [get(0), get(1), call('indexOf', 41), c(100), 0x6c, get(0), get(1), call('indexOf', 42), 0x6a] },
  // relies on WebAssembly clearing its local: wrong once a slot is reused
  { name: 'lazy', sig: 'ii', params: [i32], locals: [i32], result: i32, code: [get(1), get(0), 0x6a, 0x22, L(1)] },
  { name: 'lazy2', sig: 'ii', params: [i32], result: i32, code: [get(0), call('lazy', 1), get(0), call('lazy', 2), 0x6a] },
  { name: 'newList', sig: 'list', params: [i32], result: LI, code: [c(0), c(0), get(0), 0xfb, 7, Ty('Arr'), get(0), 0xfb, 0, Ty('List')] },
  { name: 'put', sig: 'put', params: [LI, i32, O], result: null, code: [get(0), fld('List', 2), get(1), get(2), 0xfb, 0x0e, Ty('Arr')] },
  // return from inside a try whose handler covers an inlined get; null when get fails
  { name: 'safe', sig: 'get', params: [LI, i32], result: O, code: [0x02, 0x40, 0x1f, 0x40, 1, 2, 0, get(0), get(1), call('get', 51), ret(2), 0x0b, 0x0b, 0xd0, H('Object')] },
  { name: 'safe2', sig: 'get', params: [LI, i32], result: O, code: [get(0), get(1), call('safe', 52)] },
  // receiver tested for null after the arguments, just before the hole
  { name: 'same', sig: 'sig:equals', params: [O, O], result: i32, code: [0x02, 0x40, get(0), get(1), get(0), 0xd1, 0x0d, 0, h('virtual', 'equals', [62, 0]), ret(1), 0x0b, call('npe', 61), 0x00] },
  { name: 'same2', sig: 'sig:equals', params: [O, O], result: i32, code: [get(0), get(1), call('same', 63)] },
  { name: 'lazy3', sig: 'ii', params: [i32], locals: [i32, i32], result: i32, code: [c(0), set(1), c(0), set(2), 0x03, 0x40, get(2), get(0), call('lazy', 1), 0x6a, set(2), get(1), c(1), 0x6a, 0x22, L(1), c(3), 0x48, 0x0d, 0, 0x0b, get(2)] },
  { name: 'eqNarrow', sig: 'narrow', params: [r('Box'), O], result: i32, code: [get(0), fld('Box', 2), 0x1a, c(0)] },
  ...all.flatMap(k => [{ name: 'box' + k, sig: 'box', params: [i32], result: O, code: [0x41, h('class', 'C' + k), c(0), get(0), 0xfb, 0, Ty('Box')] },
    // class k's equals: other.v == this.v + k, so a wrong target gives a wrong answer
    { name: 'eq' + k, sig: 'sig:equals', params: [O, O], result: i32, code: [0x02, 0x40, get(1), 0xd1, 0x45, 0x0d, 0, c(0), ret(1), 0x0b,
      get(1), cast('Box'), fld('Box', 2), get(0), cast('Box'), fld('Box', 2), c(k), 0x6a, 0x46] }])];
const names = [], stored = defs.map(d => store(d, names));
const dir = mkdtempSync(tmpdir() + '/holes-');
function build(label, n, o = {}, pad = 0, base = 7) {
  const cls = Object.fromEntries(all.map(k => ['C' + k, base + k]));
  const pads = Array(pad).fill(0).map((_, i) => ({ name: 'padf' + i, sig: 'thr', params: [], locals: [], result: null, fixed: [], rec: [] }));
  const m = link({ types: types(pad), imports: ['npe', 'oob'].map(name => ({ name, sig: 'thr' })), bodies: [...pads, ...stored], names, classes: cls,
    exports: ['indexOf', 'get', 'sum', 'find2', 'lazy2', 'lazy3', 'safe2', 'same2', 'newList', 'put', ...all.map(k => 'box' + k)],
    opts: { ...o, targets: { equals: o.eq ?? all.slice(0, n).map(k => [cls['C' + k], 'eq' + k]) } } });
  const file = `${dir}/${label}.wasm`; writeFileSync(file, m.wasm);
  execFileSync(new URL('../../.tools/bin/wasm-tools', import.meta.url).pathname, ['validate', '--features=all', file], { stdio: 'pipe', encoding: 'utf8' });
  const boom = k => () => { const e = new Error(k); throw e; };
  m.x = new WebAssembly.Instance(new WebAssembly.Module(m.wasm), { h: { npe: boom('npe'), oob: boom('oob') } }).exports; m.label = label; return m;
}
const mk = (m, vals, k = 1) => { const l = m.x.newList(vals.length); vals.forEach((v, i) => v !== null && m.x.put(l, i, m.x['box' + k](v))); return l; };
const fails = (m, f, kind, chain) => { let e; try { f(); } catch (x) { e = x; } A.equal(e?.message, kind, m.label);
  const at = [...e.stack.matchAll(/wasm-function\[\d+\]:0x([0-9a-f]+)/g)].map(q => parseInt(q[1], 16)); A.deepEqual(m.positions.get(at[0]), chain, m.label + ' position'); };
let checks = 0; const inl = set => (a, b) => set.includes(b);
export const mods = {};
for (const pad of [0, 200]) for (const n of [0, 1, 2, 3, 4, 6]) for (const [iname, set] of [['call', []], ['inline', ['get', 'indexOf', 'safe', 'same', ...all.map(k => 'eq' + k)]]]) for (const reuse of [false, true]) {
  if (!set.length && reuse) continue;
  const label = `n${n}-${iname}${reuse ? '-reuse' : ''}-pad${pad}`, m = mods[label] = build(label, n, { inline: inl(set), reuse, zero: false }, pad, pad ? 90 : 7);
  const vals = [50, null, 11, 12, 13, 14, 15, 16], l = mk(m, vals), full = [5, 6, 7, 8], lf = mk(m, full);
  A.equal(m.x.indexOf(l, null), 1); A.equal(m.x.find2(l, null), 101);
  for (let k = 1; k <= n; k++) for (const v of [10, 9, 49, 77]) { const want = vals.findIndex(q => q !== null && q === v + k); A.equal(m.x.indexOf(l, m.x['box' + k](v)), want, label); A.equal(m.x.find2(l, m.x['box' + k](v)), want * 101); checks += 2; }
  A.equal(m.x.sum(lf, 4), full.reduce((a, v, i) => a + v + 3 * full[3 - i], 0)); A.equal(m.x.get(l, 1), null);
  A.equal(m.x.safe2(lf, 9), null); A.equal(m.x.safe2(null, 0), null); A.notEqual(m.x.safe2(lf, 1), null); A.equal(m.x.safe2(lf, 1), m.x.get(lf, 1));
  for (let k = 1; k <= n; k++) { A.equal(m.x.same2(m.x['box' + k](5), m.x.box1(5 + k)), 1); A.equal(m.x.same2(m.x['box' + k](5), m.x.box1(4 + k)), 0); checks += 2; }
  fails(m, () => m.x.same2(null, null), 'npe', set.length ? [['same2', 63], ['same', 61]] : [['same', 61]]); checks += 5;
  const inlined = set.length > 0, ch = (line, at) => inlined ? [['sum', line], ['get', at]] : [['get', at]];
  fails(m, () => m.x.get(l, 8), 'oob', [['get', 21]]); fails(m, () => m.x.get(l, -1), 'oob', [['get', 21]]); fails(m, () => m.x.get(null, 0), 'npe', [['get', 20]]);
  fails(m, () => m.x.sum(null, 1), 'npe', ch(31, 20)); fails(m, () => m.x.sum(lf, 5), 'oob', ch(32, 21)); checks += 9;
}
const lz = (o) => build('lazy', 1, { inline: inl(['lazy']), ...o }).x.lazy2(5);
console.log('default-value body, right answer 10: call', build('lz', 1).x.lazy2(5), 'fresh', lz({}), 'reused', lz({ reuse: true }), 'reused+zeroed', lz({ reuse: true, zero: true }));
const l3 = o => build('l3', 1, { inline: inl(['lazy']), ...o }).x.lazy3(5);
console.log('same in a loop of 3, right answer 15: call', build('l3', 1).x.lazy3(5), 'fresh', l3({}), 'fresh+zeroed', l3({ zero: true }));
console.log('checks passed', checks, 'modules', Object.keys(mods).length);
for (const [n, o] of [['called', {}], ['inlined', { inline: inl(['eqNarrow']) }]]) { let bad = 'accepted'; try { build('narrow-' + n, 1, { ...o, eq: [[8, 'eqNarrow']] }); } catch (e) { bad = 'rejected: ' + /type mismatch[^\n]*/.exec(e.stderr ?? e.message)?.[0]; } console.log('target whose receiver is Box,', n + ':', bad); }
const size = (m, f) => { const q = m.compiled.find(z => z.name === f); return `${q.code.length} B, ${q.locals} locals`; };
for (const n of [0, 1, 2, 3, 4, 6]) console.log(`indexOf, ${n} targets: ${size(mods[`n${n}-call-pad0`], 'indexOf')}; pad200 ${size(mods[`n${n}-call-pad200`], 'indexOf')}`);
for (const v of ['call', 'inline', 'inline-reuse']) console.log('n1', v, 'sum', size(mods[`n1-${v}-pad0`], 'sum'), '; find2', size(mods[`n1-${v}-pad0`], 'find2'));
for (const b of stored.slice(0, 4).concat(stored.find(b => b.name === 'eq1'))) console.log(b.name,  'linked', size(mods['n1-call-pad0'], b.name), 'fixed', b.fixed.length, 'records', b.rec.length, 'holes', JSON.stringify(b.count), 'record bytes', JSON.stringify(b.bytes));
if (process.argv[2] === 'time') {
  const N = 1000, go = {}, vals = Array.from({ length: N }, (_, i) => i);
  for (const v of ['call', 'inline', 'inline-reuse']) { const m = mods[`n1-${v}-pad0`], l = mk(m, vals); go['get ' + v] = [() => m.x.sum(l, N), 2 * N]; }
  for (const n of [1, 2, 4, 6]) { const m = mods[`n${n}-call-pad0`], l = mk(m, vals), os = Array.from({ length: n }, (_, k) => m.x['box' + (k + 1)](-9)); go[`indexOf ${n} targets`] = [i => m.x.indexOf(l, os[i % n]), N]; }
  { const m = mods['n1-inline-reuse-pad0'], l = mk(m, vals), o = m.x.box1(-9); go['indexOf 1 target inlined'] = [() => m.x.indexOf(l, o), N]; }
  const t = Object.fromEntries(Object.keys(go).map(k => [k, []]));
  for (let q = 0; q < 24; q++) for (const [k, [f, ops]] of Object.entries(go)) { const a = performance.now(); for (let i = 0; i < 300; i++) f(i); const d = (performance.now() - a) * 1e6 / (300 * ops); if (q > 2) t[k].push(d); }
  for (const [k, a] of Object.entries(t)) { a.sort((x, y) => x - y); console.log(k.padEnd(28), 'median', a[10].toFixed(2), 'min', a[0].toFixed(2), 'ns per element'); }
}
