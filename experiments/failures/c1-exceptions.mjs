// What entering a try, throwing, catching and rethrowing cost, in both forms of exception handling.
import assert from 'node:assert/strict';
import { header, instantiate, measure, print } from './lib.mjs';

header();

const repeat = (count, make) => Array.from({ length: count }, (_, index) => make(index)).join('\n');
const DEPTHS = [1, 2, 5, 10, 20, 50];
const deepest = DEPTHS.at(-1);
const failures = ['plain', 'legacyAll', 'modernAll', 'throwAgain', 'pending', 'multi'];
const successes = ['success, exceptions', 'success, pending', 'success, multi'];

const loop = (name, body) => `(func (export "${name}") (param $n i32) (result i32) (local $sum i32)
  (loop $next
    ${body}
    (br_if $next (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
  (local.get $sum))`;

// Each catch form, as an expression that runs `body` and leaves the caught Throwable's field.
const legacy = (body) => `(struct.get $throwable 0 (block $h (result (ref $throwable)) try ${body} catch $java br $h end (br $skip)))`;
const modern = (body) => `(struct.get $throwable 0 (block $h (result (ref $throwable)) (try_table (catch $java $h) ${body}) (br $skip)))`;
const add = (expression) => `(block $skip (local.set $sum (i32.add (local.get $sum) ${expression})))`;

// $chainN(k) calls itself through N frames, and the last one throws. The frames differ in what they do on the way out.
const chain = (kind, onError) =>
  `(func $${kind}0 (param i32) (result i32) (call $thrower (local.get 0)) (i32.const 1))\n` +
  repeat(deepest, (index) => onError(`$${kind}${index + 1}`, `(call $${kind}${index} (local.get 0))`));

const wat = `(module
  (type $throwable (sub (struct (field $code i32))))
  (type $npe (sub $throwable (struct (field $code i32))))
  (type $other (sub $throwable (struct (field $code i32) (field i64)))) ;; the extra field keeps it a different type
  (import "host" "newError" (func $newError (result externref)))
  (import "host" "throwIt" (func $throwIt (param (ref $throwable))))
  (import "host" "nothing" (func $nothing))
  (tag $java (export "java") (param (ref $throwable)))
  (tag $second (param (ref $throwable)))
  (global $shared (ref $throwable) (struct.new $npe (i32.const 1)))
  (global $pending (mut (ref null $throwable)) (ref.null $throwable))
  (global $trace (mut externref) (ref.null extern))
  (func $work (param i32) (result i32) (i32.add (local.get 0) (i32.const 1)))
  (func $thrower (param i32) (throw $java (global.get $shared)))
  (func $throwNew (param i32) (throw $java (struct.new $npe (local.get 0))))
  (func $throwTraced (param i32) (global.set $trace (call $newError)) (throw $java (struct.new $npe (local.get 0))))

  ${loop('call, no try', '(local.set $sum (call $work (local.get $sum)))')}
  ${loop('call in legacy try', '(local.set $sum (block (result i32) try (result i32) (call $work (local.get $sum)) catch $java (struct.get $throwable 0) end))')}
  ${loop('call in try_table', `(block $done (block $h (result (ref $throwable))
      (try_table (catch $java $h) (local.set $sum (call $work (local.get $sum)))) (br $done)) (drop))`)}
  ${loop('call in try_table with catch_all_ref', `(block $done (block $h (result exnref)
      (try_table (catch_all_ref $h) (local.set $sum (call $work (local.get $sum)))) (br $done)) (throw_ref))`)}
  ${loop('new exception object, not thrown', '(local.set $sum (i32.add (local.get $sum) (struct.get $npe 0 (struct.new $npe (local.get $n)))))')}

  ${loop('legacy: throw and catch in one function', add(legacy('(throw $java (global.get $shared))')))}
  ${loop('try_table: throw and catch in one function', add(modern('(throw $java (global.get $shared))')))}
  ${loop('legacy: callee throws', add(legacy('(call $thrower (i32.const 0))')))}
  ${loop('try_table: callee throws', add(modern('(call $thrower (i32.const 0))')))}
  ${loop('try_table: callee creates and throws', add(modern('(call $throwNew (i32.const 1))')))}
  ${loop('try_table: callee records host stack, throws', add(modern('(call $throwTraced (i32.const 1))')))}
  ${loop('try_table: host throws WebAssembly.Exception', add(modern('(call $throwIt (global.get $shared))')))}
  ${loop('two catch clauses with tags, second matches', `(block $skip (local.set $sum (i32.add (local.get $sum) (struct.get $throwable 0
      (block $h (result (ref $throwable))
        (block $wrong (result (ref $throwable))
          (try_table (catch $second $wrong) (catch $java $h) (call $thrower (i32.const 0))) (br $skip))
        (unreachable))))))`)}
  ${loop('one tag, wrong class, rethrown and caught outside', `(block $skip (local.set $sum (i32.add (local.get $sum) (struct.get $throwable 0
      (block $outer (result (ref $throwable)) (try_table (catch $java $outer)
        (block $inner (result (ref $throwable) exnref) (try_table (catch_ref $java $inner) (call $thrower (i32.const 0))) (br $skip))
        (local.set $e) (br_if $skip (ref.test (ref $other))) (throw_ref (local.get $e)))
        (br $skip))))))`).replace('(local $sum i32)', '(local $sum i32) (local $e exnref)')}
  ${loop('host call that does nothing', '(call $nothing)')}
  ${loop('host call that makes an Error', '(drop (call $newError))')}

  ;; Frames that do nothing on the way out.
  ${chain('plain', (name, call) => `(func ${name} (param i32) (result i32) (i32.add ${call} (i32.const 1)))`)}
  ;; Frames with a finally, written with each form of rethrow.
  ${chain('legacyAll', (name, call) => `(func ${name} (param i32) (result i32) try (result i32) ${call} catch_all rethrow 0 end)`)}
  ${chain('modernAll', (name, call) => `(func ${name} (param i32) (result i32)
      (block $h (result exnref) (return (try_table (result i32) (catch_all_ref $h) ${call}))) (throw_ref))`)}
  ;; The same finally, but the caught Throwable is thrown again as a new exception.
  ${chain('throwAgain', (name, call) => `(func ${name} (param i32) (result i32)
      (block $h (result (ref $throwable)) (return (try_table (result i32) (catch $java $h) ${call}))) (throw $java))`)}
  ;; Return codes: a pending exception in a global, checked after every call.
  (func $pending0 (param i32) (result i32) (if (local.get 0) (then (global.set $pending (global.get $shared)))) (i32.const 1))
  ${repeat(deepest, (index) => `(func $pending${index + 1} (param i32) (result i32) (local $r i32)
      (local.set $r (call $pending${index} (local.get 0)))
      (if (i32.eqz (ref.is_null (global.get $pending))) (then (return (i32.const 0))))
      (i32.add (local.get $r) (i32.const 1)))`)}
  ;; Return codes: the exception is a second result.
  (func $multi0 (param i32) (result i32 (ref null $throwable))
    (if (local.get 0) (then (return (i32.const 0) (global.get $shared)))) (i32.const 1) (ref.null $throwable))
  ${repeat(deepest, (index) => `(func $multi${index + 1} (param i32) (result i32 (ref null $throwable)) (local $r i32) (local $e (ref null $throwable))
      (call $multi${index} (local.get 0)) (local.set $e) (local.set $r)
      (if (i32.eqz (ref.is_null (local.get $e))) (then (return (i32.const 0) (local.get $e))))
      (i32.add (local.get $r) (i32.const 1)) (ref.null $throwable))`)}
  ${chain('quiet', (name, call) => `(func ${name} (param i32) (result i32) (i32.add ${call} (i32.const 1)))`).replace('(call $thrower (local.get 0))', '')}

  ${DEPTHS.map((depth) => ['plain', 'legacyAll', 'modernAll', 'throwAgain']
      .map((kind) => loop(`${kind} ${depth}`, add(modern(`(drop (call $${kind}${depth} (i32.const 0)))`)))).join('\n')).join('\n')}
  ${DEPTHS.map((depth) => `
    ${loop(`pending ${depth}`, `(drop (call $pending${depth} (i32.const 1)))
      (local.set $sum (i32.add (local.get $sum) (struct.get $throwable 0 (global.get $pending))))
      (global.set $pending (ref.null $throwable))`)}
    ${loop(`multi ${depth}`, `(call $multi${depth} (i32.const 1)) (local.set $e)
      (drop) (local.set $sum (i32.add (local.get $sum) (struct.get $throwable 0 (local.get $e))))`)
      .replace('(local $sum i32)', '(local $sum i32) (local $e (ref null $throwable))')}
    ${loop(`success, exceptions ${depth}`, `(local.set $sum (call $quiet${depth} (i32.const 0)))`)}
    ${loop(`success, pending ${depth}`, `(local.set $sum (call $pending${depth} (i32.const 0)))`)}
    ${loop(`success, multi ${depth}`, `(call $multi${depth} (i32.const 0)) (drop) (local.set $sum)`)}`).join('\n')}
)`;

