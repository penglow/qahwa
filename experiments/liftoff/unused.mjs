// Startup with a fixed entry point and no references to the added functions.
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { assemble, checkTier, load, median, table, validate } from './lib.mjs';

const tinyBody = '(i32.add (local.get 0) (i32.const 1))';
const libraryBody = `
  (local i32) (local i32) (local (ref null $Array))
  (local.set 4 (struct.get $Box 1 (local.get 0)))
  (local.set 3 (struct.get $Box 0 (local.get 0)))
  (loop
    (local.set 3 (i32.xor
      (array.get $Array (local.get 4) (local.get 2))
      (i32.add (i32.rotl (local.get 3) (i32.const 5)) (local.get 2))))
    (if (i32.lt_s (local.get 3) (i32.const 0))
      (then (local.set 3 (i32.sub (i32.const 0) (local.get 3)))))
    (br_if 0 (i32.lt_u
      (local.tee 2 (i32.add (local.get 2) (i32.const 1))) (local.get 1))))
  (struct.set $Box 0 (local.get 0) (local.get 3))
  (local.get 3)`;
const modules = [
  ['none', 0, ''],
  ['tiny-1000', 1000, `(func (type $Tiny) ${tinyBody})`],
  ['gc-100', 100, `(func (type $Library) ${libraryBody})`],
  ['gc-1000', 1000, `(func (type $Library) ${libraryBody})`],
];
const moduleWat = (count, func) => `(module
  (type $Array (array (mut i32)))
  (type $Box (struct (field (mut i32)) (field (ref null $Array))))
  (type $Tiny (func (param i32) (result i32)))
  (type $Library (func (param (ref null $Box) i32) (result i32)))
  (func $helper (type $Tiny) ${tinyBody})
  (func (export "entry") (type $Tiny) (i32.mul (call $helper (local.get 0)) (i32.const 3)))
  ${func.repeat(count)}
)`;
const runs = 31;
const warmups = 8;
const ns = process.hrtime.bigint;
const us = (elapsed) => Number(elapsed) / 1e3;
const format = (series) => `${median(series).toFixed(2)} / ${Math.min(...series).toFixed(2)}`;

function sample(bytes, input) {
  const start = ns();
  const module = new WebAssembly.Module(bytes);
  const compiled = ns();
  const instance = new WebAssembly.Instance(module);
  const entry = instance.exports.entry;
  const instantiated = ns();
  const first = entry(input);
  const called = ns();
  const second = entry(input + 1);
  const repeated = ns();
  assert.equal(first, (input + 1) * 3);
  assert.equal(second, (input + 2) * 3);
  return [compiled - start, instantiated - compiled, called - instantiated, repeated - called, called - start].map(us);
}

if (process.argv[2] === '--sample') {
  const variants = process.argv.slice(3).map(load);
  const samples = variants.map(() => []);
  for (let round = 0; round < warmups + runs; round++) {
    for (let i = 0; i < variants.length; i++) {
      const index = (i + round) % variants.length;
      const phases = sample(variants[index], round);
      if (round >= warmups) samples[index].push(phases);
    }
  }
  for (const bytes of variants) {
    const { entry } = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
    assert.equal(entry(9), 30);
    checkTier(entry, 'liftoff', 'entry');
  }
  table(['extra bodies', 'bytes', 'module', 'instance + export', 'first call', 'second call', 'through first call'],
    samples.map((series, i) => [
      modules[i][0], variants[i].length, ...series[0].map((_, phase) => format(series.map((row) => row[phase]))),
    ]));
} else {
  const files = modules.map(([name, count, func]) => {
    const file = assemble(moduleWat(count, func), `unused-${name}`);
    validate(file);
    return file;
  });
  const self = fileURLToPath(import.meta.url);
  const flags = ['--liftoff-only', '--allow-natives-syntax', '--no-wasm-native-module-cache-enabled'];
  const modes = ['--wasm-lazy-compilation', '--no-wasm-lazy-compilation'];
  if (process.argv[2] === '--verify-code') {
    const script = `
      const assert = require('node:assert/strict');
      const m = new WebAssembly.Module(require('node:fs').readFileSync(process.argv[1]));
      console.log('module created');
      const { entry } = new WebAssembly.Instance(m).exports;
      console.log('instance created');
      assert.equal(entry(9), 30);
      console.log('first call finished');
      assert.equal(entry(10), 33);
    `;
    const indexes = (s) => [...s.matchAll(/^index: (\d+)$/gm)].map((m) => Number(m[1])).sort((a, b) => a - b);
    for (const mode of modes) {
      const stdout = execFileSync(process.execPath,
        [...flags, mode, '--print-wasm-code', '-e', script, files[3]],
        { encoding: 'utf8', timeout: 15_000, maxBuffer: 8 * 1024 * 1024 });
      const [moduleCode, afterModule] = stdout.split('module created\n');
      const [instanceCode, afterInstance] = afterModule.split('instance created\n');
      const [firstCode, secondCode] = afterInstance.split('first call finished\n');
      if (mode === modes[0]) {
        assert.deepEqual(indexes(moduleCode), []);
        assert.deepEqual(indexes(firstCode), [0, 1]);
      } else {
        assert.deepEqual(indexes(moduleCode), Array.from({ length: 1002 }, (_, i) => i));
        assert.deepEqual(indexes(firstCode), []);
      }
      assert.deepEqual(indexes(instanceCode), []);
      assert.deepEqual(indexes(secondCode), []);
      console.log(`${mode}: compiled functions at module / instance / first / second = ${[moduleCode, instanceCode, firstCode, secondCode].map((s) => indexes(s).length).join(' / ')}`);
    }
    process.exit(0);
  }
  console.log(`${process.version}, V8 ${process.versions.v8}, ${process.platform}/${process.arch}, ${runs} samples per module. Microseconds, median / minimum.`);
  for (const mode of modes) {
    console.log(`\n${[...flags, mode].join(' ')}`);
    process.stdout.write(execFileSync(process.execPath, [...flags, mode, self, '--sample', ...files], { timeout: 15_000 }));
  }
}
