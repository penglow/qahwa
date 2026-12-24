// One fresh process: compile the module, then lex+parse+walk one file for the first time. Milliseconds.
// Needs repeat.sh to have run. Usage: node [--liftoff-only] cold.mjs
import { readFileSync } from "node:fs";

const wasm = readFileSync(new URL("target/wasm-post/wasm32-unknown-unknown/release/qfront.wasm", import.meta.url));
const source = readFileSync(new URL("target/fixtures/Methods.java", import.meta.url));
const start = performance.now();
const { exports } = new WebAssembly.Instance(new WebAssembly.Module(wasm), { bench: { now: () => performance.now() } });
const compiled = performance.now();
const input = exports.reserve(source.length);
new Uint8Array(exports.memory.buffer, input, source.length).set(source);
exports.run(input, source.length, 0);
const first = performance.now();
console.log(JSON.stringify([compiled - start, first - compiled]));
