// Recursion depth of a small and a larger Wasm frame inside a worker, as Leet70 runs programs.
import { Worker } from 'node:worker_threads';
import { assemble } from './lib.mjs';

const bytes = assemble(`(module
  (global $d (export "d") (mut i32) (i32.const 0))
  (func $f (export "small") (global.set $d (i32.add (global.get $d) (i32.const 1))) (call $f))
  (func $g (export "big") (param i32 i32 i32 i32 i32 i32) (local i64 i64 i64 i64 i64 i64 i64 i64)
    (global.set $d (i32.add (global.get $d) (i32.const 1)))
    (call $g (local.get 0) (local.get 1) (local.get 2) (local.get 3) (local.get 4) (local.get 5))))`);

const source = `
  const { workerData, parentPort } = require('node:worker_threads');
  const x = new WebAssembly.Instance(new WebAssembly.Module(workerData)).exports;
  const out = [];
  for (const name of ['small', 'big']) {
    x.d.value = 0;
    try { x[name](0, 0, 0, 0, 0, 0); } catch (error) { out.push(name + ' ' + x.d.value + ' ' + error.constructor.name); }
  }
  parentPort.postMessage(out.join(', '));`;

console.log(`node ${process.version}, depth inside a worker`);
for (const stackSizeMb of [undefined, 16, 64]) {
  const worker = new Worker(source, { eval: true, workerData: bytes, resourceLimits: stackSizeMb ? { stackSizeMb } : {} });
  await new Promise((done) => {
    worker.on('message', (text) => console.log(`stackSizeMb=${stackSizeMb ?? 'default'}: ${text}`));
    worker.on('error', (error) => console.log(`stackSizeMb=${stackSizeMb}: ${error.message}`));
    worker.on('exit', (code) => {
      if (code) console.log(`  exit ${code}`);
      done();
    });
  });
}
