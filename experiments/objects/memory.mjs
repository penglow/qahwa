// Retained bytes per object for several headers. Run: node --liftoff-only --expose-gc experiments/objects/memory.mjs
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "../..");
const dir = mkdtempSync(join(root, ".tools/objects/memory-"));
const N = 1_000_000;
const I = ["i32", "(i32.const 1)"], V = ["(ref $V)", "(global.get $v)"];
const shapes = {
  "no fields": [], "class id": [I], "class id + hash": [I, I], "vtable ref": [V], "vtable ref + hash": [V, I],
  "three refs + hash": [V, V, V, I],
  "class id, 1 int": [I, I], "class id + hash, 1 int": [I, I, I], "class id + hash, 2 ints": [I, I, I, I],
  "class id, 1 ref": [I, V], "class id + hash, 1 ref": [I, I, V], "vtable ref + hash, 1 int": [V, I, I], "vtable ref + hash, 1 ref": [V, I, V],
};
for (const [name, fields] of Object.entries(shapes)) {
  const wat = `(module (type $V (struct (field i32))) (global $v (ref $V) (struct.new $V (i32.const 1)))
    (type $O (struct ${fields.map(([t]) => `(field ${t})`).join(" ")})) (type $A (array (mut (ref null $O))))
    (global $keep (export "keep") (mut (ref null $A)) (ref.null $A))
    (func (export "alloc") (global.set $keep (array.new_default $A (i32.const ${N}))))
    (func (export "fill") (local $i i32) (loop $l
      (array.set $A (global.get $keep) (local.get $i) (struct.new $O ${fields.map(([, v]) => v).join(" ")}))
      (br_if $l (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const ${N}))))))`;
  writeFileSync(join(dir, "m.wat"), wat);
  execFileSync(join(root, ".tools/bin/wasm-tools"), ["parse", join(dir, "m.wat"), "-o", join(dir, "m.wasm")]);
  const { exports } = new WebAssembly.Instance(new WebAssembly.Module(readFileSync(join(dir, "m.wasm"))));
  exports.alloc(); gc(); gc();
  const before = process.memoryUsage().heapUsed;
  exports.fill(); gc(); gc();
  console.log(`${name.padEnd(28)} ${((process.memoryUsage().heapUsed - before) / N).toFixed(1)} bytes`);
}
