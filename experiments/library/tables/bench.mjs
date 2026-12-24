import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { deflateSync } from 'node:zlib';

assert(process.execArgv.includes('--liftoff-only'));
const dir = process.argv[2];
const modes = ['fixed', 'lazy', 'scan', 'eager'].map(name => {
  const bytes = readFileSync(`${dir}/${name}.wasm`);
  return { name, bytes, module: new WebAssembly.Module(bytes) };
});
console.log(`Node ${process.version} --liftoff-only; per fresh instance, module already compiled; 21 rounds of 64`);
for (const count of [1, 200]) {
  const results = modes.map(() => []);
  let expected;
  for (let round = -3; round < 21; round++) {
    for (let step = 0; step < modes.length; step++) {
      const index = (step + round + 4) % modes.length;
      let sum = 0;
      const start = performance.now();
      for (let i = 0; i < 64; i++) sum = new WebAssembly.Instance(modes[index].module).exports.lookup(count);
      const microseconds = (performance.now() - start) * 1000 / 64;
      expected ??= sum;
      assert.equal(sum, expected, modes[index].name);
      if (round >= 0) results[index].push(microseconds);
    }
  }
  for (const [index, mode] of modes.entries()) {
    const s = results[index].sort((a, b) => a - b);
    console.log(`${String(count).padStart(3)} lookups ${mode.name.padEnd(6)} median ${s[10].toFixed(1).padStart(7)} µs  ` +
      `min ${s[0].toFixed(1).padStart(7)} µs  module ${mode.bytes.length} B (deflate ${deflateSync(mode.bytes, { level: 9 }).length})`);
  }
}
