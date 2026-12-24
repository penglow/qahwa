// What one explicit check costs in Liftoff: time, WebAssembly bytes and machine code bytes.
import assert from 'node:assert/strict';
import { functionSizes, header, instantiate, measure } from './lib.mjs';

header();

const K = 8; // Copies of each operation per loop step, to hide the cost of the loop.
const types = `(type $node (sub (struct (field $v (mut i32)) (field $next (mut (ref null $node))))))
  (type $leaf (sub $node (struct (field (mut i32)) (field (mut (ref null $node))) (field $extra i32))))
  (type $ints (array (mut i32)))
  (import "host" "fail" (func $fail (param i32)))
  (import "host" "failTwo" (func $failTwo (param i32 i32)))
  (global $crumb (mut i32) (i32.const 0))`;
// Failure blocks around the loop, for the forms that branch to one shared place.
const func = (name, body, result) => `(func (export "${name}") (param $n i32) (result i32)
  (local $p (ref null $node)) (local $q (ref $node)) (local $l (ref $leaf)) (local $a (ref null $ints)) (local $i i32) (local $len i32) (local $s i32) (local $d i32) (local $L i64) (local $M i64)
  (local.set $l (struct.new $leaf (i32.const 3) (ref.null $node) (i32.const 4)))
  (local.set $p (local.get $l)) (local.set $q (local.get $l))
  (local.set $a (array.new $ints (i32.const 3) (i32.const 16))) (local.set $len (array.len (local.get $a)))
  (local.set $i (i32.const 5)) (local.set $d (i32.const 7)) (local.set $L (i64.const 7))
  (block $shared
    (block $castFailed (result (ref null $node))
      (loop $again
        ${body.repeat(K)}
        (br_if $again (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
      (br $shared))
    (drop))
  ${result})`;
const sum = (value) => `(local.set $s (i32.add (local.get $s) ${value}))`;
const fail = '(then (call $fail (i32.const 1)) (unreachable))';

const groups = {
  'null, before struct.get': {
    'struct.get, engine traps': sum('(struct.get $node 0 (local.get $p))'),
    'is_null, if, call': `(if (ref.is_null (local.get $p)) (then (call $fail (i32.const 1)) (unreachable))) ${sum('(struct.get $node 0 (local.get $p))')}`,
    'is_null, br_if to shared exit': `(br_if $shared (ref.is_null (local.get $p))) ${sum('(struct.get $node 0 (local.get $p))')}`,
    'br_on_null to shared exit': sum('(struct.get $node 0 (br_on_null $shared (local.get $p)))'),
    'ref.as_non_null (traps)': sum('(struct.get $node 0 (ref.as_non_null (local.get $p)))'),
  },
  'array bounds, before array.get': {
    'array.get, engine traps': sum('(array.get $ints (local.get $a) (local.get $i))'),
    'compare with array.len, if, call': `(if (i32.ge_u (local.get $i) (array.len (local.get $a))) (then (call $failTwo (local.get $i) (array.len (local.get $a))) (unreachable))) ${sum('(array.get $ints (local.get $a) (local.get $i))')}`,
    'compare with array.len, br_if': `(br_if $shared (i32.ge_u (local.get $i) (array.len (local.get $a)))) ${sum('(array.get $ints (local.get $a) (local.get $i))')}`,
    'compare with a cached length, br_if': `(br_if $shared (i32.ge_u (local.get $i) (local.get $len))) ${sum('(array.get $ints (local.get $a) (local.get $i))')}`,
    'index saved in a global': `(global.set $crumb (local.get $i)) ${sum('(array.get $ints (local.get $a) (local.get $i))')}`,
    'null check and bounds check': `(if (ref.is_null (local.get $a)) ${fail}) (if (i32.ge_u (local.get $i) (array.len (local.get $a))) (then (call $failTwo (local.get $i) (array.len (local.get $a))) (unreachable))) ${sum('(array.get $ints (local.get $a) (local.get $i))')}`,
  },
  'int division': {
    'i32.div_s, engine traps': sum('(i32.div_s (local.get $n) (local.get $d))'),
    'zero check': `(if (i32.eqz (local.get $d)) ${fail}) ${sum('(i32.div_s (local.get $n) (local.get $d))')}`,
    'through i64.div_s, no -1 case': sum('(i32.wrap_i64 (i64.div_s (i64.extend_i32_s (local.get $n)) (i64.extend_i32_s (local.get $d))))'),
    'zero check, separate -1 branch': `(if (i32.eqz (local.get $d)) ${fail}) ${sum('(if (result i32) (i32.eq (local.get $d) (i32.const -1)) (then (i32.sub (i32.const 0) (local.get $n))) (else (i32.div_s (local.get $n) (local.get $d))))')}`,
    'one test for 0 and -1': sum(`(if (result i32) (i32.lt_u (i32.add (local.get $d) (i32.const 1)) (i32.const 2))
        (then (if (i32.eqz (local.get $d)) ${fail}) (i32.sub (i32.const 0) (local.get $n))) (else (i32.div_s (local.get $n) (local.get $d))))`),
    'constant divisor, no check': sum('(i32.div_s (local.get $n) (i32.const 7))'),
  },
  'int remainder': {
    'i32.rem_s, engine traps': sum('(i32.rem_s (local.get $n) (local.get $d))'),
    'zero check': `(if (i32.eqz (local.get $d)) ${fail}) ${sum('(i32.rem_s (local.get $n) (local.get $d))')}`,
  },
  'long division': {
    'i64.div_s, engine traps': '(local.set $M (i64.add (local.get $M) (i64.div_s (i64.extend_i32_s (local.get $n)) (local.get $L))))',
    'one test for 0 and -1': `(local.set $M (i64.add (local.get $M) (if (result i64) (i64.lt_u (i64.add (local.get $L) (i64.const 1)) (i64.const 2))
        (then (if (i64.eqz (local.get $L)) ${fail}) (i64.sub (i64.const 0) (i64.extend_i32_s (local.get $n)))) (else (i64.div_s (i64.extend_i32_s (local.get $n)) (local.get $L))))))`,
  },
  'cast, then read a field': {
    'no cast': sum('(struct.get $leaf 2 (local.get $l))'),
    'ref.cast, engine traps': sum('(struct.get $leaf 2 (ref.cast (ref $leaf) (local.get $p)))'),
    'br_on_cast_fail to shared exit': sum('(struct.get $leaf 2 (br_on_cast_fail $castFailed (ref null $node) (ref $leaf) (local.get $p)))'),
    'ref.test, if, call, then ref.cast': `(if (i32.eqz (ref.test (ref $leaf) (local.get $p))) ${fail}) ${sum('(struct.get $leaf 2 (ref.cast (ref $leaf) (local.get $p)))')}`,
  },
  'new int[8]': {
    'array.new_default, engine traps': '(local.set $a (array.new_default $ints (i32.add (local.get $d) (i32.const 1))))',
    'check for a negative size': `(local.set $i (i32.add (local.get $d) (i32.const 1))) (if (i32.lt_s (local.get $i) (i32.const 0)) ${fail}) (local.set $a (array.new_default $ints (local.get $i)))`,
  },
};

