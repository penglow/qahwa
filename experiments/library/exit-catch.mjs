// Does a wasm catch_all swallow a JavaScript exception thrown by a host import (such as exit)?
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const wasmTools = fileURLToPath(new URL('../../.tools/bin/wasm-tools', import.meta.url));
const bytes = execFileSync(wasmTools, ['parse'], { input: `(module
  (import "host" "exit" (func $exit))
  (func (export "run") (result i32) try (result i32) call $exit i32.const 0 catch_all i32.const 1 end))` });
const host = { exit() { throw new Error('exit'); } };
const { run } = new WebAssembly.Instance(new WebAssembly.Module(bytes), { host }).exports;
let caught;
try { caught = run() === 1; } catch { caught = false; }
console.log(`${process.version}: catch_all ${caught ? 'catches' : 'does not catch'} a host import's exception`);
