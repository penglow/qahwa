// How large is the stack? A function calls itself until the engine stops it. Its frame has 48 bytes in every compiler
// of V8 if the engine cannot put the function into itself, which it does not do above 500 bytes: hence the `nop`s.
// Usage: node [--liftoff-only | --no-liftoff] c3-probe.mjs
import { Worker, isMainThread, parentPort, workerData } from "node:worker_threads";
import { fileURLToPath } from "node:url";
import { assemble } from "./lib.mjs";
const kinds = [["small", 0, 0], ["1 parameter", 1, 0], ["padded", 0, 600], ["padded, 1 parameter", 1, 600]];
const wat = `(module (global $d (export "d") (mut i32) (i32.const 0))
${kinds.map(([, p, pad], i) => `(func $f${i} ${"(param i32) ".repeat(p)} (global.set $d (i32.add (global.get $d) (i32.const 1))) ${"nop ".repeat(pad)} ${"(local.get 0)".repeat(p)} (call $f${i}))
(func (export "f${i}") ${"(i32.const 1) ".repeat(p)} (call $f${i}))`).join("\n")})`;
const measure = (bytes) => kinds.map(([name], i) => {
  const seen = new Map();
  let first;
  for (let k = 0; k < 300; k++) {
    const x = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
    const t = performance.now();
    try { x[`f${i}`](); } catch (e) { if (!(e instanceof RangeError)) throw e; }
    first ??= performance.now() - t;
    seen.set(x.d.value, (seen.get(x.d.value) ?? 0) + 1);
  }
  return `  ${name}: ${[...seen].map(([d, n]) => `${d} x${n}`).slice(0, 6).join(", ")}; first ${first.toFixed(2)} ms`;
});
if (isMainThread) {
  const bytes = assemble(wat);
  console.log(process.version, process.execArgv.join(" "), "\n main\n" + measure(bytes).join("\n"));
  new Worker(fileURLToPath(import.meta.url), { workerData: bytes }).on("message", (r) => console.log(" worker\n" + r.join("\n")));
} else parentPort.postMessage(measure(workerData));
