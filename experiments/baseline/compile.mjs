// Times the Wasm compiler and Leet70's case worker on a bounded set of answers.
import { ask, here, leet70, leet70Flags, machine, save, summary, table } from './lib/common.mjs';
import { leet70Programs } from './lib/leet70-programs.mjs';

const engine = process.env.ENGINE ?? 'teavm';
const rounds = Number(process.env.ROUNDS ?? 3);
const child = `${here}/compile-child.mjs`;
const budgetMs = 30_000;
const corpus = await leet70Programs('java');
const positions = (process.argv.length > 2 ? process.argv.slice(2) : ['1', '13', '25']).map(Number);
if (!Number.isInteger(rounds) || rounds < 1 || new Set(positions).size !== positions.length ||
    positions.some((index) => !Number.isInteger(index) || !corpus[index - 1])) {
  throw new Error('Specify positive ROUNDS and distinct one-based positions in the Java corpus');
}
const answers = positions.map((position) => ({
  ...corpus[position - 1], name: `answer-${position}`, mainClass: 'Leet70Tests',
}));
const hello = {
  name: 'hello',
  mainClass: 'Hello',
  caseCount: 1,
  expected: ['hello'],
  sources: { 'Hello.java': 'public class Hello { public static void main(String[] args) { System.out.println("hello"); } }' },
};
const workloads = [hello, ...answers];
const normalize = (text) => text.replace(/[ \t\r]+$/gm, '').trimEnd();
const compile = ['javac', 'teavm', 'codegen', 'compile', 'copyOut'];
const sum = (phases, kind, names) => names.reduce((total, name) => total + (phases[name]?.[kind] ?? 0), 0);

const samples = [];
const unfinished = [];
const deadline = performance.now() + budgetMs;
for (let round = 1; round <= rounds; round++) {
  for (const first of workloads) {
    const programs = first === hello ? [hello, hello] : [first, ...answers.filter((answer) => answer !== first)];
    try {
      const remaining = Math.floor(deadline - performance.now());
      if (remaining <= 0) throw new Error('30-second measurement budget exhausted');
      const reply = await ask(child, {
        engine, leet70, programs: programs.map(({ expected, ...program }) => program),
      }, leet70Flags, Math.min(12_000, remaining));
      if (reply.results.length !== programs.length) throw new Error('Missing compile result');
      for (const [at, result] of reply.results.entries()) {
        const { name, expected } = programs[at];
        const verified = result.name === name && result.size > 0 && result.outputs?.length === expected.length &&
          expected.every((text, index) => {
            const output = result.outputs[index];
            return output.problem === null && normalize(output.stdout) === normalize(text);
          });
        if (!verified) {
          unfinished.push({ round, first: first.name, program: name, reason: 'Compilation or case verification failed' });
          continue;
        }
        const cold = at === 0;
        const { phases } = result;
        const startupWall = cold ? sum(reply.startup, 'wall', Object.keys(reply.startup)) : 0;
        const compileWall = sum(phases, 'wall', compile);
        samples.push({
          name, round, first: first.name, cold, cases: expected.length, bytes: result.size,
          startup: cold ? reply.startup : undefined, phases,
          compileWall, startupWall, compileCpu: sum(phases, 'cpu', compile),
          workerWall: phases.worker.wall,
          readyWall: startupWall + compileWall,
          resultWall: startupWall + result.requestWall,
        });
      }
    } catch (error) {
      unfinished.push({ round, first: first.name, reason: error.message.split('\n')[0] });
    }
  }
}
const stats = workloads.flatMap(({ name }) => [true, false].flatMap((cold) => {
  const runs = samples.filter((sample) => sample.name === name && sample.cold === cold);
  if (runs.length === 0) return [];
  return [{
    name, cold, n: runs.length, cases: runs[0].cases, bytes: runs[0].bytes,
    ...Object.fromEntries(['startupWall', 'compileWall', 'compileCpu', 'workerWall', 'readyWall', 'resultWall'].map(
      (key) => [key, summary(runs.map((run) => run[key]))],
    )),
  }];
}));
const cell = ({ median, min }) => `${median.toFixed(2)} (${min.toFixed(2)})`;
if (stats.length) table(stats.map(({ name, cold, n, cases, bytes, startupWall, compileWall, workerWall, readyWall, resultWall }) => ({
  name, phase: cold ? 'cold' : 'warm', n, cases, bytes,
  startup: cell(startupWall), compile: cell(compileWall), worker: cell(workerWall), ready: cell(readyWall), result: cell(resultWall),
})));
console.log('Milliseconds, median (min). Unfinished:', unfinished);
save(process.env.RESULT ?? `compile-${engine}`, {
  machine: machine(), engine, flags: leet70Flags.map((flag) => flag.split('=')[0] === '--allow-fs-read' ? '--allow-fs-read=<path>' : flag),
  rounds, corpusSize: corpus.length, positions, budgetMs, samples, stats, unfinished,
});
if (unfinished.length) process.exitCode = 1;
