// Run from the repository root after tools/build. See docs/performance.md for the TeaVM files.
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { load } from "../../host/compiler.mjs";

const directory = process.argv[2];
const { load: loadTeaVM } = await import(pathToFileURL(join(directory, "compiler.wasm-runtime.mjs")));
const tea = (await loadTeaVM(readFileSync(join(directory, "compiler.wasm")))).exports.createCompiler();
tea.setSdk(new Int8Array(readFileSync(join(directory, "compile-classlib-teavm.bin"))));
tea.setTeaVMClasslib(new Int8Array(readFileSync(join(directory, "runtime-classlib-teavm.bin"))));
const qahwa = load(readFileSync("compiler/target/qahwa.wasm"));

async function teavm(name, text, mainClass) {
  tea.clearSourceFiles();
  tea.clearOutputFiles();
  tea.addSourceFile(name, text);
  if (!tea.compile() || !(await tea.generateWebAssembly({ outputName: "program", mainClass, asyncEnabled: false }))) {
    throw new Error("TeaVM failed on " + name);
  }
  return Uint8Array.from(tea.getWebAssemblyOutputFile("program.wasm"));
}

const programs = ["BinarySearch", "BfsGrid", "MatrixMultiply", "StreamBasics", "WordCount"].map((main) => {
  const name = main + ".java";
  return { main, name, text: readFileSync(join("tests/student", name), "utf8"), Qahwa: [], TeaVM: [] };
});

for (let round = 0; round < 20; round++) {
  for (const p of programs) {
    const { main, name, text } = p;
    for (const engine of round % 2 ? ["Qahwa", "TeaVM"] : ["TeaVM", "Qahwa"]) {
      const start = performance.now();
      const bytes = engine === "Qahwa" ? qahwa([{ name, text }], { main }).module : await teavm(name, text, main);
      const ms = performance.now() - start;
      if (!bytes || !WebAssembly.validate(bytes)) throw new Error(engine + " produced invalid Wasm for " + name);
      if (round >= 5) p[engine].push(ms);
    }
  }
}

const median = (times) => times.toSorted((a, b) => a - b)[Math.floor(times.length / 2)];
console.table(programs.map(({ main, Qahwa, TeaVM }) => ({
  program: main, "Qahwa (ms)": median(Qahwa), "TeaVM (ms)": median(TeaVM), speedup: median(TeaVM) / median(Qahwa),
})));
