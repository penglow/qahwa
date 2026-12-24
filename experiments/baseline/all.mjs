// One compiler process, all Java answers in order, each case run in Leet70's limits.
// Saves module sizes, first and later compile times, case times and memory.
import { statSync, readdirSync, readFileSync } from 'node:fs';
import { gzipSync } from 'node:zlib';
import path from 'node:path';
import { ask, here, leet70, leet70Flags, machine, save, summary } from './lib/common.mjs';
import { leet70Programs } from './lib/leet70-programs.mjs';

const corpus = await leet70Programs('java');
const programs = corpus.map(({ expected, ...program }, index) => ({ ...program, name: `answer-${index + 1}`, mainClass: 'Leet70Tests' }));
const reply = await ask(`${here}/compile-child.mjs`, { engine: 'teavm', leet70, programs }, leet70Flags, 27_000);
const trim = (text) => text.replace(/[ \t\r]+$/gm, '').trimEnd();
const rows = reply.results.map((result, index) => ({
  name: result.name,
  bytes: result.size,
  cases: corpus[index].caseCount,
  passed: (result.outputs ?? []).filter((output, at) => output.problem === null && trim(output.stdout) === trim(corpus[index].expected[at])).length,
  compileMs: ['javac', 'teavm', 'copyOut'].reduce((total, phase) => total + (result.phases[phase]?.wall ?? 0), 0),
  compileCpuMs: ['javac', 'teavm', 'copyOut'].reduce((total, phase) => total + (result.phases[phase]?.cpu ?? 0), 0),
  javacMs: result.phases.javac?.wall,
  workerMs: result.phases.worker?.wall,
}));
const vendor = path.join(leet70, 'code-runner/vendor/teavm');
const artifacts = Object.fromEntries(readdirSync(vendor).map((file) => [file, {
  bytes: statSync(path.join(vendor, file)).size, gzip: gzipSync(readFileSync(path.join(vendor, file))).length,
}]));
const later = rows.slice(1);
const stats = Object.fromEntries(['bytes', 'compileMs', 'compileCpuMs', 'javacMs', 'workerMs'].map((key) => [key, summary(later.map((row) => row[key]))]));
const cases = rows.reduce((total, row) => total + row.cases, 0);
const passed = rows.reduce((total, row) => total + row.passed, 0);
const result = { machine: machine(), artifacts, startup: reply.startup, first: rows[0], later: stats, cases, passed, memory: reply.memory, maxRssKb: reply.maxRss, rows };
console.log(JSON.stringify({ ...result, rows: undefined }, null, 1));
save(process.env.RESULT ?? 'all', result);
