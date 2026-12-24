// Which failures can WebAssembly catch, in every form of catch, with and without a JavaScript frame between?
import { assemble, header } from './lib.mjs';

header();

const failures = {
  'throw $java': '(throw $java (i32.const 7))',
  'divide by zero': '(drop (i32.div_s (i32.const 1) (global.get $zero)))',
  'MIN_VALUE / -1': '(drop (i32.div_s (i32.const 0x80000000) (i32.const -1)))',
  'null dereference': '(drop (struct.get $box 0 (ref.null $box)))',
  'array index': '(drop (array.get $ints (array.new_default $ints (i32.const 1)) (i32.const 5)))',
  'failed cast': '(drop (ref.cast (ref $box) (array.new_default $ints (i32.const 1))))',
  'array too large': '(drop (array.new_default $ints (i32.const -1)))',
  unreachable: '(unreachable)',
  'stack overflow': '(call $forever)',
  'stack overflow in JS': '(call $overflowInJs)',
  'JS throws RangeError': '(call $rangeError)',
};

const forms = {
  'catch_all': (body) => `(block $h (result i32) try ${body} catch_all (br $h (i32.const 1)) end (i32.const 0))`,
  'catch JSTag': (body) => `(block $h (result i32) try ${body} catch $js (drop) (br $h (i32.const 1)) end (i32.const 0))`,
  'try_table catch_all': (body) => `(block $h (try_table (catch_all $h) ${body} (return (i32.const 0)))) (i32.const 1)`,
  'try_table catch_all_ref': (body) =>
    `(block $h (result exnref) (try_table (catch_all_ref $h) ${body}) (return (i32.const 0))) (drop) (i32.const 1)`,
  'try_table catch JSTag': (body) =>
    `(block $h (result externref) (try_table (catch $js $h) ${body}) (return (i32.const 0))) (drop) (i32.const 1)`,
};

const module = (form, body) => `(module
  (type $box (struct (field i32)))
  (type $ints (array (mut i32)))
  (type $fn (func))
  (import "host" "overflow" (func $overflowInJs))
  (import "host" "rangeError" (func $rangeError))
  (import "host" "relay" (func $relay (param (ref $fn))))
  (import "host" "convert" (func $convert (param (ref $fn))))
  (import "host" "js" (tag $js (param externref)))
  (import "host" "java" (tag $java (param i32)))
  (global $zero (mut i32) (i32.const 0))
  (func $forever (call $forever) (call $forever))
  (func $body (type $fn) ${body})
  (elem declare func $body)
  (func (export "direct") (result i32) ${form('(call $body)')})
  (func (export "relayed") (result i32) ${form('(call $relay (ref.func $body))')})
  (func (export "converted") (result i32) ${form('(call $convert (ref.func $body))')}))`;

const java = new WebAssembly.Tag({ parameters: ['i32'] });
const host = {
  overflow: () => {
    const forever = () => forever() + 1;
    forever();
  },
  rangeError: () => {
    throw new RangeError('made by hand');
  },
  // Only passes the call on.
  relay: (fn) => fn(),
  // Turns an engine error into a WebAssembly exception with a payload.
  convert: (fn) => {
    try {
      fn();
    } catch (error) {
      if (error instanceof WebAssembly.Exception) throw error;
      throw new WebAssembly.Exception(java, [error instanceof RangeError ? 1 : 2]);
    }
  },
  js: WebAssembly.JSTag ?? new WebAssembly.Tag({ parameters: ['externref'] }),
  java,
};

const show = (run) => {
  try {
    return run() === 1 ? 'caught' : 'no error';
  } catch (error) {
    return 'escapes';
  }
};

console.log('\nEach cell: called directly / through a JS frame / through a JS frame that converts the error\n');
for (const [formName, form] of Object.entries(forms)) {
  console.log(formName);
  for (const [name, body] of Object.entries(failures)) {
    let cells;
    try {
      const { exports } = new WebAssembly.Instance(new WebAssembly.Module(assemble(module(form, body))), { host });
      cells = [exports.direct, exports.relayed, exports.converted].map(show).join(' / ');
    } catch (error) {
      cells = `does not load: ${error.message.slice(0, 90)}`;
    }
    console.log(`  ${name.padEnd(22)} ${cells}`);
  }
}
