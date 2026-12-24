// Runs every program in bench/ with each engine and with the JDK, and compares
// their output. See README.md for how to add an engine.
import { execFileSync, spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync } from 'node:fs';
import path from 'node:path';
import { ask, defaultFlags, here, leet70, leet70Flags, machine, save, scratch, summary, table } from './lib/common.mjs';

const engines = (process.env.ENGINES ?? 'teavm').split(',');
const rounds = Number(process.env.ROUNDS ?? 9);
const only = process.argv.slice(2);
const names = readdirSync(`${here}/bench`).filter((file) => file.endsWith('.java')).sort()
  .map((file) => path.basename(file, '.java')).filter((name) => only.length === 0 || only.includes(name));
if (!Number.isInteger(rounds) || rounds < 1 || only.some((name) => !names.includes(name))) {
  throw new Error('Specify positive ROUNDS and known benchmark names');
}
const programs = names.map((name) => ({ name, mainClass: name, sources: { [`${name}.java`]: readFileSync(`${here}/bench/${name}.java`, 'utf8') } }));

mkdirSync(scratch, { recursive: true });
const classes = mkdtempSync(path.join(scratch, 'bench-'));
const options = { encoding: 'utf8', timeout: 8_000 };
const rows = Object.fromEntries(names.map((name) => [name, {}]));
try {
  execFileSync('javac', ['-encoding', 'UTF-8', '-d', classes, `${here}/JdkTimer.java`, ...names.map((name) => `${here}/bench/${name}.java`)], options);
  for (const name of names) {
    const whole = [];
    const first = [];
    const warm = [];
    for (let round = 0; round < rounds; round += 1) {
      const start = performance.now();
      const { stdout, stderr, status, error } = spawnSync('java', ['-cp', classes, name], options);
      whole.push(performance.now() - start);
      if (error || status !== 0) throw error ?? new Error(`${name} failed on the JDK`);
      rows[name].expected ??= { stdout, stderr };
      if (rows[name].expected.stdout !== stdout || rows[name].expected.stderr !== stderr) {
        throw new Error(`${name} produced inconsistent JDK output`);
      }
      const times = execFileSync('java', ['-cp', classes, 'JdkTimer', name, '15'], options).trim().split(' ').map(Number);
      first.push(times[0]);
      warm.push(times[1]);
    }
    rows[name].jdk = { withStartup: summary(whole), firstCall: summary(first), warmedUp: summary(warm) };
  }
} finally {
  rmSync(classes, { recursive: true, force: true });
}

const modes = [['liftoff', leet70Flags]];
if (process.env.COMPARE_DEFAULT === '1') modes.push(['default', defaultFlags]);
for (const engine of engines) {
  const { results } = await ask(`${here}/compile-only.mjs`, { engine, leet70, programs }, leet70Flags);
  for (const [index, name] of names.entries()) {
    const { bytes, errors } = results[index];
    if (!bytes) {
      rows[name][engine] = { errors };
      continue;
    }
    const entry = { size: bytes.length };
    for (const [mode, flags] of modes) {
      const runs = [];
      for (let round = 0; round < rounds; round += 1) runs.push(await ask(`${here}/run-child.mjs`, { engine, leet70, bytes, args: [], repeat: true }, flags));
      entry[mode] = {
        makeModule: summary(runs.map((run) => run.makeModule)),
        instantiate: summary(runs.map((run) => run.instantiate)),
        run: summary(runs.map((run) => run.run)),
        again: runs.every((run) => run.again) ? summary(runs.map((run) => run.again.run)) : undefined,
        cpu: summary(runs.map((run) => run.cpu)),
        rssMb: summary(runs.map((run) => run.rss / 2 ** 20)),
        ended: runs[0].ended,
      };
      const expected = rows[name].expected;
      const mismatches = runs.flatMap((run) => [run, run.again]).filter(
        (run) => run?.ended !== 'normally' || run.stdout !== expected.stdout || run.stderr !== expected.stderr,
      );
      entry[mode].mismatches = mismatches.length;
    }
    rows[name][engine] = entry;
  }
}

const cell = (value) => (value ? `${value.median.toFixed(1)} (${value.min.toFixed(1)})` : '');
for (const engine of engines) {
  console.log(`\n${engine}, milliseconds, median (min)`);
  table(names.map((name) => {
    const { [engine]: entry, jdk } = rows[name];
    return {
      program: name,
      liftoff: cell(entry.liftoff?.run),
      liftoffAgain: cell(entry.liftoff?.again),
      default: cell(entry.default?.run),
      jdkWithStartup: cell(jdk.withStartup),
      jdkFirst: cell(jdk.firstCall),
      jdkWarm: cell(jdk.warmedUp),
      bytes: entry.size ?? 'NOT COMPILED',
      output: entry.errors ? entry.errors[0]?.message.slice(0, 60) : modes.some(([mode]) => entry[mode].mismatches) ? 'WRONG' : 'same',
    };
  }));
}
for (const row of Object.values(rows)) row.expected = undefined;
save(process.env.RESULT ?? 'bench', { machine: machine(), rounds, rows });
