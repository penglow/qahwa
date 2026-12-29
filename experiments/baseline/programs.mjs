// Whole programs of tests/programs from source to result: compile and run times of each engine.
// Usage: like bench.mjs; ENGINES, ROUNDS and the names of the programs. "First" is the first time in a
// new process, "later" the third time in the same one.
import { readFileSync } from 'node:fs';
import { ask, here, leet70, leet70Flags, median, table } from './lib/common.mjs';

const engines = (process.env.ENGINES ?? 'qahwa,teavm').split(',');
const rounds = Number(process.env.ROUNDS ?? 5);
const chosen = process.argv.length > 2 ? process.argv.slice(2)
  : ['Elevators', 'Epidemic', 'Market', 'MazeGeneratorAndSolver', 'PolynomialArithmetic', 'RoutePlanner', 'Sorting', 'TextPipeline'];
const programs = chosen.map((name) => {
  const [head, ...parts] = readFileSync(`${here}/../../tests/programs/${name}.launch`, 'utf8').split(/^== /m);
  const sources = Object.fromEntries(parts.map((part) => [part.slice(0, part.indexOf('\n')).trim(), part.slice(part.indexOf('\n') + 1)]));
  return { sources, mainClass: /main: *(\S+)/.exec(head)[1] };
});
const expected = chosen.map((name) => readFileSync(`${here}/../../tests/programs/${name}.expected`, 'utf8'));

const rows = chosen.map((name) => ({ program: name }));
const loads = {};
for (const engine of engines) {
  // Each program is the first one in processes of its own, so that "first" means the same for all.
  for (const [index, program] of programs.entries()) {
    const runs = [];
    for (let round = 0; round < rounds; round += 1) runs.push(await ask(`${here}/programs-child.mjs`, { engine, leet70, programs: [program], again: 3 }, leet70Flags));
    const row = rows[index];
    (loads[engine] ??= []).push(...runs.map((run) => run.load));
    const [first, later] = [0, 2].map((k) => runs.map((run) => run.rounds[k][0]));
    if (first[0].errors) {
      row[`${engine} first`] = `refused: ${first[0].errors[0].message.slice(0, 40)}`;
      continue;
    }
    const of = (list, key) => median(list.map((one) => one[key])).toFixed(1);
    row[`${engine} first`] = `${of(first, 'compile')} + ${of(first, 'run')}`;
    row[`${engine} later`] = `${of(later, 'compile')} + ${of(later, 'run')}`;
    row[`${engine} size`] = first[0].size;
    if (!expected[index].includes(first[0].stdout)) row[`${engine} size`] += ' WRONG';
  }
}
table(rows);
for (const [engine, list] of Object.entries(loads)) console.log(`${engine}: loading the compiler ${median(list).toFixed(1)} ms`);
