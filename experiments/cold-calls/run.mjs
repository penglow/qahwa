// Cold calls: many call sites, each run 1, 10 or 1,000 times, in fresh processes.
import {execFileSync} from 'node:child_process';
import {writeFileSync, readFileSync, mkdirSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
const M = 10; // methods per class
const range = n => [...Array(n).keys()];

function wat(S, C, k, kind) {
  const target = c => Math.floor(c * k / C);              // each target owns one range of class numbers
  const bound = t => Math.ceil((t + 1) * C / k);
  const ref = kind === 'ref';
  const out = [`(module
(rec
 (type $O (struct (field i32) (field i32)${ref ? ' (field (ref $V))' : ''}))
 (type $m (func (param (ref $O) i32) (result i32)))
 (type $V (struct ${range(M).map(() => '(field (ref $m))').join(' ')})))
(type $A (array (mut (ref null $O))))
(global $r (mut (ref null $A)) (ref.null $A))
(global $h (mut i32) (i32.const 0))`];
  for (const j of range(M)) for (const t of range(k))
    out.push(`(func $f${j}_${t} (type $m) (i32.add (local.get 1) (i32.const ${j * 31 + t * 7 + 1})))`);
  if (kind === 'table') out.push(`(table ${M * C} funcref)
(elem (i32.const 0) func ${range(M).flatMap(j => range(C).map(c => `$f${j}_${target(c)}`)).join(' ')})`);
  else out.push(`(elem declare func ${range(M).flatMap(j => range(k).map(t => `$f${j}_${t}`)).join(' ')})`);
  out.push(`(func $init (local $a (ref $A))
 (local.set $a (array.new_default $A (i32.const ${C})))
 (global.set $r (local.get $a))
 ${range(C).map(c => `(array.set $A (local.get $a) (i32.const ${c}) (struct.new $O (i32.const ${c}) (i32.const 0)${ref
    ? ` (struct.new $V ${range(M).map(j => `(ref.func $f${j}_${target(c)})`).join(' ')})` : ''}))`).join('\n ')})
(start $init)`);
  for (const i of range(S)) {
    const j = i % M, recv = '(local.get $o)', arg = '(local.get 0)';
    const cls = '(struct.get $O 0 (local.get $o))';
    let call;
    if (kind === 'table') call = `(call_indirect (type $m) ${recv} ${arg} (i32.add ${cls} (i32.const ${j * C})))`;
    else if (ref) call = `(call_ref $m ${recv} ${arg} (struct.get $V ${j} (struct.get $O 2 ${recv})))`;
    else {
      call = `(call $f${j}_${k - 1} ${recv} ${arg})`;
      for (let t = k - 2; t >= 0; t--) call = `(if (result i32) (i32.lt_u ${cls} (i32.const ${bound(t)})) (then (call $f${j}_${t} ${recv} ${arg})) (else ${call}))`;
    }
    out.push(`(func $s${i} (param i32) (local $o (ref $O))
 (local.set $o (ref.as_non_null (array.get $A (global.get $r) (i32.rem_u (i32.add (local.get 0) (i32.const ${i * 7})) (i32.const ${C})))))
 (global.set $h (i32.add (i32.mul (global.get $h) (i32.const 31)) ${call})))`);
  }
  const chunks = Math.ceil(S / 50);
  for (const q of range(chunks))
    out.push(`(func $c${q} (param i32) ${range(S).slice(q * 50, q * 50 + 50).map(i => `(call $s${i} (local.get 0))`).join(' ')})`);
  out.push(`(func (export "run") (param $from i32) (param $to i32) (result i32)
 (loop $l ${range(chunks).map(q => `(call $c${q} (local.get $from))`).join(' ')}
  (local.set $from (i32.add (local.get $from) (i32.const 1)))
  (br_if $l (i32.lt_u (local.get $from) (local.get $to))))
 (global.get $h)))`);
  return out.join('\n');
}

if (process.argv[2] === 'child') {
  const bytes = readFileSync(process.argv[3]);
  const t0 = performance.now();
  const {run} = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
  const t1 = performance.now();
  const h1 = run(0, 1); const t2 = performance.now();
  const h10 = run(1, 10); const t3 = performance.now();
  const h1000 = run(10, 1000); const t4 = performance.now();
  console.log(JSON.stringify({load: t1 - t0, first: t2 - t1, r1: t2 - t0, r10: t3 - t0, r1000: t4 - t0, sum: [h1, h10, h1000].join()}));
  process.exit();
}

const here = fileURLToPath(new URL('.', import.meta.url));
const tmp = '/tmp/qahwa-cold-calls'; mkdirSync(tmp, {recursive: true});
const sizes = [[50, 8], [500, 20], [2000, 48]];
const variants = [[1, 'cmp'], [1, 'table'], [1, 'ref'], [2, 'cmp'], [2, 'table'], [2, 'ref'], [4, 'cmp'], [4, 'table'], [4, 'ref'], [8, 'cmp'], [8, 'table']];
const cases = [];
for (const [S, C] of sizes) for (const [k, kind] of variants) {
  const base = `${tmp}/${S}-${k}-${kind}`;
  writeFileSync(base + '.wat', wat(S, C, k, kind));
  execFileSync(here + '../../.tools/bin/wasm-tools', ['parse', base + '.wat', '-o', base + '.wasm'], {timeout: 20000});
  cases.push({S, C, k, kind, file: base + '.wasm', bytes: readFileSync(base + '.wasm').length, runs: []});
}
if (process.argv[2] === 'gen') process.exit();
const N = +(process.env.SAMPLES || 9), deadline = Date.now() + 25000;
let done = 0;
for (; done < N && Date.now() < deadline; done++) for (const c of cases)
  c.runs.push(JSON.parse(execFileSync(process.execPath, ['--liftoff-only', fileURLToPath(import.meta.url), 'child', c.file], {timeout: 10000})));
for (const [S] of sizes) for (const k of [1, 2, 4, 8])
  if (new Set(cases.filter(c => c.S === S && c.k === k).flatMap(c => c.runs.map(r => r.sum))).size !== 1) throw new Error(`checksum differs: ${S} ${k}`);
const stat = a => { a.sort((x, y) => x - y); return `${a[a.length >> 1].toFixed(2)} (${a[0].toFixed(2)})`; };
console.log(`node ${process.version}, ${done} fresh processes per case, ms median (min); checksums equal`);
console.log('| sites/classes | k | design | bytes | load | first pass | total R=1 | R=10 | R=1000 |\n|---|---:|---|---:|---:|---:|---:|---:|---:|');
for (const c of cases) console.log(`| ${c.S}/${c.C} | ${c.k} | ${c.kind === 'cmp' && c.k === 1 ? 'direct' : c.kind} | ${c.bytes} | ${['load', 'first', 'r1', 'r10', 'r1000'].map(f => stat(c.runs.map(r => r[f]))).join(' | ')} |`);
