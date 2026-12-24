// Does a worker with resourceLimits turn WasmGC out-of-memory into an error its parent can report?
import { Worker } from 'node:worker_threads';
import { assemble } from './lib.mjs';

const bytes = assemble(`(module
  (type $a (array (mut i64)))
  (type $node (struct (field (ref null $node)) (field (ref $a))))
  (global $head (mut (ref null $node)) (ref.null $node))
  (func (export "retain") (param $len i32)
    (loop $l
      (global.set $head (struct.new $node (global.get $head) (array.new_default $a (local.get $len))))
      (br $l))))`);

const source = `
  const { workerData } = require('node:worker_threads');
  new WebAssembly.Instance(new WebAssembly.Module(workerData.bytes)).exports.retain(workerData.length);`;

console.log(`node ${process.version}, worker maxOldGenerationSizeMb=64 maxYoungGenerationSizeMb=16`);
for (const length of [10, 1000, 100000]) {
  const worker = new Worker(source, {
    eval: true,
    workerData: { bytes, length },
    resourceLimits: { maxOldGenerationSizeMb: 64, maxYoungGenerationSizeMb: 16 },
  });
  const start = Date.now();
  await new Promise((done) => {
    worker.on('error', (error) => console.log(`retain(${length}): parent got ${error.code} after ${Date.now() - start} ms`));
    worker.on('exit', done);
  });
}
console.log('parent survived');
