// Micro-benchmarks: one question per group, several ways to write the same thing.
//   node --liftoff-only --allow-natives-syntax micro.mjs [group...] [--json file]
// Prints the time of one operation (loop overhead removed) and the number of machine
// instructions per operation inside the hot loop.
import { writeFileSync } from 'node:fs';
import { assemble, checkTier, f2, load, machineCode, table, tierOfFlags, time } from './lib.mjs';

const args = process.argv.slice(2);
const jsonAt = args.indexOf('--json');
const jsonFile = jsonAt >= 0 ? args.splice(jsonAt, 2)[1] : null;
const noCode = args.includes('--no-code') && args.splice(args.indexOf('--no-code'), 1);
const wanted = args;

const rep = (k, f) => Array.from({ length: k }, (_, i) => f(i)).join('\n');
const groups = new Map();
// ops: operations per loop iteration. abs: keep the loop overhead in the number.
function add(group, name, b) {
  if (!groups.has(group)) groups.set(group, []);
  groups.get(group).push({ name, ops: 1, fields: '', locals: '', init: '', result: '(local.get $s)', ...b });
}
const S = (expr) => `(local.set $s ${expr})`;
const s = '(local.get $s)', x = '(local.get $x)', y = '(local.get $y)', n = '(local.get $n)';
const k32 = (v) => `(i32.const ${v})`, k64 = (v) => `(i64.const ${v})`;
// $run comes first, so it is always function 0.
const module_ = (b) => `(module
  (func $run (export "run") (param $n i32) (result i32) (local $s i32) (local $x i32) (local $y i32) (local $t i32) ${b.locals}
    (local.set $x (i32.const 7)) (local.set $y (i32.const 3)) ${b.init}
    ${b.whole ?? `(loop $L
      ${b.body}
      (br_if $L (local.tee $n (i32.add (local.get $n) (i32.const -1)))))`}
    ${b.result})
  ${b.fields})`;

add('base', 'empty loop', { body: '', abs: true });

// ---------------------------------------------------------------- loops and locals
for (const k of [1, 2, 4, 8]) {
  const names = Array.from({ length: k }, (_, i) => `$a${i}`);
  const locals = names.map((a) => `(local ${a} i32)`).join(' ');
  const step = names.map((a, i) => `(local.set ${a} (i32.add (local.get ${a}) (i32.xor ${n} ${k32(i + 1)})))`).join('\n');
  const sum = names.slice(1).reduce((e, a) => `(i32.add ${e} (local.get ${a}))`, '(local.get $a0)');
  add('loop-carried', `${k} values, in locals`, { abs: true, locals, body: step, result: sum });
  add('loop-carried', `${k} values, as loop parameters`, {
    abs: true, locals,
    whole: `${names.map((a) => `(local.get ${a})`).join(' ')} (local.get $n)
      (loop $L (param ${'i32 '.repeat(k + 1)}) (local.set $n) ${[...names].reverse().map((a) => `(local.set ${a})`).join(' ')}
        ${step}
        (local.set $n (i32.add ${n} (i32.const -1)))
        ${names.map((a) => `(local.get ${a})`).join(' ')} ${n} ${n} (br_if $L) ${'drop '.repeat(k + 1)})`,
    result: sum,
  });
}
add('loop-carried', '1 value, kept on the operand stack', {
  abs: true,
  whole: `(i32.const 0) (loop $L (param i32) (result i32)
     (i32.xor ${n} (i32.const 1)) (i32.add)
     (br_if $L (local.tee $n (i32.add ${n} (i32.const -1))))) (local.set $s)`,
});

for (const reads of [1, 2, 4, 8]) {
  const use = (get) => rep(reads, (i) => S(`(i32.xor (i32.add ${s} ${get}) ${k32(i + 1)})`));
  add('invariant-reads', `${reads} reads, plain local.get`, { abs: true, body: use(x) });
  add('invariant-reads', `${reads} reads, local.get + local.tee first`, {
    abs: true, body: `(drop (local.tee $x ${x})) ${use(x)}`,
  });
}

add('loop-shape', 'test at the top (block, loop, br_if out, br)', {
  abs: true,
  whole: `(block $E (loop $L (br_if $E (i32.ge_s ${y} ${n})) ${S(`(i32.add ${s} ${y})`)}
     (local.set $y (i32.add ${y} (i32.const 1))) (br $L)))`,
});
add('loop-shape', 'test at the bottom (if, loop, br_if back)', {
  abs: true,
  whole: `(if (i32.lt_s ${y} ${n}) (then (loop $L ${S(`(i32.add ${s} ${y})`)}
     (br_if $L (i32.lt_s (local.tee $y (i32.add ${y} (i32.const 1))) ${n})))))`,
});

add('temporaries', 'nested expression', { ops: 8, body: rep(8, (i) => S(`(i32.add (i32.xor ${s} ${k32(i + 1)}) ${x})`)) });
add('temporaries', 'through a local (set, then get)', {
  ops: 8, body: rep(8, (i) => `(local.set $t (i32.xor ${s} ${k32(i + 1)})) ${S(`(i32.add (local.get $t) ${x})`)}`),
});
add('temporaries', 'through a fresh local each time', {
  ops: 8, locals: rep(8, (i) => `(local $f${i} i32)`),
  body: rep(8, (i) => `(local.set $f${i} (i32.xor ${s} ${k32(i + 1)})) ${S(`(i32.add (local.get $f${i}) ${x})`)}`),
});

for (const k of [4, 8, 12, 16, 24, 32]) {
  add('live-locals', `${k} locals all read and written each iteration`, {
    ops: k, locals: rep(k, (i) => `(local $v${i} i32)`),
    body: rep(k, (i) => `(local.set $v${i} (i32.add (local.get $v${i}) (local.get $v${(i + 1) % k})))`),
    result: '(local.get $v0)',
  });
}

