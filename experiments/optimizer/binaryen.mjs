// Bounded CLI ablations. A CLI sample includes process launch and file I/O.
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const opt = fileURLToPath(new URL('../../.tools/binaryen/bin/wasm-opt', import.meta.url));
const features = ['--enable-gc', '--enable-reference-types', '--enable-exception-handling',
  '--enable-bulk-memory', '--enable-sign-ext', '--enable-nontrapping-float-to-int', '--enable-multivalue'];
export const passes = {
  'rewrite only': [],
  'remove unused': ['--remove-unused-module-elements'],
  'O1': ['-O1'],
  'closed O3/GUFA/O3': ['--closed-world', '-O3', '--gufa', '-O3'],
};

export function optimize(input, output, flags) {
  execFileSync(opt, [...features, '--strip-debug', input, ...flags, '-o', output], { timeout: 10000 });
}
