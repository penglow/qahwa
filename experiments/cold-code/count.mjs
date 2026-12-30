// count.mjs OUT FILE.java...: how often each block of the compiler runs, added up over all programs that compile
import { readFileSync, writeFileSync } from "node:fs";
import { load } from "../../host/compiler.mjs";
const [out, ...paths] = process.argv.slice(2); const bytes = readFileSync("target/cold-code/count.wasm");
const I = WebAssembly.Instance; let cov; WebAssembly.Instance = function (...p) { const i = new I(...p); cov = i.exports.cov; return i; };
const n = new Float64Array(1 << 18); let ok = 0;
for (const p of paths) { const c = load(bytes); let r; try { r = c([{ name: p.split("/").pop(), text: readFileSync(p) }]); } catch (e) { console.log(p, String(e)); continue; }
  if (!r.module) continue; ok++; const m = new Uint32Array(cov.buffer); for (let i = 0; i < m.length; i++) n[i] += m[i]; }
writeFileSync(out, new Uint8Array(n.buffer)); console.log(out, "valid", ok);