const expected = {
  'null, before struct.get': (n) => 3 * n,
  'array bounds, before array.get': (n) => 3 * n,
  'int division': (n) => Array.from({ length: n }, (_, i) => Math.floor((i + 1) / 7)).reduce((a, b) => a + b, 0),
  'int remainder': (n) => Array.from({ length: n }, (_, i) => (i + 1) % 7).reduce((a, b) => a + b, 0),
  'cast, then read a field': (n) => 4 * n,
  'new int[8]': () => 8 / K,
};
expected['long division'] = expected['int division'];
const all = Object.entries(groups).flatMap(([group, cases]) => Object.entries(cases).map(([name, body]) => [`${group}: ${name}`, body, group]));
const wat = `(module ${types} ${all.map(([name, body, group]) => {
  const result = group === 'long division' ? '(i32.wrap_i64 (local.get $M))'
    : group === 'new int[8]' ? '(array.len (local.get $a))' : '(local.get $s)';
  return func(name, body, result);
}).join('\n')})`;
const sizes = functionSizes(wat);
const failUnexpectedly = () => { throw new Error('Unexpected failure in the success-only benchmark'); };
const { exports } = instantiate(wat, { host: { fail: failUnexpectedly, failTwo: failUnexpectedly } });
for (const [name, , group] of all) {
  for (const n of [1, 19]) assert.equal(exports[name](n), K * expected[group](n), name);
}
console.log(`Verified ${all.length} success-path checksums at two iteration counts.`);
const times = measure(Object.fromEntries(all.map(([name]) => [name, exports[name]])), { rounds: 31, target: 10 });

console.log(`\nPer operation. "extra" is the difference from the first line of the group.\n`);
for (const [group, cases] of Object.entries(groups)) {
  console.log(`${group.padEnd(40)}${'ns median/min'.padStart(16)}${'extra ns (min)'.padStart(16)}${'extra wasm B'.padStart(14)}${'extra code B'.padStart(14)}`);
  let first;
  for (const name of Object.keys(cases)) {
    const key = `${group}: ${name}`;
    const row = { ...times[key], ...sizes[all.findIndex(([other]) => other === key)] };
    first ??= row;
    const per = (value) => (value / K).toFixed(2);
    console.log(
      `  ${name.padEnd(38)}${`${per(row.median)}/${per(row.min)}`.padStart(16)}${per(row.min - first.min).padStart(16)}${per(row.wasm - first.wasm).padStart(14)}${per(row.machine - first.machine).padStart(14)}`,
    );
  }
}