for (const live of [0, 2, 4, 8, 16]) {
  add('call-spills', `${live} locals written before and read after a call`, {
    abs: true, fields: '(func $nop)', locals: rep(live, (i) => `(local $v${i} i32)`),
    body: rep(live, (i) => `(local.set $v${i} (i32.add ${n} ${k32(i)}))`) + '(call $nop)' +
      rep(live, (i) => S(`(i32.add ${s} (local.get $v${i}))`)),
  });
}

// ---------------------------------------------------------------- frames
for (const [kind, type] of [['i32', 'i32'], ['i64', 'i64'], ['f64', 'f64'], ['anyref', 'anyref']]) {
  for (const count of kind === 'i32' ? [0, 1, 4, 12, 13, 16, 32] : [1, 4, 12, 16]) {
    add('unused-locals', `${count} x ${kind}`, {
      ops: 1, fields: `(func $callee ${rep(count, () => `(local ${type})`)})`, body: '(call $callee)',
    });
  }
}
for (const gc of [false, true]) {
  const t = gc ? '(type $dummy (struct (field i32)))' : '';
  for (const p of [0, 1, 2, 4, 6, 7, 8, 10, 12]) {
    const params = rep(p, () => '(param i32)');
    const sum = Array.from({ length: p }, (_, i) => `(local.get ${i})`).reduce((a, b) => (a ? `(i32.add ${a} ${b})` : b), '') || '(i32.const 1)';
    add('call-params', `${gc ? 'GC module' : 'plain module'}, ${p} parameters`, {
      fields: `${t}(func $callee ${params} (result i32) ${sum})`,
      body: S(`(i32.add ${s} (call $callee ${rep(p, (i) => (i % 2 ? x : y))}))`),
    });
  }
}
add('inlining', 'getter: call', {
  fields: '(type $P (struct (field (mut i32)))) (func $get (param (ref $P)) (result i32) (struct.get $P 0 (local.get 0)))',
  locals: '(local $p (ref $P))', init: '(local.set $p (struct.new $P (i32.const 3)))', ops: 4,
  body: rep(4, () => S(`(i32.add ${s} (call $get (local.get $p)))`)),
});
add('inlining', 'getter: inlined', {
  fields: '(type $P (struct (field (mut i32))))',
  locals: '(local $p (ref $P))', init: '(local.set $p (struct.new $P (i32.const 3)))', ops: 4,
  body: rep(4, () => S(`(i32.add ${s} (struct.get $P 0 (local.get $p)))`)),
});

// ---------------------------------------------------------------- indirect calls
const sig = '(type $sig (func (param i32) (result i32)))';
const funcs = (k) => rep(k, (i) => `(func $f${i} (type $sig) (i32.add (local.get 0) ${k32(i)}))`);
const names = (k) => rep(k, (i) => `$f${i} `);
for (const targets of [1, 2, 4, 5, 8]) {
  const pick = `(i32.and ${n} ${k32(8 - 1)})`;
  const list = Array.from({ length: 8 }, (_, i) => `$f${i % targets}`);
  add('indirect', `call_ref, ${targets} targets`, {
    fields: `(type $dummy (struct)) ${sig} ${funcs(targets)} (type $V (array (ref $sig))) (elem declare func ${names(targets)})`,
    locals: '(local $v (ref $V))', init: `(local.set $v (array.new_fixed $V 8 ${list.map((f) => `(ref.func ${f})`).join(' ')}))`,
    body: S(`(call_ref $sig ${s} (array.get $V (local.get $v) ${pick}))`),
  });
  for (const [label, tbl, op] of [
    ['funcref table', `(table 8 8 funcref) (elem (i32.const 0) func ${list.join(' ')})`, 'call_indirect'],
    ['typed table, no null', `(table 8 8 (ref $sig) (ref.func $f0)) (elem (i32.const 0) (ref $sig) ${list.map((f) => `(ref.func ${f})`).join(' ')})`, 'call_indirect'],
  ]) {
    if (label !== 'funcref table' && targets !== 1 && targets !== 8) continue;
    add('indirect', `call_indirect, ${label}, ${targets} targets`, {
      fields: `(type $dummy (struct)) ${sig} ${funcs(targets)} (type $V (array i32)) ${tbl}`,
      locals: '(local $v (ref $V))', init: `(local.set $v (array.new_fixed $V 8 ${rep(8, (i) => k32(i))}))`,
      body: S(`(${op} (type $sig) ${s} (array.get $V (local.get $v) ${pick}))`),
    });
  }
}
add('indirect', 'direct call (same loop)', {
  fields: `(type $dummy (struct)) ${sig} ${funcs(1)} (type $V (array i32))`,
  locals: '(local $v (ref $V))', init: `(local.set $v (array.new_fixed $V 8 ${rep(8, (i) => k32(i))}))`,
  body: S(`(call $f0 (i32.add ${s} (array.get $V (local.get $v) (i32.and ${n} (i32.const 7)))))`),
});
add('indirect', 'ref.func each time', {
  fields: `(type $dummy (struct)) ${sig} ${funcs(1)} (elem declare func $f0)`,
  body: `(drop (ref.func $f0)) ${S(`(i32.add ${s} (i32.const 1))`)}`,
});
add('tail', 'call in a loop, 100 deep', {
  ops: 100, fields: `(type $dummy (struct)) (func $down (param i32) (result i32) (if (result i32) (local.get 0) (then (call $down (i32.add (local.get 0) (i32.const -1)))) (else (i32.const 1))))`,
  body: S(`(i32.add ${s} (call $down (i32.const 99)))`),
});
add('tail', 'return_call, 100 deep', {
  ops: 100, fields: `(type $dummy (struct)) (func $down (param i32) (result i32) (if (local.get 0) (then (return_call $down (i32.add (local.get 0) (i32.const -1))))) (i32.const 1))`,
  body: S(`(i32.add ${s} (call $down (i32.const 99)))`),
});
add('tail', 'loop, 100 iterations', {
  ops: 100, fields: `(type $dummy (struct)) (func $down (param i32) (result i32) (loop $l (br_if $l (local.tee 0 (i32.add (local.get 0) (i32.const -1))))) (i32.const 1))`,
  body: S(`(i32.add ${s} (call $down (i32.const 99)))`),
});

