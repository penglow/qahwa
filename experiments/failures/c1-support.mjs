// Which exception features work in this Node, with no flags beyond --liftoff-only?
// Give paths of other Node binaries as arguments to test them too.
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const head = `(type $t (struct (field i32))) (import "h" "js" (tag $js (param externref))) (import "h" "fail" (func $fail))
  (tag $e (param (ref $t))) (func $throw (throw $e (struct.new $t (i32.const 42))))`;
const probes = {
  'legacy catch, GC payload': `(module ${head} (func (export "f") (result i32)
    (block $h (result (ref $t)) try call $throw catch $e br $h end (return (i32.const 0))) (struct.get $t 0)))`,
  'try_table catch, GC payload': `(module ${head} (func (export "f") (result i32)
    (block $h (result (ref $t)) (try_table (catch $e $h) (call $throw)) (return (i32.const 0))) (struct.get $t 0)))`,
  'catch_all_ref + throw_ref': `(module ${head} (func $mid (block $h (result exnref) (try_table (catch_all_ref $h) (call $throw)) (return)) (throw_ref))
    (func (export "f") (result i32)
    (block $h (result (ref $t)) (try_table (catch $e $h) (call $mid)) (return (i32.const 0))) (struct.get $t 0)))`,
  'try_table with no catch': `(module ${head} (func $mid (try_table (call $throw)))
    (func (export "f") (result i32)
    (block $h (result (ref $t)) (try_table (catch $e $h) (call $mid)) (return (i32.const 0))) (struct.get $t 0)))`,
  'null exnref in a local': `(module ${head} (func (export "f") (result i32) (local $x exnref)
    (select (i32.const 42) (i32.const 0) (ref.is_null (local.get $x)))))`,
  'legacy catch JSTag': `(module ${head} (func (export "f") (result i32)
    (block $h (result externref) try call $fail catch $js br $h end (return (i32.const 0))) (drop) (i32.const 42)))`,
  'try_table catch JSTag': `(module ${head} (func (export "f") (result i32)
    (block $h (result externref) (try_table (catch $js $h) (call $fail)) (return (i32.const 0))) (drop) (i32.const 42)))`,
};

if (process.env.PROBES) {
  // The child: old versions only need to run this part.
  const host = {
    js: WebAssembly.JSTag ?? new WebAssembly.Tag({ parameters: ['externref'] }),
    fail: () => {
      throw new Error('from JS');
    },
  };
  const line = Object.entries(JSON.parse(process.env.PROBES)).map(([, code]) => {
    try {
      const instance = new WebAssembly.Instance(new WebAssembly.Module(Buffer.from(code, 'base64')), { h: host });
      return instance.exports.f() === 42 ? 'yes' : 'WRONG';
    } catch (error) {
      return error instanceof WebAssembly.CompileError ? 'no' : 'FAILS';
    }
  });
  console.log([process.version, WebAssembly.JSTag ? 'yes' : 'no', ...line].join(' | '));
} else {
  const { assemble } = await import('./lib.mjs');
  const encoded = Object.fromEntries(Object.entries(probes).map(([name, wat]) => [name, assemble(wat).toString('base64')]));
  console.log(['version', 'WebAssembly.JSTag', ...Object.keys(probes)].join(' | '));
  for (const node of [process.execPath, ...process.argv.slice(2)]) {
    const output = execFileSync(node, ['--liftoff-only', fileURLToPath(import.meta.url)], { env: { PROBES: JSON.stringify(encoded) } });
    process.stdout.write(output);
  }
}
