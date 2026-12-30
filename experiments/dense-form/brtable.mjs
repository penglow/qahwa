// Time br_table dispatch as the number of cases grows. Run with Node --liftoff-only.
import { readFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../..");
const cases = [1, 2, 4, 8, 16, 32, 64, 128, 256];
const median = a => [...a].sort((x, y) => x - y)[a.length >> 1];
const min = a => Math.min(...a);
function child(n) {
  const wat = readFileSync(join(root, `target/dense-form/brtable/n${n}.wasm`));
  const mod = new WebAssembly.Module(wat);
  const inst = new WebAssembly.Instance(mod);
  const fn = inst.exports.bench;
  fn(1000);
  const iters = 2000000;
  const ts = [];
  let r = 0;
  for (let k = 0; k < 9; k++) {
    const t0 = performance.now();
    r = fn(iters);
    const t1 = performance.now();
    ts.push((t1 - t0) * 1e6 / iters);
  }
  const expect = (iters % n === 0) ? iters * (n + 1) / 2 : null;
  return JSON.stringify({ n, nsMedian: median(ts), nsMin: min(ts), r, expect });
}
if (process.argv[2] === "child") process.stdout.write(child(+process.argv[3]));
else {
  for (const n of cases) {
    const runs = [];
    for (let s = 0; s < 5; s++) {
      const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), "child", String(n)], { encoding: "utf8" });
      if (r.status !== 0) throw new Error(r.stderr);
      runs.push(JSON.parse(r.stdout));
    }
    const med = median(runs.map(x => x.nsMedian)), mn = min(runs.map(x => x.nsMin));
    console.log(`cases ${String(n).padStart(3)}: ${med.toFixed(2)} ns/dispatch (min ${mn.toFixed(2)}) result ${runs[0].r}`);
  }
}