// ---------------------------------------------------------------- conditions
const inc = S(`(i32.add ${s} (i32.const 1))`);
const cond = (name, c, extra = {}) => add('branch-on', name, { ops: 8, ...extra, body: rep(8, (i) => `(if ${c(i)} (then ${inc}))`) });
const L64 = { locals: '(local $a i64) (local $b i64) (local $d f64) (local $e f64)', init: '(local.set $a (i64.const 5)) (local.set $b (i64.const 9)) (local.set $d (f64.const 5)) (local.set $e (f64.const 9))' };
cond('i32.lt_s + if', () => `(i32.lt_s ${y} ${x})`);
cond('i32.lt_s with a constant + if', () => `(i32.lt_s ${y} (i32.const 7))`);
cond('i32.eqz + if', () => `(i32.eqz (i32.const 0))`.replace('(i32.const 0)', `(i32.and ${n} (i32.const 0))`));
cond('boolean in a local, then i32.eqz twice + if', () => `(i32.eqz (i32.eqz (i32.lt_s ${y} ${x})))`);
cond('i32.lt_s, i32.eqz + if/else swapped', () => `(i32.eqz (i32.ge_s ${y} ${x}))`);
cond('i64.lt_s + if', () => '(i64.lt_s (local.get $a) (local.get $b))', L64);
cond('i64.lt_s, i32.eqz + if', () => '(i32.eqz (i64.ge_s (local.get $a) (local.get $b)))', L64);
cond('f64.lt + if', () => '(f64.lt (local.get $d) (local.get $e))', L64);
const G = { fields: '(type $P (struct (field (mut i32))))', locals: '(local $p (ref null $P)) (local $q (ref null $P))', init: '(local.set $p (struct.new $P (i32.const 1))) (local.set $q (local.get $p))' };
cond('ref.is_null + if', () => '(i32.eqz (ref.is_null (local.get $p)))', G);
cond('ref.eq + if', () => '(ref.eq (local.get $p) (local.get $q))', G);
add('branch-on', 'br_on_null', { ...G, ops: 8, body: rep(8, () => `(block $z (drop (br_on_null $z (local.get $p))) ${inc})`) });

add('bool-value', 'compare, used as a number', { ops: 8, body: rep(8, (i) => S(`(i32.add ${s} (i32.lt_s ${s} ${x}))`)) });
add('bool-value', 'if/else pushing 1 or 0', { ops: 8, body: rep(8, (i) => S(`(i32.add ${s} (if (result i32) (i32.lt_s ${s} ${x}) (then (i32.const 1)) (else (i32.const 0))))`)) });

const rnd = '(local.set $t (i32.xor (local.get $t) (i32.shl (local.get $t) (i32.const 13)))) (local.set $t (i32.xor (local.get $t) (i32.shr_u (local.get $t) (i32.const 17)))) (local.set $t (i32.xor (local.get $t) (i32.shl (local.get $t) (i32.const 5))))';
for (const [label, prep] of [['predictable', `(local.set $t ${n})`], ['random', `(if (i32.eqz (local.get $t)) (then (local.set $t (i32.const 1)))) ${rnd}`]]) {
  const v = label === 'random' ? '(i32.and (local.get $t) (i32.const 1023))' : '(i32.and (local.get $t) (i32.const 0))';
  add('max', `${label}: select`, { abs: true, body: `${prep} (local.set $y ${v}) ${S(`(i32.add ${s} (select ${y} (i32.const 512) (i32.gt_s ${y} (i32.const 512))))`)}` });
  add('max', `${label}: if/else`, { abs: true, body: `${prep} (local.set $y ${v}) ${S(`(i32.add ${s} (if (result i32) (i32.gt_s ${y} (i32.const 512)) (then ${y}) (else (i32.const 512))))`)}` });
}
add('block-value', 'value through the block result', { ops: 8, body: rep(8, (i) => S(`(i32.add ${s} (block $b (result i32) (br_if $b (i32.const 5) (i32.eq ${x} (i32.const 7))) drop (i32.const 9)))`)) });
add('block-value', 'value through a local', { ops: 8, body: rep(8, (i) => `(block $b (local.set $t (i32.const 5)) (br_if $b (i32.eq ${x} (i32.const 7))) (local.set $t (i32.const 9))) ${S(`(i32.add ${s} (local.get $t))`)}`) });

for (const cases of [4, 16, 64]) {
  const idx = `(local.set $t (i32.rem_u (i32.mul ${n} (i32.const 7)) ${k32(cases)}))`.replace('rem_u', 'and').replace(k32(cases), k32(cases - 1));
  const blocks = (inner) => rep(cases, (i) => `(block $c${cases - 1 - i}`) + inner + rep(cases, (i) => `) ${S(`(i32.add ${s} ${k32(i * 3)})`)} (br $end)`);
  add('switch', `${cases} cases, br_table`, { abs: true, body: `${idx} (block $end ${blocks(`(br_table ${rep(cases, (i) => `$c${i}`)} $end (local.get $t))`)})` });
  if (cases <= 16) add('switch', `${cases} cases, compare chain`, { abs: true, body: `${idx} (block $end ${rep(cases, (i) => `(if (i32.eq (local.get $t) ${k32(i)}) (then ${S(`(i32.add ${s} ${k32(i * 3)})`)} (br $end)))`)})` });
  add('switch', `${cases} cases, first case always, br_table`, { abs: true, body: `(local.set $t (i32.and ${n} (i32.const 0))) (block $end ${blocks(`(br_table ${rep(cases, (i) => `$c${i}`)} $end (local.get $t))`)})` });
  if (cases <= 16) add('switch', `${cases} cases, first case always, compare chain`, { abs: true, body: `(local.set $t (i32.and ${n} (i32.const 0))) (block $end ${rep(cases, (i) => `(if (i32.eq (local.get $t) ${k32(i)}) (then ${S(`(i32.add ${s} ${k32(i * 3)})`)} (br $end)))`)})` });
}

