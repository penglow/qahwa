// Run through tools/bench: fresh process per sample. `node measure.mjs` prints the tables as Markdown.
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
const here = new URL('.', import.meta.url).pathname;
if (process.argv[2]) {
  const [form, n] = [process.argv[2], +process.argv[3]];
  const bytes = readFileSync(`${here}out/${form}.wasm`);
  const t0 = performance.now();
  const x = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports; x.setup();
  const f = form === 'tree' ? x.trees : x.copies;
  const t1 = performance.now(); const len = f(n); const cold = performance.now() - t1;
  const r = []; for (let i = 0; i < 100; i++) { const s = performance.now(); f(n); r.push(performance.now() - s); }
  r.sort((a, b) => a - b); console.log(len, cold * 1e3, r[0] * 1e3, r[50] * 1e3, (t1 - t0) * 1e3);
} else {
  const med = a => a.sort((x, y) => x - y)[a.length >> 1], q = x => x.toFixed(1);
  console.log('| Build | Methods | Form | Bytes | Cold min | Cold median | Warm min | Warm median | Load + setup median |\n|---|---:|---|---:|---:|---:|---:|---:|---:|');
  for (const kind of ['native', 'wasm', 'wasm, compiled first']) for (const n of [50, 100, 300]) {
    const s = { tree: [], copy: [] };
    for (let i = 0; i < 15; i++) for (const f of ['tree', 'copy']) {
      const out = kind === 'native' ? execFileSync(`${here}target/release/tree-emit`, [f, n]) : execFileSync(process.execPath, ['--liftoff-only', ...(kind === 'wasm' ? [] : ['--no-wasm-lazy-compilation']), `${here}measure.mjs`, f, n]);
      s[f].push(`${out}`.trim().split(' ').map(Number)); }
    for (const f of ['tree', 'copy']) { const c = i => s[f].map(r => r[i]);
      console.log(`| ${kind} | ${n} | ${f} | ${s[f][0][0]} | ${q(Math.min(...c(1)))} | ${q(med(c(1)))} | ${q(Math.min(...c(2)))} | ${q(med(c(3)))} | ${kind !== 'native' ? q(med(c(4))) : ''} |`); }
  }
}
