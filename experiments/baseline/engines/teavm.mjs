// The rival: javac and TeaVM as WebAssembly, driven the way Leet70 drives them.
// Runs inside a child process that has Leet70's flags.
import { readFileSync } from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

/** `mark(phase)` is called after each phase, so that the caller can time it. */
export async function createCompiler(leet70, mark = () => {}) {
  const vendor = path.join(leet70, 'code-runner/vendor/teavm');
  const read = (file) => readFileSync(path.join(vendor, file));
  const { load } = await import(pathToFileURL(path.join(vendor, 'compiler.wasm-runtime.mjs')));
  const compiler = (await load(read('compiler.wasm'))).exports.createCompiler();
  mark('loadCompiler');
  compiler.setSdk(new Int8Array(read('compile-classlib-teavm.bin')));
  compiler.setTeaVMClasslib(new Int8Array(read('runtime-classlib-teavm.bin')));
  mark('loadLibrary');
  let errors = [];
  compiler.onDiagnostic(({ severity, type, fileName, lineNumber, message }) => {
    if (severity === 'error') errors.push({ type, file: fileName, line: lineNumber, message });
  });
  return {
    async compile(sources, mainClass) {
      errors = [];
      compiler.clearSourceFiles();
      compiler.clearOutputFiles();
      for (const [name, text] of Object.entries(sources)) compiler.addSourceFile(name, text);
      const checked = compiler.compile();
      mark('javac');
      if (!checked) return { errors: errors.length ? errors : [{ type: 'javac', message: 'No diagnostic' }] };
      const generated = await compiler.generateWebAssembly({ outputName: 'program', mainClass, asyncEnabled: false });
      mark('teavm');
      if (!generated) return { errors: errors.length ? errors : [{ type: 'teavm', message: 'No diagnostic' }] };
      const bytes = Uint8Array.from(compiler.getWebAssemblyOutputFile('program.wasm'));
      mark('copyOut');
      return { bytes };
    },
  };
}

/** The host functions of a compiled program: Leet70's own, read at run time. */
export async function createHost(leet70, options) {
  const { createJavaHost } = await import(pathToFileURL(path.join(leet70, 'code-runner/java-host.mjs')));
  return createJavaHost(options);
}
