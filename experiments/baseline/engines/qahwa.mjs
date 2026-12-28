// Qahwa's WebAssembly build. Run tools/build first.
import { readFileSync } from 'node:fs';
import { load } from '../../../host/compiler.mjs';
import { prepare } from '../../../host/program.mjs';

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

export async function createHost(leet70, { args, write, module }) {
  const { imports, start } = prepare(module, (stream, bytes) => bytes.forEach((byte) => write(stream, byte)), args);
  return {
    imports,
    start(instance) {
      if (start(instance) !== 0) throw new Error('the program failed');
    },
  };
}
