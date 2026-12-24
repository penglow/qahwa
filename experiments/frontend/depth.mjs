// Largest nesting that parses without a stack overflow, per construct. Run through depth.sh.
import { readFileSync } from "node:fs";

const wasm = new WebAssembly.Module(readFileSync(new URL(
  "target/depth/target/wasm32-unknown-unknown/release/qfront.wasm", import.meta.url)));
const shapes = {
  parens: n => `class N{int f(){return ${"(".repeat(n)}1${")".repeat(n)};}}`,
  blocks: n => `class N{void f(){${"{".repeat(n)}${"}".repeat(n)}}}`,
  ifs: n => `class N{void f(boolean b){${"if(b){".repeat(n)}${"}".repeat(n)}}}`,
};
function ok(text) {
  const { exports } = new WebAssembly.Instance(wasm, { bench: { now: () => 0 } });
  const bytes = Buffer.from(text);
  const input = exports.reserve(bytes.length);
  new Uint8Array(exports.memory.buffer, input, bytes.length).set(bytes);
  try {
    const out = exports.run(input, bytes.length, 0);
    return new Float64Array(exports.memory.buffer, out, 1)[0] === 0;
  } catch (e) {
    if (!(e instanceof RangeError)) throw e;
    return false;
  }
}
const result = {};
for (const [name, make] of Object.entries(shapes)) {
  let low = 1, high = 1 << 20;
  while (low < high) {
    const mid = (low + high + 1) >> 1;
    if (ok(make(mid))) low = mid;
    else high = mid - 1;
  }
  result[name] = low;
}
console.log(process.execArgv.join(" ") || "(default flags)", JSON.stringify(result));
