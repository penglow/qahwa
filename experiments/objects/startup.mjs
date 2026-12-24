// Compile and instantiate cost of method tables: one shared funcref table against one vtable struct per class.
// Run: tools/bench mise x node@22 -- node --liftoff-only experiments/objects/startup.mjs
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "../..");
const dir = mkdtempSync(join(root, ".tools/objects/startup-"));
const seq = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join("\n");
// C classes with M table slots each. Half the slots are inherited from a shared set, as with Object's methods.
function build(kind, C, M) {
  const F = C * M / 2;
  const target = (c, m) => m < M / 2 ? m : (c * (M / 2) + m - M / 2) % F;
  const types = `(type $sig (func (param i32) (result i32)))
    (type $V (struct ${seq(M, () => "(field (ref $sig))")}))`;
  const funcs = seq(F, (i) => `(func $f${i} (type $sig) (i32.add (local.get 0) (i32.const ${i})))`);
  const body = kind === "none" ? `(elem declare func $f0) (func (export "call") (param i32 i32) (result i32) (i32.const 0))`
    : kind === "table"
    ? `(table $t ${C * M} ${C * M} funcref) (elem (table $t) (i32.const 0) func ${seq(M, (m) => seq(C, (c) => `$f${target(c, m)}`))})
      (func (export "call") (param i32 i32) (result i32) (call_indirect $t (type $sig) (i32.const 0) (i32.add (i32.mul (local.get 1) (i32.const ${C})) (local.get 0))))`
    : `(elem declare func ${seq(F, (i) => `$f${i}`)})
      ${seq(C, (c) => `(global $v${c} (ref $V) (struct.new $V ${seq(M, (m) => `(ref.func $f${target(c, m)})`)}))`)}
      (func (export "call") (param i32 i32) (result i32) (call_ref $sig (i32.const 0) (struct.get $V ${M - 1} (global.get $v${C - 1}))))`;
  const base = join(dir, `${kind}-${C}-${M}`);
  writeFileSync(`${base}.wat`, `(module ${types} ${funcs} ${body})`);
  execFileSync(join(root, ".tools/bin/wasm-tools"), ["parse", `${base}.wat`, "-o", `${base}.wasm`]);
  return { bytes: readFileSync(`${base}.wasm`), expected: kind === "none" ? 0 : target(C - 1, M - 1) };
}
const ms = (f) => { const t = performance.now(); const v = f(); return [performance.now() - t, v]; };
const med = (a) => a.sort((x, y) => x - y)[a.length >> 1].toFixed(3) + " (" + a[0].toFixed(3) + ")";
console.log(`Node ${process.version}. Median (min) ms of 15 fresh modules in one process.`);
for (const [C, M] of [[50, 10], [200, 20], [500, 40]]) for (const kind of ["none", "table", "structs"]) {
  const { bytes, expected } = build(kind, C, M);
  const compile = [], instantiate = [];
  for (let i = 0; i < 18; i++) {
    // A changed trailing custom section keeps V8's module cache from returning the previous module.
    const unique = Buffer.concat([bytes, Buffer.from([0, 3, 1, 0x78, i])]);
    const [c, module] = ms(() => new WebAssembly.Module(unique));
    const [t, instance] = ms(() => new WebAssembly.Instance(module));
    assert.equal(instance.exports.call(C - 1, M - 1), expected);
    if (i >= 3) { compile.push(c); instantiate.push(t); }
  }
  console.log(`${String(C).padStart(4)} classes x ${M} slots, ${kind.padEnd(8)} ${String(bytes.length).padStart(7)} bytes  compile ${med(compile)}  instantiate ${med(instantiate)}`);
}
