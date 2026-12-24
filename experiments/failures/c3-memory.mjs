// What happens when WasmGC allocation runs out of memory, or one array is too large. Each case is its own process.
import { spawnSync } from 'node:child_process';
import { assemble } from './lib.mjs';

const bytes = assemble(`(module
  (type $a (array (mut i64)))
  (type $node (struct (field (ref null $node)) (field (ref $a))))
  (global $head (mut (ref null $node)) (ref.null $node))
  (global $n (export "n") (mut i32) (i32.const 0))
  (func (export "retain") (param $len i32)
    (loop $l
      (global.set $head (struct.new $node (global.get $head) (array.new_default $a (local.get $len))))
      (global.set $n (i32.add (global.get $n) (i32.const 1)))
      (br $l)))
  (func (export "one") (param $len i32) (drop (array.new_default $a (local.get $len)))))`);

const child = `
  const bytes = Buffer.from(process.argv[1], 'base64');
  const x = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
  try { x[process.argv[2]](Number(process.argv[3])); console.log('returned'); }
  catch (e) { console.log('caught', e.constructor.name, e.message, 'after', x.n.value); }`;

const flags = ['--liftoff-only', '--max-old-space-size=256'];
console.log(`node ${process.version}, ${flags.join(' ')}`);
for (const [name, length] of [['retain', 1000], ['retain', 100000], ['one', 50_000_000], ['one', 2_000_000_000]]) {
  const run = spawnSync(process.execPath, [...flags, '-e', child, bytes.toString('base64'), name, String(length)], {
    encoding: 'utf8',
    timeout: 15000,
  });
  const fatal = run.stderr.split('\n').find((line) => /FATAL|heap out of memory|Fatal/.test(line)) ?? '';
  console.log(`${name}(${length}): status=${run.status} signal=${run.signal} ${run.stdout.trim()} ${fatal.trim()}`);
}
