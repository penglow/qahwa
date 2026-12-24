import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

assert.ok(process.execArgv.includes('--liftoff-only'));
const wasmTools = fileURLToPath(new URL('../../.tools/bin/wasm-tools', import.meta.url));
const wat = fileURLToPath(new URL('loops.wat', import.meta.url));
const bytes = execFileSync(wasmTools, ['parse', wat]);
execFileSync(wasmTools, ['validate', '-'], { input: bytes });
const module = new WebAssembly.Module(bytes);

const cases = [
  { name: 'per-access', checks: n => n, times: [] },
  { name: 'guarded-first-use', checks: n => Number(n > 0), times: [] },
  { name: 'proven-initialized', checks: () => 0, times: [] },
];

function sample({ name, checks }, n) {
  const exports = new WebAssembly.Instance(module).exports;
  const proven = name === 'proven-initialized';
  if (proven) exports.initialize();
  const run = exports[name];
  const start = process.hrtime.bigint();
  const result = run(n);
  const elapsed = process.hrtime.bigint() - start;
  assert.deepEqual(result, [7 * n, checks(n)], name);
  assert.equal(exports.initialized.value, Number(proven || n > 0), name);
  return Number(elapsed) / n;
}

const iterations = 20_000_000;
const rounds = 21;
for (const item of cases) {
  sample(item, 0);
  sample(item, 1);
  sample(item, iterations);
}
for (let round = 0; round < rounds; round++) {
  for (let offset = 0; offset < cases.length; offset++) {
    const item = cases[(round + offset) % cases.length];
    item.times.push(sample(item, iterations));
  }
}

console.log(`Node ${process.version}, V8 ${process.versions.v8}, ${process.arch}, --liftoff-only`);
console.log(`${rounds} samples of ${iterations} accesses per case, sum ${7 * iterations}`);
for (const { name, checks, times } of cases) {
  times.sort((a, b) => a - b);
  const median = times[(rounds - 1) / 2].toFixed(3);
  const min = times[0].toFixed(3);
  console.log(`${name} guards=${checks(iterations)} median=${median} min=${min} ns/access`);
}
