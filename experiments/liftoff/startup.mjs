// What a module costs before and while its code runs for the first time.
//   node --liftoff-only startup.mjs
// Compares lazy compilation (the default) with --no-wasm-lazy-compilation by starting itself again.
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { assemble, f2, load, median, table } from './lib.mjs';

const us = (f) => { const t = process.hrtime.bigint(); f(); return Number(process.hrtime.bigint() - t) / 1e3; };
const best = (runs, f) => { const a = Array.from({ length: runs }, f); return { min: Math.min(...a), median: median(a) }; };
const rep = (k, f) => Array.from({ length: k }, (_, i) => f(i)).join('\n');

// A body that looks like compiled Java: locals, a loop, field reads, an array read, a call, a branch.
const work = (i) => `(func $w${i} (param $p (ref null $P)) (param $n i32) (result i32) (local $s i32) (local $i i32) (local $t i32)
  (loop $L
    (local.set $t (i32.add (i32.mul (local.get $i) (i32.const ${i + 3})) (struct.get $P 0 (local.get $p))))
    (if (i32.lt_s (local.get $t) (i32.const 0)) (then (local.set $t (i32.sub (i32.const 0) (local.get $t)))))
    (local.set $s (i32.add (local.get $s) (i32.xor (local.get $t) (array.get $A (struct.get $P 1 (local.get $p)) (i32.and (local.get $i) (i32.const 7))))))
    (struct.set $P 0 (local.get $p) (i32.add (struct.get $P 0 (local.get $p)) (i32.const 1)))
    ${rep(6, (j) => `(local.set $s (i32.add (i32.shl (local.get $s) (i32.const ${j + 1})) (i32.shr_u (local.get $s) (i32.const ${j + 2}))))`)}
    (br_if $L (i32.lt_s (local.tee $i (i32.add (local.get $i) (i32.const 1))) (local.get $n))))
  (local.get $s))`;
const types = '(type $A (array (mut i32))) (type $P (struct (field (mut i32)) (field (mut (ref null $A)))))';
const codeModule = (k) => `(module ${types} ${rep(k, work)}
  (func (export "all") (result i32) (local $p (ref null $P)) (local $s i32)
    (local.set $p (struct.new $P (i32.const 1) (array.new_default $A (i32.const 8))))
    ${rep(k, (i) => `(local.set $s (i32.add (local.get $s) (call $w${i} (local.get $p) (i32.const 1))))`)} (local.get $s)))`;

if (process.argv[2] === 'code') {
  const rows = [];
  for (const k of [100, 1000]) {
    const bytes = load(assemble(codeModule(k), `code${k}`));
    // V8 keeps compiled modules by content, so each sample gets a different custom section.
    let salt = Date.now() & 0x3ffffff;
    const fresh = () => Buffer.concat([bytes, Buffer.from([0, 6, 1, 0x78, salt & 127, (salt >> 7) & 127, (salt >> 14) & 127, (salt++ >> 21) & 127])]);
    const c = [], i = [], first = [], second = [];
    for (let r = 0; r < 21; r++) {
      const b = fresh();
      let m, inst;
      c.push(us(() => { m = new WebAssembly.Module(b); }));
      i.push(us(() => { inst = new WebAssembly.Instance(m); }));
      first.push(us(() => inst.exports.all()));
      second.push(us(() => inst.exports.all()));
    }
    const p = (a) => `${f2(Math.min(...a))} / ${f2(median(a))}`;
    rows.push([`${k} functions, ${bytes.length} bytes`, p(c), p(i), p(first), p(second)]);
    const perFunction = (median(c) + median(first) - median(second)) / k;
    rows.push([`  per function (${(bytes.length / k).toFixed(0)} bytes)`, f2(median(c) / k), f2(median(i) / k), f2(median(first) / k), f2(median(second) / k)]);
    rows.push(['  compile + first run, MB/s and us/function', f2(bytes.length / (median(c) + median(first) - median(second))), f2(perFunction), '', '']);
  }
  table(['us, min / median', 'compile', 'instantiate', 'first run of all', 'second run'], rows);
  process.exit();
}

