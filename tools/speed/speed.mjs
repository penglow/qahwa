#!/usr/bin/env -S mise x node@22 -- node
// Measures the compiler: sizes, and the time of each pass in both builds, for tools/speed/Main.java.
// Usage: tools/bench tools/speed/speed.mjs    (takes about 5 seconds; prints rows for docs/speed.md)
//
// Cold: the first compilation in a fresh process, median of 21 processes. Warm: the fastest of 200 later
// ones in the same process, again the median. Node runs with --liftoff-only.
import { execFileSync } from "node:child_process";
import { readFileSync, statSync } from "node:fs";
import { join } from "node:path";
import { load } from "../../host/compiler.mjs";

const root = join(import.meta.dirname, "../..");
const input = join(root, "tools/speed/Main.java");
const target = join(root, "compiler/target/clock");
const module = join(target, "qahwa.wasm");

if (process.argv[2] === "child") {
  const passes = [];
  let last;
  let i = 0;
  let memory;
  const names = new TextDecoder();
  const clock = {
    done(at, count) {
      const took = performance.now() - last;
      if (passes[i]?.[0]) passes[i][2] = Math.min(passes[i][2], took);
      else passes[i] = [names.decode(new Uint8Array(memory.buffer, at, count)), took, Infinity];
      i++;
      last = performance.now();
    },
  };
  const bytes = readFileSync(module);
  const files = [{ name: "Main.java", text: readFileSync(input) }];
  const start = performance.now();
  // `load` keeps the memory to itself, so take it when the module is made.
  const Instance = WebAssembly.Instance;
  WebAssembly.Instance = function (...parts) {
    const instance = new Instance(...parts);
    memory = instance.exports.memory;
    return instance;
  };
  const compile = load(bytes, { clock });
  passes.push(["load", performance.now() - start, NaN]);
  let whole = Infinity;
  let first;
  for (let round = 0; round < 201; round++) {
    i = 1;
    last = performance.now();
    const begin = last;
    const { errors } = compile(files);
    if (errors) throw new Error(JSON.stringify(errors[0]));
    const took = performance.now() - begin;
    if (round === 0) first = took;
    else whole = Math.min(whole, took);
  }
  passes.push(["whole compilation", first, whole]);
  console.log(JSON.stringify(passes));
} else {
  const run = (command, args, options) => execFileSync(command, args, { encoding: "utf8", ...options });
  run("tools/build", [], { cwd: root });
  run("mise", "x rust -- cargo build --quiet --lib --profile wasm --features clock --target wasm32-unknown-unknown".split(" "), {
    cwd: join(root, "compiler"),
    env: { ...process.env, CARGO_TARGET_DIR: target, RUSTC_BOOTSTRAP: "1", RUSTFLAGS: "-Zlocation-detail=none" },
  });
  run(join(root, ".tools/binaryen/bin/wasm-opt"), ["-Oz", "--all-features", join(target, "wasm32-unknown-unknown/wasm/qahwa.wasm"), "-o", module]);
  const median = (list) => list.sort((a, b) => a - b)[list.length >> 1];
  const measure = (once) => {
    const runs = Array.from({ length: 21 }, once);
    return new Map(runs[0].map(([name], i) => [name, [1, 2].map((k) => median(runs.map((r) => r[i][k])))]));
  };
  const web = measure(() => JSON.parse(run(process.execPath, ["--liftoff-only", import.meta.filename, "child"])));
  const native = measure(() => {
    const rows = run(join(root, "compiler/target/release/qahwac"), ["time", input]).trim().split("\n").map((l) => l.split("\t"));
    const passes = rows.map(([name, cold, warm]) => [name, cold / 1000, warm / 1000]);
    return [...passes, ["whole compilation", ...[1, 2].map((k) => passes.reduce((sum, p) => sum + p[k], 0))]];
  });
  const cell = (n) => (n > 0 ? n.toFixed(2) : "");
  console.log("| Milliseconds | WebAssembly cold | warm | native cold | warm |\n|---|---:|---:|---:|---:|");
  for (const [name, times] of web) console.log(`| ${name} | ${[...times, ...(native.get(name) ?? [NaN, NaN])].map(cell).join(" | ")} |`);
  const size = (file) => statSync(join(root, file)).size;
  console.log(`\nWebAssembly build ${size("compiler/target/qahwa.wasm")} bytes, native build ${size("compiler/target/release/qahwac")} bytes.`);
}
