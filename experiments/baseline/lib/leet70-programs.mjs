// The programs Leet70 really sends to its compilers, one per question. They are
// built at run time by Leet70's own program-tests.ts, whose runner is replaced
// with one that records what it was given. Nothing of Leet70's is stored here.
import { existsSync, readFileSync } from 'node:fs';
import { registerHooks } from 'node:module';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import { leet70 } from './common.mjs';

const STUB = 'recording:code-runner';
let recorded;
globalThis.recordBaselineProgram = (program) => { recorded = program; };
registerHooks({
  resolve: (specifier, context, next) =>
    specifier === './code-runner.js' ? { url: STUB, shortCircuit: true } : next(specifier, context),
  load: (url, context, next) =>
    url === STUB
      ? {
          format: 'module',
          shortCircuit: true,
          source: 'export const runProgram = async (program) => { globalThis.recordBaselineProgram(program); return { cases: [], stopped: null }; };',
        }
      : next(url, context),
});

/** `[{ name, language, sources, caseCount, expected }]`, in the order of code-tests.json. */
export async function leet70Programs(language) {
  const { runProgramTests } = await import(pathToFileURL(path.join(leet70, 'src/server/evaluation/program-tests.ts')));
  const questions = JSON.parse(readFileSync(path.join(leet70, 'question-bank/code-tests.json'), 'utf8'));
  const programs = [];
  for (const [name, tests] of Object.entries(questions)) {
    if (tests.language !== language) continue;
    const file = path.join(leet70, 'tests/fixtures/code-answers', `${name}.${language}`);
    if (!existsSync(file)) throw new Error(`No reference answer for ${name}`);
    recorded = undefined;
    await runProgramTests({ kind: 'program_tests', id: 'tests', ...tests }, readFileSync(file, 'utf8'));
    if (!recorded || recorded.language !== language || recorded.caseCount !== tests.cases.length) {
      throw new Error(`Did not capture the expected program for ${name}`);
    }
    programs.push({ name, ...recorded, expected: tests.cases.map(({ expected }) => expected) });
  }
  return programs;
}