// The exported tag keeps its module-defined GC payload type when thrown from JavaScript.
const { exports: run } = instantiate(wat, {
  host: {
    newError: () => new Error(),
    nothing: () => {},
    throwIt: (value) => {
      throw new WebAssembly.Exception(run.java, [value]);
    },
  },
});

const pick = (names) => Object.fromEntries(names.map((name) => [name, run[name]]));
const singles = Object.keys(run).filter((name) => name !== 'java' && !/ \d+$/.test(name));
for (const n of [1, 7]) {
  for (const name of singles) {
    const expected = name.startsWith('host call') ? 0 : name.startsWith('new exception object') ? n * (n + 1) / 2 : n;
    assert.equal(run[name](n), expected, name);
  }
  for (const depth of DEPTHS) {
    for (const kind of failures) assert.equal(run[`${kind} ${depth}`](n), n, `${kind} ${depth}`);
    for (const kind of successes) assert.equal(run[`${kind} ${depth}`](n), depth + 1, `${kind} ${depth}`);
  }
}
console.log('Verified checksums after each catch, rethrow and return-code path at two iteration counts.');
if (process.argv.includes('--verify-only')) process.exit(0);
print('Entering, throwing and catching (one step)', measure(pick(singles)));

const table = (title, kinds) => {
  if (process.argv.includes('--short')) return;
  const results = measure(pick(DEPTHS.flatMap((depth) => kinds.map((kind) => `${kind} ${depth}`))), { rounds: 11, target: 10 });
  console.log(`\n${title}\n  ${'frames'.padEnd(24)}${DEPTHS.map((depth) => String(depth).padStart(16)).join('')}`);
  for (const kind of kinds) {
    const cells = DEPTHS.map((depth) => {
      const { median, min } = results[`${kind} ${depth}`];
      return `${median.toFixed(1)}/${min.toFixed(1)}`.padStart(16);
    });
    console.log(`  ${kind.padEnd(24)}${cells.join('')}`);
  }
};
table('Throwing or returning a failure through frames: ns, median/min', failures);
table('The same calls when nothing is thrown: ns, median/min', successes);
