// A program that counts its stack must give back everything it took, however its methods end.
// Usage: node tests/host/stack.mjs [FILE.java...]     without files: tests/exceptions
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, readdirSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { run } from "../../host/program.mjs";

const Instance = WebAssembly.Instance;
let wrong = 0;
let counting = 0;
let file;
WebAssembly.Instance = function (module, imports) {
  const exports = { ...new Instance(module, imports).exports };
  const { left, run } = exports;
  if (left) {
    exports.run = (...args) => {
      const before = left.value;
      const status = run(...args);
      counting++;
      if (left.value !== before) {
        wrong++;
        console.log(`${file}: ${before - left.value} bytes are missing`);
      }
      return status;
    };
  }
  return { exports };
};
const root = fileURLToPath(new URL("../..", import.meta.url));
const tests = join(root, "tests/exceptions");
let files = process.argv.slice(2);
if (!files.length) files = readdirSync(tests).filter((f) => /^(?!Bad).*\.java$/.test(f)).map((f) => join(tests, f));
const folder = mkdtempSync(join(tmpdir(), "stack-"));
for (file of files) {
  const out = join(folder, "a.wasm");
  try {
    execFileSync(join(root, "compiler/target/release/qahwac"), ["compile", file, out], { stdio: "ignore" });
  } catch {
    continue; // not supported yet, which other checks report
  }
  run(readFileSync(out), () => {});
}
rmSync(folder, { recursive: true });
console.log(`${counting} programs that count, ${wrong} wrong`);
process.exitCode = wrong || !counting ? 1 : 0;
