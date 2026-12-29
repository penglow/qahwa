// See tools/leet70. Leet70's own code puts the programs together and judges the answers; only its runner is replaced.
import { execFile } from "node:child_process";
import { mkdtempSync, mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { registerHooks } from "node:module";
import os from "node:os";
import path from "node:path";
import { pathToFileURL } from "node:url";
import { load } from "../host/compiler.mjs";
import { run } from "../host/program.mjs";

const leet70 = process.env.LEET70;
const RUNNER = "qahwa:code-runner";
registerHooks({
  resolve: (name, context, next) => (name === "./code-runner.js" ? { url: RUNNER, shortCircuit: true } : next(name, context)),
  load: (url, context, next) =>
    url === RUNNER ? { format: "module", shortCircuit: true, source: "export const runProgram = async (program) => globalThis.runWithQahwa(program);" } : next(url, context),
});

const compile = load(readFileSync(path.join(import.meta.dirname, "../compiler/target/qahwa.wasm")));
const place = (sources) => Object.entries(sources).map(([name, text]) => ({ name, text }));
let last;
globalThis.runWithQahwa = ({ sources, caseCount }) => {
  const result = compile(place(sources), { main: "Leet70Tests" });
  last = { sources, caseCount, error: null, cases: [], later: result.unsupported };
  if (!result.module) {
    const { file, line, column, key } = result.errors[0];
    last.error = `${file}:${line}:${column}: ${key}`;
    return { errors: result.errors.map(({ file, line, message }) => ({ file, line, message })) };
  }
  for (let i = 0; i < caseCount; i++) {
    const out = ["", ""];
    const decoders = [new TextDecoder(), new TextDecoder()];
    const status = run(result.module, (stream, bytes) => (out[stream - 1] += decoders[stream - 1].decode(bytes, { stream: true })), [String(i)]);
    last.cases.push({ status, stdout: out[0], stderr: out[1] });
  }
  return { cases: last.cases.map(({ status, stdout, stderr }) => ({ stdout, stderr, problem: status ? stderr.split("\n")[0] : null })), stopped: null };
};

const start = (command, args, cwd) =>
  new Promise((done) => execFile(command, args, { cwd, timeout: 60_000 }, (error, stdout, stderr) => done({ status: error ? (error.code ?? 1) : 0, stdout, stderr })));

/** What the JDK does with the last program, in the same form. */
async function jdk({ sources, caseCount }) {
  const folder = mkdtempSync(path.join(os.tmpdir(), "qahwa-user-"));
  try {
    mkdirSync(path.join(folder, "out"));
    for (const [name, text] of Object.entries(sources)) writeFileSync(path.join(folder, name), text);
    const built = await start("javac", ["-g", "-XDrawDiagnostics", "-d", "out", ...Object.keys(sources)], folder);
    const error = `${built.stdout}${built.stderr}`.match(/^(\S+:\d+:\d+: compiler\.err\.[\w.-]+)/m)?.[1] ?? null;
    const cases = error ? [] : await Promise.all(Array.from({ length: caseCount }, (_, i) => start("java", ["-Xshare:auto", "-XX:TieredStopAtLevel=1", "-cp", "out", "Leet70Tests", String(i)], folder)));
    return { error, cases };
  } finally {
    rmSync(folder, { recursive: true });
  }
}

const { runProgramTests } = await import(pathToFileURL(path.join(leet70, "src/server/evaluation/program-tests.ts")));
const tests = Object.entries(JSON.parse(readFileSync(path.join(leet70, "question-bank/code-tests.json"), "utf8"))).filter(([, t]) => t.language === "java");
const questions = new Map(readFileSync(path.join(leet70, "question-bank/questions.jsonl"), "utf8").trim().split("\n").map((l) => JSON.parse(l)).map((q) => [q.id, q]));
const first = (text) => text.split("\n")[0];
const count = { answers: 0, passed: 0, starters: 0, failed: 0, cases: 0, same: 0, errors: 0, sameErrors: 0, later: 0 };
for (const [index, [name, t]] of tests.entries()) {
  const answer = readFileSync(path.join(leet70, "tests/fixtures/code-answers", `${name}.java`), "utf8");
  for (const [kind, text] of [["answer", answer], ["starter code", questions.get(name)?.starter_code]]) {
    if (!text) continue;
    const report = await runProgramTests({ kind: "program_tests", id: "tests", ...t }, text);
    const passed = report.status === "passed";
    if (kind === "answer") {
      count.answers++;
      count.passed += passed;
    } else {
      count.starters++;
      count.failed += !passed;
    }
    count.later += Boolean(last.later);
    const theirs = await jdk(last);
    if (theirs.error || last.error) {
      count.errors++;
      count.sameErrors += theirs.error === last.error;
      if (theirs.error !== last.error) console.log(`program ${index + 1}, ${kind}: another first error`);
    }
    theirs.cases.forEach((a, i) => {
      const b = last.cases[i];
      count.cases++;
      const same = b && a.stdout === b.stdout && a.status === b.status && first(a.stderr) === first(b.stderr);
      count.same += Boolean(same);
      if (b && !same) console.log(`program ${index + 1}, ${kind}, case ${i}: differs from the JDK`);
    });
  }
}
console.log(`${count.passed} of ${count.answers} answers pass; ${count.failed} of ${count.starters} starter codes fail`);
console.log(`${count.same} of ${count.cases} cases print the same as with the JDK; ${count.sameErrors} of ${count.errors} programs with errors have the same first one; ${count.later} not supported yet`);
process.exitCode = count.passed === count.answers && count.same === count.cases && count.sameErrors === count.errors ? 0 : 1;
