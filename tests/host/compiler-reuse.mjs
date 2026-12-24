// A trap must not poison the compiler's WebAssembly instance for the next compilation.
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { join } from "node:path";
import { load } from "../../host/compiler.mjs";

const root = join(import.meta.dirname, "../..");
const wat = `(module
  (import "host" "who" (func $who (result i32)))
  (memory (export "memory") 1)
  (global $seed (mut i32) (i32.const 0))
  (func (export "alloc") (param i32) (result i32) i32.const 1024)
  (func (export "compile") (param i32 i32) (result i32)
    (if (i32.eqz (global.get $seed))
      (then (global.set $seed (call $who))))
    (if (i32.eq (global.get $seed) (i32.const 1))
      (then (unreachable)))
    (i32.store (i32.const 2048) (i32.const 0))
    (i32.store (i32.const 2052) (i32.const 0))
    (i32.const 2048)))`;
const bytes = execFileSync(join(root, ".tools/bin/wasm-tools"), ["parse", "-"], { input: wat });
let calls = 0;
const compile = load(bytes, { host: { who: () => ++calls } });
assert.throws(() => compile([]), WebAssembly.RuntimeError);
assert.deepEqual(compile([]), { module: new Uint8Array(0) });
assert.equal(calls, 2);
console.log("compiler recovered after a trap");
