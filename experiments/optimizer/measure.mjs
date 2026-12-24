// Run from the repository root through tools/bench with Node 22 --liftoff-only.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { optimize, passes } from './binaryen.mjs';
import { oracles } from './oracles.mjs';
import { lowerings } from './workloads/internal-form.mjs';

assert.match(process.version, /^v22\./);
assert(process.execArgv.includes('--liftoff-only'), 'start Node with --liftoff-only');
const checkOnly = process.argv.includes('--check');
const here = fileURLToPath(new URL('.', import.meta.url));
const wasm = fileURLToPath(new URL('../../.tools/bin/wasm-tools', import.meta.url));
const out = `${here}out/survey`;
mkdirSync(out, { recursive: true });
const fixtures = {
  'dispatch-boxing': [0, 1, 8, 19, 20, 127, 129, 512],
  'internal-form': [0, 1, 9, 10, 15, 16, 99, 100, 20000],
  list: [0, 1, 10, 11, 15, 16, 143, 144, 500],
  linked: [0, 1, 2, 42],
  tree: [0, 1, 2, 5, 8],
  matmul: [6, 7, 11],
  arith: [0, 1, 9, 10, 15, 16, 99, 100, 20000],
  stream: [1, 2, 5, 127, 1000],
  wordcount: [0, 1, 12, 13, 50, 1000],
  sort: [1, 2, 15, 16, 17, 39, 1024],
  builder: [0, 1, 2, 3, 27, 28, 271, 272],
};
const now = process.hrtime.bigint;
const elapsedUs = (start) => Number(now() - start) / 1000;
const stats = (samples) => {
  const sorted = [...samples].sort((a, b) => a - b);
  return { median: sorted[Math.floor(sorted.length / 2)], min: sorted[0] };
};
const format = (n) => n.toFixed(n < 10 ? 3 : 2);
const cell = ({ median, min }) => `${format(median)} / ${format(min)}`;
const modules = {};
const compile = (args) => execFileSync(wasm, args, { timeout: 10000 });

function build(dir, index, wat) {
  const base = `${dir}/${index}`;
  writeFileSync(`${base}.wat`, wat);
  const bytes = compile(['parse', `${base}.wat`]);
  const file = `${base}.wasm`;
  execFileSync(wasm, ['strip', '--all', '-o', file], { input: bytes, timeout: 10000 });
  return file;
}

let checked = 0;
function verify(name, label, file, args) {
  compile(['validate', file]);
  const bytes = readFileSync(file);
  const module = new WebAssembly.Module(bytes);
  for (const arg of new Set(args)) {
    const { run } = new WebAssembly.Instance(module).exports;
    const expected = oracles[name](arg);
    for (let repeat = 0; repeat < 2; repeat++) {
      assert.equal(run(arg), expected, `${name}/${label} at n=${arg}, call ${repeat + 1}`);
      checked++;
    }
  }
  return bytes;
}

for (const [name, probes] of Object.entries(fixtures)) {
  const { default: workload } = await import(`./workloads/${name}.mjs`);
  const dir = `${out}/${name}`;
  mkdirSync(dir, { recursive: true });
  const rows = [];
  const args = [...probes, workload.arg];
  for (const [label, make] of Object.entries(workload.variants)) {
    const wat = make();
    const file = build(dir, rows.length, wat);
    rows.push({ label, file, size: verify(name, label, file, args).length });
  }
  modules[name] = { arg: workload.arg, rows };
  if (name === 'internal-form') {
    for (const [tree, ssa] of [[rows[0], rows[2]], [rows[1], rows[3]]]) {
      assert(readFileSync(tree.file).equals(readFileSync(ssa.file)), `${tree.label} != ${ssa.label}`);
    }
  }
  if (name === 'dispatch-boxing') {
    modules['dispatch-boxing tiny'] = { arg: 8, rows };
    const unused = Array.from({ length: 64 }, (_, i) =>
      `(func (param i32) (result i32) (i32.xor (local.get 0) (i32.const ${129 + i})))`).join('\n');
    const wat = workload.variants['virtual boxed']().trimEnd();
    const file = build(dir, 'extra', `${wat.slice(0, -1)}\n${unused})`);
    const label = 'virtual boxed + 64 unused functions';
    const size = verify(name, label, file, args).length;
    modules['dispatch-boxing unused'] = { arg: workload.arg, rows: [rows[0], { label, file, size }] };
  }
  if (name === 'list' || name === 'stream') {
    const extra = [];
    const input = rows[0].file;
    for (const [label, flags] of Object.entries(passes)) {
      const file = `${dir}/binaryen-${extra.length}.wasm`;
      optimize(input, file, flags);
      const size = verify(name, label, file, args).length;
      extra.push({ label, file, size, input, flags });
    }
    modules[`${name} binaryen`] = { arg: workload.arg, rows: [rows[0], ...extra] };
  }
}