// ---------------------------------------------------------------- arithmetic
const A = (name, e, extra = {}) => add('arith', name, { ops: 8, ...extra, body: rep(8, (i) => (extra.stmt ? e(i) : S(e(i)))) });
A('i32.add constant', () => `(i32.add ${s} (i32.const 5))`);
A('i32.add constant on the left', () => `(i32.add (i32.const 5) ${s})`);
A('i32.sub constant', () => `(i32.sub ${s} (i32.const 5))`);
A('i32.add negated constant', () => `(i32.add ${s} (i32.const -5))`);
A('i32.add local', () => `(i32.add ${s} ${y})`);
A('i32.xor big constant', () => `(i32.xor ${s} (i32.const 0x12345678))`);
A('i32.mul local', () => `(i32.mul ${s} ${y})`);
A('i32.mul constant 31', () => `(i32.mul ${s} (i32.const 31))`);
A('x*31 as (x<<5)-x', () => `(i32.sub (i32.shl ${s} (i32.const 5)) ${s})`);
A('i32.mul constant 8', () => `(i32.mul ${s} (i32.const 8))`);
A('x*8 as x<<3', () => `(i32.shl ${s} (i32.const 3))`);
A('i32.shl by a local', () => `(i32.shl ${s} ${y})`);
A('i32.rotl constant', () => `(i32.rotl ${s} (i32.const 5))`);
A('rotl as shl | shr_u', () => `(i32.or (i32.shl ${s} (i32.const 5)) (i32.shr_u ${s} (i32.const 27)))`);
A('i32.clz', () => `(i32.clz ${s})`);
A('i32.popcnt', () => `(i32.popcnt ${s})`);
A('i32.extend8_s', () => `(i32.extend8_s (i32.add ${s} (i32.const 5)))`);
A('shl 24, shr_s 24', () => `(i32.shr_s (i32.shl (i32.add ${s} (i32.const 5)) (i32.const 24)) (i32.const 24))`);
const D = (name, e, extra = {}) => add('divide', name, { ops: 4, locals: '(local $a i64) (local $b i64) (local $c i64) (local $d i64)', init: '(local.set $s (i32.const 2000000011)) (local.set $a (i64.const 2000000011)) (local.set $b (i64.const 10))', ...extra, body: rep(4, (i) => S(`(i32.xor (i32.add ${e(i)} ${n}) (i32.const 0x77777777))`)) });
D('(xor and add only)', () => s);
D('i32.div_s by the constant 10', () => `(i32.div_s ${s} (i32.const 10))`);
D('x/10 by i64 multiply and shift', () => `(i32.add (i32.wrap_i64 (i64.shr_s (i64.mul (i64.extend_i32_s ${s}) (i64.const 0x66666667)) (i64.const 34))) (i32.shr_u ${s} (i32.const 31)))`);
D('i32.rem_s by the constant 10', () => `(i32.rem_s ${s} (i32.const 10))`);
D('x%10 by multiply, shift, x*10, subtract', () => `(i32.sub ${s} (i32.mul (i32.const 10) (local.tee $t (i32.add (i32.wrap_i64 (i64.shr_s (i64.mul (i64.extend_i32_s ${s}) (i64.const 0x66666667)) (i64.const 34))) (i32.shr_u ${s} (i32.const 31))))))`);
D('i32.div_s by a local', () => `(i32.div_s ${s} ${x})`);
D('Java int / by a local: test 0, test -1', () => `(block $r (result i32) (if (i32.eqz ${x}) (then (unreachable))) (if (i32.eq ${x} (i32.const -1)) (then (br $r (i32.sub (i32.const 0) ${s})))) (i32.div_s ${s} ${x}))`);
D('Java int / by a local: test 0, i64.div_s', () => `(block $r (result i32) (if (i32.eqz ${x}) (then (unreachable))) (i32.wrap_i64 (i64.div_s (i64.extend_i32_s ${s}) (i64.extend_i32_s ${x}))))`);
D('i32.div_s by the constant 8', () => `(i32.div_s ${s} (i32.const 8))`);
D('x/8 as (x + (x>>31>>>29)) >> 3', () => `(i32.shr_s (i32.add ${s} (i32.shr_u (i32.shr_s ${s} (i32.const 31)) (i32.const 29))) (i32.const 3))`);
D('i32.rem_u by the constant 16', () => `(i32.rem_u ${s} (i32.const 16))`);
D('x & 15', () => `(i32.and ${s} (i32.const 15))`);
D('i64.div_s by the constant 10', () => `(i32.wrap_i64 (i64.div_s (i64.extend_i32_s ${s}) (i64.const 10)))`);
D('i64.div_s by a local', () => `(i32.wrap_i64 (i64.div_s (i64.extend_i32_s ${s}) (local.get $b)))`);
D('i64 multiply high, from four multiplies', () => `(i32.wrap_i64 (block (result i64)
   (local.set $c (i64.extend_i32_u ${s})) (local.set $d (i64.shr_s (local.get $a) (i64.const 32)))
   (local.set $b (i64.add (i64.mul (local.get $d) (i64.const 0x9E3779B9)) (i64.shr_u (i64.mul (local.get $c) (i64.const 0x9E3779B9)) (i64.const 32))))
   (i64.add (i64.add (i64.mul (local.get $d) (i64.const 0x7F4A7C15)) (i64.shr_s (local.get $b) (i64.const 32)))
     (i64.shr_s (i64.add (i64.mul (local.get $c) (i64.const 0x7F4A7C15)) (i64.and (local.get $b) (i64.const 0xffffffff))) (i64.const 32)))))`);
