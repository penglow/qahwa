// warm.mjs OUT FILE.java...: how often each block runs during compile, without alloc (unpacking the library)
import { readFileSync, writeFileSync } from "node:fs";
import { load } from "../../host/compiler.mjs";
const [out, ...paths] = process.argv.slice(2); const bytes = readFileSync("target/cold-code/count.wasm");
const I = WebAssembly.Instance; let cov;
WebAssembly.Instance = function (...p) {
  const ex = new I(...p).exports; cov = ex.cov;
  const wrapped = {};
  for (const k of Object.keys(ex)) wrapped[k] = ex[k];
  wrapped.compile = (at, len) => { new Uint32Array(cov.buffer).fill(0); return ex.compile(at, len); };
  return { exports: wrapped };
};
const n = new Float64Array(1 << 18); let ok = 0;
for (const p of paths) { const c = load(bytes); let r; try { r = c([{ name: p.split("/").pop(), text: readFileSync(p) }]); } catch (e) { console.log(p, String(e)); continue; }
  if (!r.module) continue; ok++; const m = new Uint32Array(cov.buffer); for (let i = 0; i < m.length; i++) n[i] += m[i]; }
writeFileSync(out, new Uint8Array(n.buffer)); console.log(out, "valid", ok);
