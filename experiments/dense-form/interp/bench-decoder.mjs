// Decoder size, speed, and the 40k-decode + 150k-execute load.
import { readFileSync, writeFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../../..");
const median = a => [...a].sort((x, y) => x - y)[a.length >> 1];
const min = a => Math.min(...a);

function child(opt) {
  const meta = JSON.parse(readFileSync(join(root, "target/dense-form/decode-40k.json"), "utf8"));
  const blob = readFileSync(join(root, "target/dense-form/decode-40k.bin"));
  const decPath = join(root, `target/dense-form/wasm/decoder-${opt}.wasm`);
  const decMod = new WebAssembly.Module(readFileSync(decPath));
  const de = new WebAssembly.Instance(decMod).exports;
  const u8 = new Uint8Array(de.memory.buffer);
  u8.set(blob, 0x20000);
  const r = de.decode_all(0x20000, blob.length, 0x70000, 0x30000) >>> 0;
  const ok = r === meta.checksum;
  const ts = [];
  for (let k = 0; k < 21; k++) {
    const t0 = performance.now();
    de.decode_all(0x20000, blob.length, 0x70000, 0x30000);
    const t1 = performance.now();
    ts.push(t1 - t0);
  }
  // execution load on the chosen stack interpreter (same as question 2)
  const programs = JSON.parse(readFileSync(join(root, "target/dense-form/programs.json"), "utf8"));
  const stackMod = new WebAssembly.Module(readFileSync(join(root, "target/dense-form/wasm/stack-z.wasm")));
  const instances = programs.programs.map(() => new WebAssembly.Instance(stackMod).exports);
  const PROG = 0x20000, FRAME = 0x30000, STACK = 0x31000, INIT = 0x30080, DATA = 0x40000;
  const iters = programs.programs.map(p => Math.max(1, Math.round(150000 / (3 * p.wasm_instructions))));
  const execTs = [];
  for (let k = 0; k < 21; k++) {
    // reset data and programs before each sample
    for (let j = 0; j < programs.programs.length; j++) {
      const p = programs.programs[j];
      const se = instances[j];
      const S = new Uint8Array(se.memory.buffer);
      const SDV = new DataView(se.memory.buffer);
      S.fill(0, DATA, DATA + 0x10000);
      for (const [off, val, size] of p.init_data) {
        if (size === 1) S[DATA + off] = val; else SDV.setInt32(DATA + off, val, true);
      }
      const init = new Int32Array(se.memory.buffer, INIT, 8);
      for (let i = 0; i < 8; i++) init[i] = p.init_locals[i] ?? 0;
      S.set(new Uint8Array(p.stack), PROG);
    }
    if (k === 0) programs.programs.forEach((p, j) => {
      const S = new Uint8Array(instances[j].memory.buffer);
      if (!p.stack.every((byte, i) => S[PROG + i] === byte)) throw new Error(p.name + " was overwritten");
    });
    const t0 = performance.now();
    for (let j = 0; j < programs.programs.length; j++) instances[j].run(PROG, FRAME, STACK, INIT, iters[j]);
    const t1 = performance.now();
    execTs.push(t1 - t0);
  }
  const execInstr = programs.programs.reduce((s, p, j) => s + iters[j] * p.wasm_instructions, 0);
  return {
    opt, ok, checksum: r, expected: meta.checksum, instructions: meta.instructions,
    bytes: readFileSync(decPath).length, rawBytes: readFileSync(join(root, `target/dense-form/wasm/decoder-${opt}-raw.wasm`)).length,
    decodeMsMedian: median(ts), decodeMsMin: min(ts),
    nsPerInstr: median(ts) * 1e6 / meta.instructions,
    execMsMedian: median(execTs), execMsMin: min(execTs), execInstr,
    combinedMsMedian: median(ts) + median(execTs), combinedMsMin: min(ts) + min(execTs),
  };
}
if (process.argv[2] === "child") process.stdout.write(JSON.stringify(child(process.argv[3])));
else {
  const out = {};
  for (const opt of ["z", "2"]) {
    const runs = [];
    for (let i = 0; i < 5; i++) {
      const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), "child", opt], { encoding: "utf8" });
      if (r.status !== 0) throw new Error(r.stderr);
      runs.push(JSON.parse(r.stdout));
    }
    const o = { ...runs[0] };
    for (const k of ["decodeMsMedian", "decodeMsMin", "execMsMedian", "execMsMin"]) o[k] = median(runs.map(x => x[k]));
    o.nsPerInstr = o.decodeMsMedian * 1e6 / o.instructions;
    o.combinedMsMedian = o.decodeMsMedian + o.execMsMedian;
    o.combinedMsMin = runs[0].combinedMsMin;
    out[opt] = o;
    console.log(`${opt}: bytes ${o.bytes} (raw ${o.rawBytes}) ok ${o.ok} decode ${o.decodeMsMedian.toFixed(3)} ms (${o.nsPerInstr.toFixed(1)} ns/instr) exec150k ${o.execMsMedian.toFixed(3)} ms combined ${o.combinedMsMedian.toFixed(3)} ms`);
  }
  writeFileSync(join(root, "target/dense-form/q2-decoder.json"), JSON.stringify(out, null, 1));
}