console.log(`Validated ${new Set(Object.values(modules).flatMap(({ rows }) => rows.map(({ file }) => file))).size} modules and checked ${checked} Wasm results against independent JavaScript references.`);
if (checkOnly) process.exit(0);

console.log('\n## Lowering one checked-tree digit step to WAT\n');
console.log('| Form and quotient sharing | µs median / min |');
console.log('|---|---:|');
const lowerSamples = Object.fromEntries(Object.keys(lowerings).map((label) => [label, []]));
let sink = 0;
const batch = 4000;
const forms = Object.entries(lowerings);
for (let round = -2; round < 11; round++) {
  for (let i = 0; i < forms.length; i++) {
    const [label, lower] = forms[(i + round + forms.length) % forms.length];
    const start = now();
    for (let j = 0; j < batch; j++) sink += lower().length;
    const us = elapsedUs(start) / batch;
    if (round >= 0) lowerSamples[label].push(us);
  }
}
assert(sink > 0);
for (const [label, samples] of Object.entries(lowerSamples)) console.log(`| ${label} | ${cell(stats(samples))} |`);

const data = { node: process.version, v8: process.versions.v8, checked, lowerSamples, workloads: {} };
const timings = new Map();
for (const [group, { arg, rows }] of Object.entries(modules)) {
  console.log(`\n## ${group} (n = ${arg})\n`);
  console.log('| Variant | Bytes | Load µs | First call µs | First total µs | Warm µs | CLI ms |');
  console.log('|---|---:|---:|---:|---:|---:|---:|');
  const samples = new Map(rows.map((row) => [row, []]));
  const counts = group === 'dispatch-boxing' || group === 'dispatch-boxing tiny' ? 11 : 7;
  const expected = oracles[group.split(' ')[0]](arg);
  for (let round = 0; round < counts; round++) {
    for (let i = 0; i < rows.length; i++) {
      const row = rows[(i + round) % rows.length];
      const key = `${row.file}:${arg}`;
      if (timings.has(key)) continue;
      const child = execFileSync(process.execPath, ['--liftoff-only', `${here}child.mjs`, row.file, String(arg)], {
        encoding: 'utf8', timeout: 10000,
      });
      const result = JSON.parse(child);
      assert.equal(result.result, expected, `${group}/${row.label}, timed process ${round + 1}`);
      samples.get(row).push(result);
    }
  }
  const groupData = data.workloads[group] = {};
  for (const row of rows) {
    const { label, file, size, input, flags } = row;
    const key = `${file}:${arg}`;
    const runs = timings.get(key) ?? samples.get(row);
    timings.set(key, runs);
    const cli = [];
    if (input) {
      for (let i = 0; i < 5; i++) {
        const start = now();
        optimize(input, file, flags);
        cli.push(elapsedUs(start) / 1000);
      }
    }
    groupData[label] = { size, runs, cli };
    const phases = ['load', 'call', 'first'].map((field) => cell(stats(runs.map((r) => r[field]))));
    const warm = cell(stats(runs.flatMap((r) => r.warm)));
    console.log(`| ${label} | ${size} | ${phases.join(' | ')} | ${warm} | ${cli.length ? cell(stats(cli)) : '—'} |`);
  }
}
writeFileSync(`${out}/measurements.json`, JSON.stringify(data, null, 2) + '\n');
