// Do WasmGC objects count against the case worker's heap limit (64 MB old, 16 MB young)?
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { Worker, isMainThread, parentPort, workerData } from 'node:worker_threads';
import { here } from './lib/common.mjs';

// Keeps a linked list of 1 MiB i32 arrays alive and reports each step.
const wat = `(module
  (import "h" "step" (func $step (param i32)))
  (type $data (array (mut i32)))
  (rec (type $node (struct (field $next (ref null $node)) (field $data (ref $data)))))
  (func (export "main") (param $limit i32) (local $head (ref null $node)) (local $n i32)
    (loop $more
      (local.set $head (struct.new $node (local.get $head) (array.new_default $data (i32.const 262144))))
      (local.set $n (i32.add (local.get $n) (i32.const 1)))
      (call $step (local.get $n))
      (br_if $more (i32.lt_u (local.get $n) (local.get $limit))))))`;

if (isMainThread) {
  const folder = mkdtempSync(path.join(os.tmpdir(), 'qahwa-gc-'));
  writeFileSync(path.join(folder, 'a.wat'), wat);
  execFileSync(path.join(here, '../../.tools/bin/wasm-tools'), ['parse', path.join(folder, 'a.wat'), '-o', path.join(folder, 'a.wasm')]);
  const bytes = readFileSync(path.join(folder, 'a.wasm'));
  rmSync(folder, { recursive: true, force: true });
  let held = 0;
  const worker = new Worker(new URL(import.meta.url), { workerData: bytes, resourceLimits: { maxOldGenerationSizeMb: 64, maxYoungGenerationSizeMb: 16 } });
  const timer = setTimeout(() => worker.terminate(), 8_000);
  worker.on('message', (n) => (held = n));
  worker.on('error', (error) => console.log('worker error:', error.code ?? error.message));
  worker.on('exit', () => {
    clearTimeout(timer);
    console.log(`MiB of WasmGC arrays held before the end: ${held} (asked for at most 512), node ${process.version}`);
  });
} else {
  new WebAssembly.Instance(new WebAssembly.Module(workerData), { h: { step: (n) => parentPort.postMessage(n) } }).exports.main(512);
}
