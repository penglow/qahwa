// Compiles a Java program inside of Node and runs it, without starting a process or writing a file.
// Usage: node examples/node.mjs
import { readFileSync } from "node:fs";
import { load } from "../host/compiler.mjs";
import { run } from "../host/program.mjs";

const compile = load(readFileSync(new URL("../compiler/target/qahwa.wasm", import.meta.url)));
// Most of the first compilation is the engine getting ready. Do that before somebody waits.
compile([{ name: "Main.java", text: "class Main { }" }]);

const text = readFileSync(new URL("Greeting.java", import.meta.url), "utf8");
const result = compile([{ name: "Greeting.java", text }]);
if (result.module) {
  let input = new TextEncoder().encode("Ada\nLin\n");
  const read = (bytes) => {
    const n = Math.min(bytes.length, input.length);
    bytes.set(input.subarray(0, n));
    input = input.subarray(n);
    return n;
  };
  const write = (stream, bytes) => (stream === 1 ? process.stdout : process.stderr).write(bytes.slice());
  process.exitCode = run(result.module, write, ["Welcome"], { read });
} else {
  for (const e of result.errors ?? []) console.error(`${e.file}:${e.line}:${e.column}: ${e.message}`);
  if (result.cannotStart) console.error(result.cannotStart);
  process.exitCode = 1;
}
