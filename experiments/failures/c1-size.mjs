// Bytes of WebAssembly and of Liftoff machine code for each way to write a try, a rethrow and a finally.
import { functionSizes, header } from './lib.mjs';

header();

const prelude = `(type $t (struct (field i32)))
  (tag $java (param (ref $t)))
  (global $x (mut i32) (i32.const 0))
  (func $f) (func $g (result i32) (i32.const 1)) (func $h (param (ref $t)))`;
// A finally body of 5 bytes (`global.set $x (i32.const n)`) or about 24 bytes.
const small = '(global.set $x (i32.const 1))';
const large = '(global.set $x (i32.add (global.get $x) (i32.const 1)))'.repeat(3);

const duplicated = (body) => `(func $target (param $p i32) (result i32) (local $r i32)
  (block $caught (result (ref $t))
    (try_table (catch $java $caught)
      (if (local.get $p) (then (local.set $r (call $g)) ${'$FINALLY'} (return (local.get $r))))
      (call $f))
    ${'$FINALLY'} (return (i32.const 0)))
  ${'$FINALLY_CAUGHT'})`
    .replaceAll('$FINALLY_CAUGHT', `(local.set $e) ${body} (throw $java (ref.as_non_null (local.get $e)))`)
    .replaceAll('$FINALLY', body)
    .replace('(local $r i32)', '(local $r i32) (local $e (ref null $t))');
const shared = (body) => `(func $target (param $p i32) (result i32) (local $r i32) (local $k i32) (local $e (ref null $t))
  (block $finally
    (local.set $e (block $caught (result (ref $t))
      (try_table (catch $java $caught)
        (if (local.get $p) (then (local.set $r (call $g)) (local.set $k (i32.const 1)) (br $finally)))
        (call $f))
      (br $finally))))
  ${body}
  (if (i32.eqz (ref.is_null (local.get $e))) (then (throw $java (ref.as_non_null (local.get $e)))))
  (if (local.get $k) (then (return (local.get $r))))
  (i32.const 0))`;

const variants = {
  'call only': '(func $target (call $f))',
  'legacy try, catch by tag': '(func $target (block $done try call $f br $done catch $java call $h end))',
  'try_table, catch by tag': '(func $target (block $done (block $c (result (ref $t)) (try_table (catch $java $c) (call $f)) (br $done)) (call $h)))',
  'legacy try, catch_all, rethrow': '(func $target try call $f catch_all rethrow 0 end)',
  'try_table, catch_all_ref, throw_ref': '(func $target (block $c (result exnref) (try_table (catch_all_ref $c) (call $f)) (return)) (throw_ref))',
  'try_table, catch by tag, throw': '(func $target (block $c (result (ref $t)) (try_table (catch $java $c) (call $f)) (return)) (throw $java))',
  '5 more calls in a plain function': `(func $target ${'(call $f)'.repeat(6)})`,
  '5 more calls inside the try_table': `(func $target (block $done (block $c (result (ref $t)) (try_table (catch $java $c) ${'(call $f)'.repeat(6)}) (br $done)) (call $h)))`,
  'finally copied to 3 exits, 5-byte body': duplicated(small),
  'finally shared, 5-byte body': shared(small),
  'finally copied to 3 exits, 21-byte body': duplicated(large),
  'finally shared, 21-byte body': shared(large),
};

console.log(`\n  ${'function'.padEnd(44)}${'wasm bytes'.padStart(12)}${'machine code'.padStart(14)}`);
for (const [name, body] of Object.entries(variants)) {
  const { wasm, machine } = functionSizes(`(module ${prelude} ${body})`).at(-1);
  console.log(`  ${name.padEnd(44)}${String(wasm).padStart(12)}${String(machine).padStart(14)}`);
}
