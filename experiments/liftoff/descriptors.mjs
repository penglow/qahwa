import assert from 'node:assert/strict';
import { assemble, checkTier, load, median, table, validate } from './lib.mjs';

const size = 8192;
const passes = 32;
const type = (described) => described ? '(ref (exact $V))' : '(ref $V)';
const wat = (layout) => {
  const described = layout !== 'field';
  const allocation = layout === 'descriptor' ? 'struct.new_desc' : 'struct.new';
  const lookup = described ? 'ref.get_desc $Obj' : 'struct.get $Obj 1';
  return `(module
    (rec
      (type $Obj ${described ? '(descriptor $V)' : ''} (struct
        (field i32) ${described ? '' : '(field (ref $V))'}))
      (type $V ${described ? '(describes $Obj)' : ''} (struct (field (ref $Method))))
      (type $Method (func (param (ref $Obj)) (result i32))))
    (type $Array (array (mut (ref null $Obj))))
    (global $array (ref $Array) (array.new_default $Array (i32.const ${size})))
    (elem declare func $add $double)
    (global $v0 ${type(described)} (struct.new $V (ref.func $add)))
    (global $v1 ${type(described)} (struct.new $V (ref.func $double)))
    (func $add (type $Method)
      (i32.add (struct.get $Obj 0 (local.get 0)) (i32.const 1)))
    (func $double (type $Method)
      (i32.shl (struct.get $Obj 0 (local.get 0)) (i32.const 1)))
    (func (export "fill") (param $seed i32) (local $i i32)
      (loop $fill
        (array.set $Array (global.get $array) (local.get $i)
          (${allocation} $Obj
            (i32.add (local.get $seed) (local.get $i))
            (if (result ${type(described)}) (i32.and (local.get $i) (i32.const 1))
              (then (global.get $v1)) (else (global.get $v0)))))
        (br_if $fill (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const ${size})))))
    (func (export "dispatch") (param $passes i32) (result i32)
      (local $sum i32) (local $i i32) (local $obj (ref null $Obj))
      (loop $outer
        (local.set $i (i32.const 0))
        (loop $inner
          (local.set $obj (array.get $Array (global.get $array) (local.get $i)))
          (local.set $sum (i32.add (local.get $sum)
            (call_ref $Method
              (ref.as_non_null (local.get $obj))
              (struct.get $V 0 (${lookup} (local.get $obj))))))
          (br_if $inner (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const ${size}))))
        (br_if $outer (local.tee $passes (i32.sub (local.get $passes) (i32.const 1)))))
      (local.get $sum))
  )`;
};

function checksum(seed, repeats) {
  let sum = 0;
  for (let i = 0; i < size; i++) {
    const value = seed + i;
    sum += i % 2 ? value * 2 : value + 1;
  }
  return Math.imul(sum, repeats);
}

const names = ['field', 'descriptor', 'legacy-descriptor'];
const modules = names.map((name) => {
  const file = assemble(wat(name), name);
  if (name === 'field') validate(file);
  if (name === 'descriptor') validate(file, 'custom-descriptors');
  return { name, bytes: load(file), allocation: [], dispatch: [] };
});

function instantiate({ bytes }) {
  const { exports } = new WebAssembly.Instance(new WebAssembly.Module(bytes));
  assert(WebAssembly.validate(bytes));
  for (const seed of [3, 101]) {
    exports.fill(seed);
    assert.equal(exports.dispatch(2), checksum(seed, 2));
  }
  checkTier(exports.fill, 'liftoff', 'fill');
  checkTier(exports.dispatch, 'liftoff', 'dispatch');
  return exports;
}

console.log(`${process.version}, V8 ${process.versions.v8}, ${process.execArgv.join(' ')}`);
if (process.argv[2] === '--time') {
  const variants = modules.slice(0, 2);
  for (const variant of variants) variant.exports = instantiate(variant);
  const ns = process.hrtime.bigint;
  const runs = 21;
  const warmups = 5;
  for (let i = 0; i < runs + warmups; i++) {
    for (const variant of [variants[i % 2], variants[1 - i % 2]]) {
      const seed = i * 29;
      const { fill, dispatch } = variant.exports;
      const start = ns();
      fill(seed);
      const filled = ns();
      const sum = dispatch(passes);
      const called = ns();
      assert.equal(sum, checksum(seed, passes));
      if (i >= warmups) {
        variant.allocation.push(Number(filled - start) / size);
        variant.dispatch.push(Number(called - filled) / (passes * size));
      }
    }
  }
  const format = (series) => `${median(series).toFixed(2)} / ${Math.min(...series).toFixed(2)}`;
  table([`layout (${runs} runs; ns, median / min)`, 'Wasm bytes', 'allocate + store / object', 'load + dispatch + sum / call'],
    variants.map(({ name, bytes, allocation, dispatch }) => [name, bytes.length, format(allocation), format(dispatch)]));
} else {
  for (const variant of modules) {
    try {
      instantiate(variant);
      console.log(`${variant.name} (${variant.bytes.length} bytes): validates, runs and matches checksums`);
    } catch (error) {
      if (variant.name === 'field' || !(error instanceof WebAssembly.CompileError)) throw error;
      assert.equal(WebAssembly.validate(variant.bytes), false);
      console.log(`${variant.name} (${variant.bytes.length} bytes): ${error.message}`);
    }
  }
}
