import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, readFileSync, statSync, writeFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

process.chdir(fileURLToPath(new URL(".", import.meta.url)));
assert.equal(process.versions.node.split(".")[0], "22");
const liftoff = process.execArgv.includes("--liftoff-only");
assert(liftoff || process.env.QF_TIERED, "set QF_TIERED=1 to run without --liftoff-only");
const samples = process.argv.includes("--verify") ? 1 : 15;
const warmups = 3;
const pad = 64;
const fields = ["error", "position", "depth", "tokens", "names", "nodes", "treeBytes",
  "tokenHash", "treeHash", "syntax", "lex", "parse", "walk"];
const variants = ["table/post", "table/indexed", "table/boxed", "simd/post", "bitmap/post"];

const repeat = (count, make) => Array.from({ length: count }, (_, i) => make(i)).join("");
const wrapped = (n, before, after) =>
  `class Nested { int run() { return ${before.repeat(n)}1${after.repeat(n)}; } }`;
const fixtures = [
  { name: "Ambiguous", source: readFileSync("java/Ambiguous.java", "utf8"), syntax: 1023 },
  { name: "Escapes", source: String.raw`class Escapes { int \u0061 = 1; }` },
  { name: "Parens64", source: wrapped(64, "(", ")") },
  { name: "Parens253", source: wrapped(253, "(", ")") },
  { name: "Parens254", source: wrapped(254, "(", ")"), error: 7 },
  { name: "Parens1100", source: wrapped(1100, "(", ")"), error: 7 },
  { name: "Unary1100", source: wrapped(1100, "!", ""), error: 7 },
  { name: "Types1100", source: `class Nested { ${"Box<".repeat(1100)}T${">".repeat(1100)} x; }`, error: 7 },
  { name: "Blocks1100", source: `class Nested { void f() { ${"{".repeat(1100)}${"}".repeat(1100)} } }`, error: 7 },
  { name: "LeftChain1024", source: wrapped(1024, "1 + ", "") },
  { name: "SpacedShift", source: "class SpacedShift { int f(int a, int b) { return a > > b; } }", error: 6 },
  { name: "module-info", source: "open module frontend.probe { requires java.base; }", error: 6 },
  { name: "PreviewTemplate", source: String.raw`class PreviewTemplate { String s = STR."item \{1}"; }`, error: 6 },
  {
    name: "Methods",
    source: `class Methods { ${repeat(800, i =>
      `int f${i}(int a, int b) { int x = a + b; return x >= b ? x >> 2 : b >>> 1; }\n`)} }`,
    timed: true,
  },
  {
    name: "LongRuns",
    source: `class LongRuns { ${repeat(256, i =>
      `String message${i} = "${"long string text ".repeat(10)}"; /* ${"comment text ".repeat(16)} */\n`)} }`,
    timed: true,
  },
];

mkdirSync("target/fixtures", { recursive: true });
for (const fixture of fixtures) {
  fixture.bytes = Buffer.from(fixture.source);
  fixture.path = `target/fixtures/${fixture.name}.java`;
  writeFileSync(fixture.path, fixture.bytes);
}

function native(path) {
  return function (fixture, variant, count) {
    const result = spawnSync(path, [fixture.path, variant, count], { encoding: "utf8", timeout: 10_000 });
    assert.ifError(result.error);
    assert.equal(result.status, 0, `${fixture.name} ${variants[variant]}: ${result.stderr || result.signal}`);
    return result.stdout.trim().split("\n").map(line => JSON.parse(line));
  };
}

function wasm(path) {
  const mod = new WebAssembly.Module(readFileSync(path));
  const { exports } = new WebAssembly.Instance(mod, { bench: { now: performance.now.bind(performance) } });
  const capacity = Math.max(...fixtures.map(fixture => fixture.bytes.length));
  const input = exports.reserve(capacity);
  assert(input > 0);
  return function (fixture, variant, count) {
    const len = fixture.bytes.length;
    const view = new Uint8Array(exports.memory.buffer, input, len + pad);
    view.set(fixture.bytes);
    view.fill(0, len);
    return Array.from({ length: count + warmups }, () => {
      const out = exports.run(input, len, variant);
      return Array.from(new Float64Array(exports.memory.buffer, out, fields.length));
    }).slice(warmups);
  };
}

const nativePath = build => `target/${build}/release/qfront-bench`;
const wasmPath = build => `target/${build}/wasm32-unknown-unknown/release/qfront.wasm`;
const builds = [
  ["native-full", nativePath("native-full"), native, [0, 1, 2, 3, 4]],
  ["wasm-full", wasmPath("wasm-full"), wasm, [0, 1, 2, 3, 4]],
];
if (samples > 1) {
  builds.push(
    ["native-post", nativePath("native-post"), native, [0]],
    ["native-post-z", nativePath("native-post-z"), native, [0]],
    ["wasm-dlmalloc", wasmPath("wasm-dlmalloc"), wasm, [0, 1, 2, 3, 4]],
    ["wasm-post", wasmPath("wasm-post"), wasm, [0]],
    ["wasm-post-z", wasmPath("wasm-post-z"), wasm, [0]],
    ["wasm-post-opt", "target/wasm-post-opt.wasm", wasm, [0]],
  );
}

const medMin = values => {
  values.sort((a, b) => a - b);
  return { median: values[values.length >> 1], min: values[0] };
};
const comparable = row => row.slice(0, 10).filter((_, i) => fields[i] !== "treeBytes");
const toRecord = row => Object.fromEntries(row.map((value, i) => [fields[i], value]));
const report = { liftoff, node: process.versions.node, v8: process.versions.v8, samples, warmups, builds: {}, fixtures: {}, timings: [] };
const references = new Map();

for (const [build, path, runner, modes] of builds) {
  report.builds[build] = statSync(path).size;
  const run = runner(path);
  for (const fixture of fixtures) {
    for (const variant of modes) {
      let rows;
      try {
        rows = run(fixture, variant, fixture.timed ? samples : 1);
      } catch (cause) {
        throw new Error(`${fixture.name}: ${build} ${variants[variant]}`, { cause });
      }
      const [first] = rows;
      if (!references.has(fixture.name)) {
        assert.equal(first[0], fixture.error ?? 0, fixture.name);
        if (fixture.syntax !== undefined) assert.equal(first[9], fixture.syntax, fixture.name);
        references.set(fixture.name, comparable(first));
        report.fixtures[fixture.name] = { bytes: fixture.bytes.length, ...toRecord(first.slice(0, 10)) };
      }
      for (const row of rows) {
        assert.deepEqual(comparable(row), references.get(fixture.name), `${fixture.name}: ${build} ${variants[variant]}`);
      }
      if (fixture.timed) {
        const timing = { fixture: fixture.name, build, variant: variants[variant], treeBytes: first[6] };
        for (let i = 10; i < fields.length; i++) timing[fields[i]] = medMin(rows.map(row => row[i]));
        timing.total = medMin(rows.map(row => row[10] + row[11] + row[12]));
        report.timings.push(timing);
      }
    }
  }
}
console.log(JSON.stringify(report, null, 2));
