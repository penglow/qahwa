// Writes every variant of every workload to ../out/<workload>/<variant>.wasm
import { mkdirSync, writeFileSync, readdirSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
const here = fileURLToPath(new URL('.', import.meta.url));
const root = fileURLToPath(new URL('../../../', import.meta.url));
export const slug = (v) => v.replace(/[^a-z0-9+%-]+/gi, '_');
const only = process.argv[2];
for (const f of readdirSync(here).sort()) {
  if (!f.endsWith('.mjs') || ['build.mjs', 'prelude.mjs'].includes(f)) continue;
  const w = (await import('./' + f)).default;
  if (only && w.name !== only) continue;
  const dir = `${here}../out/${w.name}`;
  mkdirSync(dir, { recursive: true });
  for (const [v, make] of Object.entries(w.variants)) {
    const base = `${dir}/${slug(v)}`;
    writeFileSync(base + '.wat', make());
    try {
      execFileSync(`${root}.tools/bin/wasm-tools`, ['parse', base + '.wat', '-o', base + '.wasm'], { stdio: 'pipe' });
      execFileSync(`${root}.tools/bin/wasm-tools`, ['validate', '--features', 'all', base + '.wasm'], { stdio: 'pipe' });
    } catch (e) { console.error(`${w.name}/${v}: ${e.stderr}`); process.exitCode = 1; }
  }
  writeFileSync(`${dir}/meta.json`, JSON.stringify({ name: w.name, arg: w.arg, java: w.java, order: Object.keys(w.variants) }));
}
