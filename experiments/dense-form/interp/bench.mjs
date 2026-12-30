// Benchmark the plain-form interpreters in Node with --liftoff-only.
// Usage: node --liftoff-only experiments/dense-form/interp/bench.mjs
// Spawns child processes for first-run and warm measurements.
import { readFileSync, writeFileSync, existsSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../../..");
const progPath = join(root, "target/dense-form/programs.json");
const data = JSON.parse(readFileSync(progPath, "utf8"));
const PROG = 0x20000, FRAME = 0x30000, STACK = 0x31000, INIT = 0x30080, DATA = 0x40000;
const VARIANTS = ["stack", "pairs", "regs", "dispatch_loop", "dispatch_tail"];
const OPTS = ["z", "s"];

function wasmPath(variant, opt) { return join(root, `target/dense-form/wasm/${variant}-${opt}.wasm`); }
function bcFor(p, variant) { return variant === "pairs" ? p.pairs : variant === "regs" ? p.regs : p.stack; }

function setup(mod, p, variant) {
  const inst = new WebAssembly.Instance(mod);
  const e = inst.exports;
  const u8 = new Uint8Array(e.memory.buffer);
  u8.fill(0, DATA, DATA + 0x10000);
  const dv = new DataView(e.memory.buffer);
  for (const [off, val, size] of p.init_data) {
    if (size === 1) u8[DATA + off] = val;
    else dv.setInt32(DATA + off, val, true);
  }
  const init = new Int32Array(e.memory.buffer, INIT, 8);
  for (let i = 0; i < 8; i++) init[i] = p.init_locals[i] ?? 0;
  u8.set(new Uint8Array(bcFor(p, variant)), PROG);
  return { e, u8, dv };
}
function checksum(e) {
  const words = new Int32Array(e.memory.buffer, DATA, 0x10000 / 4);
  let sum = 0;
  for (let i = 0; i < words.length; i++) sum = (Math.imul(sum, 31) + words[i]) | 0;
  return sum;
}
function median(a) { const b = [...a].sort((x, y) => x - y); return b[b.length >> 1]; }
function min(a) { return Math.min(...a); }
function quantile(a, q) { const b = [...a].sort((x, y) => x - y); return b[Math.min(b.length - 1, Math.floor(b.length * q))]; }

function childFirst(variant, opt) {
  const bytes = readFileSync(wasmPath(variant, opt));
  const out = [];
  for (let pi = 0; pi < data.programs.length; pi++) {
    const p = data.programs[pi];
    const mod = new WebAssembly.Module(bytes);
    const { e } = setup(mod, p, variant);
    const t0 = performance.now();
    e.run(PROG, FRAME, STACK, INIT, 1);
    const t1 = performance.now();
    const sum = checksum(e);
    out.push({ name: p.name, ms: t1 - t0, sum, instr: p.wasm_instructions });
  }
  process.stdout.write(JSON.stringify(out));
}

function childWarm(variant, opt) {
  const bytes = readFileSync(wasmPath(variant, opt));
  const mod = new WebAssembly.Module(bytes);
  const results = {};
  let sums = {};
  let prepared = [];
  for (const p of data.programs) {
    const inst = setup(mod, p, variant);
    // warm up compile and caches
    inst.e.run(PROG, FRAME, STACK, INIT, 10);
    // reset data for checksum verification
    const inst2 = setup(mod, p, variant);
    inst2.e.run(PROG, FRAME, STACK, INIT, 1);
    sums[p.name] = checksum(inst2.e);
    prepared.push({ p, e: inst.e, inst: inst });
  }
  // warm per-program timing
  for (const { p, e } of prepared) {
    const targetInstr = 400000;
    const iters = Math.max(100, Math.round(targetInstr / p.wasm_instructions));
    // fresh data state not important for timing
    e.run(PROG, FRAME, STACK, INIT, 1000);
    const times = [];
    for (let k = 0; k < 7; k++) {
      const t0 = performance.now();
      e.run(PROG, FRAME, STACK, INIT, iters);
      const t1 = performance.now();
      times.push((t1 - t0) * 1e6 / (iters * p.wasm_instructions)); // ns per original wasm instr
    }
    results[p.name] = { iters, median: median(times), min: min(times), p25: quantile(times, 0.25) };
  }
  // load: 150,000 original wasm instructions executed across the three programs,
  // iterations distributed so each program executes the same number of original instructions.
  const loadIters = data.programs.map(p => Math.max(1, Math.round(150000 / (3 * p.wasm_instructions))));
  const loadTimes = [];
  for (let k = 0; k < 15; k++) {
    for (const { p, e } of prepared) setup(mod, p, variant); // not reassign; just for state? this creates new instances, ignore
    // use existing instances but data persists; that's fine and deterministic
    const t0 = performance.now();
    for (let j = 0; j < prepared.length; j++) prepared[j].e.run(PROG, FRAME, STACK, INIT, loadIters[j]);
    const t1 = performance.now();
    loadTimes.push(t1 - t0);
  }
  // compute actual instructions executed
  const loadInstr = data.programs.reduce((s, p, j) => s + loadIters[j] * p.wasm_instructions, 0);
  process.stdout.write(JSON.stringify({ sums, results, load: { msMedian: median(loadTimes), msMin: min(loadTimes), instr: loadInstr } }));
}

function runChild(mode, variant, opt) {
  const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), mode, variant, opt], { encoding: "utf8" });
  if (r.status !== 0) throw new Error(`child ${mode} ${variant} ${opt} failed: ${r.stderr}`);
  return JSON.parse(r.stdout);
}

if (process.argv[2] === "first") childFirst(process.argv[3], process.argv[4]);
else if (process.argv[2] === "warm") childWarm(process.argv[3], process.argv[4]);
else {
  const samples = 5;
  const out = { first: {}, warm: {}, sizes: {} };
  // sizes
  for (const opt of OPTS) for (const v of VARIANTS) {
    const f = wasmPath(v, opt), fr = wasmPath(v, opt).replace(/\.wasm$/, "-raw.wasm");
    out.sizes[`${v}-${opt}`] = { opt: existsSync(f) ? readFileSync(f).length : null, raw: existsSync(fr) ? readFileSync(fr).length : null };
  }
  console.log("sizes", JSON.stringify(out.sizes));
  for (const opt of OPTS) {
    for (const v of VARIANTS) {
      const firstRuns = [];
      for (let s = 0; s < samples; s++) firstRuns.push(runChild("first", v, opt));
      out.first[`${v}-${opt}`] = firstRuns[0].map((x, pi) => {
        const vals = firstRuns.map(r => r[pi].ms * 1e6 / r[pi].instr);
        return { name: x.name, instr: x.instr, nsMedian: median(vals), nsMin: min(vals), sum: x.sum };
      });
      const w = runChild("warm", v, opt);
      out.warm[`${v}-${opt}`] = w;
      console.log(`${opt} ${v}: first f1152 ${out.first[`${v}-${opt}`][2].nsMedian.toFixed(1)} ns/instr | warm f1152 ${w.results.f1152.median.toFixed(3)} ns/instr | load150k ${w.load.msMedian.toFixed(3)} ms (${w.load.instr} instr) | sums ${JSON.stringify(w.sums)}`);
    }
  }
  writeFileSync(join(root, "target/dense-form/q2.json"), JSON.stringify(out, null, 1));
}
