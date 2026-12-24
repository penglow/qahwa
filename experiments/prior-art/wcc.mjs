// Times xcc's C compiler, itself a WebAssembly module, compiling programs/hello.c to a .wasm file.
// Usage: node [--liftoff-only] wcc.mjs <directory with the unpacked wccfiles.zip> [runs]
import { closeSync, copyFileSync, mkdtempSync, openSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { WASI } from "node:wasi";

const root = process.argv[2];
const runs = Number(process.argv[3] ?? 20);
const work = mkdtempSync(join(tmpdir(), "wcc-"));
const here = dirname(fileURLToPath(import.meta.url));
copyFileSync(join(here, "programs/hello.c"), join(work, "main.c"));

const loadStart = performance.now();
const bytes = readFileSync(join(root, "usr/bin/cc"));
const module = new WebAssembly.Module(bytes);
const load = performance.now() - loadStart;

const log = openSync(join(work, "log.txt"), "w");
function run(module, args) {
  const wasi = new WASI({
    version: "preview1",
    args,
    preopens: { "/": work, "/usr": join(root, "usr"), "/tmp": work },
    stdout: log,
    stderr: log,
    returnOnExit: true,
  });
  return wasi.start(new WebAssembly.Instance(module, wasi.getImportObject()));
}

const times = [];
for (let i = 0; i < runs; i++) {
  const start = performance.now();
  const status = run(module, ["cc", "-o", "/a.wasm", "/main.c"]);
  times.push(performance.now() - start);
  if (status !== 0) {
    throw new Error(`cc exited with ${status}: ${readFileSync(join(work, "log.txt"), "utf8")}`);
  }
}

const output = readFileSync(join(work, "a.wasm"));
if (run(new WebAssembly.Module(output), ["a.wasm"]) !== 0) throw new Error("the compiled program failed");
closeSync(log);
const printed = readFileSync(join(work, "log.txt"), "utf8");
if (printed !== "Hello\n") throw new Error(`unexpected output: ${printed}`);
rmSync(work, { recursive: true });

const first = times[0];
const rest = times.slice(1).sort((a, b) => a - b);
const median = (rest[(rest.length - 1) >> 1] + rest[rest.length >> 1]) / 2;
const ms = (n) => n.toFixed(2);
console.log(`compiler ${bytes.length} bytes, output ${output.length} bytes`);
console.log(`load ${ms(load)} ms, first compile ${ms(first)} ms`);
console.log(`later compiles: median ${ms(median)} ms, minimum ${ms(rest[0])} ms (${rest.length} runs)`);
