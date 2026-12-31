// Follow-up benchmark comparing baseline vs optimized decoders and interpreters.
// Verifies byte-for-byte (op, digest) equality across all decoders against baseline decoder-z.
// Usage: node --liftoff-only experiments/dense-form/interp/bench-followup.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../../..");
const median = a => { const b = [...a].sort((x, y) => x - y); return b[b.length >> 1]; };
const min = a => Math.min(...a);

const DECODERS = [
  ["decoder-z", "decode-40k"],
  ["decoder-2", "decode-40k"],
  ["dec_v4-z", "decode-40k"],
  ["dec_v4-s", "decode-40k"],
  ["dec_qdf1-z", "qdf1-first-40k"],
  ["dec_qdf1_tiny-z", "qdf1-first-40k"],
  ["dec_qdf1_micro-z", "qdf1-first-40k"],
  ["dec_qdf2-z", "qdf2-40k"],
  ["dec_qdf2-s", "qdf2-40k"],
  ["dec_qdf2_fast-z", "qdf2-40k"],
  ["dec_qdf2_fast-s", "qdf2-40k"],
];

const INTERPS = [
  "stack-z", "stack-s",
  "stack_v2-z", "stack_v2-s",
  "regs-z", "regs-s",
  "regs_v2-z", "regs_v2-s",
  "pairs-s",
];

const EXP_SUMS = { f130: -891386341, f684: 2084500504, f1152: 1343158088 };
const PROG = 0x20000, FRAME = 0x30000, STACK = 0x31000, INIT = 0x30080, DATA = 0x40000;

function runDecoder(name, blobName) {
  const meta = JSON.parse(readFileSync(join(root, `target/dense-form/${blobName}.json`), "utf8"));
  const blob = readFileSync(join(root, `target/dense-form/${blobName}.bin`));
  const p = join(root, `target/dense-form/wasm/${name}.wasm`);
  const pr = p.replace(/\.wasm$/, "-raw.wasm");
  const mod = new WebAssembly.Module(readFileSync(p));
  const de = new WebAssembly.Instance(mod).exports;
  new Uint8Array(de.memory.buffer).set(blob, 0x20000);
  const ck = de.decode_all(0x20000, blob.length, 0x70000, 0x30000) >>> 0;
  // Also compare full decoded buffer against baseline decoder-z
  const refMeta = JSON.parse(readFileSync(join(root, "target/dense-form/decode-40k.json"), "utf8"));
  const refBlob = readFileSync(join(root, "target/dense-form/decode-40k.bin"));
  const refDe = new WebAssembly.Instance(new WebAssembly.Module(readFileSync(join(root, "target/dense-form/wasm/decoder-z.wasm")))).exports;
  new Uint8Array(refDe.memory.buffer).set(refBlob, 0x20000);
  refDe.decode_all(0x20000, refBlob.length, 0x70000, 0x30000);
  const refWords = new Uint32Array(refDe.memory.buffer, 0x70000, refMeta.instructions * 2);
  const gotWords = new Uint32Array(de.memory.buffer, 0x70000, meta.instructions * 2);
  let diffs = 0;
  if (meta.instructions !== refMeta.instructions) diffs = -1;
  else {
    for (let i = 0; i < refWords.length; i++) if (gotWords[i] !== refWords[i]) diffs++;
  }
  const ts = [];
  for (let k = 0; k < 21; k++) {
    const t0 = performance.now();
    de.decode_all(0x20000, blob.length, 0x70000, 0x30000);
    ts.push(performance.now() - t0);
  }
  return {
    name, blobName,
    bytes: readFileSync(p).length,
    rawBytes: readFileSync(pr).length,
    instructions: meta.instructions,
    checksum: ck, expected: meta.checksum,
    ok: ck === meta.checksum && diffs === 0,
    diffs,
    decodeMsMedian: median(ts), decodeMsMin: min(ts),
    nsPerInstr: median(ts) * 1e6 / meta.instructions,
  };
}

