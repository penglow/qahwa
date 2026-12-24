// Build and validate outside the lock, then verify and measure in fresh Node 22 processes (NODE_MAJOR overrides).
import { execFileSync } from "node:child_process";
import { mkdirSync, mkdtempSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "../..");
const wasmTools = join(root, ".tools/bin/wasm-tools");
const scratch = join(root, ".tools/objects");
const suites = ["objects", "dispatch", "casts", "copy", "strings"];
const [suite, option, ...extra] = process.argv.slice(2);
if (!suites.includes(suite) || (option && option !== "--verify-only") || extra.length) {
  throw new Error(`Usage: node experiments/objects/run.mjs <${suites.join("|")}> [--verify-only]`);
}
const verifyOnly = option === "--verify-only";
const { cases } = await import(`./gen/${suite}.mjs`);
mkdirSync(scratch, { recursive: true });
const outDir = mkdtempSync(join(scratch, `${suite}-`));
const manifest = [];
for (const [id, c] of cases.entries()) {
  if (!c.verify) continue;
  const base = join(outDir, String(id));
  const wasm = `${base}.wasm`;
  writeFileSync(`${base}.wat`, c.wat);
  execFileSync(wasmTools, ["parse", `${base}.wat`, "-o", wasm], { stdio: "inherit" });
  execFileSync(wasmTools, ["validate", wasm], { stdio: "inherit" });
  manifest.push({ id, wasm });
}
if (!manifest.length) throw new Error(`No verified cases for ${suite}`);
const manifestPath = join(outDir, "manifest.json");
writeFileSync(manifestPath, JSON.stringify(manifest));
const processes = verifyOnly ? 1 : 3;
const major = process.env.NODE_MAJOR ?? "22";
const node = ["mise", "x", `node@${major}`, "--", "node", "--liftoff-only", "--allow-natives-syntax",
  join(here, "measure.mjs"), suite, manifestPath];
const runs = [];
for (let p = 0; p < processes; p++) {
  const command = verifyOnly ? [...node, "--verify-only"] : [join(root, "tools/bench"), ...node];
  const output = execFileSync(command[0], command.slice(1), { encoding: "utf8" });
  runs.push(JSON.parse(output));
}
const { node: version, v8, platform, arch } = runs[0];
console.log(`${suite}: ${manifest.length} modules validated and checked against their oracles (Node ${version}, V8 ${v8}, ${platform} ${arch}).`);
if (!verifyOnly) {
  const lines = [
    `# ${suite} — Node ${version}, V8 ${v8}, ${platform} ${arch}, --liftoff-only`,
    `Raw ns per iteration (median, minimum), 9 samples in each of ${processes} fresh processes.`,
    "Window includes the Wasm loop and all work done by its body.",
    "",
  ];
  for (const [i, row] of runs[0].rows.entries()) {
    const samples = runs.flatMap((run) => run.rows[i].samples).sort((a, b) => a - b);
    lines.push(`${row.label.padEnd(66)} ${samples[samples.length >> 1].toFixed(2)} (${samples[0].toFixed(2)})`);
  }
  console.log(lines.join("\n"));
  writeFileSync(join(here, "results", `${suite}-liftoff${major === "22" ? "" : `-node${major}`}.txt`), lines.join("\n") + "\n");
  writeFileSync(join(outDir, "samples.json"), JSON.stringify(runs, null, 2) + "\n");
}
