// Speed of each size build on the Methods fixture: fifteen runs after three warm-ups, lex+parse in ms.
// Run after ../repeat.sh and run.sh, under Node 22 with --liftoff-only.
import { readFileSync } from "node:fs";

const source = readFileSync(new URL("../target/fixtures/Methods.java", import.meta.url));
for (const name of ["opt3", "opts", "optz", "fmt", "std"]) {
  for (const file of ["wasm32-unknown-unknown/release/qfront.wasm", "o3.wasm", "oz.wasm"]) {
    const wasm = readFileSync(new URL(`../target/sizes/${name}/${file}`, import.meta.url));
    const { exports } = new WebAssembly.Instance(new WebAssembly.Module(wasm), { bench: { now: () => performance.now() } });
    const input = exports.reserve(source.length);
    new Uint8Array(exports.memory.buffer, input, source.length).set(source);
    const times = [];
    for (let i = 0; i < 18; i++) {
      const out = exports.run(input, source.length, 0);
      const [lex, parse] = new Float64Array(exports.memory.buffer, out + 10 * 8, 2);
      if (i >= 3) times.push(lex + parse);
    }
    times.sort((a, b) => a - b);
    console.log(name.padEnd(6), file.split("/").pop().padEnd(12), "median", times[7].toFixed(3), "min", times[0].toFixed(3));
  }
}