const W = (name, e) => add('i64', name, { ops: 8, locals: '(local $a i64) (local $b i64)', init: '(local.set $a (i64.const 3)) (local.set $b (i64.const 3))', body: rep(8, () => `(local.set $a ${e})`), result: '(i32.wrap_i64 (local.get $a))' });
W('i64.add constant', '(i64.add (local.get $a) (i64.const 5))');
W('i64.add 40-bit constant', '(i64.add (local.get $a) (i64.const 0x1234567890))');
W('i64.mul local', '(i64.mul (local.get $a) (local.get $b))');
W('i32 add kept in an i64', '(i64.extend_i32_s (i32.wrap_i64 (i64.add (local.get $a) (i64.const 5))))');

const F = (name, e, extra = {}) => add('f64', name, { ops: 8, locals: '(local $d f64) (local $e f64)', init: '(local.set $e (f64.const 1.0000001)) (local.set $d (f64.const 3))', body: rep(8, () => `(local.set $d ${e})`), result: '(i32.trunc_sat_f64_s (local.get $d))', ...extra });
F('f64.add local', '(f64.add (local.get $d) (local.get $e))');
F('f64.add constant', '(f64.add (local.get $d) (f64.const 1.0000001))');
F('f64.add 1.0', '(f64.add (local.get $d) (f64.const 1))');
F('f64.mul local', '(f64.mul (local.get $d) (local.get $e))');
F('f64.div local', '(f64.div (local.get $d) (local.get $e))');
F('f64.sqrt', '(f64.sqrt (local.get $d))');
F('f64.max', '(f64.max (local.get $d) (local.get $e))');
F('f64.floor', '(f64.floor (local.get $d))');
F('f64.abs', '(f64.abs (local.get $d))');
F('f64.copysign', '(f64.copysign (local.get $d) (local.get $e))');
F('to i32 and back, trunc_sat', '(f64.convert_i32_s (i32.trunc_sat_f64_s (local.get $d)))');
F('to i32 and back, trapping trunc', '(f64.convert_i32_s (i32.trunc_f64_s (local.get $d)))');
F('to i64 and back, trunc_sat', '(f64.convert_i64_s (i64.trunc_sat_f64_s (local.get $d)))');
F('reinterpret to i64 and back', '(f64.reinterpret_i64 (i64.reinterpret_f64 (local.get $d)))');

// ---------------------------------------------------------------- globals
const GL = (name, field, get, set) => {
  add('globals', name + ', read', { ops: 8, fields: field, body: rep(8, () => S(`(i32.add ${s} ${get})`)) });
  if (set) add('globals', name + ', read and write', { ops: 8, fields: field, body: rep(8, () => set(`(i32.add ${get} (i32.const 1))`)), result: get });
};
GL('i32 mutable', '(global $g (mut i32) (i32.const 1))', '(global.get $g)', (v) => `(global.set $g ${v})`);
GL('i32 immutable', '(global $g i32 (i32.const 1))', '(global.get $g)');
GL('i32 constant instead', '', '(i32.const 1)');
GL('field of a struct held in a global', '(type $P (struct (field (mut i32)))) (global $g (ref $P) (struct.new $P (i32.const 1)))', '(struct.get $P 0 (global.get $g))', (v) => `(struct.set $P 0 (global.get $g) ${v})`);
GL('i32 in linear memory, fixed address', '(memory 1) (data (i32.const 64) "\\03")', '(i32.load (i32.const 64))', (v) => `(i32.store (i32.const 64) ${v})`);
GL('i32 local', '', x, (v) => `(local.set $x ${v.replaceAll('undefined', '')})`);
add('globals', 'reference, read', { ops: 8, fields: '(type $P (struct)) (global $g (mut (ref null $P)) (struct.new $P))', body: rep(8, () => '(drop (global.get $g))') });
add('globals', 'reference, write', { ops: 8, fields: '(type $P (struct)) (global $g (mut (ref null $P)) (struct.new $P))', locals: '(local $p (ref null $P))', init: '(local.set $p (struct.new $P))', body: rep(8, () => '(global.set $g (local.get $p))') });
add('globals', 'ref.null', { ops: 8, fields: '(type $P (struct))', body: rep(8, () => '(drop (ref.null $P))') });

// ---------------------------------------------------------------- fields
const PT = `(type $P (sub (struct (field $a (mut i32)) (field $b (mut i64)) (field $c (mut f64)) (field $i8 (mut i8)) (field $r (mut (ref null $P))) (field $im i32))))
  (tag $npe) (func $throwNpe (throw $npe))`;
