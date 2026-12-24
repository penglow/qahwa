// Cost of a depth counter under Liftoff, how deep Wasm recursion gets, and whether that repeats.
import { header, instantiate, measure, print } from './lib.mjs';

header();

// Recursive sum: plain, with a global depth counter and limit check, and with a shadow stack of lines.
const body = (name) => `(if (result i32) (i32.eqz (local.get $n)) (then (i32.const 0))
  (else (i32.add (local.get $n) (call $${name} (i32.sub (local.get $n) (i32.const 1))))))`;
const wat = `(module
  (type $trace (array (mut i32)))
  (global $depth (mut i32) (i32.const 0))
  (global $lines (mut (ref null $trace)) (ref.null $trace))
  (func (export "setup") (global.set $lines (array.new_default $trace (i32.const 4096))))
  (func $plain (param $n i32) (result i32) ${body('plain')})
  (func $counted (param $n i32) (result i32) (local $r i32)
    (global.set $depth (i32.add (global.get $depth) (i32.const 1)))
    (if (i32.gt_u (global.get $depth) (i32.const 3000)) (then (unreachable)))
    (local.set $r ${body('counted')})
    (global.set $depth (i32.sub (global.get $depth) (i32.const 1)))
    (local.get $r))
  (func $shadow (param $n i32) (result i32) (local $r i32) (local $d i32)
    (local.set $d (global.get $depth))
    (if (i32.ge_u (local.get $d) (i32.const 3000)) (then (unreachable)))
    (global.set $depth (i32.add (local.get $d) (i32.const 1)))
    (array.set $trace (global.get $lines) (local.get $d) (i32.const 10))
    (local.set $r ${body('shadow')})
    (global.set $depth (local.get $d))
    (local.get $r))
  ${['plain', 'counted', 'shadow'].map((f) => `
  (func (export "${f}") (param $reps i32) (result i32) (local $s i32)
    (loop $l
      (local.set $s (i32.add (local.get $s) (call $${f} (i32.const 1000))))
      (br_if $l (local.tee $reps (i32.sub (local.get $reps) (i32.const 1)))))
    (local.get $s))`).join('')})`;
const { exports } = instantiate(wat);
exports.setup();
for (const f of ['plain', 'counted', 'shadow']) if (exports[f](1) !== 500500) throw new Error(f);
const results = measure(Object.fromEntries(['plain', 'counted', 'shadow'].map((f) => [f, exports[f]])), { rounds: 15, target: 10 });
for (const value of Object.values(results)) {
  value.median /= 1000;
  value.min /= 1000;
}
print('per call, 1000 deep', results, { base: 'plain' });

// Maximum depth of a small frame and a larger one, three times each on the same instance.
const deep = `(module
  (global $d (export "d") (mut i32) (i32.const 0))
  (func $f (export "small") (global.set $d (i32.add (global.get $d) (i32.const 1))) (call $f))
  (func $g (export "big") (param i32 i32 i32 i32 i32 i32) (local i64 i64 i64 i64 i64 i64 i64 i64)
    (global.set $d (i32.add (global.get $d) (i32.const 1)))
    (call $g (local.get 0) (local.get 1) (local.get 2) (local.get 3) (local.get 4) (local.get 5))))`;
const x = instantiate(deep).exports;
console.log('');
for (const name of ['small', 'big']) {
  const seen = [];
  for (let i = 0; i < 3; i++) {
    x.d.value = 0;
    try {
      x[name](0, 0, 0, 0, 0, 0);
    } catch (error) {
      seen.push(`${x.d.value} ${error.constructor.name}`);
    }
  }
  console.log(`depth ${name}: ${seen.join(', ')}`);
}
