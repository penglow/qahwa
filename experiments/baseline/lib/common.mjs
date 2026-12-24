// Shared by every experiment here: where things are, the exact process flags
// that Leet70 uses, and statistics.
import { fork, execFileSync } from 'node:child_process';
import { mkdirSync, realpathSync, writeFileSync } from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

export const here = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
export const leet70 = realpathSync(process.env.LEET70 ?? '/tmp/qahwa-leet70-new');
/** Scratch for Qahwa's own probes and workloads only. */
export const scratch = path.join(here, '../../.tools/baseline');

/** The flags of Leet70's code-runner.ts, with our own folders readable too. */
export const leet70Flags = [
  '--permission',
  `--allow-fs-read=${leet70}/code-runner/`,
  `--allow-fs-read=${here}/`,
  `--allow-fs-read=${path.resolve(here, '../../host')}/`,
  `--allow-fs-read=${path.resolve(here, '../../compiler/target/qahwa.wasm')}`,
  '--allow-worker',
  '--liftoff-only',
  '--wasm-max-mem-pages=1024',
  '--max-old-space-size=256',
  '--disable-warning=SecurityWarning',
  '--disable-warning=ExperimentalWarning',
];

/** The same without `--liftoff-only`: V8 may optimize. */
export const defaultFlags = leet70Flags.filter((flag) => flag !== '--liftoff-only');

/** Starts `script` in a new Node process, sends it one message, returns its one reply. */
export function ask(script, message, execArgv, timeoutMs = 12_000) {
  const started = performance.now();
  return new Promise((resolve, reject) => {
    const child = fork(script, [], {
      env: {},
      execArgv,
      stdio: ['ignore', 'ignore', 'pipe', 'ipc'],
      serialization: 'advanced',
    });
    let stderr = '';
    child.stderr.on('data', (chunk) => (stderr = (stderr + chunk).slice(-4000)));
    let answer;
    let timedOut = false;
    const timer = setTimeout(() => {
      timedOut = true;
      child.kill('SIGKILL');
    }, timeoutMs);
    child.on('error', (error) => {
      clearTimeout(timer);
      reject(error);
    });
    child.once('message', (reply) => {
      answer = { ...reply, wall: performance.now() - started };
      child.disconnect();
    });
    child.once('exit', (code, signal) => {
      clearTimeout(timer);
      if (timedOut) reject(new Error(`${path.basename(script)} exceeded ${timeoutMs} ms`));
      else if (code === 0 && answer) resolve(answer);
      else reject(new Error(`${path.basename(script)} ended: ${code ?? signal}\n${stderr}`));
    });
    child.send(message, (error) => { if (error) child.kill('SIGKILL'); });
  });
}

export const min = (values) => Math.min(...values);
export function median(values) {
  const sorted = [...values].sort((a, b) => a - b);
  const middle = sorted.length >> 1;
  return sorted.length % 2 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
}
const round = (value) => Math.round(value * 100) / 100;
export const summary = (values) => ({ median: round(median(values)), min: round(min(values)), max: round(Math.max(...values)), n: values.length });

export function machine() {
  const run = (command, args) => {
    try {
      return execFileSync(command, args, { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim();
    } catch {
      return null;
    }
  };
  return {
    date: new Date().toISOString(),
    cpu: os.cpus()[0].model,
    cores: os.cpus().length,
    os: `${os.platform()} ${os.release()}`,
    load: os.loadavg().map(round),
    node: process.version,
    v8: process.versions.v8,
    java: run('java', ['--version'])?.split('\n'),
    javac: run('javac', ['--version']),
  };
}

export function save(name, data) {
  const file = path.join(here, 'results', `${name}.json`);
  mkdirSync(path.dirname(file), { recursive: true });
  writeFileSync(file, `${JSON.stringify(data, null, 1)}\n`);
  console.log(`\nSaved ${path.relative(process.cwd(), file)}`);
}

export function table(rows) {
  const keys = Object.keys(rows[0]);
  const cells = [keys, ...rows.map((row) => keys.map((key) => String(row[key] ?? '')))];
  const widths = keys.map((_, column) => Math.max(...cells.map((row) => row[column].length)));
  for (const row of cells)
    console.log(row.map((cell, column) => (column === 0 ? cell.padEnd(widths[0]) : cell.padStart(widths[column]))).join('  '));
}
