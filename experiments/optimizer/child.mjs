// One module and input per fresh process. The parent checks the result.
import { readFileSync } from 'node:fs';

const [file, arg] = process.argv.slice(2);
const bytes = readFileSync(file);
const n = Number(arg);
const now = process.hrtime.bigint;
const micros = (end, start) => Number(end - start) / 1000;

// Prime the host API with an unrelated empty module outside the timed window.
new WebAssembly.Instance(new WebAssembly.Module(Uint8Array.of(0, 97, 115, 109, 1, 0, 0, 0)));
const start = now();
const { run } = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
const loaded = now();
const result = run(n);
const called = now();

const pilot = now();
for (let i = 0; i < 8; i++) run(n);
const k = Math.max(1, Math.min(25000, Math.ceil(16000 / micros(now(), pilot))));
const warm = [];
for (let sample = 0; sample < 9; sample++) {
  const start = now();
  let last;
  for (let i = 0; i < k; i++) last = run(n);
  warm.push(micros(now(), start) / k);
  if (!Object.is(last, result)) throw new Error('result changed between calls');
}
console.log(JSON.stringify({ result, load: micros(loaded, start), call: micros(called, loaded),
  first: micros(called, start), warm, callsPerBatch: k }));
