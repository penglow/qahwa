// Shared parts of the Liftoff experiments: assemble WAT, check the tier, time a function,
// and read the machine code that V8 prints.
import { execFileSync, spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

export const here = dirname(fileURLToPath(import.meta.url));
export const root = join(here, '../..');
export const target = join(here, 'target');
const wasmTools = join(root, '.tools/bin/wasm-tools');
mkdirSync(target, { recursive: true });

export function assemble(wat, name = 'm') {
  const hash = createHash('sha1').update(wat).digest('hex').slice(0, 12);
  const file = join(target, `${name.replace(/[^\w.-]/g, '_')}-${hash}`);
  if (!existsSync(file + '.wasm')) {
    writeFileSync(file + '.wat', wat);
    execFileSync(wasmTools, ['parse', file + '.wat', '-o', file + '.wasm'], { stdio: 'inherit' });
  }
  return file + '.wasm';
}

export const load = (file) => readFileSync(file);

export function validate(file, features) {
  const flags = features ? [`--features=${features}`] : [];
  execFileSync(wasmTools, ['validate', ...flags, file], { timeout: 10_000, stdio: 'inherit' });
}

export function median(a) {
  const s = [...a].sort((x, y) => x - y);
  return s.length % 2 ? s[s.length >> 1] : (s[s.length / 2 - 1] + s[s.length / 2]) / 2;
}

// Milliseconds for one call of f(n).
export function once(f, n) {
  const t = process.hrtime.bigint();
  f(n);
  return Number(process.hrtime.bigint() - t) / 1e6;
}

// Picks n so that a call takes about `ms`, then returns the time of one iteration in ns.
export function time(f, { ms = 8, runs = 15, start = 1000 } = {}) {
  let n = start;
  f(n);
  for (;;) {
    const t = once(f, n);
    if (t > ms / 2 || n >= 1e9) {
      n = Math.min(1e9, Math.max(1, Math.round((n * ms) / Math.max(t, 1e-3))));
      break;
    }
    n = Math.min(1e9, n * 4);
  }
  const samples = [];
  for (let i = 0; i < runs; i++) samples.push((once(f, n) * 1e6) / n);
  return { min: Math.min(...samples), median: median(samples), n };
}

// Needs --allow-natives-syntax. Throws when a function did not run in the tier we think it did.
export function checkTier(f, wanted, label) {
  const isLiftoff = new Function('f', 'return %IsLiftoffFunction(f)')(f);
  const isTurbofan = new Function('f', 'return %IsTurboFanFunction(f)')(f);
  const tier = isLiftoff ? 'liftoff' : isTurbofan ? 'turbofan' : 'unknown';
  if (tier !== wanted) throw new Error(`${label}: ran in ${tier}, expected ${wanted}`);
}

export const tierOfFlags = () =>
  process.execArgv.includes('--no-liftoff') ? 'turbofan' : 'liftoff';

// Machine code of function `index` as a list of { pc, text }, without out-of-line parts removed.
export function machineCode(file, index, flags = ['--liftoff-only'], node = process.execPath) {
  const script = `new WebAssembly.Module(require('fs').readFileSync(${JSON.stringify(file)}))`;
  const r = spawnSync(node, [...flags, '--no-wasm-lazy-compilation', '--print-wasm-code-function-index=' + index, '-e', script],
    { encoding: 'utf8', maxBuffer: 1 << 28 });
  const lines = r.stdout.split('\n');
  const from = lines.findIndex((l) => l.startsWith('Instructions (size'));
  if (from < 0) throw new Error('no code printed: ' + r.stdout.slice(0, 300) + r.stderr.slice(0, 300));
  const out = [];
  for (let i = from + 1; i < lines.length; i++) {
    const m = /^0x[0-9a-f]+\s+([0-9a-f]+)\s+[0-9a-f]+\s+(.*)$/.exec(lines[i]);
    if (!m) break;
    out.push({ pc: parseInt(m[1], 16), text: m[2].trim() });
  }
  return out;
}

export const f2 = (x) => (Math.abs(x) >= 100 ? x.toFixed(0) : Math.abs(x) >= 10 ? x.toFixed(1) : x.toFixed(2));

export function table(header, rows) {
  const all = [header, ...rows].map((r) => r.map(String));
  const width = header.map((_, i) => Math.max(...all.map((r) => r[i].length)));
  const line = (r) => '| ' + r.map((c, i) => (i ? c.padStart(width[i]) : c.padEnd(width[i]))).join(' | ') + ' |';
  console.log(line(all[0]));
  console.log('|' + width.map((w, i) => (i ? '-'.repeat(w + 1) + ':' : '-'.repeat(w + 2))).join('|') + '|');
  for (const r of all.slice(1)) console.log(line(r));
}
