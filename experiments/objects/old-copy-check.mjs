// Reruns the unverified array.copy case from gen/data.mjs with one added export that reads the destination.
// node experiments/objects/old-copy-check.mjs   (no timing claim depends on it; it only checks the copied range)
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { cases } from "./gen/data.mjs";
const root = join(import.meta.dirname, "../..");
const out = mkdtempSync(join(root, ".tools/objects/old-copy-"));
for (const n of [8, 1024]) {
  const c = cases.find((x) => x.name === `char[${n}] array.copy`);
  const wat = c.wat.replace(/\)\s*$/, ` (func (export "unit") (param i32) (result i32) (array.get_u $i16 (global.get $keep16) (local.get 0)))
    (func (export "source") (param i32) (result i32) (array.get_u $i16 (global.get $gi16) (local.get 0))))`);
  writeFileSync(join(out, `${n}.wat`), wat);
  execFileSync(join(root, ".tools/bin/wasm-tools"), ["parse", join(out, `${n}.wat`), "-o", join(out, `${n}.wasm`)]);
  const e = new WebAssembly.Instance(new WebAssembly.Module(readFileSync(join(out, `${n}.wasm`)))).exports;
  const copied = () => Array.from({ length: 1024 }, (_, i) => e.unit(i)).filter((x) => x === 1).length;
  e.fn(1);
  const first = copied();
  const time = (f, k) => { const t = performance.now(); f(k); return (performance.now() - t) * 1e6 / k; };
  for (const f of ["fn", "base"]) for (let i = 0; i < 4; i++) time(e[f], 1 << 16);
  const best = (f) => Math.min(...Array.from({ length: 9 }, () => time(e[f], 1 << 16)));
  console.log(`length ${n}: ${first} units copied; fn ${best("fn").toFixed(2)} ns, base ${best("base").toFixed(2)} ns`);
}
