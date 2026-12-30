// Call costs: compiled -> interpreter, and interpreted -> compiled through call_indirect.
// Usage: mise x node@22.24.0 -- node --liftoff-only experiments/dense-form/interp/bench-calls.mjs [opt]
import { readFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../../..");
const PROG = 0x20000, FRAME = 0x30000, STACK = 0x31000, INIT = 0x30080, DATA = 0x40000;
const median = a => [...a].sort((x, y) => x - y)[a.length >> 1];
const min = a => Math.min(...a);

function child(opt) {
  const bytes = readFileSync(join(root, `target/dense-form/wasm/calls-${opt}.wasm`));
  const mod = new WebAssembly.Module(bytes);
  const inst = new WebAssembly.Instance(mod);
  const e = inst.exports;
  const u8 = new Uint8Array(e.memory.buffer);
  const progs = JSON.parse(readFileSync(join(root, "target/dense-form/programs.json"), "utf8")).programs;
  const f130 = progs.find(p => p.name === "f130");
  // empty program at PROG, f130 stack bytecode at PROG+0x100,
  // and at PROG+0x200: const 40000; const 5; call i32 target 303; ret
  u8[PROG] = 0;
  u8.set(new Uint8Array(f130.stack), PROG + 0x100);
  u8.set(new Uint8Array([4, 0x40, 0x9c, 0x00, 0x00, 4, 5, 0, 0, 0, 22, 1, 0x2f, 0x01, 0]), PROG + 0x200);
  // initial data for f130 (7 at DATA+8)
  new DataView(e.memory.buffer).setInt32(DATA + 8, 7, true);
  const measure = (fn, iters, kind) => {
    const ts = [];
    for (let k = 0; k < 9; k++) {
      const t0 = performance.now();
      fn(iters, kind);
      const t1 = performance.now();
      ts.push((t1 - t0) * 1e6 / iters);
    }
    return { median: median(ts), min: min(ts) };
  };
  const IT = 500000;
  // warm all functions first
  e.direct_into(1000); e.call_into(1000, 0); e.call_into(1000, 1); e.call_into(1000, 2); e.bench_callout(1000, 1); e.bench_direct_regs(1000, 1);
  return {
    direct: measure(e.direct_into, IT, 0),
    enter_empty: measure(e.call_into, IT, 0),
    enter_f130: measure(e.call_into, IT, 1),
    enter_call: measure(e.call_into, IT, 2),
    callout: measure(e.bench_callout, IT, 1),
    direct_regs: measure(e.bench_direct_regs, IT, 1),
  };
}
if (process.argv[2] === "child") {
  process.stdout.write(JSON.stringify(child(process.argv[3])));
} else {
  const opts = process.argv.slice(2).length ? process.argv.slice(2) : ["z", "s"];
  const out = {};
  for (const opt of opts) {
    const runs = [];
    for (let i = 0; i < 5; i++) {
      const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), "child", opt], { encoding: "utf8" });
      if (r.status !== 0) throw new Error(r.stderr);
      runs.push(JSON.parse(r.stdout));
    }
    const keys = Object.keys(runs[0]);
    out[opt] = {};
    for (const k of keys) {
      out[opt][k] = { median: median(runs.map(r => r[k].median)), min: min(runs.map(r => r[k].min)) };
      console.log(`${opt} ${k.padEnd(14)} ${out[opt][k].median.toFixed(2)} ns/call (min ${out[opt][k].min.toFixed(2)})`);
    }
  }
  console.log(JSON.stringify(out));
}
