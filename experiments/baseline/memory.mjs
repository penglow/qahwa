// Does one compiler process survive many compiles under Leet70's memory limit?
import { fork } from 'node:child_process';
import { here, leet70, leet70Flags, machine, save } from './lib/common.mjs';
import { leet70Programs } from './lib/leet70-programs.mjs';

const answers = (await leet70Programs('java')).map((program) => ({ ...program, mainClass: 'Leet70Tests' }));
// Programs that all differ: the same shape, but each uses other names.
const distinct = Array.from({ length: 200 }, (_, n) => ({
  name: `distinct${n}`,
  mainClass: `Main${n}`,
  sources: { [`Main${n}.java`]: `import java.util.*; public class Main${n} { static class Item${n} { int f${n}; } public static void main(String[] a) { List<Item${n}> l${n} = new ArrayList<>(); l${n}.add(new Item${n}()); System.out.println(l${n}.size()); } }` },
}));
const follow = (programs, repeat) =>
  new Promise((resolve) => {
    const child = fork(`${here}/memory-child.mjs`, [], { env: {}, execArgv: leet70Flags, stdio: ['ignore', 'ignore', 'pipe', 'ipc'], serialization: 'advanced' });
    const steps = [];
    let stderr = '';
    child.stderr.on('data', (chunk) => (stderr += chunk));
    child.on('message', (step) => steps.push(step));
    child.on('close', (code, signal) => resolve({ compiles: steps.length, wanted: programs.length * repeat, ended: signal ?? code, reason: /FATAL ERROR: .*/.exec(stderr)?.[0], heapMb: steps.map(({ heapMb }) => Math.round(heapMb)), maxRssMb: Math.round(Math.max(...steps.map(({ rssMb }) => rssMb))) }));
    child.send({ leet70, programs, repeat });
  });
const result = { machine: machine(), answers: await follow(answers, 8), distinct: await follow(distinct, 1) };
for (const [name, { heapMb, ...rest }] of Object.entries(result)) if (heapMb) console.log(name, rest, 'heap MB every 10th:', heapMb.filter((_, index) => index % 10 === 0).join(' '));
save('memory', result);