const self = fileURLToPath(import.meta.url);
for (const flags of [['--liftoff-only'], ['--liftoff-only', '--no-wasm-lazy-compilation'], ['--liftoff-only', '--no-wasm-lazy-compilation', '--single-threaded']]) {
  console.log(`\n## Code, ${flags.join(' ')}\n`);
  process.stdout.write(spawnSync(process.execPath, [...flags, self, 'code'], { encoding: 'utf8' }).stdout);
}

// Cost of each kind of item: a module with 2000 of them, minus an empty module.
const N = 2000;
const items = {
  'empty module': '',
  'function never called': `${rep(N, (i) => `(func (param i32) (result i32) (i32.add (local.get 0) (i32.const ${i})))`)}`,
  'function type (all different)': rep(N, (i) => `(type (func ${rep(11, (b) => `(param ${(i >> b) & 1 ? 'i32' : 'i64'})`)}))`),
  'struct type, own rec group': rep(N, (i) => `(type (struct ${rep(11, (b) => `(field ${(i >> b) & 1 ? 'i32' : 'i64'})`)}))`),
  'struct type, one rec group': `(rec ${rep(N, (i) => `(type $s${i} (sub (struct (field i32) (field (ref null $s${(i * 7) % N})))))`)})`,
  'mutable i32 global': rep(N, (i) => `(global (mut i32) (i32.const ${i}))`),
  'global holding a new struct': `(type $P (struct (field i32))) ${rep(N, (i) => `(global (ref $P) (struct.new $P (i32.const ${i})))`)}`,
  'global holding ref.func': `(type $f (func)) ${rep(N, (i) => `(func $f${i} (type $f))`)} ${rep(N, (i) => `(global (ref $f) (ref.func $f${i}))`)}`,
  'table entry, funcref': `(type $f (func)) ${rep(N, (i) => `(func $f${i} (type $f))`)} (table ${N} ${N} funcref) (elem (i32.const 0) func ${rep(N, (i) => `$f${i}`)})`,
  'vtable of 8 ref.func in a global': `(type $f (func)) (type $V (struct ${rep(8, () => '(field (ref $f))')})) ${rep(64, (i) => `(func $f${i} (type $f))`)} ${rep(N / 8, (i) => `(global (ref $V) (struct.new $V ${rep(8, (j) => `(ref.func $f${(i * 8 + j) % 64})`)}))`)}`,
  'exported function': rep(N, (i) => `(func (export "e${i}"))`),
  'exported global': rep(N, (i) => `(global (export "g${i}") i32 (i32.const 1))`),
  'data segment, 8 bytes': `(memory 1) ${rep(N, () => '(data "abcdefgh")')}`,
  'byte of string data': `(memory 1) (data "${'abcdefgh'.repeat(N / 8)}")`,
};
const perItem = { 'vtable of 8 ref.func in a global': N / 8 };
console.log('\n## Cost of one item (a module with many, minus the empty module), ns\n');
const rows = [];
let base;
let salt = 1;
for (const [name, fields] of Object.entries(items)) {
  const bytes = load(assemble(`(module ${fields})`, 'item'));
  const c = [], i = [];
  for (let r = 0; r < 25; r++) {
    const b = Buffer.concat([bytes, Buffer.from([0, 4, 1, 0x78, salt & 127, (salt++ >> 7) & 127])]);
    let m;
    c.push(us(() => { m = new WebAssembly.Module(b); }));
    i.push(us(() => new WebAssembly.Instance(m)));
  }
  const now = { c: median(c), i: median(i), size: bytes.length, cm: Math.min(...c), im: Math.min(...i) };
  if (!base) { base = now; rows.push([name + ' (us in total)', f2(now.cm), f2(now.c), f2(now.im), f2(now.i), now.size]); continue; }
  const n = perItem[name] ?? N;
  rows.push([name, f2(((now.cm - base.cm) * 1e3) / n), f2(((now.c - base.c) * 1e3) / n), f2(((now.im - base.im) * 1e3) / n), f2(((now.i - base.i) * 1e3) / n), f2((now.size - base.size) / n)]);
}
table(['', 'compile min', 'compile median', 'instantiate min', 'instantiate median', 'bytes'], rows);