function runInterp(name) {
  const progs = JSON.parse(readFileSync(join(root, "target/dense-form/programs.json"), "utf8")).programs;
  const isRegs = name.startsWith("regs");
  const isPairs = name.startsWith("pairs");
  const p = join(root, `target/dense-form/wasm/${name}.wasm`);
  const pr = p.replace(/\.wasm$/, "-raw.wasm");
  const mod = new WebAssembly.Module(readFileSync(p));
  const insts = progs.map(prog => {
    const e = new WebAssembly.Instance(mod).exports;
    const u8 = new Uint8Array(e.memory.buffer), dv = new DataView(e.memory.buffer);
    u8.fill(0, DATA, DATA + 0x10000);
    for (const [off, val, sz] of prog.init_data) {
      if (sz === 1) u8[DATA + off] = val; else dv.setInt32(DATA + off, val, true);
    }
    const init = new Int32Array(e.memory.buffer, INIT, 8);
    for (let i = 0; i < 8; i++) init[i] = prog.init_locals[i] ?? 0;
    u8.set(new Uint8Array(isRegs ? prog.regs : isPairs ? prog.pairs : prog.stack), PROG);
    e.run(PROG, FRAME, STACK, INIT, 1);
    const words = new Int32Array(e.memory.buffer, DATA, 0x10000 / 4);
    let sum = 0;
    for (let i = 0; i < words.length; i++) sum = (Math.imul(sum, 31) + words[i]) | 0;
    if (sum !== EXP_SUMS[prog.name]) throw new Error(`${name} ${prog.name} bad sum ${sum}`);
    return { prog, e };
  });
  const perProg = {};
  for (const { prog, e } of insts) {
    const iters = Math.max(200, Math.round(400000 / prog.wasm_instructions));
    e.run(PROG, FRAME, STACK, INIT, 500);
    const ts = [];
    for (let k = 0; k < 11; k++) {
      const t0 = performance.now();
      e.run(PROG, FRAME, STACK, INIT, iters);
      ts.push((performance.now() - t0) * 1e6 / (iters * prog.wasm_instructions));
    }
    perProg[prog.name] = { median: median(ts), min: min(ts) };
  }
  const loadIters = progs.map(prog => Math.max(1, Math.round(150000 / (3 * prog.wasm_instructions))));
  const loadInstr = progs.reduce((s, prog, j) => s + loadIters[j] * prog.wasm_instructions, 0);
  const loadTs = [];
  for (let k = 0; k < 21; k++) {
    const t0 = performance.now();
    for (let j = 0; j < insts.length; j++) insts[j].e.run(PROG, FRAME, STACK, INIT, loadIters[j]);
    loadTs.push(performance.now() - t0);
  }
  return {
    name,
    bytes: readFileSync(p).length,
    rawBytes: readFileSync(pr).length,
    ok: true,
    loadInstr,
    loadMsMedian: median(loadTs),
    loadMsMin: min(loadTs),
    loadNsPerInstr: median(loadTs) * 1e6 / loadInstr,
    perProg,
  };
}

function child(kind, name, blobName) {
  const res = kind === "dec" ? runDecoder(name, blobName) : runInterp(name);
  process.stdout.write(JSON.stringify(res));
}

if (process.argv[2] === "child") {
  child(process.argv[3], process.argv[4], process.argv[5]);
} else {
  const samples = 5;
  const out = { decoders: {}, interps: {} };
  console.log("=== DECODERS (5 processes x 21 runs; 40,463 instr; full (op,digest) diff check) ===");
  for (const [name, blobName] of DECODERS) {
    const runs = [];
    for (let i = 0; i < samples; i++) {
      const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), "child", "dec", name, blobName], { encoding: "utf8" });
      if (r.status !== 0) throw new Error(`${name}: ${r.stderr}`);
      const result = JSON.parse(r.stdout);
      if (!result.ok) throw new Error(`${name} failed verification: ${r.stdout}`);
      runs.push(result);
    }
    const o = { ...runs[0] };
    o.decodeMsMedian = median(runs.map(x => x.decodeMsMedian));
    o.decodeMsMin = min(runs.map(x => x.decodeMsMin));
    o.nsPerInstr = o.decodeMsMedian * 1e6 / o.instructions;
    out.decoders[name] = o;
    console.log(`${name.padEnd(17)} ${blobName.padEnd(15)} ${String(o.bytes).padStart(4)}B (raw ${String(o.rawBytes).padStart(4)}) ok=${o.ok} diffs=${o.diffs} med=${o.decodeMsMedian.toFixed(3)}ms min=${o.decodeMsMin.toFixed(3)}ms (${o.nsPerInstr.toFixed(1)} ns/i)`);
  }
  console.log("=== INTERPRETERS (5 processes x 21 runs; 150,021 instr across f130/f684/f1152) ===");
  for (const name of INTERPS) {
    const runs = [];
    for (let i = 0; i < samples; i++) {
      const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), "child", "int", name, ""], { encoding: "utf8" });
      if (r.status !== 0) throw new Error(`${name}: ${r.stderr}`);
      const result = JSON.parse(r.stdout);
      if (!result.ok) throw new Error(`${name} failed verification: ${r.stdout}`);
      runs.push(result);
    }
    const o = { ...runs[0] };
    o.loadMsMedian = median(runs.map(x => x.loadMsMedian));
    o.loadMsMin = min(runs.map(x => x.loadMsMin));
    o.loadNsPerInstr = o.loadMsMedian * 1e6 / o.loadInstr;
    for (const k of ["f130", "f684", "f1152"]) {
      o.perProg[k] = {
        median: median(runs.map(x => x.perProg[k].median)),
        min: min(runs.map(x => x.perProg[k].min)),
      };
    }
    out.interps[name] = o;
    console.log(`${name.padEnd(12)} ${String(o.bytes).padStart(4)}B (raw ${String(o.rawBytes).padStart(4)}) ok=${o.ok} load150k=${o.loadMsMedian.toFixed(3)}ms (min ${o.loadMsMin.toFixed(3)}, ${o.loadNsPerInstr.toFixed(2)} ns/i) | f130=${o.perProg.f130.median.toFixed(2)} f684=${o.perProg.f684.median.toFixed(2)} f1152=${o.perProg.f1152.median.toFixed(2)}`);
  }
  writeFileSync(join(root, "target/dense-form/followup.json"), JSON.stringify(out, null, 1));
}
