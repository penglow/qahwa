import assert from 'node:assert/strict';
import { cpus, release } from 'node:os';
import { assemble, assemblerVersion, reference } from './kernels.mjs';

assert(process.execArgv.includes('--liftoff-only'), 'Run with --liftoff-only');

const variants = ['call', 'inline fresh', 'inline reused'];
const iterations = 1_000_000;
const rounds = 21;
const edgeSeeds = [0, 1, -1, 0x7fff_ffff, -0x8000_0000, 0x1234_5678];
const cases = Array.from({ length: rounds }, (_, round) => {
  const seed = Math.imul(round + 1, 0x9e37_79b9);
  return { seed, expected: reference(seed, iterations) };
});
assert.equal(new Set(edgeSeeds.map((seed) => reference(seed, 1))).size, edgeSeeds.length);
assert.equal(new Set(cases.map(({ expected }) => expected)).size, rounds);

console.log(`Node ${process.version}, V8 ${process.versions.v8}, ${assemblerVersion()}`);
console.log(`${process.platform} ${release()} ${process.arch}, ${cpus()[0].model}, --liftoff-only`);

const kernels = [0, 1, 2, 3, 4].flatMap((padding) => variants.map((variant) => {
  const label = `${variant}, padding ${padding}`;
  const bytes = assemble(variant, padding);
  assert(WebAssembly.validate(bytes), `${label}: Node rejected the module`);
  const { run } = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
  for (const seed of edgeSeeds) {
    for (const n of [0, 1, 2, 17, 1024]) {
      assert.equal(run(seed, n), reference(seed, n), `${label}: seed ${seed}, n ${n}`);
    }
  }
  for (const { seed, expected } of cases.slice(0, 3)) {
    assert.equal(run(seed, iterations), expected, `${label}: warmup seed ${seed}`);
  }
  const declared = padding + { call: 0, 'inline fresh': 10, 'inline reused': 5 }[variant];
  return { label, padding, variant, declared, bytes: bytes.length, run, samples: [] };
}));

for (const [round, { seed, expected }] of cases.entries()) {
  // Rotate the first case per round to distribute run-order effects.
  for (let i = 0; i < kernels.length; i++) {
    const kernel = kernels[(i + round) % kernels.length];
    const start = process.hrtime.bigint();
    const actual = kernel.run(seed, iterations);
    const elapsed = process.hrtime.bigint() - start;
    assert.equal(actual, expected, `${kernel.label}: timed seed ${seed}`);
    kernel.samples.push(Number(elapsed) / iterations);
  }
}

console.log(`Validated ${kernels.length} modules with wasm-tools and Node. All outputs matched the JS reference.`);
console.log(`${rounds} samples of ${iterations} iterations per module. Times are ns per iteration.`);
console.log('| Padding | Variant | Kernel locals | Wasm bytes | Median ns | Min ns |');
console.log('|---:|---|---:|---:|---:|---:|');
for (const { padding, variant, declared, bytes, samples } of kernels) {
  samples.sort((a, b) => a - b);
  console.log(`| ${padding} | ${variant} | ${declared} | ${bytes} | ${samples[rounds >> 1].toFixed(2)} | ${samples[0].toFixed(2)} |`);
}
