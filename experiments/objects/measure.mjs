// Run by run.mjs in the engine under test.
import { readFileSync } from "node:fs";

const [suite, manifestPath, option] = process.argv.slice(2);
const { cases } = await import(`./gen/${suite}.mjs`);
const isLiftoff = new Function("f", "return %IsLiftoffFunction(f)");
const rows = [];

function elapsed(fn, n) {
  const start = performance.now();
  fn(n);
  return performance.now() - start;
}

for (const { id, wasm } of JSON.parse(readFileSync(manifestPath, "utf8"))) {
  const c = cases[id];
  const label = `${c.group} / ${c.name}`;
  try {
    const module = new WebAssembly.Module(readFileSync(wasm), c.builtins ? { builtins: ["js-string"] } : undefined);
    const { exports } = new WebAssembly.Instance(module, c.imports ?? {});
    c.verify(exports);
    if (option === "--verify-only") continue;
    const fn = exports.fn;
    let n = 1024;
    while (elapsed(fn, n) < 1 && n < 1 << 23) n *= 2;
    for (let i = 0; i < 3; i++) elapsed(fn, n);
    const samples = Array.from({ length: 9 }, () => elapsed(fn, n) * 1e6 / n);
    if (!isLiftoff(fn)) throw new Error("timed function did not use Liftoff");
    rows.push({ label, n, samples });
  } catch (cause) {
    throw new Error(label, { cause });
  }
}
console.log(JSON.stringify({
  rows, node: process.version, v8: process.versions.v8, arch: process.arch, platform: process.platform,
}));
