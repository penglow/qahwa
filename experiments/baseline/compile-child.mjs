// Compiles programs one after another in one process and times every phase,
// in wall time and in processor time of all threads. Started by compile.mjs.
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import { Worker } from 'node:worker_threads';

process.once('message', async ({ engine, leet70, programs }) => {
  const nodeStart = performance.now(); // since the process began
  let phases = {};
  let wall = performance.now();
  let cpu = process.cpuUsage();
  const mark = (phase) => {
    const used = process.cpuUsage(cpu);
    phases[phase] = { wall: performance.now() - wall, cpu: (used.user + used.system) / 1000 };
    wall = performance.now();
    cpu = process.cpuUsage();
  };
  const { createCompiler } = await import(`./engines/${engine}.mjs`);
  mark('importEngine');
  const compiler = await createCompiler(leet70, mark);
  mark('other');
  const startup = phases;
  const memory = [{ after: 'start', ...process.memoryUsage() }];
  const results = [];
  for (const { name, sources, mainClass, caseCount } of programs) {
    const started = performance.now();
    wall = started;
    cpu = process.cpuUsage();
    phases = {};
    const { bytes, errors } = await compiler.compile(sources, mainClass);
    const result = { name, errors, size: bytes?.length };
    if (bytes) {
      const outputs = await runCases(leet70, bytes, caseCount);
      mark('worker');
      result.outputs = outputs;
    }
    results.push({ ...result, phases, requestWall: performance.now() - started });
    if (memory.length < 3) memory.push({ after: name, ...process.memoryUsage() });
  }
  memory.push({ after: 'all', ...process.memoryUsage() });
  process.send({ nodeStart, startup, results, memory, maxRss: process.resourceUsage().maxRSS });
});
process.once('disconnect', () => process.exit());

function runCases(leet70, program, caseCount) {
  return new Promise((resolve, reject) => {
    const outputs = [];
    const worker = new Worker(pathToFileURL(path.join(leet70, 'code-runner/run-program.mjs')), {
      workerData: { language: 'java', program, caseCount },
      resourceLimits: { maxOldGenerationSizeMb: 64, maxYoungGenerationSizeMb: 16 },
    });
    const timeout = setTimeout(() => {
      void worker.terminate();
      reject(new Error('Case worker exceeded 8000 ms'));
    }, 8_000);
    worker.on('message', (output) => outputs.push(output));
    worker.on('error', reject);
    worker.on('exit', (code) => {
      clearTimeout(timeout);
      if (code !== 0 || outputs.length !== caseCount) {
        reject(new Error(`Case worker exited ${code} after ${outputs.length}/${caseCount} cases`));
      } else resolve(outputs);
    });
  });
}
