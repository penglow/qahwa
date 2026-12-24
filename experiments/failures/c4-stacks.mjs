// What Error.stack gives for Wasm frames (traps and a host Error), and what capturing it costs.
import { assemble, header } from './lib.mjs';

header();
const bytes = assemble(`(module
  (import "host" "make" (func $make (result externref)))
  (type $box (struct (field i32)))
  (func $leaf (param $k i32) (result i32)
    (if (i32.eq (local.get $k) (i32.const 1)) (then (return (struct.get $box 0 (ref.null $box)))))
    (if (i32.eq (local.get $k) (i32.const 2)) (then (return (i32.div_s (i32.const 1) (i32.const 0)))))
    (drop (call $make))
    (i32.const 0))
  (func $rec (export "rec") (param $n i32) (param $k i32) (result i32)
    (if (result i32) (local.get $n)
      (then (call $rec (i32.sub (local.get $n) (i32.const 1)) (local.get $k)))
      (else (call $leaf (local.get $k))))))`);

let kept;
const x = new WebAssembly.Instance(new WebAssembly.Module(bytes), { host: { make: () => (kept = new Error()) } }).exports;
const top = (error) => error.stack.split('\n').slice(1, 4).map((line) => line.trim()).join(' | ');
for (const kind of [1, 2]) {
  try {
    x.rec(1, kind);
  } catch (error) {
    console.log(`${error.message} :: ${top(error)}`);
  }
}
x.rec(1, 0);
console.log(`host Error :: ${top(kept)}`);
console.log(`module bytes: ${bytes.length}`);

for (const limit of [10, Infinity]) {
  Error.stackTraceLimit = limit;
  for (const depth of [5, 50, 1000]) {
    for (const read of [false, true]) {
      const n = depth > 100 ? 100 : 1000;
      const times = [];
      for (let round = 0; round < 7; round++) {
        const start = process.hrtime.bigint();
        for (let i = 0; i < n; i++) {
          x.rec(depth, 0);
          if (read) kept.stack.length;
        }
        times.push(Number(process.hrtime.bigint() - start) / n / 1000);
      }
      times.sort((a, b) => a - b);
      console.log(
        `limit=${limit} depth=${depth} ${read ? 'capture+format' : 'capture only  '} ` +
          `median ${times[3].toFixed(1)} min ${times[0].toFixed(1)} us, frames ${kept.stack.split('\n').length - 1}`,
      );
    }
  }
}

// Which instruction is at each offset seen above.
const { execFileSync } = await import('node:child_process');
const tool = new URL('../../.tools/bin/wasm-tools', import.meta.url).pathname;
const listing = execFileSync(tool, ['print', '--print-offsets'], { input: bytes }).toString().split('\n');
for (const offset of ['49', '5a', '5d', '70', '75']) {
  console.log(`0x${offset}: ${listing.find((line) => new RegExp(`^\\(;@${offset} +;\\)`).test(line))?.split(';)')[1].trim()}`);
}
