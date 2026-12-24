// Cross-check the instrumented path against Leet70's unmodified runner.
import assert from 'node:assert/strict';
import path from 'node:path';
import { ask, here, leet70, leet70Flags } from './lib/common.mjs';
import { leet70Programs } from './lib/leet70-programs.mjs';

const corpus = await leet70Programs('java');
const positions = [1, 13, 25];
const programs = positions.map((position) => {
  const { language, sources, caseCount } = corpus[position - 1];
  return { language, name: `answer-${position}`, sources, caseCount, mainClass: 'Leet70Tests' };
});
const test = {
  name: 'diagnostic',
  language: 'java',
  caseCount: 1,
  mainClass: 'Leet70Tests',
  sources: { 'Leet70Tests.java': 'public class Leet70Tests {\n public static void main(String[] args) { int i = "bad"; }\n}' },
};
const production = path.join(leet70, 'code-runner/main.mjs');
const { results } = await ask(`${here}/compile-child.mjs`, {
  engine: 'teavm', leet70, programs: [...programs, test],
}, leet70Flags);
for (const [index, program] of programs.entries()) {
  const reply = await ask(production, { ...program, timeoutMs: 8_000 }, leet70Flags);
  assert.equal(reply.stopped, null, program.name);
  assert.equal(reply.cases.length, program.caseCount, program.name);
  assert.ok(reply.cases.every(({ problem }) => problem === null), program.name);
  assert.ok(JSON.stringify(results[index].outputs) === JSON.stringify(reply.cases), program.name);
}
const rejected = await ask(production, { ...test, timeoutMs: 8_000 }, leet70Flags);
const diagnostics = results.at(-1).errors.map(({ file, line, message }) => ({ file, line, message }));
assert.deepEqual(diagnostics, rejected.errors);
assert.equal(diagnostics[0].file, 'Leet70Tests.java');
assert.equal(diagnostics[0].line, 2);
console.log(`Matched ${programs.reduce((total, program) => total + program.caseCount, 0)} worker results and the synthetic diagnostic`);
