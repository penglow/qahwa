// Runs a command several times, each in a new process, and prints the median and minimum wall time.
// Usage: node repeat.mjs <runs> <command...>
import { spawnSync } from "node:child_process";

const runs = Number(process.argv[2]);
const [command, ...args] = process.argv.slice(3);
const times = [];
for (let i = 0; i < runs + 1; i++) {
  const start = performance.now();
  const result = spawnSync(command, args, { stdio: ["ignore", "ignore", "pipe"] });
  const time = performance.now() - start;
  if (result.status !== 0) throw new Error(`${command} failed: ${result.stderr}`);
  if (i > 0) times.push(time); // the first run only warms the file cache
}
times.sort((a, b) => a - b);
const median = (times[(times.length - 1) >> 1] + times[times.length >> 1]) / 2;
console.log(`median ${median.toFixed(1)} ms, minimum ${times[0].toFixed(1)} ms (${runs} runs)`);