const PL = { fields: PT, locals: '(local $p (ref null $P)) (local $q (ref $P))', init: '(local.set $q (struct.new $P (i32.const 1) (i64.const 1) (f64.const 1) (i32.const 1) (ref.null $P) (i32.const 1))) (local.set $p (local.get $q)) (struct.set $P $r (local.get $q) (local.get $q))' };
const FG = (name, e, extra) => add('fields', name, { ...PL, ops: 8, body: rep(8, () => S(`(i32.add ${s} ${e})`)), ...extra });
FG('get i32, non-null type', '(struct.get $P $a (local.get $q))');
FG('get i32, nullable type (engine checks)', '(struct.get $P $a (local.get $p))');
FG('get i32 after ref.as_non_null', '(struct.get $P $a (ref.as_non_null (local.get $p)))');
FG('get i8 signed', '(struct.get_s $P $i8 (local.get $q))');
FG('get reference, then i32', '(struct.get $P $a (struct.get $P $r (local.get $q)))');
FG('NPE test: ref.is_null, if, call', '(block (result i32) (if (ref.is_null (local.get $p)) (then (call $throwNpe))) (struct.get $P $a (local.get $p)))');
FG('NPE test: br_on_null to one shared throw', '(struct.get $P $a (br_on_null $npe (local.get $p)))', {
  whole: `(block $done (block $npe (loop $L ${rep(8, () => S(`(i32.add ${s} (struct.get $P $a (br_on_null $npe (local.get $p))))`))} (br_if $L (local.tee $n (i32.add ${n} (i32.const -1))))) (br $done)) (call $throwNpe))`,
});
FG('NPE test: once, then a non-null local', '', { body: `(block $ok (result (ref $P)) (br_on_non_null $ok (local.get $p)) (call $throwNpe) (unreachable)) (local.set $q) ${rep(8, () => S(`(i32.add ${s} (struct.get $P $a (local.get $q)))`))}` });
const FS = (name, st) => add('fields', name, { ...PL, ops: 8, body: rep(8, () => st) });
FS('set i32', `(struct.set $P $a (local.get $q) ${n})`);
FS('set reference (young into young)', '(struct.set $P $r (local.get $q) (local.get $q))');
FS('set reference to null', '(struct.set $P $r (local.get $q) (ref.null $P))');

