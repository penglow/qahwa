import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const wasmTools = fileURLToPath(new URL('../../.tools/bin/wasm-tools', import.meta.url));
const scratch = ['x', 'a', 'b', 'c', 'd'];
const names = (prefix) => scratch.map((name) => `$${prefix}_${name}`);
const locals = (slots) => slots.map((slot) => `(local ${slot} i32)`).join(' ');
const stride = 1013904223;

// The result is on the operand stack when the five slots become dead.
function helperBody([x, a, b, c, d]) {
  return `
    (local.set ${a} (i32.xor (local.get ${x}) (i32.shr_u (local.get ${x}) (i32.const 16))))
    (local.set ${b} (i32.mul (local.get ${a}) (i32.const 31)))
    (local.set ${c} (i32.xor (i32.shr_u (local.get ${b}) (i32.const 7)) (local.get ${x})))
    (local.set ${d} (i32.add (local.get ${b}) (local.get ${c})))
    (i32.xor (local.get ${d}) (i32.shr_u (local.get ${a}) (i32.const 3)))`;
}

function makeWat(variant, padding) {
  const called = variant === 'call';
  const first = names('first');
  const second = variant === 'inline fresh' ? names('second') : first;
  const helper = names('helper');
  const slots = called ? [] : [...new Set([...first, ...second])];
  const unused = Array.from({ length: padding }, (_, i) => `$pad${i}`);
  const site = (arg, siteSlots) => called
    ? `(call $helper ${arg})`
    : `(local.set ${siteSlots[0]} ${arg}) ${helperBody(siteSlots)}`;

  // Keep $kernel at index 0 for disassembly across variants.
  return `(module
  (func $kernel (param $seed i32) (result i32)
    ${locals([...slots, ...unused])}
    ${site('(local.get $seed)', first)}
    ${site('(i32.xor (local.get $seed) (i32.const -1))', second)}
    i32.sub)
  ${called ? `(func $helper (param ${helper[0]} i32) (result i32)
    ${locals(helper.slice(1))}
    ${helperBody(helper)})` : ''}
  (func (export "run") (param $seed i32) (param $n i32) (result i32)
    (local $sum i32)
    (block $done
      (loop $next
        (br_if $done (i32.le_s (local.get $n) (i32.const 0)))
        (local.set $sum (i32.add (i32.rotl (local.get $sum) (i32.const 5))
          (call $kernel (local.get $seed))))
        (local.set $seed (i32.add (local.get $seed) (i32.const ${stride})))
        (local.set $n (i32.sub (local.get $n) (i32.const 1)))
        (br $next)))
    (local.get $sum)))`;
}

export function assemble(variant, padding) {
  const bytes = execFileSync(wasmTools, ['strip', '--all'], { input: makeWat(variant, padding) });
  execFileSync(wasmTools, ['validate', '--features=wasm1'], { input: bytes });
  return bytes;
}

export function assemblerVersion() {
  return execFileSync(wasmTools, ['--version'], { encoding: 'utf8' }).trim();
}

function helperReference(x) {
  const a = x ^ (x >>> 16);
  const b = Math.imul(a, 31);
  return (b + ((b >>> 7) ^ x)) ^ (a >>> 3);
}

export function reference(seed, n) {
  let sum = 0;
  for (let i = 0; i < n; i++) {
    sum = (((sum << 5) | (sum >>> 27)) + helperReference(seed) - helperReference(~seed)) | 0;
    seed = (seed + stride) | 0;
  }
  return sum;
}
