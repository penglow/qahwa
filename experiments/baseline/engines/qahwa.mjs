// Qahwa's WebAssembly build. Run tools/build first.
import { readFileSync } from 'node:fs';
import { load } from '../../../host/compiler.mjs';

export async function createCompiler(leet70, mark = () => {}) {
  const compile = load(readFileSync(new URL('../../../compiler/target/qahwa.wasm', import.meta.url)));
  mark('loadCompiler');
  return {
    async compile(sources) {
      const { module, errors } = compile(Object.entries(sources).map(([name, text]) => ({ name, text })));
      mark('compile');
      return module ? { bytes: module } : { errors };
    },
  };
}

/** Only for benchmarks, which throw nothing: the full version is host/program.mjs. */
export async function createHost(leet70, { args, write }) {
  let memory;
  const host = {
    write: (stream, at, count) => new Uint8Array(memory.buffer, at, count).forEach((byte) => write(stream, byte)),
    trace: () => new Error(),
    frames: () => 0,
  };
  return {
    imports: { host },
    start({ exports }) {
      memory = exports.memory;
      if (exports.run(args.length) !== 0) throw new Error('the program failed');
    },
  };
}
