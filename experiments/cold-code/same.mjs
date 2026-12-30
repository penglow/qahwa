// same.mjs [BASE] [OURS]: compile every program in tests/ with the compiler of main and with this branch,
// and compare the results byte for byte. BASE defaults to target/cold-code/main/qahwac (build main there);
// OURS defaults to compiler/target/release/qahwac.
import { execFile } from "node:child_process";
import { globSync, mkdirSync, mkdtempSync, readFileSync, rmSync, statSync, writeFileSync } from "node:fs";
import { availableParallelism, tmpdir } from "node:os";
import { basename, dirname, join } from "node:path";

const root = join(import.meta.dirname, "../..");
const base = process.argv[2] ?? join(root, "target/cold-code/main/qahwac");
const ours = process.argv[3] ?? join(root, "compiler/target/release/qahwac");
const folder = mkdtempSync(join(tmpdir(), "qahwa-same-"));
const files = globSync(join(root, "tests/**/*.{java,launch}")).sort();

function program(path) {
  if (path.endsWith(".java")) return { files: [{ name: basename(path), text: readFileSync(path) }] };
  const [head, ...parts] = readFileSync(path, "utf8").split(/^== (.+)\n/m);
  const files = parts.flatMap((name, i) => (i % 2 || name === "input" ? [] : [{ name: basename(name), at: name, text: parts[i + 1] }]));
  return { main: head.match(/^main: (.*)\n/)[1], files };
}
function compile(compiler, path, i) {
  const out = join(folder, `${i}.wasm`);
  const { main, files } = program(path);
  const sources = main === undefined ? [path] : files.map(({ at }) => join(folder, `${i}`, at));
  if (main !== undefined) {
    sources.forEach((source, k) => {
      mkdirSync(dirname(source), { recursive: true });
      writeFileSync(source, files[k].text);
    });
    sources.unshift("--main", main);
  }
  return new Promise((done) =>
    execFile(compiler, ["compile", ...sources, out], (error, _, text) =>
      done(error ? Buffer.from(`${error.code ?? error.signal}\n${text}`) : readFileSync(out)),
    ),
  );
}
let next = 0, different = 0;
const work = async () => {
  for (let i; (i = next++) < files.length; ) {
    const [a, b] = await Promise.all([compile(base, files[i], `${i}-a`), compile(ours, files[i], `${i}-b`)]);
    if (!a.equals(b)) { console.log(`different: ${files[i]}`); different++; }
  }
};
await Promise.all(Array.from({ length: availableParallelism() }, work));
rmSync(folder, { recursive: true });
console.log(`${files.length} programs, ${different} different`);
process.exitCode = different ? 1 : 0;
