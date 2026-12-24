// node --liftoff-only run.mjs file.wasm : check against JS digits, then time.
import { readFileSync } from 'node:fs';
const bytes = readFileSync(process.argv[2]);
const { print, buf, memory } = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
const at = buf(), mem = new Uint8Array(memory.buffer);
const text = v => { const n = print(v); return String.fromCharCode(...mem.subarray(at, at + n)); };
const t0 = performance.now(); print(1234.56); const t1 = performance.now(); print(1.5e200); const t2 = performance.now();
console.log('first call', ((t1 - t0) * 1000).toFixed(0), 'us, second', ((t2 - t1) * 1000).toFixed(0), 'us');
const f = new Float64Array(20000), b = new BigUint64Array(f.buffer);
let x = 88172645463325252n;
for (let i = 0; i < b.length; i++) { x ^= x << 13n & (1n << 64n) - 1n; x ^= x >> 7n; x ^= x << 17n & (1n << 64n) - 1n; b[i] = x; }
const cents = Float64Array.from(f, (_, i) => (i * 7919 % 1000000) / 100);
const digits = s => { const [m, e] = s.replace('-', '').toLowerCase().split('e'); const [a, z = ''] = m.split('.');
  return (a + z).replace(/^0+/, '').replace(/0+$/, ''); };
let bad = 0;
for (const a of [f, cents]) for (const v of a) { const t = text(v); if (v === v && (Number(t) !== v || digits(t) !== digits(String(v)))) { if (bad++ < 5) console.log(v, t); } }
console.log('differences from JS digits:', bad, 'of', 2 * f.length);
console.log([1e7, 1e6, 0.001, 1e-4, 2e23, 5e-324, 1e-323, -0, 100, 1234567.5].map(text).join(' '));
for (const [name, a] of [['random bits', f], ['cents', cents]]) {
  const t = []; for (let r = 0; r < 15; r++) { const s = performance.now(); for (const v of a) print(v); t.push((performance.now() - s) * 1e6 / a.length); }
  t.sort((p, q) => p - q); console.log(name, 'min', t[0].toFixed(0), 'median', t[7].toFixed(0), 'ns'); }