// ---------------------------------------------------------------- arrays and memory
const types = { i8: ['i8', 'get_u'], i16: ['i16', 'get_u'], i32: ['i32', 'get'] };
const idx7 = (i) => `(i32.add (i32.and ${n} (i32.const 63)) ${k32(i)})`;
for (const [k, [t, get]] of Object.entries(types)) {
  const c = { fields: `(type $A (array (mut ${t}))) (tag $oob) (func $throwOob (param i32 i32) (throw $oob))`, locals: '(local $p (ref $A)) (local $len i32)', init: '(local.set $p (array.new $A (i32.const 3) (i32.const 128))) (local.set $len (array.len (local.get $p)))', ops: 8 };
  add('arrays', `${k}[] get`, { ...c, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => S(`(i32.add ${s} (array.${get} $A (local.get $p) (i32.add (local.get $t) ${k32(i)})))`))}` });
  if (k !== 'i32') continue;
  add('arrays', `${k}[] get, own check first (array.len, ge_u, if, call)`, { ...c, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(local.set $y (i32.add (local.get $t) ${k32(i)})) (if (i32.ge_u ${y} (array.len (local.get $p))) (then (call $throwOob ${y} (i32.const 0)))) ${S(`(i32.add ${s} (array.get $A (local.get $p) ${y}))`)}`)}` });
  add('arrays', `${k}[] get, own check against a length in a local`, { ...c, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(local.set $y (i32.add (local.get $t) ${k32(i)})) (if (i32.ge_u ${y} (local.get $len)) (then (call $throwOob ${y} (i32.const 0)))) ${S(`(i32.add ${s} (array.get $A (local.get $p) ${y}))`)}`)}` });
  add('arrays', `${k}[] get, own check, br_if to a shared throw`, { ...c, whole: `(block $done (block $bad (loop $L (local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(br_if $bad (i32.ge_u (local.tee $y (i32.add (local.get $t) ${k32(i)})) (array.len (local.get $p)))) ${S(`(i32.add ${s} (array.get $A (local.get $p) ${y}))`)}`)} (br_if $L (local.tee $n (i32.add ${n} (i32.const -1))))) (br $done)) (call $throwOob ${y} (i32.const 0)))` });
  add('arrays', `${k}[] set`, { ...c, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(array.set $A (local.get $p) (i32.add (local.get $t) ${k32(i)}) ${n})`)}` });
  add('arrays', 'array.len', { ...c, body: rep(8, () => S(`(i32.add ${s} (array.len (local.get $p)))`)) });
}
add('arrays', 'reference[] get', { fields: '(type $P (struct (field i32))) (type $A (array (mut (ref null $P))))', locals: '(local $p (ref $A)) (local $q (ref null $P))', init: '(local.set $p (array.new $A (struct.new $P (i32.const 1)) (i32.const 128)))', ops: 8, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(local.set $q (array.get $A (local.get $p) (i32.add (local.get $t) ${k32(i)})))`)}` });
add('arrays', 'reference[] set', { fields: '(type $P (struct (field i32))) (type $A (array (mut (ref null $P))))', locals: '(local $p (ref $A)) (local $q (ref null $P))', init: '(local.set $q (struct.new $P (i32.const 1))) (local.set $p (array.new $A (local.get $q) (i32.const 128)))', ops: 8, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(array.set $A (local.get $p) (i32.add (local.get $t) ${k32(i)}) (local.get $q))`)}` });
add('arrays', 'linear memory i32.load', { fields: '(memory 1) (data (i32.const 0) "' + '\\03\\00\\00\\00'.repeat(1024) + '")', ops: 8, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => S(`(i32.add ${s} (i32.load (i32.shl (i32.add (local.get $t) ${k32(i)}) (i32.const 2))))`))}` });
add('arrays', 'linear memory i32.load, constant part in the offset', { fields: '(memory 1) (data (i32.const 0) "' + '\\03\\00\\00\\00'.repeat(1024) + '")', ops: 8, body: `(local.set $t (i32.shl (i32.and ${n} (i32.const 63)) (i32.const 2))) ${rep(8, (i) => S(`(i32.add ${s} (i32.load offset=${i * 4} (local.get $t)))`))}` });
add('arrays', 'linear memory i32.store', { fields: '(memory 1) (data (i32.const 0) "' + '\\03\\00\\00\\00'.repeat(1024) + '")', ops: 8, body: `(local.set $t (i32.and ${n} (i32.const 63))) ${rep(8, (i) => `(i32.store (i32.shl (i32.add (local.get $t) ${k32(i)}) (i32.const 2)) ${n})`)}` });

// ---------------------------------------------------------------- allocation
for (const k of [0, 1, 2, 4, 8, 16]) {
  const c = { fields: `(type $P (struct ${rep(k, () => '(field (mut i32))')}))`, locals: '(local $p (ref null $P))' };
  add('struct-new', `${k} fields, struct.new_default`, { ...c, body: '(local.set $p (struct.new_default $P))' });
  add('struct-new', `${k} fields, struct.new`, { ...c, body: `(local.set $p (struct.new $P ${rep(k, () => n)}))` });
  if (k === 8) add('struct-new', '8 fields, struct.new_default, then 8 x struct.set', { ...c, body: `(local.set $p (struct.new_default $P)) ${rep(k, (i) => `(struct.set $P ${i} (local.get $p) ${n})`)}` });
}
for (const len of [0, 4, 16, 64, 256, 1024]) {
  const c = { fields: '(type $A (array (mut i32))) (type $B (array (mut i16)))', locals: '(local $p (ref null $A)) (local $b (ref null $B))', ms: 8 };
  add('array-new', `array.new_default i32[${len}]`, { ...c, body: `(local.set $p (array.new_default $A ${k32(len)}))` });
  if (len && len <= 64) add('array-new', `array.new_fixed i32[${len}]`, { ...c, body: `(local.set $p (array.new_fixed $A ${len} ${rep(len, (i) => k32(i))}))` });
  if (len) add('array-new', `array.new_data i32[${len}]`, { ...c, fields: c.fields + `(data $d "${'abcd'.repeat(len)}")`, body: `(local.set $p (array.new_data $A $d (i32.const 0) ${k32(len)}))` });
}
for (const len of [0, 4, 16, 64, 256, 1024]) {
  const c = { fields: '(type $A (array (mut i32)))', locals: '(local $p (ref $A)) (local $q (ref $A)) (local $i i32)', init: '(local.set $p (array.new_default $A (i32.const 1024))) (local.set $q (array.new_default $A (i32.const 1024)))' };
  add('array-copy', `array.copy, ${len} ints`, { ...c, body: `(array.copy $A $A (local.get $p) (i32.const 0) (local.get $q) (i32.const 0) ${k32(len)})` });
  if (len) add('array-copy', `loop, ${len} ints`, { ...c, body: `(local.set $i (i32.const 0)) (loop $c (array.set $A (local.get $p) (local.get $i) (array.get $A (local.get $q) (local.get $i))) (br_if $c (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) ${k32(len)})))` });
  add('array-fill', `array.fill, ${len} ints`, { ...c, body: `(array.fill $A (local.get $p) (i32.const 0) ${n} ${k32(len)})` });
  if (len) add('array-fill', `loop, ${len} ints`, { ...c, body: `(local.set $i (i32.const 0)) (loop $c (array.set $A (local.get $p) (local.get $i) ${n}) (br_if $c (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) ${k32(len)})))` });
}

// ---------------------------------------------------------------- casts
const chain = 8;
const castTypes = `(rec ${rep(chain + 1, (i) => `(type $C${i} (sub ${i ? `$C${i - 1}` : ''} (struct ${rep(i + 1, () => '(field i32)')})))`)} (type $F (sub final $C0 (struct (field i32) (field i64)))) )`;
const mk = (i) => `(struct.new $C${i} ${rep(i + 1, () => '(i32.const 1)')})`;
const castInit = (what) => ({ fields: castTypes, locals: `(local $o (ref null $C0)) (local $e eqref) (local $a anyref) ${rep(chain + 1, (i) => `(local $c${i} (ref null $C${i}))`)} (local $f (ref null $F))`, init: `(local.set $o ${what}) (local.set $a (local.get $o)) (local.set $e (local.get $o))`, ops: 4 });
const C = (name, what, st) => add('casts', name, { ...castInit(what), body: rep(4, () => st) });
const fin = '(struct.new $F (i32.const 1) (i64.const 2))';
C('ref.cast to a final type', fin, '(local.set $f (ref.cast (ref $F) (local.get $o)))');
C('ref.cast to a final type, source anyref', fin, '(local.set $f (ref.cast (ref $F) (local.get $a)))');
C('ref.cast null to a final type', fin, '(local.set $f (ref.cast (ref null $F) (local.get $o)))');
C('ref.cast from a non-null source to a final type', fin, '(local.set $f (ref.cast (ref $F) (ref.as_non_null (local.get $o))))');
for (const d of [1, 2, 3, 6]) C(`ref.cast to an open type at depth ${d}, exact class`, mk(d), `(local.set $c${d} (ref.cast (ref $C${d}) (local.get $o)))`);
for (const d of [1, 2, 3, 6]) C(`ref.cast to an open type at depth ${d}, subclass`, mk(d + 2), `(local.set $c${d} (ref.cast (ref $C${d}) (local.get $o)))`);
C('ref.cast to an open type at depth 2, subclass, source anyref', mk(4), '(local.set $c2 (ref.cast (ref $C2) (local.get $a)))');
C('ref.test + if', fin, `(if (ref.test (ref $F) (local.get $o)) (then ${inc}))`);
C('br_on_cast', fin, `(block $no (block $yes (result (ref $F)) (drop (br_on_cast $yes (ref null $C0) (ref $F) (local.get $o))) (br $no)) (local.set $f) ${inc})`);
C('br_on_cast_fail', fin, `(block $no (result (ref null $C0)) (local.set $f (br_on_cast_fail $no (ref null $C0) (ref $F) (local.get $o))) ${inc} (ref.null $C0)) drop`);
C('ref.test + if, then ref.cast', fin, `(if (ref.test (ref $F) (local.get $o)) (then (local.set $f (ref.cast (ref $F) (local.get $o))) ${inc}))`);
C('class number in a field, compare + if', fin, `(if (i32.eq (struct.get $C0 0 (local.get $o)) (i32.const 1)) (then ${inc}))`);

// ---------------------------------------------------------------- exceptions
const EX = '(tag $e (param i32)) (func $nop (param i32)) (func $thrower (param i32) (throw $e (local.get 0)))';
add('exceptions', 'plain call', { fields: EX, body: `(call $nop ${n}) ${inc}` });
add('exceptions', 'call inside try_table', { fields: EX, body: `(block $h (result i32) (try_table (catch $e $h) (call $nop ${n})) (i32.const 1)) (local.set $t) ${inc}` });
add('exceptions', 'call inside try (older form)', { fields: EX, body: `try (call $nop ${n}) catch $e local.set $t end ${inc}` });
add('exceptions', 'throw in a callee, try_table catch', { fields: EX, body: `(block $h (result i32) (try_table (catch $e $h) (call $thrower ${n})) (i32.const 1)) (local.set $t) ${inc}` });
add('exceptions', 'throw in a callee, older catch', { fields: EX, body: `try (call $thrower ${n}) catch $e local.set $t end ${inc}` });
add('exceptions', 'throw in the same function, try_table catch', { fields: EX, body: `(block $h (result i32) (try_table (catch $e $h) (throw $e ${n})) (i32.const 1)) (local.set $t) ${inc}` });
add('exceptions', 'throw caught by catch_all_ref', { fields: EX, body: `(block $h (result exnref) (try_table (catch_all_ref $h) (call $thrower ${n})) (ref.null exn)) drop ${inc}` });
add('exceptions', 'error code returned and tested instead', { fields: '(func $code (param i32) (result i32) (i32.const 1))', body: `(if (call $code ${n}) (then ${inc}))` });

// ---------------------------------------------------------------- SIMD, linear memory only
const mem = `(memory 1) (data (i32.const 0) "${'\\03\\00\\00\\00'.repeat(1024)}")`;
add('simd', 'sum of 1024 ints, scalar', { fields: mem, locals: '(local $i i32)', body: `(local.set $i (i32.const 0)) (loop $c ${S(`(i32.add ${s} (i32.load (local.get $i)))`)} (br_if $c (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 4))) (i32.const 4096))))` });
add('simd', 'sum of 1024 ints, i32x4', { fields: mem, locals: '(local $i i32) (local $v v128)', body: `(local.set $i (i32.const 0)) (loop $c (local.set $v (i32x4.add (local.get $v) (v128.load (local.get $i)))) (br_if $c (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 16))) (i32.const 4096)))) ${S(`(i32.add ${s} (i32x4.extract_lane 0 (local.get $v)))`)}` });
add('simd', 'find a byte in 1024, scalar', { fields: mem, locals: '(local $i i32)', body: `(local.set $i (i32.const 0)) (loop $c (if (i32.eq (i32.load8_u (local.get $i)) (i32.const 7)) (then ${inc})) (br_if $c (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const 1024)))) ` });
add('simd', 'find a byte in 1024, i8x16', { fields: mem, locals: '(local $i i32)', body: `(local.set $i (i32.const 0)) (loop $c (if (v128.any_true (i8x16.eq (v128.load (local.get $i)) (v128.const i8x16 7 7 7 7 7 7 7 7 7 7 7 7 7 7 7 7))) (then ${inc})) (br_if $c (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 16))) (i32.const 1024)))) ` });

// ================================================================ run
// Instructions between the target of the last backward jump and that jump.
function hotCount(file, index) {
  const all = machineCode(file, index, process.execArgv.filter((a) => a !== '--allow-natives-syntax'));
  // Rarely run parts (stack check, traps) are placed after the return.
  const end = all.findIndex((c) => c.text.startsWith('ret'));
  const code = all.slice(0, end < 0 ? undefined : end);
  let best = null;
  for (const c of code) {
    const m = /^(b|b\.\w+|cbnz|cbz|tbnz|tbz|jmp|j\w+)\b.*#-0x([0-9a-f]+)/.exec(c.text);
    if (!m) continue;
    const to = c.pc - parseInt(m[2], 16);
    if (to < 0x10) continue;
    const inside = code.filter((d) => d.pc >= to && d.pc <= c.pc).length;
    if (!best || inside > best) best = inside;
  }
  return best;
}
const tier = tierOfFlags();
const out = [];
let base = null, baseHot = null;
for (const [group, list] of groups) {
  if (wanted.length && !wanted.includes(group) && group !== 'base') continue;
  const rows = [];
  for (const b of list) {
    const wat = module_(b);
    const file = assemble(wat, group);
    let r;
    try {
      const inst = new WebAssembly.Instance(new WebAssembly.Module(load(file)));
      const f = inst.exports.run;
      r = time(f, { ms: 6, runs: 15 });
      checkTier(f, tier, b.name);
    } catch (e) {
      rows.push([b.name, 'failed', String(e.message).slice(0, 90), '']);
      out.push({ group, name: b.name, error: String(e.message) });
      continue;
    }
    let hot = null;
    if (!noCode) try { hot = hotCount(file, 0); } catch { hot = null; }
    if (group === 'base') { base = r; baseHot = hot; }
    const off = b.abs ? 0 : base.min, offMed = b.abs ? 0 : base.median, offHot = b.abs ? 0 : baseHot;
    const row = { group, name: b.name, min: (r.min - off) / b.ops, median: (r.median - offMed) / b.ops, hot: hot === null ? null : (hot - offHot) / b.ops };
    out.push(row);
    rows.push([b.name, f2(row.min), f2(row.median), row.hot === null ? '' : f2(row.hot)]);
  }
  console.log(`\n## ${group}\n`);
  table(['', 'min ns', 'median ns', 'instructions'], rows);
}
if (jsonFile) writeFileSync(jsonFile, JSON.stringify({ node: process.version, v8: process.versions.v8, arch: process.arch, tier, flags: process.execArgv, rows: out }, null, 1));
