// Benchmark decoder_v2 variants vs baseline decoder.rs on the exact unchanged workload.
import { readFileSync, writeFileSync, existsSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../../..");
const median = a => { const b = [...a].sort((x, y) => x - y); return b[b.length >> 1]; };
const min = a => Math.min(...a);

const VARIANTS = process.argv.slice(3).length ? process.argv.slice(3) : [
  "decoder-z", "decoder-2",
  "dec_v2_lut12-z", "dec_v2_lut12-2",
  "dec_v2_lut9-z", "dec_v2_lut9-2",
  "dec_v2_lut8-z", "dec_v2_lut8-2",
  "dec_v2_canon-z", "dec_v2_canon-2",
];

function child(name) {
  const meta = JSON.parse(readFileSync(join(root, "target/dense-form/decode-40k.json"), "utf8"));
  const blob = readFileSync(join(root, "target/dense-form/decode-40k.bin"));
  const decPath = join(root, `target/dense-form/wasm/${name}.wasm`);
  const decMod = new WebAssembly.Module(readFileSync(decPath));
  const de = new WebAssembly.Instance(decMod).exports;
  const u8 = new Uint8Array(de.memory.buffer);
  u8.set(blob, 0x20000);
  const r = de.decode_all(0x20000, blob.length, 0x70000, 0x30000) >>> 0;
  const ok = r === meta.checksum;

  const allTs = [];
  for (let k = 0; k < 21; k++) {
    const t0 = performance.now();
    de.decode_all(0x20000, blob.length, 0x70000, 0x30000);
    const t1 = performance.now();
    allTs.push(t1 - t0);
  }
  let initMsMedian = null, initMsMin = null, runsMsMedian = null, runsMsMin = null;
  if (de.dec_init && de.dec_runs) {
    const initTs = [];
    for (let k = 0; k < 21; k++) {
      const t0 = performance.now();
      de.dec_init(0x20000, blob.length, 0x30000);
      const t1 = performance.now();
      initTs.push(t1 - t0);
    }
    de.dec_init(0x20000, blob.length, 0x30000);
    const runsTs = [];
    for (let k = 0; k < 21; k++) {
      const t0 = performance.now();
      de.dec_runs(0x70000, 0x30000);
      const t1 = performance.now();
      runsTs.push(t1 - t0);
    }
    initMsMedian = median(initTs); initMsMin = min(initTs);
    runsMsMedian = median(runsTs); runsMsMin = min(runsTs);
  }
  const rawPath = decPath.replace(/\.wasm$/, "-raw.wasm");
  return {
    name, ok, checksum: r, expected: meta.checksum, instructions: meta.instructions,
    bytes: readFileSync(decPath).length,
    rawBytes: existsSync(rawPath) ? readFileSync(rawPath).length : null,
    decodeMsMedian: median(allTs), decodeMsMin: min(allTs),
    nsPerInstr: median(allTs) * 1e6 / meta.instructions,
    initMsMedian, initMsMin, runsMsMedian, runsMsMin,
    runsNsPerInstr: runsMsMedian !== null ? runsMsMedian * 1e6 / meta.instructions : null,
  };
}

if (process.argv[2] === "child") {
  process.stdout.write(JSON.stringify(child(process.argv[3])));
} else {
  const names = process.argv.slice(2).length ? process.argv.slice(2) : VARIANTS;
  const out = {};
  for (const name of names) {
    const runs = [];
    for (let i = 0; i < 5; i++) {
      const r = spawnSync(process.execPath, ["--liftoff-only", fileURLToPath(import.meta.url), "child", name], { encoding: "utf8" });
      if (r.status !== 0) throw new Error(`${name}: ${r.stderr}`);
      runs.push(JSON.parse(r.stdout));
    }
    const o = { ...runs[0] };
    for (const k of ["decodeMsMedian", "decodeMsMin", "initMsMedian", "initMsMin", "runsMsMedian", "runsMsMin"]) {
      if (o[k] !== null) o[k] = median(runs.map(x => x[k]));
    }
    o.nsPerInstr = o.decodeMsMedian * 1e6 / o.instructions;
    o.runsNsPerInstr = o.runsMsMedian !== null ? o.runsMsMedian * 1e6 / o.instructions : null;
    out[name] = o;
    const split = o.initMsMedian !== null
      ? `init ${o.initMsMedian.toFixed(3)} + runs ${o.runsMsMedian.toFixed(3)} (${o.runsNsPerInstr.toFixed(1)} ns)`
      : "-";
    console.log(`${name.padEnd(18)} ${String(o.bytes).padStart(5)} B (raw ${String(o.rawBytes).padStart(5)}) ok=${o.ok} all=${o.decodeMsMedian.toFixed(3)}ms (min ${o.decodeMsMin.toFixed(3)}, ${o.nsPerInstr.toFixed(1)} ns) | ${split}`);
  }
  writeFileSync(join(root, "target/dense-form/dec-v2.json"), JSON.stringify(out, null, 1));
}
