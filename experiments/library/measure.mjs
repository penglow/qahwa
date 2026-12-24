import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const wasmTools = fileURLToPath(new URL('../../.tools/bin/wasm-tools', import.meta.url));

function assemble(fields) {
  const named = execFileSync(wasmTools, ['parse'], { input: `(module ${fields})` });
  const bytes = execFileSync(wasmTools, ['strip', '--all'], { input: named });
  execFileSync(wasmTools, ['validate'], { input: bytes });
  return bytes;
}

function measureDelivery() {
  const library = {
    addOne: 'local.get 0 i32.const 1 i32.add',
    doubleIt: 'local.get 0 i32.const 2 i32.mul',
    adjust: 'local.get 0 call $addOne call $doubleIt',
    negate: 'i32.const 0 local.get 0 i32.sub',
    square: 'local.get 0 local.get 0 i32.mul',
    clearLowBit: 'local.get 0 local.get 0 i32.const 1 i32.sub i32.and',
  };
  const all = Object.keys(library);
  const used = ['addOne', 'doubleIt', 'adjust'];
  const functions = names => names.map(name =>
    `(func $${name} (param i32) (result i32) ${library[name]})`).join('\n');
  const app = '(func (export "run") (param i32) (result i32) local.get 0 call $adjust)';
  const full = assemble(`${functions(all)} ${app}`);
  const pruned = assemble(`${functions(used)} ${app}`);
  const exports = all.map(name => `(export "${name}" (func $${name}))`).join('\n');
  const splitLibrary = assemble(`${functions(all)} ${exports}`);
  const splitApp = assemble(`(import "lib" "adjust" (func $adjust (param i32) (result i32))) ${app}`);

  const libraryInstance = new WebAssembly.Instance(new WebAssembly.Module(splitLibrary));
  for (const bytes of [full, pruned, splitApp]) {
    const { run } = new WebAssembly.Instance(
      new WebAssembly.Module(bytes), { lib: libraryInstance.exports },
    ).exports;
    for (const input of [20, -2, 0x7fff_ffff]) {
      assert.equal(run(input), ((input + 1) * 2) | 0);
    }
  }
  console.log(`Sample retained (${used.length}/${all.length}): ${used.join(', ')}`);
  console.log(`Wasm bytes: full app ${full.length}; trimmed app ${pruned.length}; ` +
    `split library ${splitLibrary.length} + split app ${splitApp.length} = ${splitLibrary.length + splitApp.length}`);
}

function data(offset, bytes) {
  const escaped = Array.from(bytes, byte => `\\${byte.toString(16).padStart(2, '0')}`).join('');
  return `(data (i32.const ${offset}) "${escaped}")`;
}

function measureInitialization(counts) {
  const table = Buffer.alloc(counts.length * 4);
  const packed = [];
  for (const [index, count] of counts.entries()) {
    table.writeUInt32LE(count, index * 4);
    let value = count;
    while (value >= 128) {
      packed.push((value & 127) | 128);
      value >>>= 7;
    }
    packed.push(value);
  }
  const lookup = `(memory (export "memory") 1)
    (func (export "lookup") (param i32) (result i32)
      local.get 0 i32.const 2 i32.shl i32.load)`;
  const runtime = assemble(`${lookup}
    ${data(table.length, packed)}
    (func $init (local $out i32) (local $in i32) (local $shift i32)
        (local $byte i32) (local $value i32)
      i32.const ${table.length} local.set $in
      loop $row
        i32.const 0 local.set $value
        i32.const 0 local.set $shift
        loop $decode
          local.get $in i32.load8_u local.set $byte
          local.get $in i32.const 1 i32.add local.set $in
          local.get $value local.get $byte i32.const 127 i32.and
          local.get $shift i32.shl i32.or local.set $value
          local.get $shift i32.const 7 i32.add local.set $shift
          local.get $byte i32.const 128 i32.and br_if $decode
        end
        local.get $out local.get $value i32.store
        local.get $out i32.const 4 i32.add local.tee $out
        i32.const ${table.length} i32.lt_u br_if $row
      end)
    (start $init)`);
  const built = assemble(`${lookup} ${data(0, table)}`);
  const runtimeInstance = new WebAssembly.Instance(new WebAssembly.Module(runtime));
  const captured = Buffer.from(runtimeInstance.exports.memory.buffer, 0, table.length);
  assert.deepEqual(captured, table);
  const snapshot = assemble(`${lookup} ${data(0, captured)}`);
  assert.deepEqual(snapshot, built);

  const modes = [
    { name: 'runtime unpack', bytes: runtime, payload: packed.length },
    { name: 'prebuilt = captured', bytes: built, payload: table.length },
  ];
  for (const mode of modes) {
    mode.module = new WebAssembly.Module(mode.bytes);
    mode.samples = [];
    const { lookup: read } = new WebAssembly.Instance(mode.module).exports;
    assert.deepEqual(counts.map((_, index) => read(index)), counts);
  }

  const rounds = 21;
  const instances = 128;
  const expected = counts.slice(0, instances).reduce((sum, count) => sum + count, 0);
  for (let round = -3; round < rounds; round++) {
    for (let step = 0; step < modes.length; step++) {
      const mode = modes[(round + 4 + step) % modes.length];
      let checksum = 0;
      const start = performance.now();
      for (let i = 0; i < instances; i++) {
        checksum += new WebAssembly.Instance(mode.module).exports.lookup(i);
      }
      const microseconds = (performance.now() - start) * 1000 / instances;
      assert.equal(checksum, expected);
      if (round >= 0) mode.samples.push(microseconds);
    }
  }
  console.log(`API lookup: ${counts.length} entries; ${rounds} rounds of ${instances} fresh instances/mode, module already compiled`);
  for (const mode of modes) {
    const sorted = mode.samples.sort((a, b) => a - b);
    console.log(`${mode.name}: ${mode.payload} payload bytes, ${mode.bytes.length} module bytes; ` +
      `${sorted[Math.floor(rounds / 2)].toFixed(2)} µs median, ${sorted[0].toFixed(2)} µs minimum (instance + first lookup)`);
  }
}

console.log(`Node ${process.version}, ${process.platform}/${process.arch}, ${process.execArgv.join(' ')}`);
assert(process.execArgv.includes('--liftoff-only'));
const counts = Object.values(JSON.parse(readFileSync(process.argv[2], 'utf8')));
assert.equal(counts.length, 175);
measureDelivery();
measureInitialization(counts);
