import { Worker, isMainThread, workerData, parentPort } from 'node:worker_threads';
import { fileURLToPath } from 'node:url';
import { assemble } from './lib.mjs';
// kinds: [params, param type, locals, local type, operands kept on the stack across the call]
const cases = [];
for (const [t, c] of [['i32', '(i32.const 0)'], ['i64', '(i64.const 0)'], ['f64', '(f64.const 0)'], ['eqref', '(ref.null eq)']])
  for (const [p, l, o] of [[0,0,0],[1,0,0],[2,0,0],[4,0,0],[8,0,0],[16,0,0],[0,1,0],[0,4,0],[0,16,0],[0,64,0],[0,200,0],[0,0,1],[0,0,4],[0,0,16],[4,16,4]])
    cases.push({ t, c, p, l, o });
const fns = cases.map(({ t, c, p, l, o }, i) => `(func $f${i} (export "f${i}") ${'(param ' + t + ')'.concat('').repeat(1)} ${''}`);
const wat = `(module (global $d (export "d") (mut i32) (i32.const 0)) (global $z (mut i32) (i32.const 1))
${cases.map(({ t, c, p, l, o }, i) => `(func $f${i} ${`(param ${t}) `.repeat(p)} ${`(local ${t}) `.repeat(l)}
 (global.set $d (i32.add (global.get $d) (i32.const 1)))
 ${Array.from({ length: l }, (_, k) => `(local.set ${p + k} ${p ? `(local.get 0)` : c})`).join(' ')}
 ${`${c} `.repeat(o)} ${Array.from({ length: p }, (_, k) => `(local.get ${k})`).join(' ')} (if (global.get $z) (then ${''}))
 (call $f${i} ${''}) ${'drop '.repeat(o)} ${Array.from({ length: l }, (_, k) => `(drop (local.get ${p + k}))`).join(' ')})
(func (export "f${i}") (call $f${i} ${`${c} `.repeat(p)}))`).join('\n')})`;
if (isMainThread) {
  const bytes = assemble(wat);
  const w = new Worker(fileURLToPath(import.meta.url), { workerData: bytes });
  w.on('message', (r) => {
    console.log(process.version, 'worker, default stack');
    const total = (4 * 1024 - 192) * 1024;
    cases.forEach((c, i) => console.log(`${c.t} params ${c.p} locals ${c.l} operands ${c.o}: depth ${r[i]}, about ${(total / r[i]).toFixed(1)} bytes`));
  });
} else {
  const x = new WebAssembly.Instance(new WebAssembly.Module(workerData)).exports;
  parentPort.postMessage(cases.map((_, i) => { x.d.value = 0; try { x['f' + i](); } catch (e) { if (!(e instanceof RangeError)) throw e; } return x.d.value; }));
}
