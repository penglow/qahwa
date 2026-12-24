// Shared helpers: text to module, and a small timing harness.
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const wasmTools = fileURLToPath(new URL('../../.tools/bin/wasm-tools', import.meta.url));

/** Assembles WebAssembly text. Names are left out unless `names` is set, so sizes are real. */
export function assemble(wat, { names = false } = {}) {
  const bytes = execFileSync(wasmTools, ['parse'], { input: wat, maxBuffer: 1 << 28, stdio: 'pipe' });
  if (names) return bytes;
  return execFileSync(wasmTools, ['strip', '--all'], { input: bytes, maxBuffer: 1 << 28, stdio: 'pipe' });
}

export function instantiate(wat, imports = {}, options) {
  const bytes = assemble(wat, options);
  return { bytes, exports: new WebAssembly.Instance(new WebAssembly.Module(bytes), imports).exports };
}

const now = () => Number(process.hrtime.bigint());

/**
 * Times `run(n)` for each case and returns nanoseconds per step. The cases take turns, so a slow
 * moment on the machine hits all of them. `n` is chosen so that one run takes about `target` ms.
 */
export function measure(cases, { rounds = 21, target = 15 } = {}) {
  const prepared = Object.entries(cases).map(([name, run]) => {
    run(1);
    let n = 16;
    for (;;) {
      const start = now();
      run(n);
      const ms = (now() - start) / 1e6;
      if (ms > target / 4) {
        n = Math.max(1, Math.round((n * target) / ms));
        break;
      }
      n *= 4;
    }
    return { name, run, n, times: [] };
  });
  for (let round = 0; round < rounds; round += 1) {
    for (const item of prepared) {
      const start = now();
      item.run(item.n);
      item.times.push((now() - start) / item.n);
    }
  }
  return Object.fromEntries(
    prepared.map(({ name, times }) => {
      times.sort((a, b) => a - b);
      return [name, { median: times[times.length >> 1], min: times[0] }];
    }),
  );
}

export function print(title, results, { per = 'ns', base } = {}) {
  console.log(`\n${title}`);
  const width = Math.max(...Object.keys(results).map((name) => name.length));
  for (const [name, { median, min }] of Object.entries(results)) {
    const ratio = base ? `  x${(min / results[base].min).toFixed(2)}` : '';
    console.log(`  ${name.padEnd(width)}  median ${median.toFixed(2).padStart(10)}  min ${min.toFixed(2).padStart(10)} ${per}${ratio}`);
  }
}

export const header = () =>
  console.log(`node ${process.version}, V8 ${process.versions.v8}, ${process.arch}, flags: ${process.execArgv.join(' ') || 'none'}`);

const uleb = (bytes, at) => {
  let value = 0;
  for (let shift = 0; ; shift += 7) {
    const byte = bytes[at++];
    value |= (byte & 127) << shift;
    if (byte < 128) return [value, at];
  }
};

/** For each function the module defines, in order: its size in WebAssembly and in Liftoff's machine code. */
export function functionSizes(wat) {
  const bytes = assemble(wat);
  const sizes = [];
  let imports = 0;
  for (let at = 8; at < bytes.length; ) {
    const id = bytes[at];
    const [size, start] = uleb(bytes, at + 1);
    if (id === 10) {
      let [count, next] = uleb(bytes, start);
      while (count-- > 0) {
        const [length, body] = uleb(bytes, next);
        sizes.push({ wasm: length, machine: NaN });
        next = body + length;
      }
    }
    at = start + size;
  }
  imports = WebAssembly.Module.imports(new WebAssembly.Module(bytes)).filter(({ kind }) => kind === 'function').length;
  const flags = ['--liftoff-only', '--no-wasm-lazy-compilation', '--trace-wasm-compilation-times'];
  const run = "new WebAssembly.Module(require('node:fs').readFileSync(0));";
  const log = execFileSync(process.execPath, [...flags, '-e', run], { input: bytes, maxBuffer: 1 << 28 }).toString();
  for (const [, index, machine] of log.matchAll(/#(\d+).*?codesize (\d+)/g)) sizes[Number(index) - imports].machine = Number(machine);
  if (sizes.some(({ machine }) => Number.isNaN(machine))) throw new Error('Missing Liftoff code size');
  return sizes;
}
