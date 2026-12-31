// From the repository root, after tools/build:
// tools/bench mise x node@22 -- node --liftoff-only tools/speed/paths.mjs
import { readFileSync } from "node:fs";
import { load } from "../../host/compiler.mjs";
import { prepare } from "../../host/program.mjs";

const compile = load(readFileSync("compiler/target/qahwa.wasm"));
const source = (body) => `class Main { public static void main(String[] args) {\n${body}\n} }`;
const calls = "System.out.println(1);\n".repeat(2500);

function measure(name, work) {
  work();
  const times = Array.from({ length: 11 }, () => {
    const start = performance.now();
    work();
    return performance.now() - start;
  });
  console.log(name, times.sort((a, b) => a - b)[5].toFixed(3), "ms");
}

function build(text) {
  const result = compile([{ name: "Main.java", text }]);
  if (!result.module) throw Error(JSON.stringify(result));
  return result.module;
}

const main = readFileSync("tools/speed/Main.java");
measure("Compile Main", () => build(main));
for (const count of [1, 4]) {
  const methods = Array.from({ length: count }, (_, i) => `static void f${i}() {
${calls}}
`);
  const invoke = methods.map((_, i) => `f${i}();`).join(" ");
  const plain = `class Main { public static void main(String[] args) { ${invoke} }
${methods.join("")}}`;
  const escaped = "// \\u0061\n" + plain;
  measure(`Compile ${count * 2500} calls`, () => build(plain));
  measure(`Compile ${count * 2500} calls with an escape`, () => build(escaped));
}

function runtime(name, body) {
  const module = new WebAssembly.Module(build(source(body)));
  measure(name, () => {
    const { imports, start } = prepare(module, () => {});
    if (start(new WebAssembly.Instance(module, imports))) throw Error(name);
  });
}

const traces = "for (int i = 0; i < 500; i++) new Exception().printStackTrace();";
runtime("Print 500 traces", traces);
runtime("Print 500 traces with 2500 other call sites", `if (args.length > 0) {
${calls}}
${traces}`);
for (const expr of ['"x".repeat(100000)', 'new StringBuilder().repeat(128512, 100000)', 'new StringBuilder().repeat("xy", 100000)']) {
  runtime(expr, `for (int i = 0; i < 50; i++) System.out.println(${expr}.length());`);
}
